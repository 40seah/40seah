/** Where the relay keeps its files, each under its box's key: `h/` or `m/`, and the hash of the box's name. */
export interface Store {
    get(key: string): Promise<{ body: ReadableStream | Uint8Array<ArrayBuffer>; etag: string } | null>;
    put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean): Promise<boolean>; // false: once, and it exists
    delete(key: string): Promise<void>;
}

// Matched against the address unparsed: a URL parser would resolve ".." and drop an empty "?". Only the container
// gets it as sent: Cloudflare resolves ".." before the Worker sees it.
const KIND = /^https?:\/\/[^/]+\/([hm])$/;
const NAME = /^[A-Za-z0-9_-]{43}$/;

/** The box [request] asks for, or null. Its name goes no further than this: whoever has it can replace the file. */
export async function boxOf(request: Request) {
    const kind = KIND.exec(request.url)?.[1];
    const name = request.headers.get("Sync-Box-Key") ?? "";
    if (!kind || !NAME.test(name)) return null;
    const hash = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(name)));
    return { pairing: kind === "h", key: `${kind}/${hash.toBase64({ alphabet: "base64url", omitPadding: true })}` };
}

// Every box has the same address, so Vary names the header that tells them apart.
const MARKS = { "Sync-Relay": "1", "Cache-Control": "no-store", Vary: "Sync-Box-Key" };

/** An answer of the relay: each one says so, and none is cached. */
export const answer = (status: number, body: BodyInit | null = null, headers: Record<string, string> = {}) =>
    new Response(body, { status, headers: { ...headers, ...MARKS } });

// The whole body, or null once it passes [limit] bytes: web streams have no cap of their own.
async function read(request: Request, limit: number) {
    const chunks: Uint8Array<ArrayBuffer>[] = [];
    let size = 0;
    for await (const chunk of request.body ?? []) {
        size += chunk.byteLength;
        if (size > limit) return null; // leaving the loop drops the rest
        chunks.push(chunk);
    }
    return new Uint8Array(await new Blob(chunks).arrayBuffer());
}

// If-None-Match is compared weakly (RFC 9110, 13.1.2).
const opaque = (tag: string) => tag.trim().replace(/^W\//, "");

async function route(request: Request, store: Store) {
    const box = await boxOf(request);
    if (!box) return answer(404);
    switch (request.method) {
        case "GET": {
            const file = await store.get(box.key);
            if (!file) return answer(404);
            const tag = { ETag: file.etag };
            const held = request.headers.get("If-None-Match")?.split(",").map(opaque) ?? [];
            // A "*" is any file at all: her phone asks so whether the relay still has hers.
            const unchanged = held.includes("*") || held.includes(opaque(file.etag));
            if (!box.pairing && unchanged) return answer(304, null, tag);
            // Cloudflare does not compress this type, so the ETag stays as given.
            return answer(200, file.body, { ...tag, "Content-Type": "application/octet-stream" });
        }
        case "PUT": {
            const body = await read(request, box.pairing ? 1024 : 256 * 1024);
            if (!body) return answer(413);
            if (!await store.put(box.key, body, box.pairing)) return answer(412);
            return answer(box.pairing ? 201 : 200);
        }
        case "DELETE":
            if (box.pairing) return answer(404);
            await store.delete(box.key);
            return answer(204);
        default:
            return answer(404);
    }
}

/** [answered], or the answer it threw, or a bare 500 when it fails. Nothing is logged: an error may name a box. */
export const or500 = (answered: Promise<Response>) =>
    answered.catch((error) => error instanceof Response ? error : answer(500));

export const handle = (request: Request, store: Store) => or500(route(request, store));
