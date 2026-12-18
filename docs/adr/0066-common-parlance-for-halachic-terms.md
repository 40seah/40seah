# 0066. Common parlance for halachic terms

- Status: Accepted
- Date: 2026-12-18
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md), [0020](0020-status-first-on-today.md),
  [0027](0027-booklet-bedikah-and-shailah-rules.md), [0035](0035-outside-review-display-fixes.md)

## Context

Since the first screens the app had a wording rule: never call the seven days "clean", in any language. English said
"the seven days", Hebrew שבעת הימים and Yiddish די זיבן טעג. The rule lived in AGENTS.md, CONTRIBUTING.md,
`docs/rules/text.md`, the review checklist and a comment at the top of the English strings, and
`StringsTest.theSevenDaysAreNeverCalledClean` failed any text with "clean" or נקיים. No record gave its reason.

People call these days "the seven clean days", שבעה נקיים and די זיבן ריינע טעג. The Yiddish books on taharas
hamishpacha say ריינע טעג, and Daughter of Israel (New York 5719) says "seven clean days". A text that avoids the
usual name reads oddly and is harder to follow.

The status word above the round button said "Separated" (ADR 0020), which in English is also a couple's step toward
divorce. Its Yiddish, אסור, is not how people say it today. The owner decided both on 18 December 2026, and chose
modern everyday Yiddish over the older style of the books.

## Decision

- **Common names.** On-screen text uses the words people use for a halachic term. The seven days are "the seven clean
  days" in English, שבעה נקיים in Hebrew and די זיבן ריינע טעג in Yiddish, in `status_seven_days_begin`,
  `status_caution_hefsek_again`, `calendar_key_seven_days`, `notif_bedikos` and `zman_nightfall_note`. "Day n of 7"
  (`status_day_of_seven`) stays.
- **Apart and Permitted.** The status word is "Apart" in English and אפגעשיידט in Yiddish (`status_separated`); Hebrew
  keeps אסורה. The Shabbos and Yom Tov notification follows (`notify_separated_shabbos`, `notify_separated_yomtov`,
  `notify_separated_part`). Its opposite stays "Permitted", מותרת, מותר, not "clean": during an onah she is apart but
  clean.
- **The rule goes.** AGENTS.md, CONTRIBUTING.md "Wording", `docs/rules/text.md` and the `review-pr` checklist now say
  to use common parlance for halachic terms. `StringsTest` no longer checks for "clean" or נקיים, and the comment at the
  top of `values/strings.xml` is gone. Code names (`PeriodKind.SEVEN_DAYS`, `StatusLine.Separated`) and resource keys
  keep their spelling.

## Consequences

Users see the seven days under their usual name and "Apart" above the button. Nothing stored changes. The
locked-phone rule is unchanged: notifications still say only "Reminder", "Shabbos" or "Yom Tov" until the phone is
unlocked. The Hebrew and Yiddish need a native speaker's check.
