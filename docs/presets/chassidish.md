# Chassidish preset: the shitos chosen, and who holds what

The Chassidish preset follows R. Asher Anshil Scher, בנה ביתך (Bneh Beisecha), cited by siman:seif. For each rule: the
value chosen, who holds it, and who holds otherwise, with the key of its Custom setting. Every rule here where someone
holds otherwise is a Custom setting (`PresetsDocTest` checks the keys against `SettingsCodec.rules`, and that each
value names, in code, the option the preset has). This list is the source for the in-app explanations to be written
once all presets are done. Decided in [ADR 0041](../adr/0041-presets-as-layers-bneh-beisecha.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only). Abbreviations: BB = בנה ביתך; SA =
Shulchan Aruch YD; SAH = Shulchan Aruch Harav YD; OH = Oitzer Halachos (R. A. Tz. Friedman); Agurah = Agurah
B'ohalecha (R. Y. Y. Neiman, Belz Montreal); Sugah = Sugah Bashoshanim (Belz); Megged = Megged Chadash, Taharah (Belz);
Chayei Halevi = R. Y. Wosner (Skver); ROY = R. Ovadia Yosef, Taharas Habayis; RME = R. Mordechai Eliyahu, Darchei
Taharah.

## Onah beinonis

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Which days | `vestos.onah-beinonis-days` | Days 30 and 31 (`DAYS_30_AND_31`) | BB 8:13 ("ואנו נוהגין לחוש ... ליום ל' וליום ל"א"); OH 189:3; Agurah 189:1; Sugah 31:2; Megged 189:13; Chayei Halevi 189:1 | Day 30 only: SA 189:1; SAH 189 s.k. 1; ROY 2:6 (day 31 "אין מנהגינו כן"); RME 7:10. The date only: Shach 189:1, 189:30. Day 30 and the date: Taz 189:14, 17; Bach; Perishah; Chochmas Adam 112:5. Day 31: Chavas Daas biurim 189:12; Igros Moshe YD 3:50 (day 31, day 30 too after a short month); Kitzur SA 155 |
| How long | `vestos.onah-beinonis-length` | Night and day (24 hours) on each, whatever the onset (`NIGHT_AND_DAY`) | BB 9:7 ("תמיד צריכה לחוש לכ"ד שעות של יום ל', וכ"ד שעות של יום ל"א, ואין הטעם משום עונת אור זרוע"); OH 189:3 to 4; Agurah 189:1; Sugah 31:3; Megged 189:1; Chayei Halevi (day 30); SAH 189 s.k. 1 (day 30); Pleisi 189:15 ("כל הלילה ויום אסור"); Shiurei Shevet Halevi, Chut Shani ("ונוהגין להחמיר"), Divrei Yatziv YD 72 | One onah, the sighting's: SA 184:2 with 189:1; Sidrei Taharah 189:31; ROY 2:6; RME 6:5; R. Meir Amsel (המאור 249, 251). SAH Kuntres Acharon: "אין למחות ביד המקילין" |
| The day of day 29 after a night onset | `vestos.onah-before-beinonis` | Not kept (`NEVER`) | R. Y. C. M. Friedman, Satmar dayan (BB 9:8); Klausenburg (Divrei Yatziv YD 72; Nitei Gavriel 92 n. 37) | Kept after a night onset: the Pupa Rav's glosses (BB 9 n. 10); OH 184:4 n. 21 (OCR only); Sugah 31:3. Kept after any onset ("ה' עונות"): Agurah 189:1, from his teachers. BB 9:8 brings both and does not decide |
| Long cycles | `vestos.long-cycles` | Always kept; only a vest kavua exempts (`ALWAYS_KEPT`) | BB 8:15 ("וכן נקטינן להלכה שלא נעקר העו"ב רק בקבעה לה וסת"); Shevet Halevi 4:101; Chut Shani | Exempt after three longer cycles: Igros Moshe YD 3:46 anaf 1 (following Sidrei Taharah 189:20, "כיון שג"פ ראתה אחר שלשים"; see YD 2:72); ROY (Yalkut Taharah: three; Taharas Habayis gives no number). When 2 or more days from day 30: RME 7:19 |
| Bedikah | `vestos.beinonis-bedikah-days` | On day 30 and on day 31; she stays separated until it is done; he asks her before relations (`DAYS_30_AND_31`) | BB 11:1 ("נוהג בו פרישה ובדיקה"), 11:12; SA 189:4 ("דינה כוסת קבוע"); SAH 189 s.k. 1 (day 30, "בו ביום") | The booklet and ADR 0027: day 30 only |
| When the bedikah is done | `vestos.beinonis-bedikah` | Once on each of days 30 and 31, in the day onah, before sunset (chosen default) (`ONCE_IN_DAY_ONAH`) | SAH 189 s.k. 1: "וגם צריכה לבדוק עצמה בו ביום לכתחלה" | Not stated in BB. A Chabad guide (Mivtza Taharas Hamishpacha) puts it near sunset (website, not checked in print) |

## Or Zarua (the onah before the vest)

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| For which vestos | `vestos.or-zarua-vestos` | Every vest, kavua or not (`EVERY_VEST`) | BB 9:4 to 5 ("שחייבים"); OH 184:4; Agurah 184:2 ("נוהגים להחמיר"); Sugah 31:1 ("מנהגנו להחמיר ... אפילו בוסת שאינו קבוע"); Megged 184:2; Chayei Halevi 184:4 to 5; Shach 184:7; Bach (as a stringency); Ben Ish Chai, Tzav 1 | Not kept: SA 184:2; Beis Yosef; Taz 184:2; Kreisi Upleisi 184:4; Chavas Daas biurim 184:3; Aruch Hashulchan 184:20; ROY 2:1; Chabad (Taharah Kehalachah 24:8). Kavua only, with the onah before onah beinonis always kept (`vestos.onah-before-beinonis`): RME 6:2 to 5 ("ראוי"). Kavua only: Teshuras Shai 275 (in BB 9 n. ו) |
| Before carried-over vestos | `vestos.or-zarua-carried-over` | Kept (`KEPT`) | BB 9:10, "מפי גדולי הוראה" | "Some rule" not (BB 9:10) |
| On mikvah night | `vestos.or-zarua-on-mikvah-night` | Ask a rav; mikvah night stays (`ASK_RAV`) | BB 18:6, 11:13; OH 184:4 (a rav may permit) | Not waived: Agurah (pos 67, "וכן המנהג להחמיר"). Waived: Megged 184:2 ("שפיר מקילין"). Maharsham lenient, Chasam Sofer stringent (BB 18 notes) |

## Mikvah night

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| After Shabbos or Yom Tov | `separation.mikvah-night-after-rest-day` | Stays; she prepares on the eve, in daylight (`PREPARE_BEFORE`) | The Code of Jewish Family Purity, p. 41 (ADR 0027) | The next night, as some communities do: the same, p. 42 |
| The vest's own onah, or the night of day 30 | `separation.vest-onah-on-mikvah-night` | Mikvah night moves, with a note that a rav can be asked (`MOVES`) | BB 18:5 ("לא תלך לטבילה, ואע"פ שיתנהגו בפרישות"); Chavas Daas biurim 184:13; Sidrei Taharah 184:14; Binas Adam; Chasam Sofer YD 170, 179; Chochmas Adam 108:7 | Permitted: Knesses Yechezkel 33 |
| The night of day 31 | `separation.day-31-on-mikvah-night` | Ask a rav; mikvah night stays (`ASK_RAV`) | BB 18:6 | Agurah: lenient only in great need; Megged: more widely |
| The night of a Tisha B'Av put off from Shabbos to Sunday | `separation.tisha-bav-put-off` | Moves to the next night, as on any Tisha B'Av (`MOVES`) | YT 195 n. רט ("דוחים את הטבילה למוצאי כפור ות"ב") | Stays, ask a rav: RME DT p. קעא ("יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים") |

A mikvah night moved for an onah may fall on Friday night or Yom Tov night, with no setting: she could not immerse
earlier (BB 18:5), so the stringency for one who could have does not apply (Rema YD 197:2; ADR 0043).

## The edges of the onah

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Day and night | `time.onah-edges` | Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) | BB 9:2; SA 184:4 to 5; SAH 184 s.k. 7 to 12; Shiurei Shevet Halevi; Chut Shani; Agurah; Megged; ROY 2:1 | Aruch Hashulchan 184:27: dawn, stringent both ways. Sugah's commentary: day onah from dawn to nightfall as a stringency |
| A sighting between sunset and nightfall | `vestos.bein-hashmashos-onset` | A night onset only (`NIGHT_ONLY`) | BB 9:2 ("לענין חשבון הוסתות אחר השקיעה נקרא לילה לכ"ע"); Chochmas Adam 108:4; ROY 2:5 | Both onahs: the earlier app default; Taharah Kehalachah 24:9 to 10 (OCR only) |
| Twelve hours (Aviasaf) | `time.twelve-hours` | Not followed (`NOT_KEPT`) | BB 9; Beis Yosef; Taz 184:2; Kreisi Upleisi 184:4; Chavas Daas; SAH 184 s.k. 7 to 12 | Shach 184:7 (Nekudos Hakesef "כן נראה לי עיקר"); Bach; Chochmas Adam 108:2; Lechem Vesimlah 184 |

## Haflagah

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How counted | `vestos.haflagah-counted` | Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`) | BB 8:7 ("ולמעשה נוהגין לחשוב מספר הימים ולא העונות"); OH 189:6; Agurah; Megged 189:2 ("כמנהג העולם"); Chayei Halevi 189:7 to 8 ("מנהג העולם"); Rema 189:13 ("הולכין תמיד אחר תחילת הראיה"); Noda BiYehuda Tinyana YD 83; Aruch Hashulchan 189:26 | Onahs, from the end of the flow: SAH 184 s.k. 22, 189 s.k. 3, 36; Chabad (Kitzur Dinei Taharah 8:9) |
| A longer interval after a shorter cycle | `vestos.longer-interval` | Kept until a period passes it (`UNTIL_PASSED`) | BB 8:10 ("והאידנא נוהגין אצלנו", following SAH 189 s.k. 43 to 44); Rema 189:13; Taz 189:18; Sidrei Taharah 189 s.k. 14, 19, 31; Agurah; Megged; Sugah; Chayei Halevi 189:63, 67 | Uprooted: Shach 189:31; Bach; Beis Yosef; Aruch Hashulchan 189:30 to 33; the Satmar Rebbe, Beirach Moshe (OH 189:23 to 24); RME 7:15; Klausenburg (Nitei Gavriel 96 n. 3); "the practice in Europe" (Megged). Kept for at most three shorter cycles: R. Friedman (BB 8:10, "some are lenient") |

## Yom hachodesh

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| A date that fell during a later flow | `vestos.yom-hachodesh-carried` | Carried a month (`KEPT`) | BB 8:3 ("וכן נוהגין אצלנו"); SAH 189 s.k. 38; Agurah 189:13 and Megged 189:13 (if she saw that day); Chayei Halevi 189:10 (unless she had done a hefsek) | Not carried: Ohalei Yosef (as Hendel p. 175 brings it); "the practice in Europe" (Megged's kuntres 7:6). Undecided: OH 189:26 |
| The date of an earlier flow, after a new flow | `vestos.yom-hachodesh-after-new-flow` | Kept once (`KEPT_ONCE`) | Rema 189:13 ("חוששת לאחד באייר מפני ראש חודש ניסן"); Shach 189:31 ("וחוששת נמי לעשרים באייר"); RME DTH 7:16, KDH 155 n. ז | Only the latest flow's date: ROY THK 16:12, YT 189:2 ("ולתאריך החודש האחרון חוששת רק פעם אחת") |
| A sighting on the 30th, then a 29-day month | `vestos.missing-30th` | The 29th, the 1st, and the next 30th (`BOTH_AND_NEXT_30TH`) | BB 10:5 (as "יש אומרים") | The 30th and the 1st: the Bach, as R. M. Estreicher brings it (המאור 487). The 1st only: Yoatzot Halacha (website). Not the later 30th: Maharai Steif |

## During the onah

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| What is forbidden | `vestos.during-the-onah` | Relations; sleeping in one bed; light or suggestive talk. Hugging and kissing: "המחמיר תבא עליו ברכה". Other harchakos not needed. The same in the Or Zarua onah (`AFFECTION_A_STRINGENCY`) | BB 11:1; Shach 184:6 (quoting the Bach); SAH 184 s.k. 6 (one bed) | Hugging and kissing forbidden by law: Taz 184:3; Terumas Hadeshen 250; Chasam Sofer; OH 184:2; Agurah 6:10; Megged 184:2 ("בזמנינו מסתבר דאסור מעיקר הדין"). Permitted: Beis Yosef; ROY 2:2; RME 6:14 |

## Vest kavua

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How a pattern becomes a vest kavua | `vestos.kavua-activation` | A simple haflagah or date by itself; any other pattern once she accepts it with her rav (`AUTOMATIC_SIMPLE`) | ADR 0017; the patterns themselves follow the Code of Jewish Family Purity, pp. 72 to 74 | Every pattern only once she accepts it (a choice of the app, not of the poskim) |
| A stray flow beside a vest kavua | `vestos.beside-kavua` | Its date and haflagah are kept beside the kavua; onah beinonis is not (`STRAY_KEPT`), as the app did before this setting (a test checks it) | SA 189:14 ("ושינתה ליום שלשים זה וזה אסורים"); RME DTH 7:8 ("צריכה לחשוש גם לוסת הקבוע וגם לשלשת התאריכים ... ויש אומרים שאינה צריכה לחשוש לעונה בינונית, וכן הלכה") | Only the kavua until it is uprooted: ROY THK 16:11 ("בעונת וסתה הקבוע בלבד, ואינו צריך לחשוש לתאריכים אחרים כל זמן שלא עקרה קביעות וסתה הקודמת"); the Code of Jewish Family Purity, pp. 72 to 74 |

## Pregnancy, birth, stains

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Pregnancy | `vestos.in-pregnancy` | Vestos stop from three months, also today (`AT_THREE_MONTHS`) | BB 22 (Sha'ar HaBayis 4, "לא נשתנה ההלכה בשביל זה"); SA 189:33; R. Meir Amsel (המאור 237); Shiurei Shevet Halevi; Chut Shani | Once the pregnancy is clear: Igros Moshe YD 3:52 (with a bedikah lechatchilah) and 3:56:4. But YD 4:17:1: "in practice one should not be lenient", with a bedikah |
| Onah beinonis in early pregnancy when no period comes | `vestos.beinonis-in-early-pregnancy` | Day 30 from the last flow only (`DAY_30`) | SA 189:1 | Days 60 and 90 too, until three months: RME DT p. פד ("ממשיכה לחשוש לעונה בינונית בלבד עוד פעמיים דהיינו ביום הששים וביום התשעים"); DTH 7:85 softens it to "וטוב" |
| After a birth | `vestos.kavua-after-birth` | No vest kavua within 24 months; a sighting then counts as an irregular period (`EXEMPT_24_MONTHS`) | SA 189:33 to 34; BB 22 | Igros Moshe YD 3:52: today a woman within 24 months sets a vest (simply when not nursing, "it stands to reason" when nursing); until her first sighting after the birth she has no concern, then she keeps onah beinonis, and a haflagah kavua from before the pregnancy is "fit to be concerned for" |
| A stain, or a shailah not about a bedikah answered niddah | fixed in code | Sets no vest | BB (p. 91, par. 7; stain creates no vest) | |
| Blood found on a bedikah (a shailah about a bedikah answered niddah) | `vestos.bedikah-blood` | Sets no vest (`NO_VEST`) | ROY TH 1, 2:3 note ("ובשל סופרים הלך אחר המיקל") | A sighting: SA 190:54 ("חוץ מכתמי עד הבדוק לה שהם מטמאים עד בכל שהן והרי הן כראיות לכל דבר"); RME DTH 6:9 Q&A ו ("תחשוש לווסת מהבדיקה ולא מהראיה"). No vest at first; after three periods each with such a bedikah one or two onahs before the flow, the onah before each vest: ROY THK 2:8. That, and the bedikah's onah even once ("וטוב להחמיר"): THK 2:8 |

## The hefsek

| Rule | Key | Chassidish | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Earliest day of the hefsek | `separation.hefsek-earliest-day` | Day 5 from the onset, the seven days from day 6 (`DAY_5`) | Rema 196:11 ("וכן נוהגין בכל מדינות אלו ואין לשנות"); RME DT p. קכז ("יש להמתין חמישה ימים"); the Code of Jewish Family Purity | Day 4, counted from relations: SA 196:11 (six onahs, "יום חמישי יהיה ראשון לספירתה"); ROY TH 2, 13:11 ("וכן נוהגים הספרדים ועדות המזרח"), with no wait without relations (note: "להקל בלא שימשה"). Some wait seven (Rema there: "ואין טעם בדבר") |
