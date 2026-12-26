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
- The container does not limit how often it is asked, so set a limit in the proxy. It holds at most 16,000 files, and a
  new one then takes the place of the one first written longest ago. The phones put back what they still need.

If it cannot use its folder or its port, it does not start, and logs one line that names only the kind of error.

## On your own Cloudflare account

1. With your domain on Cloudflare, change `pattern` under `routes` in `wrangler.toml` to a name in it.
2. Make an API token from the "Edit Cloudflare Workers" template. Limit it to this one account and this one zone, and
   give it an end date. Put it in `CLOUDFLARE_API_TOKEN` in your shell, never in a file, and delete it in the dashboard
   once you have deployed.
3. From the repository's root, make the bucket and its two deletion rules, then deploy, with Wrangler in a container:

   ```sh
   wrangler() {
     docker run --rm -it -e CLOUDFLARE_API_TOKEN -e WRANGLER_SEND_METRICS=false -v "$PWD/relay:/src:ro" \
       node:22.24.0@sha256:9e8b1147e80ab337b0f2f41bfac690fea276ca07260da6131096cee403152d63 \
       sh -c 'cp -r /src /relay && cd /relay && npx -y wrangler@4.177.0 "$@"' wrangler "$@"
   }
   wrangler r2 bucket create 40seah-sync
   wrangler r2 bucket lifecycle add 40seah-sync calendars m/ --expire-days 30
   wrangler r2 bucket lifecycle add 40seah-sync pairing h/ --expire-days 1
   wrangler deploy
   ```

4. The first three rows below are set by now. Set the other five in the Cloudflare dashboard, under the menus they name.

| What | Where | Setting |
|---|---|---|
| Worker | `wrangler.toml` | `40seah-sync`, reached only at its custom domain, which makes the DNS record and the certificate. Its `workers.dev` and preview addresses are off, since the limit in front of the Worker covers only your domain. |
| Bucket | step 3 | `40seah-sync`, private: no public address of any kind |
| Deletion rules | step 3 | `m/` after 30 days, `h/` after 1 day |
| Custom rule, in front of the Worker | Security, Security rules, Create rule, Custom rules | Block, with the expression below and your own address in it. It keeps out crawlers, not people: the User-Agent is in the app's public code. |
| Rate limiting rule, in front of the Worker | Security, Security rules, Create rule, Rate limiting rules | When URI Path equals `/h` or `/m`, counted by IP: more than 50 requests in 10 seconds are blocked for 10 seconds. The free plan's one rule cannot match a host name. |
| Browser Integrity Check | Security, Settings | Off. It challenges requests whose User-Agent is missing or unusual, and the app cannot answer a challenge. |
| Bot Fight Mode | Security, Settings | Off, for the same reason. It goes off for the whole domain, since no exception can be made for one address. |
| Budget alert | Manage Account, Billing, Billable Usage, Create budget alert | A small amount. It emails you and stops nothing. |

The custom rule's expression:

```
http.host eq "sync.42seah.org" and (
  http.user_agent ne "LdhUFrWBcyD5ziwHyNGf"
  or not http.request.uri.path in {"/m" "/h"}
)
```

**Request logging stays off.** `wrangler.toml` turns Workers Logs off. Make no Logpush job, and do not run
`wrangler tail` or open the Worker's live logs while phones use it. Cloudflare's own record of requests (Security
Analytics and Security Events) cannot be turned off, on any plan. It holds the internet address, time, size and path of
requests for about a month, and no box's name: that is in a header, and R2's metrics hold only hashes.

**Limits and cost.** The Worker takes 300 requests a minute from each IPv4 address or IPv6 /48, and 60 a minute for
each name (`wrangler.toml`). It holds at most 16,000 files of at most 256 KiB, so at most 4.2 GB. While it is full, each
new file takes the place of the oldest, and one address group (an IPv4 /24 or an IPv6 /48) can make 300 new files a day.
A new file still being written already counts as held. One Durable Object takes every write and deletion and keeps the
order and those counts in its memory. It stores nothing, and `wrangler deploy` makes it.

The free plan allows 100,000 requests a day, and past that they fail until midnight UTC; a single address within these
limits can use them up in under six hours. R2 use beyond its free amount each month is charged, which is what the budget
alert is for.
