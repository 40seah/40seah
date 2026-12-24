import assert from "node:assert/strict";
import { mock } from "node:test";
import {
    ADDRESS,
    type Asked,
    assertMarked,
    broken,
    CALENDAR,
    fail,
    fakeBucket,
    fakeLimiter,
    HASH,
    held,
    keptTimers,
    nameOf,
    PAIRING,
    status,
    stoppedClock,
    workerRelay,
    write,
} from "./fixtures.ts";

const WRANGLER = await Deno.readTextFile(new URL("../wrangler.toml", import.meta.url));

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
        const { ask, bucket } = workerRelay({ [full]: fakeLimiter(false) });
        const answer = await ask("PUT", CALENDAR, { body: "calendar" });
        assert.equal(answer.status, 429, full);
        assertMarked(answer);
        assert.deepEqual(bucket.asked, []);
    }
    const { ask, address, name } = workerRelay();
    await ask("GET", CALENDAR);
    await ask("GET", "/");
    assert.deepEqual(address.keys, [ADDRESS, ADDRESS]);
    assert.deepEqual(name.keys, [`m/${HASH}`]);
    for (const [binding, limit] of [["ADDRESS_LIMIT", 300], ["NAME_LIMIT", 60]]) {
        const made = `name = "${binding}"\nnamespace_id = "\\d+"\nsimple = \\{ limit = ${limit}, period = 60 \\}`;
        assert.match(WRANGLER, new RegExp(made));
    }
});

Deno.test("aBindingThatFailsAnswersABare500ThatIsMarked", async () => {
    const bindings = {
        ADDRESS_LIMIT: { limit: fail },
        NAME_LIMIT: { limit: fail },
        WRITER: { getByName: () => ({ fetch: fail }) },
    };
    for (const [binding, broken] of Object.entries(bindings)) {
        const { ask, bucket } = workerRelay({ [binding]: broken });
        const answer = await ask("PUT", CALENDAR, { body: "calendar" });
        assert.equal(answer.status, 500, binding);
        assert.equal(answer.body, null);
        assertMarked(answer);
        assert.deepEqual(bucket.asked, []);
    }
});

Deno.test("theWorkerAsksTheBucketToWriteOnce", async () => {
    const { ask, bucket } = workerRelay();
    const put = (path: string) => status(ask("PUT", path, { body: "bytes" }));
    assert.deepEqual([await put(PAIRING), await put(PAIRING), await put(CALENDAR)], [201, 412, 200]);
    assert.deepEqual(bucket.asked, ["list 0", `put h/${HASH} *`, `put h/${HASH} *`, `put m/${HASH} always`]);
});

Deno.test("readingNeverWakesTheObject", async () => {
    const bucket = fakeBucket();
    await write(workerRelay({ bucket }).ask, "a");
    const { ask } = workerRelay({ bucket, WRITER: { getByName: () => assert.fail("woken") } });
    assert.deepEqual(await held(ask, "ab"), ["a"]);
    assert.equal(await status(ask("GET", CALENDAR, { name: nameOf("a"), headers: { "If-None-Match": "*" } })), 304);
    assert.equal(await status(ask("PUT", "/", { body: "bytes" })), 404);
    assert.equal(await status(ask("POST", CALENDAR)), 404);
});

Deno.test("theBirthOutlivesTheObject", async () => {
    using _clock = stoppedClock();
    const bucket = fakeBucket();
    const { ask } = workerRelay({ bucket, most: 3 });
    for (const label of ["a", "b", "c", "a"]) {
        await write(ask, label);
        mock.timers.tick(1);
    }
    const later = workerRelay({ bucket, most: 3 }).ask;
    await write(later, "d");
    assert.deepEqual(await held(later, "abcd"), ["b", "c", "d"]);
});

Deno.test("aListInPiecesIsReadWhole", async () => {
    using _clock = stoppedClock();
    const bucket = fakeBucket(2);
    const first = workerRelay({ bucket, most: 5 }).ask;
    for (const label of "abcde") {
        await write(first, label);
        mock.timers.tick(1);
    }
    const { ask } = workerRelay({ bucket, most: 5 });
    await write(ask, "f");
    assert.deepEqual(await held(ask, "abcdef"), ["b", "c", "d", "e", "f"]);
});

/** A relay full at 3, and [from], which writes a new box from an address, or whatever [asked] says. */
async function fullRelay() {
    const relay = workerRelay({ most: 3 });
    for (const label of ["a", "b", "c"]) await write(relay.ask, label);
    let made = 0;
    const from = (address: string, asked: Asked = {}) =>
        status(relay.ask("PUT", CALENDAR, {
            name: nameOf(++made),
            body: "bytes",
            ...asked,
            headers: { "CF-Connecting-IP": address },
        }));
    return { ...relay, from };
}

/** What [times] of [ask], one after another, were answered, each status once. */
async function answered(times: number, ask: () => Promise<number>) {
    const seen = new Set<number>();
    for (let i = 0; i < times; i++) seen.add(await ask());
    return [...seen];
}

Deno.test("anAddressPastItsShareIsRefusedOnlyWhenTheRelayIsFull", async () => {
    using _clock = stoppedClock();
    const roomy = workerRelay();
    let made = 0;
    assert.deepEqual(await answered(301, () => write(roomy.ask, made++)), [200]);

    const { from } = await fullRelay();
    const mine = { name: nameOf("mine") };
    assert.deepEqual(await answered(299, () => from("203.0.113.7")), [200]);
    assert.equal(await from("203.0.113.8", mine), 200);
    let read = false;
    const body = new ReadableStream({
        pull(controller) {
            read = true;
            controller.close();
        },
    }, { highWaterMark: 0 });
    assert.equal(await from("203.0.113.200", { body }), 429);
    assert.equal(read, false);
    assert.equal(await from("203.0.113.7", mine), 200);
    assert.equal(await from("203.0.114.7"), 200);

    let network = 0;
    assert.deepEqual(await answered(300, () => from(`2001:db8:0:${(++network).toString(16)}::1`)), [200]);
    assert.equal(await from("2001:db8::9"), 429);
    assert.equal(await from("2001:db8:1::1"), 200);
});

Deno.test("aBoxThatWasNotWrittenIsNotCounted", async () => {
    using _clock = stoppedClock();
    const { from } = await fullRelay();
    const body = new Uint8Array(256 * 1024 + 1);
    assert.deepEqual(await answered(300, () => from(ADDRESS, { body })), [413]);
    assert.equal(await from(ADDRESS), 200);
});

Deno.test("aNewDayStartsTheCountsAgain", async () => {
    using _clock = stoppedClock();
    const { bucket, from } = await fullRelay();
    assert.deepEqual(await answered(300, () => from(ADDRESS)), [200]);
    mock.timers.tick(12 * 60 * 60 * 1000 - 1);
    assert.equal(await from(ADDRESS), 429);
    mock.timers.tick(1);
    // R2's own rules removed two boxes, so there is room for two.
    const kept = [...bucket.files.keys()][2];
    bucket.files.keys().filter((key) => key !== kept).toArray().forEach((key) => bucket.files.delete(key));
    assert.deepEqual(await answered(2, () => from(ADDRESS)), [200]);
    assert.ok(bucket.files.has(kept));
    assert.deepEqual(await answered(300, () => from(ADDRESS)), [200]);
    assert.equal(await from(ADDRESS), 429);
});

Deno.test("aFullObjectStaysAwake", async () => {
    using timers = keptTimers("setTimeout");
    const { ask } = workerRelay({ most: 2 });
    await write(ask, "a");
    assert.equal(timers.kept.length, 0);
    for (const label of ["b", "c", "c"]) await write(ask, label);
    assert.equal(timers.kept.length, 1);
    assert.equal(timers.kept[0].after, 10 * 60 * 1000);
    await timers.kept[0].run();
    assert.equal(timers.kept.length, 2);
    await ask("DELETE", CALENDAR, { name: nameOf("c") });
    await timers.kept[1].run();
    assert.equal(timers.kept.length, 2);
});

Deno.test("nothingIsLogged", async () => {
    using _clock = stoppedClock();
    const answered = new Set<number>();
    const heard = await said(async () => {
        const stuck = fakeBucket();
        stuck.delete = fail;
        const relays = [
            workerRelay({ most: 1 }),
            workerRelay({ most: 1, bucket: stuck }),
            workerRelay({ BUCKET: broken }),
            workerRelay({ NAME_LIMIT: fakeLimiter(false) }),
            workerRelay({ ADDRESS_LIMIT: { limit: fail } }),
        ];
        for (const { ask } of relays) {
            for (const path of [PAIRING, CALENDAR, "/"]) {
                for (const method of ["PUT", "PUT", "GET", "DELETE", "GET", "POST"]) {
                    const init = method === "PUT" ? { body: "bytes" } : {};
                    answered.add(await status(ask(method, path, init)));
                }
            }
            for (const label of ["a", "b"]) answered.add(await write(ask, label));
            const there = { name: nameOf("b"), headers: { "If-None-Match": "*" } };
            answered.add(await status(ask("GET", CALENDAR, there)));
            answered.add(await status(ask("PUT", CALENDAR, { body: new Uint8Array(256 * 1024 + 1) })));
        }
    });
    assert.deepEqual(heard, []);
    assert.deepEqual([...answered].sort(), [200, 201, 204, 304, 404, 412, 413, 429, 500]);
    assert.match(WRANGLER, /^\[observability\]\nenabled = false$/m);
});
