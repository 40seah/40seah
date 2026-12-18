# 0066. Common parlance for halachic terms

- Status: Accepted
- Date: 2026-12-18

## Context

Since the first screens the app had a wording rule: never call the seven days "clean", in any language. English said
"the seven days", Hebrew שבעת הימים and Yiddish די זיבן טעג. The rule lived in AGENTS.md, CONTRIBUTING.md,
`docs/rules/text.md`, the review checklist and a comment at the top of the English strings, and
`StringsTest.theSevenDaysAreNeverCalledClean` failed any text with "clean" or נקיים. No record gave its reason.

Women and rabbonim call these days שבעה נקיים, "the seven clean days" and די זיבן ריינע טעג. A text that avoids the
common name reads as odd and is harder to understand. The owner decided on 18 December 2026 to drop the rule and use
common parlance for halachic terms instead.

## Decision

- **Common names.** On-screen text uses the words people use for a halachic term. The seven days are "the seven clean
  days" in English, שבעה נקיים in Hebrew and די זיבן ריינע טעג in Yiddish, in `status_seven_days_begin`,
  `status_caution_hefsek_again`, `calendar_key_seven_days`, `notif_bedikos` and `zman_nightfall_note`. "Day n of 7"
  (`status_day_of_seven`) stays as it is.
- **The rule goes.** AGENTS.md, CONTRIBUTING.md "Wording", `docs/rules/text.md` and the `review-pr` checklist now say
  to use common parlance for halachic terms. `StringsTest` no longer checks for "clean" or נקיים, and the comment at the
  top of `values/strings.xml` is gone. Code names (`PeriodKind.SEVEN_DAYS`, `Tint.SEVEN_DAYS`) and resource keys keep
  their spelling.

## Consequences

Users see the seven days under their usual name in all three languages. Nothing stored changes. The locked-phone rule
is unchanged: notifications still say only "Reminder" or "Shabbos" until the phone is unlocked, so no common name
shows there. The Hebrew and Yiddish need a native speaker's check.
