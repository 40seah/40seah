/** Where the relay keeps its files, under the names in their requests: `h/{name}` and `m/{name}`. */
export interface Store {
    get(key: string): Promise<{ body: ReadableStream | Uint8Array<ArrayBuffer>; etag: string } | null>;
    put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean): Promise<boolean>; // false: once, and it exists
    delete(key: string): Promise<void>;
}

// Matched against the address unparsed: a URL parser would resolve ".." and drop an empty "?". Only the container
// gets it as sent: Cloudflare resolves ".." before the Worker sees it.
const BOX = /^https?:\/\/[^/]+\/([hm])\/([A-Za-z0-9_-]{43})$/;

/** The box [request] asks for, when its path is a box's name and nothing else. */
export function boxOf(request: Request) {
    const [, kind, name] = BOX.exec(request.url) ?? [];
    return kind ? { pairing: kind === "h", name, key: `${kind}/${name}` } : null;
}

/** An answer of the relay: each one says so, and none is cached. */
export const answer = (status: number, body: BodyInit | null = null, headers: Record<string, string> = {}) =>
    new Response(body, { status, headers: { ...headers, "Sync-Relay": "1", "Cache-Control": "no-store" } });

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
    const box = boxOf(request);
    if (!box) return answer(404);
    switch (request.method) {
        case "GET": {
            const file = await store.get(box.key);
            if (!file) return answer(404);
            const tag = { ETag: file.etag };
            const held = request.headers.get("If-None-Match")?.split(",") ?? [];
            if (!box.pairing && held.some((old) => opaque(old) === opaque(file.etag))) return answer(304, null, tag);
            // Cloudflare does not compress this type, so the ETag stays as given.
            return answer(200, file.body, { ...tag, "Content-Type": "application/octet-stream" });
        }
        case "PUT": {
            const body = await read(request, box.pairing ? 1024 : 1024 * 1024);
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

/** [answered], or a bare 500 when it fails. Nothing is logged: an error may name a box. */
export const or500 = (answered: Promise<Response>) => answered.catch(() => answer(500));

export const handle = (request: Request, store: Store) => or500(route(request, store));
