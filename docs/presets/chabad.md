<!-- Written from presets.md by docker/dev.sh gradle :ui:presetDocs; edit that, not this. -->

# Chabad preset (root): the rules chosen, and who holds what

The Chabad preset follows the Shulchan Aruch Harav, hilchos niddah (YD 183 to 191, with the Kuntres Acharon), as the
Chabad handbook קיצור דיני טהרה (Kitzur Dinei Taharah) rules it in practice. Kollel Menachem compiled it under R. Yosef
Avraham HaLevi Heller at the Rebbe's instruction ("עפ"י הוראת כ"ק אדמו"ר שליט"א", its preface, p. 3), on the rulings of
the Alter Rebbe and the Tzemach Tzedek. Beside it: R. Yekusiel Farkash, טהרה כהלכה (Taharah Kehalachah), where he
rules for those who follow the Shulchan Aruch Harav, and R. Yisroel Yosef HaKohen Hendel's מדריך לטהרת המשפחה לפי
שיטת חב"ד. It is a root preset: it names every rule. For each rule: the value chosen, who holds it, and who holds
otherwise, with the key of its Custom setting. Where these sefarim are silent or disagree, the value is the cautious
option, marked **(cautious default, for the rav)** with its reason; a value read off what they say rather than stated
is marked **(inferred, for the rav)**, and one whose source leaves a question open **(for the rav)**. Proposed in
[ADR 0085](../adr/0085-the-chabad-preset.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only) or (website). Editions: KDT, Kehot,
eleventh printing, 5772 (Otzar id 181658); TK, Jerusalem 5758 (vol. 1: 26965; vol. 2: 26966; cited from vol. 2 unless
the id says otherwise); Hendel (85199); SAH, Kehot, vowelized, with sources (27194). Page references give the printed
page and, in brackets, the Otzar position. Abbreviations: KDT = Kitzur Dinei Taharah; TK = Taharah Kehalachah; Hendel
= his guide; SAH = Shulchan Aruch Harav YD; Mivtza = Mivtza Taharas Hamishpacha, mikvah.org (website, not in print); SA
= Shulchan Aruch YD; BB = בנה ביתך; ROY = R. Ovadia Yosef; RME = R. Mordechai Eliyahu.

The preset keeps the app's nightfall (72 minutes) and candle lighting (18 minutes), which no preset sets yet. Chabad
calendars give nightfall by the sun's depth, 6° and 8.5° after Shabbat (chabad.org, website; not checked in print);
KDT and TK say only "צאת הכוכבים" and leave the time to the local calendar.

Questions for the rav, beside every cell marked for the rav:

1. Whether Chabad is a root of its own, as here, or built on the Shulchan Aruch or Chassidish preset.
2. The haflagah counted in onahs: does the count start with the night after the hefsek also when the hefsek was done
   early in the day? TK 24:46 says only that it starts "מבדיקה זו".
3. A sighting between sunset and nightfall, for vestos: a night onset (TK 24:9; KDT 8:3), but TK n. 18 leaves bein
   hashmashos itself open.
4. A sighting after sunset, for the days before the hefsek: no Chabad ruling found; the later day is kept.
5. The earlier date after a new flow: KDT 8:14 and TK 24:39 keep it once; SAH 189 s.k. 46, as BB reads it, does not.
6. A date that fell while she was still bleeding: KDT 8:13 carries it, TK 24:40 does not; the preset carries it.
7. How a vest kavua is set: KDT sets a date and a haflagah by themselves; the Mivtza guide says to ask a rav whenever a
   pattern comes three times (`vestos.kavua-activation`).
8. Onah beinonis in early pregnancy: days 60 and 90 are not named; day 30 only, read off TK 24:96 and the Mivtza guide.
9. The three months of pregnancy: ninety days (the Tzemach Tzedek in TK n. 152) or months; and whether the 24 months
   after a birth are Hebrew months. The app counts Hebrew months.
10. Blood on a bedikah and a flow more than 7 days later (Hendel item 9; the note under Pregnancy, birth, stains).
11. What an onah forbids: light talk is not named in the Chabad sefarim; the option forbids it.
12. Nightfall: 6° or 8.5° rather than 72 minutes (out of this table; no preset sets its times yet).
13. A vest's onah on mikvah night: TK 24:109 has her immerse after all when the next night is Friday night or the
    move would put it off further; the app always moves it.
14. Uprooting a vest kavua: KDT 8:11 has her ask a rav; the app uproots it by itself after three misses (the note
    under Vest kavua).
15. Times after travel: the app's rule for every preset (ADR 0082); the Chabad sefarim were not searched on it.

## Onah beinonis

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Which days | `vestos.onah-beinonis-days` | Day 30 (`DAY_30`), the day of the sighting counted as day 1; no day 31 | SAH 189 s.k. 1, pp. קכו to קכז [27194:130 to 131] ("ול' יום אלו הם מתחלת ראיה לתחלת ראיה וב' ימי הראיות בכלל הל'"; on day 31: "ולהלכה אין לנו אלא דברי השלחן ערוך"); KDT 8:7, p. כח [181658:44], and 9:3, p. לד [181658:50]; Hendel p. 172 [85199:168] ("ולא ליום ה-31"); TK 24:28 to 29, pp. תרי to תריא [26966:252 to 253]; Mivtza ("count exactly 30 days"; website) | Days 30 and 31: BB 8:13, and many communities, which TK p. תריב [26966:254] says is not the practice of those who follow the SAH. Day 31: "ויש אומרים שעונה בינונית היא ביום ל"א", SAH 189 s.k. 1, which he does not follow; Chavas Daas |
| Day 31 when it is her only day of onah beinonis | `vestos.day-31-alone` | Every rule of onah beinonis (`FULL_RULES`); moot, as day 31 is not kept, so not left to the rav (rulings-log question 24) **(owner's decision, ADR 0086)** | as Chassidish | as Chassidish |
| How long | `vestos.onah-beinonis-length` | Night and day (24 hours) of day 30, whatever the onset (`NIGHT_AND_DAY`) | SAH 189 s.k. 1, p. קכו [27194:130] ("חוששת ליום ל' מתחלת הלילה ... עד סוף היום אפילו ראתה עכשיו בלילה"); KDT 8:7, p. כח [181658:44] (from the start of night 30 to the end of the day), and 9:3, p. לד [181658:50] (by day or by night alike); Hendel p. 172 [85199:168] (sunset to sunset); TK 24:29, p. תריא [26966:253] ("וכן יש להורות לנוהגים כשיטת שוע"ר"); Mivtza ("a full 24-hour time of separation, beginning at sunset"; website) | One onah, the sighting's: SA 184:2 with 189:1; ROY 2:6; RME 6:5. SAH Kuntres Acharon: "אין למחות ביד המקילין" |
| The onah before onah beinonis | `vestos.onah-before-beinonis` | Not kept (`NEVER`) | Hendel p. 173 [85199:169]: some keep an Or Zarua onah, but the Alter Rebbe neither rules so nor mentions it; KDT keeps one onah for a vest and the 24 hours of day 30 for onah beinonis, and never names an Or Zarua onah (searched "אור זרוע", none; OCR only); TK 24:29, p. תריא [26966:253]: for those who follow the SAH, the 24 hours of day 30 and no more, with the Or Zarua as other communities' custom (n. 57) | Kept: RME DT p. ס. After a night onset: the Pupa Rav (BB 9 n. 10); Sugah 31:3 |
| Long cycles | `vestos.long-cycles` | Always kept; only a vest kavua exempts (`ALWAYS_KEPT`) | TK 24:26, p. תרט [26966:251] ("בין אם הוא יותר משלושים יום, מכל מקום מכיון שלא קבעה לעצמה וסת עליה לחשוש לעונה בינונית"); KDT 8:10, p. ל [181658:46] (while she has no vest kavua she keeps all three) | After three cycles longer than 30 days: Sidrei Taharah 189:20; Igros Moshe YD 3:46; ROY (YT 189:1). Two or more days from day 30, three times: RME DT p. סז |
| Bedikah: which days | `vestos.beinonis-bedikah-days` | Day 30 (`DAY_30`); she stays separated until it is done | SAH 189 s.k. 1, p. קכו [27194:130] ("וגם צריכה לבדוק עצמה בו ביום לכתחלה"); TK 24:17, p. תרב [26966:244] | Days 30 and 31: BB 11:1 |
| Bedikah: when | `vestos.beinonis-bedikah` | Once, at the end of day 30, before sunset (`ONCE_NEAR_END`) | TK 24:17, p. תרב [26966:244] ("תבדוק עצמה בסוף יום זה לפני שקיעת החמה"; ideally again after nightfall, which the app does not ask; his n. 34 and biurim א find the SAH's own time unclear); SAH 189 s.k. 1 ("בו ביום לכתחלה"; the Kehot editors refer its time to TK 24:7 and add "ובדיעבד אפילו למחר"); Mivtza, near sunset (website). KDT 9:5 to 6, pp. לד to לה [181658:50 to 51], gives only the rule for every vest: from the hour of the onset before the onah ends (n. 6: SAH 189 s.k. 4) | At least once on each of days 30 and 31, best after sunset at the end of the day: Chassidish (BB 11:3; 11 n. 10). At the start and end of the onah: RME DTH 6:8 |
| Until when a reminder bedikah after an onah is asked for | `vestos.reminder-bedikah-until` | As Chassidish (`SECOND_ONAH_OR_A_DAY`), awaiting the rav (rulings-log question 30) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish | as Chassidish |

## Or Zarua (the onah before the vest)

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| For which vestos | `vestos.or-zarua-vestos` | None (`NONE`) | Hendel p. 173 [85199:169] (the Alter Rebbe neither rules nor mentions it); TK 24:29 with n. 57, p. תריא [26966:253]; KDT, one onah for every vest (8:8, p. כט [181658:45]), with no Or Zarua onah anywhere (OCR search) | Every vest: BB 9:3 to 5; Chasam Sofer YD 179; Shach 184:7. A vest kavua only: RME DT p. נח |
| Before carried-over vestos | `vestos.or-zarua-carried-over` | Not kept (`NOT_KEPT`); moot, as no vest has an Or Zarua onah | as above | Kept: BB 9:10 |
| On mikvah night | `vestos.or-zarua-on-mikvah-night` | Waived (`WAIVED`); moot, as Chabad keeps no Or Zarua onah | Hendel p. 173; Taharah Kehalachah 24:29 n. 57 | Ask a rav: BB 18:6 |

## Mikvah night

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| After Shabbos or Yom Tov | `separation.mikvah-night-after-rest-day` | Stays; she prepares on the eve, in daylight, and washes and combs again that night (`PREPARE_BEFORE`); the app's reminder names only the eve | KDT 5:12, p. יז [181658:33] ("תרחוץ ותחוף בערב שבת ותחזור לרחוץ ולחוף (עוד פעם) במוצאי שבת"); 5:13, pp. יז to יח [181658:33 to 34] (a second night of Yom Tov: chafifah on the eve, and near the immersion she washes the hidden places with hot water); 5:8, p. טז [181658:32] (chafifah ideally by day, close to the immersion); Rema 199:4 | She prepares that night: SA 199:4; ROY; RME. The next night: some communities (Code of Jewish Family Purity, p. 42; not read) |
| The vest's own onah, or day 30 | `separation.vest-onah-on-mikvah-night` | Mikvah night moves to the next night (`MOVES`) **(for the rav)**: TK 24:109 has her immerse that night when the next is Friday night or the move would put it off further, which the option does not do | TK 24:109, p. תרסד [26966:306] ("לכן מן הראוי לדחות הטבילה למחרת"; she immerses that night when the next is Friday night or the move would put it off further); Hendel ch. 5, 1:ד, p. 147 [85199:145] (when the onah of her vest falls on mikvah night she ideally does not immerse; if that would delay it further, she asks a rav). On day 30, TK n. 179*, pp. תרסה to תרסו [26966:307 to 308]: it can meet mikvah night only after a stain, dam besulim or bleeding from an examination, since onah beinonis counts from the new flow. KDT is silent | Permitted: Knesses Yechezkel 33. She immerses and they stay apart on a vest kavua, and it stays on others: ROY. Ask a rav: RME |
| The night of day 31 | `separation.day-31-on-mikvah-night` | Waived (`WAIVED`); moot, as Chabad keeps day 30 only | SAH 189 s.k. 1 ("ולהלכה אין לנו אלא דברי השלחן ערוך", day 30 only); KDT 8:7 | Ask a rav: BB 18:6 |
| A mikvah night moved onto Yom Tov night | `separation.moved-onto-yom-tov` | Moves past Yom Tov (`MOVES`), as the Chassidish preset: awaiting the rav (rulings-log question 17) **(owner's decision, ADR 0086, for the rav)** | as Chassidish. Related: Taharah Kehalachah 24:109 with Hendel ch. 5, 1:ד: a vest onah on mikvah night moves it to the next night, but she immerses that night after all if the next night is Friday night or if moving it would push it off further (rulings-log question 44) | as Chassidish |
| The night of a Tisha B'Av put off from Shabbos to Sunday | `separation.tisha-bav-put-off` | Moves to the next night (`MOVES`) | Hendel ch. 5, 1:ז, p. 148 [85199:146] ("הטבילה מותרת בליל שבת ואסורה במוצאי שבת, ליל י' באב"); KDT 5:14, p. יח [181658:34] (not on Yom Kippur or Tisha B'Av, "שאסורה לטבול בהם"), which does not name a fast put off | Disputed, with the practice lenient for childless couples: RME DT p. קעא, about the Friday night by his cross-reference |
| Times after travel | fixed in code | The same as Chassidish, as the code does for every preset **(owner's decision, ADRs 0082 and 0084; not searched in the Chabad sefarim, for the rav)** | As Chassidish; not searched in the Chabad sefarim | As Chassidish |

## The edges of the onah

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Day and night | `time.onah-edges` | Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) | KDT 8:3, p. כז [181658:43], and 9:4, p. לד [181658:50] (for vestos the day is from sunrise to sunset and the night from sunset to sunrise), citing SAH 184 s.k. 11 to 12; Hendel p. 173 [85199:169] (the night onah first, from sunset) | Dawn to nightfall: Aruch Hashulchan 184:27. The day onah until nightfall: RME DTH 6:1 (posthumous) |
| A sighting between sunset and nightfall | `vestos.bein-hashmashos-onset` | A night onset only (`NIGHT_ONLY`) **(for the rav)**: TK n. 18 leaves a sighting in bein hashmashos itself open | TK 24:9, pp. תקצו to תקצז [26966:238 to 239] ("והוא הדין כשראתה בערב לאחר ה'שקיעה', הרי שכל חששותיה שכתוצאה מראיה זו, יהיו בלילה"); KDT 8:3, p. כז [181658:43], and 9:4, p. לד [181658:50] (the night from sunset); Hendel p. 173 [85199:169] ("כשמופיע הווסת אחרי שקיעת החמה, יש לרשום את תאריך יום המחרת") | Both onahs, where she does not know whether it was before or after sunset: TK 24:10, p. תקצז [26966:239]; for bein hashmashos itself he leaves it open on purpose in n. 18, since SAH s.k. 19 copies the Shach's "בין השמשות" while s.k. 8 makes sunset the line. Both onahs as a stringency: Bach (Shach 184:14) |
| Twelve hours (Aviasaf) | `time.twelve-hours` | Not followed (`NOT_KEPT`) | KDT 8:8, p. כט [181658:45]: she keeps the whole onah, day or night, in which it began; SAH 184 s.k. 12 (as BB 9 n. ה cites it, "שאין נוהגין להחמיר כשיטת אביאסף") | Shach 184:7; Bach; Chochmas Adam 108:2 |
| Dawn, for a day onah or a bedikah from dawn and the end of mikvah night | `time.dawn` | As Chassidish (`DEGREES_19_8`): the stricter side of an open question, awaiting the rav (rulings-log question 26) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish | as Chassidish |

## Haflagah

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How counted | `vestos.haflagah-counted` | Onahs, from the night after the hefsek through the onah the next period began, both counted (`ONAHS_FROM_END_OF_FLOW`) **(for the rav)**: whether the count starts with that night also when the hefsek was early in the day | KDT 8:9, pp. כט to ל [181658:45 to 46] ("חישוב ההפלגה הוא מסוף ראייתה לתחילת ראייתה. סוף ראייתה הוא (בדרך כלל) ההפסק טהרה"; after 40 clean onahs she keeps the 41st; n. 11: SAH 189 s.k. 36); TK 24:46 to 47, pp. תרכ to תרכד [26966:262 to 266] (a hefsek before sunset and an onset at night 20 days later is 39 onahs, by day 40); SAH 189 s.k. 3; SAH 184 s.k. 22 ("מסוף ראיה לתחלת ראיה"; OCR only); Hendel p. 176 [85199:172] ("שהכל חשבון אחד"); Mivtza ("Begin counting from the night Onah after the HEFSEK TAHARAH ... Include the Onah upon which your NEW PERIOD begins"; website) | Days, onset to onset: SA 189:2 with Rema 189:13; BB 8:7; ROY; RME, and most poskim (TK 24:46). Both counts, as a stringency: some, in TK 24:47; the Beis Shlomo YD II:16, for a baal nefesh (BB 8:7 n. י) |
| A longer interval after a shorter cycle | `vestos.longer-interval` | Kept until a period passes it (`UNTIL_PASSED`) | SAH 189 s.k. 43 to 44 (as BB 8:10 follows it); KDT 8:15, p. לב [181658:48] (after a shorter haflagah she keeps both; a longer one uproots the shorter); Mivtza ("Haflaga numbers are carried forward every month ... until cancelled by a period beginning on a larger Haflaga number", How to Keep Your Calendar, 2024; website) | Uprooted: Shach 189:31; Bach; Beis Yosef; ROY; RME DTH 7:15. At most three shorter cycles: "יש מקילין", BB 8:10 |

## Yom hachodesh

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| The date of an earlier flow, after a new flow | `vestos.yom-hachodesh-after-new-flow` | Kept once (`KEPT_ONCE`) **(for the rav)**: the Kitzur and TK keep it; the SAH, as BB reads him, does not | KDT 8:14, p. לב [181658:48] ("אין ראיות אחרות שבינתיים מבטלות את חשש הראיה הקודמת"); TK 24:39, p. תרטז [26966:258]; Hendel p. 175 [85199:171] (two dates at once, the 1st and the 20th). A date not kavua is uprooted once its onah passes without a flow (KDT 8:12) | Uprooted when not kavua: SAH 189 s.k. 46, as BB 8:5 n. ט reads it. Only the latest flow's date: ROY THK 16:12, YT 189:2 |
| A date that fell during a later flow | `vestos.yom-hachodesh-carried` | Carried a month (`KEPT`) **(cautious default, for the rav)**: the Kitzur carries it and Taharah Kehalachah does not | KDT 8:13, p. לא [181658:47] (a date whose onah falls while she is still bleeding "אינו נעקר בכך"; n. 15: SAH 189 s.k. 38 and 68, and "see Ohalei Yosef 24, וצ"ע"); SAH 189 s.k. 38 (as BB 8:3 cites it). Hendel p. 175 [85199:171] gives both views, each woman as her rav rules, and a date on a clean day after the hefsek is not uprooted | Uprooted: TK 24:40, p. תריז [26966:259] ("הרי הוא נעקר, ואינה צריכה לחשוש לו יותר", a kavua too; n. 78 names the Kehot Kitzur of 5743 for the strict view, and his biurim argue the SAH agrees with him); Ohalei Yosef 24 |
| A vest kavua on the 30th past a month with no 30th | `vestos.kavua-past-a-short-month` | As Chassidish (`LECHUMRA`): the stricter side of an open question, awaiting the rav (rulings-log question 12) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish. Related, for a date that is not kavua: Chabad keeps nothing that month (TK 24:35, from the Tzemach Tzedek; Hendel p. 174; `vestos.missing-30th` is `SKIP` here); no Chabad source on a kavua | as Chassidish |
| A sighting on the 30th, then a 29-day month | `vestos.missing-30th` | No yom hachodesh that month (`SKIP`) | TK 24:35, pp. תריד to תרטו [26966:256 to 257], from the Tzemach Tzedek ("חשש 'יום החודש' כאילו אינו קיים אצלה", in later months with a 30th as well; n. 69: Piskei Dinim Tzemach Tzedek 189); Hendel p. 174 [85199:170] ("ראתה ביום ל' בחודש ובחודש הבא אין ל' - אינה חוששת ליום אחר בחודש") | The 29th, the 1st and the next 30th: BB 10:5. The 1st, Rosh Chodesh: the Bach on the Tur 189; RME DTH 7:11 Q&A ד |

## During the onah

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| What is forbidden | `vestos.during-the-onah` | Relations; one bed; light or suggestive talk. Hugging and kissing: a stringency ("תבוא עליו ברכה"). Other harchakos not needed (`AFFECTION_A_STRINGENCY`). Light talk is not named in the Chabad sefarim **(cautious default, for the rav)**: the option forbids it | KDT 9:2, p. לג [181658:49] ("חייבים לפרוש מתשמיש המטה, והמחמיר לפרוש גם מחיבוק ונישוק ... תבוא עליו ברכה"; n. 2: SAH 184 s.k. 6); SAH 184 s.k. 6, p. לב [27194:36] ("אפילו חבוק ונשוק שרי", then the Shach's blessing and the Taz's stringency, and all the more so not one bed); TK 24:14, p. תר [26966:242] ("ותבוא עליו ברכה ... וכל שכן שאין לישון עמה במטה אחת"; the other harchakos are not needed) | Hugging and kissing forbidden: Taz 184:3; many poskim, as TK 24:14 notes. Relations only: SA 184:2 |

## Vest kavua

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How a pattern becomes a vest kavua | `vestos.kavua-activation` | A simple haflagah or date by itself; any other pattern once she accepts it with her rav (`AUTOMATIC_SIMPLE`) **(for the rav)**: the Mivtza guide asks a rav whenever a pattern comes three times | KDT 8:4, p. כח [181658:44], and 8:8, p. כט [181658:45] (a date by three times in a row "באותה העונה"); 8:9, p. ל [181658:46] (a haflagah by "ארבע ראיות בשלש הפלגות שוות"); 8:16, pp. לב to לג [181658:48 to 49] (a dilug, sirug or vest haguf: ask a rav). A rav is asked to uproot a kavua (8:11, p. לא [181658:47]), not to set one. Accepting the other patterns is the app's (ADR 0017) | Every pattern only once she accepts it with her rav: Mivtza ("Any time a pattern is noticed ... and it occurs THREE times, consult your Rav"; website) |
| What uproots a vest kavua | `vestos.kavua-uprooting` | As Chassidish (`NEEDS_BEDIKAH`): the stricter side of an open question, awaiting the rav (rulings-log question 8) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish. Related: KDT 8:11 sends uprooting a vest kavua to a rav (rulings-log question 39) | as Chassidish |
| How many periods find a weekday vest | `vestos.weekday-vest` | As Chassidish (`THREE_PERIODS`): the stricter side of an open question, awaiting the rav (rulings-log question 7) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish | as Chassidish |
| A stray flow beside a vest kavua | `vestos.beside-kavua` | Its date and haflagah are kept beside the kavua; onah beinonis is not (`STRAY_KEPT`) | KDT 8:11, pp. ל to לא [181658:46 to 47] ("ולוסתה החדש שאינו קבוע (ליום החודש ולהפלגה, אבל לא לעונה בינונית)"); SAH 189 s.k. 2, p. קכז [27194:131] ("ואינה צריכה לחוש לעונה בינונית אפילו שינתה וסתה פעם ושתים") | Only the kavua: as one may read ROY THK 16:11. Onah beinonis too once the kavua day passes with no flow: Chavas Daas, biurim 189:2 |

A vest kavua is uprooted with a rav: "במקרה שקבעה וסת, תשאל רב מורה הוראה" (KDT 8:11, p. לא [181658:47]); the
rarer kinds are set with one too (8:16). The app uproots a vest kavua by itself after three misses, as for every
preset (`FixedRules`, SA 189:2); for the rav.

## Pregnancy, birth, stains

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Pregnancy | `vestos.in-pregnancy` | From three months (`AT_THREE_MONTHS`) **(for the rav)**: ninety days or months | KDT 11:1, p. לז [181658:53] ("מעוברת שעברו עליה ג' חדשים והוכר עוברה": a vest kavua does not apply); Hendel (from the 4th month; OCR only); SA 189:33 to 34. How the three months are counted is open: TK n. 152, p. תרנב [26966:294], brings the Tzemach Tzedek (Shu"t EH 316:11), ninety days, and the Tosfos Yom Tov and the Gra, months, without deciding; the app counts three Hebrew months from the last mikvah | Once the pregnancy is clear: Igros Moshe YD 3:52. A pregnant woman sets a vest: Bach 189:44 |
| Onah beinonis in early pregnancy when no period comes | `vestos.beinonis-in-early-pregnancy` | Day 30 only (`DAY_30`) **(inferred, for the rav)** | Not named in the Chabad sefarim (searched "ששים", "תשעים", "לבוש"). TK 24:96 to 97, pp. תרנב to תרנג [26966:294 to 295]: in the first three months she is as any woman; Mivtza: "The Onah Beinonis is NEVER carried over" (website); SA 189:1 with Shach 189:30 against the Levush | Days 60 and 90 too, until three months: RME DT p. פד; the Levush 189:13, as some read him; R. M. A. Freund (BB haskamah note ט) |
| After a birth | `vestos.kavua-after-birth` | No vest kavua for 24 months, even if the child died or was weaned; a sighting then is kept once, like a vest that is not kavua (`EXEMPT_24_MONTHS`) **(for the rav)**: whether the 24 months are Hebrew months | KDT 11:1 to 3, p. לז [181658:53] ("ומניקה כל כ"ד חודש", even if the child died or was weaned; a sighting then is kept once for its date, haflagah and onah beinonis; afterwards her vest from before returns); Hendel (24 months from the birth even if she does not nurse; OCR only); TK 24:99, p. תרנה [26966:297] (24 months from the birth; OCR only); SA 189:33 | Only while nursing in practice: ROY TH 2:8. A kavua can be set, valid within the 24 months: RME DT p. פה. Vestos resume: Igros Moshe YD 3:52 |
| A vest kavua from sightings within the 24 months after a birth | `vestos.kavua-within-24-months` | As Chassidish (`LECHUMRA`): the stricter side of an open question, awaiting the rav (rulings-log question 19) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish | No vest kavua for 24 months: KDT 11:1 to 3, p. לז [181658:53] |
| A stain, or a shailah not about a bedikah answered niddah | fixed in code | Sets no vest | KDT 8:17, p. לג [181658:49] ("אין מחשבין חששות לוסתות מטומאת כתם"); SA 190:54 ("אין בכתמים משום וסת") with SAH 190 s.k. 121 to 122, p. רב [27194:206]; Hendel p. 174 [85199:170], item 10 (a stain before the period makes her niddah, but the separation follows the start of the period) |  |
| Blood found on a bedikah | `vestos.bedikah-blood` | A sighting: the bedikah is the onset, and a flow that follows belongs to the same period (`AS_A_SIGHTING`) | KDT 8:17, p. לג [181658:49] ("אבל דם הנמצא על עד הבדיקה ... כראיה ממש לכל דיני וסתות"); SA 190:54 as printed with SAH, and SAH 190 s.k. 121 to 122, p. רב [27194:206] (an unchecked cloth is only a stain); Hendel p. 174 [85199:170], item 9 (a flow within 7 days of the bedikah: her vestos go by the bedikah's time) | A flow more than 7 days after the bedikah: by both times, Hendel item 9 (see the note below). No vest: BB 10:7; ROY TH 1, 2:3 note; RME DT pp. כז to כח |
| Blood found on a bedikah three times on one date or interval | `vestos.findings-set-a-vest` | As Chassidish (`LECHUMRA`), moot: blood on a bedikah is already a sighting here **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | KDT 8:17, p. לג [181658:49] ("כראיה ממש לכל דיני וסתות") | as Chassidish |

Blood found on a bedikah: Hendel p. 174 [85199:170], item 9, has her vestos go by the bedikah's time when the flow
comes within 7 days of it, and by both times when it comes later. `AS_A_SIGHTING` makes the bedikah the onset of the
period, so a flow more than 7 days later does not add its own vestos; for the rav.

## The hefsek and the seven days

| Rule | Key | Chabad | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Earliest day of the hefsek | `separation.hefsek-earliest-day` | Day 5 from the onset, the seven days from day 6 (`DAY_5`) | KDT 4:1 to 3, pp. יא to יב [181658:27 to 28] (every woman waits five days with the day she saw: from Sunday, the hefsek near the end of Thursday and the seven days from Friday); Hendel p. 172 [85199:168]; Rema 196:11 | Day 4, counted from relations: SA 196:11; ROY TH 2, 13:11 |
| A sighting after sunset, for the days before the hefsek | `separation.sighting-after-sunset` | The day after, from sunset; in bein hashmashos, until nightfall, with a note to ask a rav (`LATER_DAY`), awaiting the rav (rulings-log question 13) **(cautious default, for the rav)**: no Chabad sefer read rules on it, and the later day waits longer | TK 15:11, p. רנט [26965:278]: some poskim count it as the next day; in need a rav may be lenient up to 9 minutes after sunset, and for a stain in every case. TK 15:10 (same page, from the Piskei Dinim): before sunset is the same day, even after candle lighting or an early Maariv. KDT is silent | The day before, until Rabbeinu Tam's bein hashmashos: BB 14:3 and n. ו (Chassidish; ADR 0047) |
| From when a bedikah counts for its day of the seven days | `separation.bedikah-from` | As Chassidish (`SUNRISE`): the stricter side of an open question, awaiting the rav (rulings-log question 15) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish | Related: bedieved one on day 1 and one on day 7 "at any time of day", KDT 4:11 to 12, p. יד [181658:30] |
| Day 1 or day 7 of the seven days with no bedikah recorded | `separation.missed-bedikah-day` | As Chassidish (`ADD_A_DAY`): BB's ruling, awaiting the rav (rulings-log question 16) **(owner's decision, ADR 0086; not searched in the Chabad sefarim, for the rav)** | as Chassidish. Related: KDT 4:11 to 12, p. יד [181658:30] (bedieved one on day 1 and one on day 7) | as Chassidish |
| Bedikos in the seven days | fixed in code | Lechatchilah twice a day, in the morning and before sunset; bedieved one on day 1 (the hefsek does not count) and one on day 7, at any time of day | KDT 4:11 to 12, p. יד [181658:30] ("פעמיים ביום, אחת בבוקר ... ואחת לפני שקיעת החמה") |  |
| Hefsek time and moch dachuk | fixed in code | Before sunset and close to it, with no number of minutes; after sunset, even a little, the day is lost; on Erev Shabbat before candle lighting (bedieved, before sunset); moch dachuk from before sunset until after nightfall, a mitzvah min hamuvchar | KDT 4:3 to 5, p. יב [181658:28] ("לפני שקיעת החמה וסמוך לה"; the moch "מלפני שקיעת החמה עד לאחר צאת הכוכבים"), and 4:6 to 7, p. יג [181658:29]; TK 16:32, p. רפח [26965:307] (after sunset is not valid even bedieved; n. 55: Piskei Dinim Tzemach Tzedek 196:1, "סמוך לבין השמשות כל מה דאפשר") |  |
| Mikvah night on Yom Kippur or Tisha B'Av | fixed in code | Moves to the next night | KDT 5:14, p. יח [181658:34] ("(שאסורה לטבול בהם)"; she washes on the eve and again after the fast, then immerses); Hendel ch. 5, 1:ז, p. 148 [85199:146] |  |
