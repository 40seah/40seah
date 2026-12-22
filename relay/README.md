# relay: the sync server

Partner sharing shows a wife's calendar on her husband's phone. Her phone seals it and leaves it here, and his phone
picks it up. The server cannot read it. It keeps each file under the name the phones give it, replaces it whole,
deletes what is not written again in time, and logs nothing.

You can run your own in a container or on your own Cloudflare account. The phones take only an https address.

## In a container, behind your own https

```sh
docker compose -f relay/compose.yaml up -d --build relay
```

It listens on `http://127.0.0.1:8787` and keeps its files in the `fortyseah-relay_data` volume. Put it behind your
own https proxy:

- Turn off the proxy's access log for it. The log would hold the boxes' names, and whoever has a name can replace or
  delete that file, though not read it.
- It answers at `/h/` and `/m/` right under the address. A proxy that serves it under a path strips that path.
- Let a body of 1 MiB through.
- The container does not limit how often it is asked, so set a limit in the proxy.

## On your own Cloudflare account

1. With your domain on Cloudflare, change `pattern` under `routes` in `wrangler.toml` to a name in it.
2. Make an API token from the "Edit Cloudflare Workers" template and put it in `CLOUDFLARE_API_TOKEN` in your shell.
   Never write it in a file.
3. From the repository's root, make the bucket and its two deletion rules, then deploy, with Wrangler in a container:

   ```sh
   wrangler() {
     docker run --rm -it -e CLOUDFLARE_API_TOKEN -e WRANGLER_SEND_METRICS=false -v "$PWD/relay:/src:ro" node:22 \
       sh -c 'cp -r /src /relay && cd /relay && npx -y wrangler@4 "$@"' wrangler "$@"
   }
   wrangler r2 bucket create 40seah-sync
   wrangler r2 bucket lifecycle add 40seah-sync calendars m/ --expire-days 30
   wrangler r2 bucket lifecycle add 40seah-sync pairing h/ --expire-days 1
   wrangler deploy
   ```

4. In the dashboard, set what the table below lists and `wrangler.toml` does not.

| What | Setting |
|---|---|
| Worker | `40seah-sync`, reached only at its custom domain, which makes the DNS record and the certificate. Its `workers.dev` and preview addresses are off, since the limit in front of the Worker covers only your domain. |
| Bucket | `40seah-sync`, private: no public address of any kind |
| Deletion rules | `m/` after 30 days, `h/` after 1 day |
| Rate limiting rule, in front of the Worker | 50 requests in 10 seconds for each internet address, then blocked for 10 seconds |
| Browser Integrity Check | Off. It challenges requests whose User-Agent is missing or unusual, and the app cannot answer a challenge. |
| Bot Fight Mode | Off, for the same reason |
| Request logging | Off |

The Worker itself takes 300 requests a minute from each address and 60 a minute for each name (`wrangler.toml`).
