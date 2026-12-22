import { answer, boxOf, handle, or500, type Store } from "./handler.ts";

// The little of Cloudflare's types that the Worker uses, declared here so the relay needs no package.
interface Bucket {
    get(key: string): Promise<{ body: ReadableStream; httpEtag: string } | null>;
    put(key: string, body: Uint8Array<ArrayBuffer>, options?: { onlyIf: Headers }): Promise<object | null>;
    delete(key: string): Promise<void>;
}

interface Limiter {
    limit(options: { key: string }): Promise<{ success: boolean }>;
}

/** The bindings wrangler.toml gives the Worker. */
export interface Env {
    BUCKET: Bucket;
    ADDRESS_LIMIT: Limiter;
    NAME_LIMIT: Limiter;
}

const r2Store = (bucket: Bucket): Store => ({
    async get(key) {
        const file = await bucket.get(key);
        return file && { body: file.body, etag: file.httpEtag };
    },
    // R2 gives null when the condition fails, here because the box is already written.
    async put(key, body, once) {
        const options = once ? { onlyIf: new Headers({ "If-None-Match": "*" }) } : undefined;
        return await bucket.put(key, body, options) !== null;
    },
    delete: (key) => bucket.delete(key),
});

const over = async (limiter: Limiter, key: string) => !(await limiter.limit({ key })).success;

async function throughLimits(request: Request, env: Env) {
    if (await over(env.ADDRESS_LIMIT, request.headers.get("CF-Connecting-IP") ?? "")) return answer(429);
    const box = boxOf(request);
    if (box && await over(env.NAME_LIMIT, box.name)) return answer(429);
    return handle(request, r2Store(env.BUCKET));
}

export default {
    fetch: (request: Request, env: Env) => or500(throughLimits(request, env)),
};
