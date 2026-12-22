# relay: the sync server, which holds sealed calendars it cannot read

These rules add to the root AGENTS.md, which applies here too. Read the file below before you change a file here.

- @../docs/rules/privacy.md

`src/handler.ts` answers every request, for both hosts: a Cloudflare Worker with R2 (`src/worker.ts`) and a container
with files on disk (`src/server.ts`, `src/disk.ts`). Installed apps ask exactly what it answers now.

- **No packages,** in the code or the tests: only what Deno holds, `node:` modules and web APIs included.
- **No logs,** in failures too: no name, address or body in a log or an error. A store or a limit that fails answers 500
  with no body, and a server that cannot start logs only the kind of error. The Worker's `observability` stays off, and
  neither host keeps other state.

Whatever hosts it keeps these:

| Promise | Why |
|---|---|
| A new file replaces the old one whole | He never sees half a calendar |
| After a write, every read gives the new file | An old copy cannot undo stopping |
| The pairing box is written only once | Nobody can swap her key |
| "No change" is answered without sending the file | Most checks find nothing new |
| A file goes 30 days after its last write, the pairing box after 1 day | Nothing is left behind |

Test with `docker compose -f relay/compose.yaml run --rm test`. To try it from the dev containers, see
[docker/README.md](../docker/README.md).
