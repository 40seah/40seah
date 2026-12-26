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
    idle,
    keptTimers,
    nameOf,
    PAIRING,
    SHARE,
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
    // One customer has very many IPv6 addresses, so they count by their group.
    for (const from of ["203.0.113.8", "2001:db8:1:2::3", "2001:db8:1:ffff::4", "2001:db8:2::3"]) {
        await ask("GET", "/", { headers: { "CF-Connecting-IP": from } });
    }
    assert.deepEqual(address.keys, [ADDRESS, ADDRESS, "203.0.113.8", "2001:db8:1", "2001:db8:1", "2001:db8:2"]);
    assert.deepEqual(name.keys, [`m/${HASH}`]);
    for (const binding of ["ADDRESS_LIMIT", "NAME_LIMIT"]) {
        const made = `name = "${binding}"\nnamespace_id = "\\d+"\nsimple = \\{ limit = \\d+, period = 60 \\}`;
        assert.match(WRANGLER, new RegExp(made));
    }
    assert.match(WRANGLER, /^\[vars\]\nMOST_BOXES = \d+\nSHARE = \d+$/m);
});

Deno.test("aBindingThatFailsAnswersABare500ThatIsMarked", async () => {
    const bindings = {
        ADDRESS_LIMIT: { limit: fail },
        NAME_LIMIT: { limit: fail },
        WRITER: { getByName: () => ({ fetch: fail }) },
    };
    for (const [binding, failing] of Object.entries(bindings)) {
        const { ask, bucket } = workerRelay({ [binding]: failing });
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
    const { ask } = workerRelay({ bucket, MOST_BOXES: 3 });
    for (const label of ["a", "b", "c", "a"]) {
        await write(ask, label);
        mock.timers.tick(1);
    }
    const later = workerRelay({ bucket, MOST_BOXES: 3 }).ask;
    await write(later, "d");
    assert.deepEqual(await held(later, "abcd"), ["b", "c", "d"]);
});

Deno.test("aListInPiecesIsReadWhole", async () => {
    using _clock = stoppedClock();
    const bucket = fakeBucket(2);
    const first = workerRelay({ bucket, MOST_BOXES: 5 }).ask;
    for (const label of "abcde") {
        await write(first, label);
        mock.timers.tick(1);
    }
    const { ask } = workerRelay({ bucket, MOST_BOXES: 5 });
    await write(ask, "f");
    assert.deepEqual(await held(ask, "abcdef"), ["b", "c", "d", "e", "f"]);
});

/** A relay full at 3, and [from], which writes a new box from an address, or whatever [asked] says. */
async function fullRelay() {
    const relay = workerRelay({ MOST_BOXES: 3 });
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
    assert.deepEqual(await answered(SHARE + 1, () => write(roomy.ask, made++)), [200]);

    const { from } = await fullRelay();
    const mine = { name: nameOf("mine") };
    assert.deepEqual(await answered(SHARE - 1, () => from("203.0.113.7")), [200]);
    assert.equal(await from("203.0.113.8", mine), 200);
    assert.equal(await from("203.0.113.200"), 429);
    assert.equal(await from("203.0.113.7", mine), 200);
    assert.equal(await from("203.0.114.7"), 200);

    let network = 0;
    assert.deepEqual(await answered(SHARE, () => from(`2001:db8:0:${(++network).toString(16)}::1`)), [200]);
    assert.equal(await from("2001:db8::9"), 429);
    assert.equal(await from("2001:db8:1::1"), 200);
});

/** A body that ends when [end] is called, as if the phone were still sending it; [asked] is when it is first read. */
function heldBody() {
    const { promise: asked, resolve: ask } = Promise.withResolvers<void>();
    const { promise: ended, resolve: end } = Promise.withResolvers<void>();
    const body = new ReadableStream({
        async pull(controller) {
            ask();
            await ended;
            controller.close();
        },
    }, { highWaterMark: 0 });
    return { body, asked, end };
}

Deno.test("aFreePlaceLetsOnlyOneNewBoxPastTheShare", async () => {
    using _clock = stoppedClock();
    const { ask, bucket } = workerRelay({ MOST_BOXES: 500 });
    const others = Array.from({ length: 499 }, (_, i) => `other-${i}`);
    for (const label of [...others, "mine"]) await write(ask, label);
    const { put } = bucket;
    bucket.put = async (...asked) => (await idle(), put(...asked));
    const taken = ["mine"];
    for (let round = 0; round < 10; round++) {
        await ask("DELETE", CALENDAR, { name: nameOf(taken.at(-1)!) });
        const labels = Array.from({ length: 49 }, (_, i) => `${round}-${i}`);
        const answers = await Promise.all(labels.map((label) => write(ask, label)));
        taken.push(...labels.filter((_, i) => answers[i] === 200));
    }
    assert.equal(taken.length, 1 + 10 + SHARE);
    assert.equal((await held(ask, others)).length, 499 - SHARE);
});

Deno.test("boxesWhoseBodiesAreHeldBackAreCounted", async () => {
    using _clock = stoppedClock();
    const { ask } = workerRelay({ MOST_BOXES: 500 });
    for (let i = 0; i < 499; i++) await write(ask, `other-${i}`);
    const bodies = Array.from({ length: 400 }, heldBody);
    const answers = bodies.map(({ body }, i) => status(ask("PUT", CALENDAR, { name: nameOf(i), body })));
    await Promise.all(bodies.map(({ asked }) => asked));
    bodies.forEach(({ end }) => end());
    assert.equal((await Promise.all(answers)).filter((answer) => answer === 429).length, 400 - 1 - SHARE);
});

Deno.test("aBoxDeletedWhileItsBodyComesIsCountedAsNew", async () => {
    using _clock = stoppedClock();
    const { ask, from } = await fullRelay();
    const mine = { name: nameOf("mine") };
    assert.equal(await from(ADDRESS, mine), 200);
    const { body, asked, end } = heldBody();
    const again = from(ADDRESS, { ...mine, body });
    await asked;
    await ask("DELETE", CALENDAR, mine);
    assert.deepEqual(await answered(SHARE, () => from(ADDRESS)), [200]);
    assert.equal(await from(ADDRESS), 429);
    end();
    assert.equal(await again, 429);
});

Deno.test("aNewNameWrittenTwiceAtOnceIsCountedOnce", async () => {
    using _clock = stoppedClock();
    const { from } = await fullRelay();
    assert.deepEqual(await answered(SHARE - 1, () => from(ADDRESS)), [200]);
    const mine = { name: nameOf("mine") };
    assert.deepEqual(await Promise.all([from(ADDRESS, mine), from(ADDRESS, mine)]), [200, 200]);
    assert.equal(await from(ADDRESS), 429);
});

Deno.test("aBoxThatWasNotWrittenIsNotCounted", async () => {
    using _clock = stoppedClock();
    const { bucket, from } = await fullRelay();
    const { put } = bucket;
    bucket.put = fail;
    assert.deepEqual(await answered(SHARE, () => from(ADDRESS)), [500]);
    bucket.put = put;
    assert.deepEqual(await answered(SHARE, () => from(ADDRESS)), [200]);
    assert.equal(await from(ADDRESS), 429);
});

Deno.test("aNewDayStartsTheCountsAgain", async () => {
    using _clock = stoppedClock();
    const { bucket, from } = await fullRelay();
    assert.deepEqual(await answered(SHARE, () => from(ADDRESS)), [200]);
    mock.timers.tick(12 * 60 * 60 * 1000 - 1);
    assert.equal(await from(ADDRESS), 429);
    mock.timers.tick(1);
    // R2's own rules removed two boxes, so there is room for two.
    const kept = [...bucket.files.keys()][2];
    bucket.files.keys().filter((key) => key !== kept).toArray().forEach((key) => bucket.files.delete(key));
    assert.deepEqual(await answered(2, () => from(ADDRESS)), [200]);
    assert.ok(bucket.files.has(kept));
    assert.deepEqual(await answered(SHARE, () => from(ADDRESS)), [200]);
    assert.equal(await from(ADDRESS), 429);
});

Deno.test("aFullObjectStaysAwake", async () => {
    using timers = keptTimers();
    const { ask } = workerRelay({ MOST_BOXES: 2 });
    const end = async () => {
        await timers.kept.shift()!.run();
    };
    await write(ask, "a");
    await idle();
    assert.equal(timers.kept.length, 0, "the time limit of the reading is cleared");
    for (const label of ["b", "c", "c"]) await write(ask, label);
    await idle();
    assert.deepEqual(timers.kept.map(({ after }) => after), [10 * 60 * 1000]);
    await end();
    assert.equal(timers.kept.length, 1);
    await ask("DELETE", CALENDAR, { name: nameOf("c") });
    await end();
    assert.equal(timers.kept.length, 0);
});

Deno.test("anAnswerThatIsReadyDoesNotWaitForTheList", async () => {
    using _clock = stoppedClock();
    const { ask, bucket } = workerRelay();
    await write(ask, "a");
    mock.timers.tick(12 * 60 * 60 * 1000);
    const { promise: reading, resolve: listing } = Promise.withResolvers<void>();
    bucket.list = () => (listing(), new Promise(() => {}));
    const waits = write(ask, "b");
    await reading;
    assert.equal(await status(ask("DELETE", CALENDAR, { name: nameOf("a") })), 204);
    mock.timers.tick(30 * 1000);
    assert.equal(await waits, 500);
});

Deno.test("nothingIsLogged", async () => {
    using _clock = stoppedClock();
    const answered = new Set<number>();
    const heard = await said(async () => {
        const stuck = fakeBucket();
        stuck.delete = fail;
        const relays = [
            workerRelay({ MOST_BOXES: 1 }),
            workerRelay({ MOST_BOXES: 1, bucket: stuck }),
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
