import assert from "node:assert/strict";
import { diskStore } from "../src/disk.ts";
import { type Files, Forgetting } from "../src/forgetting.ts";
import { age, broken, HASH, held, NAME, nameOf, onBothHosts, PAIRING, read, status, write } from "./fixtures.ts";

onBothHosts("aNewBoxTakesTheOldestsPlace", async ({ ask }) => {
    for (const label of ["a", "b", "c", "a", "d"]) assert.equal(await write(ask, label), 200);
    assert.deepEqual(await held(ask, "abcd"), ["b", "c", "d"]);
}, 3);

onBothHosts("aBoxDeletedAndWrittenAgainIsTheYoungest", async ({ ask }) => {
    for (const label of ["a", "b", "c"]) await write(ask, label);
    assert.equal(await status(ask("DELETE", "/m", { name: nameOf("a") })), 204);
    for (const label of ["a", "d"]) await write(ask, label);
    assert.deepEqual(await held(ask, "abcd"), ["a", "c", "d"]);
}, 3);

onBothHosts("theNameIsStoredNowhere", async ({ ask, given }) => {
    for (const path of ["/m", "/h"]) {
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
    const labels = Array.from({ length: 200 }, (_, i) => i);
    for (const label of labels) {
        const pairing = label % 2 === 0;
        assert.equal(await write(ask, label, pairing ? PAIRING : "/m"), pairing ? 201 : 200);
    }
    assert.deepEqual(await held(ask, labels), [197, 199]);
    assert.equal(await status(ask("GET", PAIRING, { name: nameOf(198) })), 200);
    assert.equal(await status(ask("GET", PAIRING, { name: nameOf(196) })), 404);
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
    const left = async () => (await files.list()).map(({ key }) => key).sort();
    return { files, store, now, left };
}

Deno.test("aBoxThatWasSweptMakesRoom", async () => {
    const { files, store, now, left } = await agedDisk({ "m/a": 1, "m/b": 31 * 24, "m/c": 1 });
    await files.sweep(now, store);
    await store.put("m/d", BYTES, false);
    assert.deepEqual(await left(), ["m/a", "m/c", "m/d"]);
});

Deno.test("theOrderIsReadBackAtTheStart", async () => {
    const { files, left } = await agedDisk({ "h/a": 1, "m/b": 3, "m/c": 2 });
    await new Forgetting(files, 3).put("m/d", BYTES, false);
    assert.deepEqual(await left(), ["h/a", "m/c", "m/d"]);
});

/** Files in memory, those of [held] from the start, where each call waits until the test lets it go on. */
function slowFiles(...held: string[]) {
    const files = new Set(held);
    const waiting: { call: string; go: () => void }[] = [];
    const wait = (call: string) => new Promise<void>((go) => waiting.push({ call, go }));
    /** The calls that wait, once all else that can run has run. */
    async function calls() {
        await new Promise((idle) => setImmediate(idle));
        return waiting.map(({ call }) => call);
    }
    return {
        files,
        calls,
        /** Lets [most] calls go on, the one that waits longest first, or else all until none is left. */
        async letGo(most = Infinity) {
            for (let gone = 0; gone < most && (await calls()).length > 0; gone++) waiting.shift()!.go();
        },
        get: () => Promise.resolve(null),
        async put(key) {
            await wait(`put ${key}`);
            files.add(key);
            return true;
        },
        async delete(key) {
            await wait(`delete ${key}`);
            files.delete(key);
        },
        async list() {
            await wait("list");
            return Array.from(files, (key, born) => ({ key, born }));
        },
    } satisfies Files & Record<string, unknown>;
}

Deno.test("requestsWhileTheListIsReadShareTheReading", async () => {
    const files = slowFiles("m/a", "m/b", "m/c");
    const store = new Forgetting(files, 3);
    const asked = [store.put("m/d", BYTES, false), store.delete("m/b"), store.pushesOut("m/c")];
    assert.deepEqual(await files.calls(), ["list"]);
    await files.letGo(1);
    assert.deepEqual(await files.calls(), ["put m/d", "delete m/b"]);
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, undefined, false]);
});

Deno.test("aReadingThatFailsIsTriedAgain", async () => {
    const files: Files = { ...broken, put: () => Promise.resolve(true) };
    const store = new Forgetting(files);
    const twoAtOnce = await Promise.allSettled([store.put("m/a", BYTES, false), store.put("m/b", BYTES, false)]);
    assert.deepEqual(twoAtOnce.map((put) => put.status), ["rejected", "rejected"]);
    files.list = () => Promise.resolve([]);
    assert.equal(await store.put("m/a", BYTES, false), true);
});

Deno.test("whatIsAskedOfOneBoxIsDoneInTurn", async () => {
    const files = slowFiles();
    const store = new Forgetting(files);
    await Promise.all([files.letGo(1), store.isFull()]);
    const asked = [store.put("m/a", BYTES, false), store.delete("m/a"), store.put("m/b", BYTES, false)];
    assert.deepEqual(await files.calls(), ["put m/a", "put m/b"]);
    await files.letGo();
    await Promise.all(asked);
    assert.deepEqual([...files.files], ["m/b"]);
});

Deno.test("aBoxPushedOutWhileItIsWrittenAgainIsGone", async () => {
    const files = slowFiles("m/a", "m/b");
    const store = new Forgetting(files, 2);
    const asked = [store.put("m/c", BYTES, false), store.put("m/a", BYTES, false)];
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, true]);
    assert.deepEqual([...files.files], ["m/b", "m/c"]);
    assert.equal(await store.pushesOut("m/a"), true);
});

Deno.test("twoBoxesThatPushEachOtherOutBothEnd", async () => {
    const files = slowFiles("m/a");
    const store = new Forgetting(files, 1);
    // b pushes a out during a's first write, so a's second write makes a new box, before a's old file is removed.
    const asked = ["m/b", "m/a", "m/a"].map((key) => store.put(key, BYTES, false));
    await files.letGo();
    assert.deepEqual(await Promise.all(asked), [true, true, true]);
    assert.deepEqual([...files.files], ["m/a"]);
    assert.equal(await store.pushesOut("m/a"), false);
});

Deno.test("theListIsReadAgainOnlyBetweenWrites", async () => {
    const files = slowFiles("m/a", "m/b", "m/c");
    const store = new Forgetting(files, 3);
    const asked = [store.put("m/d", BYTES, false)];
    await files.letGo(1);
    assert.deepEqual(await files.calls(), ["put m/d"]);
    store.readAgain();
    asked.push(store.put("m/e", BYTES, false));
    assert.deepEqual(await files.calls(), ["put m/d"]);
    await files.letGo(1);
    assert.deepEqual(await files.calls(), ["delete m/a"]);
    await files.letGo(1);
    assert.deepEqual(await files.calls(), ["list"]);
    await files.letGo();
    await Promise.all(asked);
    assert.deepEqual([...files.files], ["m/c", "m/d", "m/e"]);
});
