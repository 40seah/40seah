# relay: the sync server

Partner sharing shows a wife's calendar on her husband's phone. Her phone seals it and leaves it here, and his phone
picks it up. The server cannot read it. It keeps each file under a hash of the name the phones give it, replaces
it whole, deletes what is not written again in time, drops the oldest when it is full, and logs nothing.

You can run your own in a container or on your own Cloudflare account. The phones take only an https address.

## In a container, behind your own https

```sh
docker compose -f relay/compose.yaml up -d --build relay
```

It listens on `http://127.0.0.1:8787` and keeps its files in the `fortyseah-relay_data` volume. Put it behind your
own https proxy:

- Turn off the proxy's access log for it. The log would hold internet addresses and times. It would not hold a box's
  name, which is in the header `Sync-Box-Key`, unless the proxy is set to log headers.
- It answers at `/h` and `/m` right under the address. A proxy that serves it under a path strips that path.
- Let a body of 256 KiB through.
- The container does not limit how often it is asked, so set a limit in the proxy. When it is full
  (`MOST_BOXES` in `src/forgetting.ts`), a new file takes the place of the one first written longest ago. The phones put
  back what they still need.

If it cannot use its folder or its port, it does not start, and logs one line that names only the kind of error.

## On your own Cloudflare account

`wrangler.toml` is an example. Yours stays outside the repository, so that your limits are never published.

1. With your domain on Cloudflare, turn on R2, and open Workers & Pages once in the dashboard, which a first
   deploy needs. Copy `relay/wrangler.toml` to `~/sync-relay.toml`, and in the copy change `pattern` to a name in your
   domain, and set the limits.
2. Make an API token from the "Edit Cloudflare Workers" template. Limit it to this one account and this one zone, and
   give it an end date. Of its account permissions only Workers Scripts and Workers R2 Storage (both Edit) and Account
   Settings (Read) are needed. Put it in `CLOUDFLARE_API_TOKEN` in your shell, never in a file, and delete it in the
   dashboard once you have deployed.
3. From the repository's root, make the bucket and its two deletion rules, then deploy, with Wrangler in a container:

   ```sh
   wrangler() {
     docker run --rm -it -e CLOUDFLARE_API_TOKEN -e WRANGLER_SEND_METRICS=false -v "$PWD/relay:/src:ro" \
       -v "$HOME/sync-relay.toml:/src/wrangler.toml:ro" \
       node:22.24.0@sha256:9e8b1147e80ab337b0f2f41bfac690fea276ca07260da6131096cee403152d63 \
       sh -c 'cp -r /src /relay && cd /relay && npx -y wrangler@4.177.0 "$@"' wrangler "$@"
   }
   wrangler r2 bucket create sync-relay
   wrangler r2 bucket lifecycle add sync-relay calendars m/ --expire-days 30
   wrangler r2 bucket lifecycle add sync-relay pairing h/ --expire-days 1
   wrangler deploy
   ```

4. In the dashboard, set what protects your own server and a budget alert. The phones are not browsers, so nothing in
   front of the server may ask them to pass a browser check.

The bucket stays private, with no public address. Request logging stays off: `wrangler.toml` turns Workers Logs off.
Make no Logpush job, and do not run `wrangler tail` or open the Worker's live logs while phones use it. Cloudflare's own
record of requests cannot be turned off. It holds the internet address, time, size and path of requests for about a
month, and no box's name: that is in a header, and R2's metrics hold only hashes.

After a later deploy the old version can go on for some minutes.
