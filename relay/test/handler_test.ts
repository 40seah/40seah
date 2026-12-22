import assert from "node:assert/strict";
import { DAY, diskStore } from "../src/disk.ts";
import { handle, type Store } from "../src/handler.ts";
import { serve } from "../src/server.ts";
import { assertMarked, broken, CALENDAR, NAME, PAIRING, request } from "./fixtures.ts";

const KIB = 1024;
const MIB = 1024 * KIB;

type Ask = (method: string, path: string, init?: RequestInit) => Promise<Response>;

function memoryStore(): Store {
    const files = new Map<string, { body: Uint8Array<ArrayBuffer>; etag: string }>();
    let writes = 0;
    return {
        get: (key) => Promise.resolve(files.get(key) ?? null),
        put: (key, body, once) => {
            if (once && files.has(key)) return Promise.resolve(false);
            files.set(key, { body, etag: `"${++writes}"` });
            return Promise.resolve(true);
        },
        delete: (key) => Promise.resolve(void files.delete(key)),
    };
}

const STORES = {
    memory: () => Promise.resolve(memoryStore()),
    disk: async () => await diskStore(await Deno.makeTempDir()),
};

function onBothStores(name: string, test: (ask: Ask) => Promise<void>) {
    for (const [kind, open] of Object.entries(STORES)) {
        Deno.test(`${name} (${kind})`, async () => {
            const store = await open();
            await test((method, path, init) => handle(request(method, path, init), store));
        });
    }
}

const status = async (response: Promise<Response>) => (await response).status;
const read = async (response: Promise<Response>) => await (await response).text();

onBothStores("aPairingBoxIsWrittenOnce", async (ask) => {
    assert.equal(await status(ask("PUT", PAIRING, { body: "her key" })), 201);
    assert.equal(await status(ask("PUT", PAIRING, { body: "another key" })), 412);
    assert.equal(await read(ask("GET", PAIRING)), "her key");
});

onBothStores("twoAnswersAtOnceLeaveOne", async (ask) => {
    const keys = Array.from({ length: 20 }, (_, i) => `key ${i}`);
    const answers = await Promise.all(keys.map((body) => status(ask("PUT", PAIRING, { body }))));
    assert.deepEqual(answers.toSorted(), [201, ...Array(19).fill(412)]);
    assert.equal(await read(ask("GET", PAIRING)), keys[answers.indexOf(201)]);
});

onBothStores("aFileReplacesTheLastWhole", async (ask) => {
    const first = "a".repeat(MIB);
    const second = "b".repeat(MIB / 2);
    assert.equal(await status(ask("PUT", CALENDAR, { body: first })), 200);
    const old = await ask("GET", CALENDAR);
    assert.equal(old.headers.get("Content-Type"), "application/octet-stream");
    assert.equal(await old.text(), first);
    assert.equal(await status(ask("PUT", CALENDAR, { body: second })), 200);
    const now = await ask("GET", CALENDAR);
    assert.notEqual(now.headers.get("ETag"), old.headers.get("ETag"));
    assert.equal(await now.text(), second);
});

Deno.test("aFileBeingReadStaysWholeWhileItIsReplaced", async () => {
    const root = await Deno.makeTempDir();
    const store = await diskStore(root);
    await store.put(`m/${NAME}`, new TextEncoder().encode("the old calendar"), false);
    using reader = await Deno.open(`${root}/m/${NAME}`);
    await store.put(`m/${NAME}`, new TextEncoder().encode("new"), false);
    assert.equal(await new Response(reader.readable).text(), "the old calendar");
});

onBothStores("anUnchangedFileIsNotSentAgain", async (ask) => {
    await ask("PUT", CALENDAR, { body: "calendar" });
    const etag = (await ask("GET", CALENDAR)).headers.get("ETag")!;
    for (const held of [etag, `W/${etag}`, `"older", W/${etag}`]) {
        const response = await ask("GET", CALENDAR, { headers: { "If-None-Match": held } });
        assert.equal(response.status, 304, held);
        assert.equal(response.headers.get("ETag"), etag);
        assert.equal(response.body, null);
    }
    assert.equal(await read(ask("GET", CALENDAR, { headers: { "If-None-Match": '"older"' } })), "calendar");
});

onBothStores("aDeletedFileIsGone", async (ask) => {
    await ask("PUT", CALENDAR, { body: "calendar" });
    assert.equal(await status(ask("DELETE", CALENDAR)), 204);
    assert.equal(await status(ask("GET", CALENDAR)), 404);
    assert.equal(await status(ask("DELETE", CALENDAR)), 204);
});

onBothStores("aPairingBoxCannotBeDeleted", async (ask) => {
    await ask("PUT", PAIRING, { body: "her key" });
    assert.equal(await status(ask("DELETE", PAIRING)), 404);
    assert.equal(await read(ask("GET", PAIRING)), "her key");
});

onBothStores("anythingElseIsNotFound", async (ask) => {
    await ask("PUT", CALENDAR, { body: "calendar" });
    const paths = [
        "/",
        "/m/",
        `/m/${NAME.slice(1)}`,
        `/m/${NAME}x`,
        "/m/../h/x",
        "/m/%2e%2e",
        `/m/%2D${NAME.slice(1)}`,
        `/x/${NAME}`,
        `${CALENDAR}/`,
        `/m/?${NAME}`,
        `${CALENDAR}?`,
        `${CALENDAR}?at=1`,
    ];
    for (const path of paths) {
        for (const method of ["GET", "PUT", "DELETE"]) {
            assert.equal(await status(ask(method, path)), 404, `${method} ${path}`);
        }
    }
    for (const method of ["POST", "PATCH", "HEAD", "OPTIONS"]) {
        assert.equal(await status(ask(method, CALENDAR)), 404, method);
    }
    assert.equal(await read(ask("GET", CALENDAR)), "calendar");
});

/** [size] bytes with no length given, a KiB at a time. */
function unsized(size: number, cancel: () => void) {
    let left = size;
    return new ReadableStream<Uint8Array>({
        pull(controller) {
            if (left === 0) return controller.close();
            left -= KIB;
            controller.enqueue(new Uint8Array(KIB));
        },
        cancel,
    });
}

onBothStores("aBodyOverTheLimitIsRefused", async (ask) => {
    for (const [path, limit, taken] of [[CALENDAR, MIB, 200], [PAIRING, KIB, 201]] as const) {
        const tooBig = new Uint8Array(limit + 1).fill(1);
        assert.equal(await status(ask("PUT", path, { body: tooBig })), 413);
        let dropped = false;
        const long = unsized(4 * limit, () => dropped = true);
        assert.equal(await status(ask("PUT", path, { body: long })), 413);
        assert.ok(dropped, "the rest was not read");
        assert.equal(await status(ask("GET", path)), 404);
        assert.equal(await status(ask("PUT", path, { body: new Uint8Array(limit) })), taken);
        await ask("PUT", path, { body: tooBig });
        assert.deepEqual(await (await ask("GET", path)).bytes(), new Uint8Array(limit));
    }
});

onBothStores("everyAnswerIsMarkedAndNeverCached", async (ask) => {
    const answers = [
        await ask("PUT", PAIRING, { body: "her key" }),
        await ask("PUT", PAIRING, { body: "her key" }),
        await ask("PUT", CALENDAR, { body: "calendar" }),
        await ask("GET", CALENDAR),
    ];
    const etag = answers[3].headers.get("ETag")!;
    answers.push(await ask("GET", CALENDAR, { headers: { "If-None-Match": etag } }));
    answers.push(await ask("DELETE", CALENDAR));
    answers.push(await ask("GET", CALENDAR));
    answers.push(await ask("PUT", PAIRING, { body: new Uint8Array(2 * KIB) }));
    assert.deepEqual(answers.map((answer) => answer.status), [201, 412, 200, 200, 304, 204, 404, 413]);
    answers.forEach(assertMarked);
});

Deno.test("aFailureAnswers500WithoutABody", async () => {
    const lost = new ReadableStream({ start: (controller) => controller.error(new Error("the phone went")) });
    const answers = [
        await handle(request("GET", CALENDAR), broken),
        await handle(request("PUT", CALENDAR, { body: "calendar" }), broken),
        await handle(request("DELETE", CALENDAR), broken),
        await handle(request("PUT", CALENDAR, { body: lost }), memoryStore()),
    ];
    for (const answer of answers) {
        assert.equal(answer.status, 500);
        assert.equal(answer.body, null);
        assertMarked(answer);
    }
});

/** Sets when [path] was last written to [hours] before [now]. */
const age = (path: string, hours: number, now: number) =>
    Deno.utime(path, new Date(now), new Date(now - hours * DAY / 24));

Deno.test("theSweepRemovesOnlyWhatIsPastItsTime", async () => {
    const root = await Deno.makeTempDir();
    const store = await diskStore(root);
    const now = Date.now();
    const hours = { "m/gone": 31 * 24, "m/kept": 29 * 24, "h/gone": 25, "h/kept": 23 };
    for (const [key, old] of Object.entries(hours)) {
        await store.put(key, new Uint8Array(1), false);
        await age(`${root}/${key}`, old, now);
    }
    await store.sweep(now);
    for (const key of Object.keys(hours)) {
        assert.equal(await store.get(key) !== null, key.endsWith("kept"), key);
    }
});

Deno.test("aCrashBeforeTheRenameLeavesNothingServedOrKept", async () => {
    const root = await Deno.makeTempDir();
    const store = await diskStore(root);
    const left = () => Array.from(Deno.readDirSync(`${root}/m`), (entry) => entry.name);
    const written = Promise.withResolvers<void>();
    const rename = Deno.rename;
    // As far as the store knows, the process stops here: the rename is never made.
    Deno.rename = () => {
        written.resolve();
        return new Promise(() => {});
    };
    try {
        store.put(`m/${NAME}`, new Uint8Array(1), false);
        await written.promise;
    } finally {
        Deno.rename = rename;
    }
    assert.equal(left().length, 1);
    for (const path of [CALENDAR, `/m/${left()[0]}`]) {
        assert.equal(await status(handle(request("GET", path), store)), 404, path);
    }
    await store.sweep(Date.now() + 31 * DAY);
    assert.deepEqual(left(), []);
});

/** A `deno run` of its own: what Deno itself prints does not go through the console. */
async function run(...args: string[]) {
    const command = new Deno.Command(Deno.execPath(), { args: ["run", "--no-prompt", ...args] });
    const { code, stdout, stderr } = await command.output();
    return { code, printed: new TextDecoder().decode(stdout) + new TextDecoder().decode(stderr) };
}

/** test/server_run.ts on [root], allowed what the server has in its image, for its own folder. */
function runServer(root: string) {
    const script = new URL("./server_run.ts", import.meta.url).pathname;
    return run("--allow-net", `--allow-read=${root}`, `--allow-write=${root}`, script, root);
}

Deno.test("theServerSweepsAsItStartsAndPrintsNothing", async () => {
    const root = await Deno.makeTempDir();
    await (await diskStore(root)).put(`h/${NAME}`, new Uint8Array(1), true);
    await age(`${root}/h/${NAME}`, 25, Date.now());
    const { code, printed } = await runServer(root);
    assert.equal(printed, "");
    assert.equal(code, 0);
    assert.equal(await (await diskStore(root)).get(`h/${NAME}`), null);
});

Deno.test("aServerThatCannotReadItsFolderDoesNotStartOrNameIt", async () => {
    const root = await Deno.makeTempDir();
    await Deno.mkdir(`${root}/m`, { mode: 0o000 }); // the sweep at the start cannot list it
    const { code, printed } = await runServer(root);
    assert.equal(printed, "The relay did not start: PermissionDenied\n");
    assert.equal(code, 1);
});

Deno.test("aDailySweepThatFailsIsCaughtAndTheNextTriesAgain", async () => {
    const root = await Deno.makeTempDir();
    // The daily timer is kept here, to be run at once.
    let daily!: () => Promise<void>;
    const real = globalThis.setInterval;
    globalThis.setInterval = ((timed: typeof daily) => (daily = timed, 0)) as unknown as typeof real;
    await using _server = await serve(root, 0).finally(() => globalThis.setInterval = real);
    const old = `${root}/m/${NAME}`;
    await Deno.writeTextFile(old, "an old calendar");
    await age(old, 31 * 24, Date.now());
    await Deno.chmod(`${root}/m`, 0o000);
    await daily();
    await Deno.chmod(`${root}/m`, 0o700);
    await daily();
    await assert.rejects(Deno.stat(old), Deno.errors.NotFound);
});

// A URL parser would tidy these into a box's address, so only a real server can show that it does not.
Deno.test("aPathIsLookedUpAsItWasSent", async () => {
    await using server = await serve(await Deno.makeTempDir(), 0);
    const { port } = server.addr;
    const put = await fetch(`http://127.0.0.1:${port}${PAIRING}`, { method: "PUT", body: "her key" });
    assert.equal(put.status, 201);
    const get = async (path: string) => {
        const connection = await Deno.connect({ port });
        const sent = `GET ${path} HTTP/1.1\r\nHost: relay\r\nConnection: close\r\n\r\n`;
        await connection.write(new TextEncoder().encode(sent));
        return (await new Response(connection.readable).text()).split(" ")[1];
    };
    assert.equal(await get(PAIRING), "200");
    for (const path of [`/m/..${PAIRING}`, `/m/%2e%2e${PAIRING}`, `/${PAIRING}`, `${PAIRING}?`]) {
        assert.equal(await get(path), "404", path);
    }
});
