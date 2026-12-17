# 0058. No autofill, so password managers are never offered the export passphrase

- Status: Accepted
- Date: 2026-12-17
- Amends: [0016](0016-backup-export-and-app-lock.md)

## Context

The Export card's passphrase fields now use Material 3's `OutlinedSecureTextField` (through `SecretField` in
`design/.../parts/Fields.kt`), which hides what is typed but for the last letter, as the owner asked. That field marks
itself `ContentType.Password` for autofill. The earlier hand-made field did too, since Compose gives that content type
to any field with `KeyboardType.Password`, so the passphrase was offered to autofill before this change as well. On
the emulator, focusing the new field sent both passphrase fields to Google's autofill service as fillable. With an
account on the phone, a password manager could then offer to save the passphrase and sync it off the phone, to Google,
Samsung or Apple.

The passphrase is the one thing that opens a full copy of the data (ADR 0016), and the app's promise is that nothing
leaves the phone unless the user sends it herself (ADR 0005). The owner decided on 17 December 2026 that no password
manager is offered it.

## Decision

- **The app's window is left out of autofill on Android.** `MainActivity` sets the window's decor view to
  `View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`. Compose's own view always reports itself important for
  autofill, and Compose has no per-field way to turn it off, but Android leaves out every view under a parent that
  excludes its descendants. The whole app is covered: no other field in it is one a password manager should fill.
- **Checked in Android's autofill log.** With `cmd autofill set log_level verbose`, focusing the passphrase field
  before this change listed both fields as fillable (`AutofillableIds: [...]`); after it the list is empty, the
  structure holds no node for them, and no save prompt can follow. Android still opens and closes a session on
  focus, on the phone, with nothing for the service to fill or save.
- **iPhone.** iOS offers its Passwords key above the keyboard on any hidden field, and has no supported way to turn
  that off. It asks to save a password after a sign-in form, which a lone passphrase field is not. Nothing is
  changed there; this is to be checked when the iPhone app is next built on a Mac.

## Consequences

- A user who wants the passphrase in her password manager copies it there herself.
- A new text field anywhere in the app is never offered to autofill on Android. A field that should be, which none
  is today, needs this decision revisited.
- No test covers the window flag: it lives in `androidApp`, which has no tests, and the check is the autofill log
  above.
