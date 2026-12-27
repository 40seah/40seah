# 0089. Yiddish in everyday spoken words, from one word list

- Status: Accepted; amended by [0119](0119-a-reviewer-for-each-part-of-the-app.md)
- Date: 2026-12-21
- Amends: [0066](0066-common-parlance-for-halachic-terms.md)

## Context

ADR 0066 chose everyday Yiddish for halachic terms, but the rest of the Yiddish text kept literary, YIVO and
Germanized words that readers do not say, and some they do not know: איינשטעלונגען for the settings, טעקע for a
file, באריכט for a report, מאדע, ים־שפיגל. Spellings differed from string to string (וויפל and וויפיל, נאנט and
נאענט), and דאטום and רעקארד took both genders. The Yiddish terms were listed in `docs/rules/text.md`, and a few
replaced words in a list inside `StringsTest`. The owner, a Yiddish speaker, replaced these words on 21 December
2026 and asked for one place that says which Yiddish words to use.

## Decision

- **Spoken words.** The app's Yiddish is what people speak today in Chassidish homes. Where people say the English
  word, the text says it in Yiddish letters: סעטינגס, אפדעיט, פייל, רעפארט, קענסל, מאוד, סי לעוועל.
- **One word list.** `docs/rules/yiddish.md` holds every Yiddish word choice, the halachic terms of ADR 0066
  included, one row each with what to write and what never to write, and one spelling and gender for each word.
  `docs/rules/text.md` no longer lists Yiddish words, and AGENTS.md has every agent read the list before writing
  any Yiddish. CONTRIBUTING.md and the `review-pr` checklist point to it.
- **Kept by a test.** `StringsTest.noYiddishTextUsesAWordTheRulesForbid` reads the list's Never column and fails
  when a Yiddish string or `CHANGELOG.yi.md` has one of its words at the start of a word. A word wrong only in one
  sense, such as ווערט for a value, carries that sense in brackets and is left to reviewers.
  `noTextKeepsAWordAdr0066Replaced` keeps only the English and Hebrew lists.
- **Names stay.** Resource keys and code names keep their spelling.

## Consequences

Yiddish readers see the words they use, and the earlier releases' Yiddish notes now use them too. A new Yiddish
word not on the list is written as people say it and named in the pull request for the owner to check; the owner's
choice is added to the list in the same change. The vest kavua texts that ADR 0066 left open now say סדר for a
pattern and האלט for one in effect. The wording still needs a native speaker's check before release.
