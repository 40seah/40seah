# R. Ovadia Yosef preset: the rules chosen, and who holds what

The R. Ovadia Yosef preset is a child of the Shulchan Aruch root ([shulchan-aruch.md](shulchan-aruch.md)): the root's
`copy()` with the overrides marked **override** below. It follows his טהרת הבית, cited by volume, siman and seif,
with טהרת הבית הקצר, which he reviewed and approved ("וסמכתי את ידי על כל אשר כתב בספרו ... להלכה ולמעשה"), and
ילקוט יוסף, ילקוט טהרה of R. Yitzchak Yosef, which restates his rulings and sometimes adds a number he did not
give. For each rule: the value chosen, who holds it, and who holds otherwise, with the key of its Custom setting.
Values set by the owner's decisions of December 2026 are marked **(owner's decision N)**; values read off a
definition rather than stated are marked **(inferred)**. Decided in
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only); every quotation below was
checked again on the image in December 2026. Page references give the printed page and, in brackets, the Otzar
position. Abbreviations: TH = Taharas Habayis (vol. 1: 655320; vol. 2: 655321; vol. 3: 655322; edition 5779); THK =
Taharas Habayis Hakatzar (643051); YT = Yalkut Yosef, Yalkut Taharah (687329); SA = Shulchan Aruch YD; RME = R.
Mordechai Eliyahu; BB = בנה ביתך.

## Onah beinonis

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Which days | `vestos.onah-beinonis-days` | Day 30 (`DAY_30`) | TH 1, 2:6 note, p. פו [136] ("אולם אנו אין מנהגינו כן, אלא כדעת מרן שקבלנו הוראותיו, ובפרט שכן דעת רוב האחרונים, שא"צ לפרוש אלא ביום השלשים"); SA 189:1 | Day 31 too: the Pri Deah ("ומכל מקום גם ביום ל"א ראוי לחוש"), whom he quotes and rejects; BB 8:13. Day 31 is the Ashkenazi custom (THK 2:3) |
| How long | `vestos.onah-beinonis-length` | The onah of the last sighting (`SIGHTING_ONAH`) | TH 1, 2:6 note, p. פה [135] ("ולכן העיקר לדידן להורות שדי בעונה אחת לעונה בינונית, כפי זמן ראייתה האחרונה"); SA 184:2 | Night and day: the Kreisi Upleisi and SAH, whom he quotes there; R. M. Sternbuch, Toras Hamishpachah, pp. כח and ל (Otzar 859), whom he quotes in gilyon 43 without naming the author; BB 9:7 |
| The onah before onah beinonis | `vestos.onah-before-beinonis` | Not kept (`NEVER`) | TH 1, 2:1 note, p. סב [112] ("והכי נקטינן", the last line of his note); THK 2:2 | Kept: RME DT p. ס. Those who kept it may stop with hataras nedarim (TH 1, 2:1 note, part F) |
| Long cycles | `vestos.long-cycles` | After three periods in a row that began on day 31 or later, day 30 is not kept (`AFTER_THREE_PAST_30`) **override** | YT 189:1, p. רי [214] (R. Yitzchak Yosef's words, in brackets: "ואשה שהוחזקה ג' פעמים רצופות שאינה רואה דם אלא לאחר ל' יום, וכגון שרואה מ-31 יום ומעלה, אינה צריכה לחוש ליום ה-30"); TH 1, 3:8 note, p. קנט [209], his own, gives no number: after first requiring day 30 he relies on the Ritva where she always sees after day 30 and "הוחזקה שלא לראות", "וכן נראה עיקר למעשה. והמחמיר תע"ב"; THK 2:3, 16:14 | Always kept: SA 189:1; BB 8:15. Two days from day 30, with the date too: RME DT p. סז |
| Bedikah: which days | `vestos.beinonis-bedikah-days` | Day 30 (`DAY_30`); she stays separated until it is done | TH 1, 3:5; THK 3:3 to 3:5 ("אסור לה לשמש עם בעלה עד שתבדק עצמה"); SA 189:4 | Days 30 and 31: BB 11:1 |
| Bedikah: when | `vestos.beinonis-bedikah` | Once, in the onah kept (day or night, by her last onset), near its end; better at its start and its end (`ONCE_NEAR_END`) | TH 1, 3:2, p. קלה [185] ("ועיקר הבדיקה תהיה קרוב לסוף העונה, וטוב שתהיה הבדיקה בתחלת העונה וגם בסופה") | Start and end, with a cloth between: RME DTH 6:8. A cloth through the onah, Chavas Daas: "המנהג פשוט שלא כדברי החוות דעת" (TH, part F) |

## Or Zarua (the onah before the vest)

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| For which vestos | `vestos.or-zarua-vestos` | None (`NONE`) | TH 1, 2:1 note, p. סב [112] ("והכי נקטינן"); YT 184:2 (part F, image: "שכולם פסקו להקל נגד חומרת האור זרוע") | A vest kavua: RME. Every vest: BB 9:4; Ben Ish Chai, Tzav 1 |
| Before carried-over vestos | `vestos.or-zarua-carried-over` | Not kept (`NOT_KEPT`); moot | as above | Kept: BB 9:10 |
| On mikvah night | `vestos.or-zarua-on-mikvah-night` | Waived (`WAIVED`); moot | as above | Ask a rav: BB 18:6 |

## Mikvah night

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| After Shabbos or Yom Tov | `separation.mikvah-night-after-rest-day` | Stays; she washes and combs that night (`PREPARE_THAT_NIGHT`) | TH 3, Dinei Tevilah ד, p. רלז [267] ("ואם חל ליל טבילתה במוצאי שבת ובמוצאי יום טוב שאי אפשר לחוף מבעוד יום תחפוף ותרחץ בליל טבילתה") and note, p. רלח [268] ("אבל מנהגנו בא"י כדברי מרן, שחופפת ורוחצת וטובלת בליל מוצאי שבת"); SA 199:4 | On the eve: Rema 199:4; RME DT p. קמה; BB. On other nights she begins by day ("המנהג הכשר שתתחיל לחפוף ולרחוץ מבעוד יום", same page) |
| The vest's own onah, or day 30 | `separation.vest-onah-on-mikvah-night` | A vest kavua: she immerses, and they stay apart that night. Any other vest, and day 30: mikvah night stays, with relations (`KAVUA_APART_OTHERS_STAY`) **override** **(owner's decision 1 for day 30)** | THK 2:20, p. לו [35] ("ואם אין לה וסת קבוע, מותר לה לטבול ולשמש עם בעלה אף אם חל ליל טבילתה בעונה הסמוכה לוסתה בכל תאריכי הפרישה (הנזכרים לעיל סעיף ג)"; with a kavua "אסור לה לשמש עם בעלה ... ומכל מקום מותר לה לטבול (בברכה)"); TH 1, 2:15 and note ("יש לסמוך על דברי המקילים", part F); Knesses Yechezkel 33 | Day 30: YT 184 note כא, p. קח [112], reports from ספר אב"ש that R. Ovadia Yosef ruled in practice that she may not immerse on the night of onah beinonis ("ששמע כן ממרן אאמו"ר זיע"א, שהורה כן למעשה"), brings THK permitting, and ends "אבל להקל גם בעונה בינונית צ"ע בזה". Moves: the root; BB 18:5. Ask a chacham: RME |
| The night of day 31 | `separation.day-31-on-mikvah-night` | Waived (`WAIVED`); moot, as day 31 is not kept | TH 1, 2:6 note | Ask a rav: BB 18:6 |
| The night of a Tisha B'Av put off from Shabbos to Sunday | `separation.tisha-bav-put-off` | Moves to the next night (`MOVES`), as the root | YT 195, note רט, p. תלד [438], moves mikvah night from "ליל ת"ב" without distinction. Friday night, when Tisha B'Av is on Shabbos, stays (seif ריא: "ואפילו למנהגם, אם חל ליל טבילה בליל שבת, מותר בתשמיש המטה, ואין להחמיר") | Ask a rav: RME DT p. קעא |

## The edges of the onah

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Day and night | `time.onah-edges` | Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) | TH 1, 2:1 (part F, image: "לענין זה היום הוא מהנץ החמה ועד שקיעתה"); THK 2:2; SA 184:4 | Sunrise to nightfall: RME DTH 6:1. Dawn: Aruch Hashulchan 184:27 |
| A sighting between sunset and nightfall | `vestos.bein-hashmashos-onset` | A night onset only (`NIGHT_ONLY`), even for Rabbeinu Tam's sunset | TH 1, 2:5 note, p. פ [130] ("שלענין וסת השקיעה חשובה לילה ודאי") | Both onahs: Taharah Kehalachah (OCR only) |
| Twelve hours (Aviasaf) | `time.twelve-hours` | Not followed (`NOT_KEPT`) | TH 1, 2:1 note, p. סג [113] ("שלעולם הפרישה יום או לילה ולא יותר. והכי נקטינן"); THK 2:2 | Bach; Shach 184:7; Chochmas Adam 108:2 |

## Haflagah

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How counted | `vestos.haflagah-counted` | Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`) | TH 1, 3:1 note (part F, image: "לעולם אין מחשבים את ההפלגה אלא מהיום הראשון של הראיה"); YT 189:1 ("החל מיום תחילת וסתה"; the day of onset is day 1) | Onahs from the end of the flow: SAH; Chabad |
| A longer interval after a shorter cycle | `vestos.longer-interval` | Uprooted: only the last interval (`UPROOTED`) **(owner's decision 2; inferred)** | YT 189:2, p. ריג [217] ("וכן ליום ההפלגה האחרונה רק פעם אחת, וכיון שעבר אותו היום ולא ראתה, שוב אינה חוששת לו בפעם הבאה"); THK 16:12 ("זמן ההפלגה האחרונה"). Read off his definition of the dates kept; no passage takes up the Rema and Shach by name | Kept until passed: Rema 189:13; Taz 189:18; BB 8:10 |

## Yom hachodesh

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| The date of an earlier flow, after a new flow | `vestos.yom-hachodesh-after-new-flow` | Not kept: only the last flow's date (`LATEST_ONLY`) **override** **(owner's decision 2; inferred)** | YT 189:2, p. ריג [217] ("ולתאריך החודש האחרון חוששת רק פעם אחת"); THK 16:12 ("התאריך החדשי האחרון") | Kept once: Rema 189:13; Shach 189:31; RME DTH 7:16 (the root) |
| A date that fell during a later flow | `vestos.yom-hachodesh-carried` | Not carried (`NOT_KEPT`) **(owner's decision 2; inferred)** | as above: only the last flow's date, once | Carried a month: BB 8:3 |
| A sighting on the 30th, then a 29-day month | `vestos.missing-30th` | The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`) **(owner's decision 4)** | Not found in his sefarim (searched YT 189, pos 213 to 220; THK 16; TH 1; grep חודש חסר, "ל' לחודש"). Taken from RME DTH 7:11 Q&A ד | The 29th, the 1st and the next 30th: BB 10:5 |

## During the onah

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| What is forbidden | `vestos.during-the-onah` | Relations and one bed; hugging and kissing permitted by law (`AFFECTION_PERMITTED`) **override** | TH 1, 2:2, p. סה [115] ("חיבוק ונישוק מותר מן הדין"; "ומכל מקום לא יישן עמה במטה אחת באותה עונה, פן תראה באמצע השינה ולא תרגיש עד אור הבוקר") | THK 2:9, p. לא [30]: one bed only "בקרוב בשר", and "והמחמיר ... אפילו הוא בבגדו והיא בבגדה, תבוא עליו ברכה"; hugging: "והמחמיר לפרוש ... תבוא עליו ברכה". Hugging a stringency: BB 11:1. Forbidden: Taz 184:3 |

Light or suggestive talk in the onah is not mentioned in TH or THK; the help card's line on it is the app's, not his.

## Vest kavua

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How a pattern becomes a vest kavua | `vestos.kavua-activation` | A simple haflagah or date by itself; any other pattern once she accepts it with her rav (`AUTOMATIC_SIMPLE`) | THK 16:2 to 16:6 (part F, image): every kind is set by the facts, three times in a row in the same onah ("קביעת הוסת נעשית דוקא אם ארע כן שלש פעמים ברציפות באותה עונה"), a haflagah by four sightings. The acceptance step is the app's (ADR 0017); YT 189 (OCR only) leaves a dilug or sirug kavua to a rav in practice | Every pattern only once she accepts it |
| A stray flow beside a vest kavua | `vestos.beside-kavua` | Only the kavua is kept (`KAVUA_ONLY`) **override** | THK 16:11, p. רלז [236] ("צריך בעלה לפרוש ממנה בעונת וסתה הקבוע בלבד, ואינו צריך לחשוש לתאריכים אחרים כל זמן שלא עקרה קביעות וסתה הקודמת"); 16:10: once it is uprooted she keeps the three dates. A general statement; a stray flow is not named | Kept for its date and haflagah: SA 189:14; RME DTH 7:8 |

A vest kavua is uprooted by three misses only if she checked at its time ("אבל אם לא בדקה עצמה ... לא עקרה", THK
16, part F); a vest that is not kavua by one miss; with a kavua there is no onah beinonis (TH 1, 2:6 note).

## Pregnancy, birth, stains

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Pregnancy | `vestos.in-pregnancy` | From three full months (`AT_THREE_MONTHS`); before that "ראוי להחמיר" even when the pregnancy is known | YT 184:10, pp. ק to קא [104 to 105] ("ובג' חודשים הראשונים אף שבזמן הזה תיכף שנכנסת להריון היא מסולקת דמים, ראוי להחמיר בדבר"); TH 1, 2:7 and note (part F); THK 2:10 | Once the pregnancy is clear: Igros Moshe YD 3:52 |
| Onah beinonis in early pregnancy when no period comes | `vestos.beinonis-in-early-pregnancy` | Day 30 only (`DAY_30`) | Not mentioned; the root | Days 60 and 90: RME DT p. פד |
| After a birth | `vestos.kavua-after-birth` | While she is nursing in practice, no vest kavua, and a sighting is kept like a vest that is not kavua, with onah beinonis "ראוי"; once she stops nursing, ordinary vestos, even within 24 months, from a "stopped nursing" entry (`WHILE_NURSING`) **override** **(owner's decision 3; inferred for a woman who does not nurse)** | TH 1, 2:8, p. צא [141] ("שמניקה בפועל"; "אולם בזמנינו נשתנו הטבעים ... ולכן יש לחוש לוסתה"); YT 189:5, p. רטז [220] ("ואף על פי שאינה קובעת וסת, מ"מ אם ראתה דם חוששים לאותה ראיה ... וכן ראוי לחוש ולהחמיר גם בעונה בינונית, ובזה המיקל יש לו על מה לסמוך"); THK 2:11 (OCR only) | 24 months whatever she does: SA 189:33; BB 22. A kavua can be set, valid within the 24 months: RME DT p. פה |
| A stain, or a shailah not about a bedikah answered niddah | fixed in code | Sets no vest | TH 1, 2:3 note (part F, image: "שאין בכתמים משום וסת"); THK 2:8 | |
| Blood found on a bedikah | `vestos.bedikah-blood` | Once, no vest. After three periods each with such a bedikah one or two onahs before the flow, the onah before each vest is kept, until three periods in a row come without one (`AFTER_THREE`) **override** **(inferred: when it ends)** | THK 2:8, p. ל [29] ("מן הדין אין ... נחשבת לעונת וסתה ... וארע כן שלש פעמים ... צריך בעלה לפרוש ממנה"); TH 1, 2:3 note (part F, image: "ובשל סופרים הלך אחר המיקל"). The text gives no end; it was set by three, so three without end it (SA 189:2) | The bedikah's onah kept even once, "וטוב להחמיר": THK 2:8, for Custom. A sighting: SA 190:54 (the root); RME |

## The hefsek and the seven days

| Rule | Key | R. Ovadia Yosef | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Earliest day of the hefsek | `separation.hefsek-earliest-day` | Day 4 from the onset, the seven days from day 5 (`DAY_4`) **(owner's decision 8)** | TH 2, 13:11, p. תי [438]: six onahs, three full days, from relations, "וכן נוהגים הספרדים ועדות המזרח שהולכים אחר הוראות מרן השלחן ערוך"; note, p. תכב [450]: "ולפיכך לא נהגו העולם בכל מקומותינו אלא להמתין ארבעה ימים בלבד", and with no relations, "אולם למעשה אנו נוהגים להורות כדעת מרן להקל בלא שימשה" (no wait at all). The app does not record relations, so the preset counts from the onset, the strictest case of his rule | Five days: Rema 196:11, "the custom of all of Ashkenazi descent" (TH there); RME DT p. קכז. Some wait seven, "והמיקל נשכר" (TH there). An Ashkenazi wife of a Sephardi follows her husband (YT 192 note, p. רפה [289]) |
| Bedikos in the seven days | fixed in code | Lechatchilah twice a day (on rising, near bein hashmashos); bedieved once a day; at least day 1 and day 7 | TH 2, 13:5, pp. שיז to שיח [345 to 346] ("אבל אם לא בדקה בראשון או בשביעי, לא עלו לה לשבעה נקיים, וצריכה לחזור ולספור") | A woman prone to stains from a wound: day 1 and day 7 even lechatchilah (same seif) |
| Hefsek time and moch dachuk | fixed in code | After mincha ketanah, best near sunset; bedieved from the morning; on Erev Shabbos before candle lighting, bedieved until sunset; moch dachuk through bein hashmashos "נכון להחמיר לכתחלה" | TH 2, 13:1, p. רלח [266]; 13:2, p. רצ [318] | The same in the root and RME |
| Yom Kippur or Tisha B'Av | fixed in code | Moves to the next night | YT 195, note רט, p. תלד [438] ("דוחים את הטבילה למוצאי כפור ות"ב") | |
