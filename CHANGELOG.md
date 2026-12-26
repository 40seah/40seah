# Changelog

What changed in each release of 40seah, newest first. Each version's section, headed `## <versionName>` and
nothing else, is that release's notes on GitHub; add it on `develop` before releasing (CONTRIBUTING.md), here and
under the same heading in Hebrew in [CHANGELOG.he.md](CHANGELOG.he.md) and in Yiddish in
[CHANGELOG.yi.md](CHANGELOG.yi.md). After an update, the app shows the section's `- ` items in its language. Write
each item on one line, since GitHub shows every line break in release notes and the app reads one line per item.

## 0.1.4

- Check your bedikah reminders: that setting has changed. The app now says nothing about the bedikos of the seven clean days unless you turn on Reminders under Bedikos in Settings; only a bedikah you recorded that does not count is still noted. A bedikah missing on days 2 to 6 no longer says to ask your rav. The phone reminds you of them only if you turn on Notifications there too. The reminder of the bedikah after an onah now goes with Onah start, under Notifications.
- Your calendar can be shown on your husband's phone, with Share with partner in Settings. He can see everything in it, and change nothing.
- Every entry you save is confirmed with its time and city, and a wrong city is corrected right there.
- The app asks to use your approximate location; if you decline, pick a city and everything works.
- Setup has a new look, asks your minhag, and shows the times in your city.
- Times on the day cards, your entries and reminders say which city they are for.
- A short tour plays the app's own screens. It opens once, and Help keeps it.
- Reminders keep coming even when you don't open the app for weeks.
- Help in Settings has How to: short steps for each thing in the app, with a button to where you do it.
- When the phone's time zone changes, the app asks where you are, and says when to ask your rav.
- Undo is gone: Edit is on the confirmation, and Delete asks first.
- A mikvah recorded before nightfall now counts. One saved in an earlier version stays as it was.
- The Custom list is easier to scan: a short name and value for each rule, explained on its own page.
- Report a problem, under About, opens an email to us with your words; if you use an AI app, a prompt there helps you write them.

## 0.1.3

- What's new shows once after an update, and again under Settings, About.
- A Chabad minhag is offered.
- Most open questions take the stricter side until you record your rav's answer.
- After travel, the cycle's times follow where you are.
- Bedikos: tick the days and times your rav told you, like days 1, 4 and 7; Today asks if a ticked day 1 or 7 has none.
- Today shows Shabbat from candle lighting, as people say it.
- More precise rules for bedikos, mikvah night and a vest kavua.

## 0.1.2

- A Welcome screen opens the first run, and Today offers to add past periods afterwards.
- A bell on Today shows the app's notifications again, including ones swiped away.
- Tap an underlined term to see what it means; Settings, Help, Terms lists them all.
- A redesigned Why: tap Today's status word to see today's reasons.
- On Android, the app works on its side, on tablets, foldables and split screen.
- Common names for halachic terms, such as "seven clean days" and "Apart".

## 0.1.1

### Added

- For testers: a Debug mode switch under Settings, Advanced. While it is on, the app keeps a short log on the phone, and "Report a problem" saves a report file to send by hand. The report holds the calendar data, so the page says so before saving. The app sends nothing itself.

### Changed

- Yiddish now reads right to left on Android, as Hebrew does. Before, the Yiddish text was laid out left to right.
- The Minhag card offers Chassidish, Sephardi (R. Ovadia Yosef) and Custom. Shulchan Aruch and R. Mordechai Eliyahu are no longer offered for now; a phone already using one keeps it until it changes to another minhag.
- The list of rules is now only on Custom's page, and choosing Custom starts from the minhag in use, unless Custom was edited before, in which case it returns as it was left.
- The day card no longer has the "What an onah forbids" row. The same text is under Help, Sources.

## 0.1.0

Initial release, for testing.
