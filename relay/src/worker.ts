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

/** How many new boxes one group of addresses can make in a day (UTC) while the relay is full. */
const SHARE = 300;

/** An IPv4 address's /24 or an IPv6 one's /48. A "::" stands for zeros, so what is before it is enough. */
function groupOf(address: string) {
    if (!address.includes(":")) return address.split(".", 3).join(".");
    return [...address.split("::", 1)[0].split(":"), "0", "0"].slice(0, 3).join(":");
}

/** The one Durable Object, which takes every write and deletion. It stores nothing: all it knows is in memory. */
export class Writer {
    private readonly store: Forgetting;
    private day = "";
    private made = new Map<string, number>();
    private awake = false;

    /** Cloudflare gives the first two; only a test gives [most]. */
    constructor(_state: unknown, env: Env, most?: number) {
        this.store = new Forgetting(r2Files(env.BUCKET), most);
    }

    async fetch(request: Request) {
        this.startDay();
        const response = await or500(this.withinShare(request));
        await this.stayAwake();
        return response;
    }

    private async withinShare(request: Request) {
        const box = await boxOf(request);
        if (request.method !== "PUT" || !box || !await this.store.pushesOut(box.key)) {
            return handle(request, this.store);
        }
        const group = groupOf(request.headers.get("CF-Connecting-IP") ?? "");
        const made = this.made; // a new day brings a new one
        const count = made.get(group) ?? 0;
        if (count >= SHARE) return answer(429);
        // Counted before the body is read, so that many at once cannot pass, and taken back when no box was made.
        made.set(group, count + 1);
        const response = await handle(request, this.store);
        if (!response.ok) made.set(group, made.get(group)! - 1);
        return response;
    }

    /** At the first request of a day the counts go, and the list is read again, without what R2's own rules deleted. */
    private startDay() {
        const day = new Date().toISOString().slice(0, 10);
        if (day === this.day) return;
        this.day = day;
        this.made = new Map();
        this.store.readAgain();
    }

    /** While the relay is full a timer is always set, or the idle object would be put to sleep and lose its counts. */
    private async stayAwake() {
        if (!await this.store.isFull().catch(() => false) || this.awake) return;
        this.awake = true;
        setTimeout(() => {
            this.awake = false;
            this.startDay();
            return this.stayAwake();
        }, 10 * 60 * 1000);
    }
}

const over = async (limiter: Limiter, key: string) => !(await limiter.limit({ key })).success;

async function throughLimits(request: Request, env: Env) {
    if (await over(env.ADDRESS_LIMIT, request.headers.get("CF-Connecting-IP") ?? "")) return answer(429);
    const box = await boxOf(request);
    if (box && await over(env.NAME_LIMIT, box.key)) return answer(429);
    if (box && ["PUT", "DELETE"].includes(request.method)) return env.WRITER.getByName("writer").fetch(request);
    return handle(request, new Forgetting(r2Files(env.BUCKET)));
}

export default {
    fetch: (request: Request, env: Env) => or500(throughLimits(request, env)),
};
