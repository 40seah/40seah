import type { Store } from "./handler.ts";

/** The most boxes a relay holds, in `h/` and `m/` together. */
export const MOST_BOXES = 16_000;

/** What a host stores: R2, or the disk. A file's [born] is when its box was first written. */
export interface Files {
    get(key: string): ReturnType<Store["get"]>;
    put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean, born: number): Promise<boolean>;
    delete(key: string): Promise<void>;
    list(): Promise<{ key: string; born: number }[]>;
}

/** A host's files. A new box past [most] takes the place of the one that was first written longest ago. */
export class Forgetting implements Store {
    // The births by key, the oldest first, or undefined until they are read.
    private boxes?: Map<string, number>;
    private reading?: Promise<void>;
    // The last work begun on each key.
    private readonly turns = new Map<string, Promise<unknown>>();

    constructor(private readonly files: Files, private readonly most = MOST_BOXES) {}

    get(key: string) {
        return this.files.get(key);
    }

    async put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean) {
        while (!this.boxes) await this.read();
        const boxes = this.boxes;
        let removed: Promise<void>[] = [];
        const written = await this.inTurn(key, async () => {
            const known = boxes.get(key);
            const born = known ?? Date.now();
            if (!await this.files.put(key, body, once, born)) return false;
            if (known === undefined) {
                boxes.set(key, born);
                removed = this.pushOut(boxes);
            }
            return true;
        });
        // Not in its own turn: two boxes that push each other out would wait for each other.
        await Promise.all(removed);
        return written;
    }

    async delete(key: string) {
        while (!this.boxes) await this.read();
        const boxes = this.boxes;
        await this.inTurn(key, async () => {
            await this.files.delete(key);
            boxes.delete(key);
        });
    }

    /** Whether writing [key] would make a new box and push another out. */
    async pushesOut(key: string) {
        while (!this.boxes) await this.read();
        return !this.boxes.has(key) && this.isFull();
    }

    async isFull() {
        while (!this.boxes) await this.read();
        return this.boxes.size >= this.most;
    }

    /** Has the next request read the list again, which leaves out what the host itself deleted. */
    readAgain() {
        this.boxes = undefined;
    }

    // One reading for all who wait. Each looks at the list again itself, since what it does next must follow with no
    // await between: else another reading could begin, and miss it.
    private read() {
        return this.reading ??= this.readList().finally(() => this.reading = undefined);
    }

    // Nothing is begun until it is done, and what was under way ends first, so the list misses nothing.
    private async readList() {
        while (this.turns.size > 0) await Promise.allSettled(this.turns.values());
        const list = await this.files.list();
        this.boxes = new Map(list.sort((a, b) => a.born - b.born).map(({ key, born }) => [key, born]));
    }

    // Takes the oldest past the cap off the list at once, then removes their files. The newest is last, so it stays.
    private pushOut(boxes: Map<string, number>) {
        return boxes.keys().take(Math.max(0, boxes.size - this.most)).map((key) => {
            boxes.delete(key);
            const removal = this.inTurn(key, async () => {
                if (!boxes.has(key)) await this.files.delete(key); // else it was written anew meanwhile
            });
            // The new box is written all the same. A file that stays is found when the list is read again.
            return removal.catch(() => {});
        }).toArray();
    }

    /** Does [work] after all that was begun on [key], so that the list changes in the order the files do. */
    private inTurn<T>(key: string, work: () => Promise<T>) {
        const turn = (this.turns.get(key) ?? Promise.resolve()).then(work, work);
        const end = () => {
            if (this.turns.get(key) === turn) this.turns.delete(key);
        };
        this.turns.set(key, turn);
        turn.then(end, end);
        return turn;
    }
}
