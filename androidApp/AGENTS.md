# androidApp: the Android shell

These rules add to the root AGENTS.md, which applies here too.

This module stays a thin wrapper that shows the `ui` screens. Logic goes in the shared modules. Never change
`versionName` or `versionCode` except in a release change the owner asked for (ADR 0050).
