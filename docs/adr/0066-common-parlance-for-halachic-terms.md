# 0066. Common parlance for halachic terms

- Status: Accepted, amended by [0077](0077-shabbat-in-english-text.md), [0089](0089-yiddish-in-everyday-spoken-words.md), [0119](0119-a-reviewer-for-each-kind-of-fault.md), [0121](0121-kosherkotlin-first.md),
  [0137](0137-the-agent-files-are-for-two-apps.md), [0155](0155-daily-learning-beyond-the-daf.md)
- Date: 2026-12-18
- Amends: [0015](0015-calendar-settings-first-run-and-reminders.md), [0020](0020-status-first-on-today.md),
  [0027](0027-booklet-bedikah-and-shailah-rules.md), [0035](0035-outside-review-display-fixes.md)

## Context

Since the first screens the app had a wording rule: never call the seven days "clean", in any language. English said
"the seven days", Hebrew שבעת הימים and Yiddish די זיבן טעג. The rule lived in AGENTS.md, CONTRIBUTING.md,
`docs/rules/text.md`, the review checklist and a comment at the top of the English strings, and
`StringsTest.theSevenDaysAreNeverCalledClean` failed any text with "clean" or נקיים. No record gave its reason.

People call these days "the seven clean days", שבעה נקיים and די זיבן ריינע טעג, and so does every English guide
checked: Daughter of Israel (New York 5719), R. Moishe Sternbuch's Laws of Jewish Family Life (1975) and Halichos Bas
Yisrael in English (1985). A text that avoids the usual name reads oddly and is harder to follow.

The owner then went through every term the app shows outside Settings, one by one, in all three languages, on 18
December 2026. The status word "Separated" (ADR 0020) is also a couple's step toward divorce. The Yiddish books on
taharas hamishpacha write an older style that today's readers do not speak, so the owner chose everyday Yiddish over
them.

## Decision

- **Common names.** On-screen text uses the words people use for a halachic term. The seven days are "the seven clean
  days", שבעה נקיים and די זיבן ריינע טעג (`status_seven_days_begin`, `status_caution_hefsek_again`,
  `calendar_key_seven_days`, `notif_bedikos`, `zman_nightfall_note`). "Day n of 7" stays.
- **Apart and Permitted.** The status word is "Apart" and אפגעשיידט (`status_separated` and the Shabbos and Yom Tov
  lines `notify_separated_*`); Hebrew keeps אסורה. Its opposite stays "Permitted", מותרת, מותר, not "clean": during an
  onah she is apart but clean.
- **Postponed.** A mikvah night put off for an onah, and a Tisha B'Av put off to Sunday, are "postponed" in English and
  אפגעשטופט in Yiddish, the word the English guides use (Sternbuch p. 23); Hebrew keeps נדחה.
- **English.** "Vestos paused", not "Predictions paused"; the welcome line says "family purity"; the missing-bedikah
  warning ends "ask your rav" like the others. Kept after review: Sighting, Hefsek, Bedikah, Mikvah, Shailah, onah
  (plural "onahs"), vestos, onah beinonis, haflagah, yom hachodesh, vest kavua, Or Zarua, bein hashmashos, "Hebrew
  date", Minhag, and plain English for the times (Dawn, Sunrise, Midday, Sunset, Nightfall). Bein hashmashos may change
  once it is settled how the explanations open: under the Chassidish preset its warning covers only Rabbeinu Tam's bein
  hashmashos, so "between sunset and nightfall" would be wrong there.
- **Hebrew.** Modern spelling without nekudos (ראייה; a vav doubled after a prefix, לווסת, הווסתות), except נדה,
  written as in the sefarim; "tonight" is הלילה ליל טבילה; the missing-bedikah warning ends יש לשאול רב like the rest.
- **Yiddish.** זי האט געזעהן or זעהט בלוט in a sentence (זעהן spelled with ה) and ראיה on labels and in rules; הפסק טהרה
  and ליל טבילה in full everywhere; היינט ליל טבילה; פלעק for a stain; אידיש, not העברעיש or יידיש, for the calendar; נץ
  החמה; ליכט צינדן.
- **The rule goes.** AGENTS.md, CONTRIBUTING.md "Wording", `docs/rules/text.md` and the `review-pr` checklist now say to
  use common parlance, and `docs/rules/text.md` lists the terms above. `StringsTest` no longer checks for "clean" or
  נקיים; `noTextKeepsAWordAdr0066Replaced` fails a text that keeps a replaced word. Code names (`PeriodKind.SEVEN_DAYS`,
  `StatusLine.Separated`) and resource keys keep their spelling.

## Consequences

Users see the usual names in all three languages. Nothing stored changes. The locked-phone rule is unchanged:
notifications still say only "Reminder", "Shabbos" or "Yom Tov" until the phone is unlocked. The vest kavua texts in
Yiddish are not settled yet. The Hebrew and Yiddish need a native speaker's check.
