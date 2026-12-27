# 0077. English text says Shabbat

- Status: Superseded by [0121](0121-kosherkotlin-first.md)
- Date: 2026-12-20
- Amends: [0066](0066-common-parlance-for-halachic-terms.md)

## Context

The English text said "Shabbos": the weekday list, the zmanim, the notification before Shabbat and its lock-screen
word, the settings and the explanations. The owner asked on 20 December 2026 to say "Shabbat" across the app.

## Decision

- **Shabbat in English.** Every English text says "Shabbat", and "Motzei Shabbat" for the night after it, in
  `design`, `zmanim-ui` and `ui`'s `values/strings.xml`. Hebrew and Yiddish keep שבת and מוצאי שבת.
- **Kept by a test.** `StringsTest.noTextKeepsAWordAdr0066Replaced` fails when English text or the English changelog
  says "Shabbos". AGENTS.md and docs/rules/text.md say it beside the rule for "vest".
- **Names stay.** Resource keys (`shabbos`, `motzei_shabbos`) and code names (`isShabbos`, `DayName.Shabbos`) keep
  their spelling, as the rule for "vest" keeps its keys.

## Consequences

The notification before Shabbat shows "Shabbat" on a locked phone. The changelog of each release from here on says
"Shabbat"; earlier releases' notes did not name it.
