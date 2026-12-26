# 0005. Privacy: no accounts and a minimal attack surface

- Status: Accepted, amended by [0102](0102-her-calendar-on-his-phone-read-only.md)
- Date: 2026-12-11

## Context

The app records intimate information. The safest data is data that never leaves the phone.

## Decision

No sign-in, accounts, email or personal information leaves the phone. No analytics, crash reporting or third-party SDKs. Notifications reveal nothing until the phone is unlocked. Opt-in app lock and encrypted export are in the MVP. Backup is opt-in and uses Google's or Apple's own service, only where it is end-to-end encrypted. Release signing keys never enter the repository.

## Consequences

Some convenience is lost (no cloud account, no server-side recovery). Partner sharing, after the MVP, uses an end-to-end encrypted relay with in-person QR pairing (ADR 0051).
