// Run by handler_test.ts to hear all the server prints: it starts, fails in the ways it can, and stops.
import { start } from "../src/server.ts";
import { NAME } from "./fixtures.ts";

const root = Deno.args[0];
const server = await start(root, 0);
const { port } = server.addr;

// An upload that stops half way.
const connection = await Deno.connect({ port });
const half = ["PUT /m HTTP/1.1", "Host: relay", `Sync-Box-Key: ${NAME}`, "Content-Length: 9", "", "half"];
await connection.write(new TextEncoder().encode(half.join("\r\n")));
connection.close();

// A disk that will not take the file.
await Deno.chmod(`${root}/m`, 0o500);
const headers = { "Sync-Box-Key": NAME };
const answer = await fetch(`http://127.0.0.1:${port}/m`, { method: "PUT", headers, body: "calendar" });
if (answer.status !== 500) throw new Error(`answered ${answer.status}`);
await answer.body?.cancel();

await server.shutdown();
Deno.exit();
