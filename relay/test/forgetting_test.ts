import assert from "node:assert/strict";
import { mock } from "node:test";
import { diskStore } from "../src/disk.ts";
import { type Files, Forgetting } from "../src/forgetting.ts";
import {
    age,
    broken,
    CALENDAR,
    fail,
    HASH,
    held,
    idle,
    NAME,
    nameOf,
    onBothHosts,
    PAIRING,
    read,
    SHARE,
    status,
    stoppedClock,
    workerRelay,
    write,
} from "./fixtures.ts";

onBothHosts("aNewBoxTakesTheOldestsPlace", async ({ ask }) => {
    for (const label of ["a", "b", "c", "a", "d"]) assert.equal(await write(ask, label), 200);
    assert.deepEqual(await held(ask, "abcd"), ["b", "c", "d"]);
}, 3);

onBothHosts("aBoxDeletedAndWrittenAgainIsTheYoungest", async ({ ask }) => {
    for (const label of ["a", "b", "c"]) await write(ask, label);
    assert.equal(await status(ask("DELETE", CALENDAR, { name: nameOf("a") })), 204);
    for (const label of ["a", "d"]) await write(ask, label);
    assert.deepEqual(await held(ask, "abcd"), ["a", "c", "d"]);
}, 3);

onBothHosts("aClockSetBackDoesNotPushTheNewBoxOut", async ({ ask }) => {
    for (const label of ["a", "b", "c"]) await write(ask, label);
    mock.timers.setTime(Date.now() - 60 * 60 * 1000);
    await write(ask, "d");
    assert.deepEqual(await held(ask, "abcd"), ["b", "c", "d"]);
}, 3);

onBothHosts("theNameIsStoredNowhere", async ({ ask, given }) => {
    for (const path of [CALENDAR, PAIRING]) {
        await ask("PUT", path, { body: path });
        assert.equal(await read(ask("GET", path)), path);
    }
    const names = given();
    for (const kind of ["m", "h"]) assert.ok(names.some((name) => name.includes(`${kind}/${HASH}`)), kind);
    assert.deepEqual(names.filter((name) => name.includes(NAME)), []);
});

onBothHosts("pairingBoxesCountToo", async ({ ask }) => {
    assert.equal(await write(ask, "a", PAIRING), 201);
    for (const label of ["b", "c", "d"]) await write(ask, label);
    assert.equal(await status(ask("GET", PAIRING, { name: nameOf("a") })), 404);
    assert.deepEqual(await held(ask, "bcd"), ["b", "c", "d"]);
    assert.equal(await write(ask, "a", PAIRING), 201);
}, 3);

onBothHosts("aFullRelayTakesNewBoxes", async ({ ask }) => {
    const labels = Array.from({ length: 40 }, (_, i) => i);
    for (const label of labels) {
        const pairing = label % 2 === 0;
        assert.equal(await write(ask, label, pairing ? PAIRING : CALENDAR), pairing ? 201 : 200);
    }
    assert.deepEqual(await held(ask, labels), [37, 39]);
    assert.equal(await status(ask("GET", PAIRING, { name: nameOf(38) })), 200);
    assert.equal(await status(ask("GET", PAIRING, { name: nameOf(36) })), 404);
}, 3);

onBothHosts("newBoxesAtOnceKeepTheCap", async ({ ask }) => {
    const labels = Array.from({ length: 20 }, (_, i) => i);
    const answers = await Promise.all(labels.map((label) => write(ask, label)));
    assert.deepEqual(answers, Array(20).fill(200));
    assert.equal((await held(ask, labels)).length, 3);
}, 3);

onBothHosts("oneNewNameWrittenTwiceAtOnceIsOneBox", async ({ ask }) => {
    for (const label of ["a", "b"]) await write(ask, label);
    assert.deepEqual(await Promise.all([write(ask, "c"), write(ask, "c")]), [200, 200]);
    assert.deepEqual(await held(ask, "abc"), ["a", "b", "c"]);
}, 3);

onBothHosts("aWriteThatFailsPushesNothingOut", async ({ ask, breakWrites }) => {
    for (const label of ["a", "b", "c"]) await write(ask, label);
    breakWrites();
    assert.equal(await write(ask, "d"), 500);
    assert.deepEqual(await held(ask, "abc"), ["a", "b", "c"]);
}, 3);

const BYTES = new Uint8Array(1);

Deno.test("aNewBoxIsWrittenThoughTheOldestCannotBeRemoved", async () => {
    const list = () => Promise.resolve([{ key: "m/a", born: 0 }]);
    const store = new Forgetting({ ...broken, list, put: () => Promise.resolve(true) }, 1);
    assert.equal(await store.put("m/b", BYTES, false), true);
    await idle(); // an error that nothing catches would fail the test here, and stop the container's server
});

Deno.test("aBoxWhoseFileCannotBeDeletedKeepsItsPlace", async () => {
    using _clock = stoppedClock();
    const { ask, bucket } = workerRelay({ MOST_BOXES: 3 });
    for (const label of ["a", "b", "c"]) await write(ask, label);
    const { delete: remove } = bucket;
    bucket.delete = fail;
    assert.equal(await status(ask("DELETE", CALENDAR, { name: nameOf("b") })), 500);
    bucket.delete = remove;
    await write(ask, "d");
    assert.deepEqual(await held(ask, "abcd"), ["b", "c", "d"]);
});

/** A disk with the boxes of [hours], each last written that many hours ago, and a relay on it that is full at 3. */
async function agedDisk(hours: Record<string, number>) {
    const root = await Deno.makeTempDir();
    const files = await diskStore(root);
    const store = new Forgetting(files, 3);
    const now = Date.now();
    for (const [key, old] of Object.entries(hours)) {
        await store.put(key, BYTES, false);
        await age(`${root}/${key}`, old, now);
    }
    const left = async () => {
        await idle();
        return (await files.list()).map(({ key }) => key).sort();
    };
    return { files, store, now, left };
}

Deno.test("aBoxThatWasSweptMakesRoom", async () => {
    const { files, store, now, left } = await agedDisk({ "m/a": 1, "m/b": 31 * 24, "m/c": 1 });
    await files.sweep(now, store);
    await store.put("m/d", BYTES, false);
    assert.deepEqual(await left(), ["m/a", "m/c", "m/d"]);
});

Deno.test("aFileWrittenSinceTheSweepCameToItStays", async () => {
    const { files, store, now, left } = await agedDisk({ "m/a": 31 * 24 });
    const { put } = files;
    const swept = Promise.withResolvers<void>();
    files.put = async (...asked) => (await swept.promise, put(...asked));
    const write = store.put("m/a", BYTES, false);
    await files.sweep(now, {
        deleteIf(key, still) {
            const deleted = store.deleteIf(key, still);
            swept.resolve();
            return deleted;
        },
    });
    await write;
    assert.deepEqual(await left(), ["m/a"]);
});

Deno.test("theOrderIsReadBackAtTheStart", async () => {
    const { files, left } = await agedDisk({ "h/a": 1, "m/b": 3, "m/c": 2 });
    await new Forgetting(files, 3).put("m/d", BYTES, false);
    assert.deepEqual(await left(), ["h/a", "m/c", "m/d"]);
});

Deno.test("aFileDeletedWhileTheListIsReadIsLeftOut", async () => {
    const { files, left } = await agedDisk({ "m/a": 1, "m/b": 1 });
    const { stat } = Deno;
    Deno.stat = async (path) => {
        if (`${path}`.endsWith("/m/a")) await files.delete("m/a");
        return stat(path);
    };
    try {
        assert.deepEqual(await left(), ["m/b"]);
    } finally {
        Deno.stat = stat;
    }
});

/** Files in memory, those of [held] from the start, where each call waits until the test lets it go on. */
function slowFiles(...held: string[]) {
    const files = new Map(held.map((key, born) => [key, born]));
    const waiting: { call: string; go: () => void }[] = [];
    const wait = (call: string) => new Promise<void>((go) => waiting.push({ call, go }));
    /** The calls that wait, once all else that can run has run. */
    async function calls() {
        await idle();
        return waiting.map(({ call }) => call);
    }
    return {
        calls,
        left: () => [...files.keys()].sort(),
        /** Lets the calls of [names] go on, one after another, or else all until none is left. */
        async letGo(...names: string[]) {
            for (const name of names) {
                const at = (await calls()).indexOf(name);
                assert.notEqual(at, -1, name);
                waiting.splice(at, 1)[0].go();
            }
            while (names.length === 0 && (await calls()).length > 0) waiting.shift()!.go();
            await idle();
        },
        get: () => Promise.resolve(null),
        async put(key, _body, _once, born): Promise<boolean> {
            await wait(`put ${key}`);
            files.set(key, born);
            return true;
        },
        async delete(key) {
            await wait(`delete ${key}`);
            files.delete(key);
        },
        // What it gives is what there is when it is asked, as if it had passed every key by then.
        async list() {
            const listed = Array.from(files, ([key, born]) => ({ key, born }));
            await wait("list");
            return listed;
        },
    } satisfies Files & Record<string, unknown>;
}

/** [slowFiles] with a relay on them that is full at [most]. [put] writes a box there. */
function slowRelay(most: number, ...held: string[]) {
    const files = slowFiles(...held);
    const store = new Forgetting(files, most, SHARE);
    /** Asks for [times] new boxes at once from one address group, and gives how many were past its share. */
    async function refused(times: number, label = "") {
        const asked = Array.from({ length: times }, (_, i) => store.put(`m/${label}${i}`, BYTES, false, "group"));
        const puts = await Promise.allSettled(asked);
        return puts.filter((put) => put.status === "rejected" && put.reason.status === 429).length;
    }
    return { files, store, put: (key: string) => store.put(key, BYTES, false), refused };
}

Deno.test("requestsWhileTheListIsReadShareTheReading", async () => {
    const { files, put } = slowRelay(3, "m/a", "m/b", "m/c");
    const asked = [put("m/d"), put("m/c")];
    assert.deepEqual(await files.calls(), ["list"]);
    await files.letGo("list");
    assert.deepEqual(await files.calls(), ["put m/d", "put m/c"]);
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, true]);
    assert.deepEqual(files.left(), ["m/b", "m/c", "m/d"]);
});

Deno.test("aReadingThatFailsIsTriedAgain", async () => {
    const files: Files = { ...broken, put: () => Promise.resolve(true) };
    const store = new Forgetting(files);
    const twoAtOnce = await Promise.allSettled([store.put("m/a", BYTES, false), store.put("m/b", BYTES, false)]);
    assert.deepEqual(twoAtOnce.map((put) => put.status), ["rejected", "rejected"]);
    files.list = () => Promise.resolve([]);
    assert.equal(await store.put("m/a", BYTES, false), true);
});

Deno.test("aReadingThatTakesTooLongFailsAndIsTriedAgain", async () => {
    using _clock = stoppedClock();
    const { files, put } = slowRelay(3);
    const first = put("m/a");
    await files.calls();
    mock.timers.tick(30 * 1000);
    await assert.rejects(first);
    const second = put("m/a");
    assert.deepEqual(await files.calls(), ["list", "list"]);
    await files.letGo();
    assert.equal(await second, true);
});

Deno.test("aReadingThatFailsLateLeavesTheNewerOne", async () => {
    using _clock = stoppedClock();
    const { files, store, put } = slowRelay(2, "m/a");
    const { list } = files;
    files.list = () => new Promise(() => {});
    const first = put("m/a");
    await idle();
    files.list = list;
    store.startDay();
    const second = put("m/b");
    await files.letGo();
    await second;
    mock.timers.tick(30 * 1000);
    await assert.rejects(first);
    assert.equal(await store.isFull(), true);
});

Deno.test("whatIsAskedOfOneBoxIsDoneInTurn", async () => {
    const { files, store, put } = slowRelay(3);
    const asked = [put("m/a"), store.delete("m/a"), put("m/b")];
    await files.letGo("list");
    assert.deepEqual(await files.calls(), ["put m/a", "put m/b"]);
    await files.letGo();
    await Promise.all(asked);
    assert.deepEqual(files.left(), ["m/b"]);
});

Deno.test("aBoxPushedOutWhileItIsWrittenAgainIsGone", async () => {
    const { files, put } = slowRelay(2, "m/a", "m/b");
    const asked = [put("m/c"), put("m/a")];
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, true]);
    assert.deepEqual(files.left(), ["m/b", "m/c"]);
});

Deno.test("twoBoxesThatPushEachOtherOutBothEnd", async () => {
    const { files, put } = slowRelay(1, "m/a");
    // b pushes a out during a's first write, so a's second write makes a new box, before a's old file is removed.
    const asked = ["m/b", "m/a", "m/a"].map(put);
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, true, true]);
    assert.deepEqual(files.left(), ["m/a"]);
});

Deno.test("aNewDayWhileTheListIsReadLosesNothing", async () => {
    const { files, store, put } = slowRelay(3, "m/a", "m/b", "m/c");
    const first = put("m/d");
    await files.calls();
    const listed = files.letGo("list");
    store.startDay();
    await listed;
    const second = put("m/e");
    await files.letGo();
    await Promise.all([first, second]);
    assert.deepEqual(files.left(), ["m/c", "m/d", "m/e"]);
});

Deno.test("aWriteThatNeverEndsStopsNoOtherBox", async () => {
    const { files, store, put } = slowRelay(3, "m/a", "m/b");
    put("m/a");
    await files.letGo("list");
    store.startDay();
    const others = [put("m/c"), store.delete("m/b")];
    await files.letGo("list", "put m/c", "delete m/b");
    await Promise.all(others);
    assert.deepEqual(await files.calls(), ["put m/a"]);
    assert.deepEqual(files.left(), ["m/a", "m/c"]);
});

Deno.test("aWriteThatEndsAfterTheListWasReadAgainTakesItsPlace", async () => {
    const { files, store, put } = slowRelay(3, "m/a", "m/b", "m/c");
    const late = put("m/d");
    await files.letGo("list");
    store.startDay();
    const again = put("m/c");
    await files.letGo("list", "put m/c", "put m/d", "delete m/a");
    await Promise.all([late, again]);
    assert.deepEqual(files.left(), ["m/b", "m/c", "m/d"]);
    const next = put("m/e");
    await files.letGo();
    await next;
    assert.deepEqual(files.left(), ["m/c", "m/d", "m/e"]);
});

Deno.test("aDeletionThatEndsAfterTheListWasReadAgainMakesRoom", async () => {
    const { files, store, put } = slowRelay(3, "m/a", "m/b", "m/c");
    const first = put("m/a");
    await files.letGo("list", "put m/a");
    const late = store.delete("m/b");
    await files.calls();
    store.startDay();
    const again = put("m/c");
    await files.letGo("list", "put m/c", "delete m/b");
    const next = put("m/d");
    await files.letGo();
    await Promise.all([first, late, again, next]);
    assert.deepEqual(files.left(), ["m/a", "m/c", "m/d"]);
});

Deno.test("anAnswerDoesNotWaitForAReadingOrARemoval", async () => {
    const { files, store, put } = slowRelay(3, "m/a", "m/b", "m/c");
    const first = put("m/d");
    await files.letGo("list", "put m/d");
    assert.equal(await first, true);
    assert.deepEqual(await files.calls(), ["delete m/a"]);
    const second = put("m/e");
    await files.calls();
    store.startDay();
    const waits = put("m/c");
    await files.letGo("put m/e");
    assert.equal(await second, true);
    await files.letGo();
    await waits;
    assert.deepEqual(files.left(), ["m/c", "m/d", "m/e"]);
});

Deno.test("aBoxWrittenAnewWhileTheListIsReadIsTheYoungest", async () => {
    const { files, store, put } = slowRelay(2, "m/a", "m/b");
    // c pushes a out during a's first write, so a's second write makes a new box, over a's old file.
    const asked = ["m/c", "m/a", "m/a"].map(put);
    await files.letGo("list", "put m/c", "put m/a");
    store.startDay();
    asked.push(put("m/b"));
    await files.letGo("list");
    await files.letGo();
    await Promise.all(asked);
    assert.deepEqual(files.left(), ["m/a", "m/c"]);
    const next = put("m/d");
    await files.letGo();
    await next;
    assert.deepEqual(files.left(), ["m/a", "m/d"]);
});

Deno.test("aBoxWrittenWhileTheListIsReadHoldsItsPlace", async () => {
    const { files, store, put, refused } = slowRelay(1);
    const late = put("m/late");
    await files.letGo("list");
    store.startDay();
    const past = refused(SHARE + 1);
    await files.letGo("put m/late");
    await files.letGo();
    await late;
    assert.equal(await past, 1);
});

Deno.test("aBoxWrittenDuringAReadingThatFailsTakesOnePlace", async () => {
    using _clock = stoppedClock();
    const { files, store, put, refused } = slowRelay(2);
    const late = put("m/late");
    await files.letGo("list");
    store.startDay();
    const failed = put("m/failed");
    await files.letGo("put m/late");
    await late;
    mock.timers.tick(30 * 1000);
    await assert.rejects(failed);
    const past = refused(SHARE + 2);
    await files.letGo();
    assert.equal(await past, 1);
});

Deno.test("aBoxNotWrittenIsTakenOffTheCountOfItsOwnDay", async () => {
    const { files, store, refused } = slowRelay(1, "m/a");
    const { put } = files;
    const { promise, resolve } = Promise.withResolvers<boolean>();
    files.put = () => promise;
    const yesterday = refused(1);
    await files.letGo("list");
    files.put = put;
    store.startDay();
    const today = refused(SHARE, "today-");
    await files.letGo();
    assert.equal(await today, 0);
    resolve(false);
    assert.equal(await yesterday, 0);
    const next = refused(1, "next-");
    await files.letGo();
    assert.equal(await next, 1);
});
