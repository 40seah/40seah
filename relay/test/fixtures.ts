import assert from "node:assert/strict";
import { mock } from "node:test";
import { DAY, diskStore } from "../src/disk.ts";
import { Forgetting } from "../src/forgetting.ts";
import { handle } from "../src/handler.ts";
import worker, { type Env, Writer } from "../src/worker.ts";

/** A synthetic box's name, 43 base64url characters, a different one for each [label]. */
export const nameOf = (label: string | number) => `-_aZ09${label}`.padEnd(43, "x");

export const NAME = nameOf("");
/** The SHA-256 of [NAME] in base64url, worked out with openssl. */
export const HASH = "yEgRNrzZ34b6bJksolxDkiK6vATLWsCcbAOoEx_8mnA";
export const PAIRING = "/h";
export const CALENDAR = "/m";
export const ADDRESS = "203.0.113.7";

/** What a request holds besides its method and path. It asks for the box [NAME] unless [name] says another, or null. */
export interface Asked extends RequestInit {
    name?: string | null;
    headers?: Record<string, string>;
}

export type Ask = (method: string, path: string, asked?: Asked) => Promise<Response>;

export function request(method: string, path: string, { name = NAME, headers, ...init }: Asked = {}) {
    const box: Record<string, string> = name === null ? {} : { "Sync-Box-Key": name };
    return new Request(`https://relay.test${path}`, { ...init, method, headers: { ...box, ...headers } });
}

export const status = async (response: Promise<Response>) => (await response).status;
export const read = async (response: Promise<Response>) => await (await response).text();

/** Writes the box of [label] and gives the answer's status. */
export const write = (ask: Ask, label: string | number, path = CALENDAR) =>
    status(ask("PUT", path, { name: nameOf(label), body: `${label}` }));

/** Those of [labels] whose box in /m holds a file. */
export async function held(ask: Ask, labels: Iterable<string | number>) {
    const found = [];
    for (const label of labels) {
        if (await status(ask("GET", CALENDAR, { name: nameOf(label) })) === 200) found.push(label);
    }
    return found;
}

export function assertMarked(response: Response) {
    assert.equal(response.headers.get("Sync-Relay"), "1", `${response.status}`);
    assert.equal(response.headers.get("Cache-Control"), "no-store", `${response.status}`);
    assert.equal(response.headers.get("Vary"), "Sync-Box-Key", `${response.status}`);
}

export const fail = () => Promise.reject(new Error(`cannot reach ${NAME}`));

/** A store, and a bucket, on which every call fails. */
export const broken = { get: fail, put: fail, delete: fail, list: fail };

/** Sets when [path] was last written to [hours] before [now]. */
export const age = (path: string, hours: number, now: number) =>
    Deno.utime(path, new Date(now), new Date(now - hours * DAY / 24));

/** Time stands still, from noon, until the test moves it with `mock.timers.tick`. */
export function stoppedClock() {
    mock.timers.enable({ apis: ["Date", "setTimeout"], now: Date.UTC(2026, 11, 24, 12) });
    return { [Symbol.dispose]: () => mock.timers.reset() };
}

/** Keeps each timer set from now on until it is cleared, for the test to run. */
export function keptTimers() {
    const { setTimeout, clearTimeout, setInterval } = globalThis;
    const kept: { run: () => Promise<void>; after: number }[] = [];
    const set = (run: () => Promise<void>, after: number) => kept[kept.push({ run, after }) - 1];
    const clear = (timer: typeof kept[number]) => void kept.splice(kept.indexOf(timer), 1);
    Object.assign(globalThis, { setTimeout: set, clearTimeout: clear, setInterval: set });
    const dispose = () => void Object.assign(globalThis, { setTimeout, clearTimeout, setInterval });
    return { kept, [Symbol.dispose]: dispose };
}

/** Ends once all that can run without a timer or the disk has run. */
export const idle = () => new Promise((run) => setImmediate(run));

/** R2 as far as the Worker uses it, listing [page] files at a time; [asked] is what it was asked to do. */
export function fakeBucket(page = 1000) {
    const files = new Map<string, { body: Uint8Array<ArrayBuffer>; tag: number; customMetadata: { born: string } }>();
    const asked: string[] = [];
    let writes = 0;
    return {
        files,
        asked,
        get(key) {
            asked.push(`get ${key}`);
            const file = files.get(key);
            return Promise.resolve(file ? { body: new Blob([file.body]).stream(), httpEtag: `"${file.tag}"` } : null);
        },
        // As R2 does, null when the condition fails.
        put(key, body, { onlyIf, customMetadata }): Promise<object | null> {
            const condition = onlyIf?.get("If-None-Match");
            asked.push(`put ${key} ${condition ?? "always"}`);
            if (condition === "*" && files.has(key)) return Promise.resolve(null);
            files.set(key, { body, tag: ++writes, customMetadata });
            return Promise.resolve({});
        },
        delete(key) {
            asked.push(`delete ${key}`);
            files.delete(key);
            return Promise.resolve();
        },
        // In the order of the keys, as R2 does.
        list({ cursor = "0" }) {
            asked.push(`list ${cursor}`);
            const from = Number(cursor);
            const objects = [...files].sort(([a], [b]) => a < b ? -1 : 1).slice(from, from + page)
                .map(([key, { customMetadata }]) => ({ key, customMetadata }));
            const truncated = files.size > from + page;
            return Promise.resolve({ objects, truncated, ...(truncated && { cursor: `${from + page}` }) });
        },
    } satisfies Env["BUCKET"] & Record<string, unknown>;
}

export function fakeLimiter(success: boolean) {
    const keys: string[] = [];
    return {
        keys,
        limit: ({ key }: { key: string }) => {
            keys.push(key);
            return Promise.resolve({ success });
        },
    };
}

/** The share of an address group at the relays that tests start: not the default, so a test sees that it is used. */
export const SHARE = 50;

/** The Worker with its objects still asleep, with [over] in place of the usual bindings. */
export function workerRelay({ bucket = fakeBucket(), ...over }: Partial<Env> & {
    bucket?: ReturnType<typeof fakeBucket>;
} = {}) {
    const address = fakeLimiter(true);
    const name = fakeLimiter(true);
    const env: Env = {
        BUCKET: bucket,
        ADDRESS_LIMIT: address,
        NAME_LIMIT: name,
        SHARE,
        WRITER: { getByName: (object) => writers[object] ??= new Writer({}, env) },
        ...over,
    };
    const writers: Record<string, Writer> = {};
    const ask: Ask = (method, path, asked = {}) =>
        worker.fetch(
            request(method, path, { ...asked, headers: { "CF-Connecting-IP": ADDRESS, ...asked.headers } }),
            env,
        );
    return { ask, bucket, address, name };
}

/** A relay as a test sees it, on either host. */
interface Relay {
    ask: Ask;
    /** Every name that the relay gave its host: of files, and at Cloudflare a limiter's keys. */
    given(): string[];
    /** From now on no file can be written. */
    breakWrites(): void;
}

const HOSTS = {
    async disk(most?: number): Promise<Relay> {
        const root = await Deno.makeTempDir();
        const files = await diskStore(root);
        const store = new Forgetting(files, most);
        const { delete: remove } = files;
        const removals: Promise<void>[] = [];
        files.delete = (key) => removals[removals.push(remove(key)) - 1];
        return {
            // No answer waits for the files that are pushed out, so the next request does.
            async ask(method, path, asked) {
                const response = await handle(request(method, path, asked), store);
                await idle();
                await Promise.all(removals);
                return response;
            },
            given: () =>
                ["h", "m"].flatMap((box) =>
                    Array.from(Deno.readDirSync(`${root}/${box}`), (file) => `${box}/${file.name}`)
                ),
            breakWrites: () => files.put = fail,
        };
    },
    worker(most?: number): Promise<Relay> {
        const { ask, bucket, address, name } = workerRelay({ MOST_BOXES: most });
        return Promise.resolve({
            ask,
            given: () => [...bucket.asked, ...address.keys, ...name.keys],
            breakWrites: () => bucket.put = fail,
        });
    },
};

/** [test] on the disk and on a bucket, on a relay that is full at [most] boxes. */
export function onBothHosts(name: string, test: (relay: Relay) => Promise<void>, most?: number) {
    for (const [host, open] of Object.entries(HOSTS)) {
        Deno.test(`${name} (${host})`, async () => {
            using _clock = stoppedClock();
            await test(await open(most));
        });
    }
}
