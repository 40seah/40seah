import { answer, type Store } from "./handler.ts";

/** The most boxes a relay holds, in `h/` and `m/` together, unless the Worker is given another number. */
const MOST_BOXES = 10_000;
/** How many new boxes one group of addresses can make a day while it is full, unless the Worker is given a number. */
const SHARE = 100;
const LONGEST_READING = 30 * 1000;

/** What a host stores: R2, or the disk. A file's [born] is when its box was first written. */
export interface Files {
    get(key: string): ReturnType<Store["get"]>;
    put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean, born: number): Promise<boolean>;
    delete(key: string): Promise<void>;
    list(): Promise<{ key: string; born: number }[]>;
}

/** When each box was first written, by its key, the oldest first. */
type Births = Map<string, number>;

/** A host's files. A new box past [most] takes the place of the one that was first written longest ago. */
export class Forgetting implements Store {
    // Unset until a write needs it, and again when a day begins.
    private listed?: Promise<Births>;
    // How many new boxes are being written. They are not on the list yet, but their places are taken.
    private coming = 0;
    // How many new boxes each group of addresses made today while the relay was full.
    private made = new Map<string, number>();
    // The last work begun on each key.
    private readonly turns = new Map<string, Promise<unknown>>();

    constructor(private readonly files: Files, private readonly most = MOST_BOXES, private readonly share = SHARE) {}

    get(key: string) {
        return this.files.get(key);
    }

    /** Also throws an answer of 429 when [group] is given and has made its share of new boxes. */
    put(key: string, body: Uint8Array<ArrayBuffer>, once: boolean, group?: string) {
        return this.inTurn(key, async () => {
            const boxes = await this.list();
            // No await from here to the write: of many at once, each must see the places that the others took.
            const isNew = !boxes.has(key);
            const born = boxes.get(key) ?? Date.now();
            const uncount = isNew && boxes.size + this.coming >= this.most ? this.count(group) : undefined;
            if (isNew) this.coming++;
            let written = false;
            try {
                written = await this.files.put(key, body, once, born);
                return written;
            } finally {
                if (!written) uncount?.();
                this.follow((listed) => {
                    if (isNew) this.coming--;
                    if (!written || !listed) return;
                    if (isNew) {
                        listed.delete(key); // a reading may have found the file that this one replaced
                        listed.set(key, born);
                    }
                    this.pushOut(listed);
                });
            }
        });
    }

    delete(key: string) {
        return this.deleteIf(key, () => true);
    }

    /** Deletes [key] if [still] holds in its turn, since work begun before may have written it again. */
    deleteIf(key: string, still: () => boolean | Promise<boolean>) {
        return this.inTurn(key, async () => {
            if (!await still()) return;
            await this.files.delete(key);
            this.follow((boxes) => boxes?.delete(key));
        });
    }

    /** Whether every place is taken, as far as the list is read. */
    async isFull() {
        return ((await this.listed)?.size ?? 0) >= this.most;
    }

    /** The counts start again, and the next write reads the list again, without what the host itself deleted. */
    startDay() {
        this.made = new Map();
        this.listed = undefined;
    }

    // Adds a new box to the count of [group], and gives what takes it back.
    private count(group?: string) {
        if (group === undefined) return;
        const made = this.made; // the next day has another
        const before = made.get(group) ?? 0;
        if (before >= this.share) throw answer(429);
        made.set(group, before + 1);
        return () => made.set(group, made.get(group)! - 1);
    }

    // One reading for all who wait. One that fails, or takes too long, is tried again by the next who asks.
    private list() {
        if (this.listed) return this.listed;
        const listed: Promise<Births> = inTime(this.files.list())
            .then((boxes) => new Map(boxes.sort((a, b) => a.born - b.born).map(({ key, born }) => [key, born])));
        listed.catch(() => {
            if (this.listed === listed) this.listed = undefined; // a new day may have begun another
        });
        return this.listed = listed;
    }

    // Has the list follow what was just done to a file, after a reading under way, which may have missed it. The answer
    // does not wait. With no list there is nothing to do: the next reading finds the files as they are.
    private follow(change: (boxes?: Births) => void) {
        if (this.listed) this.listed.then(change, () => change());
        else change();
    }

    // Takes the oldest past the cap off the list.
    private pushOut(boxes: Births) {
        for (const key of boxes.keys().take(Math.max(0, boxes.size - this.most))) {
            boxes.delete(key);
            // Stays if it was written anew meanwhile. One that cannot be deleted is found by the next reading.
            this.deleteIf(key, async () => !(await this.list()).has(key));
        }
    }

    /** Does [work] after all that was begun on [key], so that a late write cannot undo a deletion. */
    private inTurn<T>(key: string, work: () => Promise<T>) {
        const turn = (this.turns.get(key) ?? Promise.resolve()).then(work, work);
        const end = () => {
            if (this.turns.get(key) === turn) this.turns.delete(key);
        };
        this.turns.set(key, turn);
        turn.then(end, end); // also keeps a failure nobody awaits from being an uncaught error
        return turn;
    }
}

// AbortSignal.timeout cannot be cleared, and a pending timer would keep Cloudflare's object awake.
function inTime<T>(reading: Promise<T>) {
    const { promise: late, reject } = Promise.withResolvers<never>();
    const timer = setTimeout(() => reject(new Error("The reading took too long")), LONGEST_READING);
    return Promise.race([reading, late]).finally(() => clearTimeout(timer));
}
