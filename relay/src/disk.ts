import { createHash } from "node:crypto";
import { dirname } from "node:path";
import type { Files, Forgetting } from "./forgetting.ts";

export const DAY = 24 * 60 * 60 * 1000;
// How long a file is kept after its last write, as the bucket's deletion rules have it (README.md).
const KEPT = { h: DAY, m: 30 * DAY };

function missing(error: unknown): null {
    if (error instanceof Deno.errors.NotFound) return null;
    throw error;
}

// To the disk before going on: a power cut then leaves a written file whole and a deleted one gone.
async function sync(path: string) {
    using file = await Deno.open(path);
    await file.sync();
}

const written = async (path: string) => (await Deno.stat(path)).mtime!.getTime();

/** Files on disk: one under [root] for each box, its tag a hash of what it holds. */
export async function diskStore(root: string) {
    for (const box in KEPT) await Deno.mkdir(`${root}/${box}`, { recursive: true });
    return {
        async get(key) {
            const body = await Deno.readFile(`${root}/${key}`).catch(missing);
            return body && { body, etag: `"${createHash("sha256").update(body).digest("hex")}"` };
        },
        async put(key, body, once) {
            const path = `${root}/${key}`;
            // No box's key has a ".", so a file left here by a crash is never served, and the sweep takes it.
            const temp = await Deno.makeTempFile({ dir: dirname(path), suffix: ".tmp" });
            try {
                await Deno.writeFile(temp, body);
                await sync(temp);
                // A rename replaces the old file whole; a link fails when the name is taken.
                await (once ? Deno.link : Deno.rename)(temp, path);
                await sync(dirname(path));
                return true;
            } catch (error) {
                if (error instanceof Deno.errors.AlreadyExists) return false;
                throw error;
            } finally {
                await Deno.remove(temp).catch(missing);
            }
        },
        async delete(key) {
            const path = `${root}/${key}`;
            await Deno.remove(path).catch(missing);
            await sync(dirname(path));
        },
        // A file's own time stands for its birth, so after a restart the order is by last write.
        async list() {
            const boxes = [];
            for (const box in KEPT) {
                for await (const { name } of Deno.readDir(`${root}/${box}`)) {
                    if (name.includes(".")) continue;
                    const key = `${box}/${name}`;
                    const born = await written(`${root}/${key}`).catch(missing);
                    if (born !== null) boxes.push({ key, born }); // or deleted since the folder was read
                }
            }
            return boxes;
        },
        /** Deletes from [store], which is over these files, each one that is past its time at [now]. */
        async sweep(now: number, store: Pick<Forgetting, "deleteIf">) {
            for (const [box, kept] of Object.entries(KEPT)) {
                for await (const { name } of Deno.readDir(`${root}/${box}`)) {
                    const key = `${box}/${name}`;
                    const old = async () => await written(`${root}/${key}`) < now - kept;
                    // Unlogged, as the error would name the box; a file that stays is tried again.
                    await store.deleteIf(key, old).catch(() => {});
                }
            }
        },
    } satisfies Files & Record<"sweep", unknown>;
}
