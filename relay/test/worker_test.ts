import assert from "node:assert/strict";
import worker, { type Env } from "../src/worker.ts";
import { assertMarked, broken, CALENDAR, NAME, PAIRING, request } from "./fixtures.ts";

const WRANGLER = await Deno.readTextFile(new URL("../wrangler.toml", import.meta.url));
const ADDRESS = "203.0.113.7";

/** R2 as far as the Worker uses it; [asked] lists what it was asked to do. */
function fakeBucket() {
    const files = new Map<string, Uint8Array<ArrayBuffer>>();
    const asked: string[] = [];
    const bucket: Env["BUCKET"] = {
        get(key) {
            asked.push(`get ${key}`);
            const file = files.get(key);
            return Promise.resolve(file ? { body: new Blob([file]).stream(), httpEtag: '"1"' } : null);
        },
        // As R2 does, null when the condition fails.
        put(key, body, options) {
            const condition = options?.onlyIf.get("If-None-Match");
            asked.push(`put ${key} ${condition ?? "always"}`);
            if (condition === "*" && files.has(key)) return Promise.resolve(null);
            files.set(key, body);
            return Promise.resolve({});
        },
        delete(key) {
            asked.push(`delete ${key}`);
            files.delete(key);
            return Promise.resolve();
        },
    };
    return { ...bucket, asked };
}

function fakeLimiter(success: boolean) {
    const keys: string[] = [];
    return {
        keys,
        limit: ({ key }: { key: string }) => {
            keys.push(key);
            return Promise.resolve({ success });
        },
    };
}

/** The Worker's bindings, any of them replaced by [over], and the fakes to look into. */
function bindings(over: Partial<Env> = {}) {
    const bucket = fakeBucket();
    const address = fakeLimiter(true);
    const name = fakeLimiter(true);
    const env: Env = { BUCKET: bucket, ADDRESS_LIMIT: address, NAME_LIMIT: name, ...over };
    return { env, bucket, address, name };
}

const ask = (env: Env, method: string, path: string, init: RequestInit = {}) =>
    worker.fetch(request(method, path, { headers: { "CF-Connecting-IP": ADDRESS }, ...init }), env);

/** Everything written to the console while [run] runs. */
async function said(run: () => Promise<void>): Promise<unknown[]> {
    const heard: unknown[] = [];
    const methods = console as unknown as Record<string, unknown>;
    const real = Object.getOwnPropertyNames(console)
        .filter((name) => typeof methods[name] === "function")
        .map((name) => [name, methods[name]] as const);
    for (const [name] of real) methods[name] = (...words: unknown[]) => heard.push(words);
    try {
        await run();
    } finally {
        for (const [name, method] of real) methods[name] = method;
    }
    return heard;
}

Deno.test("theWorkerRefusesPastEitherLimit", async () => {
    for (const full of ["ADDRESS_LIMIT", "NAME_LIMIT"] as const) {
        const { env, bucket } = bindings({ [full]: fakeLimiter(false) });
        const answer = await ask(env, "PUT", CALENDAR, { body: "calendar" });
        assert.equal(answer.status, 429, full);
        assertMarked(answer);
        assert.deepEqual(bucket.asked, []);
    }
    const { env, address, name } = bindings();
    await ask(env, "GET", CALENDAR);
    await ask(env, "GET", "/");
    assert.deepEqual(address.keys, [ADDRESS, ADDRESS]);
    assert.deepEqual(name.keys, [NAME]);
    for (const [binding, limit] of [["ADDRESS_LIMIT", 300], ["NAME_LIMIT", 60]]) {
        const made = `name = "${binding}"\nnamespace_id = "\\d+"\nsimple = \\{ limit = ${limit}, period = 60 \\}`;
        assert.match(WRANGLER, new RegExp(made));
    }
});

Deno.test("aLimiterThatFailsAnswersABare500ThatIsMarked", async () => {
    for (const binding of ["ADDRESS_LIMIT", "NAME_LIMIT"] as const) {
        const { env, bucket } = bindings({ [binding]: { limit: broken.get } });
        const answer = await ask(env, "PUT", CALENDAR, { body: "calendar" });
        assert.equal(answer.status, 500, binding);
        assert.equal(answer.body, null);
        assertMarked(answer);
        assert.deepEqual(bucket.asked, []);
    }
});

Deno.test("theWorkerAsksTheBucketToWriteOnce", async () => {
    const { env, bucket } = bindings();
    const put = async (path: string) => (await ask(env, "PUT", path, { body: "bytes" })).status;
    assert.deepEqual([await put(PAIRING), await put(PAIRING), await put(CALENDAR)], [201, 412, 200]);
    assert.deepEqual(bucket.asked, [`put h/${NAME} *`, `put h/${NAME} *`, `put m/${NAME} always`]);
});

Deno.test("theWorkerServesAndDeletesTheBucketsFiles", async () => {
    const { env } = bindings();
    await ask(env, "PUT", CALENDAR, { body: "calendar" });
    const got = await ask(env, "GET", CALENDAR);
    assert.equal(got.headers.get("ETag"), '"1"');
    assert.equal(await got.text(), "calendar");
    assert.equal((await ask(env, "DELETE", CALENDAR)).status, 204);
    assert.equal((await ask(env, "GET", CALENDAR)).status, 404);
});

Deno.test("nothingIsLogged", async () => {
    const answered = new Set<number>();
    const heard = await said(async () => {
        const envs = [
            bindings(),
            bindings({ BUCKET: broken }),
            bindings({ NAME_LIMIT: fakeLimiter(false) }),
            bindings({ ADDRESS_LIMIT: { limit: broken.get } }),
        ];
        for (const { env } of envs) {
            for (const path of [PAIRING, CALENDAR, "/"]) {
                for (const method of ["PUT", "PUT", "GET", "DELETE", "GET", "POST"]) {
                    const init = method === "PUT" ? { body: "bytes" } : {};
                    answered.add((await ask(env, method, path, init)).status);
                }
            }
            await ask(env, "PUT", CALENDAR, { body: "bytes" });
            answered.add((await ask(env, "GET", CALENDAR, { headers: { "If-None-Match": '"1"' } })).status);
            answered.add((await ask(env, "PUT", CALENDAR, { body: new Uint8Array(1024 * 1024 + 1) })).status);
        }
    });
    assert.deepEqual(heard, []);
    assert.deepEqual([...answered].sort(), [200, 201, 204, 304, 404, 412, 413, 429, 500]);
    assert.match(WRANGLER, /^\[observability\]\nenabled = false$/m);
});
