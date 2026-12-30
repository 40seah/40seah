# Every preset's rulings, in one table

<!-- The master copy: edit this file, never the preset files beside it. -->

Every preset's ruling on every rule, with its source, in one table (ADR 0083). A rule is a row: each `###` heading
below, under its topic. A preset is a column: each bullet under a row is that preset's cell, with its value, who holds
it and who holds otherwise. A child preset (R. Mordechai Willig, a child of General Ashkenazi; R. Ovadia Yosef and
R. Mordechai Eliyahu, children of Shulchan Aruch) leaves its cell out where it takes its root's, so a ruling they share
is written once.

- **The app reads this file.** The engine's build copies it in, and `Presets` takes every preset's values from it, but
  those of a "Fixed in code" row; Custom starts from them. The rules, their keys and their options come only from
  `SettingsCodec.rules`, and a value names its option as the code does, in backticks (`DAY_30`). The calculations stay
  in the engine.
- **It is checked.** A row whose key the app lacks, a cell that does not name one of its rule's options, or a root
  preset with no cell for a rule fails `PresetTableTest`, and the app refuses to start.
- **"As the root" is read** where a child's cell opens with it: the ruling is its root's, and Mekoros in the app says so
  and shows the root's source (ADR 0158). A child that rules the same from its own sefer says what it rules first.
- **"Moot" is read** in a value that does nothing in that preset, where another rule decides or the case never comes. Its
  option is only there for Custom to start from, and Mekoros says that another rule decides (ADR 0158).
- **The preset files are views of it.** One file per preset, named by its key (`chassidish.md` and the rest), is
  written from this file by `docker/dev.sh gradle :ui:presetDocs`. `PresetDocsTest` fails until they match it.
- **A "Fixed in code" row** is a ruling kept in the engine rather than as a setting: one nobody disputes (ADR 0075),
  or, where it says so, one the owner fixed until it becomes a setting (ADR 0082) or one kept as it was (ADR
  0105); it is here for its sources.
- **To change a value,** use the `rule-change` skill.

## Preset `chassidish`: Chassidish

Title: Chassidish preset: the shitos chosen, and who holds what

The Chassidish preset follows R. Asher Anshil Scher, בנה ביתך (Bneh Beisecha), cited by siman:seif. For each rule: the
value chosen, who holds it, and who holds otherwise, with the key of its Custom setting. Every rule here where someone
holds otherwise is a Custom setting (`PresetTableTest` checks the keys against `SettingsCodec.rules`, and that each value
names, in code, the option the preset has). This list is the source for the in-app explanations to be written once all
presets are done. Decided in [ADR 0041](../adr/0041-presets-as-layers-bneh-beisecha.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only). Abbreviations: BB = בנה ביתך; SA =
Shulchan Aruch YD; SAH = Shulchan Aruch Harav YD; OH = Oitzer Halachos (R. A. Tz. Friedman); Agurah = Agurah
B'ohalecha (R. Y. Y. Neiman, Belz Montreal); Sugah = Sugah Bashoshanim (Belz); Megged = Megged Chadash, Taharah (Belz);
Chayei Halevi = R. Y. Wosner (Skver); NG = Nitei Gavriel, its volumes on niddah and on Yom Tov; SSH = Shiurei Shevet
Halevi; TK = Taharah Kehalachah; ROY = R. Ovadia Yosef, Taharas Habayis; RME = R. Mordechai Eliyahu, Darchei Taharah
(DT). Where BB is silent or says to ask a rav and NG rules, the preset follows NG
([ADR 0147](../adr/0147-each-minhag-follows-its-own-sefer.md)).

## Preset `general-ashkenazi`: General Ashkenazi

Title: General Ashkenazi preset (root): the rules chosen, and who holds what

The General Ashkenazi preset follows R. Shmuel HaLevi Wosner, שיעורי שבט הלוי (Shiurei Shevet Halevi) on hilchos niddah,
by the owner's decision of 28 December 2026 ([ADR 0143](../adr/0143-minhagim-in-groups-and-a-general-ashkenazi-one.md)).
It is a root preset: it names every rule. For each rule: the value chosen, who holds it, and who holds otherwise, with
the key of its Custom setting. Where he does not rule on something, the value is that of R. Yochanan Wosner of
Montreal (Chayei Halevi), and where he has none either, of the Chassidish preset, the stricter side; a value read off what he says rather than stated is marked **(inferred)**.

Sources were read from the page images in Otzar HaChochma: third edition, 5758 (Otzar id 50386). SSH = Shiurei Shevet
Halevi. SSH with siman:seif:number is its summary of the rulings (סיכום ההלכות) at the end of the sefer; with a page
alone, the shiurim. Page references give the printed page and, in brackets, the Otzar position. The other
abbreviations are those of the Chassidish preset.

## Preset `chabad`: Chabad

Title: Chabad preset (root): the rules chosen, and who holds what

The Chabad preset follows the Shulchan Aruch Harav, hilchos niddah (YD 183 to 191, with the Kuntres Acharon), as the
Chabad handbook קיצור דיני טהרה (Kitzur Dinei Taharah) rules it in practice. Kollel Menachem compiled it under R. Yosef
Avraham HaLevi Heller at the Rebbe's instruction ("עפ"י הוראת כ"ק אדמו"ר שליט"א", its preface, p. 3), on the rulings of
the Alter Rebbe and the Tzemach Tzedek. Beside it: R. Yekusiel Farkash, טהרה כהלכה (Taharah Kehalachah), where he
rules for those who follow the Shulchan Aruch Harav, and R. Yisroel Yosef HaKohen Hendel's מדריך לטהרת המשפחה לפי
שיטת חב"ד. It is a root preset: it names every rule. For each rule: the value chosen, who holds it, and who holds
otherwise, with the key of its Custom setting. Where these sefarim are silent or disagree, the value is the cautious
option, marked **(cautious default)** with its reason; a value read off what they say rather than stated is marked
**(inferred)**. Proposed in [ADR 0085](../adr/0085-the-chabad-preset.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only) or (website). Editions: KDT, Kehot,
eleventh printing, 5772 (Otzar id 181658); TK, Jerusalem 5758 (vol. 1: 26965; vol. 2: 26966; cited from vol. 2 unless
the id says otherwise); Hendel (85199); SAH, Kehot, vowelized, with sources (27194). Page references give the printed
page and, in brackets, the Otzar position. Abbreviations: KDT = Kitzur Dinei Taharah; TK = Taharah Kehalachah; Hendel
= his guide; SAH = Shulchan Aruch Harav YD; Mivtza = Mivtza Taharas Hamishpacha, mikvah.org (website, not in print); SA
= Shulchan Aruch YD; BB = בנה ביתך; ROY = R. Ovadia Yosef; RME = R. Mordechai Eliyahu.

Dawn (16.9°) and nightfall (6°) are the Baal HaTanya's as KosherKotlin works them out, and the end of Shabbos (8.5°)
is that of Chabad's calendars, by the owner's decision of 27 December 2026
([ADR 0122](../adr/0122-the-chabad-presets-own-times.md)): KDT, TK and Hendel say only "צאת הכוכבים" and leave the time
to the local calendar. Sunrise and sunset stay at sea level, where the Baal HaTanya has the sun 1.583° below the
horizon (KosherKotlin's `ZENITH_1_POINT_583`).

## Preset `mordechai-willig`: R. Mordechai Willig

Title: R. Mordechai Willig preset: the rules chosen, and who holds what

The R. Mordechai Willig preset is a child of the General Ashkenazi root ([general-ashkenazi.md](general-ashkenazi.md)):
the root's values, with the overrides marked **override** below. It follows his עם מרדכי on the four parts of the
Shulchan Aruch: siman 24, on vestos, and siman 23, cited by page. For each rule: the value chosen, who holds it, and who
holds otherwise, with the key of its Custom setting. Values read off what he says rather than stated are marked
**(inferred)**. A rule with no source of his was not found in those simanim: it has the root's value, with the root's
sources. Decided in [ADR 0145](../adr/0145-a-preset-by-rav-willig-under-general-ashkenazi.md). Two of his rulings need
something new for her to enter, and the app does not follow them: she separates while stains come before the flow (p. קטו
[114]), and a vest haguf (pp. קכט to קל [128 to 129]).

Sources were read from the page images in Otzar HaChochma (Otzar id 675816) unless marked (website). Page references
give the printed page and, in brackets, the Otzar position. Abbreviations: AM = עם מרדכי; (website) = Halachipedia's
report of one of his recorded shiurim on niddah, by the shiur's number, not heard; SSH and the others are those of the
General Ashkenazi preset.

## Preset `shulchan-aruch`: Shulchan Aruch

Title: Shulchan Aruch preset (root): the rules chosen, and who holds what

The Shulchan Aruch preset, "General Sephardi" in the app (ADR 0143), follows the Mechaber, R. Yosef Karo, Shulchan Aruch
Yoreh Deah, cited by siman:seif, with the Beis Yosef where the Shulchan Aruch is silent and he is not. It is a root
preset: it names every rule. The Sephardi presets of R. Ovadia Yosef and R. Mordechai Eliyahu take its values, except
where they override them. For each rule: the value chosen, who holds it, and who holds otherwise, with the key of its
Custom setting. Where the Shulchan Aruch does not speak to a rule, the row says so, and the value is a choice, marked
**(choice)**, with its reason. Decided in [ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only). Edition: שלחן ערוך השלם,
Friedman edition, vol. טז, YD 183 to 202 (Otzar id 147781); Tur with Beis Yosef and Bach, Shiras Devorah (149282).
Page references give the printed page and, in brackets, the Otzar position. Abbreviations: SA = Shulchan Aruch YD;
BY = Beis Yosef; PT = Pischei Teshuvah; BB = בנה ביתך; ROY = R. Ovadia Yosef (TH = Taharas Habayis, THK =
Taharas Habayis Hakatzar, YT = Yalkut Yosef, Yalkut Taharah); RME = R. Mordechai Eliyahu (DT = Darchei Taharah
5746, DTH = Darchei Taharah Hashalem 5771).

## Preset `ovadia-yosef`: R. Ovadia Yosef

Title: R. Ovadia Yosef preset: the rules chosen, and who holds what

The R. Ovadia Yosef preset is a child of the Shulchan Aruch root ([shulchan-aruch.md](shulchan-aruch.md)): the root's
values, with the overrides marked **override** below. It follows his טהרת הבית, cited by volume, siman and seif,
with טהרת הבית הקצר, which he reviewed and approved ("וסמכתי את ידי על כל אשר כתב בספרו ... להלכה ולמעשה"), and
ילקוט יוסף, ילקוט טהרה of R. Yitzchak Yosef, which restates his rulings and sometimes adds a number he did not
give. For each rule: the value chosen, who holds it, and who holds otherwise, with the key of its Custom setting.
Values set by the owner's decisions of December 2026 are marked **(owner's decision N)**; values read off a
definition rather than stated are marked **(inferred)**. Decided in
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md) and [ADR 0046](../adr/0046-source-check-corrections.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only); every quotation below was
checked again on the image in December 2026. Page references give the printed page and, in brackets, the Otzar
position. Abbreviations: TH = Taharas Habayis (vol. 1: 655320; vol. 2: 655321; vol. 3: 655322; edition 5779); THK =
Taharas Habayis Hakatzar (643051); YT = Yalkut Yosef, Yalkut Taharah (687329); SA = Shulchan Aruch YD; RME = R.
Mordechai Eliyahu; BB = בנה ביתך.

## Preset `mordechai-eliyahu`: R. Mordechai Eliyahu

Title: R. Mordechai Eliyahu preset: the rules chosen, and who holds what

The R. Mordechai Eliyahu preset is a child of the Shulchan Aruch root ([shulchan-aruch.md](shulchan-aruch.md)): the
root's values, with the overrides marked **override** below. It follows his דרכי טהרה, cited by page and paragraph.
For each rule: the value chosen, who holds it, and who holds otherwise, with the key of its Custom setting. Values
set by the owner's decisions of December 2026 are marked **(owner's decision N)**; values his sefarim do not give,
taken from the root, are marked **(inherited, not found)**. Decided in
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md) and [ADR 0046](../adr/0046-source-check-corrections.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only); every quotation below was
checked again on the image in December 2026. Page references give the printed page and, in brackets, the Otzar
position. Abbreviations: DT = Darchei Taharah, third edition, Adar 5746, printed in his lifetime (Otzar id 161506);
DTH = Darchei Taharah Hashalem, Nissan 5771, posthumous, edited by R. Shmuel and R. Yosef Eliyahu (642878); KDH =
Kitzur Shulchan Aruch with his notes Darchei Halachah, written and reviewed in his lifetime, printed 5770 (602084);
SA = Shulchan Aruch YD; ROY = R. Ovadia Yosef; BB = בנה ביתך.

Where DT and DTH differ, the preset follows DT unless the owner decided otherwise; both are given.

## Onah beinonis

### `vestos.onah-beinonis-days`: Which days

- `chassidish`: Days 30 and 31 (`DAYS_30_AND_31`)
  - Who holds it: BB 8:13 ("ואנו נוהגין לחוש ... ליום ל' וליום ל"א"); OH 189:3; Agurah 189:1; Sugah 31:2; Megged 189:13; Chayei Halevi 189:1
  - Who holds otherwise: Day 30 only: SA 189:1; SAH 189 s.k. 1; ROY 2:6 (day 31 "אין מנהגינו כן"); RME 7:10. The date only: Shach 189:1, 189:30. Day 30 and the date: Taz 189:14, 17; Bach; Perishah; Chochmas Adam 112:5. Day 31: Chavas Daas biurim 189:12; Igros Moshe YD 3:50 (day 31, day 30 too after a short month); Kitzur SA 155
- `general-ashkenazi`: Days 30 and 31 (`DAYS_30_AND_31`)
  - Who holds it: SSH 184:1:9, p. שפ [387] ("ומחמירים גם ביום ל"א"); 189:1:1, p. שצג [400]; 189:13:17, p. שצו [403] ("ולכתחילה מחמירים גם ביום ל"א כעו"ב ... וכן מנהג העולם"); in great need a rav may permit day 31 after a short month, when day 30 is the date too (there, and p. קכו [133])
  - Who holds otherwise: as Chassidish
- `chabad`: Day 30 (`DAY_30`), the day of the sighting counted as day 1; no day 31
  - Who holds it: SAH 189 s.k. 1, pp. קכו to קכז [27194:130 to 131] ("ול' יום אלו הם מתחלת ראיה לתחלת ראיה וב' ימי הראיות בכלל הל'"; on day 31: "ולהלכה אין לנו אלא דברי השלחן ערוך"); KDT 8:7, p. כח [181658:44], and 9:3, p. לד [181658:50]; Hendel p. 172 [85199:168] ("ולא ליום ה-31"); TK 24:28 to 29, pp. תרי to תריא [26966:252 to 253]; Mivtza ("count exactly 30 days"; website)
  - Who holds otherwise: Days 30 and 31: BB 8:13, and many communities, which TK p. תריב [26966:254] says is not the practice of those who follow the SAH. Day 31: "ויש אומרים שעונה בינונית היא ביום ל"א", SAH 189 s.k. 1, which he does not follow; Chavas Daas
- `mordechai-willig`: Day 30 (`DAY_30`), the day of the sighting counted as day 1
  - Who holds it: AM p. קכג [122] ("ומפשט לשון הרשב"א נראה דפורשת ביום ל' לראייתה וכהט"ז, וכ"נ לדינא"); SA 189:1
  - Who holds otherwise: Day 31 too: the root (SSH 184:1:9; 189:13:17). Day 31: Chavas Daas, and the date only: Shach, both of whom he brings there and does not follow
- `shulchan-aruch`: Day 30 (`DAY_30`), the day of the sighting counted as day 1
  - Who holds it: SA 189:1, p. סד [87] ("חוששת ליום שלשים לראייתה שהוא עונה בינונית לסתם נשים"); SA 184:11, p. טז [39] ("ואם אין לה וסת יום שלשים לראייתה הוי כהגיע שעת וסתה"); SA 184:12, p. טז [39] ("שהיא שלשים יום"); BY 184, Tur p. יז [52] ("כלומר אם אין לה וסת חוששת יום ל' לראייתה"); Tur 189 and Bach 189:1, p. מז [82]; ROY; RME; BY 189, Tur p. נד [89] ("שהרי היא צריכה לחוש ליום שלשים שהרי אין לה וסת קבוע"); Bach 189:15, p. נד [89] ("ביום ראשון חוששת לפי שהוא יום שלשים לראייתה שהוא עונה בינונית ... וביום שני דראש חודש חוששת משום ראש חודש"); Perishah 189:23 (as Shach 189:30 reports it, not read); Taz 189:14, p. עב [95] ("הראשון שהוא יום שלשים לראייתה והיא עונה בינונית"; the words "[והשני משום ראש חודש]" are the editors' addition), and 17, p. עד [97]. As PT 189:10, p. עה [98], reads the Taz: "דעונה בינונית לאו היינו וסת החודש והיא יום ל' לראייתה". The BY, Bach, Perishah and Taz also keep the date, as yom hachodesh, as this preset does
  - Who holds otherwise: The date only: Shach 189:1, p. סד [87], and 30, p. עב-עו [95, 97, 99] ("עונה בינונית היינו מחודש לחודש, דבאותו יום של חודש שראתה בו צריכה לחוש לחודש הבא ותו לא"). Days 30 and 31: BB 8:13. Day 31, the date kept as yom hachodesh ("עונה בינונית לאו היינו וסת החודש ... עיקר כהש"ך דהוא יום ל"א"): Chavas Daas (PT 189:10, p. עה-עו [98, 99])
- `ovadia-yosef`: Day 30 (`DAY_30`)
  - Who holds it: TH 1, 2:6 note, p. פו [136] ("אולם אנו אין מנהגינו כן, אלא כדעת מרן שקבלנו הוראותיו, ובפרט שכן דעת רוב האחרונים, שא"צ לפרוש אלא ביום השלשים"); SA 189:1
  - Who holds otherwise: Day 31 too: the Pri Deah ("ומכל מקום גם ביום ל"א ראוי לחוש"), whom he quotes and rejects; BB 8:13. Some Ashkenazim keep day 31 too (THK 2:3, p. כח [27]; TH 1, 2:6 note, p. פו [136], quoting several Ashkenazi acharonim and the Shevet Halevi)
- `mordechai-eliyahu`: Day 30, the day of the sighting counted as day 1 (`DAY_30`)
  - Who holds it: KDH 155 n. ד, pp. תקצז to תקצח [619 to 620] ("שאנו נוהגים יום ל', ולא יום ל"א ... ומונים את היום של הראיה כיום הראשון"); DTH 7:10, p. 102 [100] (and Q&A ג there: "ת: האשכנזים מהדין ינהגו עו"ב ביום 30 בלבד", posthumous edition only); DT p. סו [75]; SA 189:1
  - Who holds otherwise: Days 30 and 31: BB 8:13. Some say day 31, "ואין מחמירים כמותם": DT p. סו [75] and DTH 7:10, p. 102 [100]

### `vestos.day-31-alone`: Day 31 when it is her only day of onah beinonis

- `chassidish`: Every rule of onah beinonis, as day 30 would have (`FULL_RULES`); moot, as day 30 is kept too **(owner's decision, ADR 0086)**
  - Who holds it: BB 18:6 and 11:1 give the second day's leniency only to day 31 beside day 30; alone, it is the day itself
  - Who holds otherwise: A second day's lighter rules (`LIKE_A_SECOND_DAY`): the app before this setting; no sefer read for it yet
- `general-ashkenazi`: Every rule of onah beinonis (`FULL_RULES`); moot, as day 30 is kept too
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: Every rule of onah beinonis (`FULL_RULES`); moot, as day 31 is not kept **(owner's decision, ADR 0086)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: Every rule of onah beinonis (`FULL_RULES`); moot, as day 31 is not kept **(owner's decision, ADR 0086)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish

### `vestos.onah-beinonis-length`: How long

- `chassidish`: Night and day (24 hours) on each, whatever the onset (`NIGHT_AND_DAY`)
  - Who holds it: BB 9:7 ("תמיד צריכה לחוש לכ"ד שעות של יום ל', וכ"ד שעות של יום ל"א, ואין הטעם משום עונת אור זרוע"); OH 189:3 to 4; Agurah 189:1; Sugah 31:3; Megged 189:1; Chayei Halevi (day 30); SAH 189 s.k. 1 (day 30); Pleisi 189:15 ("כל הלילה ויום אסור"); Shiurei Shevet Halevi, Chut Shani ("ונוהגין להחמיר"), Divrei Yatziv YD 72
  - Who holds otherwise: One onah, the sighting's: SA 184:2 with 189:1; Sidrei Taharah 189:31; ROY 2:6; RME 6:5; R. Meir Amsel (המאור 249, 251). SAH Kuntres Acharon: "אין למחות ביד המקילין"
- `general-ashkenazi`: Night and day (24 hours) on each, whatever the onset (`NIGHT_AND_DAY`)
  - Who holds it: SSH 184:2:3, p. שפ [387] ("בעונה בינונית צריך לפרוש לילה ויום"); 189:1:5, p. שצג [400]; p. קה [112]
  - Who holds otherwise: as Chassidish
- `chabad`: Night and day (24 hours) of day 30, whatever the onset (`NIGHT_AND_DAY`)
  - Who holds it: SAH 189 s.k. 1, p. קכו [27194:130] ("חוששת ליום ל' מתחלת הלילה ... עד סוף היום אפילו ראתה עכשיו בלילה"); KDT 8:7, p. כח [181658:44] (from the start of night 30 to the end of the day), and 9:3, p. לד [181658:50] (by day or by night alike); Hendel p. 172 [85199:168] (sunset to sunset); TK 24:29, p. תריא [26966:253] ("וכך יש להורות לנוהגים כשיטת שוע"ר"); Mivtza ("a full 24-hour time of separation, beginning at sunset"; website)
  - Who holds otherwise: One onah, the sighting's: SA 184:2 with 189:1; ROY 2:6; RME 6:5. SAH Kuntres Acharon: "אין למחות ביד המקילין"
- `mordechai-willig`: The onah of the sighting (`SIGHTING_ONAH`) **(inferred)**
  - Who holds it: Read off AM p. קכג [122], where he speaks of being together on the night of day 31 when onah beinonis is the day of day 30 ("אא"כ רוצה לשמש בליל ל"א (כשעונה בינונית ביום ל')"), so day 30 is kept by its one onah. He does not discuss a whole night and day
  - Who holds otherwise: Night and day: the root (SSH 184:2:3)
- `shulchan-aruch`: The onah of the sighting (`SIGHTING_ONAH`)
  - Who holds it: SA 184:2, p. ו-ח [29, 31] ("צריך לפרוש ממנה עונה אחת ... בין שקבעה וסת בשלש פעמים או בפעם אחת") with 189:1, 4, p. סד [87]; Bach 189:1, p. מז [82] ("וצריך לפרוש עונה אחת כשהגיע יום שלשים")
  - Who holds otherwise: Night and day: Kreisi Upleisi (via Machatzis Hashekel); SAH 189; BB 9:7. The onah before as well: RME (see `vestos.onah-before-beinonis`)
- `ovadia-yosef`: The onah of the last sighting (`SIGHTING_ONAH`)
  - Who holds it: TH 1, 2:6 note, p. פה [135] ("ולכן העיקר לדידן להורות שדי בעונה אחת לעונה בינונית, כפי זמן ראייתה האחרונה"); THK 2:3, p. כז [26]; YT 189:1 note א, p. רי [214]; SA 184:2
  - Who holds otherwise: Night and day: the Kreisi Upleisi and SAH, whom he quotes there (p. פג [133]) and answers again in gilyon 43 (p. פה [135]); R. M. Sternbuch, Toras Hamishpachah, pp. כח and ל (Otzar 859), whom he quotes in gilyon 43 without naming the author; some Ashkenazim (THK 2:3, p. כז [26]); BB 9:7
- `mordechai-eliyahu`: The onah of the sighting (`SIGHTING_ONAH`), with the onah before it (next row)
  - Who holds it: DT p. ס [69] ("חוץ מעונה בינונית שראוי לחשוש גם לעונה הקודמת, כי חוששים לעונה בינונית כלוסת קבוע"); DTH 6:5, pp. 92 to 93 [90 to 91]; DTH 6:5 Q&A ג, p. 92 [90] ("חומרא זו יכולה להביא תקלה ועל כן לא נכנסו לזה"; posthumous edition only)
  - Who holds otherwise: An Ashkenazi woman without a vest kavua keeps night and day and needs no hataras nedarim: DTH 6:5 Q&A ה, p. 93 [91] ("ת: צריכה לפרוש לילה ויום. ולא לעשות התרת נדרים"; posthumous edition only). Night and day, whatever the onset: BB 9:7

### `vestos.onah-before-beinonis`: The onah before onah beinonis

- `chassidish`: Not kept (`NEVER`) **(ADR 0147)**. When day 30 is also the date, the date vest's own Or Zarua onah (BB 9:5, `vestos.or-zarua-vestos`) falls on that day
  - Who holds it: BB 9:8 ("כשאינו ביום החודש", as "י"א"); NG Niddah 91:7, p. תתכ [52834:276] ("למעשה נתפשט ההוראה להקל"); R. Y. C. M. Friedman, Satmar dayan (BB 9 n. 10); Klausenburg (Divrei Yatziv YD 72; NG Niddah 92 n. 37)
  - Who holds otherwise: Kept after a night onset (`AFTER_NIGHT_ONSET`): Taharas Yisrael 189:6 and the Pupa Rav's glosses on Keren Ledavid 178 (both in BB 9 n. 10, as "יש סוברים"); OH 184 n. כא, p. כו [176959:30]; Sugah 31:3. Kept after any onset ("ה' עונות"): Agurah 189:1, from his teachers. N. 10 adds that the practical difference is small, since relations by day are forbidden anyway ("שהרי ביום בלא"ה אסור לשמש")
- `general-ashkenazi`: Kept after a night onset (`AFTER_NIGHT_ONSET`)
  - Who holds it: SSH 184:2:3, p. שפ [387] ("ואשה שוסתה הי' בעונת לילה יש לפרוש גם עונת או"ז ביום כ"ט, אך בעונת יום אין מחמירים לפרוש גם ביום כ"ט"); 189:1:5, p. שצג [400]
  - Who holds otherwise: Not kept (`NEVER`): as Chassidish
- `chabad`: Not kept (`NEVER`)
  - Who holds it: Hendel p. 173 [85199:169]: some keep an Or Zarua onah, but the Alter Rebbe neither rules so nor mentions it; KDT keeps one onah for a vest and the 24 hours of day 30 for onah beinonis, and never names an Or Zarua onah (searched "אור זרוע", none; OCR only); TK 24:29, p. תריא [26966:253]: for those who follow the SAH, the 24 hours of day 30 and no more, with the Or Zarua as other communities' custom (n. 57)
  - Who holds otherwise: Kept: RME DT p. ס. After a night onset: the Pupa Rav (BB 9 n. 10); Sugah 31:3
- `mordechai-willig`: Not kept (`NEVER`)
  - Who holds it: AM p. קכ [119], on the Or Zarua onah in general, as for `vestos.or-zarua-vestos`; he does not take up onah beinonis apart
  - Who holds otherwise: Kept after a night onset: the root (SSH 184:2:3)
- `shulchan-aruch`: Not kept (`NEVER`)
  - Who holds it: SA 184:2, p. ו-ח [29, 31] (one onah; "ומותר כל הלילה שלפניו", "ומותר ביום שלפניו ולאחריו"); BY 184, Tur p. ט [44] ("ואין טעם ושורש לדברים אלו"); Taz 184:2, p. ו [29] ("ותמוה הוא להחמיר על מה שמפורש בתלמוד לקולא בפרט בוסתות דרבנן")
  - Who holds otherwise: Kept ("ראוי"): RME DT p. ס [69], DTH 6:5. Kept, for any vest (the Or Zarua's "פורש אדם מאשתו סמוך לוסתה כ"ד שעות"; "ראוי ונכון לנהוג חומרא זו"): Bach 184, Tur p. ט [44]. After a night onset: the Pupa Rav (BB 9 n. 10), Sugah 31:3
- `ovadia-yosef`: Not kept (`NEVER`)
  - Who holds it: TH 1, 2:6, p. פג [133] ("ומותרת בכל הלילה שלפניו"); THK 2:3, p. כז [26] ("ומתרת בלילה שלפניו"; for a night onset "ומתרת ביום שלפניו"); TH 1, 2:1 note, p. סב [112] ("והכי נקטינן", ending his discussion of the Or Zarua onah), and gilyon 25 there, from his Halichos Olam ("ובפרט בוסת שאינו קבוע"); THK 2:2, p. כז [26]; YT 184:2, p. צב [96] ("וכן יש להורות"); YT letter 22, p. תשט [713] ("ובלא"ה מרן זיע"א דעתו שבזה"ז א"צ לחוש לסברת האו"ז")
  - Who holds otherwise: Kept: RME DT p. ס. For a vest kavua or onah beinonis: an author in the name of the Or L'Tzion, as reported in YT letter 22. Those who kept it may stop with hataras nedarim (TH 1, 2:1 note, pp. סג to סד [113 to 114]; THK 2:2, p. כז [26]; both speak of the onah before the vest in general)
- `mordechai-eliyahu`: Kept, whatever the onset (`ALWAYS`)
  - Who holds it: DT p. ס [69] ("ראוי"); DTH 6:5 Q&A, p. 93 [91] ("לכן, די לנו אם תחשוש לעונה קודם עונה בינונית ... וליום ההפלגה ויום החודש אין צריך לחשוש עונה קודם")
  - Who holds otherwise: Not kept: SA 184:2; ROY

### `vestos.long-cycles`: Long or short cycles

- `chassidish`: Always kept; only a vest kavua exempts (`ALWAYS_KEPT`)
  - Who holds it: BB 8:15 ("מ"מ צריכה לחוש בכל פעם לעונה בינונית כל זמן שלא קבעה לה וסת קבוע") and n. 20 ("וכן נקטינן להלכה שלא נעקר העו"ב רק בקבעה לה וסת"); Chavas Daas 186 biurim 3, 189 biurim 13 (in BB 8 n. 20); Shevet Halevi 4:101; Chut Shani
  - Who holds otherwise: Exempt after three longer cycles: Igros Moshe YD 3:46 anaf 1 (following Sidrei Taharah 189:20, "כיון שג"פ ראתה אחר שלשים"; see YD 2:72); ROY (Yalkut Taharah: three; Taharas Habayis gives no number). When 2 or more days from day 30: RME 7:19. Seems somewhat lenient: Taharas Yisrael 189:13 (BB 8 n. 20, "משמע קצת שמיקל")
- `general-ashkenazi`: Always kept; only a vest kavua exempts (`ALWAYS_KEPT`)
  - Who holds it: SSH 189:1:4, p. שצג [400] (one who never sees until after day 30 keeps days 30 and 31 like any other); 189:13:16, p. שצו [403] ("אינו נעקר אפילו לא ראתה בו בג"פ")
  - Who holds otherwise: as Chassidish
- `chabad`: Always kept; only a vest kavua exempts (`ALWAYS_KEPT`)
  - Who holds it: TK 24:26, p. תרט [26966:251] ("ובין אם הוא יותר משלושים יום, מכל מקום מכיון שלא קבעה לעצמה ווסת עליה לחשוש לעונה בינונית"); KDT 8:10, p. ל [181658:46] (while she has no vest kavua she keeps all three)
  - Who holds otherwise: After three cycles longer than 30 days: Sidrei Taharah 189:20; Igros Moshe YD 3:46; ROY (YT 189:1). Two or more days from day 30, three times: RME DT p. סז
- `mordechai-willig`: After three periods in a row that began on day 31 or later, or three by day 29, day 30 is not kept (`AFTER_THREE_PAST_30_OR_BY_29`), until three in a row come off that side. Held as a vest kavua is: bleeding again before the seven clean days are over counts neither for it nor against it, cycles before a pause and after it do not set it together, once set it lasts through one, and it waits while vestos are stopped, as in a pregnancy, and holds again after a birth or a miscarriage **(inferred)**
  - Who holds it: AM p. קכט [128], of a woman who never sees before day 31 ("א"צ, דיש לה וסת קבוע דלא פחות מל"א, שהוא וסת שלילי, ואשה שיש לה וסת א"צ לחוש לעו"ב"); p. קכד [123] ("ולעולם גם בלי הצירוף הזה מותר, וא"צ לפרוש"); (website), shiur 51. Of one who three times saw by day 29, AM p. קכט [128] ("ולכאורה נ"מ גם באשה שהוחזקה ג"פ לראות לא יותר מכ"ט יום ... וא"צ לחוש לעונה בינונית"), and his conclusion, p. קל [129] ("ונראה דגם בוסת שלילי לימים יש דין וסת קבוע וא"צ לחוש לוסת אחר או לעו"ב"), which the preset follows **(owner's decision, ADR 0145)**. Its end and the pause follow from "יש דין וסת קבוע"; p. קכט [128]: "כל ששינתה ג"פ נעקר וסת קבוע". He counts by where a full period began ("דתלוי בתחילת הוסת הגמור ולא בכתמים", AM p. קטו [114], said of stains, also in the clean days). While vestos are stopped nothing sets it, p. קכא [120] ("ממעוברת ומניקה, דקיי"ל ... דאינה קובעת וסת, דאינו אלא כמקרה"), and afterwards a vest kavua is as it was, SA 189:34, p. צח [121] ("ימי העיבור וההנקה חוזרות לחוש לוסתן הראשון"). He does not speak of cycles on both sides of a pregnancy: those that set it do not join, as עומק הטהרה, siman לו, p. רסא [166626:265], writes of a vest kavua ("לקבוע ווסת חדש מצירוף ראיות של קודם עיבור ואחר עיבור אי אפשר"), and those that end it do, as Noda BiYehuda Tinyana YD 86, p. קי [174583:331], by the view that the vest kavua is kept again once nursing ends ("ומיחשב עקירה ומצטרף עם שתי עקירות ראשונות שקודם העיבור והרי נעקר ג"פ")
  - Who holds otherwise: Always kept: the root (SSH 189:1:4); Badei Hashulchan, whom he brings there and does not follow. The notes to the Ritva (Mossad Harav Kook), which he brings on p. קכד [123], speak of one who never sees before day 32
- `shulchan-aruch`: Always kept; only a vest kavua exempts (`ALWAYS_KEPT`)
  - Who holds it: SA 189:1, p. סד [87] ("כל אשה שאין לה וסת קבוע"; "ואם יש לה וסת קבוע ... חוששת לזמן הידוע"), with no exemption for long cycles. Taz 189:1, p. סד [87], makes the kavua exemption explicit: "אין צריכה לחוש לסתם עונה שהוא שלשים יום, אלא זמן הידוע לחוד, כיון שיש לה וסת קבוע". BB 8:15
  - Who holds otherwise: After three cycles longer than 30 days: Sidrei Taharah 189:20; Igros Moshe YD 3:46; ROY (YT 189:1). Two or more days from day 30, three times: RME DT p. סז [76]
- `ovadia-yosef`: After three periods in a row that began on day 31 or later, day 30 is not kept (`AFTER_THREE_PAST_30`)
  - Who holds it: YT 189:1 note א, p. רי [214] (R. Yitzchak Yosef's words, in brackets: "ואשה שהוחזקה ג' פעמים רצופות שאינה רואה דם אלא לאחר ל' יום, וכגון שרואה מ-31 יום ומעלה, אינה צריכה לחוש ליום ה-30"); TH 1, 3:8 note, p. קנט [209], his own, gives no number: after first requiring day 30 he relies on the Ritva where she always sees after day 30 and "הוחזקה שלא לראות", "וכן נראה עיקר למעשה. והמחמיר תע"ב"; YT 184:36, p. קיח [122] ("אינה צריכה לחוש לעונה בינונית, והמחמיר בזה תבוא עליו ברכה"); THK 2:3, p. כח [27]; 16:14, p. רלט [238] (no bedikah either; "והמחמיר בזה לענין פרישה, תבוא עליו ברכה")
  - Who holds otherwise: Always kept: SA 189:1; BB 8:15. Two days from day 30, with the date too: RME DT p. סז
- `mordechai-eliyahu`: Set three times that she does not see before day 32, or not after day 28: onah beinonis and yom hachodesh are not kept, only the haflagah; one sighting inside ends it (`THREE_AWAY_HAFLAGAH_ONLY`)
  - Who holds it: DT p. סז [76] ("כל מספר ימים שנקבע לאשה בג' פעמים, שאינה רואה לפניו או אחריו, הרי הם כוסת חצי קבוע ... ודוקא עד 28 ומ־32 אבל הרואה עד 29 או מ־31 וכ"ש מ־30, חוששת לג' התאריכים"); DTH 7:17 to 7:19, pp. 104 to 105 [102 to 103]; DT p. עז [86] and DTH 7:55, p. 117 [115] (applied to a rising dilug of 35, 36, 37: onah beinonis stops from the fourth sighting, "כי אשה זו כבר הוחזקה שאינה רואה ביום ה־30"; that list still names "ימי החודש")
  - Who holds otherwise: Always kept: SA 189:1; BB 8:15. After three cycles over 30 days, onah beinonis only: ROY (YT 189:1)

### `vestos.long-cycles-after-a-pause`: Long or short cycles, after a pregnancy, birth or miscarriage

- `chassidish`: Kept again (`KEPT_AGAIN`), the app's stricter side; moot, as nothing sets onah beinonis aside here
  - Who holds it: as `vestos.long-cycles`: always kept
  - Who holds otherwise: Set aside still (`STAYS_SET_ASIDE`): RME
- `general-ashkenazi`: As Chassidish (`KEPT_AGAIN`); moot
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish; R. Mordechai Willig
- `chabad`: As Chassidish (`KEPT_AGAIN`); moot
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: Set aside still: the exemption is held as a vest kavua is (`STAYS_SET_ASIDE`) **(inferred, ADR 0147)**
  - Who holds it: as for `vestos.long-cycles`: AM p. קל [129] ("יש דין וסת קבוע")
  - Who holds otherwise: Kept again: the Shulchan Aruch cell, the app's stricter side
- `shulchan-aruch`: As Chassidish (`KEPT_AGAIN`); moot
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: As the root (`KEPT_AGAIN`)
  - Who holds it: The app's stricter side; no ruling of his found **(owner's decision, ADR 0162)**
  - Who holds otherwise: Set aside still: RME, Darchei Taharah Hashalem 7:95 Q&A לד, p. 130 [642878:128]
- `mordechai-eliyahu`: Set aside still (`STAYS_SET_ASIDE`) **(ADR 0150)**. Only onah beinonis: she keeps yom hachodesh again until her cycles set it aside anew **(inferred: he answers of onah beinonis alone, and 7:95 has her begin like one with no vest)**. Bleeding while the other vestos are stopped does not end it **(inferred: it is of the pregnancy or the birth, not one of her cycles)**
  - Who holds it: DTH 7:95 Q&A לד, p. 130 [642878:128] (one who always sees after 40 days, after a birth: "האם נשאר לה דינה כבעלת וסת חצי קבוע לענין שפטורה לפרוש ביום עונה בינונית? ת: כן"; posthumous edition only)
  - Who holds otherwise: Kept again: the root, the app's stricter side

### `vestos.beinonis-bedikah-days`: Bedikah: which days

- `chassidish`: On day 30 and on day 31; she stays separated until it is done; he asks her before relations (`DAYS_30_AND_31`)
  - Who holds it: BB 11:1 ("נוהג בו פרישה ובדיקה", days 30 and 31), 11:3, 11:9 ("אסורה לבעלה עד שתבדוק"), 11:12 ("אסור לבא עליה עד שישאלנה אם היא טהורה"); SA 189:4 ("דינה כוסת קבוע")
  - Who holds otherwise: Day 30 only (its only day of onah beinonis): SAH 189 s.k. 1 ("בו ביום"). The booklet and ADR 0027: day 30 only
- `general-ashkenazi`: On day 30 and on day 31; she stays separated until day 30's is done, and is permitted without day 31's (`DAY_30_AND_ASK_ON_31`)
  - Who holds it: SSH 184:9:2, p. שפב [389] (a bedikah on both days; after a night onset, by the letter of the law none on the day of day 31, unless she feels her usual signs); 184:9:8, p. שפג [390] ("ובוסת קבוע או בעונה בינונית ביום ל' ולא בדקה, אסורה עד שתבדוק. וביום ל"א אם לא בדקה בו - אך בדקה ביום ל' - מותרת בדיעבד, אך לכתחילה תבדוק")
  - Who holds otherwise: Separated until day 31's is done too (`DAYS_30_AND_31`), and day 30 only (`DAY_30`): as Chassidish
- `chabad`: Day 30 (`DAY_30`); she stays separated until it is done
  - Who holds it: SAH 189 s.k. 1, p. קכו [27194:130] ("וגם צריכה לבדוק עצמה בו ביום לכתחלה"); TK 24:17, p. תרב [26966:244]
  - Who holds otherwise: Days 30 and 31: BB 11:1
- `mordechai-willig`: Day 30's, best made by day on day 31 (`DAY_30_BEST_ON_31`): the app asks for it from the morning of day 31. She stays separated until it is done, so one made sooner, once day 30's onah has begun, permits her sooner
  - Who holds it: AM p. קכג [122]: "ולענין בדיקה נראה דעדיף לבדוק ביום ל"א, דכן משמע בשיטת רש"י והרמב"ן, אא"כ רוצה לשמש בליל ל"א (כשעונה בינונית ביום ל')"; he rules as the Rashba, whom he brings that she is forbidden until she checks ("ה"ז אסורה עד שתבדוק")
  - Who holds otherwise: On day 30, and asked for on day 31: the root (SSH 184:9:2 and 8)
- `shulchan-aruch`: Day 30 (`DAY_30`); she stays separated until it is done
  - Who holds it: SA 189:4, p. סד [87] ("ועונה בינונית שהיא לשלשים יום דינה כוסת קבוע", that is, "אסורה לשמש עד שתבדוק"); Shach 189:7, p. סד [87]; BY on 189:4, Tur p. מט [84] (the Rashba: "עונה בינונית שהיא לשלשים יום הרי [היא] לה כוסת קבוע"), and Bach 189:1, 5, p. מז [82], מט [84]; Tur 184, p. יז [52] ("ואסור לסוף שלשים יום עד שתבדוק")
  - Who holds otherwise: Days 30 and 31: BB 11:1. The Mechaber rules otherwise in SA 184:9, p. יב-יד [35, 37], where his unattributed ruling is lenient ("עבר הוסת ולא בדקה ולא הרגישה טהורה בלא בדיקה") and day 30 appears only as "ויש אומרים שאסורה עד שתבדוק ... או שהוא יום שלשים", with the Rema "והכי נהוג וכן הוא לקמן סימן קפ"ט". The BY (p. מט [84]) gives the lenient view as the Rif and Rambam's, through the Ran, who calls it "קולא יתירה"
- `ovadia-yosef`: Day 30 (`DAY_30`); she stays separated until it is done
  - Who holds it: TH 1, 3:5, p. קמב [192]; THK 3:3 to 3:5, pp. מא to מב [40 to 41] ("אסור לה לשמש עם בעלה עד שתבדק עצמה"), and 3:8, p. מג [42]; YT 184:28, p. קיב [116] ("ועונה בינונית [יום השלושים] דינה כוסת קבוע, ואסורה עד שתבדוק"; they may skip it if they will not be together before her vest anyway), 184:33, p. קטו [119], and 184:35, p. קיח [122] ("עונה בינונית המחייבת בדיקה לעיכובא"); SA 189:4
  - Who holds otherwise: Days 30 and 31: BB 11:1
- `mordechai-eliyahu`: Day 30 (`DAY_30`); she stays separated until it is done
  - Who holds it: DTH 6:11, pp. 95 to 96 [93 to 94] ("להלכה נפסק, שביום הוסת לבעלת וסת קבוע, ובעונה בינונית לבעלת וסת שאינו קבוע, אסורה עד שתבדק"); DT p. סא [70] (the same, "עד שתבדוק"); KDH 155 n. י, p. תקצט [621] ("בכל מקרה אחרי עונה בינונית ואחרי וסת קבוע אסורה לשמש עד שתבדק"); KDH 155:9, p. תר [622] ("אך עונה בינונית שהוא יום השלשים, דינה כמו וסת קבוע"); SA 189:4
  - Who holds otherwise: Days 30 and 31: BB 11:1. For one who keeps day 31 too: only a bedikah, DTH Q&A on 7:10, p. 102 [100] ("ת: לא, רק בדיקה"), and if she did not check she is permitted after the fact, DTH 6:11 Q&A ט, p. 96 [94] ("ת: מותרת בדיעבד"); posthumous edition only

### `vestos.beinonis-bedikah`: Bedikah: when

- `chassidish`: At least once on each of days 30 and 31, best after sunset at the end of the day; any bedikah from the start of the day onah on counts, after sunset included (`ONCE_IN_DAY_ONAH`). The full order of five is not asked for; a five-bedikos option or reminder can come later
  - Who holds it: As we practise (BB 11:3 [611015:129 to 130]), the full order: five bedikos across days 30 and 31: at the start of night 30; on rising on day 30 (after sunrise); after sunset ending day 30, which also serves night 31; on rising on day 31; after sunset ending day 31. On onah beinonis the end-of-day bedikah is better after sunset (BB 11 n. 10: "בעו"ב נכון יותר שתבדוק לאחר השקיעה"). If she cannot do that many, at least one, in the onah of the onset (BB 11:4)
  - Who holds otherwise: Only in the onah of the onset: "יש מורין", BB 11 n. 11. An extra bedikah in the onah of the onset (some say on day 30 only): "יש מורין", BB 11:3 and n. 12 (R. Sh. Y. T. Pollak of Landsberg). End of the day at sunset itself: "יש מורין", and the Pupa Rav, a few minutes before sunset until after it (BB 11 n. 10). Once, on day 30, lechatchilah, at no stated time: SAH 189 s.k. 1 ("וגם צריכה לבדוק עצמה בו ביום לכתחלה"; the Kehot editors refer the time to Taharah Kehalachah 24:7 and add "ובדיעבד אפילו למחר"). A Chabad guide (Mivtza Taharas Hamishpacha) puts it near sunset (website, not checked in print)
- `general-ashkenazi`: At least once in each onah kept (`EACH_ONAH`)
  - Who holds it: SSH 184:9:2, p. שפב [389], and p. לד [41]: on day 30 as on the day of a vest, and once in the other onahs; the night of day 31 after a day onset is left open ("צ"ע אם אפשר להקל שלא לבדוק"), and so kept here. In the onah of the onset three times is good and twice the least, and once, at its end, for her who finds it hard (184:9:1), which the app does not ask for
  - Who holds otherwise: as Chassidish
- `chabad`: Once, at the end of day 30, before sunset (`ONCE_NEAR_END`)
  - Who holds it: TK 24:17, p. תרב [26966:244] ("תבדוק עצמה בסוף יום זה לפני שקיעת החמה"; ideally again after nightfall, which the app does not ask; his n. 34 and biurim א find the SAH's own time unclear); SAH 189 s.k. 1 ("בו ביום לכתחלה"; the Kehot editors refer its time to TK 24:7 and add "ובדיעבד אפילו למחר"); Mivtza, near sunset (website). KDT 9:5 to 6, pp. לד to לה [181658:50 to 51], gives only the rule for every vest: from the hour of the onset before the onah ends (n. 6: SAH 189 s.k. 4)
  - Who holds otherwise: At least once on each of days 30 and 31, best after sunset at the end of the day: Chassidish (BB 11:3; 11 n. 10). At the start and end of the onah: RME DTH 6:8
- `shulchan-aruch`: Once, in the onah that is kept, near its end (`ONCE_NEAR_END`) **(choice)**
  - Who holds it: SA 184:9, p. יב [35] ("שאר נשים צריכות בדיקה כשיגיע הוסת") says a bedikah in the onah and not when in it. Near its end follows TH 3:2, p. קלד-קלה [184, 185] ("ועיקר הבדיקה תהיה קרוב לסוף העונה"; he adds "וטוב שתהיה הבדיקה בתחלת העונה וגם בסופה"), said of every vest, the nearest Sephardi statement
  - Who holds otherwise: At least once on each of days 30 and 31, best after sunset at the end of the day: Chassidish (BB 11:3, which gives five as the full order; 11 n. 10). Once on day 30, at no stated time: SAH 189 s.k. 1. At the start and end of the onah: RME DTH 6:8
- `ovadia-yosef`: Once, in the onah kept (day or night, by her last onset), near its end; better at its start and its end (`ONCE_NEAR_END`)
  - Who holds it: TH 1, 3:2 note ב, p. קלה [185] ("ועיקר הבדיקה תהיה קרוב לסוף העונה, וטוב שתהיה הבדיקה בתחלת העונה וגם בסופה"); THK 3:3 to 3:4, pp. מא to מב [40 to 41] ("צריכה להיות קרוב לסוף העונה ... וטוב שתבדק גם בתחלת עונת וסתה וגם בסוף עונת וסתה"); YT 184:29, p. קיב [116] ("די לה בבדיקה בסוף העונה"), and 184:32, p. קטו [119]
  - Who holds otherwise: Start and end, with a cloth between: RME DTH 6:8. A cloth through the onah, Chavas Daas: "המנהג פשוט שלא כדברי החוות דעת" (TH, part F)
- `mordechai-eliyahu`: Two bedikos, at the start and the end of the onah kept, and a moch dachuk (or a tampon or tight white undergarment) through the onah, DT: "הבדיקה הטובה ביותר", DTH: "טוב" (`START_AND_END`). When the closing bedikah is done differs between the editions: DT p. סא [70], in his lifetime, at the start of the next onah ("אם עונתה ביום תבדוק עצמה [ב]תחילת הלילה שאחריו, ואם עונתה בלילה תבדוק עצמה בתחילת היום שאחריו. לילה לענין זה: מיציאת הכוכבים ויום מהנץ החמה"); DTH 6:8, p. 94 [92], posthumous, inside the onah (day: after sunrise and before sunset; night: at nightfall and before sunrise), and a woman at work may do the last about two hours before sunset (Q&A ז, "ת: כשעתיים לפני השקיעה")
  - Who holds it: DT p. ס [69] ("בודקת בדיקה פנימית יסודית בתחילת העונה שחוששת בה ובסופה"; moch dachuk, tampon or "בגד תחתון לבן המהודק לגוף") and DT p. סא [70]; DTH 6:8 to 6:9 and Q&A ז, pp. 94 to 95 [92 to 93] ("בודקת בדיקה פנימית יסודית בתחלת העונה ובסופה"; "ת: כשעתיים לפני השקיעה"); the cloth: Shu"t HaRav HaRashi 5748-49, 154, pp. 372 to 373 [Otzar 199578: 375 to 376] (reprinted DTH 6:9 Q&A ח, p. 95 [93]; in his name, by his assistant: "ואין זה חומרא בלבד, אלא חומרא הקרובה לדין"); KDH 155 n. יא, p. תר [622]
  - Who holds otherwise: Once, near the end: ROY TH 3:2. At least once on each of days 30 and 31, best after sunset at the end of the day: Chassidish (BB 11:3, which gives five as the full order; 11 n. 10). Once on day 30, at no stated time: SAH 189 s.k. 1

### `vestos.reminder-bedikah-until`: Until when a reminder bedikah after an onah is asked for

- `chassidish`: The later of a day after the onah and the end of the second onah after it (`SECOND_ONAH_OR_A_DAY`) **(owner's decision, ADRs 0086 and 0147)**. Only a reminder, never a ruling: whether a late bedikah is needed is in `vestos.beinonis-bedikah` and `vestos.kavua-uprooting`
  - Who holds it: the app's own reading: Code of Jewish Family Purity, p. 69, gives a day after the onah, after which the vest lapses; counted in onahs, the second onah after can end later than a day, so the later of the two is kept. No sefer gives the second onah. A bedikah after the day: BB 11:9 n. כ
  - Who holds otherwise: A day after the onah (`A_DAY`): Code of Jewish Family Purity, p. 69; the app before this setting
- `general-ashkenazi`: As Chassidish (`SECOND_ONAH_OR_A_DAY`), only a reminder **(ADRs 0086 and 0147)**
  - Who holds it: as Chassidish. Related: a vest that is not kavua that passed with no bedikah leaves her permitted, though some ask for a wiping (SSH 184:9:8, p. שפג [390])
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish (`SECOND_ONAH_OR_A_DAY`), only a reminder **(owner's decision, ADRs 0086 and 0147)**
  - Who holds it: as Chassidish. Related: a late bedikah, KDT 9:8, p. לה [181658:51]; SAH 184:29, p. מא [27194:45]
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: None is asked for (`NOT_ASKED`)
  - Who holds it: AM p. קכב [121] ("ע"כ א"צ בדיקה לכתחילה בשעת וסת שא"ק") and p. קכג [122] ("אבל א"צ לבדוק בוסת שא"ק"), as the Rashba; he first notes that the proof can be put off ("ויש לדחות")
  - Who holds otherwise: A day after the onah (`A_DAY`): Code of Jewish Family Purity, p. 69
- `shulchan-aruch`: As Chassidish (`SECOND_ONAH_OR_A_DAY`), only a reminder **(owner's decision, ADRs 0086 and 0147)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish

### Note: `mordechai-eliyahu`

DTH 6:8 speaks of a woman who has no vest haguf and no vest of an hour (DTH 6:7 to 6:8, p. 94 [92], and DT p. ס [69]).
For an Or Zarua onah no bedikah is needed (DTH 6:2, p. 91 [89], and DT p. נט [68]: "אולם בדיקות ביום הוסת, כדלקמן,
צריכה לעשות רק בעונת הוסת").

## Or Zarua (the onah before the vest)

### `vestos.or-zarua-vestos`: For which vestos

- `chassidish`: Every vest, kavua or not (`EVERY_VEST`)
  - Who holds it: BB 9:3 to 5, p. צג-צה [113-115] (9:3: "שתמיד צריכין לנהוג בפרישות גם בעונה הקודמת לעונת הוסת משום עונת אור זרוע"; 9:5: "עונת אור זרוע נוהג אפילו בוסת שאינו קבוע, בין בוסת החודש, ובין בוסת הפלגה"); Chasam Sofer YD 179 (BB 9 n. ה, ו); OH 184:4; Agurah 184:2 ("נוהגים להחמיר"); Sugah 31:1 ("מנהגנו להחמיר ... אפילו בוסת שאינו קבוע"); Megged 184:2; Chayei Halevi 184:4 to 5; Shach 184:7; Bach (as a stringency); Ben Ish Chai, Tzav 1
  - Who holds otherwise: Not kept: SA 184:2; Beis Yosef; Taz 184:2; Kreisi Upleisi 184:4; Chavas Daas biurim 184:3; Aruch Hashulchan 184:20; ROY 2:1; Chabad (Taharah Kehalachah 24:29 n. 57). Kavua only, with the onah before onah beinonis always kept (`vestos.onah-before-beinonis`): RME 6:2 to 5 ("ראוי"). Kavua only: Teshuras Shai 275 (BB 9 n. ו; BB 18 n. יז gives סי' רע"ד), Pri Hasadeh 1:70 (BB 9 n. ו)
- `general-ashkenazi`: Every vest, kavua or not (`EVERY_VEST`)
  - Who holds it: SSH 184:2:2, p. שפ [387] ("יש להחמיר לפרוש גם עונה שקודם עונת הוסת והיא עונת אור זרוע, בין בוס"ק ... ובין בוסת שאינו קבוע"); 189:2:9, p. שצג [400]; p. כב [29]
  - Who holds otherwise: as Chassidish
- `chabad`: None (`NONE`)
  - Who holds it: Hendel p. 173 [85199:169] (the Alter Rebbe neither rules nor mentions it); TK 24:29 with n. 57, p. תריא [26966:253]; KDT, one onah for every vest (8:8, p. כט [181658:45]), with no Or Zarua onah anywhere (OCR search)
  - Who holds otherwise: Every vest: BB 9:3 to 5; Chasam Sofer YD 179; Shach 184:7. A vest kavua only: RME DT p. נח
- `mordechai-willig`: None (`NONE`)
  - Who holds it: AM p. קכ [119] ("ובתוה"ש (שם) פסק כרוב הפוסקים והשו"ע, דלא כהאו"ז והש"ך, ובפרט דקיי"ל וסתות דרבנן"); (website), shiur 45, as his own view
  - Who holds otherwise: Every vest: the root (SSH 184:2:2); Shach 184:7
- `shulchan-aruch`: None (`NONE`)
  - Who holds it: SA 184:2, p. ו to ח [29, 31] ("עונה אחת ... ומותר כל הלילה שלפניו ... בין שקבעה וסת בשלש פעמים או בפעם אחת"); BY 184, Tur p. ט [44] ("ואין טעם ושורש לדברים אלו ... על דברי אור זרוע חומרא יתירה היא"); Taz 184:2; PT 184:4 calls the Or Zarua "שלא נזכר בשו"ע כלל"; ROY TH 2:1
  - Who holds otherwise: Every vest: Bach, Tur p. ט to י [44 to 45] ("ראוי ונכון לנהוג חומרא זו"; "בכל וסת יש לנהוג בחומרא דאור זרוע"); Shach 184:7, p. ח [31], where she has no fixed hour in the day ("ובהכי מיירי האור זרוע"), which his Nekudos Hakesef 184:1, p. ז [30], takes to be so today, as PT 184:7 and 184:11 read him ("דנשי דידן אין להם שעה קבועה"); BB 9:4. A vest kavua only: RME DT p. נח [67] ("ראוי להחמיר")
- `ovadia-yosef`: None (`NONE`)
  - Who holds it: TH 1, 2:1 note, p. סב [112] ("שכולם פסקו להקל נגד חומרת האור זרוע והש"ך ... והכי נקטינן"); YT 184:2, p. צב [96] ("שהפרישה היא רק עונה אחת, וכן יש להורות"); THK 2:2, p. כז [26] (those who keep it "רשאים הם לבטל מנהגם על ידי התרה"); YT 184:2 note, p. צג [97] ("הדבר ברור שיכולים לבטל מנהגם ע"י התרה"); YT, Michtavei Halachah, letter 22, p. תשט [713] ("מרן זיע"א דעתו שבזה"ז א"צ לחוש לסברת האו"ז"; for those who keep it by custom, "גם בוסת שאינו קבוע צריך לפרוש ב' עונות")
  - Who holds otherwise: A vest kavua: RME. Every vest: BB 9:4; Ben Ish Chai, Tzav 1
- `mordechai-eliyahu`: A vest kavua (`KAVUA_ONLY`)
  - Who holds it: DT pp. נח to נט [67 to 68] ("וראוי להחמיר ולפרוש מתשמיש עונה אחת קודם העונה האסורה"; for a vest kavua, p. נט [68]: "וראוי לפרוש גם עונה קודם"; with no vest kavua, p. ס [69]: "ואינה צריכה להחמיר ולפרוש עונה קודם. חוץ מעונה בינונית"); DTH 6:2 to 6:5, with Q&A ב on 6:2, p. 91 [89] ("החשש לעונה קודמת הוא חומרא שחוששים לה רק בוסת קבוע, ובעונה בינונית לאינו קבוע. אבל ביום החודש לאינו קבוע – לא חוששים"), and Q&A ה on 6:5, p. 93 [91] (for a kavua "טוב לחוש"; "ודיינו שהחמרנו בדבר שיש לו עיקר, היינו וסת קבוע"; for a haflagah and a date of a vest that is not kavua, "אין צריך לחשוש עונה קודם")
  - Who holds otherwise: None: SA 184:2; ROY. Every vest: BB 9:4. KDH 155 n. ב, p. תקצז [619], glossing KSA 155:2 "וכן יש לנהג", words it with no limit: "יש מקום להחמיר ולפרש עונה קדם היום שצריכה לראות בו"

### `vestos.or-zarua-carried-over`: Before carried-over vestos

- `chassidish`: Kept (`KEPT`)
  - Who holds it: BB 9:10 ("צריכה לחוש להעונה שבה ראתה, ולעונת אור זרוע"), "מפי גדולי הוראה" (n. יא*), and 9:11 for a longer haflagah not yet uprooted ("ולילה שלפניו צריכה לחוש משום עונת אור זרוע"), p. צז [117]
  - Who holds otherwise: Not kept: "ויש מורין דבוסות הישינות אלו א"צ לחוש לעונת או"ז", and in a case of need ask a rav (BB 9 n. יא*)
- `general-ashkenazi`: Kept (`KEPT`) **(cautious default)**: SSH does not speak of these vestos by name
  - Who holds it: as Chassidish
  - Who holds otherwise: Not kept, as one may infer from SSH 184:2:14, p. שפא [388], and p. כב [29]: in days of doubt it is kept only before a vest kavua, the vest of the latest sighting and onah beinonis. Also as Chassidish
- `chabad`: Not kept (`NOT_KEPT`); moot, as no vest has an Or Zarua onah
  - Who holds it: moot here: no vest has an Or Zarua onah in this preset (`vestos.or-zarua-vestos`), so none is carried over
  - Who holds otherwise: Kept: BB 9:10
- `mordechai-willig`: Kept (`KEPT`); moot, as no vest has an Or Zarua onah
  - Who holds it: moot here: no vest has an Or Zarua onah in this preset (`vestos.or-zarua-vestos`), so none is carried over
  - Who holds otherwise: Not kept: BB 9 n. יא*
- `shulchan-aruch`: Not kept (`NOT_KEPT`); moot, as no vest has an Or Zarua onah
  - Who holds it: as above
  - Who holds otherwise: Kept: BB 9:10
- `ovadia-yosef`: Not kept (`NOT_KEPT`); moot
  - Who holds it: as above
  - Who holds otherwise: Kept: BB 9:10
- `mordechai-eliyahu`: Not kept (`NOT_KEPT`)
  - Who holds it: Inferred: a yom hachodesh of a vest that is not kavua has no Or Zarua onah (DT p. ס [69], "ואינה צריכה להחמיר ולפרוש עונה קודם. חוץ מעונה בינונית"; DTH Q&A ב on 6:2, p. 91 [89], "אבל ביום החודש לאינו קבוע – לא חוששים"; DTH Q&A ה, p. 93 [91], "וליום ההפלגה ויום החודש אין צריך לחשוש עונה קודם"). So the earlier yom hachodesh that DT p. סז [76] and DTH 7:16, p. 104 [102] carry over ("חשש יום החודש הקודם ... לא נעקר בראיתה החדשה") has none either. Neither passage speaks of the Or Zarua onah by name. Moot here, as only a vest kavua and onah beinonis have an Or Zarua onah
  - Who holds otherwise: Kept: BB 9:10

### `vestos.or-zarua-on-mikvah-night`: On mikvah night

- `chassidish`: Kept like the vest itself, so mikvah night moves by the vest's setting (`KEPT`) **(ADR 0147)**
  - Who holds it: NG Niddah 91:8, pp. תתכ to תתכא [52834:276 to 277]: some permit it through a rav, but the later poskim forbid it ("וכן נתפשט ההוראה"). BB 11:13, p. קטז [136]: where the rav requires separation, "לא תטבול באותו הלילה ... אלא תמתין עד יום המחרת"; Agurah (pos 67, "וכן המנהג להחמיר")
  - Who holds otherwise: Ask a rav, the date kept (`ASK_RAV`): BB 18:6, 11:13 ("תעשה שאלת חכם"); OH 184:4 n. כ, p. כו [176959:30], and Berachas Yehudah 5:5, p. פח [658554:88] (a rav may permit, with a bedikah first). Waived: Megged 184:2 ("שפיר מקילין"). Maharsham 6:97 lenient; Chasam Sofer YD 179 stringent even for a vest that is not kavua (lenient only where there is no other way, "וכדי שלא תתגרש"); in practice "תלוי לפי ראות עיני המורה, ובפרט ברגילה לראות תמיד ביום" (BB 18 n. יז, p. ריט [239])
- `general-ashkenazi`: Waived, with a bedikah before (`WAIVED_AFTER_BEDIKAH`); kept when she immerses on a night that was not planned, as no note told her of the bedikah **(cautious default)**
  - Who holds it: SSH 184:2:2, p. שפ [387] ("ובליל טבילה ... מותרת בעונה זו בלי התרה, אם עדיין אין לה הרגשה של סימני הגוף, ותבדוק קודם תשמיש"); p. כב [29]
  - Who holds otherwise: as Chassidish
- `chabad`: Waived (`WAIVED`); moot, as Chabad keeps no Or Zarua onah
  - Who holds it: Hendel p. 173; Taharah Kehalachah 24:29 n. 57
  - Who holds otherwise: Ask a rav: BB 18:6
- `mordechai-willig`: Waived, with a bedikah before (`WAIVED_AFTER_BEDIKAH`); moot, as no vest has an Or Zarua onah
  - Who holds it: moot here: no vest has an Or Zarua onah in this preset (`vestos.or-zarua-vestos`)
  - Who holds otherwise: Ask a rav: BB 18:6
- `shulchan-aruch`: Waived (`WAIVED`); moot, as no vest has an Or Zarua onah
  - Who holds it: as above; PT 184:4, p. ו [29]: Tiferes LeMoshe, where tevilah cannot come earlier ("אין להחמיר בליל טבילתה ... משום עונה שלפני עונת וסתה כדעת האור זרוע"), and the PT himself, rather than count the seven days earlier ("יותר טוב לחוש לחומרת הרמ"א ז"ל מלחוש לחומרת האור זרוע שלא נזכר בשו"ע כלל"); Chasam Sofer YD 179 (PT 184:4), a woman whose vest keeps changing ("להתיר בעונה הסמוכה לעונת ראיה כדי שלא תתגרש"); Chasam Sofer YD 170 (PT 184:22, p. טו [38]), mikvah night on the day her husband leaves on a journey ("בעונה דאביאסף ודאור זרוע בהאי יש להקל קצת")
  - Who holds otherwise: Ask a rav: BB 18:6. Not waived: Agurah
- `ovadia-yosef`: Waived (`WAIVED`); moot
  - Who holds it: as above. For those who keep it by custom, his sefarim quote only leniency on mikvah night: the Tiferes Tzvi in TH 1, 2:15 note, p. קטז [166] ("אם חל ליל טבילה אז, יש להקל משום מצות עונה"); the Ein Yedid in YT 184:2 note, p. צד [98] ("וכגון שחל ליל הטבילה בעונת או"ז דאז אין להחמיר"), quoted while rejecting its main ruling, and again in YT 184:23 note, pp. קט-קי [113-114] ("אולם בעונת או"ז מותרת היא בכה"ג")
  - Who holds otherwise: Ask a rav: BB 18:6
- `mordechai-eliyahu`: Waived, with a bedikah before (`WAIVED_AFTER_BEDIKAH`); kept when she immerses on a night that was not planned, as `general-ashkenazi` **(cautious default)**
  - Who holds it: DTH Q&A on 6:5 (group ג, onah beinonis), p. 92 [90]: an Ashkenazi woman after a ketem, whose mikvah night is the night of day 30 (the night before the day onah of onah beinonis), may immerse and check before relations, "ת: כן" (citing PT 184:22 and Ben Ish Chai, Shanah Sheniyah, Tzav 6). Asked of the onah before onah beinonis; posthumous edition only. The Kitzur's text as printed in KDH (155:2, p. תקצז [619]): "או שחל טבילתה בלילה שלפני עונת הוסת – לא יחמיר". It names no bedikah. His note ג says nothing on mikvah night; it adds "גם כלה שליל חתנתה הוא סמוך לוסתה תשאל חכם". This is the Kitzur's wording, not his own
  - Who holds otherwise: Ask a rav: BB 18:6. DT p. סב [71] (lifetime), on a mikvah night "סמוך לוסתה": "יש המתירים אותה לבעלה ויש האוסרים, ולכן תשאל האשה שאלת חכם במקרה כזה" (citing PT 184:22 and Ben Ish Chai Tzav 6, as the DTH Q&A does). It does not say whether it means the vest's own onah or the onah before

### Note: `mordechai-eliyahu`

DT p. ס [69] and DTH 6:5, p. 93 [91] say that a woman without a vest kavua who sees sometimes by day and sometimes by
night, though she need keep only the onah of her last sighting, should also keep the onah before on all three dates
(DT: "ראו [=ראוי] להחמיר ולחשוש גם לעונה הקודמת בג' תאריכי פרישתה"). Read on the image in December 2026; it is not modelled; see
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md). A DTH Q&A (p. 92 [90]) adds that a woman with a vest
kavua on day 28 who sees sometimes by day and sometimes by night keeps both onahs ("להחמיר בשתי העונות הנ"ל").

When the husband leaves on a journey, the onah before the vest is not kept, "ובעונה שקודם וסתה צריך לפקדה ממש" (DT
p. סב [71]; KSA 155:2 in KDH, p. תקצז [619], with n. ג). Not modelled.

## Mikvah night

### `separation.mikvah-night-after-rest-day`: After Shabbos or Yom Tov

- `chassidish`: Stays; she prepares on the eve, in daylight (`PREPARE_BEFORE`)
  - Who holds it: BB 19:11 ("מנהג יפה שתרחץ ותחוף גופה היטב בביתה בערב שבת, ובמוצש"ק תחזור ותחוף גופה"; Rema YD 199:4), 19:12 ("נוהגין לטבול במוצש"ק אפילו טבילה שלא בזמנה"), 19:14 (Yom Tov), pp. רלה-רלז [255-257]; The Code of Jewish Family Purity, p. 41 (ADR 0027; not in the library, not read)
  - Who holds otherwise: The next night, as some communities do: the same, p. 42 (not read). Rema YD 197:2, pp. קעח-קפב [147781:201-205] (BB 19 n. כו), is not this: his places that do not immerse on motzei Shabbos do so only for an immersion she could have done earlier ("דמאחר שהיה אפשר לה לטבול קודם לכן"), and BB 19:12 rules "נוהגין לטבול במוצש"ק אפילו טבילה שלא בזמנה"
- `general-ashkenazi`: Stays; she prepares on the eve, in daylight, and again a little that night (`PREPARE_BEFORE`)
  - Who holds it: SSH 199:4:1, p. תמב [449], as the custom by the Rema; 197:2:10 to 11, p. תלא [438], on immersing on motzei Shabbos
  - Who holds otherwise: as Chassidish
- `chabad`: Stays; she prepares on the eve, in daylight, and washes and combs again that night (`PREPARE_BEFORE`); the app's reminder names only the eve
  - Who holds it: KDT 5:12, p. יז [181658:33] ("תרחוץ ותחוף בערב שבת ותחזור לרחוץ ולחוף (עוד פעם) במוצאי שבת"); 5:13, pp. יז to יח [181658:33 to 34] (a second night of Yom Tov: chafifah on the eve, and near the immersion she washes the hidden places with hot water); 5:8, p. טז [181658:32] (chafifah ideally by day, close to the immersion); Rema 199:4
  - Who holds otherwise: She prepares that night: SA 199:4; ROY; RME. The next night: some communities (Code of Jewish Family Purity, p. 42; not read)
- `shulchan-aruch`: Stays; she prepares that night, after Shabbos (`PREPARE_THAT_NIGHT`)
  - Who holds it: SA 199:4, p. רטז [239] ("חל טבילתה במוצאי שבת שאי אפשר לחוף מבעוד יום תחפוף בליל טבילתה"); ROY TH 3, Tevilah ד; RME DT p. קמד [153]
  - Who holds otherwise: Rema 199:4: "ומכל מקום מנהג יפה הוא שתרחץ היטב בערב שבת ובמוצאי שבת תחוף ותסרוק מעט" (washes well on the eve; that night washes her hair and combs a little); Chassidish: prepares on the eve. Both, on the eve and again that night, as the law: Shach 199:6, pp. ריג to ריד [236, 237] ("ולענין דינא נראה דבכל ענין יש לה להשתטף בחמין ביום בערב שבת ... ולחזור ולהשתטף ולחוף בליל טבילתה אם הוא חול"), and 199:9, p. רטז [239] ("דכך הוא עיקר הדין"). When Motzaei Shabbos is Yom Tov, all agree she prepares on Erev Shabbos (SA 199:6, p. רטז [239])
- `ovadia-yosef`: Stays; she washes and combs that night (`PREPARE_THAT_NIGHT`)
  - Who holds it: TH 3, Dinei Tevilah ד, p. רלז [267] ("ואם חל ליל טבילתה במוצאי שבת ובמוצאי יום טוב שאי אפשר לחוף מבעוד יום תחפוף ותרחץ בליל טבילתה") and note, p. רלח [268] ("אבל מנהגנו בא"י כדברי מרן, שחופפת ורוחצת וטובלת בליל מוצאי שבת"); THK 18:17, p. רעו [275] ("ולכן תעשה כל הכנותיה במוצאי שבת אחר צאת הכוכבים"); YT 200-201:16 and n. טז, p. תקצג [597] ("אבל מנהגנו בא"י כדברי מרן, שחופפת ורוחצת וטובלת בליל מוצ"ש"); SA 199:4. When the night after Shabbos is Yom Tov she prepares on Friday: TH 3, p. רמא [271] ("ואם חל ליל טבילתה במוצאי שבת וחל בו יום טוב, שאי אפשר לחפוף ולרחוץ, תחפוף ותרחוץ בערב שבת")
  - Who holds otherwise: On the eve: Rema 199:4; BB. On other nights she begins by day ("המנהג הכשר שתתחיל לחפוף ולרחוץ מבעוד יום", same page)
- `mordechai-eliyahu`: Stays; she washes and combs that night, calmly (`PREPARE_THAT_NIGHT`), as the root **(owner's decision, ADR 0046)**. Washing well on the eve as well is "מנהג יפה", and she washes on the eve if she cannot wash calmly that night
  - Who holds it: DT p. קמד [153] ("אשה שצריכה לטבול במוצאי שבת, תחפוף במוצאי שבת בנחת ואח"כ תטבול. ומנהג יפה הוא לחפוף היטב בע"ש ... ולחזור לחפוף ולסרוק מעט ... במוצש"ק. יש אומרים שמנהג זה הוא חיוב, אך כאמור, כל אשה תחפוף בזמן שתוכל לחפוף בו באופן הטוב ביותר, במתינות ובנחת"); DTH 15:יג and Q&A ז, p. 204 [200] ("אם יכולה לחוף ולרחוץ במתינות ובנחת במוצש"ק – תעשה כן. ואם לאו – תחפוף בערב שבת"; posthumous edition only); SA 199:4; ROY TH 3, Tevilah ד (not re-checked)
  - Who holds otherwise: She prepares on the eve: Rema 199:4 (DT calls it "מנהג יפה"; "יש אומרים שמנהג זה הוא חיוב"). When Motzaei Shabbos is Yom Tov she washes on the eve: DT p. קמה [154] ("אשה שצריכה לטבול במוצאי שבת, ובמוצאי שבת מתחיל יום טוב, תחפוף בערב שבת"); DTH 15:יד, p. 204 [200]. That night is a Yom Tov night, which the app handles apart from this setting

### `separation.yom-tov-for-a-visitor`: Yom Tov kept in Israel or abroad only, on a visit

- `chassidish`: Mikvah night and preparing for it go by Yom Tov where she is (`WHERE_SHE_IS`)
  - Who holds it: The owner's decision (ADR 0162). A woman from Eretz Yisrael abroad: she cuts her nails on chol hamoed, and washes on the eve of the last day or at night, not on the second day: NG Yom Tov 32:10 n. כב, p. רמד [52820:244]
  - Who holds otherwise: From Eretz Yisrael, she prepares abroad on the second night itself, at home and in private (`SECOND_NIGHT_AT_HOME`): ROY. A woman from abroad in Eretz Yisrael who will return keeps the second day: NG Yom Tov 57:10, p. שצו [52820:396]; Yom Tov Sheni Kehilchaso 2:1, pp. קו to קח [199382:143 to 145]; Avkas Rochel 26 [627566:147]; Chazon Ovadia, Yom Tov, p. קלג [655364:141]; Maamar Mordechai, Moadim 66:43, p. 525 [643103:510]
- `general-ashkenazi`: Where she is, so abroad she prepares before the first day (`WHERE_SHE_IS`)
  - Who holds it: Yom Tov Sheni Kehilchaso 3:31, pp. קנג to קנד [199382:190 to 191], from R. Shlomo Zalman Auerbach, of a woman from Eretz Yisrael abroad; 1:23 n. עח, p. מה [82], of a woman from abroad, who prepares before Yom Tov, and on Friday when the second day is Monday
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish (`WHERE_SHE_IS`)
  - Who holds it: The owner's decision (ADR 0162). Of melacha in general, SAH OC 496:7: one from Eretz Yisrael may not do it abroad on the second day, "אפילו בצנעא", even if he will return; and 496:11, p. 1134 [26530:253], of those from abroad in Eretz Yisrael: "אע״פ שדעתן לחזור אין עושין אלא יום א׳ כבני א״י ויש חולקין". Nothing found on preparing for the mikvah
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish (`WHERE_SHE_IS`)
  - Who holds it: The owner's decision (ADR 0162). Of melacha in general, SA OC 496:3, p. ח [183348:40]: "בני ארץ ישראל שבאו לחוצה לארץ אסורים לעשות מלאכה ביום טוב שני ביישוב אפילו דעתו לחזור". Nothing found on preparing for the mikvah
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: From Eretz Yisrael, she prepares abroad on the second night itself, at home and in private, and not before Yom Tov; on Shabbos night, before it, and from abroad in Eretz Yisrael, as the root (`SECOND_NIGHT_AT_HOME`) **(ADR 0150)**
  - Who holds it: YT 200 n. כז, pp. תרה to תרו [687329:609 to 610] ("הרי היא עושה זאת בביתה בצינעא, ואמאי ל״ת כ״ז בליל יו״ט שני שאצלה הוא יום חול לגבי מלאכות בצינעא"; "אבל לדידן אין להקל בזה לעשות ההכנות מערב יו״ט")
  - Who holds otherwise: Before the first day: GA and RME
- `mordechai-eliyahu`: Where she is, so abroad she prepares before the first day (`WHERE_SHE_IS`)
  - Who holds it: Maamar Mordechai, Moadim 66:36 to 37, p. 524 [643103:509], unless she is sure she can prepare privately on the second day; for Sephardim and Ashkenazim
  - Who holds otherwise: as Chassidish

### `separation.vest-onah-on-mikvah-night`: The vest's own onah, or day 30

- `chassidish`: Mikvah night moves (`MOVES`)
  - Who holds it: BB 18:5, pp. ריח-ריט [238-239] ("לא תלך לטבילה, ואע"פ שיתנהגו בפרישות בלילה"); n. טו: the night of day 30 is stringent "כשראיית וסתה היתה בלילה", and "ואם ראיית וסתה היתה ביום תעשה ש"ח אי יכולה לטבול בליל ל'"; BB 11:13, p. קטז [136] ("תעשה שאלת חכם"); Chavas Daas biurim 184:13; Sidrei Taharah 184:14; Binas Adam; Chasam Sofer YD 170, 179; Chochmas Adam 108:7
  - Who holds otherwise: Permitted: Knesses Yechezkel 33
- `general-ashkenazi`: She immerses, and they stay apart that night (`STAYS_APART`) **(inferred)**
  - Who holds it: SSH 184:2:2, p. שפ [387]: relations are forbidden in the onah of the vest itself "אפילו בליל טבילה"; 197:2:1, p. תל [437], and p. שג [310]: when relations are not possible that night it is still a mitzvah to immerse, for the sake of other closeness ("מצוה לטבול משום שאר קריבות, ובלבד שיודע בנפשו שלא יבא לידי מכשול"). He does not join the two himself. The night of day 30 after a day onset: some permit it with a bedikah, "אך ראוי להחמיר, ובשעה"ד תש"ח" (189:1:5, p. שצג [400])
  - Who holds otherwise: Mikvah night moves (`MOVES`): as Chassidish. Permitted: Knesses Yechezkel 33
- `chabad`: Mikvah night moves to the next night; where that is Friday night, or would put it off further, she immerses that night and they stay apart (`MOVES_ONE_NIGHT`) **(ADR 0150)**
  - Who holds it: TK 24:109, p. תרסד [26966:306] ("לכן מן הראוי לדחות הטבילה למחרת. אלא שאם למחרת הוא ליל שבת, שאסור לכתחילה לתכנן הטבילה לזמן זה, וכן כאשר כתוצאה מדחיה זו עלול להווצר מצב שיגרום לדחיה נוספת ... אזי תטבול"); Hendel ch. 5, 1:ד, p. 147 [85199:145] (when the onah of her vest falls on mikvah night she ideally does not immerse; if that would delay it further, she asks a rav). On day 30, TK n. 179*, pp. תרסה to תרסו [26966:307 to 308]: it can meet mikvah night only after a stain, dam besulim or bleeding from an examination, since onah beinonis counts from the new flow. KDT is silent
  - Who holds otherwise: Permitted: Knesses Yechezkel 33. She immerses and they stay apart on a vest kavua, and it stays on others: ROY. Ask a chacham: RME
- `shulchan-aruch`: A vest kavua: she immerses, and they stay apart that night. Any other vest, and day 30: mikvah night stays, with relations (`KAVUA_APART_OTHERS_STAY`) **(owner's decision of 29 December 2026, ADR 0162: R. Ovadia Yosef's ruling, for all three Sephardi presets)**. Where a vest kavua makes every mikvah night fall in its onah (a flow of seven days that cannot be shortened), she immerses and relations are permitted: TH 1, 2:17, p. קכא [171] ("באופן כזה לא גזרו חכמים"), with the condition in his summary, p. תקנא [601] ("אולם אם יכולה להפסיק בטהרה יום או יומיים קודם ... ותפסיק בטהרה מוקדם ככל האפשר"); THK 2:21, pp. לו-לז [35-36] ("וכל זה באפן שראיתה נמשכת שבעה ימים רצופים, ואינה יכולה לפסק בטהרה קדם לכן"); not modelled
  - Who holds it: THK 2:20, p. לו [35] ("ואם אין לה וסת קבוע, מתר לה לטבל ולשמש עם בעלה אף אם חל ליל טבילתה בעונה הסמוכה לוסתה בכל תאריכי הפרישה (הנזכרים לעיל סעיף ג)"; with a kavua "אסור לה לשמש עם בעלה ... ומכל מקום מתר לה לטבל (בברכה)"); TH 1, 2:15, p. קי [160], and note טו, pp. קי-קיח [160-168] (p. קיח: "בוסת שאינו קבוע מיהא ... בכהאי גוונא יש לסמוך על דברי המקילים"; immersion with a vest kavua: "וכן עיקר להקל בטבילה כדי להתיר שאר קריבות"); YT 184:21, p. קז [111], and n. כא, p. קח [112] ("ומ"מ העיקר שמותר לה לטבול בעונה הסמוכה לוסתה בשביל שאר קריבות"); Knesses Yechezkel 33. The Shulchan Aruch does not speak of mikvah night here
  - Who holds otherwise: Mikvah night moves (`MOVES`): the app before ADR 0162; BB 18:5. Day 30: YT 184 note כא, p. קח [112], reports from ספר אב"ש that R. Ovadia Yosef ruled in practice that she may not immerse on the night of onah beinonis ("ששמע כן ממרן אאמו"ר זיע"א, שהורה כן למעשה"), brings THK permitting, and ends "אבל להקל גם בעונה בינונית צ"ע בזה". Without a vest kavua too, relations are forbidden for the whole onah of a vest by days, kavua or not (SA 184:2, p. ח [31], "בין שקבעה וסת בשלש פעמים או בפעם אחת", with Rema "וכל זה לא מיירי אלא בוסת התלוי בימים"; 189:2, p. סד [87], "ואסורה לשמש כל אותה העונה"; a vest by hours only its hour, SA 189:3), and day 30 is kept (189:1). For a husband leaving on a journey, SA 184:10, p. יד [37], "צריך לפקוד אשתו אפילו סמוך לוסתה", and the Rema adds "ואפילו בתשמיש שרי" (Taz 184:14: "כיון דוסתות דרבנן במקום מצוה לא גזור"), though "המחמיר שלא לפקדה רק בדברי ריצוי תבא עליו ברכה". PT 184:22, p. טו [38]: Sidrei Taharah, Chavas Daas (ביאורים 13), She'ilas Yaavetz 2:10, Givas Shaul 62, Noda BiYehuda Tinyana YD 117 ("ואף בכלה"), Even Shoham 14 and Chasam Sofer YD 170 ("ואסר בפשיטות") forbid relations. Kreisi uPleisi (Machatzis Hashekel 184:29: "דלא מצינו קולא בליל טבילתה"). Permitted when she became tamei from a stain, in the onah of the vest but not at its very hour: Knesses Yechezkel 33 (PT 184:22; Be'er Heitev 184:14, p. טו [38]: "אבל בעת וסתה ממש ... אסורה, אך בסמוך לוסתה מותר"). She immerses but they do not have relations: Even Shoham 14 (PT 184:22: "מותרת לטבול אפילו בליל שבת ... כיון דכל מיני קורבא שרי רק תשמיש אסור"). Leaning to permit, by analogy to a journey, but left in doubt ("וצ"ע לדינא"): Minchas Yaakov, Toras HaShelamim 187:29 (Machatzis Hashekel 184:29, pp. טו to יז [38, 40]). Minchas Shaul, pp. שכ to שכא [629877:353 to 354], brings both sides and does not decide. Ask a chacham (`ASK_RAV`), with no ruling of his own: RME, DTH 6:19, p. 98 [96] ("יש המתירים אותה לבעלה ויש האוסרים, לכן במקרה כזה תשאל האשה שאלת חכם"); DT p. סב [71], the same; for every woman, not only a bride (DTH Q&A יב, p. 98 [96]); KDH 155 n. ג, p. תקצז [619], of a bride

### Fixed in code: The night of day 30 on mikvah night, after a period that began by day

- `chassidish`: Mikvah night moves, as after a night onset **(owner's decision until it becomes a setting, ADR 0162)**
  - Who holds it: Berachas Yehudah 5:20 with n. נד, p. צז [658554:97] ("בעונה בינונית שהוא יום שלשים, אסורה, ויש לדחות הטבילה"), who sets a night and a day onset apart for day 31 and not for day 30
  - Who holds otherwise: She asks a rav: BB 18 n. טו, pp. ריח to ריט [238 to 239] ("ואם ראיית וסתה היתה ביום תעשה ש"ח אי יכולה לטבול בליל ל'")

### `separation.day-31-on-mikvah-night`: The night of day 31

- `chassidish`: Kept like day 30, so mikvah night moves (`KEPT`) **(ADR 0147)**
  - Who holds it: NG Niddah ch. 92, p. תתכו [52834:282]: day 31 is always kept, and only in need is a rav asked; BB 18:6, p. ריט [239], leaves it to a rav ("תעשה שאלת חכם"), and keeps day 30 (BB 18:5)
  - Who holds otherwise: Ask a rav, mikvah night stays (`ASK_RAV`): BB 18:6; n. טו, pp. ריח-ריט [238-239]: the case where day 31 is not also the date ("[ולא הוי ביום החודש]"), even when the vest was seen at night; for a pregnant or nursing woman "יש להקל" (Pischa Zuta 29, with the Sidrei Taharah; Taharas Yisrael). Megged: lenient more widely. Agurah, lenient only in great need, otherwise keeps it. Set aside for a woman who always sees after day 30: NG 92:6, pp. תתכט to תתלא [52834:285 to 287], with no option for it. After a day onset: Berachas Yehudah 5:20, p. צז [658554:97]; not so OH p. עח [176959:82]
- `general-ashkenazi`: After a sighting by night, kept like day 30; after one by day, set aside (`KEPT_AFTER_NIGHT_ONSET`)
  - Who holds it: SSH 189:1:5, p. שצג [400] (after a day onset: "אך בליל ל"א כשחל ליל טבילה, מותר"; after a night one: "אין מקילים בין בליל ל' ובין בליל ל"א", but in great need on the night of day 31 when it is not the date); p. קה [112]
  - Who holds otherwise: As Chassidish
- `chabad`: Waived (`WAIVED`); moot, as Chabad keeps day 30 only
  - Who holds it: SAH 189 s.k. 1 ("ולהלכה אין לנו אלא דברי השלחן ערוך", day 30 only); KDT 8:7
  - Who holds otherwise: Ask a rav: BB 18:6
- `mordechai-willig`: After a sighting by night, kept like day 30; after one by day, set aside (`KEPT_AFTER_NIGHT_ONSET`); moot, as day 31 is not kept
  - Who holds it: moot here: day 30 alone is kept in this preset (`vestos.onah-beinonis-days`)
  - Who holds otherwise: Ask a rav: BB 18:6
- `shulchan-aruch`: Waived (`WAIVED`); moot, as day 31 is not kept
  - Who holds it: SA 189:1 (day 30 only)
  - Who holds otherwise: Ask a rav: BB 18:6
- `ovadia-yosef`: Waived (`WAIVED`); moot, as day 31 is not kept
  - Who holds it: TH 1, 2:6 note ו, p. פו [136] ("אולם אנו אין מנהגינו כן, אלא כדעת מרן שקבלנו הוראותיו, ובפרט שכן דעת רוב האחרונים, שא"צ לפרוש אלא ביום השלשים")
  - Who holds otherwise: Ask a rav: BB 18:6
- `mordechai-eliyahu`: Waived (`WAIVED`); moot, as day 31 is not kept
  - Who holds it: KDH 155 n. ד, pp. תקצז to תקצח [619 to 620] ("שאנו נוהגים יום ל', ולא יום ל"א"); DT p. סו [75] and DTH 7:10, p. 102 [100] ("ואין מחמירים כמותם")
  - Who holds otherwise: For an Ashkenazi woman who also keeps day 31: only a bedikah, without the moch dachuk or white garment through the onah, and permitted after the fact without it (DTH Q&A on 7:10 and DTH 6:11 Q&A ט, quoted under Bedikah: which days; posthumous edition only); neither speaks of mikvah night

### `separation.moved-onto-yom-tov`: A mikvah night moved onto Yom Tov night

- `chassidish`: She immerses on Yom Tov night (`STAYS`) **(ADR 0147)**
  - Who holds it: NG Yom Tov 32:15, pp. רמה to רמו [52820:245 to 246]: one whom something kept from immersing sooner immerses on Yom Tov night, "לכו"ע". His example is a woman weak after a birth; that an onah counts as such is **(inferred)**. Toras Shelamim, Sidrei Taharah, Chochmas Adam 118:8, the Gra in Daas Torah and Taharas Yisrael (BB 18 n. יב); the app before ADR 0086 (ADR 0043)
  - Who holds otherwise: Ask a rav: BB 18 n. יב, pp. ריז to ריח [237 to 238] ("ולענין טבילה שלא בזמנה ביו"ט תעשה ש"ח"), with Chut Hashani stringent lechatchilah, and worse when Yom Tov follows Shabbos; Berachas Yehudah 18:11, p. רחצ [658554:298]. Moves past Yom Tov (`MOVES`): the custom where nothing kept her from immersing sooner, Chayei Halevi 197 n. ז, p. תיד [637248:416]
- `general-ashkenazi`: Moves past Yom Tov (`MOVES`); moot, as no onah moves mikvah night here
  - Who holds it: The stricter side: the custom in Chayei Halevi 197 n. ז, as in the Chassidish cell
  - Who holds otherwise: She immerses on Yom Tov night (`STAYS`): as Chassidish
- `chabad`: Moves past Yom Tov (`MOVES`): where the night after her vest's onah is Yom Tov, she immerses in the onah instead, so nothing is left to ask **(ADR 0150)**
  - Who holds it: Hendel ch. 5, 1:ו, p. 148 [85199:146]: where she could have immersed sooner, not on Yom Tov night unless a rav permits it. Related: TK 24:109, p. תרסד [26966:306], with Hendel ch. 5, 1:ד: a vest onah on mikvah night moves it to the next night, but she immerses that night after all if the next night is Friday night or if moving it would push it off further
  - Who holds otherwise: She immerses on Yom Tov night (`STAYS`): as Chassidish
- `shulchan-aruch`: She immerses on Yom Tov night (`STAYS`); moot, as no onah moves mikvah night here **(ADR 0147)**
  - Who holds it: TH 3, p. רמג [655322:273], as the custom of the Sephardim; Beis Yosef 197 ("לעולם יכולה לטבול בשבת"), of Shabbos. SA and Rema 197:2 name only Friday night
  - Who holds otherwise: Moves past Yom Tov (`MOVES`): Chayei Halevi 197 n. ז, as in the Chassidish cell

### `separation.tisha-bav-put-off`: The night of a Tisha B'Av put off from Shabbos to Sunday

- `chassidish`: Moves to the next night, as on any Tisha B'Av (`MOVES`)
  - Who holds it: BB 18:8, p. רכ [240] ("מלבד ליל יוהכ"פ, וליל ט"ב"), with no distinction for a fast put off (n. יט, "בט' באב שחל בשבת טובלת ומשמשת", is about the Shabbos itself); YT 195 n. רט, p. תלד [438] ("דוחים את הטבילה למוצאי כפור ות"ב")
  - Who holds otherwise: Disputed, with the practice lenient for childless couples: RME DT p. קעא [180] ("יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים"); the sentence does not name the night, and by his cross-reference, pp. רא to רב, it is about the Friday night (see [mordechai-eliyahu.md](mordechai-eliyahu.md); ADR 0046)
- `general-ashkenazi`: Moves to the next night, as on any Tisha B'Av (`MOVES`) **(ADR 0147)**
  - Who holds it: Naharos Eitan 1, p. שיא [143824:314]: relations are forbidden that night. SSH 197:2:15 and p. שג [310] speak only of the Friday night, when the 9th is Shabbos: one may rely on the lenient view
  - Who holds otherwise: as Chassidish
- `chabad`: Moves to the next night (`MOVES`)
  - Who holds it: Hendel ch. 5, 1:ז, p. 148 [85199:146] ("הטבילה מותרת בליל שבת ואסורה במוצאי שבת, ליל י' באב"); KDT 5:14, p. יח [181658:34] (not on Yom Kippur or Tisha B'Av, "שאסורה לטבול בהם"), which does not name a fast put off
  - Who holds otherwise: Disputed, with the practice lenient for childless couples: RME DT p. קעא, about the Friday night by his cross-reference
- `shulchan-aruch`: Moves to the next night, as on any Tisha B'Av (`MOVES`) **(ADR 0147)**
  - Who holds it: SA OC 554:1, p. ש [332 in OC vol. ח], forbids relations on Tisha B'Av, and 554:8, p. דש [336], has her not immerse on it ("הילכך לא תטבול בו וכן נהגו"), with no exception for a fast put off. SA OC 559:9, pp. שיח to שכ [350, 352], eases a put-off fast only for a ba'al bris. Pischei Taharah p. תקס [642562:575], with no exception either. (When the 9th itself is Shabbos, 554:19, p. שו [338], permits relations that Shabbos; Rema: "ויש אוסרים תשמיש המטה וכן נוהגין".) YT 195 n. רט, p. תלד [438], moves mikvah night from "ליל ת"ב" without distinction
  - Who holds otherwise: Ask a rav (Custom; no source found for the night of the fast itself, ADR 0046). RME DT p. קעא [180] records a dispute ("יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים"); the sentence does not say which night, and YT p. תתסד [868], item ק, reads the parallel in Darchei Taharah as about the Shabbos itself (SA OC 554:19); by his own cross-reference, pp. רא to רב, it is about the Friday night (see [mordechai-eliyahu.md](mordechai-eliyahu.md); ADR 0046)
- `ovadia-yosef`: Moves to the next night (`MOVES`), as the root **(ADR 0147)**
  - Who holds it: YT 195, note רט, p. תלד [438] ("ואם חל ליל טבילתה בליל יוהכ"פ או בליל ת"ב דוחים את הטבילה למוצאי כפור ות"ב"), with no exception for a fast put off; Chazon Ovadia, Taaniyos p. דש [655352:321], permits only the Friday night. Friday night, when Tisha B'Av is on Shabbos, stays, with relations: THK 14:6, p. ריט [218] ("ומתרת אף בתשמיש המטה באותו לילה"); TH 2, 14:3 note, pp. תעח to תעט [506 to 507] ("המורם מכל האמור שהעיקר כהשל"ה ורוב האחרונים להקל, להתיר לה לטבול בליל שבת ומותרים להזדווג בתשמיש המטה"); YT 195:211, p. תלד [438] ("ואפילו למנהגם, אם חל ליל טבילה בליל שבת, מותר בתשמיש המטה, ואין להחמיר")
  - Who holds otherwise: Stays, with a note (`ASK_RAV`), for Custom; no source found for the night of the fast itself (ADR 0046). RME DT p. קעא [180] reports a dispute ("ט' באב, שחל בשבת ונדחה ליום ראשון, יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים") without naming the night; by his cross-reference, pp. רא-רב [210-211], it is about Friday night ("אשה שהגיעה טבילתה בליל שבת זה, תטבול ותשמש"; see [mordechai-eliyahu.md](mordechai-eliyahu.md))
- `mordechai-eliyahu`: Moves to the next night, as on any Tisha B'Av (`MOVES`), as the root **(owner's decision, ADR 0046)**
  - Who holds it: DT p. קעא [180] and DTH 17:כד, p. 236 [232] ("אין לאשה לטבול בליל תשעה באב ... שהרי אינה יכולה לשמש בהם"), with no exception for a fast put off to Sunday. The dispute he records for a Tisha B'Av put off from Shabbos ("ט' באב, שחל בשבת ונדחה ליום ראשון, יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים", DT p. קעא [180]) is about the Friday night (DT p. קעא refers to pp. רא to רב; DTH 17:כה: "בליל שבת"). There, on mikvah night, she immerses: DT pp. רא to רב [210 to 211] ("יש אוסרים תשמיש בשבת זו, ונוהגים כמותם. אשה שהגיעה טבילתה בליל שבת זה, תטבול ותשמש"); DTH 17:25, p. 236 [232] ("יש מתירים לטבל ולשמש בליל שבת"); DTH 22:יט, p. 274 [269]; Kitzur 125:ב with KDH n. ג, p. תעג [495]
  - Who holds otherwise: None found in DT, DTH or KDH for the night of the fast, nor a source for asking a rav on it in the sefarim of any of the four presets ([ADR 0046](../adr/0046-source-check-corrections.md)). ROY YT 195 n. רט moves it, as the root does

### Fixed in code: Times after travel

- `chassidish`: The open cycle's hefsek deadline, the end of the seven days and mikvah night go by where she is now; a mikvah by nightfall where she immersed, the same for every preset **(owner's decision until it becomes a setting, ADR 0082)**
  - Who holds it: RME DT p. פז [96], each day by its own sunset and sunrise. Travel west, she waits for nightfall where she is: SSH p. רעט [50386:286]. The hefsek deadline and a mikvah judged where she immersed have no source: the owner's choice
  - Who holds otherwise: As in the row below for the seven days, and `vestos.onah-after-travel` for an onah on the day of the trip
- `general-ashkenazi`: The same as Chassidish **(owner's decision until it becomes a setting, ADR 0082)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: The same as Chassidish **(owner's decision until it becomes a setting, ADR 0082)**
  - Who holds it: as Chassidish; TK 17:28, p. שכא [26965:340], for the seven days
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: The same as Chassidish **(owner's decision until it becomes a setting, ADR 0082)**
  - Who holds it: As Chassidish; SA itself says nothing on travel
  - Who holds otherwise: as Chassidish
- `mordechai-eliyahu`: The same as Chassidish **(owner's decision until it becomes a setting, ADR 0082)**
  - Who holds it: DT p. פז, each day by its own sunset and sunrise
  - Who holds otherwise: as Chassidish

### Fixed in code: Seven clean days that end sooner after a trip

- `chassidish`: She goes by the place where she is, with no hours to make up **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: NG Niddah 59:13, p. תצג [52833:493], from Minchas Yitzchak, Shevet Halevi, Mishneh Halachos and the Papa Rebbe; a whole day lost at the date line she does make up, which the app does not do
  - Who holds otherwise: Ask a rav: BB 18:10, pp. רכא to רכב [241 to 242] ("תעשה ש"ח אי צריכה להמתין בטבילתה כדי להשלים השעות החסרים לה"). Wait out the missing hours before the mikvah: Kinyan Torah 2:52 (BB 18 n. כא)
- `general-ashkenazi`: She goes by the place where she is **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: SSH p. רעט [286] ("דבפשטות יכולה כבר לטבול") and p. יז [24] ("דא"צ להשלים השעות דתלוי בימים"). The 72 hours before the hefsek are apart: SSH 196:11:3, p. תכט [436], has those who wait five days complete none
  - Who holds otherwise: Wait out the missing hours: Kinyan Torah, as in the Chassidish cell
- `chabad`: She goes by the place where she is **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: TK 17:28, p. שכא [26965:340]; a whole day lost at the date line does not count, 17:29, p. שכב [341], which the app does not do
  - Who holds otherwise: Wait out the missing hours: Kinyan Torah, as in the Chassidish cell
- `shulchan-aruch`: She goes by the place where she is **(owner's decision until it becomes a setting, ADR 0154)**
  - Who holds it: The place where she is, though hours are missing: Minchas Shaul, p. קנב [629877:185] ("אפ"ה עלו לה ספירת נקיים ... דאין לך אלא מקומו ושעתו"). A whole day lost at the date line she does make up, p. קנג [186] and pp. קיג to קיד [146 to 147], which the app does not do
  - Who holds otherwise: Wait out the missing hours: Kinyan Torah, as in the Chassidish cell
- `ovadia-yosef`: As the root **(owner's decision until it becomes a setting, ADR 0154)**
  - Who holds it: The place where she is: TH 2, 13:2 note, p. רצו [655321:324] ("מותר לאשה לטבול ולשמש בליל שמיני לפי האופק שבארץ ישראל ... שאין לדון בזה אלא אחר מקומה ושעתה"). For a day lost at the date line, YT 184:26, p. קיא [115]
  - Who holds otherwise: as the root
- `mordechai-eliyahu`: She goes by the place where she is **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: DT p. פז [96]: each day by its own sunset and sunrise
  - Who holds otherwise: as the root

### Note: `chassidish`

A mikvah night moved for an onah may fall on Friday night (ADR 0043), and on Yom Tov night, by
`separation.moved-onto-yom-tov` (ADR 0147). Friday night:
she could not immerse earlier (BB 18:5), and BB 18:4, p. ריז [237], forbids Shabbos only to one put off without a
reason ("טבילה שנדחה בלא סיבה אין טובלין בשבת"), with n. יא* (Sidrei Taharah: "כל זמן שלא פשעה בהמתנתה מותרת לטבול
בליל שבת"); Rema YD 197:2, pp. קעח-קפב [147781:201-205] ("ומותרת לטבול בליל שבת אם לא יכלה לטבול קודם לכן"). Yom Tov
night BB leaves to a rav: BB 18 n. יב, pp. ריז-ריח [237-238]: "ולענין טבילה שלא בזמנה ביו"ט תעשה ש"ח" (Chut Hashani
stringent lechatchilah; Toras Shelamim, Sidrei Taharah, Chochmas Adam 118:8, the Gra in Daas Torah, Taharas Yisrael
lenient), and worse when Yom Tov follows Shabbos; the Rema YD 197:2 speaks of Friday night only. The app follows NG Yom
Tov 32:15, by which one whom something kept from immersing sooner immerses then.

### Note: `shulchan-aruch`

A mikvah night moved for an onah may fall on Friday night (ADR 0043), and on Yom Tov night, by
`separation.moved-onto-yom-tov` (ADR 0147). For this preset the source is
the Beis Yosef 197, Tur p. קעב [207]: "אין חילוק בין נדחה יום טבילתה ללא נדחה לעולם יכולה לטבול בשבת וכן עמא דבר"
(so Shach 197:3, p. קפ [203]). The Rema 197:2, pp. קעח to קפ [201, 203], permits Friday night when she could not
immerse earlier; where she could have, "יש אומרים שאסורה לטבול וכן נהגו במקצת מקומות אבל במקום שאין מנהג אין
להחמיר" (the Taz 197:6 and Bach are stricter). Yom Tov night is not named in SA or Rema 197:2. The Mechaber 197:2,
pp. קעו to קעח [199, 201], rules: "אם בעלה בעיר מצוה לטבול בזמנה שלא לבטל מפריה ורביה אפילו לילה אחת".

## The edges of the onah

### `time.onah-edges`: Day and night

- `chassidish`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: BB 9:2; SA 184:4 to 5; SAH 184 s.k. 7 to 12; Shiurei Shevet Halevi; Chut Shani (R. N. Karelitz) 184 n. יא, p. מו [53]; Agurah; Megged; ROY 2:1
  - Who holds otherwise: Dawn to nightfall: Aruch Hashulchan 184:27; Sidrei Taharah 184 s.k. 3, 6 in the name of Shu"t Chut Hashani 24, a different work (BB 9 n. ג, p. צג [113], which rules "אבל להלכה נקטינן כהחוו"ד"). Sugah's commentary: day onah from dawn to nightfall as a stringency
- `general-ashkenazi`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: SSH 184:2:1, p. שפ [387] ("ושיעור עונה הוא לפי הנץ החמה ושקיעתה")
  - Who holds otherwise: as Chassidish
- `chabad`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: KDT 8:3, p. כז [181658:43], and 9:4, p. לד [181658:50] (for vestos the day is from sunrise to sunset and the night from sunset to sunrise), citing SAH 184 s.k. 11 to 12; Hendel p. 173 [85199:169] (the night onah first, from sunset)
  - Who holds otherwise: Dawn to nightfall: Aruch Hashulchan 184:27. The day onah until nightfall: RME DTH 6:1 (posthumous)
- `mordechai-willig`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: AM p. קכ [119], from SA 184:4, for sunrise ("כשלא ידוע אם ראתה לפני הנץ החמה או אחריו, אינה אסורה אלא ביום"); he does not discuss sunset, which is the root's
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: SA 184:4 to 5, p. י [33] ("אם רגילה לראות בהנץ החמה ולא קים לן שפיר אי קודם הנץ החמה או אחריו אינה אסורה אלא ביום"); PT 184:10, p. יא [34], citing Chavas Daas ("דלענין וסתות חשבינן משקיעת החמה עד צאת הכוכבים וכן מעלות השחר עד נץ החמה ללילה"); ROY TH 2:1
  - Who holds otherwise: Aruch Hashulchan 184:27: dawn. The day onah until nightfall: RME DTH 6:1 (posthumous)
- `ovadia-yosef`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`)
  - Who holds it: TH 1, 2:1, p. מג [93] ("לענין זה היום הוא מהנץ החמה ועד שקיעתה"), and note, p. סה [115] ("ומכל מקום להלכה העיקר כדברי הפוסקים ומרן השלחן ערוך"); THK 2:2, p. כז [26] ("והלילה - משקיעת החמה ועד זריחתה"); YT 184:1, p. צא [95]; SA 184:4
  - Who holds otherwise: Sunrise to nightfall: RME DTH 6:1. Dawn: Aruch Hashulchan 184:27
- `mordechai-eliyahu`: Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) **(owner's decision 5)**
  - Who holds it: DT p. נח [67], printed in his lifetime ("ואסורה במשך כל יום ראשון ... מותרת היא בסוף יום ראשון מהשקיעה"); SA 184:4. DTH 7:23, p. 107 [105], for the onah of a sighting when fixing a vest: "היום מתחיל בזריחת השמש והלילה בשקיעתה" (posthumous; DT p. סט [78] lacks it). Indirectly, for counting days when travelling: DT p. פז [96], "ותחשב כל יום לפי שקיעה וזריחה" (DTH 7:108, p. 133 [131])
  - Who holds otherwise: DTH 6:1, p. 90 [88], posthumous: the day onah "מהזריחה עד צאת הכוכבים", the night onah "משקיעת החמה ועד זריחתה", so the two overlap from sunset to nightfall. Custom offers it as `SUNRISE_TO_NIGHTFALL`. DTH 6:1 speaks of separation; DTH 7:23, of fixing a vest, starts the night at sunset. DT p. סא [70] puts the closing bedikah of a day onah "בתחילת הלילה שאחריו", with "לילה לענין זה: מיציאת הכוכבים". After a vest kavua or onah beinonis she is "אסורה עד שתבדוק". DT does not reconcile this with p. נח "מותרת היא בסוף יום ראשון מהשקיעה". DTH 6:8, p. 94 [92], puts the last bedikah of a day vest "לפני שקיעת החמה"

### `vestos.bein-hashmashos-onset`: A sighting between sunset and nightfall

- `chassidish`: A night onset only (`NIGHT_ONLY`)
  - Who holds it: BB 9:2 ("לענין חשבון הוסתות אחר השקיעה נקרא לילה לכ"ע"); Chochmas Adam 108:4; ROY 2:5
  - Who holds otherwise: Both onahs: the earlier app default; Taharah Kehalachah 24:10, p. תקצז [26966:239], where she does not know whether it was before or after sunset (24:9 makes a sighting after sunset a night onset; n. 18 leaves bein hashmashos itself open). Both onahs for a sighting just after sunset, as "ראוי": Chut Shani 184 n. יא, p. מו [53] ("אם הוא מיד לאחר שקיעת החמה, ראוי לחוש גם לעונת היום"; near nightfall, night only)
- `general-ashkenazi`: A night onset only (`NIGHT_ONLY`)
  - Who holds it: SSH 184:4:1, p. שפא [388] (one who sees at about sunset and cannot tell on which side of it: "אסורה רק בלילה")
  - Who holds otherwise: as Chassidish
- `chabad`: A night onset only (`NIGHT_ONLY`): TK n. 18 leaves a sighting in bein hashmashos itself open
  - Who holds it: TK 24:9, pp. תקצו to תקצז [26966:238 to 239] ("והוא הדין כשראתה בערב לאחר ה'שקיעה', הרי שכל חששותיה שכתוצאה מראיה זו, יהיו בלילה"); KDT 8:3, p. כז [181658:43], and 9:4, p. לד [181658:50] (the night from sunset); Hendel p. 173 [85199:169] ("כשמופיע הווסת אחרי שקיעת החמה, יש לרשום את תאריך יום המחרת")
  - Who holds otherwise: Both onahs, where she does not know whether it was before or after sunset: TK 24:10, p. תקצז [26966:239]; for bein hashmashos itself he leaves it open on purpose in n. 18, since SAH s.k. 19 copies the Shach's "בין השמשות" while s.k. 8 makes sunset the line. Both onahs as a stringency: Bach (Shach 184:14)
- `shulchan-aruch`: A night onset only (`NIGHT_ONLY`)
  - Who holds it: SA 184:4, p. י [33] (by analogy: in a doubt at sunrise, only the certain onah); Shach 184:13, p. י [33] ("אם רגילה לראות בין השמשות ... אינה אסורה אלא בלילה"); PT 184:10, p. יא [34] (Chavas Daas, as above); ROY TH 2:5 note; BB 9:2
  - Who holds otherwise: Both onahs, as a stringency, said of a doubt at sunrise: Bach, Tur p. י [45] ("באיסור כרת ראוי להחמיר כיש מחמירין"); Shach 184:14, p. י [33] ("והב"ח ... כתב דראוי להחמיר מכח ספק לאסור ביום ובלילה ... כל שכן הכא"), set beside the bein hashmashos rule in Be'er Heitev 184:7, p. יא [34]. Both onahs: Taharah Kehalachah 24:10, p. תקצז [26966:239], where she does not know whether it was before or after sunset (24:9 makes a sighting after sunset a night onset; n. 18 leaves bein hashmashos itself open)
- `ovadia-yosef`: A night onset only (`NIGHT_ONLY`), even for Rabbeinu Tam's sunset
  - Who holds it: TH 1, 2:5 note, p. פ [130] ("שלענין וסת השקיעה חשובה לילה ודאי"; for Rabbeinu Tam, "מכל מקום נראה שלענין וסת, בשקיעה הראשונה נחשב כבר לילה"); THK 2:6, p. כט [28] ("אין צריך לפרש ממנה אלא בלילה"); YT 184:1, p. צא [95] ("גם להסוברים שזמן השקיעה כד' ר"ת")
  - Who holds otherwise: Both onahs: Taharah Kehalachah 24:10, p. תקצז [26966:239], where she does not know whether it was before or after sunset (24:9 makes a sighting after sunset a night onset; n. 18 leaves bein hashmashos itself open)
- `mordechai-eliyahu`: A night onset only (`NIGHT_ONLY`) **(owner's decision 7)**
  - Who holds it: DTH 7:23, p. 107 [105] (above), for fixing a vest, starts the night at sunset (posthumous edition; DT p. סט [78] has the sentence without it, and KDH is silent). Neither edition speaks of a sighting between sunset and nightfall by name. The root: PT 184:10 (Chavas Daas). As context, DTH Q&A ז on 7:23, p. 107 [105]: a woman who felt wetness at night and saw only in the morning counts the night onah ("ת: לילה"); posthumous, and not about bein hashmashos
  - Who holds otherwise: For a birth between sunset and nightfall, both days, "לחומרא ולא לקולא לכל דיניו, וגם לגבי טהרת וטומאת אימו" (DT p. קיד [123]; DTH 11:8, p. 162 [160]). DTH's overlapping edges in 6:1 would make it both onahs for separation

### `time.twelve-hours`: Twelve hours (Aviasaf)

- `chassidish`: Not followed (`NOT_KEPT`)
  - Who holds it: BB 9 n. ה, p. צד [114] ("אבל כמה אחרונים כתבו שאין נוהגין להחמיר כשיטת אביאסף", with SAH s.k. 12); BB 8 n. ב, p. עא [91] ("וכהיום אין לנשים שעה קבועה לראות וכל היום שראתה בו מקרי שעת וסתה"); Beis Yosef; Taz 184:2; Kreisi Upleisi 184:4; Chavas Daas; SAH 184 s.k. 7 to 12
  - Who holds otherwise: Shach 184:7; Nekudos Hakesef on Taz 184:2 (against the Taz's objection to the Aviasaf: "ולא קשה מידי ... אלא ודאי חשבינן שעות זמניות"). BB 8 n. ב cites both for "וכהיום אין לנשים שעה קבועה לראות". Bach; Chochmas Adam 108:2; Lechem Vesimlah 184
- `general-ashkenazi`: Not followed (`NOT_KEPT`)
  - Who holds it: SSH 184:2:6, p. שפ [387] ("ומן הדין אין צריך להחמיר, רק המחמיר קדוש יאמר לו")
  - Who holds otherwise: as Chassidish
- `chabad`: Not followed (`NOT_KEPT`)
  - Who holds it: KDT 8:8, p. כט [181658:45]: she keeps the whole onah, day or night, in which it began; SAH 184 s.k. 12, p. לה [27194:39] ("לעולם העונה היא יום או לילה ולא י"ב שעות דוקא")
  - Who holds otherwise: Shach 184:7; Bach; Chochmas Adam 108:2
- `shulchan-aruch`: Not followed (`NOT_KEPT`)
  - Who holds it: BY 184 ("ומכל מקום נראה שאין לחוש לכך מאחר שהפוסקים לא הזכירוהו"), as the Taz 184:2 quotes him; Taz 184:2 ("הלכה פסוקה בידינו שאסורה כל היום אפילו אם הוא יום ארוך"); ROY TH 2:1
  - Who holds otherwise: Bach; Shach 184:7; Chochmas Adam 108:2
- `ovadia-yosef`: Not followed (`NOT_KEPT`)
  - Who holds it: TH 1, 2:1 note, p. סג [113] ("שלעולם הפרישה יום או לילה ולא יותר. והכי נקטינן", of the Aviasaf's twelve hours); THK 2:2; YT 184:2 note, p. צד [98] ("אנן בדידן אין לנו אלא דברי מרן שפסק כרוה"פ שלעולם הפרישה היא יום או לילה ולא יותר"); TH 1, summary, p. תקמח [598] ("ואינו צריך לפרוש ... או י"ב שעות כשיטת האביאסף")
  - Who holds otherwise: Bach; Shach 184:7; Chochmas Adam 108:2
- `mordechai-eliyahu`: Not followed (`NOT_KEPT`) **(owner's decision 7)**
  - Who holds it: Not discussed (searched "י"ב שעות", "12 שעות", "שתים עשרה שעות", "אביאסף": none on this). His onah is the whole day or night, "אף אם יש לה שעה קבועה לראיה" (DT p. נח [67]; DTH 6:1, p. 90 [88]). KSA 155:1, which KDH leaves without a note on this: "אסורה כל היום עד הלילה"; BY 184
  - Who holds otherwise: Bach; Shach 184:7

### `vestos.onah-after-travel`: An onah and a trip to another time zone

- `chassidish`: It lasts until it has ended in both places, the one she left and the one where she is (`ENDED_IN_BOTH_PLACES`). In this and every other cell a trip counts only where it changes the clock (one UTC offset is one clock), and hours are not counted
  - Who holds it: NG Niddah 85:7, p. תשמט [52834:205], where a rav may be lenient in need, and who has her wait for nightfall where she is after travel west; the preset follows it as BB siman 9 after n. יא, pp. צו to צז [116 to 117], says to ask a rav (ADR 0154). An onah goes by sunrise and sunset where she is: Chut Shani, Niddah p. מ [47]. In every cell a place she left counts only for an onah that was on when she left it, but for an interval in General Ashkenazi; so after a night at a stop the first place no longer does: from Vestos Behalacha 184:4, siman 11, p. רסז [612303:290], on a vest's day after the day of the trip **(inferred for a stop, ADR 0163)**. That a move on one clock is no trip has no source: the owner's choice (ADR 0154)
  - Who holds otherwise: Only by the place where she is, it seems ("לכאו'"): an article in Kovetz Divrei Torah 3, p. 61 [27740:60], from SAH 184 s.k. 12. An interval by both places, and a date by the place where she is: Migdalos Merkachim YD 35, p. קמד [28094:148]. Kept on into the night after for the hours that complete a whole onah: Shevet HaLevi 4:98:3, p. קלב [106851:139] ("כשיעור שעות משלימות עונה שלמה"), who writes it as a doubt and leans to it. In doubt: Mishpatecha L'Yaakov CM 6, p. קלו [149]
- `general-ashkenazi`: Where the trip cut it short, it lasts until it has ended in both places. One she has whole where she is goes by that place, and an interval by the place where she saw too, until her next period (`CUT_SHORT_OR_INTERVAL`)
  - Who holds it: SSH 184:2:7, p. שפ [387] ("יש לחוש להחמיר להשלים הפרש השעות"), and p. יז [24], 184:2 n. ו ("כשיעור הבדל השעות להשלים עונה שלמה"), from Shevet HaLevi 4:98:3, p. קלב [106851:139]. That is until it has ended in the place she left too: Shiurim B'Hilchos Taharah 2:16, p. ז [163089:9]. When her vest day comes in another country, a date by the place where she is, and an interval by both places: Chayei Halevi 184:23, p. נח [637248:60], from Migdalos Merkachim YD 35, by the owner's decision (ADR 0154)
  - Who holds otherwise: as Chassidish; until it has ended in both places, whether or not it was short: NG Niddah 85:7
- `chabad`: It goes by the place where she is (`ONLY_WHERE_SHE_IS`) **(owner's decision, ADR 0154)**
  - Who holds it: No clear ruling found in a Chabad sefer. It seems so ("לכאו'") from SAH 184 s.k. 12, in an article in Kovetz Divrei Torah 3, p. 61 [27740:60]. Hendel ch. 3, ו, p. 121 [85199:120], speaks only of a whole day lost at the date line
  - Who holds otherwise: Until it has ended in both places: NG Niddah 85:7, p. תשמט [52834:205]. The rest as Chassidish
- `shulchan-aruch`: It lasts until it has ended in both places, whatever the vest (`ENDED_IN_BOTH_PLACES`)
  - Who holds it: Minchas Shaul, p. רפח [629877:321], and Divrei Benayahu siman 5, p. לו [148338:62], both from ROY; the first names no limit, and the second quotes ROY's, that it is only for a vest kavua
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: It lasts until it has ended in both places, for a vest kavua and onah beinonis only (`ENDED_IN_BOTH_KAVUA_AND_BEINONIS`)
  - Who holds it: TH 1, 2:19 and its note, pp. קכז to קכט [655320:177 to 179]; THK 2:23, p. לח [37]. For a vest that is not kavua he is lenient about waiting past sunset where she is, wherever the sun sets sooner than in the place she left: YT 184:25, p. קיא [687329:115] ("ומיהו בוסת שאינו קבוע, נראה שיש להקל"); not for onah beinonis, as Kovetz HaEzer, p. 43 [194165:42], brings him
  - Who holds otherwise: as the root
- `mordechai-eliyahu`: It goes by the place where she is (`ONLY_WHERE_SHE_IS`)
  - Who holds it: DT p. פז [96]: by the sunset and sunrise where she is
  - Who holds otherwise: as the root

### `time.dawn`: Dawn, for a day onah or a bedikah from dawn and the end of mikvah night

- `chassidish`: The sun 19.8° below the horizon; where it never gets so low, the earlier of 16.1° and 90 minutes before sunrise (`DEGREES_19_8`): the earliest dawn. A bedikah counts only from the later one, 16.1° or 72 minutes **(ADR 0147)**
  - Who holds it: Yisroel Vehazmanim 1:2 to 7, pp. א to ג [52590:29 to 31], brings the measures and does not decide between them. In a Torah matter one is stringent both ways (1:6, p. ב [30]): what has to end by dawn goes by the earlier, and what has to be done by day by the later ("צריכין להחמיר ולחשוב זמן עלוה"ש המאוחרת"). No vest depends on it, as the day onah begins at sunrise (BB 9:2). Mikvah night ends by the earlier dawn, and a day onah that Custom widens begins at it. Where the sun never reaches 19.8° but reaches 16.1°, the earlier of 16.1° and 90 minutes, so it is never later than the old dawn
  - Who holds otherwise: 16.1°, or 72 minutes (`DEGREES_16_1`): the luach's first dawn, which the app used before ADR 0086. 16.9° (`DEGREES_16_9`): the Baal HaTanya, as in the Chabad cell. 72 seasonal minutes (`SEASONAL_MINUTES_72`): the Shulchan Aruch cell
- `general-ashkenazi`: As Chassidish, the later dawn for a bedikah too (`DEGREES_19_8`) **(ADR 0147: SSH gives no measure of dawn, not found)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: The Baal HaTanya's dawn, the sun 16.9° below the horizon; where it never gets so low, the earlier of 16.1° and 72 minutes before sunrise (`DEGREES_16_9`) **(owner's decision of 27 December 2026, ADR 0122)**
  - Who holds it: the Baal HaTanya, as KosherKotlin gives him (`alosBaalHatanya`): 72 minutes, four mil of 18 minutes, before his sunrise, near the equinox in Jerusalem. The Chabad sefarim here give no depth. Where the sun never reaches 16.9°, the app's own fallback, as for 16.1°
  - Who holds otherwise: 19.8° (`DEGREES_19_8`) and 16.1° (`DEGREES_16_1`), as in the Chassidish cell
- `shulchan-aruch`: A tenth of the day, 72 seasonal minutes, before sunrise (`SEASONAL_MINUTES_72`) **(ADR 0147)**
  - Who holds it: Or LeTzion 2, 6:1, p. נ [11377:68], said of Krias Shema. No vest depends on it, as the day onah begins at sunrise (SA 184:4 to 5, p. י [33])
  - Who holds otherwise: 19.8° (`DEGREES_19_8`), 16.1° (`DEGREES_16_1`) and 16.9° (`DEGREES_16_9`), as in the Chassidish cell
- `ovadia-yosef`: 72 seasonal minutes before sunrise (`SEASONAL_MINUTES_72`), as the root **(ADR 0147)**
  - Who holds it: Chazon Ovadia, Yom Tov, p. שיב [655364:320], said of brachos
  - Who holds otherwise: as the root

### Fixed in code: Nightfall, the end of Shabbos and Yom Tov, and candle lighting

- `chassidish`: Nightfall, and with it the end of Shabbos and Yom Tov, 72 minutes after sunset; candles 18 minutes before sunset. Custom may change both times **(owner's decision until they become settings of a preset, ADRs 0010, 0031 and 0122)**
  - Who holds it: Rabbeinu Tam, by the common reckoning of four mil of 18 minutes; the common practice for the candles; no sefer read here for either
  - Who holds otherwise: The sun 6° below the horizon, and 8.5° for the end of Shabbos: the Chabad cell
- `general-ashkenazi`: As Chassidish **(owner's decision until they become settings of a preset, ADRs 0010, 0031 and 0122)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: Nightfall with the sun 6° below the horizon, the end of Shabbos and Yom Tov at 8.5°, and candles 18 minutes before sunset. Custom may change nightfall and the candles; Shabbos never ends before nightfall **(owner's decision of 27 December 2026 until they become settings of a preset, ADR 0122)**
  - Who holds it: the Baal HaTanya, as KosherKotlin gives his nightfall (`tzaisBaalHatanya`), the sun's depth 24 minutes after sunset near the equinox in Jerusalem; Chabad's calendars for both (chabad.org, website). KosherKotlin has 8.5° as `tzaisGeonim8Point5Degrees`, for three small stars. KDT, TK and Hendel say only "צאת הכוכבים"
  - Who holds otherwise: Rabbeinu Tam's 72 minutes: the Chassidish cell
- `shulchan-aruch`: As Chassidish **(owner's decision until they become settings of a preset, ADRs 0010, 0031 and 0122)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish

## Haflagah

### `vestos.haflagah-counted`: How counted

- `chassidish`: Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`)
  - Who holds it: BB 8:7 (onset to onset, both counted; n. יא: "ולמעשה נוהגין לחשוב מספר הימים ולא העונות"); OH 189:6; Agurah; Megged 189:2 ("כמנהג העולם"); Chayei Halevi 189:7 to 8 ("מנהג העולם"); Rema 189:13 ("דהולכין תמיד אחר תחילת הראיה", end of the gloss, said of a dilug case); Noda BiYehuda Tinyana YD 83; Aruch Hashulchan 189:26
  - Who holds otherwise: Onahs, from the end of the flow: SAH 184 s.k. 22, 189 s.k. 3, 36; Chabad (Kitzur Dinei Taharah 8:9). BB 8:7 n. י brings the Beis Shlomo YD II:15: the plain ruling is onset to onset, and a baal nefesh should also keep SAH's count as a stringency for himself, never as a leniency; and the Divrei Yoel OC 30:5, who concludes the plain ruling is from the onset. Onahs, not days: R. David Tevele (in Noda BiYehuda Tinyana YD 83; Pischei Teshuvah 189:9), as BB 8:7 n. יא brings him
- `general-ashkenazi`: Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`)
  - Who holds it: SSH 184:1:8, p. שפ [387] ("הוא מתחילת ראי' לתחילת ראי'"); 189:2:7 to 8, p. שצג [400] (counting from the end too only "אא"כ רוצה להחמיר ע"ע"); by days and not onahs: pp. קיח to קיט [125 to 126]
  - Who holds otherwise: as Chassidish
- `chabad`: Onahs, from the night after the hefsek through the onah the next period began, both counted (`ONAHS_FROM_END_OF_FLOW`), also when the hefsek was early in the day
  - Who holds it: KDT 8:9, pp. כט to ל [181658:45 to 46] ("חישוב ההפלגה הוא מסוף ראייתה לתחילת ראייתה. סוף ראייתה הוא (בדרך כלל) ההפסק טהרה"; after 40 clean onahs she keeps the 41st; n. 11: SAH 189 s.k. 36); TK 24:46 to 47, pp. תרכ to תרכד [26966:262 to 266] (a hefsek before sunset and an onset at night 20 days later is 39 onahs, by day 40); SAH 189 s.k. 3; SAH 184 s.k. 22, p. לט [27194:43] ("מתחלת הנקיים שלה או מליל טבילתה שהכל חשבון אחד"); Hendel p. 176 [85199:172] ("שהכל חשבון אחד"); Mivtza ("Begin counting from the night Onah after the HEFSEK TAHARAH ... Include the Onah upon which your NEW PERIOD begins"; website)
  - Who holds otherwise: Days, onset to onset: SA 189:2 with Rema 189:13; BB 8:7; ROY; RME, and most poskim (TK 24:46). Both counts, as a stringency: some, in TK 24:47; the Beis Shlomo YD II:15, for a baal nefesh (BB 8:7 n. י)
- `shulchan-aruch`: Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`)
  - Who holds it: SA 189:2 ("שתראה ארבע פעמים וביניהם שלשה זמנים שוין"); Rema 189:13 (the gloss starts on p. עב [95]), p. פ [103] ("דהולכין תמיד אחר תחילת הראיה וכן עיקר"); its example, Rema 189:13, p. עד to עו [97 to 99], counts both days: 1 Nissan to 20 Nissan is twenty, and "לט' באייר שהוא יום עשרים מראיית יום עשרים שראתה"; the Tur in the name of the Ramban, p. נד [149282:89] ("להפלגה משלשים ואחד לשלשים ואחד ... שניסן מלא ואייר חסר"), with the BY there ("ברורים הם ומסתבר טעמייהו"); for onset, BY 189, p. סא [149282:96], bringing the Raavad, Rashba and Rosh against the Ramban ("אינה חוששת אלא לעונה ראשונה של וסת בלבד"); Noda BiYehuda Tinyana YD 83 (PT 189:9, p. עב [95] to עה [98]: "חשבינן יום המופלג לפי מספרו"), days, not onahs
  - Who holds otherwise: Onahs, from the end of the flow: SAH 189 s.k. 3; Chabad. Onahs: the "gadol echad" in Noda BiYehuda
- `ovadia-yosef`: Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`)
  - Who holds it: TH 1, 3:1, p. קלד [184], Mishmeres Hatahara note א ("לעולם אין מחשבים את ההפלגה אלא מהיום הראשון של הראיה"); YT 189:1, p. רט [213] ("מיום תחילת וסת אחת ליום תחילת וסת הבאה"), and note א, p. רי [214] ("שוסת ההפלגה הוא מתחלת ראיה אחת לתחלת ראיה אחרת, ודלא כמ"ש הגר"ז ... שמחשבים הוסת מסוף ימי הראיה"; "צריכים למנות 28 יום החל מיום תחילת וסתה האחרון, ולפרוש ביום ה-28"; the day of onset is day 1)
  - Who holds otherwise: Onahs from the end of the flow: SAH; Chabad
- `mordechai-eliyahu`: Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`) **(owner's decision 6)**
  - Who holds it: DTH 7:13, p. 103 [101] ("בחשוב ההפלגה יום הראיה עולה לכאן ולכאן, דהינו שיום זה נספר כיום האחרון של ההפלגה הקודמת וכיום הראשון של ההפלגה העתידה"), repeated in 7:34, p. 110 [108]; DTH 7:12, p. 103 [101] ("בכ' תשרי"); DTH 7:34 to 7:35, p. 110 [108] ("58 ימים (שלש הפלגות של 20, שהרי יום הראיה עולה לכאן ולכאן)"); DTH Q&A ט, p. 109 [107] ("ת: דוקא ימים"); DTH Q&A ה and the Q&A after it, p. 103 [101] ("ש: האם אין צריך לחוש אפילו לחומרא לדעת השו"ע הרב (ס"ק ג') והטהרת ישראל (ס"ק כ') שיש לחשב וסת ההפלגה מסוף ראיה לתחילת ראיה? ת: נכון"; posthumous edition only); DT p. עא [80] ("הרואה בא' תשרי, ולאחר 20 יום בכ' תשרי"; "ומיוסד על ההפרש שיש בין תחילת ראיה אחת לתחילת הראיה הבאה"); KDH 155 n. ו, p. תקצח [620] ("הפלגה מונין מתחלת ראיה אחת לתחלת ראיה שניה")
  - Who holds otherwise: DT p. סו [75] and p. סח [77] count exclusively ("בכ"א תשרי"; "לפני 25 יום ... ולכ"ו תשרי"); DTH 7:20, p. 106 [104] keeps the example of p. סח without the number or the date ("צריכה לחשש להפלגתה האחרונה"). DT p. סז [76] mixes the two (16 days, then 2 Cheshvan), though its 40-day example on the same page counts the day of the sighting as day 1 ("ל־40 יום אחרי א' תשרי (י' חשון)"); DTH corrects both (7:12, 7:16: 17 days, 3 Cheshvan); and DT p. עב [81] reckons three haflagos of 20 as "60 יום (3 × 20)", which DTH 7:35, p. 110 [108] corrects to 58 (above). Onahs from the end of the flow: SAH; Taharas Yisrael (as DTH cites it)

### `vestos.equal-onahs`: Equal in onahs, not in days

- `chassidish`: No vest kavua (`NOT_KEPT`) **(ADR 0150)**
  - Who holds it: NG Niddah 95:1, pp. תתס to תתסא [52834:316 to 317]: by days, and every sighting in one onah ("ונתקבל הוראה כשיטה השניה", and its n. ד: "כן נתפשט הוראה בבי מדרשא", the Noda BiYehuda, the Chazon Ish and the Rav of Papa); BB 8:7 n. יא ("ולמעשה נוהגין לחשוב מספר הימים ולא העונות")
  - Who holds otherwise: A vest kavua: the Tiferes LeMoshe, in NG 95:1 n. א, p. תתנז [313], who lists R. David Tevele (in Noda BiYehuda Tinyana YD 83) too, though by BB 8:7 n. יא he needs them all in one onah; right to be stringent once three came: "י"א", NG 95:2 and n. ו, p. תתסב [318]; lechumra: SSH, as in the General Ashkenazi cell
- `general-ashkenazi`: Kept lechumra from four periods with three equal numbers of onahs between them, by day and by night in turn, beside the ordinary vestos; never kept before that (`LECHUMRA`) **(ADR 0150)**
  - Who holds it: SSH 189:13 n. א, pp. קיח to קיט [50386:125 to 126] ("אם כבר ראתה ג"פ למנין עונות שוה - כגון נ"ח עונות - הוי וסת קבוע"; "וכן נראה למעשה דכשרואים שנקבע במספר עונות שוה הוי וסת לעונות לחומרא"), from the Tiferes LeMoshe; both the first onah and the last are counted, from onset to onset (there: by day, and after 29 days by night, is 56 onahs)
  - Who holds otherwise: No vest kavua: the Pri Deah, from the Noda BiYehuda (there); NG, as in the Chassidish cell
- `chabad`: Not needed: every interval is counted in onahs, from the hefsek, and three equal ones set the ordinary vest kavua in full, whichever onah the first period was in (`NOT_KEPT`) **(ADR 0150)**
  - Who holds it: TK 24:47, p. תרכד [26966:266] ("רק כאשר כל שלושת ההפלגות המרכיבות את הקביעות תהיינה באותו מספר עונות - רק אז נקבע לה ווסת להפלגה"), from SAH 189 s.k. 36, whose example is by night and by day in turn; KDT 8:9, p. ל [181658:46]
  - Who holds otherwise: as Chassidish; in days and only in one onah: the other poskim, TK there
- `shulchan-aruch`: No vest kavua (`NOT_KEPT`) **(ADR 0150)**
  - Who holds it: SA 189:13, p. עב [147781:95] ("אלא אם כן יהיו כולם בעונה אחת"; "ואם ראתה פעמים ביום ופעמים בלילה שלא על הסדר ... חוששת לאחרונה בלבד"); Noda BiYehuda Tinyana YD 83, in PT 189:9, pp. עב to עה [95 to 98]
  - Who holds otherwise: as Chassidish

### `vestos.longer-interval`: A longer interval after a shorter cycle

- `chassidish`: Kept until a later interval is as long or longer (`UNTIL_PASSED`)
  - Who holds it: BB 8:10 ("והאידנא נוהגין אצלנו", following SAH 189 s.k. 43 to 44), counted from the latest flow ("שהרי הפלגה חשבינן תמיד מראי' האחרונה"; n. יב; restated 8:20); Rema 189:13; Taz 189:18 (not uprooted, but counted from the earlier flow: "ראיה באמצע אינו סותר ההפלגה ארוכה", BB 8:10 n. יב); Sidrei Taharah 189 s.k. 14, 19, 31; Agurah; Megged; Sugah; Chayei Halevi 189:63, 67
  - Who holds otherwise: Uprooted: Shach 189:31; Bach; Beis Yosef; Aruch Hashulchan 189:30 to 33; the Satmar Rebbe, Beirach Moshe (OH 189:23 to 24); RME 7:15; Klausenburg (Nitei Gavriel 96 n. 3); "the practice in Europe" (Megged); formerly the practice (BB 8:10 n. יג, "ובימי קדם היו נוהגין להורות כדברי הש"ך"). Kept for at most three shorter cycles: "יש מקילין" (BB 8:10); so rules R. Y. C. M. Friedman, Satmar dayan (n. יד, "הרה"ג ר' י.ח.מ. פר"מ", named in full on BB's thanks page), see Shevet Halevi 2:81 and 5:107 (end); n. יד notes that by SAH it is not uprooted. Not for a long interval that is kavua: BB 8:25 ("ובכגון זה מחמירין שעדיין לא נעקר")
- `general-ashkenazi`: Kept until a later interval is as long or longer (`UNTIL_PASSED`)
  - Who holds it: SSH 189:14:6, p. שצז [404] ("וראוי לחוש דאף וסת שאינו קבוע לל' אינו נעקר בראיית כ', אלא תחוש לו מהראי' האחרונה"); 189:13:14, p. שצו [403]; p. קכו [133]
  - Who holds otherwise: As Chassidish. In great need, and in the first year of marriage, SSH 189:14:6 lets one rely on those who hold it uprooted; whether three shorter ones uproot it is left open (189:14:7, "וצ"ע")
- `chabad`: Kept until a later interval is as long or longer (`UNTIL_PASSED`)
  - Who holds it: SAH 189 s.k. 43 to 44 (as BB 8:10 follows it); KDT 8:15, p. לב [181658:48] (after a shorter haflagah she keeps both; a longer one uproots the shorter); Mivtza ("Haflaga numbers are carried forward every month ... until cancelled by a period beginning on a larger Haflaga number", How to Keep Your Calendar, 2024; website)
  - Who holds otherwise: Uprooted: Shach 189:31; Bach; Beis Yosef; ROY; RME DTH 7:15. At most three shorter cycles: "יש מקילין", BB 8:10
- `mordechai-willig`: Uprooted: only the latest interval (`UPROOTED`)
  - Who holds it: AM p. קכח [127] ("וא"כ נראה דקיי"ל לגמרי כמהדו"ב, דוסת שא"ק נעקר בפעם אחת בהפלגה קצרה"), as the Shach 189:31, p. קכז [126]
  - Who holds otherwise: Kept until a later interval is as long or longer: Rema 189:13; the root (SSH 189:14:6)
- `shulchan-aruch`: Uprooted: only the latest interval (`UPROOTED`)
  - Who holds it: BY 189, d.h. אבל קשה, p. נה [149282:90] ("הלכך אינה חוששת לא לט' באייר ולא לעשרים בו"), where the new flow came on the first flow's date and the middle flow is "מקרה ... ודמים יתרים" (as Taz 189:18 and Shach 189:31 report him); he does not speak of keeping the shorter interval; Shach 189:31, p. עו [99] ("אבל באמת נראה עיקר דאם ראתה באחד באייר אין צריכה לחוש לט' בו"); Bach 189, p. נה to נו [149282:90 to 91] ("עקרה הפלגה הראשונה ואינה חוששת אלא להפלגת שנים עשר יום מראייה זו דאחד באייר"), proving it from the Tur's next case ("וכשיגיע יום עשרים לראיית שלשים"), which the Mechaber repeats in SA 189:14, p. פ [103]; Kreisi Upleisi (Tiferes Yisrael s.k. 16) and Sidrei Taharah s.k. 14, as PT 189:11, p. עו [99] brings them ("העלו כדעת הש"ך"); ROY; RME DTH 7:15
  - Who holds otherwise: Kept until a later interval is as long or longer: Rema 189:13, p. עו [99] ("ראתה באחד באייר או לא ראתה בו"); Taz 189:18, p. עו [99] ("וכן נראה לי עיקר"); Minchas Yaakov (Toras Hashelamim s.k. 22), PT 189:11 ("שהסכים עם הט"ז"); BB 8:10
- `ovadia-yosef`: Uprooted: only the last interval (`UPROOTED`) **(owner's decision 2; inferred)**
  - Who holds it: YT 189:2, p. ריג [217] ("וכן ליום ההפלגה האחרונה רק פעם אחת, וכיון שעבר אותו היום ולא ראתה, שוב אינה חוששת לו בפעם הבאה"); THK 16:12, p. רלז [236] ("זמן ההפלגה האחרונה"), defined on p. רלח [237] ("שיש לחשב את הימים שבין תחלת ראיתה האחרונה, לבין זו שקדמה לה"); also THK 16:15, p. רלט [238]. Read off his definition of the dates kept; no passage takes up the Rema and Shach by name
  - Who holds otherwise: Kept until a later interval is as long or longer: Rema 189:13; Taz 189:18; BB 8:10
- `mordechai-eliyahu`: Uprooted (`UPROOTED`)
  - Who holds it: DT p. סז [76] ("אינה צריכה לחשוש לל' תשרי ולי' חשון כיון שכבר ראתה קודם להם"); DT p. סח [77] ("אם אשה זו תראה באחד מתאריכים אלה או ביום מן הימים לפני תאריכים אלה אינה צריכה לחוש לשלושתם אלא ליום החודש בלבד"); DT p. סט [78] ("ואינה צריכה לחשוש ל"יום ההפלגה" (כ"ו תשרי)"); DT p. ע [79] ("חשש לוסת שאינו קבוע להפלגה או לעונה בינונית, יעקר גם אם תראה האשה ראיה אחרת קודם זמן החשש"); DTH 7:15, p. 104 [102] ("ואינה חוששת להפלגה ולעונה הבינונית מראיתה הקודמת"); DTH 7:30, p. 109 [107]; KDH 155 n. ז, p. תקצח [620] ("אם אשה זו תראה באחד מהימים יתבטלו כל חששותיה, חוץ מחשש ליום החדש"); SA root
  - Who holds otherwise: Kept until a later interval is as long or longer: Rema 189:13; Taz 189:18; BB 8:10

## Yom hachodesh

### `vestos.yom-hachodesh-after-new-flow`: The date of an earlier flow, after a new flow

- `chassidish`: Kept once (`KEPT_ONCE`)
  - Who holds it: BB 8:5 ("צריכה לחוש לב' ראיות אלו משום וסת החודש"; only while neither date is kavua, n. ט, where SAH 189 s.k. 46 has the non-kavua date uprooted and the Chavas Daas biurim 15 keeps both dates), 10:3 ("אז יום החודש עדיין לא נעקר"; uprooted once its day passes with no flow); Rema 189:13 ("חוששת לאחד באייר מפני ראש חודש ניסן"); Shach 189:31 ("וחוששת נמי לעשרים באייר"); RME DTH 7:16, KDH 155 n. ז
  - Who holds otherwise: Only the latest flow's date: ROY THK 16:12, YT 189:2 ("ולתאריך החודש האחרון חוששת רק פעם אחת")
- `general-ashkenazi`: Kept once (`KEPT_ONCE`)
  - Who holds it: SSH 189:13:15, p. שצו [403]; p. קיט [126] ("אבל בוסת החודש לכ"ע אין החשש נעקר ע"י ראיה בנתיים")
  - Who holds otherwise: as Chassidish
- `chabad`: Kept once (`KEPT_ONCE`)
  - Who holds it: KDT 8:14, p. לב [181658:48] ("אין ראיות אחרות שבינתיים מבטלות את חשש הראיה הקודמת"); TK 24:39, p. תרטז [26966:258]; Hendel p. 175 [85199:171] (two dates at once, the 1st and the 20th). SAH 189 s.k. 43, p. קמג [27194:147] ("ואין שום וסת נעקר אלא כשהגיע יומו ולא ראתה בו"); once one of the two dates is kavua the other is uprooted, there, s.k. 46. A date not kavua is uprooted once its onah passes without a flow (KDT 8:12)
  - Who holds otherwise: Only the latest flow's date: ROY THK 16:12, YT 189:2
- `shulchan-aruch`: Kept once (`KEPT_ONCE`, the app's behaviour before this setting)
  - Who holds it: SA 189:2, p. סד [87] ("מיד אחר שראתה פעם אחת ליום ידוע לחודש ... חוששת לפעם אחרת לזה היום"; "נעקר בפעם אחת"); BY 189, p. נד [149282:89] ("אף על פי שראתה ביום אחר צריכה לחוש ליום שראתה בו קודם עד שיגיע יום הראוי לראות בו ולא תראה"); the Tur in the name of the Ramban, p. נה to נו [149282:90 to 91]; Rema 189:13, p. עד to עו [97 to 99] ("חוששת לאחד באייר מפני ראש חודש ניסן" after a sighting on 20 Nissan); Shach 189:31, p. עו [99] ("וחוששת נמי לעשרים באייר"); Bach 189, p. נו [149282:91] ("וחששא דעשרים באייר ודאי דחוששת בין ראתה באחד באייר בין לא ראתה"); Taz 189:18, p. עו [99] ("דגם בראתה בראש חודש אייר צריכה לחוש לט' וכ' באייר"); RME DTH 7:16 ("לא נעקר בראיתה החדשה")
  - Who holds otherwise: Only the latest flow's date: ROY THK 16:12, YT 189:2 (read off his definition). Not kept where the new flow came on the date of the flow before it: BY 189, d.h. אבל קשה, p. נה [149282:90] ("הלכך אינה חוששת לא לט' באייר ולא לעשרים בו"); the app keeps it, with the Bach, p. נו [149282:91] ("ודלא כבית יוסף שכתב דכשראתה בר"ח אייר לא היתה חוששת לעשרים באייר"), the Taz and the Shach (above)
- `ovadia-yosef`: Not kept: only the last flow's date (`LATEST_ONLY`) **(owner's decision 2; inferred)**
  - Who holds it: YT 189:2, p. ריג [217] ("ולתאריך החודש האחרון חוששת רק פעם אחת"); THK 16:12, pp. רלז to רלח [236 to 237] ("התאריך החדשי האחרון")
  - Who holds otherwise: Kept once: Rema 189:13; Shach 189:31; RME DTH 7:16 (the root)
- `mordechai-eliyahu`: Kept once; if she does not see on it, it is gone (`KEPT_ONCE`)
  - Who holds it: DT p. סז [76] ("חשש יום החודש הקודם (א' חשון) לא נעקר בראיתה החדשה, אלא צריכה לחשוש לו, ואם לא תראה בו נעקר"); DT p. סח [77] ("אינה צריכה לחוש לשלושתם אלא ליום החודש בלבד"); DT p. סט [78] ("אם יבוא א' חשון ולא תראה בו אינה צריכה לחשוש יותר ליום זה בחודש הבא"); DTH 7:16, p. 104 [102] ("חשש יום החדש הקודם (א' חשון) לא נעקר בראיתה החדשה"); KDH 155 n. ז, p. תקצח [620] ("חוץ מחשש ליום החדש"); Rema 189:13
  - Who holds otherwise: Only the latest date: ROY

### `vestos.yom-hachodesh-carried`: A date that fell during a later flow

- `chassidish`: Carried a month (`KEPT`)
  - Who holds it: BB 8:3 ("וכן נוהגין אצלנו", n. ח), 8:20; SAH 189 s.k. 38; Agurah 189:13 and Megged 189:13 (if she saw that day); Chayei Halevi 189:10 (unless she had done a hefsek)
  - Who holds otherwise: Some are lenient for a date not yet kavua, since an open flow cannot set a vest (BB 8:3 n. ח, "ויש מקילין בזה שאם הקדימה לראות אז נעקר וסת החודש שאינו קבוע"). Not carried: Ohalei Yosef (as Hendel p. 175 brings it); "the practice in Europe" (Megged's kuntres 7:6). Undecided: OH 189:26
- `general-ashkenazi`: Carried a month (`KEPT`)
  - Who holds it: SSH p. קכ [127], on 189:13 ot 14: a flow that began before the date and went on through it does not uproot it, as uprooting is only a day with no sighting; for a vest that is not kavua from SAH, who has her keep both dates the next month
  - Who holds otherwise: as Chassidish
- `chabad`: Carried a month (`KEPT`) **(cautious default)**: the Kitzur carries it and Taharah Kehalachah does not
  - Who holds it: KDT 8:13, p. לא [181658:47] (a date whose onah falls while she is still bleeding "אינו נעקר בכך"; n. 15: SAH 189 s.k. 38 and 68, and "see Ohalei Yosef 24, וצ"ע"); SAH 189 s.k. 38 (as BB 8:3 cites it). Hendel p. 175 [85199:171] gives both views, each woman as her rav rules, and a date on a clean day after the hefsek is not uprooted
  - Who holds otherwise: Uprooted: TK 24:40, p. תריז [26966:259] ("הרי הוא נעקר, ואינה צריכה לחשוש לו יותר", a kavua too; n. 78 names the Kehot Kitzur of 5743 for the strict view, and his biurim argue the SAH agrees with him); Ohalei Yosef 24
- `mordechai-willig`: Not carried (`NOT_KEPT`)
  - Who holds it: AM p. קכח [127], of a flow that began before the date and went on until it: he leans to have it uprooted even for a vest kavua ("ומסברא (הנ"ל) נראה להקל אף בקבוע")
  - Who holds otherwise: Carried a month: the root (SSH p. קכ [127]); BB 8:3
- `shulchan-aruch`: Not carried (`NOT_KEPT`) **(choice)**
  - Who holds it: Not addressed by the Mechaber, the BY, the Bach or the SA commentaries on 189 (not found; searched in the OCR, with SA 189:2, 13, 14 and 34 and the BY and Bach on them read on the images). Chosen because vestos are rabbinic and "בוסתות דרבנן שומעין להקל" (Shach 189:75, p. צח [121], said against the Mechaber's stricter ruling in 189:34), and because R. Ovadia Yosef keeps only the latest date, once (YT 189:2, p. ריג [217]: "ולתאריך החודש האחרון חוששת רק פעם אחת"); R. Mordechai Eliyahu's sefarim do not address it and his preset inherits this value
  - Who holds otherwise: Carried a month: BB 8:3; SAH 189 s.k. 38
- `ovadia-yosef`: Not carried (`NOT_KEPT`) **(owner's decision 2; inferred)**
  - Who holds it: as above: only the last flow's date, once
  - Who holds otherwise: Carried a month: BB 8:3
- `mordechai-eliyahu`: As the root (`NOT_KEPT`): not carried **(inherited, not found)**
  - Who holds it: Not addressed in DT, DTH or KDH (searched again on the sefarim, December 2026: DT pp. סו to עב, DTH 7:11 to 7:35 with the Q&A, KDH 155 with notes; DT p. סז [76], p. סט [78] and DTH 7:16, 7:20 say only that a date that passes without a sighting is gone; KDH 155:10 n. יד, p. תר [622], says only which day of a long flow counts)
  - Who holds otherwise: Carried a month: BB 8:3

### `vestos.outside-her-cycles`: A date sooner or later than she has ever seen

- `chassidish`: Kept (`KEPT`), whenever her other periods came. Only a yom hachodesh can be sooner or later than all of them: a haflagah is an interval she had, from the last bleeding, and day 30 goes by `vestos.long-cycles`
  - Who holds it: BB 8:15 has her keep onah beinonis while she has no vest kavua, however late she always sees; the date is taken as the same **(inferred)**
  - Who holds otherwise: Not kept: R. Mordechai Willig (עם מרדכי 24)
- `general-ashkenazi`: Kept (`KEPT`)
  - Who holds it: SSH 189:1:4, p. שצג [400], has one who never sees until after day 30 keep days 30 and 31 like any other; the date is taken as the same **(inferred)**
  - Who holds otherwise: as Chassidish
- `chabad`: Kept (`KEPT`)
  - Who holds it: KDT 8:10, p. ל [181658:46] (while she has no vest kavua she keeps all three)
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: Not kept (`NOT_KEPT`), once she has had three cycles, each from where one period began to where the next did; one period in that time is enough for it to be kept again. Three also on the sooner side, bleeding again, and a pause, as for `vestos.long-cycles` **(inferred)**
  - Who holds it: sooner, AM p. קכח [127] ("אשה שאינה רואה פחות מכ"ו ימים דינה כאשה שיש לה וסת לכל דבר לפני יום כ"ו ... א"צ לחוש לוסת שאינו קבוע באותו הזמן אם לא ראתה אף פעם אחת בתוך אותו זמן"); p. קכט [128] ("ולפ"ז ברואה לא פחות מכ"ו יש לה דין אשה שיש לה וסת ממש, וא"צ לחוש לוסת שא"ק"). Later, his conclusion, p. קל [129] ("ונראה דגם בוסת שלילי לימים יש דין וסת קבוע וא"צ לחוש לוסת אחר או לעו"ב"), set by three times as on p. קכט [128] ("שהוחזקה ג"פ") **(owner's decision, ADR 0145)**
  - Who holds otherwise: Kept: the root; Badei Hashulchan (biurim 186:3), whom he brings there and does not follow
- `shulchan-aruch`: Kept (`KEPT`)
  - Who holds it: SA 189:1, p. סד [87] ("כל אשה שאין לה וסת קבוע"), with no exemption for one who always sees later or sooner **(inferred)**
  - Who holds otherwise: as Chassidish

### `vestos.kavua-past-a-short-month`: A vest kavua on the 30th, of every month or of every second month, past a month with no 30th

- `chassidish`: A vest kavua like any other (`FULL`) **(ADR 0147)**
  - Who holds it: NG Niddah 94:5, pp. תתנג to תתנד [52834:309 to 310]: a month with no 30th does not end the vest, and she keeps it in the next; Chayei Halevi 189 n. כה, p. קנ [637248:152] ("לכאורה"), and Shiurei Taharah ch. 30, p. תרלד [145355:649]: three sightings on the 30th set it even with short months between. In the short month itself a vest that is set has no day, so nothing is kept: TK 24:35, p. תרטו [26966:257] ("או אפילו שקבעה ווסת אלא שכל שלושת הראיות היו ביום ל' בחודש – אינה חוששת לו כלל בחודש שאין בו יום שכזה"), and Chut Shani p. קכ [194103:127]; what NG 94:3 keeps then is of a sighting on the 30th, as `vestos.missing-30th` has it. BB does not rule on it
  - Who holds otherwise: Kept only lechumra (`LECHUMRA`): the app before ADR 0147. None is set but by months in a row (`MONTHS_IN_A_ROW`): the Chabad cell
- `general-ashkenazi`: A vest kavua like any other (`FULL`), by R. Yochanan Wosner **(owner's decision of 29 December 2026, ADR 0162)**
  - Who holds it: Chayei Halevi 189 n. כה, p. קנ [637248:152] ("לכאורה נקבע הוסת ליום הל'"), and Shiurei Taharah ch. 30, p. תרלד [145355:649] ("קבעה וסת השוה ליום ל' בחודש"). SSH does not rule on it. Related, of a vest already set: such a month has no date to keep and does not begin to end the vest, Shevet Halevi in TK 24:35 n. 70 [26966:257], and Chut Shani pp. קכ to קכא [194103:127 to 128]
  - Who holds otherwise: Kept only lechumra (`LECHUMRA`): the app before ADR 0162, as a vest set only lechumra is kept, BB 10:9 and n. יא, p. קג [123] (ADR 0076). None is set but by months in a row (`MONTHS_IN_A_ROW`): the Chabad cell
- `chabad`: None is set: only three months in a row, each with its 30th, set one (`MONTHS_IN_A_ROW`) **(ADR 0147)**
  - Who holds it: TK 24:35 to 36, pp. תריד to תרטו [26966:256 to 257]: only months in a row set a vest of the date, and a sighting on the 30th is not kept as a date when the next month has none
  - Who holds otherwise: A vest kavua like any other (`FULL`): as Chassidish. Kept only lechumra (`LECHUMRA`): as the Shulchan Aruch cell
- `shulchan-aruch`: Kept only lechumra: its onahs, cancelling nothing, three misses to uproot (`LECHUMRA`) **(owner's decision of 28 December 2026, ADR 0147)**
  - Who holds it: Avnei Shoham 189:6, pp. רמח to רמט [608248:291 to 292], is not sure that the 30th can become a vest kavua at all
  - Who holds otherwise: A vest kavua like any other (`FULL`): as Chassidish

### `vestos.rosh-chodesh`: Three periods on Rosh Chodesh, some on the 30th and some on the 1st

- `chassidish`: A vest kavua of Rosh Chodesh, on both its days where it has two, set only by the 1st, the 30th and the 1st (`BETWEEN_TWO_FIRSTS`) **(ADR 0150)**. Where it has two days, a month without it is one in which both passed **(inferred: it is one vest, of Rosh Chodesh)**
  - Who holds it: NG Niddah 94:4, pp. תתנא to תתנג [52834:307 to 309] ("ראתה א' ניסן ובל' ניסן ... וכ"ש אם ראתה גם בר"ח סיון דקבעה לה וסת וצריכה לחוש לשני ימי ראש חודש"), its first opinion, from the Bach, whose words in n. י put onah beinonis off for it; n. י: "דוקא בראיית א' ל' א', אבל אם ראתה ל' ניסן א' סיון א' תמוז לא קובעת וסת". BB does not rule on it
  - Who holds otherwise: No vest kavua (`NOT_KEPT`): NG's second opinion there ("כיון שיום ל' אינו נקרא ר"ח"), from SA 189:12, the Tehillah LeDovid and the Shaarei Tohar (n. יא). Whichever of its days each was on (`EITHER_DAY`): as General Ashkenazi
- `general-ashkenazi`: A vest kavua of Rosh Chodesh, on both its days where it has two, whichever of them each period was on (`EITHER_DAY`) **(ADR 0150)**. Where it has two days, a month without it is one in which both passed **(inferred: it is one vest, of Rosh Chodesh)**
  - Who holds it: SSH 189:6:4, p. שצד [50386:401] ("כגון ראתה א' ניסן ול' ניסן וא' סיון, קבעה וסת לר"ח לחוש לב' ימי ר"ח"); 189:6 n. ד, p. קיב [119] ("דשם ר"ח גורם"), and on Taz s.k. 17, p. קכא [128], from the Bach
  - Who holds otherwise: No vest kavua (`NOT_KEPT`): as Chabad. Only the 1st, the 30th and the 1st (`BETWEEN_TWO_FIRSTS`): as Chassidish
- `chabad`: No vest kavua (`NOT_KEPT`) **(ADR 0150)**
  - Who holds it: TK 24:35, pp. תריד to תרטו [26966:256 to 257]: by the Tzemach Tzedek a sighting on the 30th has no date in a month without one, and the vest of Rosh Chodesh stands only among the other poskim; n. 69 there, of the Bach: "ש"שום אחד מהאחרונים לא הזכיר כדברי הב"ח כלל"" (from the Sugah Bashoshanim), "שדברי הב"ח הם חידוש גדול ואף אחד לא הביאו" (from the Tehillah LeDovid)
  - Who holds otherwise: A vest kavua: the Bach, and Shevet Halevi (TK there, n. 70)
- `shulchan-aruch`: A vest kavua of Rosh Chodesh, on both its days where it has two, whichever of them each period was on (`EITHER_DAY`) **(ADR 0150)**. Where it has two days, a month without it is one in which both passed **(inferred: it is one vest, of Rosh Chodesh)**
  - Who holds it: Minchas Shaul 11:6, p. שכז [629877:360] ("ראתה ביום א' אב שהוא ר"ח אב, ל' אב שהוא ר"ח אלול, וא' תשרי שהוא ר"ח תשרי, כתב הב"ח שבאופן זה קבעה וסת לר"ח, וחוששת כל ר"ח, בין חסר ובין מלא, וכן כתוב בספר שיעורי שבט הלוי בדעת השו"ע"); whichever of its days: RME, below
  - Who holds otherwise: as General Ashkenazi
- `mordechai-eliyahu`: The same as the root (`EITHER_DAY`) **(ADR 0150)**. Where it has two days, a month without it is one in which both passed **(inferred: it is one vest, of Rosh Chodesh)**
  - Who holds it: DT p. עג [161506:82] and DTH 7:39, p. 112 [642878:110] ("אשה שראתה בראש חודש שלשה חדשים רצופים, קבעה וסת לראש חודש, אף על פי שבחודש אחד ראש חודש בא' בחודש, ובחודש אחר הוא גם בל' בחודש"); n. יא there: on 30 Nissan, 29 Iyar and 30 Sivan none is set, and on the 1st each time the vest is of that date
  - Who holds otherwise: as General Ashkenazi

### `vestos.missing-30th`: A sighting on the 30th, then a 29-day month

- `chassidish`: The 29th, the 1st, and the next 30th (`BOTH_AND_NEXT_30TH`)
  - Who holds it: BB 10:5 (as "י"א"; n. ג: "דבר זה לא נתבאר כ"כ בפוסקים"); NG Niddah 94:3 and 94:5, pp. תתנ to תתנד [52834:306 to 310]
  - Who holds otherwise: The 29th (as day thirty) and the 1st: the Bach on the Tur 189 (quoted in [shulchan-aruch.md](shulchan-aruch.md)), as R. M. Estreicher brings it (המאור 487). The 1st only: Yoatzot Halacha (website). Not the later 30th: Maharai Steif 271 (as BB 10:5 n. ג brings it, "שדעתו שא"צ לחוש ליום ל' סיון"). Left צ"ע: Levushei Mordechai YD Tinyana 78; Pri Deah 189 (both as BB 10:5 n. ג brings them)
- `general-ashkenazi`: The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`)
  - Who holds it: SSH 189:6:5, p. שצד [401] ("ראתה בל' בחדש אינה חוששת לכ"ט הבא ... ומ"מ חוששת ליום כ"ט משום עו"ב, ולא' הבא משום יום החדש"); 189:13:13, p. שצו [403]; p. קיב [119]
  - Who holds otherwise: as Chassidish
- `chabad`: No yom hachodesh that month (`SKIP`)
  - Who holds it: TK 24:35, pp. תריד to תרטו [26966:256 to 257], from the Tzemach Tzedek ("חשש 'יום החודש' כאילו אינו קיים אצלה", in later months with a 30th as well; n. 69: Piskei Dinim Tzemach Tzedek 189); Hendel p. 174 [85199:170] ("ראתה ביום ל' בחודש ובחודש הבא אין ל' - אינה חוששת ליום אחר בחודש")
  - Who holds otherwise: The 29th, the 1st and the next 30th: BB 10:5. The 1st, Rosh Chodesh: the Bach on the Tur 189; RME DTH 7:11 Q&A ד
- `shulchan-aruch`: The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`) **(owner's decision of 28 December 2026)**
  - Who holds it: Toras Hataharah p. צא [607124:105]. Not addressed by the Mechaber or the BY (not found). The Bach on the Tur 189, p. נד [149282:89], where she saw on Rosh Chodesh Nissan and on the first day of Rosh Chodesh Iyar (the 30th), with a 29-day Iyar: the 29th as day thirty ("פשיטא דחוששת ליום כ"ט באייר שהוא יום שלשים לראייתה") and, if she did not see then, Rosh Chodesh Sivan, the 1st ("דחוששת לר"ח סיון אע"פ שהוא יום ל"א לראיית יום ראשון דראש חודש ... שמא יום ראש חודש הוא הגורם ראייתה"). Chosen as he and RME rule: DTH 7:11 Q&A ד, p. 103 [642878:101] ("ואפילו אם יחול ראש חודש בא' בחודש חוששת ליום זה")
  - Who holds otherwise: No date that month: R. Ben Zion Abba Shaul in Avnei Shoham 189:6, pp. רמז and רמט [608248:290 and 292]; Minchas Shaul 11:5, p. שכז [629877:360]. The 29th, the 1st and the next 30th: BB 10:5
- `ovadia-yosef`: As the root (`FIRST_OF_FOLLOWING_MONTH`): the 1st, Rosh Chodesh **(owner's decision 4)**
  - Who holds it: Not found in his sefarim (searched YT 189, pos 213 to 220, where "בחודש חסר" appears only for onah beinonis; THK 16, pos 233 to 239; TH 1; grep חודש חסר, "ל' לחודש"). Taken from RME DTH 7:11 Q&A ד, p. 103 [101]
  - Who holds otherwise: The 29th, the 1st and the next 30th: BB 10:5
- `mordechai-eliyahu`: The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`), the same as the root, which takes it from him
  - Who holds it: DTH 7:11 Q&A ד, p. 103 [101] ("אשה שראתה בל' בחודש, כיון שהוא ראש חודש, תחוש לראש חודש הבא, ואפילו אם יחול ראש חודש בא' בחודש חוששת ליום זה"). DT p. סו [75] and DTH 7:11, p. 103 [101] give the same example without saying how long Cheshvan is ("וכן אם ראתה בל' תשרי (שהוא ר"ח חשון) תחשוש בחודש הבא בא' כסלו (ר"ח כסלו)"); only the posthumous Q&A ד speaks of a 29-day month
  - Who holds otherwise: The 29th, the 1st and the next 30th: BB 10:5

### Fixed in code: The next 30th, when more than one month between has none

- `chassidish`: The first 30th that comes is kept, as from 30 Tishrei to 30 Shevat in a short year **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: Shiurei Taharah ch. 30, p. תרלד [145355:649], with Cheshvan and Kislev both short; Orchos Taharah p. סה [60652:102]
  - Who holds otherwise: Not kept: Avnei Shoham 189:6, p. רמז [608248:290]

## During the onah

### `vestos.during-the-onah`: What is forbidden

- `chassidish`: Relations; sleeping in one bed; light or suggestive talk. Hugging and kissing: a stringency (BB: "והמחמיר לפרוש מחיבוק ונישוק תע"ב"; Shach 184:6, from the Bach: "המחמיר באלה תבא עליו ברכה"). Other harchakos not needed. The same in the Or Zarua onah (BB 11:1: "אבל בעונת אור זרוע נוהג בו רק פרישה", followed by "פרישה היינו לפרוש מתשמיש המטה...") (`AFFECTION_A_STRINGENCY`)
  - Who holds it: BB 11:1, p. קד [124], and the boxed הערה, p. קו [126] (Taharas Yisrael): the leniency on hugging applies only to one who is sure it will not lead further; Shach 184:6 (quoting the Bach); SAH 184 s.k. 6, p. ג [105843:7] (one bed: "ולפ"ז כ"ש שאין לישן עמה במטה אחת", following the Taz's reason)
  - Who holds otherwise: Hugging and kissing forbidden by law: Taz 184:3; Terumas Hadeshen 250; Chasam Sofer; OH 184:2; Agurah 6:10; Megged 184:2 ("בזמנינו מסתבר דאסור מעיקר הדין"). Other closeness also forbidden in the vest onah: Maayan Tahor; Lechem V'Simlah 184 and Kitzur SA 155:1 (BB 11 n. ה, הוספות p. תקג [522]). Permitted: Beis Yosef; ROY 2:2; RME 6:14
- `general-ashkenazi`: Relations and one bed; hugging and kissing a stringency, the same in the Or Zarua onah (`AFFECTION_A_STRINGENCY`)
  - Who holds it: SSH 184:2:17, p. שפא [388] ("יש להחמיר גם בחו"נ בדרך חומרא ... ושינה עמה במטה אסור כמעיקר הדין"); one who knows it may lead further has to be stringent (there)
  - Who holds otherwise: as Chassidish
- `chabad`: Relations; one bed; light or suggestive talk. Hugging and kissing: a stringency ("תבוא עליו ברכה"). Other harchakos not needed (`AFFECTION_A_STRINGENCY`). Light talk is not named in the Chabad sefarim **(cautious default)**: the option forbids it
  - Who holds it: KDT 9:2, p. לג [181658:49] ("חייבים לפרוש מתשמיש המטה, והמחמיר לפרוש גם מחיבוק ונישוק ... תבוא עליו ברכה"; n. 2: SAH 184 s.k. 6); SAH 184 s.k. 6, p. לב [27194:36] ("אפילו חבוק ונשוק שרי", then the Shach's blessing and the Taz's stringency, and all the more so not one bed); TK 24:14, p. תר [26966:242] ("ותבוא עליו ברכה ... וכל שכן שאין לישון עמה במטה אחת"; the other harchakos are not needed)
  - Who holds otherwise: Hugging and kissing forbidden: Taz 184:3; many poskim, as TK 24:14 notes. Relations only: SA 184:2
- `shulchan-aruch`: Relations only; one bed, light talk and other closeness are not forbidden (`RELATIONS_ONLY`)
  - Who holds it: SA 184:2, p. ח [31] ("ולא משאר קריבות אלא מתשמיש המטה בלבד"); Rema 184:10, p. יד [37] ("דכל מיני קורבה ואהבה שרי מלבד תשמיש"); BY 184, Tur pp. טו to טז [50, 51] ("הילכך ליתנהו לדברי תרומת הדשן"); Shach 184:6 reads the SA as permitting hugging and kissing; PT 184:5, p. ח [31] (Radvaz 1:163, "דאין לחדש חומרות על ישראל")
  - Who holds otherwise: Hugging and kissing forbidden: Taz 184:3; Terumas Hadeshen 250. A stringency: Bach 184, Tur p. טז [51] ("מיהו נראה דהמחמיר באלה תבא עליו ברכה"; so Shach 184:6, p. ח [31]; Taz 184:3 quotes it as "המחמיר בזה"); BB 11:1. One bed forbidden: SAH 184 s.k. 6; RME
- `ovadia-yosef`: Relations, and one bed with bodily contact; hugging and kissing permitted by law (`AFFECTION_PERMITTED`). TH and THK add that one who refrains from hugging and kissing is blessed ("שהמחמיר תע"ב. וכן ראוי לנהוג. וכל איניש ידע בנפשיה", TH 1, 2:2 n. ב, p. עב [122]; "והמחמיר תבוא עליו ברכה", TH 1 summary p. תקמט [599]; "והמחמיר לפרש מאשתו בעונת וסתה אף מחבוק ונשוק, תבוא עליו ברכה", THK 2:9, p. לא [30]); YT 184:4, p. צד [98], has no such line
  - Who holds it: TH 1, 2:2, p. סה [115] ("חיבוק ונישוק מותר מן הדין"; "ומכל מקום לא יישן עמה במטה אחת באותה עונה, פן תראה באמצע השינה ולא תרגיש עד אור הבוקר"), and n. ב, p. עג [123] ("אבל שינה במטה אחת בקירוב בשר אסור ... והמחמיר שלא לישן עמה אף כשהוא בבגדו והיא בבגדה, תבוא עליו ברכה"); THK 2:9, pp. ל-לא [29-30] (one bed "בקרוב בשר"; "והמחמיר ... אפלו הוא בבגדו והיא בבגדה, תבוא עליו ברכה"); YT 184:4, p. צד [98]
  - Who holds otherwise: Hugging a stringency: BB 11:1. Forbidden: Taz 184:3
- `mordechai-eliyahu`: Relations; hugging and kissing permitted, avoided if they may lead further; "ראוי" not to share a bed that night (`AFFECTION_PERMITTED`)
  - Who holds it: DT pp. סא to סב [70 to 71] ("אסורים הם רק בתשמיש המטה, אבל בחיבוק ונישוק מותרים"; "ולהלכה נוהגים להתיר חיבוק ונישוק"; one bed: "וכן ראוי להזהר שלא לישון באותו הלילה במטה אחת") and DTH 6:14, p. 96 [94] ("להלכה נוהגים להתיר חבוק ונשוק"); DTH 6:14, p. 97 [95], posthumous only: for those who keep the onah before the vest, "טוב שיחמירו גם שלא לישן במטה אחת בעונה זו"; KDH 155 n. א, p. תקצז [619] ("מעקר הדין מתרות שאר קרבות, אך החושש שדבר זה יכשילנו בביאה ... ימנע מכך") and n. 1 ("ויזהרו גם שלא לישן במטה אחת")
  - Who holds otherwise: Hugging a stringency: BB 11:1. Forbidden: Taz 184:3

### Note: `shulchan-aruch`

The help card lists "relations, one bed and light talk" for the other options; the Shulchan Aruch forbids relations
only, so `RELATIONS_ONLY` has a help card of its own.

### Note: `ovadia-yosef`

Light or suggestive talk in the onah is not mentioned in TH, THK or YT 184. For a man back from a journey they allow
words of appeasement, hugging and kissing in the onah ("אין לו לפוקדה אלא בדברי ריצוי ובחיבוק ונישוק ולא יותר", TH 1,
2:14, p. קז [157]; THK 2:19, p. לו [35]: "אלא רק בדברי רצוי וחבוק ונשוק"). The help card this preset shows has no
line on it.

## Vest kavua

### `vestos.vest-kavua`: Whether a vest kavua is kept

- `chassidish`: Kept (`KAVUA_KEPT`) **(ADR 0152)**
  - Who holds it: BB 8:1, p. עג [93] ("כבר נקבע לה וסת החודש"), and 8:15 (onah beinonis "כל זמן שלא קבעה לה וסת קבוע")
  - Who holds otherwise: None found. Not kept (`KAVUA_NOT_KEPT`): the owner's decision of 29 December 2026, for Custom alone
- `general-ashkenazi`: Kept (`KAVUA_KEPT`) **(ADR 0152)**
  - Who holds it: SSH 189:2:1 to 3, p. שצג [400], and 189:14:1, p. שצז [404]
  - Who holds otherwise: as Chassidish
- `chabad`: Kept (`KAVUA_KEPT`) **(ADR 0152)**
  - Who holds it: KDT 8:4, p. כח [181658:44], and 8:11, pp. ל to לא [181658:46 to 47]
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: Kept (`KAVUA_KEPT`) **(ADR 0152)**
  - Who holds it: SA 189:1, p. סד [87] ("ואם יש לה וסת קבוע ... חוששת לזמן הידוע")
  - Who holds otherwise: as Chassidish

### Fixed in code: What sets a vest kavua

- `chassidish`: The app sets it by itself: a date by three periods, an interval by four, all in one onah (`FixedRules.kavuaTimes`) **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: BB 8:1, p. עג [93] ("ואם ראתה פעם ג' ביום ה' טבת, כבר נקבע לה וסת החודש"); 8:7 (ה), p. עח [98] ("וסת הפלגה אינו נקבע אלא ע"י ד' ראיות וביניהם ג' הפלגות שוות"); all three in one onah, 8:26, p. פט [109] ("אינה נעשה וסת קבוע רק אם כל הג' ראיות היו בעונה אחת"). The patterns themselves follow the Code of Jewish Family Purity, pp. 72 to 74
  - Who holds otherwise: None found. He advises young men to present the vestos reckoning to a moreh hora'ah (siman 8 intro, p. עב [92], "ולכן בכל ספק יתיעץ עם מורה הוראה")
- `general-ashkenazi`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: SSH 189:2:1 to 3, p. שצג [400] (a haflagah by four sightings, a date by three)
  - Who holds otherwise: None found
- `chabad`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: KDT 8:4, p. כח [181658:44], and 8:8, p. כט [181658:45] (a date by three times in a row "באותה העונה"); 8:9, p. ל [181658:46] (a haflagah by "ארבע ראיות בשלש הפלגות שוות")
  - Who holds otherwise: Every pattern taken to a rav: Mivtza ("Any time a pattern is noticed ... and it occurs THREE times, consult your Rav"; website)
- `shulchan-aruch`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: SA 189:2, p. סד [87] (every kind is set by the facts, three times: "ולא אמרו שצריך לקובעם שלש פעמים אלא לענין עקירה"; a haflagah by four sightings: "ולכך צריכה ארבע ראיות") and 189:13, p. עב [95] (all in one onah: "אלא אם כן יהיו כולם בעונה אחת ביום או בלילה"). YT 189, pp. ריד to רטו [218 to 219], holds even a repeating pattern, haflagos that alternated 27 and 26 days, a vest kavua by the facts ("לכן כל עוד שלא קבעה וסת אחרת, חוזרת בפעם אחת שתראה כן בדילוג למפרע"); the app does not look for one
  - Who holds otherwise: None found
- `ovadia-yosef`: As the root **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: THK 16:2 to 16:7, pp. רלג to רלו [232 to 235]: every kind (haflagah, date, week, dilug, sirug, haguf) is set by the facts, three times in a row ("קביעת הוסת נעשית רק אם ארע כן שלש פעמים ברציפות", 16:5, p. רלה [234]), in the same onah ("קביעת הוסת נעשית דוקא אם ארע כן שלש פעמים ברציפות באותה עונה", 16:6, p. רלו [235]), a haflagah by four sightings (16:5, p. רלו [235]; TH 1, 3:1, p. קלד [184]; YT 189:1, p. רט [213]); only a flow with sensation sets a vest, not a kesem without it, but blood found on a bedikah three times in a row on a fixed date or haflagah does set one (THK 16:7, p. רלו [235]). YT 189:1, p. רט [213]: "שוסת קבוע נקבע על ידי שלש פעמים זהים"
  - Who holds otherwise: None found
- `mordechai-eliyahu`: As the root **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: DT p. עא [80] ("וג' הפלגות יכולות להיות רק ע"י 4 ראיות"); every kind is set by the facts in his text
  - Who holds otherwise: None found. A chacham is asked only to set a body vest whose sensation varies, DT p. פא [90] ("אלא רק במקרים מיוחדים - ע"פ הוראת חכם"), and when a weekday vest that became a haflagah vest changes, or a recurring dilug haflagah is uprooted, DT pp. עד, עח [83, 87] ("תשאל האשה שאלת חכם")

### Fixed in code: A date or an interval that moves by steps

- `chassidish`: A date that moves by one step each month is kept lechumra from the third period, and an interval that does from the fourth, beside the vestos of any period; one more on the step makes it a vest kavua in full. So for a step back. An interval that gets shorter is over when no day is left of it **(inferred)**. None is kept before it is set **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: BB 29:1, pp. שסה to שסו [385 to 386] ("נקבע לה וסת לחומרא"; after 1 Nissan, 2 Iyar, 3 Sivan and 4 Tammuz, "קבעה לה וסת הדילוג גם לקולא"), with n. ג (the other vestos beside it) and n. ד (intervals: "ולקולא צריך עוד דילוג"); 29:3 (back); 29:2 (not before it is set). A period on the day of a vest kavua she has is no first of a step: Shach 189:18 and 189:24, p. ע [147781:93] ("בעינן שתראה שלש ראיות מלבד ראיה די"ד"). An interval that steps goes on to its next when its onah passed with no period, as a date does: Chayei Halevi 189 n. 47, p. קנט [637248:161]
  - Who holds otherwise: Not before the fourth of a date, by the first view in SA 189:7, or in full from the third, by the second: BB, like SA, keeps both, the stricter side of each. When its onah passed and she saw later, one step past the interval she saw by, so after 32, 33, 34 and 37 days 38: Badei Hashulchan leans to it in his additions, and leaves it open (Chayei Halevi 189 n. 47, p. קנט [637248:161])
- `general-ashkenazi`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: SSH 189:7:1 to 2, p. שצד [401] ("כקבוע וכאינו קבוע"), a date; 189:5:1, there, an interval; 189:5:3, back; 189:11, p. שצה [402], not before it is set; the first of a step, p. קיד [121]
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: TK 24:84, p. תרמד [26966:286], and 24:86 to 87, pp. תרמה to תרמו [287 to 288] ("וכמו כן חוששת לעונה בינונית"); 24:88, p. תרמז [289], back; 24:89 to 90, pp. תרמז to תרמט [289 to 291], the first of a step, and not before it is set; 24:92 to 93, pp. תרמט to תרנ [291 to 292], one that goes on when an onah passed; 24:94, pp. תרנ to תרנא [292 to 293], periods that came by a fixed interval too are of that interval, until one on the date alone
  - Who holds otherwise: Asked of a rav: KDT 8:16, pp. לב to לג [181658:48 to 49], which gives no ruling of its own; TK rules on it
- `shulchan-aruch`: As Chassidish **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: SA 189:7, pp. סו to סח [147781:89 to 91]: the first view needs a fourth period ("לא קבעה וסת עד שתראה בי"ח בתמוז"), some say three set it, "ויש לחוש לדבריהם ולהחמיר", with Taz 189:8 and Shach 189:18 to 19; an interval, 189:5 with Taz 189:6, p. סו [89]; not before it is set, 189:11 to 12
  - Who holds otherwise: as Chassidish
- `mordechai-eliyahu`: As the root **(owner's decision until it becomes a setting, ADR 0152)**
  - Who holds it: DT p. עה [161506:84] (a date: both views are kept lechumra), and pp. עו to עז [85 to 86] (an interval)
  - Who holds otherwise: as the root

### `vestos.kavua-uprooting`: What uproots a vest kavua

- `chassidish`: A pass counts only with a bedikah during the onah (`NEEDS_BEDIKAH`); while a pass with none leaves it in doubt, onah beinonis is kept beside the kavua **(ADR 0147)**
  - Who holds it: BB 11:9 and n. יח, pp. קיא-קיב [131-132]: Chavos Daas, "וסת קבוע לא נעקר אם לא בדקה באותו היום". A bedikah after the day is a question for a rav (11:9 n. כ), so it does not count here. The app counts only a bedikah within the onah itself, stricter than "that day"
  - Who holds otherwise: A bedikah at least after the day counts: Divrei Chaim and Beis Shlomo (BB 11:9 n. יח), with no option for it. The onah passing is enough (`BY_ITSELF`): the app before this setting; no sefer read for it yet
- `general-ashkenazi`: A pass counts only with a bedikah during the onah (`NEEDS_BEDIKAH`)
  - Who holds it: SSH 189:4:3, p. שצד [401] ("וסת קבוע אינו נעקר אלא כשבדקה ביום הוסת ולא מצאה דם"). The app counts only a bedikah within the onah itself, as for Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish (`NEEDS_BEDIKAH`) **(ADR 0147)**
  - Who holds it: TK 24:62 to 63, pp. תרלא to תרלב [26966:273 to 274] ("כל עקירת ווסת קבוע היא דווקא על ידי בדיקה"); Hendel pp. 181 and 189 [85199:177 and 185], where one in the next onah counts too, if it shows that her period had not begun: the app counts only one within the onah itself, stricter
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish (`NEEDS_BEDIKAH`) **(ADR 0147)**
  - Who holds it: three times, SA 189:2 and 189:15; the bedikah, Otzros HaHalacha p. 110 [60448:104], from the Chavas Daas 189 s.k. 10 and later poskim; Or HaBayis 4:8, p. 50 [50542:65]; Heichalei Deah p. עח [625518:98]
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: A pass counts only with a bedikah at its time (`NEEDS_BEDIKAH`), as its own posek rules; while a pass with none leaves it in doubt, the app keeps onah beinonis beside the kavua, stricter than TH 1, 2:6 note, which keeps none beside a kavua not uprooted **(owner's decision, ADR 0086: the preset follows its own posek)**
  - Who holds it: THK 16:9, p. רלז [236] ("אבל אם לא בדקה עצמה ... לא עקרה"); THK 16:8 and TH 1, 3:1, p. קלד [184], three misses
  - Who holds otherwise: The onah passing is enough (`BY_ITSELF`): the app before this setting
- `mordechai-eliyahu`: A pass counts only with a bedikah at its time (`NEEDS_BEDIKAH`), as its own posek rules; while a pass with none leaves it in doubt, onah beinonis is kept beside the kavua **(owner's decision, ADR 0086: the preset follows its own posek)**
  - Who holds it: DT p. ע [79] ("אבל אם לא בדקה, אפילו שלא ראתה, לא נעקר וסתה")
  - Who holds otherwise: The onah passing is enough (`BY_ITSELF`): the app before this setting

### Fixed in code: Uprooting a vest kavua

- `chabad`: Three passes uproot a vest kavua with no rav, as for every preset (`FixedRules.uprootingMisses`, SA 189:2), each counted only as `vestos.kavua-uprooting` and, early in a pregnancy, `vestos.kavua-missed-in-pregnancy` allow **(ADR 0147)**. Three intervals with no period: `vestos.kavua-with-no-period`
  - Who holds it: TK 24:62 to 63, pp. תרלא to תרלב [26966:273 to 274]; SA 189:2
  - Who holds otherwise: None found: KDT 8:11, p. לא [181658:47] ("במקרה שקבעה וסת, תשאל רב מורה הוראה"), is said of a woman who has set a vest, not of what uproots one

### `vestos.kavua-after-changes`: A vest kavua after three periods in a row not on it

- `chassidish`: One period on it brings it back, and sooner periods do not uproot it (`COMES_BACK`)
  - Who holds it: SA 189:15, p. פב [147781:105] ("ואם חזרה לראות ביום הוסת הראשון חזר לקביעותו הראשון וחוששת לו תמיד עד שיעקר ממנה שלש פעמים"); for three sooner ones, BB 8:25, p. פט [109] ("ובכגון זה מחמירין שעדיין לא נעקר, עד שיעבור ג"פ הפלגה של ל"ג יום שלא תראה בו"); Code of Jewish Family Purity, pp. 74-75, 81-82
  - Who holds otherwise: Gone for good: Lechem Vesimlah, and R. Mordechai Willig after him (עם מרדכי 24). BB 8:25 says that whether three sooner ones uproot it depends on the dispute over a longer interval (`vestos.longer-interval`)
- `general-ashkenazi`: As Chassidish (`COMES_BACK`)
  - Who holds it: SSH 189:15:2, p. שצז [404] ("אם חזרה לראות ביום הוסת הראשון, חזרה לקביעותה בפעם אחת וצריך עקירה ג"פ, כיון שעדיין לא קבעה וסת אחר"). Whether three sooner ones uproot a longer vest he leaves open (189:14:7, "וצ"ע"), so it is kept, the stricter side
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish (`COMES_BACK`)
  - Who holds it: SA 189:15, as Chassidish; Hendel p. 181 [85199:177] ("אם הקבוע יחזור אפילו פעם אחת, יחזור להיות קבוע"). Of three sooner ones they do not speak; the stricter side
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: Gone for good, also when they all came sooner (`GONE`). One that passed three times with no other period at all still comes back with one. The three need no bedikah on its day. So for every kind of vest kavua; a period with bleeding again before the seven clean days are over is one, and for an interval the first period after a pause is neither on it nor off it **(inferred)**
  - Who holds it: AM p. קכו [125] ("ובלחם ושמלה פסק כן, דלא כשו"ע, וכן נראה מסברא, דאל"כ תצטרך לזכור וסתה הקבוע עשרות שנים לאחר שנעקר"); for sooner ones, p. קכז [126] ("נראה דוסת קבוע ארוך נעקר ע"י ג' הפלגות קצרות שאינן שוות ... וכ"נ לדינא לפי הלחם ושמלה הנ"ל, ודלא כהראב"ד") and p. קכח [127] ("אם שינתה ג"פ להפלגות קצרות, אע"פ שאינם שוות ... נעקר הוסת הקבוע"), where he brings Shevet Halevi 5:107 as leaning so; for a flow that began before the date and went on until it, p. קכח [127] ("ומסברא (הנ"ל) נראה להקל אף בקבוע"). Of any vest kavua, p. קכט [128] ("כל ששינתה ג"פ נעקר וסת קבוע, גם אם שינוי אחד לפחות וב' ליותר או להיפך"). The Ramban he follows speaks of a bedikah only for one who stopped seeing, p. קכו [125] ("הפסיקה ולא ראתה, משעבר עליה יום כ' ובדקה ולא ראתה")
  - Who holds otherwise: Comes back with one: SA 189:15 and the root. Not uprooted by sooner ones: the Raavad, whom he brings there
- `shulchan-aruch`: As Chassidish (`COMES_BACK`)
  - Who holds it: SA 189:15, p. פב [105], as Chassidish. Three sooner ones are not spelled out there; the stricter side
  - Who holds otherwise: as Chassidish

### `vestos.kavua-with-no-period`: A vest kavua of an interval when no period comes

- `chassidish`: Once three of its intervals pass with no period it is uprooted: after her next period she keeps the date, the long interval and onah beinonis, until a period comes on that interval again, which brings it back (`UPROOTED_AFTER_THREE_INTERVALS`). For an interval of 20 the third ends on day 58, both days of each counted. By `vestos.kavua-uprooting` it needs a bedikah on the first of the three days, the only one she keeps (Bach 189, p. סג [149282:98]: "אין כאן הפלגה של עשרים כיון שהפסיקה ולא ראתה"); the other two need none (Peiros HaIlan, Niddah 189:15, p. קפב [644872:186]: "אבל בפעם השני והשלישי לא שייך בדיקה כפי שאנו קיי"ל כשיטת הנקה"כ דאינה חוששת להפלגה שניה אם לא ראתה בראשונה ממילא בשאר הפעמים נחשבת לעקירה גם בלי בדיקה"). If she became pregnant before her next period it is not uprooted (BB 22:8 n. יח, pp. רפו to רפז [306 to 307]: "אבל בהי' לה וסת קבוע להפלגה לא נעקר בג' חדשים הראשונים אם אינה מגיע וסתה בחדשים אלו, דהרי כל זמן שאינה מגיע וסתה אינה מתחלת חשבון הפלגה חדשה"). Any period that came is one, also one that does not count for a vest kavua, but not one a rav said does not count for vestos **(inferred, ADR 0168)**
  - Who holds it: BB 8:12 and n. טז, p. פב [102] ("ואח"כ עברו ג' פעמים כ' יום (דהיינו שעברו נ"ח ימים) ולא ראתה, אם תחזור ותראה שוב פעם אחת אינה צריכה לחוש להפלגה של כ' מאותה ראיה"), after SAH 189 s.k. 64 and Chavos Daas s.k. 20; Chayei Halevi 189 n. 12 to 13, pp. קמה to קמו [637248:147 to 148] ("ולפי הסכמת האחרונים למעשה"); SA 189:15, p. פב [147781:105] ("והוא הדין להפסיקה מלראות שלש עונות")
  - Who holds otherwise: However long no period came, the next one brings its day back (`KEPT_FROM_THE_NEXT_PERIOD`): the Maharshal, brought in Taz 189:31, and the Taz, who has her keep days 39 and 58 too until then (BB 8:12, footnote ג; Avnei Shoham pp. רפא to רפב [608248:324 to 325]). She keeps all three, and then it is uprooted (`THREE_KEPT_THEN_UPROOTED`): the Beis Yosef there, as R. Ovadia Yosef
- `general-ashkenazi`: As Chassidish (`UPROOTED_AFTER_THREE_INTERVALS`). An interval in onahs, kept lechumra, goes the same way **(inferred, ADR 0168)**. A pregnancy does not uproot one: she keeps it only once in it, and what passes in its first three months is no uprooting (SSH 189:33, pp. קנא to קנב [158 to 159])
  - Who holds it: SSH p. קלב [139] ("ואם הפליגה שיעור ג' עונות אינה חוששת להפלגתה הקודמת עד שתראה פעם שני' בהפלגה ההיא"), and 189:15:4, p. שצז [404]
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish (`UPROOTED_AFTER_THREE_INTERVALS`), each interval counted in onahs from the hefsek (TK 24:47, p. תרכד [26966:266]), and so three times as many onahs (TK 24:62, p. תרלב [26966:274]: "כאשר עובר משך זמן השווה לשלוש פעמים משך הפלגתה ולא ראתה בו"). That a pregnancy does not uproot one is **(inferred)**, as BB 22:8 writes for Chassidish
  - Who holds it: SAH 189 s.k. 64 to 65, p. קנ [27194:154] ("נעקר וסת הראשון ואינה חוששת עוד ליום כ' לראייתה שתראה אחר שעברו ג' עונות שלה"); TK 24:60 to 63, pp. תרלא to תרלב [26966:273 to 274], with the bedikah
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: Uprooted once three of its intervals pass with no period, until a period comes on that interval again (`UPROOTED_AFTER_THREE_INTERVALS`): what he holds is gone for good is a vest that periods came off. An interval in onahs, kept lechumra, goes the same way **(inferred, ADR 0168)**. A pregnancy does not uproot one, as the root
  - Who holds it: AM p. קכו [125], from the Ramban ("הפסיקה הרבה כדי ג' עונות של וסת וראתה, שוב אינה חוששת לוסת הראשון. חזרה לראות לסוף כ' לראיה זו, חזר הוסת למקומו"), and p. קכז [126], where the Raavad agrees that it comes back
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish (`UPROOTED_AFTER_THREE_INTERVALS`). A pregnancy does not uproot one (Toras Hataharah p. כב [607124:36], as in `vestos.kavua-missed-in-pregnancy`)
  - Who holds it: SA 189:15, as Chassidish, as the Beis Yosef explains it; Toras Hataharah p. קטו [607124:129] ("אינה צריכה לחוש ליום כ' כיון שנעקר כבר"); Minchas Shaul p. שמז [629877:380] ("ואם הפליגה שיעור ג' עונות אינה חוששת להפלגתה הקודמת עד שתראה פעם שניה בהפלגה ההיא"). That she keeps only the first of the three days, in a pregnancy too: Toras Hataharah p. קטו n. ח ("ולדינא קי"ל להקל בזה")
  - Who holds otherwise: She keeps all three (`THREE_KEPT_THEN_UPROOTED`), as the Beis Yosef: Avnei Shoham p. רפג [608248:326] ("אמנם לבני ספרד בודאי שיש להחמיר כהב"י"); Yosef Tohar 2, p. רמט [675513:267] ("וכן מחמירים בזה בני ספרד"); YT, as R. Ovadia Yosef. However long none came: as Chassidish
- `ovadia-yosef`: She keeps the day of each of the three intervals, each counted from the day that was due, and once all three pass with no period it is uprooted, until one comes on that interval again (`THREE_KEPT_THEN_UPROOTED`): days 28, 55 and 82 for an interval of 28. By `vestos.kavua-uprooting` each needs its bedikah. A period on any of them is on the vest kavua. In a pregnancy she keeps them too, until vestos stop, and they do not uproot it (`vestos.kavua-missed-in-pregnancy`); where there is need he allows her there to keep only the first month's, which the app does not ask about. No sefer writes of a fourth day, so none is kept, and where a period off it comes after one or two of them passed, those stay counted as misses **(inferred)**
  - Who holds it: YT (R. Yitzchak Yosef), Michtevei Halacha 28, pp. תשיח to תשכ [687329:722 to 724], after the Beis Yosef 189:15 ("אבל לדידן שקיבלנו הוראות מרן כך יש לה לחוש"; on a pregnancy, "י"ל שבמקום צורך רשאי שלא לפרוש אלא בחודש ראשון"). The two later days and a period on them: Avnei Shoham p. רפד [608248:327] ("לדעת הב"י חוששת ליום כ' מהיום הראוי ... ואם ראתה בה חוזרת לוסתה ואינו נעקר אלא בג"פ")
  - Who holds otherwise: Only the first (`UPROOTED_AFTER_THREE_INTERVALS`): the Shach, and Toras Hataharah p. קטו, as the root
- `mordechai-eliyahu`: Uprooted once three of its intervals pass with no period, 58 days for one of 20, until a period comes on that interval again (`UPROOTED_AFTER_THREE_INTERVALS`). A pregnancy does not uproot one: after the months of nursing the interval is counted again from her first period (DT p. פה [94]: "ואחרי שראתה פעם אחת צריכה לספור מראיה זו את מספר הימים שהיתה רגילה להפליג לפני עיבורה")
  - Who holds it: DTH 7:35, p. 110 [108] ("אם לא תראה במשך 58 ימים (שלש הפלגות של 20, שהרי יום הראיה עולה לכאן ולכאן) שום ראיה, יעקר וסתה"), with a bedikah ("בדיקה וכו'"); DT p. עב [81], which writes 60 days, and that she keeps no other of the days ("אינה צריכה לחשוש יותר, אחרי הפעם הראשונה שלא ראתה, לשום תאריך") and one period on it brings it back ("תראה פעם אחת בחייה באותה הפלגה שכבר ראתה בה, תחזור להיות בעלת וסת קבוע לכל דיניה")
  - Who holds otherwise: as Chassidish

### `vestos.weekday-vest`: How many periods set a weekday vest

- `chassidish`: Three periods on one weekday, a fixed number of weeks apart, make it a vest kavua, and from the fourth it is a fixed interval instead (`THREE_PERIODS_IN_FULL`) **(ADR 0147)**
  - Who holds it: BB 30:1, p. שעא [391] ("נקבע לה וסת שבכל יום א' של ד' שבועות יגיע וסתה"); the fourth: 30:2, pp. שעא to שעב [391 to 392] ("נשתנה הוסת לוסת הפלגה קבוע, ואין לה שוב וסת השבוע"), with n. ב (Chavos Daas 189 biurim 4, Sidrei Taharah s.k. 4)
  - Who holds otherwise: Left in doubt at the fourth: Kreisi uPleisi s.k. 8 and Chochmas Adam 112:15, p. סג [183250:77] (BB 30 n. ב). Kept lechumra at three (`THREE_PERIODS`): the Chabad cell. Four, as a fixed interval needs (`FOUR_PERIODS`): the app before ADR 0086, with no sefer for it
- `general-ashkenazi`: Three periods make it a vest kavua, and from the fourth it is a fixed interval instead (`THREE_PERIODS_IN_FULL`)
  - Who holds it: SSH 189:6:2, p. שצד [401] ("ונקבע בג' ראיות כוסת החדש"); a fourth makes it a haflagah (189:6:3, there: "שראתה ד' פעמים תולין דהוא וסת הפלגה ואינו נידון כוסת השבוע"; p. קיב [119])
  - Who holds otherwise: Kept lechumra at three (`THREE_PERIODS`): the Chabad cell
- `chabad`: Three periods on one weekday, a fixed number of weeks apart, set it kept lechumra; from the fourth it is a fixed interval instead, where her intervals are equal too, until a period on the weekday alone, and then both are kept (`THREE_PERIODS`) **(ADRs 0147 and 0150)**
  - Who holds it: TK 24:73, p. תרלט [26966:281], and 24:77, pp. תרמ to תרמא [282 to 283] ("קבעה ווסת הסירוג רק לחומרא ... וכשיטה זו יש להורות הלכה למעשה"; one who knows that his rabbis rule otherwise follows them); 24:78, pp. תרמא to תרמב [283 to 284], from the fourth ("אינה חוששת לו כווסת הסירוג אלא כווסת ההפלגה בלבד"); that needs each hefsek on the same day of her count (n. 129), and without it the fourth sets the weekday vest in full. When a later period then comes on the weekday but off the interval, both are kept, from doubt (24:79, p. תרמב [284]: "הוברר הדבר שאכן הקביעות היא לסירוג. ומכל מקום כתבו הפוסקים, שבמקרה זה תחשוש מספק הן לווסת ההפלגה והן לווסת הסירוג"). SAH 189:22, p. קלב [27194:136], sets it at three, and brings the view that needs four
  - Who holds otherwise: A vest kavua at three (`THREE_PERIODS_IN_FULL`): as Chassidish
- `shulchan-aruch`: Three periods on one weekday, a fixed number of weeks apart, make it a vest kavua, and from the fourth it is a fixed interval instead (`THREE_PERIODS_IN_FULL`) **(ADR 0147)**
  - Who holds it: SA 189:6, p. סו [89], with Shach 189:14; the fourth: Avnei Shoham 189:6, p. רמה [608248:288], and Minchas Shaul ch. 11, p. שלג [629877:366] ("ואין לחוש רק להפלגה")
  - Who holds otherwise: Both kept lechumra from the fourth: Chochmas Adam, and Sidrei Taharah s.k. 31, in Toras Hataharah p. צח [607124:112]. Kept lechumra at three (`THREE_PERIODS`): the Chabad cell
- `ovadia-yosef`: Three periods on one weekday, a fixed number of weeks apart, make it a vest kavua, and from the fourth it is a fixed interval instead (`THREE_PERIODS_IN_FULL`), as the root **(ADR 0147)**
  - Who holds it: THK 16:5, p. רלה [643051:234] ("הרי קבעה לה וסת השבוע"), and a haflagah by three equal intervals, p. רלו [235]. What a fourth on the weekday does he does not say: as the root
  - Who holds otherwise: as the root
- `mordechai-eliyahu`: Three periods on one weekday, a fixed number of weeks apart, make it a vest kavua, and from the fourth it is a fixed interval instead (`THREE_PERIODS_IN_FULL`), as the root **(ADR 0147)**
  - Who holds it: DT p. עד [83] ("וסת זה דיניו שווים לוסת החודש, ונקבע הוא בג' ראיות רצופות"; the fourth: "וסת השבוע הופך אחרי 4 פעמים גם לוסת ההפלגה", and when it then changes she asks a chacham); DTH 7:42 to 7:44, p. 113 [642878:111]
  - Who holds otherwise: as the root

### `vestos.sirug-vest`: How many periods set a vest on the same date every second month

- `chassidish`: A vest kavua like any other (`THREE_PERIODS_IN_FULL`) **(ADR 0152)**
  - Who holds it: BB 29:6, p. שסט [611015:389]
  - Who holds otherwise: Kept lechumra at three, and in full from the fourth (`THREE_PERIODS`): Taz 189:11, in BB 29 n. טו, and the Chabad cell
- `general-ashkenazi`: As Chassidish (`THREE_PERIODS_IN_FULL`) **(ADR 0152)**
  - Who holds it: SSH 189:9 and 189:12, p. שצה [402], and pp. קטו to קיז [122 to 124]
  - Who holds otherwise: As a dilug (`THREE_PERIODS`): the view he brings there ("וי"א דהוי כדילוג שצריך ד' ראיות לחומרא"), and the Chabad cell
- `chabad`: Kept lechumra, beside the vestos of any period, and in full from the fourth; where her intervals are then equal too, it is that interval instead, until a period on the date alone (`THREE_PERIODS`) **(ADR 0152)**
  - Who holds it: TK 24:77, pp. תרמ to תרמא [26966:282 to 283] ("קבעה ווסת הסירוג רק לחומרא ... וכשיטה זו יש להורות הלכה למעשה"; one who knows that his rabbis rule otherwise follows them); 24:78 to 79, pp. תרמא to תרמב [283 to 284], the interval; 24:80, p. תרמב [284], one that becomes a date of every month; 24:81, p. תרמג [285], a first period that is her vest kavua's ("אין היא מצטרפת כלל לקביעת ווסת הסירוג")
  - Who holds otherwise: A vest kavua at three (`THREE_PERIODS_IN_FULL`): as Chassidish. Asked of a rav: KDT 8:16, pp. לב to לג [181658:48 to 49]
- `shulchan-aruch`: As Chassidish (`THREE_PERIODS_IN_FULL`) **(ADR 0152)**
  - Who holds it: SA 189:9 and 189:12, p. ע [147781:93], with Shach 189:22 to 23 and 189:26 (three, by all views)
  - Who holds otherwise: as Chassidish
- `mordechai-eliyahu`: A vest kavua like any other (`THREE_PERIODS_IN_FULL`), as the root **(ADR 0152)**
  - Who holds it: DT p. עח [161506:87]
  - Who holds otherwise: as the root

### `vestos.step-past-the-month`: A date that moves every month, once it comes to the end of the month

- `chassidish`: It goes on into the next month, kept only lechumra beside the vestos of any period: after 29 Sivan 1 Av and then 2 Elul, and going back after 1 Tammuz 29 Tammuz and then 28 Av (`LECHUMRA`) **(ADR 0152)**
  - Who holds it: BB 29:5, pp. שסח to שסט [611015:388 to 389] ("וטוב לחוש לאלו הימים לחומרא (כל זמן שלא נעקרה ג' פעמים)"), with n. יב (the other vestos beside it; Pri Deah leans to it, and he ruled so) and n. יג (one whose own three periods went past it is no more than lechumra)
  - Who holds otherwise: It ends (`ENDS`): the Chazon Ish, in the name of Imrei Avraham, and Sugah Bashoshanim leans to it (BB 29 n. יב); the Chabad cell
- `general-ashkenazi`: As Chassidish (`LECHUMRA`) **(ADR 0152)**
  - Who holds it: SSH 189:7:3, p. שצד [401] ("הוי ספק אם בחדש הבא חוששת לא' או אינו המשך הוסת"), and p. קיג [120]; for practice, Chayei Halevi in his name, YD 189 n. 48, p. קנט [637248:161] ("דלמעשה יש לחוש למ"ש הפרי דעה דיש לחוש לתחילת החודש")
  - Who holds otherwise: as Chassidish
- `chabad`: It ends once she saw on the last day of a month, the 29th or the 30th, or going back on the 1st, and onah beinonis is kept again from that period (`ENDS`) **(ADR 0152)**. So it does when that day passed with no period, and when the next month has no such date, as after 29 Sivan **(inferred)**
  - Who holds it: TK 24:91, p. תרמט [26966:291] ("שנפקע ממנה כליל חשש זה ... הרי שחוששת לעונה בינונית מראייתה האחרונה")
  - Who holds otherwise: It goes on (`LECHUMRA`): Pri Deah and SSH, which he brings there (n. 146)
- `shulchan-aruch`: As Chassidish (`LECHUMRA`) **(ADR 0152)**
  - Who holds it: Badei Hashulchan 189, in אוצר הלכה (Otzar Halacha, on hilchos niddah), p. רסג [602349:316], reads SA 189:7 so ("שמלשון השו"ע שכתב שחוששת כן לעולם משמע כדעת הפרי דעה שהוסת לא נעקר בסוף החודש"); the `mordechai-eliyahu` cell
  - Who holds otherwise: as Chassidish
- `mordechai-eliyahu`: She keeps the 1st, and so on (`LECHUMRA`), as the root. Whether the other vestos are kept beside it he does not say; they are, the stricter side **(ADR 0152)**
  - Who holds it: DTH 7, תשובות ותוספות 15, p. 114 [642878:112] ("עליה לחוש לא' תשרי וכן הלאה")
  - Who holds otherwise: as the root

### `vestos.beside-kavua`: A stray flow beside a vest kavua

- `chassidish`: Its date and haflagah are kept beside the kavua; onah beinonis is not (`STRAY_KEPT`), as the app did before this setting (a test checks it)
  - Who holds it: BB 8:23 to 24, pp. פח to פט [108 to 109] ("צריכה לחוש לראיה זו שלא היתה בזמן קביעתה, בין ליום החודש, ובין להפלגה ... אבל א"צ לחוש לעונה בינונית"), citing Sidrei Taharah 189:2 and SAH 189 s.k. 2 (his n. כד); SA 189:14, p. פ [103] ("ושינתה ליום שלשים זה וזה אסורים"); RME DTH 7:8, p. 102 [100] ("צריכה לחשש גם לוסת הקבוע וגם לשלשת התאריכים. ויש אומרים שאינה צריכה לחשש לעונה בינונית, וכן הלכה")
  - Who holds otherwise: Only the kavua until it is uprooted, as one may read ROY THK 16:11, p. רלז [236] ("בעונת וסתה הקבוע בלבד, ואינו צריך לחשש לתאריכים אחרים כל זמן שלא עקרה קביעות וסתה הקודמת"), a general statement (ADR 0046; the ROY preset keeps both); the Code of Jewish Family Purity, pp. 72 to 74. Onah beinonis too once the kavua day passes with no flow: the Chavas Daas, biurim 189:2 (BB 8 n. כד*, referring to n. כב); Sugah Bashoshanim 5:24 (BB 8 n. כב); BB 8:17 brings it as "ויש מחמירין"
- `general-ashkenazi`: Its date and haflagah are kept beside the kavua, and onah beinonis too: from a flow off the kavua, and where the kavua's next onah is before day 30 and passes with no sighting (`STRAY_AND_BEINONIS_KEPT`)
  - Who holds it: SSH 189:14:1, p. שצז [404] ("שניהם אסורים"), of the date and the haflagah; onah beinonis from a flow off it: 184:2:11, p. שפ [387] ("וביום הוסת לפי הראי' האחרונה, ובעונה בינונית"); once it passed: 189:1:3, p. שצג [400] ("אבל אם וסתה הקבוע קצר מל' יום כשלא ראתה בזמן וסתה יש לחוש לעו"ב, [ונכון לחוש ככל עו"ב גם לל"א ומעל"ע ועונת או"ז]"), and 189:15:3, p. שצז [404]. When a fixed interval's flow is three whole intervals late, 189:15:4 drops that interval until she sees on it again, which the app does not do
  - Who holds otherwise: Onah beinonis is not kept (`STRAY_KEPT`): as Chassidish
- `chabad`: Its date and haflagah are kept beside the kavua; onah beinonis is not (`STRAY_KEPT`)
  - Who holds it: KDT 8:11, pp. ל to לא [181658:46 to 47] ("ולוסתה החדש שאינו קבוע (ליום החודש ולהפלגה, אבל לא לעונה בינונית)"); SAH 189 s.k. 2, p. קכז [27194:131] ("ואינה צריכה לחוש לעונה בינונית אפילו שינתה וסתה פעם ושתים")
  - Who holds otherwise: Only the kavua: as one may read ROY THK 16:11. Onah beinonis too once the kavua day passes with no flow: Chavas Daas, biurim 189:2
- `mordechai-willig`: Its date and haflagah are kept beside the kavua; onah beinonis is not (`STRAY_KEPT`). He does not speak of a flow off the kavua itself **(inferred)**
  - Who holds it: AM p. קכט [128] ("ואשה שיש לה וסת א"צ לחוש לעו"ב"), and she has it until three changes (there: "כל ששינתה ג"פ נעקר וסת קבוע"). Her date and haflagah: the Mishnah he brings on p. קכ [119] ("זה וזה אסורין")
  - Who holds otherwise: Onah beinonis too: the root (SSH 184:2:11 and 189:1:3)
- `shulchan-aruch`: Kept: its date and haflagah, besides the kavua (`STRAY_KEPT`)
  - Who holds it: SA 189:14, p. פ [103] ("היתה רגילה לראות יום עשרים ... ושינתה ליום שלשים זה וזה אסורים"; the words left out are the Rema's gloss "ויש לה בזה וסת קבוע"); RME DT p. סה [74] ("צריכה לחשוש גם לוסת הקבוע, וגם לג' התאריכים הנ"ל"), DTH 7:8 ("צריכה לחשש גם לוסת הקבוע וגם לשלשת התאריכים")
  - Who holds otherwise: Only the kavua: as one may read ROY THK 16:11, a general statement (ADR 0046; the ROY preset keeps both); the Code of Jewish Family Purity, pp. 72 to 74
- `ovadia-yosef`: Kept: its date and haflagah, besides the kavua; not its onah beinonis (`STRAY_KEPT`), as the root **(owner's decision, ADR 0046)**
  - Who holds it: SA 189:14 ("היתה רגילה לראות ביום עשרים ושינתה ליום שלשים זה וזה אסורים"), which TH 1, 2:6 note, p. פה [135], quotes, inferring that she keeps day 30 "מפני ששינתה וראתה ביום שלשים"; TH 1, 2:8 note, p. צא [141], quotes Sidrei Taharah that she keeps the stray sighting but not its onah beinonis, as this value does; YT 189 note, p. רטו [219]: "שאז חוששת לזה ולזה"; RME DTH 7:8
  - Who holds otherwise: Only the kavua: THK 16:11, p. רלז [236] ("צריך בעלה לפרש ממנה בעונת וסתה הקבוע בלבד, ואינו צריך לחשש לתאריכים אחרים כל זמן שלא עקרה קביעות וסתה הקודמת"), a general statement that does not name a stray flow; 16:10: once it is uprooted she keeps the three dates. Onah beinonis for the stray flow too: YT 189 note, p. ריא [215], drawing on a Rishon rather than quoting SA 189:14: "אשה שיש לה וסת קבוע ושינתה ראייתה פעם אחת ליום אחר, צריכה לחוש ליום וסתה הקבוע ולכל החששות של היום ששינתה לראות בו (הפלגה, חודש, בינונית)"
- `mordechai-eliyahu`: Kept for its date and haflagah; only onah beinonis is not kept (`STRAY_KEPT`)
  - Who holds it: DT p. סה [74] ("אם לא נעקר וסתה בג' פעמים, רק שפעם אחת ראתה שלא בזמן הוסת הקבוע, צריכה לחשוש גם לוסת הקבוע, וגם לג' התאריכים הנ"ל. וי"א שאינה צריכה לחשוש לעונה בינונית וכן הלכה"); DTH 7:8, p. 102 [100] ("צריכה לחשש גם לוסת הקבוע וגם לשלשת התאריכים. ויש אומרים שאינה צריכה לחשש לעונה בינונית, וכן הלכה"); SA 189:14
  - Who holds otherwise: Only the kavua: as one may read ROY THK 16:11, a general statement (ADR 0046; the ROY preset keeps both). For an extra flow in a cycle in which she also saw on the kavua: KDH 155:4, p. תקצח [620], the Kitzur's text with no note of his ("אבל אם לא שנתה וסתה, אלא שארע לה גם ראיה אחת שלא בשעת וסתה, אז אינה צריכה לחש לראיה הזאת"); for a flow that took the kavua's place it agrees ("צריכה היא לחש גם לראיה הזאת")

### Note: `chabad`

KDT 8:11, p. לא [181658:47], sends a woman who has set a vest kavua to a rav ("במקרה שקבעה וסת, תשאל רב מורה הוראה");
it does not speak of what uproots one, which is three misses, each with a bedikah (TK 24:62 to 63). The rarer kinds are set
with a rav (KDT 8:16).

### Note: `ovadia-yosef`

A vest kavua is uprooted by three misses (THK 16:8, p. רלו [235]; TH 1, 3:1, p. קלד [184]) only if she checked at
its time ("אבל אם לא בדקה עצמה ... לא עקרה", THK 16:9, p. רלז [236]); a vest that is not kavua by one miss (TH 1,
3:1, p. קלד [184]; YT 189:2, p. ריג [217]); with a kavua that is not uprooted there is no onah beinonis (TH 1, 2:6
note, p. פה [135]; THK 16:11, p. רלז [236]; YT 189:2, p. ריג [217]).

### Note: `mordechai-eliyahu`

Uprooting a vest kavua needs a bedikah at its time (DT p. ע [79]: "אבל אם לא בדקה, אפילו שלא ראתה, לא נעקר
וסתה"); a vest that is not kavua is uprooted without one if she felt nothing (same page); but if she did not check on
that day she may not have relations after onah beinonis until she checks, and better not after the date and the
haflagah either (same page: "ועדיף שגם אחר יום החודש ויום ההפלגה לא תשמש עד שתבדוק"; KDH 155 n. י, p. תקצט [621],
where the date and haflagah are "יש מחמירים"). If on the vest's day she felt the sensations that forbid her, a bedikah
that finds nothing does not uproot it, even three times (same page: "אף אם לא מצאה כלום - אסורה לבעלה ולא יעקר וסתה
בכך. ואפילו אם דבר זה יחזור על עצמו ג' פעמים"). ROY holds the same.

## Pregnancy, birth, stains

### `vestos.months-after-a-birth`: The 24 months after a birth, where they hold a leap month

- `chassidish`: The leap month is one of the 24, counted from the birth's Hebrew date (`LEAP_MONTH_COUNTED`)
  - Who holds it: NG Niddah 109:6, p. תתקסד [52834:420] ("וכן נקטינן"); BB 22 n. י, pp. רפד to רפה [304 to 305], from the Kreisi uPleisi; SA 189:33 ("עשרים וארבעה חודש")
  - Who holds otherwise: A leap month is added to them: Shach 184:18, as in the General Ashkenazi cell
- `general-ashkenazi`: Two full years from the birth's Hebrew date, so 25 months where one of them is a leap month (`LEAP_MONTH_ADDED`) **(ADR 0150)**
  - Who holds it: SSH pp. לא to לב [38 to 39] ("אלא שתי שנים מלאות, ועם חדש העיבור הו"ל כ"ה חדש"), from Shach 184:18; he ends with the Chasam Sofer's proof for the Shach
  - Who holds otherwise: The leap month is one of the 24 (`LEAP_MONTH_COUNTED`): the Kreisi uPleisi, whom he brings there beside the Shach; as Chassidish. SSH 189:33:5, p. תא [408], says only "כל כ"ד חדש מהלידה"
- `chabad`: As Chassidish (`LEAP_MONTH_COUNTED`)
  - Who holds it: SAH 184 s.k. 24, pp. לט to מ [27194:43 to 44] ("ולכולי עלמא חדש העבור עולה למנין כ"ד חדש")
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish (`LEAP_MONTH_COUNTED`)
  - Who holds it: Toras Hataharah p. כב [607124:36]; Heichalei Deah p. סא [625518:81]; Derech Bas Ami p. נב [50957:68]; Avnei Shoham p. נג [608248:96]; Minchas Shaul p. תו [629877:439]
  - Who holds otherwise: as Chassidish

### Fixed in code: Months counted from a 30th

- `chassidish`: The months after a birth, and the three months of a pregnancy, are counted month by month, so from a 30th they end on the 29th once a month of 29 days came between, even where the last month has a 30th; the same for Chabad **(kept as it was, ADR 0105)**
  - Who holds it: No sefer found on a count from a 30th. After a birth, ending sooner cuts both ways: an older vest returns sooner, but a sighting on that day can already set a full vest kavua, which drops onah beinonis. In a pregnancy it is the lenient side, as vestos stop sooner
  - Who holds otherwise: Whether they end on the 30th where the last month has one: no sefer found on it
- `general-ashkenazi`: Two full years after a birth end on the same Hebrew date, on the 30th where that month has one **(ADR 0150)**; a pregnancy is counted in days, not months (`vestos.in-pregnancy`)
  - Who holds it: as `vestos.months-after-a-birth`: "שתי שנים מלאות"
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish **(ADR 0105; not searched in the Chabad sefarim)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: The months after a birth as Chassidish **(ADR 0105)**; a pregnancy is counted in days, not months (`vestos.in-pregnancy`)
  - Who holds it: No sefer found on a count from a 30th
  - Who holds otherwise: as Chassidish

### `vestos.after-a-miscarriage`: A vest kavua after a miscarriage

- `chassidish`: A vest kavua of a date or a weekday from before it is kept right away, any other from the next period; after day 40 of the pregnancy it is like a birth, and vestos stop for 24 months (`LIKE_A_BIRTH_AFTER_40_DAYS`) **(ADR 0150)**. The days are counted from the mikvah night of her last period before it, that night's day as day 1. With none entered they are not known, and it is not like a birth **(cautious default)**
  - Who holds it: NG Niddah 112:5, p. תתקפב [52834:438] ("המפלת דינה כמינקת לענין דיני ווסתות כל כ"ד חודש. וה"מ שהפילה אחר ארבעים יום, אבל הפילה קודם מ' יום אין דינה כמינקת"), from the Sidrei Taharah, the Kreisi uPleisi and others (n. ה); "מחשבין מליל טבילה האחרונה": 112:3, p. תתקפא [437], where she had a regular vest: its n. ג ("וכן נתפשט ההוראה"); by days, not by hours: there, 112:4 with n. ד, who leaves it in doubt and leans to days. Within the 24 months after a birth, those months go on even after a miscarriage before day 40: 112:6
  - Who holds otherwise: Never like a birth: as General Ashkenazi
- `general-ashkenazi`: A vest kavua of a date or a weekday from before it is kept right away, any other from the next period, however long the pregnancy was (`KAVUA_AT_ONCE`) **(ADR 0150)**
  - Who holds it: SSH p. לא [38] ("וכ"ש דאין להקל במפלת שממהרת לראות", after a birth today being kept lechumra); that a haflagah has nothing to be counted from before the next period: there, on a pregnancy
  - Who holds otherwise: Like a birth after day 40: as Chassidish
- `chabad`: As Chassidish (`LIKE_A_BIRTH_AFTER_40_DAYS`) **(ADR 0150)**
  - Who holds it: TK 24:101, p. תרנז [26966:299] ("המפלת נפל נחשבת גם כן ל"מינקת" ... דווקא כאשר הפילה אחרי היום ה-40 להריון, ואת תחילת ההריון מחשבים מליל טבילתה לווסתה"); n. 162: the mikvah of her period, not of a stain ("דוקא לטבילת ווסתה, ולא לכתם וכיו"ב")
  - Who holds otherwise: as Chassidish. By hours, not days: a doubt TK n. 162 leaves open
- `shulchan-aruch`: As General Ashkenazi (`KAVUA_AT_ONCE`) **(ADR 0150)**
  - Who holds it: Heichalei Deah pp. ס to סא [625518:80 to 81], notes to 184:7, n. ב: by the letter of the law she is like after a birth, but today only a woman who nurses in practice is, "וא"כ מעתה ק"ו דהמפלת חוששת כן". A haflagah has nothing to be counted from before the next sighting: DTH 7:93, p. 130 [128], said of a birth
  - Who holds otherwise: Like a nursing woman for 24 months: Kreisi uPleisi, Sidrei Taharah, Chavas Daas (PT 189:30)

### `vestos.in-pregnancy`: Pregnancy

- `chassidish`: Vestos stop from three months, also today (`AT_THREE_MONTHS`)
  - Who holds it: BB 22:3 with s.k. ב to ד and ו, pp. רפא to רפג [301 to 303] (three months counted from the last mikvah night, "ומונין ג' חדשים מליל טבילתה האחרונה", once the pregnancy is known; "לא נשתנה ההלכה בשביל זה"); SA 189:33 (three months) and 189:34 ("משהוכר עוברה ... אינה חוששת לוסתה הראשון"), pp. צו to צח; SA 184:7 (both as BB 22 s.k. ו cites them); R. Meir Amsel (המאור 237); Shiurei Shevet Halevi; Chut Shani
  - Who holds otherwise: Once the pregnancy is clear: Igros Moshe YD 3:52 (with a bedikah lechatchilah) and 3:56:4. But YD 4:17:1: "in practice one should not be lenient", with a bedikah
- `general-ashkenazi`: Vestos stop after ninety days from the last mikvah night (`AFTER_90_DAYS`)
  - Who holds it: SSH 189:33:1, p. תא [408] ("לאחר ג' חדשים מלאים לעיבורה - שהוא צ' יום מליל טבילה האחרון שקודם העיבור"); 184:7:1, p. שפב [389]; p. ל [37] ("דבעינן חדשים מלאים שהם צ' יום")
  - Who holds otherwise: Three Hebrew months, most often a day or two less (`AT_THREE_MONTHS`): as Chassidish
- `chabad`: From three months (`AT_THREE_MONTHS`), counted in Hebrew months, not ninety days
  - Who holds it: KDT 11:1, p. לז [181658:53] ("מעוברת שעברו עליה ג' חדשים והוכר עוברה": a vest kavua does not apply); Hendel p. 185 [85199:181] ("אחרי שלושת החודשים הראשונים - נחשבת ל'מסולקת-דמים'"); SA 189:33 to 34. How the three months are counted is open: TK n. 152, p. תרנב [26966:294], brings the Tzemach Tzedek (Shu"t EH 316:11), ninety days, and the Tosfos Yom Tov and the Gra, months, without deciding; the app counts three Hebrew months from the last mikvah
  - Who holds otherwise: Once the pregnancy is clear: Igros Moshe YD 3:52. A pregnant woman sets a vest: Bach 189:44
- `shulchan-aruch`: After three full months, ninety days from the last mikvah night (`AFTER_90_DAYS`)
  - Who holds it: SA 189:33, p. צו [119] ("מעוברת לאחר שלשה חדשים לעיבורה ... אינה קובעת וסת"); 189:34, p. צו [119] ("מעוברת משהוכר עוברה ... אינה חוששת לוסתה הראשון אפילו היה לה וסת קבוע") and 184:7, p. יב [35] ("משהוכר עוברה"), which Shach 184:17 and Taz 184:10 measure by 189:33; BY 189, p. עט [149282:114] ("וכמה הכרת העובר שלשה חדשים ומשמע דשלשה חדשים שלמים קאמר"); Derech Bas Ami p. נב [50957:68] ("דהיינו תשעים יום"), p. רצד [310] ("לאחר ג' חדשים שלמים מליל טבילתה"), p. רצו [312] ("צ' יום מליל טבילתה האחרון") and, with a vest kavua, p. רצט [315]
  - Who holds otherwise: Three Hebrew months, most often a day or two less (`AT_THREE_MONTHS`): as Chassidish. Once the pregnancy is clear: Igros Moshe YD 3:52. A pregnant woman sets a vest: the Ramban (Tur 189, p. פא [149282:116], "שקובעת בהן וסת"), as Machatzis Hashekel reads him (on Shach 189:73, p. צז [120]: "בימי עיבורה ומניקתה"); Bach 189:44, p. עט [149282:114] ("ונראה דהכי נקטינן לחומרא")
- `ovadia-yosef`: After three full months, ninety days from the last mikvah night (`AFTER_90_DAYS`); before that "ראוי להחמיר" even when the pregnancy is known
  - Who holds it: YT 184:10, pp. ק to קא [104 to 105] ("ובג' חודשים הראשונים אף שבזמן הזה תיכף שנכנסת להריון היא מסולקת דמים, ראוי להחמיר בדבר"); TH 1, 2:7, p. פו [136], and note ז, pp. פו to צא [136 to 141] ("וכן ראוי להחמיר", p. צא [141]), and p. פז [137], from Shevet Halevi ("ושיש לחשוב שלשה חדשים מליל טבילה עד לסוף שלשה חדשים ... וכן עיקר"); THK 2:10, p. לא [30] ("ראוי להחמיר"; it glosses the three months "(תשעים יום)")
  - Who holds otherwise: Three Hebrew months, most often a day or two less (`AT_THREE_MONTHS`): as Chassidish. Once the pregnancy is clear: Igros Moshe YD 3:52 (quoted in TH 1, 2:7 note ז, p. פח [138]); TH 1 p. צא [141] ("הדר הוא לכל חסידיו, והעלה להחמיר") and YT 184 note י, p. קא [105] ("חזר בו ... והעלה להחמיר") report that he later retracted
- `mordechai-eliyahu`: After three full months from conception, ninety days from the last mikvah night (`AFTER_90_DAYS`); so too for a woman with a vest kavua, of whom others write it
  - Who holds it: DT p. פג [92] ("אחר ג' חודשים מלאים מתחילת העבור. (ויש חולקים ולא נוהגים להקל כמותם"); DT p. פד [93], in the paragraph for a woman without a vest kavua, bounds the three months "(כל זאת עד 90 יום מליל טבילתה – עבורה)"; with one, R. David Taharani, Divrei David 1, YD 29, p. קמג [50065:155] ("עד שיעברו תשעים יום מליל טבילתה"), and Derech Bas Ami p. רצט [50957:315]; DTH 7:82, p. 127 [125] counts them from the night of her last sighting ("(היינו מליל ראיתה האחרונה)", again in 7:83 to 7:85); KDH 155:12 n. טו, p. תרא [623]; SA 189:33. In a pregnancy known from a positive test, no onah before is kept for the dates she still keeps: DTH 7:85 Q&A לב, p. 128 [126] ("ת: לא ... יש להקל כדעת השו"ע, לפרוש רק באותה עונה, ודלא כאור זרוע"; posthumous edition only). Within the three months a vest kavua by date is kept, one by haflagah only until the first interval passes without a sighting; after them a sighting is kept for its date and haflagah only ("ונוהגים להקל" on onah beinonis) and sets no new vest kavua while she is pregnant (DT pp. פג to פד [92 to 93]; DTH 7:83 to 7:84, p. 127 [125]). Not modelled as such: the app keeps every vest as usual until the ninety days are over, then pauses vestos
  - Who holds otherwise: Three Hebrew months, most often a day or two less (`AT_THREE_MONTHS`): as Chassidish. Once the pregnancy is clear: Igros Moshe YD 3:52

### `vestos.kavua-missed-in-pregnancy`: A vest kavua missed early in a pregnancy

- `chassidish`: A date that passes with no period before vestos stop counts toward uprooting the vest kavua, as at any other time (`COUNTS`). One of an interval passes at most once in a pregnancy, so a pregnancy does not uproot it by itself
  - Who holds it: BB 22:8 n. יח, pp. רפו to רפז [306 to 307] ("ואע"פ שאנו רואים דהנשים פוסקות מלראות תיכף בתחלת ימי עיבורן וידענו דהסיבה שלא ראתה הוא מחמת העיבור מ"מ נחשב לעקירת הוסת"; "ופשוט דרק וסת החודש קבוע יכול לעקר בג' חדשים הראשונים")
  - Who holds otherwise: It does not count (`DOES_NOT_COUNT`): as General Ashkenazi
- `general-ashkenazi`: It does not count (`DOES_NOT_COUNT`), lechumra, of a date and of an interval alike. She keeps the onah all the same. One that passed with no bedikah still leaves the vest in doubt, as `vestos.kavua-uprooting` has it, and starts the count again **(inferred)**. An interval is counted again from her first period after the pregnancy, or after the months of nursing where those hold it back, in every minhag, also where three of its intervals had already passed before it: Avnei Shoham p. רפג [608248:326] ("ולאחר שתראה פ"א לאחר ימי עיבור והנקה, חוזרת וחוששת לו עד שיעקר בג"פ")
  - Who holds it: SSH 189:33, pp. קנא to קנב [158 to 159] ("לענין עקירת וסת שקודם העיבור יש להחמיר דאע"פ שלא ראתה בג' חדשים ראשונים - אינו עקירה ... כיון דהרגילות שאין רואים דם בג' חדשים - יש לחוש נמי לחומרא שאינו עקירה"); Chut Shani 189:33, p. קלו [194103:143] ("שאם לא ראתה באותם הג' חדשים פשיטא דאינה עוקרת וסתה"), and p. תיח [425]; Mishmeres Hataharah (R. M. M. Karp) 189, p. רנ [168362:502] ("ואף בג' חודשים הראשונים כשאינה רואה לא נעקר וסתה"); Pischei Teshuvos 189, p. ריג [85824:238] ("לא נעקר וסתה שהיה לה קודם וצריכה לחשוש לאחר הלידה")
  - Who holds otherwise: It counts (`COUNTS`): BB, as Chassidish; TK, as Chabad
- `chabad`: As Chassidish (`COUNTS`)
  - Who holds it: TK 24:97, p. תרנג [26966:295] ("ומכיון שחוששת להם, הרי כאשר אינה רואה בהם נחשב הדבר לעקירה לווסת זה")
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: It does not count (`DOES_NOT_COUNT`). He does not speak of a pregnancy, but months with no period at all do not uproot a vest kavua of a date by him, only periods on other days do **(inferred)**
  - Who holds it: AM p. קכז [126], from the Raavad and the Ramban ("דרק בהפסיקה ולא ראתה יום אחר כלל לא נעקר וסת החודש הקבוע. אבל אם שינתה לג' ראיות שונות נעקר הוסת הא'"), and p. קכו [125], from Rashi ("דאין עקירה ג"פ, וממילא נשאר הוסת הקבוע דכ' לחדש")
  - Who holds otherwise: as General Ashkenazi
- `shulchan-aruch`: As General Ashkenazi (`DOES_NOT_COUNT`)
  - Who holds it: Toras Hataharah p. כב [607124:36] ("דאע"פ שלא ראתה ג' חדשים בזמן עיבורה לא חשיב כעקירת וסת, ואחר הלידה היא צריכה לחוש לו"). SA 189:34, p. צח [121], has her vest from before the pregnancy return, and does not speak of what passed in its first months
  - Who holds otherwise: as General Ashkenazi
- `ovadia-yosef`: It does not count (`DOES_NOT_COUNT`), of a date and of all three days of an interval alike
  - Who holds it: Sephardi poskim: Avnei Shoham p. רפג [608248:326] ("מ"מ אין להקל ולומר שעקרתו במה שלא ראתה בו ג"פ") and p. רפד [327] ("האידנא גם לשיטתו לא נעקר בכך"), of the Beis Yosef's own shita, by which YT rules (`vestos.kavua-with-no-period`); Yosef Tohar 2, p. רמט [675513:267] ("יש להחמיר שאינו נעקר הוסת בכך"); Mikveh Yisrael 14:1, p. קטז [644059:123] ("לא חשוב כעקירת וסת, ואחר הלידה צריכה לחוש לו"); Pischei Taharah (R. Y. Amsalem) p. ריט [642562:242] ("אין זה עקירה לוסת שלה"). TH and THK do not speak of it. YT, Michtevei Halacha 28, pp. תשיח to תשיט [722 to 723], says in passing that a vest kavua stands since only three times uproot it ("מאחר שאינה עוקרתו אלא בשלוש פעמים"), not what three in a pregnancy do
  - Who holds otherwise: as General Ashkenazi
- `mordechai-eliyahu`: It does not count (`DOES_NOT_COUNT`) **(inferred)**
  - Who holds it: DT p. פג [92] has her keep a vest of the 1st on three dates in the pregnancy ("צריכה לחשוש לא' חשון, לא' כסלו ולא' טבת בלבד"), and p. פה [94] has it return after the months of nursing ("חוזרות הנשים לחשוש לוסתן הראשון") and tells her to write it down for then ("תרשום את ראיותיה (בתחילת עיבורה) כדי שתזכרם בסוף ימי הנקתה"): so three that passed did not uproot it
  - Who holds otherwise: as General Ashkenazi

### `vestos.beinonis-in-early-pregnancy`: Onah beinonis in early pregnancy when no period comes

- `chassidish`: Onah beinonis only (days 30 and 31) from the last flow; not days 59 and 88 (`DAY_30`)
  - Who holds it: BB 22:1, p. רפ [300] ("וכן אינה צריכה לחוש (משום עו"ב) להפלגת יום נ"ט, ולהפלגת יום פ"ח (מראיה אחרונה שראתה)"); BB 8:16 and s.k. כא, p. פה [105] (the Shach against the Levush, "וכן נתפשט ההוראה")
  - Who holds otherwise: The Levush 189:13, as some read him (brought in Shach 189 s.k. 30, who rejects it: "ואין זה נכון כלל"; BB 8 s.k. כא): onah beinonis again on days 59 and 88, in BB's count. R. M. A. Freund rules this way for the first three months, as given in the notes to his haskamah (BB haskamah note ט, to 22 s.k. א): "בתחילת העיבור בג"ח הראשונים, צריכה לחוש לעו"ב ... חוששת לדעת הלבוש". Both keep days 59 and 88 in BB's count, which the `DAYS_60_AND_90` option does not exactly match. Days 60 and 90 too, until ninety days from the mikvah night: RME DT p. פד ("ממשיכה לחשוש לעונה בינונית בלבד עוד פעמיים דהיינו ביום הששים וביום התשעים"); DTH 7:85 softens it to "וטוב"
- `general-ashkenazi`: Onah beinonis only (days 30 and 31) from the last flow (`DAY_30`)
  - Who holds it: SSH 184:7:2, p. שפב [389] ("אבל אחר שעבר זמן וסת ההפלגה ועו"ב ... ולא ראתה בו, אינה חוששת")
  - Who holds otherwise: as Chassidish
- `chabad`: Day 30 only (`DAY_30`) **(inferred)**
  - Who holds it: Not named in the Chabad sefarim (searched "ששים", "תשעים", "לבוש"). TK 24:96 to 97, pp. תרנב to תרנג [26966:294 to 295]: in the first three months she is as any woman; Mivtza: "The Onah Beinonis is NEVER carried over" (website); SA 189:1 with Shach 189:30 against the Levush
  - Who holds otherwise: Days 60 and 90 too, until ninety days from the mikvah night: RME DT p. פד; the Levush 189:13, as some read him; R. M. A. Freund (BB haskamah note ט)
- `mordechai-willig`: Day 30 only (`DAY_30`), from the last flow
  - Who holds it: He requires onah beinonis once, with a bedikah, and not again on days 60 and 90: (website), shiur 61. Not found in AM
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: Day 30 only (`DAY_30`)
  - Who holds it: SA 189:1, p. סד [87] ("חוששת ליום שלשים לראייתה": day 30 from her last sighting, for every woman without a vest kavua; the exemption of 189:33 starts only after three months); nothing on day 60 or 90 in SA 189 or 184, or in the BY on the pregnant woman (Tur 189, p. עט [149282:114]) (OCR search)
  - Who holds otherwise: Days 60 and 90 too, until ninety days from the mikvah night: RME DT p. פד ("ממשיכה"); DTH 7:85 ("וטוב")
- `ovadia-yosef`: As the root (`DAY_30`): day 30 only
  - Who holds it: Not mentioned; the root
  - Who holds otherwise: Days 60 and 90: RME DT p. פד [93]
- `mordechai-eliyahu`: Days 60 and 90 too (`DAYS_60_AND_90`)
  - Who holds it: DT p. פד [93] ("ואם לא ראתה בהם ממשיכה לחשוש לעונה בינונית בלבד עוד פעמיים דהיינו ביום הששים וביום התשעים"), for a woman without a vest kavua (under "בעלת וסת שאינו קבוע")
  - Who holds otherwise: DTH 7:85, p. 128 [126] softens it to "וטוב". DTH 7:85, unnumbered Q&A after לב, p. 128 [126]: the count starts again at 1 on day 30 and the second date is the new day 30 ("ביום כ"ד באייר מתחילים שוב לספור 1, ביום כ"ה באייר 2, וכך עד היום ה-30 השניים, ביום ה-30 לקבוע את התאריך השני לפרישה"), that is day 59 counting the sighting as day 1, where the engine keeps day 60; the answer speaks of the second date only, and the same count would give day 88 for the third (posthumous edition only). Day 30 only: SA root

### `vestos.kavua-after-birth`: After a birth

- `chassidish`: No vest kavua within 24 months; a sighting then counts as an irregular period (`EXEMPT_24_MONTHS`); a pattern of such sightings is still kept lechumra by `vestos.kavua-within-24-months`
  - Who holds it: SA 189:33 to 34; BB 22:4 and 22:6, pp. רפד to רפה [304 to 305] ("אינה קובעת בהם וסת, ולכן אע"פ שראתה ג"פ לאותו יום החודש או להפלגה נעקר בפ"א"), nursing or not ("אע"פ שאינה מינקת את בנה"). If the old vest kavua was not uprooted in the first three months of the pregnancy, it returns when she sees after the 24 months (BB 22:8 and s.k. יח to יט, pp. רפו to רפז [306 to 307]; SA 189:34). BB 22:6 adds that a vest she does set in these months is kavua for leniency, so she need not keep the date or onah beinonis beside it ("הרי זה וסת קבוע לקולא והיינו שא"צ לחוש עוד ליום החודש או לעו"ב", p. רפה [305]; s.k. יב*: Sidrei Taharah 189 s.k. 36, Sugah Bashoshanim 10:1). The app does not apply this leniency and keeps them
  - Who holds otherwise: Igros Moshe YD 3:52: today a woman within 24 months sets a vest (simply when not nursing, "it stands to reason" when nursing); until her first sighting after the birth she has no concern, then she keeps onah beinonis, and a haflagah kavua from before the pregnancy is "fit to be concerned for". Kavua for stringency, not leniency, needing three uprootings, since today most women's periods return within 24 months, especially when not nursing: "יש מורין ... ראוי להחמיר", said in the name of the Chazon Ish (BB 22 s.k. יב, p. רפה [305]). No onah beinonis for a sighting in these months: Sidrei Taharah 189 s.k. 36 (against Chavas Daas and SAH 189 s.k. 114; BB 22 s.k. ח, p. רפד [304]). Day 31 not kept: "ויש מקילין ביום ל"א" (BB 22:4 and s.k. ט)
- `general-ashkenazi`: No full vest kavua within 24 months; a sighting then counts as an irregular period (`EXEMPT_24_MONTHS`)
  - Who holds it: SSH 189:33:5, p. תא [408] ("אך אינה קובעת לקולא, ואינה עוקרת וסת הקודם כל כ"ד חדש מהלידה"), nursing or not; 189:34:3 (there)
  - Who holds otherwise: as Chassidish
- `chabad`: No vest kavua for 24 months, even if the child died or was weaned; a sighting then is kept once, like a vest that is not kavua (`EXEMPT_24_MONTHS`), counted in Hebrew months
  - Who holds it: KDT 11:1 to 3, p. לז [181658:53] ("ומניקה כל כ"ד חודש", even if the child died or was weaned; a sighting then is kept once for its date, haflagah and onah beinonis; afterwards her vest from before returns); Hendel p. 185 [85199:181]; TK 24:99, pp. תרנד to תרנה [26966:296 to 297] (24 months from the birth, "ואין זה משנה האם מניקה אכן בפועל או שכלל אינה מניקה"); SA 189:33
  - Who holds otherwise: Only while nursing in practice: ROY TH 2:8. A kavua can be set, valid within the 24 months: RME DT p. פה. Vestos resume: Igros Moshe YD 3:52
- `shulchan-aruch`: No vest kavua for 24 months, even if the child died or was weaned; a sighting then is kept as an irregular period (`EXEMPT_24_MONTHS`)
  - Who holds it: SA 189:33, p. צו [119] ("ומניקה כל עשרים וארבעה חודש אחר לידת הולד אינה קובעת וסת אפילו מת הולד או גמלתו ... ומכל מקום חוששת לראיה שתראה כדרך שחוששת לוסת שאינו קבוע"); 189:34, pp. צו-צח [119, 121]; 184:7, p. יב [35] ("שהם כ"ד חדשים משנולד הולד")
  - Who holds otherwise: Only while nursing in practice: ROY TH 2:8. A kavua can be set, valid within the 24 months: RME DT p. פה. Vestos resume: Igros Moshe YD 3:52. A nursing woman sets a vest kavua today: Bach 189:44 (מד), p. עט [149282:114] ("ונראה דהכי נקטינן לחומרא"), with the Ramban (Tur 189, p. פא [149282:116]: "והרמב"ן כתב שקובעת בהן וסת"); answered by Shach 189:73, p. צו [119] ("הוי ליה הרמב"ן יחיד לגבייהו"). A pattern set while nursing counts only to be lenient: she keeps that pattern alone ("אבל להקל אמרינן דקבעה וסת ואינה צריכה לחוש אלא כפי מה שקבעה"), and her sighting brings no onah beinonis, only its date or haflagah once ("אין צריכה לחוש לעונה בינונית של אותה ראיה"): Sidrei Taharah in PT 189:30-31, p. צז [120]. She does not keep a sighting in those months at all: the Rashba in Tur 189, p. פ [149282:115] ("כך אינה חוששת לראייה שתראה באותם הזמנים וראייתה קלה מוסת שאינו קבוע")
- `ovadia-yosef`: While she is nursing in practice, no vest kavua, and a sighting is kept like a vest that is not kavua, with onah beinonis "ראוי"; once she stops nursing, ordinary vestos, even within 24 months, from a "stopped nursing" entry (`WHILE_NURSING`) **(owner's decision 3; inferred for a woman who does not nurse)**
  - Who holds it: TH 1, 2:8, p. צא [141] ("שמניקה בפועל"; "אולם בזמנינו נשתנו הטבעים ... ולכן יש לחוש לוסתה"), and note ח, pp. צא to צב [141 to 142] ("ראוי להחמיר לעונה בינונית של יום שלשים בלבד ... המיקל לגמרי בזה, יש לו על מה שיסמוך"; R. Moshe Feinstein: "שאלו שאינן מניקות בפועל כמעט שכולן רואות"); YT 189:5, p. רטז [220] ("ואף על פי שאינה קובעת וסת, מ"מ אם ראתה דם חוששים לאותה ראיה ... וכן ראוי לחוש ולהחמיר גם בעונה בינונית, ובזה המיקל יש לו על מה לסמוך"); THK 2:11, p. לב [31] ("ולכן יש לחש לוסתה כשמפסיקה להניק"; a nursing woman who sees "חוששת לראיתה כאשה שאין לה וסת קבוע, שנתבאר דינה לעיל סעיף ג"). THK 2:11 sends her to seif ג, where onah beinonis is "צריך" (THK 2:3, p. כז [26]); the "ראוי" is TH 1, 2:8 note ח, p. צב [142], and YT 189:5
  - Who holds otherwise: 24 months whatever she does: SA 189:33; BB 22. A kavua can be set, valid within the 24 months: RME DT p. פה [94]. Her vest is kept from her first sighting after the birth, even while she still nurses: YT 184:12, p. קב [106] ("ופעמים רבות אף קודם שפסקה מלהניק. ולכן מרגע שחוזרת לראות לאחר הלידה, יש לחוש לוסתה"); its own note יב words it as TH, from when she stops nursing
- `mordechai-eliyahu`: "Nursing" for 24 months, even if she does not nurse; a sighting is kept for its date (after one) and haflagah (after two), not onah beinonis, which "טוב לחוש"; a vest kavua set then counts only within the 24 months, after which her vest from before the pregnancy returns: a date vest is kept on its first date and stays kavua only if she sees then, and a weekday vest the same **(inferred)**, a haflagah vest only after one sighting, and it stays kavua only if the next comes on its day ("ואם לא יגיע, דינה כבעלת וסת שאינו קבוע"), a first date that falls in a new pregnancy is not the deciding one, but the next is **(inferred)**, a vest haguf once the sign comes, and a vest that was not kavua not at all (DT p. פה [94]: "אינה צריכה אחר 24 חודש לחשוש לתאריכים הישנים"; DTH 7:91 to 7:92, p. 129 [127]) (`KAVUA_WITHIN_24_MONTHS`)
  - Who holds it: DT pp. פד to פה [93 to 94] ("'מניקה' נחשבת לענין זה 24 חודשים אחרי הלידה, אף אם אשה זו אינה מניקה 24 חודש"; "אשה שקבעה וסת בימי הנקתה, צריכה לחשוש בתוך 24 חודש אלה רק לוסת שקבעה. ואין דין וסת זה כוסת לכל דבר"); DTH 7:89 to 7:92, p. 129 [127]; the same after a Caesarean birth: DTH 7:89 Q&A לג, p. 129 [127] ("ת: הוא הדין"; posthumous edition only); KDH 155:12 n. טו, p. תרא [623] (24 months even if she does not nurse; each sighting is kept as a vest that is not kavua, without onah beinonis; "ויש מחמירים בעונה בינונית (עיין דרכי טהרה), ותבוא עליהם ברכה"; the note does not speak of a vest kavua set in the 24 months)
  - Who holds otherwise: No vest kavua within 24 months: SA 189:33; BB 22. Only while nursing in practice: ROY

### `vestos.kavua-within-24-months`: A vest kavua from sightings within the 24 months after a birth

- `chassidish`: Kept lechumra: its onahs, beside the irregular periods' own, cancelling nothing, three misses to uproot (`LECHUMRA`) **(ADR 0147)**
  - Who holds it: "יש מורין ... ראוי להחמיר", in the name of the Chazon Ish, since today most women's periods return within 24 months (BB 22 s.k. יב, p. רפה [305])
  - Who holds otherwise: No vest kavua within them (`NO_KAVUA`): SA 189:33; BB 22:4 and 22:6 ("אינה קובעת בהם וסת"). A vest kavua like any other, which the app has no option for: Igros Moshe YD 3:52, as cited for `vestos.kavua-after-birth`
- `general-ashkenazi`: Kept lechumra (`LECHUMRA`)
  - Who holds it: SSH 184:7:4, p. שפב [389] ("אך אין להקל כוסת קבוע אחר ג"פ לעקור וסת, רק לחוש לחומרא"); 189:33 in the shiurim, p. קנג [160] ("ולכאורה אם תקבע וסת יש לחוש ולהחמיר כוסת קבוע"). In the summary, 189:33:3, p. תא [408], even three are kept only as a vest not kavua
  - Who holds otherwise: as Chassidish
- `chabad`: No vest kavua within them (`NO_KAVUA`) **(ADR 0147)**
  - Who holds it: KDT 11:1 to 3, p. לז [181658:53]; TK 24:98 to 100, pp. תרנד to תרנה [26966:296 to 297]; Hendel p. 185 [85199:181]
  - Who holds otherwise: Kept lechumra (`LECHUMRA`): as Chassidish
- `shulchan-aruch`: No vest kavua within them (`NO_KAVUA`) **(ADR 0147)**
  - Who holds it: SA 189:33, p. צו [119] ("אינה קובעת וסת")
  - Who holds otherwise: Kept lechumra (`LECHUMRA`): as Chassidish
- `ovadia-yosef`: No vest kavua while she nurses in practice, as `vestos.kavua-after-birth` has it (`NO_KAVUA`) **(owner's decision, ADR 0086: the preset follows its own posek)**
  - Who holds it: TH 1, 2:8, p. צא [141] ("שמניקה בפועל") and THK 2:11, p. לב [31], as cited for `vestos.kavua-after-birth`
  - Who holds otherwise: A vest kavua kept lechumra: BB 22 s.k. יב (Chazon Ish)
- `mordechai-eliyahu`: As the root (`NO_KAVUA`), moot: by `vestos.kavua-after-birth` a vest kavua is set within the 24 months as at any time
  - Who holds it: DT p. פה, as cited for `vestos.kavua-after-birth`
  - Who holds otherwise: A vest kavua kept lechumra: BB 22 s.k. יב (Chazon Ish)

### Fixed in code: A stain, or a shailah not about a bedikah answered niddah

- `chassidish`: Sets no vest
  - Who holds it: BB 4:22, p. מח [68] ("אין בכתמים משום וסת ... ואפי' אם ראתה כתם בג' חדשים ביום אחד לחודש, אינה חוששת לו משום וסת החודש"); BB 10:7 and s.k. ה, p. קא [121]; SA 190:54, p. קל ("אין בכתמים משום וסת ... אפילו שלש פעמים לא קבעתו ולא עוקרתו"). A woman who regularly stains before her period asks a rav whether it is a vest haguf (BB 4:22, p. מח; 10:8, p. קג)
  - Who holds otherwise: When a stain is followed by the flow, the flow is reckoned from the flow ("יש מורין", R. Friedman; BB 10:8 and s.k. ט, p. קג [123]). Shevet Halevi 3:118 says some are stringent. R. M. A. Freund, in the notes to his haskamah (note ג): stains that run into the flow are reckoned from the stains; if the stains stopped and the flow came later, she reckons from both ("חיישינן למנות הווסת משניהם"). The rule is not undisputed here. SAH 190 s.k. 122 treats a sighting without sensation like a stain, so no vest; BB questions this ("צ"ע לדינא שהרי רוב נשים רואות כהיום בלא הרגשה", BB 10 s.k. ו, p. קב [122])
- `general-ashkenazi`: Sets no vest
  - Who holds it: SSH 190:54:1 to 2, p. תיב [419] ("אין בכתמים משום וסת")
  - Who holds otherwise: as Chassidish
- `chabad`: Sets no vest
  - Who holds it: KDT 8:17, p. לג [181658:49] ("אין מחשבין חששות לוסתות מטומאת כתם"); SA 190:54 ("אין בכתמים משום וסת") with SAH 190 s.k. 121 to 122, p. רב [27194:206]; Hendel p. 174 [85199:170], item 10 (a stain before the period makes her niddah, but the separation follows the start of the period)
  - Who holds otherwise:
- `mordechai-willig`: Sets no vest
  - Who holds it: AM p. קטו [114] ("והכי קיימא לן גם לענין וסת שאינו קבוע, דתלוי בתחילת הוסת הגמור ולא בכתמים, ולא בעד, ולא בראייה בלי הרגשה"). The app does not ask about a הרגשה, so a sighting without one sets a vest as any other **(owner's decision until it becomes a setting, ADR 0082 and ADR 0145)**
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: Sets no vest
  - Who holds it: SA 190:54, p. קל [153] ("אין בכתמים משום וסת כיצד מצאה כתם בראש חודש אפילו שלש פעמים לא קבעתו ולא עוקרתו"); Taz 190:41, p. קל [153] (blood on an unchecked cloth "לא הוה כראיה ממש גם לענין וסת"); ROY TH 2:3 note ("שאין בכתמים משום וסת"); RME DT p. סט
  - Who holds otherwise:
- `ovadia-yosef`: Sets no vest
  - Who holds it: TH 1, 2:3 note ג, p. עו [126] ("דקיימא לן בשלחן ערוך שם שאין בכתמים משום וסת"); THK 2:8, p. ל [29] ("אין ראית הכתם נחשבת לעונת וסתה לענין פרישה"), 8:46 to 8:48, p. קיד [113] ("שאין בכתמים משום קביעת וסת"), and 16:7, p. רלו [235] ("אפלו ארע כן שלש פעמים ברציפות, אינה קובעת וסת"); TH 1, 8:37 with note לז, pp. תפח to תצ [538 to 540]; YT 184:5, pp. צו to צז [100 to 101] ("שאין בכתמים משום קביעת וסת", p. צו)
  - Who holds otherwise:
- `mordechai-eliyahu`: Sets no vest, nor does blood found without a הרגשה
  - Who holds it: DT pp. כד to כה [33 to 34] ("אין בכתמים משום וסת ... ואפילו אם ראתה את הכתם שלוש פעמים רצופות ביום ה-15 אינה קובעת בזה וסת"); DT p. סט [78] ("אם האשה רואה דם על בגדיה או על גופה בלי הרגשה, אין היא יכולה לקבוע וסת על פי זה, כי דין ראיה זו כדין כתמים"); DTH 2:32 and Q&A יז, pp. 49 to 50 [47 to 48] ("ת: ראיית כתם היא מדרבנן ולכן לא קובעת וסת")
  - Who holds otherwise: A stain below the size ("כתם שאין בו שיעור") that regularly comes two or three days before the flow: the vest is reckoned from the flow only, "וטוב להתרחק מתשמיש יומיים-שלשה לפני" (DTH Q&A after יז, p. 50 [48]; posthumous edition only; not modelled). A stain that is tahor can be the sign of a vest haguf: DTH 2:32, p. 50 [48] ("אמנם מציאת כתם טהור יכולה להיות וסת הגוף סימן"; posthumous edition only; not modelled)

### Fixed in code: A spot, or an answer of niddah, before the hefsek

- `chassidish`: She is niddah already, so a spot is only kept, with no answer to wait for, and an answer of niddah begins no period. Blood on a bedikah then sets a vest only as `vestos.bedikah-blood` says, and any other answer sets none. Blood after a hefsek, also one cancelled, or 14 days or more after the flow began, is another flow, which sets a vest of its own where such blood sets one. A bedikah that was not clean moves the hefsek to the day after, and cancels a hefsek made earlier that day; in the clean days it begins them again, and the hefsek may be the same day. The same for every preset **(owner's decision of 27 December 2026 until it becomes a setting, ADR 0129)**
  - Who holds it: Later blood does not begin the days before the hefsek again: BB 14:4, p. 177. They are counted after a stain too: SA and Rema 196:11. A stain sets no vest: SA 190:54. The same day in the clean days: Code of Jewish Family Purity, pp. 25, 33 to 34. For the hefsek of the day after, no sefer read on it: the cautious side. For another flow, no sefer read on it
  - Who holds otherwise: Blood after a clean night and day is a second date to keep: Chut Shani 184, p. 48; Minchas Ish 4:85 to 88, pp. 365 to 369, also for a drop on a bedikah cloth
- `general-ashkenazi`: As Chassidish **(owner's decision until it becomes a setting, ADR 0129)**
  - Who holds it: Blood on the moch dachuk after a hefsek is not a new first day: SSH on 196:2 n. א, p. רעט [286], where he asks when a moch dachuk is required ("אמנם הרואה על המוך דחוק אינו נחשב כתחילת ראי' להחשב כיום ראשון אע"פ שעשתה הפסק טהרה"). The rest as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish **(owner's decision until it becomes a setting, ADR 0129)**
  - Who holds it: Until she checks she is presumed to be still seeing, also when it seemed to stop: TK 24, vol. 2, p. 622. The rest as Chassidish
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish **(owner's decision until it becomes a setting, ADR 0129)**
  - Who holds it: SA 196:11 and 190:54. The rest as Chassidish
  - Who holds otherwise: as Chassidish

### Fixed in code: A shailah with no answer yet

- `chassidish`: She stays apart until the answer, also when she asked while permitted, and also once she enters the mikvah; with the answer OK she is permitted from the mikvah on, the same for every preset **(owner's decision until it becomes a setting, ADRs 0027 and 0120)**
  - Who holds it: Code of Jewish Family Purity, p. 24, that she is separated until the rav answers
  - Who holds otherwise: no sefer read on it
- `general-ashkenazi`: As Chassidish **(owner's decision until it becomes a setting, ADR 0120)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish **(owner's decision until it becomes a setting, ADR 0120; not searched in the Chabad sefarim)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish **(owner's decision until it becomes a setting, ADR 0120)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish

### `vestos.bedikah-blood`: Blood found on a bedikah

- `chassidish`: Sets no vest (`NO_VEST`)
  - Who holds it: BB 10:7 and s.k. ו, p. קא [121] ("וכן בראתה על עד הבדוק נוהגין להורות שאינה צריכה לחוש לאותו יום בחודש שלאחריו"; Harei Besamim, the Levush); R. M. A. Freund (BB haskamah, note ב: "דרק בג"פ חיישינן לווסת במצאה על עד הבדוק"); ROY TH 1, 2:3 note ("ובשל סופרים הלך אחר המיקל"); RME DT pp. כז to כח [36 to 37]. BB 10:7: one finding sets no vest; three findings on the same date, or at equal intervals, set a vest as a full sighting ("נקבע לה כמו בראיה גמורה", p. קב [122]); `vestos.findings-set-a-vest` sets that vest. Even one finding on the date of an earlier vest keeps that date from being uprooted, and can join later flows to set a vest kavua (BB 10 s.k. ז, p. קב [122])
  - Who holds otherwise: A flow within 24 hours of the bedikah is reckoned (date, haflagah, onah beinonis) from the bedikah's onah: "יש מורין", R. Friedman (BB 10:8 and s.k. ח, p. קב [122]; she asks a rav). A sighting: SA 190:54 ("חוץ מכתמי עד הבדוק לה שהם מטמאים בכל שהן והרי הן כראיות לכל דבר"); RME DTH 6:7 Q&A ו, p. 94 [92] ("תחשוש לווסת מהבדיקה ולא מהראיה"), posthumous edition only. No vest at first; after three periods each with such a bedikah one or two onahs before the flow, the onah before each vest: ROY THK 2:8. That, and the bedikah's onah even once ("וטוב להחמיר"): THK 2:8
- `general-ashkenazi`: Alone it sets no vest. When a flow follows after a clean day or more, both days are kept; when it comes that day or the next, the bedikah is the onset (`WITH_THE_FLOW_AFTER`) **(inferred: the bedikah's day has onah beinonis too)**
  - Who holds it: SSH 190:54:3, p. תיב [419] ("אך למעשה מנהג העולם להקל עד ג"פ"); 190:54:5, there ("יש לחוש לוסת בין מיום הבדיקה ובין מיום השני של עיקר הוסת, אבל כשלא הפסיקה הרבה, עיקר הראי' היא מיום הראשון"); 184:6:4, p. שפב [389] ("ואח"כ הפסיקה יום או כמה ימים ... ולמחר בא הוסת בשפע, עיקר ראייתה ביום הראשון"); pp. כט to ל [36 to 37]
  - Who holds otherwise: As Chassidish. SSH 190:54:3 sees room to keep it even once, where that is not in the way of a need such as mikvah night
- `chabad`: A sighting: the bedikah is the onset, and a flow that follows belongs to the same period (`AS_A_SIGHTING`)
  - Who holds it: KDT 8:17, p. לג [181658:49] ("אבל דם הנמצא על עד הבדיקה ... כראיה ממש לכל דיני וסתות"); SA 190:54 as printed with SAH, and SAH 190 s.k. 121 to 122, p. רב [27194:206] (an unchecked cloth is only a stain); Hendel p. 174 [85199:170], item 9 (a flow within 7 days of the bedikah: her vestos go by the bedikah's time)
  - Who holds otherwise: A flow more than 7 days after the bedikah: by both times, Hendel item 9 (see the note below). No vest: BB 10:7; ROY TH 1, 2:3 note; RME DT pp. כז to כח
- `mordechai-willig`: Sets no vest (`NO_VEST`)
  - Who holds it: AM p. קטו [114] ("דתלוי בתחילת הוסת הגמור ולא בכתמים, ולא בעד")
  - Who holds otherwise: With a flow after it, it does: the root (SSH 190:54:5)
- `shulchan-aruch`: A sighting: the bedikah is the onset, and a flow that follows belongs to the same period (`AS_A_SIGHTING`)
  - Who holds it: SA 190:54, pp. קל to קלא [153-154] ("חוץ מכתמי עד הבדוק לה שהם מטמאים בכל שהן והרי הן כראיות לכל דבר"), with Taz 190:41 (so for vestos, only a checked cloth); RME DTH 6:7 Q&A ו, p. 94 [92] ("אבל אם הבדיקה היתה בדיקה פנימית - תחשוש לווסת מהבדיקה ולא מהראיה"; after a wipe, "מהראיה"), posthumous edition only
  - Who holds otherwise: No vest: ROY TH 1, 2:3 note ("ובשל סופרים הלך אחר המיקל"); RME DT pp. כז to כח [36 to 37] (ADR 0046). No vest at first; after three periods each with such a bedikah one or two onahs before the flow, the onah before each vest is kept: ROY THK 2:8. That, and the bedikah's onah kept even once ("וטוב להחמיר"): THK 2:8, for Custom
- `ovadia-yosef`: Once, no vest. After three periods each with such a bedikah one or two onahs before the flow, the onah before each vest is kept, until three periods in a row come without one (`AFTER_THREE`) **(inferred: when it ends)**
  - Who holds it: THK 2:8, p. ל [29] ("מן הדין אין ... נחשבת לעונת וסתה ... וארע כן שלש פעמים בשלש הוסתות האחרונות, צריך בעלה לפרש ממנה"); YT 184:5, p. צז [101], in brackets, for the after-three part ("אא"כ ראתה ג' פעמים בעד הבדוק"); TH 1, 2:3 note ג, pp. עה to עו [125 to 126] ("ראית עד הבדוק פעם אחת אינו עושה חשש וסת כלל", p. עה; "ובשל סופרים הלך אחר המיקל", p. עו). The text gives no end; it was set by three, so three without end it, as a vest kavua is uprooted by three (THK 16:8, p. רלו [235]: "כך עקירת הוסת הקבוע נעשית אחר שלש פעמים"; SA 189:2)
  - Who holds otherwise: The bedikah's onah kept even once, "וטוב להחמיר": THK 2:8, for Custom. A sighting: SA 190:54 (the root); RME DTH 6:7 Q&A ו, posthumous edition only (his preset sets no vest, DT pp. כז to כח). Three bedikah findings on a checked cloth on a fixed date or interval set a vest kavua of their own, which `vestos.findings-set-a-vest` sets: TH 1, 8:37, p. תפח [538] ("הרי הן כראיות וסת לכל דבר"); THK 8:46, p. קיד [113]; THK 16:7, p. רלו [235] ("הרי היא קובעת וסת מחמת ראיה זו")
- `mordechai-eliyahu`: Sets no vest (`NO_VEST`) **(owner's decision, ADR 0046)**. Three findings at a fixed day or interval set a vest for a bedikah: on that day she checks and, if she finds nothing, is permitted, with no onah of waiting (`vestos.findings-set-a-vest`)
  - Who holds it: Once, it sets no vest for separation, not even the haflagah (DT p. כז [36]: "אם פעם אחת בדקה ומצאה דם – אסורה ככל נדה, אולם אינה חוששת להפלגה"; DT p. כח [37]: "אולם אינה חוששת לבדיקה זו כוסת לענין פרישה"); after three (DT pp. כז to כח [36 to 37]; DT p. סט [78]; DTH 2:42 to 2:44, p. 53 [51])
  - Who holds otherwise: A sighting, the vest reckoned from the bedikah: DTH 6:7 Q&A ו, p. 94 [92] ("אבל אם הבדיקה היתה בדיקה פנימית - תחשוש לווסת מהבדיקה ולא מהראיה"), said of a red spot found on an internal bedikah (after a wiping, "ת: מהראיה") in the onah before the flow came; posthumous edition only; the root (SA 190:54). After three such periods, the onah before each vest: ROY THK 2:8

### `vestos.findings-set-a-vest`: Blood found on a bedikah three times on one date or interval

- `chassidish`: A vest kavua like any other (`FULL`) **(ADR 0147)**
  - Who holds it: BB 10:7, p. קב [122]: three findings on the same date, or at equal intervals, set a vest "כמו בראיה גמורה"; n. ז brings a doubt. The app follows the findings alone: one finding joining later flows (BB 10 s.k. ז) is not built
  - Who holds otherwise: Sets no vest (`NO_VEST`): Harei Besamim and the Levush (BB 10:7 s.k. ו). Kept only lechumra (`LECHUMRA`): the app before ADR 0147, with no sefer for it
- `general-ashkenazi`: A vest kavua like any other (`FULL`), as its own posek rules
  - Who holds it: SSH 190:54:3, p. תיב [419] ("כתמי עד הבדוק הן כראיות לכל דבר, לקבוע וסת ולעקור וסת בג"פ")
  - Who holds otherwise: Sets no vest (`NO_VEST`), or one kept only lechumra (`LECHUMRA`): as Chassidish
- `chabad`: Kept only lechumra (`LECHUMRA`), moot: blood on a bedikah is already a sighting here
  - Who holds it: KDT 8:17, p. לג [181658:49] ("כראיה ממש לכל דיני וסתות")
  - Who holds otherwise: as Chassidish
- `mordechai-willig`: A vest kavua like any other (`FULL`)
  - Who holds it: AM p. קטז [115] ("ובוסת קבוע קיי"ל (סי' קצ סנ"ד) דכתמי עד הבדוק לה קובעים וסת, משא"כ באינו קבוע")
  - Who holds otherwise: Sets no vest (`NO_VEST`), or one kept only lechumra (`LECHUMRA`): as Chassidish
- `shulchan-aruch`: Kept only lechumra (`LECHUMRA`), moot: blood on a bedikah is already a sighting here
  - Who holds it: SA 190:54, pp. קל to קלא [153-154]
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: A vest kavua like any other (`FULL`), as its own posek rules; live here, as blood on a bedikah is not a sighting in this preset **(owner's decision, ADR 0086: the preset follows its own posek)**
  - Who holds it: TH 1, 8:37, p. תפח [538] ("הרי הן כראיות וסת לכל דבר"); THK 8:46, p. קיד [113]; THK 16:7, p. רלו [235] ("הרי היא קובעת וסת מחמת ראיה זו")
  - Who holds otherwise: Kept only lechumra (`LECHUMRA`): the root's, moot there. Once it sets no vest, and after three periods each with one, the onah before each vest is kept: TH 1, 2:3 note; THK 2:8, p. ל [29] (`vestos.bedikah-blood`)
- `mordechai-eliyahu`: Sets a vest for a bedikah alone (`BEDIKAH_THAT_DAY`): on its day she checks, and when that is clean she is permitted, with no onah kept; three times clean, it is over **(ADR 0150)**. On an onah kept for another vest she checks too, and stays apart after it until she has **(inferred)**
  - Who holds it: DT pp. כז to כח [161506:36 to 37] ("אם ראתה ג' פעמים ביום מסוים ע"י בדיקה, צריכה לבדוק את עצמה כשיבוא שוב אותו היום, ואם תהיה נקיה תהא מותרת. (ואינה צריכה להמתין עונה כמו בוסת הקפיצות)"); DTH 7:25, p. 107 [642878:105] ("נקבע לה וסת לבדיקות וימים"), and 7:65, p. 121 [119], that a vest of this kind leaves onah beinonis kept
  - Who holds otherwise: Its onahs kept lechumra (`LECHUMRA`): the app before ADR 0150, with no sefer for it. A vest kavua like any other (`FULL`): ROY

### Note: `chabad`

Blood found on a bedikah: Hendel p. 174 [85199:170], item 9, has her vestos go by the bedikah's time when the flow
comes within 7 days of it, and by both times when it comes later. `AS_A_SIGHTING` makes the bedikah the onset of the
period, so a flow more than 7 days later does not add its own vestos.

## The hefsek and the seven days

### `separation.hefsek-earliest-day`: Earliest day of the hefsek

- `chassidish`: Day 5 from the onset, the seven days from day 6 (`DAY_5`)
  - Who holds it: BB 14:2 to 3, pp. קעה to קעו [195 to 196] ("בין שימשה מקודם ובין לא שימשה, ואפי' אם לא הי' בעלה בעיר מקודם שנטמאה, בכל אופן צריכה להמתין ה"י"; "ויום שראתה בו הוא מן המנין, וביום ה' קודם השקיעה פוסקת בטהרה"), counted from the day she became tamei, a stain too (14:2; 14:4, p. קעז [197]); no new wait after a sighting in the seven days (14:4); Rema 196:11, pp. קעב to קעד [195 to 197] ("ויש שכתבו שעכשיו אין לחלק בין שמשה עם בעלה ללא שמשה וכל אשה שרואה אפילו כתם צריכה להמתין חמשה ימים עם יום שראתה בו ... וכן נוהגין במדינות אלו ואין לשנות"); RME DT p. קכז ("יש להמתין חמישה ימים"); the Code of Jewish Family Purity
  - Who holds otherwise: Day 4, counted from relations: SA 196:11 (six onahs, "יום חמישי יהיה ראשון לספירתה"); ROY TH 2, 13:11 ("וכן נוהגים הספרדים ועדות המזרח"), with no wait without relations (note: "להקל בלא שימשה"). Some women wait seven (Rema there: "ויש נשים שנהגו להחמיר עוד להמתין עד שבעה ימים ואין טעם בדבר והמחמיר יחמיר והמיקל נשכר להקדים עצמו למצוה"). No new wait for a flow right after immersion, before relations: RME DT p. קלח [147] ("וכן אשה שטבלה והלכה לביתה, ועדיין לא שימשה עם בעלה, וראתה דם, אינה צריכה להמתין חמישה ימים"); BB 14:8, p. קעח [198], asks a rav ("תעשה שאלת חכם אם צריכה להמתין עוד פעם ה' ימים"), and for a stain then with the husband away brings the Shvus Yaakov as lenient (14 n. ה, "ולמעשה תשאל למורה"). Dam besulim, four days with the day she saw: BB 14:5, p. קעז [197] ("כשנטמאה מחמת דם בתולים א"צ להמתין אלא ד' ימים עם יום שראתה"); not modelled in the app
- `general-ashkenazi`: Day 5 from the onset, the seven days from day 6 (`DAY_5`)
  - Who holds it: SSH 196:11:1 to 2, p. תכט [436] ("ולרמ"א ממתינים ה' ימים ואפילו בלא שמשה ואפילו בכתם, ומונה מיום ו'")
  - Who holds otherwise: As Chassidish. SSH 196:11:6 to 7 (there) has cases in which a rav may permit four days
- `chabad`: Day 5 from the onset, the seven days from day 6 (`DAY_5`)
  - Who holds it: KDT 4:1 to 3, pp. יא to יב [181658:27 to 28] (every woman waits five days with the day she saw: from Sunday, the hefsek near the end of Thursday and the seven days from Friday); Hendel p. 172 [85199:168]; Rema 196:11
  - Who holds otherwise: Day 4, counted from relations: SA 196:11; ROY TH 2, 13:11
- `shulchan-aruch`: Day 4 from the onset, the seven days from day 5 (`DAY_4`) **(owner's decision 8, applied to the root: the app does not record relations)**
  - Who holds it: SA 196:11, p. קעב [195]: "אינה מתחלת למנות שבעה נקיים עד שיעברו עליה שש עונות שלימות ... הילכך יום חמישי יהיה ראשון לספירתה", counted from relations; with no relations, no wait: the Beis Yosef's own ruling, rejecting as "חומרות יתירות" the Terumas Hadeshen's wait "בין שימשה בין לא שימשה" (BY YD 196, p. קע [149282:205]: "ודוקא אם שימשה אבל אם לא שימשה אינה ממתנת כלל"; so the Taz 196:7, p. קעד [197]); ROY TH 2, 13:11 note, p. תכב [450]: "אולם למעשה אנו נוהגים להורות כדעת מרן להקל בלא שימשה"
  - Who holds otherwise: For every woman, the Rema's next gloss, 196:11, pp. קעב to קעד [195 to 197]: "ויש שכתבו שעכשיו אין לחלק בין שמשה עם בעלה ללא שמשה ... וכן נוהגין במדינות אלו ואין לשנות", as a uniform rule (the Chasam Sofer (YD end of 179) in PT 184:4, p. ו [29], calls waiting without relations "לא פלוג"; the app today); RME DT p. קכז ("יש להמתין חמישה ימים"). Some wait seven: Rema there ("ואין טעם בדבר")
- `ovadia-yosef`: Day 4 from the onset, the seven days from day 5 (`DAY_4`) **(owner's decision 8)**
  - Who holds it: TH 2, 13:11, pp. תט to תי [437 to 438] (the lines cited are on p. תי): six onahs, three full days, from relations, "וכן נוהגים הספרדים ועדות המזרח שהולכים אחר הוראות מרן השלחן ערוך"; note, p. תכב [450]: he quotes the Beis Yosef, "ולפיכך לא נהגו העולם בכל מקומותינו אלא להמתין ארבעה ימים בלבד ... אבל אם לא שימשה אינה ממתנת כלל", and rules "אולם למעשה אנו נוהגים להורות כדעת מרן להקל בלא שימשה" (no wait at all); the same in THK 13:55 to 13:56, pp. רד to רה [203 to 204] ("אינה צריכה להמתין כלל", 13:56). The app does not record relations, so the preset counts from the onset, the strictest case of his rule
  - Who holds otherwise: Five days: Rema 196:11, "the custom of all of Ashkenazi descent" (TH there); RME DT p. קכז. Some wait seven, "והמיקל נשכר" (TH there). An Ashkenazi wife of a Sephardi follows her husband (YT 192 note, p. רפה [289])
- `mordechai-eliyahu`: Day 5 from the onset, the seven days from day 6 (`DAY_5`, the app's rule before this setting)
  - Who holds it: DT pp. קלז to קלח [146 to 147] ("נהגו שכל אשה שראתה דם או כתם, וכן יולדת, תעשה "הפסק טהרה" ביום החמישי לראייתה, בין אם שימשה ובין אם לאו ... ואין לשנות ממנהג זה"); DT p. קכז [136] ("אבל במקרים רגילים יש להמתין חמישה ימים"); DT p. קלט [148] (in the case of a wound: "והיום השישי יהיה היום ראשון לז' נקיים"); DTH 14:21, p. 195 [191] ("לא לפני היום החמישי לראיתה"); KDH 159:1, p. תרה [627] ("לעולם צריכה להמתין ה' ימים"); Rema 196:11
  - Who holds otherwise: Four days: SA 196:11; ROY. Some wait six or seven: "והמחמיר יחמיר לעצמו והמיקל נשכר להקדים עצמו למצוה. וכתבו האחרונים שכיום ראוי לא לנהוג חומרות אלו" (DT p. קמ [149]); DTH 14:29, p. 198 [194] keeps the first sentence and drops the second. At need, with a chacham, fewer: for early ovulation, "עם רב לקצר את הימים היינו חמשה וששה שלפני שבעה נקיים" (DT p. קמ [149]); four days once for fear of chillul Shabbos, DTH 14:21 Q&A ו, p. 195 [191] ("ת: כן, אפשר להקל לאותה הפעם"), and "ולעת הצורך על פי הוראת חכם גם ארבעה ושבעה וכמו שאמר לנו מרן" (DTH 14:29 Q&A ט, p. 198 [194], in the question); posthumous edition only

### `separation.hefsek-after-sunset`: The day a hefsek after sunset counts for

- `chassidish`: The day after (`LATER_DAY`): see "Hefsek time and moch dachuk"
  - Who holds it: Kaneh Bosem 2, YD 75, p. קכא [106118:249], for those who keep Rabbeinu Tam too, and [620165:199]; Berachas Yehudah 17:25, p. רעג [658554:273]; Shefa Taharah 196 ב, p. רכ [645174:243], from Divrei Yatziv YD 98
  - Who holds otherwise: The day before, up to 13.5 seasonal minutes after sunset (`EARLIER_DAY_13_AND_A_HALF_MINUTES`): ROY. Up to nine minutes, after the fact: Igros Moshe YD 4, 17:26, p. ר [21840:246]. She makes it, notes how many minutes after sunset it was, and asks: BB 15:2, p. קפ [200], and 15:11, p. קפו [206]
- `general-ashkenazi`: The day after (`LATER_DAY`): see "Hefsek time and moch dachuk"
  - Who holds it: SSH 196:1:10, p. רעז [284] ("ולמעשה יש להתיר עד השקיעה"); Shevet Halevi 10, YD 144:1, p. קיג [106857:119], against being lenient after sunset for the hefsek
  - Who holds otherwise: The day before, up to 13.5 seasonal minutes after sunset (`EARLIER_DAY_13_AND_A_HALF_MINUTES`): ROY. At sunset or right after it she asks: the same SSH; up to a minute or two after the fact, heard from R. Wosner: Chayei Halevi 196, p. שסב [637248:364]
- `chabad`: The day after (`LATER_DAY`): after sunset, even a little, the day is lost
  - Who holds it: TK 16:32, p. רפח [26965:307] (not valid even bedieved); KDT 4:5, p. יב [181658:28]
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: The day after (`LATER_DAY`)
  - Who holds it: Pischei Taharah p. תלב [642562:449]; Toras Hataharah p. רנה [607124:269]
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: The day before, after the fact, up to 13.5 seasonal minutes after sunset; after that, the day after, with nothing to ask (`EARLIER_DAY_13_AND_A_HALF_MINUTES`) **(ADR 0150)**
  - Who holds it: TH 2, p. רפז [655321:315] ("שכל ששכחה לבדוק קודם שקיעה, ובדקה לאחר שקיעה בתוך שלש עשרה דקות וחצי, והפסיקה בטהרה, יש להקל שתספור שבעה נקיים החל מיום המחרת"; the minutes are "זמניות", same page), and p. רפח [316]. Three quarters of a mil of 18 minutes, as KosherKotlin's `tzais13Point5MinutesZmanis`
  - Who holds otherwise: The day after: SA (the root) and RME. R. Moshe Feinstein in Be'er Moshe 2:61, up to 15 minutes after the fact (TH 2, p. רפח [316])
- `mordechai-eliyahu`: The day after (`LATER_DAY`), as the root
  - Who holds it: DT pp. קכז, קל, קלא [136, 139, 140]
  - Who holds otherwise: Up to 6 minutes after sunset, after the fact, reported by word of mouth from him: Orot HaTaharah p. 281 [198570:322]

### `separation.sighting-after-sunset`: A sighting after sunset, for the days before the hefsek

- `chassidish`: The day before, until Rabbeinu Tam's bein hashmashos; in it, until nightfall, the day after (`EARLIER_DAY`) **(owner's decision, ADRs 0047 and 0162)**
  - Who holds it: BB 14:3, pp. קעו to קעז [196 to 197] ("ואם ראתה אחר השקיעה קודם ביה"ש ... מ"מ לענין הה' ימים נחשב כיום שלפניו, וסגי להמתין רק עוד ד' ימים"); n. ו gives the reason, "מפי גדולי הוראה, כיון שמה שצריכה להמתין ה"י ... הוא מחשש שמא תשמש בביה"ש ... ולכן בכה"ג (דלשי' ר"ת עדיין יום הוא) סגי להמתין עוד ד' ימים"; in bein hashmashos itself the day after: Berachas Yehudah 16:7, p. רס [658554:260] ("יש להחמיר ולדון אותה כאילו ראתה ביום המחרת"); SSH 196:11:5, p. תכט [436]. Rabbeinu Tam's bein hashmashos begins 58.5 minutes after sunset at the app's 72-minute nightfall (ADR 0047). For vestos it stays a night onset (BB 9:2)
  - Who holds otherwise: The day after from sunset: "(ויש מחמירין לחשוב אותו הזמן ליום שלאחריו)", BB 14:3; n. ו*: "כ"ה להסוברים כשי' הגאונים בכל מקום לחומרא"; the app's rule before this setting. In bein hashmashos itself she asks: BB 14:3 ("תעשה שאלת חכם") and n. ז; the day before, in need: NG Niddah 43:6, pp. שסד to שסה [52833:364 to 365]; the day before: Sha'arei Tohar 16:1, p. לה [104576:76]
- `general-ashkenazi`: The day after, from sunset (`LATER_DAY`), abroad too **(cautious default)**: he says it of Eretz Yisrael
  - Who holds it: SSH 196:11:5, p. תכט [436] ("ראתה בין השמשות נחשב כראי' בלילה, וצריכה להמתין עוד ה' ימים"), in Eretz Yisrael from sunset even for those who keep Rabbeinu Tam
  - Who holds otherwise: as Chassidish
- `chabad`: The day after, from sunset (`LATER_DAY`) **(ADR 0147)**
  - Who holds it: TK 15:11, p. רנט [26965:278]: some poskim count it as the next day, and she counts from there; in need a rav may be lenient up to 9 minutes after sunset, and for a stain in every case. TK 15:10 (same page, from the Piskei Dinim): before sunset is the same day, even after candle lighting or an early Maariv. KDT is silent
  - Who holds otherwise: The day before, until Rabbeinu Tam's bein hashmashos: BB 14:3 and n. ו (Chassidish; ADR 0047)
- `shulchan-aruch`: The day after, from sunset (`LATER_DAY`), for all three Sephardi presets **(owner's decision, ADR 0162)**
  - Who holds it: Yosef Daas, p. כז [26401:37], of a woman who waits four days ("לא עולה לה יום א' לימי המתנה"). Of one who waits five, as R. Mordechai Eliyahu's preset has it, the app's stricter side: no ruling of his found
  - Who holds otherwise: The day before, in bein hashmashos, of a woman who waits five days: ROY, THK 13:60, p. רז [206]; Toras Hataharah p. רעו [607124:290]; the same Yosef Daas. Until Rabbeinu Tam's bein hashmashos: BB 14:3 and n. ו (Chassidish; ADR 0047)

### `separation.bedikah-from`: From when a bedikah counts for its day of the seven days

- `chassidish`: From dawn (`DAWN`), after the fact, and by the later dawn (`time.dawn`); lechatchilah from sunrise **(ADR 0147)**
  - Who holds it: BB 16:1 n. ב, p. קצו [216]; NG Niddah 57:1, p. תפב [52833:482]
  - Who holds otherwise: From sunrise (`SUNRISE`), after the fact too: the app before ADR 0147, as the stricter reading of SA 196:4, p. קסד [187] ("אחת שחרית ואחת סמוך לבין השמשות")
- `general-ashkenazi`: From dawn (`DAWN`), after the fact, and by the later dawn (`time.dawn`); lechatchilah from sunrise **(the later dawn: ADR 0147)**
  - Who holds it: SSH 196:4:1, p. תכו [433] ("ולכתחילה אחר הנץ החמה ובדיעבד אפילו מעלות השחר"); at night it does not count for day 1 or day 7 (196:4:12, p. תכז [434])
  - Who holds otherwise: From sunrise (`SUNRISE`), after the fact too: as Chassidish
- `chabad`: From dawn (`DAWN`), the Baal HaTanya's (`time.dawn`) **(ADR 0147)**
  - Who holds it: TK 17:2, pp. ש to שא [26965:319 to 320]. Related: bedieved one on day 1 and one on day 7 "at any time of day", KDT 4:11 to 12, p. יד [181658:30]
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: From dawn (`DAWN`), lechatchilah too **(ADR 0147)**
  - Who holds it: TH 2, 13:5 note, p. שיט [655321:347]: she need not wait for sunrise. SA 196:4, p. קסד [187], says only "אחת שחרית"
  - Who holds otherwise: as Chassidish
- `mordechai-eliyahu`: From dawn (`DAWN`), as the root **(ADR 0147)**
  - Who holds it: DT p. קלד [143]: the morning bedikah is when she gets up; he names no sunrise
  - Who holds otherwise: as Chassidish

### `separation.bedikah-after-sunset`: A bedikah after sunset, for the day of the seven days that ended

- `chassidish`: Too late to count (`TOO_LATE`)
  - Who holds it: BB 16:1, p. קצז [217]: the second of the day is "סמוך להשקיעה", and Shaar Habayis there, s.k. ד, p. קצח [218], "סמוך לבין השמשות"; NG Niddah 56:10, p. תעה [52833:475]: where one of day 1 was in bein hashmashos and the other days had none, she may immerse only by the ruling of a chacham ("מתירין לה לטבול בהוראת חכם"), and not where both day 1 and day 7 were so, 56:12, p. תעו [476]
  - Who holds otherwise: Ask a rav, of a day 7 not checked until after sunset: BB 16:2, p. קצח [218] ("תשאל למורה אם יכולה לילך לטבילה בלילה"). After the fact it counts in bein hashmashos: Shaarei Tohar 15 s.k. 5, as NG there n. טז and Shaar Habayis on BB 16:2, p. קצט [219], bring him
- `general-ashkenazi`: Too late to count (`TOO_LATE`)
  - Who holds it: SA 196:4, p. קסד [187] ("ואחת סמוך לבין השמשות"); SSH 196:4 s.k. ט, pp. רפה to רפו [50386:292 to 293]: where day 2 had one too, so that only a day is lost, "כדאי להחמיר ולדחות הטבילה למחר"
  - Who holds otherwise: After the fact, in bein hashmashos, where she would otherwise count again: the same SSH ("אפשר להקל")
- `chabad`: Too late to count (`TOO_LATE`)
  - Who holds it: TK 17:2, p. שא [26965:320] ("במקרים שהבדיקה מעכבת, אינה מועילה הבדיקה שלאחר שקיעת החמה")
  - Who holds otherwise: Once she immersed, one in bein hashmashos counts: TK 17:8*, p. שה [26965:324]; before that too, where there is need: n. 23 there
- `shulchan-aruch`: After the fact, from day 2 on, it counts in bein hashmashos, three quarters of a mil, 13.5 seasonal minutes after sunset (`COUNTS_FROM_DAY_2_FOR_13_AND_A_HALF_MINUTES`); one of day 1 is too late **(ADR 0164; the minutes are those of `separation.hefsek-after-sunset`)**
  - Who holds it: Pischei Taharah 196:5, p. תפ [642562:497] ("וביום השביעי נזכרה בבין השמשות, תבדוק את עצמה מיד ואם תמצא טהורה, תטבול"); Toras Hataharah p. רסג [607124:277] ("ואם בדקה ביום ראשון כראוי וביום שביעי בין השמשות עלו לה לנקיים"), both of day 7, where day 1 was checked in its time; for the days between, Toras Hataharah p. רנה [607124:269], after the fact
  - Who holds otherwise: Up to about an hour, on every day: ROY, whom both bring; Toras Hataharah p. רנה leaves it in doubt. Too late on day 1 and on day 7, if she did not check at all by day: Igros Moshe, as Toras Hataharah p. רנה brings it, who is left in doubt on day 7; the app follows it on day 1. Too late on every day: RME
- `ovadia-yosef`: After the fact it counts up to about an hour after sunset, a seasonal hour (`COUNTS_FOR_AN_HOUR`) **(ADR 0164; the hour is seasonal as his minutes are, TH 2, p. רפז)**
  - Who holds it: THK 13:37, p. קצו [643051:195] ("כל עוד לא עברה כשעה אחת אחר שקיעת החמה, תבדוק עצמה מיד, ומועילה לה בדיקה זו בדיעבד אפלו אם ארע כן ביום השביעי"); TH 2, p. שלא [655321:359], also in Rabbeinu Tam's bein hashmashos, "דהיינו אחר שעה מהשקיעה"
  - Who holds otherwise: Bein hashmashos only: the root
- `mordechai-eliyahu`: Too late to count (`TOO_LATE`)
  - Who holds it: DT p. קלד [161506:143]: the last of the day is before sunset, and one for whom that is hard "תבדוק בלילה". For a day 7 forgotten he has a way of his own: `separation.missed-bedikah-day`
  - Who holds otherwise: Bein hashmashos: the root

### `separation.missed-bedikah-day`: Day 1 or day 7 of the seven days with no bedikah recorded

- `chassidish`: On a day she ticks (ADR 0103): She is asked whether she checked; until she answers it is taken as done. If she missed day 1 the count starts a day later. At most five days in a row may have none, from one bedikah to the next: if she missed day 7 a day is added, and another if that one is missed too, while no more than five passed; once more pass, the next day she checks is day 1 of seven new days (`ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`) **(ADR 0164)**
  - Who holds it: BB 16:1 to 2 (16:2, p. קצז [217]), with Shaar Habayis there, s.k. ד*, p. קצח [218] ("בדקה רק ביום הראשון ולא בדקה שאר ו' ימים צריכה להתחיל לספור עוד ז' ימים חדשים"; "ושלא יהא הפסק יותר מה' ימים בין בדיקה לבדיקה"); NG Niddah 56:8 to 56:9, p. תעה [52833:475] ("אלא צריכה להתחיל מחדש ז' נקיים"); SA 196:4, the second view ("ויש אומרים שצריך שתבדוק ביום ראשון מהשבעה וביום השביעי ואין להקל")
  - Who holds otherwise: A day is added whatever passed since the last one (`ADD_A_DAY_IF_CHECKED_BETWEEN`): SSH, below. A day is added either way (`ADD_A_DAY`): the app before ADR 0162. A note to ask a rav only (`ASK_RAV`): the app before ADR 0086; when she remembers at night that day 7 alone had none, NG Niddah 56:13, p. תעו [52833:476]. Stricter, the seven days start again (`RECOUNT`): the app's Chabad and Sephardi presets before ADR 0164. Mikvah night stays where she checked within five days, and she checks that night or the next day (`RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`): RME, below
- `general-ashkenazi`: On a day she ticks (ADR 0103): She is asked whether she checked. If she missed day 1 the count starts a day later. If she missed day 7 a day is added when a bedikah is recorded on a day between; if none is, she counts seven new days (`ADD_A_DAY_IF_CHECKED_BETWEEN`)
  - Who holds it: SSH 196:4:6 to 7, p. תכז [434] ("לא בדקה ביום ראשון לנקיים, תתחיל למנות ז' ימים ממחרת"; "בדקה ביום א' וביום נוסף ואפי' בכל הששה ימים ושכחה לבדוק בשביעי תבדוק ביום ח'"); 196:4:4 to 5, p. תכו [433] ("שאם בדקה רק ביום א' צריכה למנות ז' ימים חדשים"), where he is lenient after the fact once relations followed; s.k. ח, p. רפה [50386:292]: later poskim do not follow the view that all hangs on five days, as day 7 is needed for itself ("ולא משום שיש הפסק יותר מה' ימים")
  - Who holds otherwise: No more than five days with none (`ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`): BB (Chassidish), TK (Chabad) and the Sephardi poskim, below. Mikvah night stays where she checked within five days (`RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`): RME, below
- `chabad`: On a day she ticks (ADR 0103): She is asked whether she checked. If she missed day 1 the count starts a day later. At most five days in a row may have none, from one bedikah to the next: if she missed day 7 a day is added, and another if that one is missed too, while no more than five passed; once more pass, the next day she checks is day 1 of seven new days (`ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`) **(ADR 0164)**
  - Who holds it: TK 17:11 to 12, pp. שח to שט [26965:327 to 328] (days 1, 3 and 9 join; not 1, 2 and 9: "מכיון שעברו ביניהם יותר מחמשה ימים בלא בדיקה"); 17:8 to 9, pp. שה to שו [26965:324 to 325]; SA 196:4, the second view ("ויש אומרים שצריך שתבדוק ביום ראשון מהשבעה וביום השביעי ואין להקל"). Related: KDT 4:11 to 12, p. יד [181658:30] (bedieved one on day 1 and one on day 7)
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: On a day she ticks (ADR 0103): She is asked whether she checked. If she missed day 1 the count starts a day later. At most five days in a row may have none, from one bedikah to the next: if she missed day 7 a day is added, and another if that one is missed too, while no more than five passed; once more pass, the next day she checks is day 1 of seven new days (`ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`) **(ADR 0164)**
  - Who holds it: SA 196:4, pp. קסד and קסו [187, 189] ("ויש אומרים שצריך שתבדוק ביום ראשון מהשבעה וביום השביעי ואין להקל"); what follows, Pischei Taharah pp. תפב to תפג [642562:499 to 500] ("שלא יעברו יותר מחמשה ימים בלי בדיקה") and Toras Hataharah p. רסג [607124:277] ("ואפילו בדקה כל הששה ימים ולא בדקה בשביעי, אינה יכולה לטבול, אלא תמתין למחר ותבדוק בו, ויחשב הוא כשביעי")
  - Who holds otherwise: The seven days start again whatever she did between (`RECOUNT`): the app before ADR 0164, by SA 196:4 alone. Mikvah night stays where she checked within five days (`RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`): RME, below
- `ovadia-yosef`: On a day she ticks (ADR 0103): She is asked whether she checked; until she answers it is taken as done. If she missed day 1 the count starts a day later. At most five days in a row may have none, from one bedikah to the next: if she missed day 7 a day is added, and another if that one is missed too, while no more than five passed; once more pass, the next day she checks is day 1 of seven new days (`ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN`), as the root **(ADR 0164)**
  - Who holds it: THK 13:40, p. קצז [643051:196] (days 1, 3 and 8); TH 2, p. שלו [655321:364]. TH 2, 13:5, pp. שיז to שיח [345 to 346] ("אבל אם לא בדקה בראשון או בשביעי, לא עלו לה לשבעה נקיים, וצריכה לחזור ולספור"), of a day 7 that is not made up for
  - Who holds otherwise: as the root
- `mordechai-eliyahu`: On a day she ticks (ADR 0103): If she missed day 7, and a bedikah on a day between is no more than five days before the night after it, mikvah night stays: she checks that night, before she goes, or the next day (`RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS`) **(ADR 0150)**. When that day is over with none recorded she is asked whether she checked on day 7; until she answers it is taken as done, and if she missed it the seven days start again. Of one on day 7 not in its time she is only told. Otherwise she is asked the day after, and if she missed it they start again, as in most cases by his source, which has her ask a chacham **(owner's decision of 29 December 2026, ADR 0162)**
  - Who holds it: DTH 14 question א, p. 191 [642878:187], of a woman who checked on days 1 and 3 and forgot day 7, whether she may check on the night of day 8 and immerse: "כן, כיון שלא עבר בין בדיקה לבדיקה יותר מחמישה ימים"; the posthumous edition only. DT pp. קלד to קלה [161506:143 to 144], and DTH 14:7: with only one in all seven, or two not on the first and last day, she asks a chacham, as in most cases she counts again; one on day 8 is not one of them
  - Who holds otherwise: A day is added: the root

### Fixed in code: Bedikos in the seven days

- `chassidish`: Lechatchilah twice a day, in the morning and before sunset; bedieved day 1 and day 7. In every preset, the app reminds of the bedikos and asks about them only once she turns that on, for the days she ticks, starting with day 1 and day 7; unticking the last bedikah of either while another day stays ticked tells her both are required. A ticked day between with none recorded is only said to have none, and one recorded there that does not count is noted, ticked or not, with no question for a rav: here the preset departs from its own posek, BB 16:2. A bedikah she records counts either way **(owner's decision of 26 December 2026 until it becomes a setting, ADRs 0082 and 0103)**. When one counts for its day, and what a missed day 1 or day 7 she ticked does, are the settings `separation.bedikah-from`, `separation.bedikah-after-sunset` and `separation.missed-bedikah-day`
  - Who holds it: SA 196:4, pp. קסד and קסו [187, 189] (twice a day lechatchilah; day 1 and day 7 enough bedieved, the second view there); KDT 4:11 to 12, TH 2, 13:5 and DT p. קלה (the same bedieved); testers' rabbanim, to women with sensitive skin: days 1, 4 and 7 (no sefer found)
  - Who holds otherwise: A day between with no bedikah that counts is a question for a rav: BB 16:2, p. קצז [217]. Against leaving out day 1 or day 7, they are required at least: SA 196:4, the second view there ("ויש אומרים ... ואין להקל"); KDT 4:11 to 12; TH 2, 13:5; DT p. קלה
- `general-ashkenazi`: As Chassidish **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: SSH 196:4:1 and 4, p. תכו [433]: lechatchilah twice a day; after the fact day 1 and day 7 are enough, and neither alone is
  - Who holds otherwise: as Chassidish
- `chabad`: Lechatchilah twice a day, in the morning and before sunset; bedieved one on day 1 (the hefsek does not count) and one on day 7, at any time of day. The app reminds of them and asks about them only once she turns that on, for the days she ticks (ADR 0103, as Chassidish). On a day between, a ticked one with none recorded, or one recorded that does not count, ticked or not, is noted with no question for a rav **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: KDT 4:11 to 12, p. יד [181658:30] ("פעמיים ביום, אחת בבוקר ... ואחת לפני שקיעת החמה")
  - Who holds otherwise: A day between with no bedikah that counts is a question for a rav: BB 16:2, p. קצז [217] (Chassidish). Against leaving out day 1 or day 7, KDT 4:11 to 12, p. יד [181658:30] requires one on each at least
- `mordechai-willig`: One a day, in the morning, is preferred today. The app reminds only of the bedikos she ticks, so she can tick the mornings alone; what a day with none does is as the root **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: AM p. קכו [125] ("נראה דעדיף שתבדוק רק שחרית"); (website), shiur 13
  - Who holds otherwise: Lechatchilah twice a day: the root (SSH 196:4:1); SA 196:4
- `shulchan-aruch`: Lechatchilah twice a day; at least day 1 and day 7. The app reminds of them and asks about them only once she turns that on, for the days she ticks (ADR 0103, as Chassidish). On a day between, a ticked one with none recorded, or one recorded that does not count, ticked or not, is noted with no question for a rav **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: SA 196:4, pp. קסד and קסו [187, 189] ("צריכה להיות בודקת לכתחלה פעמים בכל יום אחת שחרית ואחת סמוך לבין השמשות"; "ויש אומרים שצריך שתבדוק ביום ראשון מהשבעה וביום השביעי ואין להקל"); ROY TH 2, 13:5; RME DT p. קלה
  - Who holds otherwise: A day between with no bedikah that counts is a question for a rav: BB 16:2, p. קצז [217] (Chassidish). Against leaving out day 1 or day 7, SA 196:4 requires them ("ואין להקל"); ROY TH 2, 13:5; RME DT p. קלה
- `ovadia-yosef`: Lechatchilah twice a day (on rising, near bein hashmashos); bedieved once a day; at least day 1 and day 7; a woman prone to stains from a wound inside: day 1 and day 7 even lechatchilah (same seif). The app reminds of them and asks about them only once she turns that on, for the days she ticks (ADR 0103, as Chassidish). On a day between, a ticked one with none recorded, or one recorded that does not count, ticked or not, is noted with no question for a rav **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: TH 2, 13:5, pp. שיז to שיח [345 to 346] ("אבל אם לא בדקה בראשון או בשביעי, לא עלו לה לשבעה נקיים, וצריכה לחזור ולספור"); bedieved, a moch dachuk left in through all of bein hashmashos into the night counts as the day 1 bedikah, with a bedikah on day 7 (same seif, p. שיח [346])
  - Who holds otherwise: A day between with no bedikah that counts is a question for a rav: BB 16:2, p. קצז [217] (Chassidish). Against leaving out day 1 or day 7, TH 2, 13:5 requires them ("לא עלו לה לשבעה נקיים")
- `mordechai-eliyahu`: Lechatchilah twice a day; bedieved day 1 and day 7, once each, the last before sunset; the hefsek does not count; only one in all seven, or two not on the first and last day: ask a chacham, as in most cases she counts again. The app reminds of them and asks about them only once she turns that on, for the days she ticks (ADR 0103, as Chassidish). On a day between, a ticked one with none recorded, or one recorded that does not count, ticked or not, is noted with no question for a rav **(owner's decision until it becomes a setting, ADRs 0082 and 0103)**
  - Who holds it: DT pp. קלד to קלה [143 to 144]; KDH 159 n. ז, p. תרז [629]
  - Who holds otherwise: A day between with no bedikah that counts is a question for a rav: BB 16:2, p. קצז [217] (Chassidish). Against leaving out day 1 or day 7, DT pp. קלד to קלה [143 to 144] requires them, else ask a chacham

### Fixed in code: Hefsek time and moch dachuk

- `chassidish`: Before sunset, and on Erev Shabbos before candle lighting; made between candle lighting and sunset, it counts after the fact; after sunset, by `separation.hefsek-after-sunset` **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: BB 15:12, p. קפו [206] (after candle lighting)
  - Who holds otherwise: After sunset, in great need, a rav may allow a short time: NG Niddah 49:1, pp. תיב to תיג [52833:412 to 413], but not in Eretz Yisrael
- `general-ashkenazi`: Before sunset, and on Erev Shabbos before candle lighting; made between candle lighting and sunset, it counts after the fact; after sunset, by `separation.hefsek-after-sunset` **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: SSH p. תכה [432] (after candle lighting)
  - Who holds otherwise: as Chassidish
- `chabad`: Before sunset and close to it, with no number of minutes; after sunset, by `separation.hefsek-after-sunset`; on Erev Shabbos before candle lighting (bedieved, before sunset); moch dachuk from before sunset until after nightfall, a mitzvah min hamuvchar **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: KDT 4:3 to 5, p. יב [181658:28] ("לפני שקיעת החמה וסמוך לה"; the moch "מלפני שקיעת החמה עד לאחר צאת הכוכבים"), and 4:6 to 7, p. יג [181658:29] (after candle lighting); TK 16:32 n. 55, p. רפח [26965:307] (Piskei Dinim Tzemach Tzedek 196:1, "סמוך לבין השמשות כל מה דאפשר")
  - Who holds otherwise: as the Shulchan Aruch cell
- `shulchan-aruch`: Before sunset; made between candle lighting and sunset, it counts after the fact; made after sunset, by `separation.hefsek-after-sunset` **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: Pischei Taharah p. תמה [642562:462] (after candle lighting)
  - Who holds otherwise: as Chassidish
- `ovadia-yosef`: After mincha ketanah, best near sunset; bedieved from the morning (13:1); a woman who prays arvit does it before arvit, and bedieved, even after arvit or, on Erev Shabbos, after candle lighting, until sunset (13:2); moch dachuk through bein hashmashos (about a quarter hour after sunset) "נכון להחמיר לכתחלה" (13:1); made after sunset, by `separation.hefsek-after-sunset` **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: TH 2, 13:1, p. רלח [266]; 13:2, p. רצ [318]
  - Who holds otherwise: as the root
- `mordechai-eliyahu`: About ten minutes before sunset, not more than half an hour lechatchilah, bedieved from mincha ketanah if the moch dachuk goes in at once; moch dachuk through bein hashmashos (about 18 minutes); with no moch at all, ask a chacham; made after sunset, by `separation.hefsek-after-sunset` **(owner's decision until it becomes a setting, ADR 0147)**
  - Who holds it: DT pp. קכז, קל, קלא [136, 139, 140]
  - Who holds otherwise: KDH 159 n. ב, p. תרו [628]: about half an hour before sunset ("ותבדק עצמה כחצי שעה לפני השקיעה. ואחר כך תניח מוך דחוק באותו מקום עד אחרי צאת הכוכבים")

### Fixed in code: Candle lighting before plag hamincha

- `chassidish`: Candle lighting is the set minutes before sunset, even where that is before plag hamincha, and the last time for the hefsek on Erev Shabbos goes by it; the same for every preset **(kept as it was, ADR 0105)**
  - Who holds it: No sefer read on it yet. It matters only on short days: from a setting of about 58 minutes in Brooklyn's winter and 37 in Helsinki's, and in the far north even at 18. For the hefsek it is the stricter side, as the last time is earlier
  - Who holds otherwise: Not before plag hamincha: Orach Chaim 267:2, as KosherJava cites it, not read; and by which plag
- `general-ashkenazi`: As Chassidish **(ADR 0105)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `chabad`: As Chassidish **(ADR 0105; not searched in the Chabad sefarim)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish
- `shulchan-aruch`: As Chassidish **(ADR 0105)**
  - Who holds it: as Chassidish
  - Who holds otherwise: as Chassidish

### Fixed in code: Mikvah night on Yom Kippur or Tisha B'Av

- `chabad`: Moves to the next night
  - Who holds it: KDT 5:14, p. יח [181658:34] ("(שאסורה לטבול בהם)"; she washes on the eve and again after the fast, then immerses); Hendel ch. 5, 1:ז, p. 148 [85199:146]
  - Who holds otherwise:
- `shulchan-aruch`: Moves to the next night
  - Who holds it: Relations are forbidden on those nights (SA OC 554:1, p. ש [183348:332]: "תשעה באב אסור ברחיצה וסיכה ונעילת הסנדל ותשמיש המיטה"; 615:1, p. קטז [147778:136]: "יום הכיפורים אסור בתשמיש המטה"); the tevilah waits for the next night: SA OC 554:8, p. דש [183348:336] ("אבל בזמן הזה אין טבילה בזמנה הילכך לא תטבול בו וכן נהגו"); 613:12, p. קיב [147778:132] ("בזמן הזה אסור לאשה לטבול ביום הכפורים אפילו הגיע זמן טבילתה בו ביום"); BY OC 554, p. רמב [149278:282] ("הלכך ימתין עד למחר ... וכל שכן ביום הכפורים או בתשעה באב והכי נקטינן"); ROY YT 195 n. רט, p. תלד [438] ("דוחים את הטבילה למוצאי כפור ות"ב"); RME DT p. קעא
  - Who holds otherwise:
- `ovadia-yosef`: Moves to the next night
  - Who holds it: YT 195, note רט, p. תלד [438] ("דוחים את הטבילה למוצאי כפור ות"ב"); when 9 Av falls on Shabbos, a mikvah night on that Friday night is not moved (YT 195:211 and TH 2, 14:3 note, quoted under the Tisha B'Av row above)
  - Who holds otherwise:
- `mordechai-eliyahu`: Moves to the next night
  - Who holds it: DT p. קעא [180] ("אין לאשה לטבול בליל תשעה באב ובליל יום הכיפורים"); DTH 17:24, p. 236 [232] (the same; its Q&A: "אשה הטובלת במוצאי תשעה באב ... ותחפוף שנית במוצאי תשעה באב ותטבול"; posthumous edition only)
  - Who holds otherwise:

### Note: `shulchan-aruch`

Friday night when Tisha B'Av falls on Shabbos is an ordinary mikvah night (SA OC 554:19, p. שו [183348:338]: "אם חל
תשעה באב בשבת מותר בכלן אפילו בתשמיש המטה"; the Rema forbids, "ויש אוסרים תשמיש המטה וכן נוהגין"; YT 195 seif ריא, p.
תלד [438]: "ואפילו למנהגם, אם חל ליל טבילה בליל שבת, מותר בתשמיש המטה, ואין להחמיר"); the app already treats it so, as
its Tisha B'Av is the day of the fast.
