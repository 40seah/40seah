import { DAY, diskStore } from "./disk.ts";
import { handle } from "./handler.ts";

/** A relay of one's own, its files under [root]. Old files go at the start and then daily. */
export async function serve(root: string, port: number) {
    const store = await diskStore(root);
    const sweep = () => store.sweep(Date.now());
    await sweep();
    setInterval(sweep, DAY);
    // Silent, since by default it prints a line when it starts.
    return Deno.serve({ port, onListen: () => {} }, (request) => handle(request, store));
}

if (import.meta.main) await serve("/data", 8787);
