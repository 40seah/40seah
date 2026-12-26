import { type Files, Forgetting } from "./forgetting.ts";
import { answer, boxOf, handle, or500 } from "./handler.ts";

// The little of Cloudflare's types that the Worker uses, declared here so the relay needs no package.
interface Bucket {
    get(key: string): Promise<{ body: ReadableStream; httpEtag: string } | null>;
    put(
        key: string,
        body: Uint8Array<ArrayBuffer>,
        options: { customMetadata: Born; onlyIf?: Headers },
    ): Promise<object | null>;
    delete(key: string): Promise<void>;
    list(options: { include: ["customMetadata"]; cursor?: string }): Promise<{
        objects: { key: string; customMetadata: Born }[];
        truncated: boolean;
        cursor?: string;
    }>;
}

/** When a file's box was first written, in milliseconds, kept with the file, as an object's memory is soon lost. */
type Born = { born: string };

interface Limiter {
    limit(options: { key: string }): Promise<{ success: boolean }>;
}

/** The bindings wrangler.toml gives the Worker. */
export interface Env {
    BUCKET: Bucket;
    ADDRESS_LIMIT: Limiter;
    NAME_LIMIT: Limiter;
    WRITER: { getByName(name: string): { fetch(request: Request): Promise<Response> } };
}

const r2Files = (bucket: Bucket): Files => ({
    async get(key) {
        const file = await bucket.get(key);
        return file && { body: file.body, etag: file.httpEtag };
    },
    // R2 gives null when the condition fails, here because the box is already written.
    async put(key, body, once, born) {
        const onlyIf = once ? new Headers({ "If-None-Match": "*" }) : undefined;
        return await bucket.put(key, body, { customMetadata: { born: `${born}` }, onlyIf }) !== null;
    },
    delete: (key) => bucket.delete(key),
    async list() {
        const boxes = [];
        let cursor: string | undefined;
        do {
            const page = await bucket.list({ include: ["customMetadata"], cursor });
            for (const { key, customMetadata } of page.objects) boxes.push({ key, born: Number(customMetadata.born) });
            cursor = page.truncated ? page.cursor : undefined;
        } while (cursor);
        return boxes;
    },
});

const addressOf = (request: Request) => request.headers.get("CF-Connecting-IP") ?? "";

/** An IPv4 address's /24 or an IPv6 one's /48. A "::" stands for zeros, so what is before it is enough. */
function groupOf(address: string) {
    if (!address.includes(":")) return address.split(".", 3).join(".");
    return [...address.split("::", 1)[0].split(":"), "0", "0"].slice(0, 3).join(":");
}

/** The one Durable Object, which takes every write and deletion. It stores nothing: all it knows is in memory. */
export class Writer {
    private readonly store: Forgetting;
    private day = "";
    private awake = false;

    /** Cloudflare gives the first two; only a test gives [most]. */
    constructor(_state: unknown, env: Env, most?: number) {
        this.store = new Forgetting(r2Files(env.BUCKET), most);
    }

    async fetch(request: Request) {
        this.startDay();
        const group = groupOf(addressOf(request));
        const response = await handle(request, {
            get: (key) => this.store.get(key),
            put: (key, body, once) => this.store.put(key, body, once, group),
            delete: (key) => this.store.delete(key),
        });
        this.stayAwake(); // not awaited: the answer is ready
        return response;
    }

    // A day begins with its first request, at midnight UTC or later.
    private startDay() {
        const day = new Date().toISOString().slice(0, 10);
        if (day === this.day) return;
        this.day = day;
        this.store.startDay();
    }

    /** While the relay is full a timer is always set, or the idle object would be put to sleep and lose its counts. */
    private async stayAwake() {
        if (!await this.store.isFull().catch(() => false) || this.awake) return;
        this.awake = true;
        setTimeout(() => {
            this.awake = false;
            return this.stayAwake();
        }, 10 * 60 * 1000);
    }
}

const over = async (limiter: Limiter, key: string) => !(await limiter.limit({ key })).success;

async function throughLimits(request: Request, env: Env) {
    const address = addressOf(request);
    // One customer has very many IPv6 addresses, so those count by their group.
    if (await over(env.ADDRESS_LIMIT, address.includes(":") ? groupOf(address) : address)) return answer(429);
    const box = await boxOf(request);
    if (box && await over(env.NAME_LIMIT, box.key)) return answer(429);
    if (box && ["PUT", "DELETE"].includes(request.method)) return env.WRITER.getByName("writer").fetch(request);
    return handle(request, new Forgetting(r2Files(env.BUCKET)));
}

export default {
    fetch: (request: Request, env: Env) => or500(throughLimits(request, env)),
};
