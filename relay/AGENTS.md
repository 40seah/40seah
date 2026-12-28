# relay: the sync server, which holds sealed calendars it cannot read

These rules add to the root AGENTS.md, which applies here too. Read each file below before you change a file here.

- @../docs/rules/40seah.md
- @../docs/rules/privacy.md

`src/handler.ts` answers every request, for both hosts: a Cloudflare Worker with R2 (`src/worker.ts`) and a container
with files on disk (`src/server.ts`, `src/disk.ts`). `src/forgetting.ts` stands between it and the files, and drops the
oldest when the relay is full. Installed apps ask exactly what it answers now.

- **No packages,** in the code or the tests: only what Deno holds, `node:` modules and web APIs included.
- **No logs,** in failures too: no name, address or body in a log or an error. A store or a limit that fails answers 500
  with no body, and a server that cannot start logs only the kind of error. The Worker's `observability` stays off.
- **A box's name goes no further than `boxOf`.** It is never in an address, a stored key, a limiter's key or an error.
- **Nothing kept besides the files** but their order, and in the Worker how many new boxes each address group made while
  the relay is full. Both are only in memory.
- **Never refuse because the relay is full,** except past an address group's share. A refusal would shut out
  new couples; a forgotten file is put back by its phone (ADR 0098).
- **No `await` between looking at the list and counting a new box,** or between choosing what to push out and taking it
  off: requests interleave there, in the Durable Object too.
- **Nothing waits for a call that may never end,** except work on the same box, and the container's sweep, which takes
  the boxes one after another. A write has no time limit, since one that ends late could undo a deletion. The list has
  one, and follows each write and deletion when it ends.

Whatever hosts it keeps these:

| Promise | Why |
|---|---|
| A new file replaces the old one whole | He never sees half a calendar |
| After a write, every read gives the new file | An old copy cannot undo stopping |
| The pairing box is written only once, as long as the relay holds it | Nobody can swap her key |
| "No change" is answered without sending the file | Most checks find nothing new |
| A file goes 30 days after its last write, the pairing box after 1 day, or sooner when the relay is full | Nothing is left behind |
| A full relay drops the box that was first written longest ago, and takes the new one | New couples can always begin |

`wrangler.toml` is an example with made-up numbers; it never holds our own server's (docs/rules/privacy.md).

Test with `docker compose -f relay/compose.yaml run --rm test`. To try it from the dev containers, see
[docker/README.md](../docker/README.md).
