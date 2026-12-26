import { DAY, diskStore } from "./disk.ts";
import { Forgetting } from "./forgetting.ts";
import { handle } from "./handler.ts";

/** A relay of one's own, its files under [root]. Old files go at the start and then daily. */
export async function serve(root: string, port: number) {
    const files = await diskStore(root);
    const store = new Forgetting(files);
    const sweep = () => files.sweep(Date.now(), store);
    await sweep();
    // A sweep that fails must not stop the server. Unlogged, as the error holds a path; the next day tries again.
    setInterval(() => sweep().catch(() => {}), DAY);
    // Silent, since by default it prints a line when it starts.
    return Deno.serve({ port, onListen: () => {} }, (request) => handle(request, store));
}

/** [serve], but when it cannot start it stops, naming only the kind of error: the message may hold a path. */
export const start = (root: string, port: number) =>
    serve(root, port).catch((error: Error) => {
        console.error(`The relay did not start: ${error.name}`);
        Deno.exit(1);
    });

if (import.meta.main) await start("/data", 8787);
