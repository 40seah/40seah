// Run by handler_test.ts to hear all the server prints: it starts, fails in the ways it can, and stops.
import { serve } from "../src/server.ts";
import { NAME } from "./fixtures.ts";

const root = Deno.args[0];
const server = await serve(root, 0);
const { port } = server.addr;
const url = `http://127.0.0.1:${port}/m/${NAME}`;

// An upload that stops half way.
const connection = await Deno.connect({ port });
const half = `PUT /m/${NAME} HTTP/1.1\r\nHost: relay\r\nContent-Length: 9\r\n\r\nhalf`;
await connection.write(new TextEncoder().encode(half));
connection.close();

// A disk that will not take the file.
await Deno.chmod(`${root}/m`, 0o500);
const answer = await fetch(url, { method: "PUT", body: "calendar" });
if (answer.status !== 500) throw new Error(`answered ${answer.status}`);
await answer.body?.cancel();

await server.shutdown();
Deno.exit();
