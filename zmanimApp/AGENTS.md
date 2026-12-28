# zmanimApp: the zmanim app's Android shell

These rules add to the root AGENTS.md, which applies here too. Read the file below before you change a file here.

- @../docs/rules/privacy.md

This module stays a thin wrapper that shows the `luach-ui` screens. Logic goes in the shared modules. Never add
`INTERNET` or any other permission without the owner's word, and never change `versionName` or `versionCode` except in
a release change the owner asked for.
