# 0095. Anyone can report a problem by email

- Status: Accepted
- Date: 2026-12-24
- Amends: [0049](0049-bug-reports-for-testers.md)

## Context

Report a problem showed only in debug mode, under Advanced, and could only save a file with the whole calendar in it.
Everyone else had About's link to the public GitHub issues, which most people will not use and where a private detail
is easily posted by mistake. Many people now ask an AI to help them write, and the app's code is public, so an AI can
read it and turn "the day is wrong" into a report that says what to look at. The owner decided on 24 December 2026 to
open the page to everyone, to offer a prompt for such an AI, and to take reports at help@40seah.org.

## Decision

- **One page, from About.** About's row opens Report a problem (`ReportPage`) for everyone. Advanced holds only the
  Debug mode switch.
- **By email, from her own email app.** `ReportedApp.mail` makes a `mailto:` link to help@40seah.org with her words, the
  app's version and language and the phone's model and system, and nothing from the calendar. She sees it all and sends
  it herself. The app still makes no network call and needs no new permission.
- **An AI helps only if she wants it.** The page holds a prompt in a field, in the app's language. She adds her problem
  at its top and copies it (`textCopier`), marked sensitive so Android does not show it on screen. It tells the AI to
  read the code of her version first, to ask what is missing, to say so when the app works as intended, and to write the
  report in English. It tells the AI not to ask for names or real dates and not to rule on halacha. The app names no AI,
  opens none and sends nothing to one, and the page says that what she types there goes to that AI's company.
- **GitHub stays**, on the same page, with a line saying that anyone can read what is posted there.
- **The full report** of ADR 0049 is unchanged, on this page while debug mode is on.
- The prompt is 40seah's text, in `ui`, since the shared `diagnostics` module may not say what an app is for (ADR 0039).

## Consequences

The privacy policy describes the email and the prompt. Someone reads help@40seah.org, and a report there is kept and
deleted as ADR 0049 says. On an Android phone with no email app the page says so and gives the address; iOS does not
tell the app, but the address is on the page either way. A report written with an AI may guess wrongly at a cause; the
prompt has it marked as a guess.
