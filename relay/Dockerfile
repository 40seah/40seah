# The tests run in this stage, on the worktree's relay/.
# Deno is pinned by version and digest, and Dependabot offers newer ones.
FROM denoland/deno:alpine-2.9.10@sha256:680ec22f2d0d183a2eb33bec35370a3177e05eceb71f22795e6b7b881d67ba38 AS deno

FROM deno
# Made as this user's, so a new volume on /data starts that way.
RUN install -d -o deno -g deno /data
COPY src/ /relay/
USER deno
CMD ["run", "--no-prompt", "--allow-net=0.0.0.0:8787", "--allow-read=/data", "--allow-write=/data", "/relay/server.ts"]
