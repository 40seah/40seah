# R. Mordechai Eliyahu preset: the rules chosen, and who holds what

The R. Mordechai Eliyahu preset is a child of the Shulchan Aruch root ([shulchan-aruch.md](shulchan-aruch.md)): the
root's `copy()` with the overrides marked **override** below. It follows his דרכי טהרה, cited by page and paragraph.
For each rule: the value chosen, who holds it, and who holds otherwise, with the key of its Custom setting. Values
set by the owner's decisions of December 2026 are marked **(owner's decision N)**; values his sefarim do not give,
taken from the root, are marked **(inherited, not found)**. Decided in
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only); every quotation below was
checked again on the image in December 2026. Page references give the printed page and, in brackets, the Otzar
position. Abbreviations: DT = Darchei Taharah, third edition, Adar 5746, printed in his lifetime (Otzar id 161506);
DTH = Darchei Taharah Hashalem, Nissan 5771, posthumous, edited by R. Shmuel and R. Yosef Eliyahu (642878); KDH =
Kitzur Shulchan Aruch with his notes Darchei Halachah, written and reviewed in his lifetime, printed 5770 (602084);
SA = Shulchan Aruch YD; ROY = R. Ovadia Yosef; BB = בנה ביתך.

Where DT and DTH differ, the preset follows DT unless the owner decided otherwise; both are given.

## Onah beinonis

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Which days | `vestos.onah-beinonis-days` | Day 30, the day of the sighting counted as day 1 (`DAY_30`) | KDH 155 n. ד, p. תקצז [619] ("שאנו נוהגים יום ל', ולא יום ל"א ... ומונים את היום של הראיה כיום הראשון"); DTH 7:10; DT p. סו [75]; SA 189:1 | Days 30 and 31: BB 8:13. DTH 7:10: some say day 31, "ואין מחמירים כמותם" |
| How long | `vestos.onah-beinonis-length` | The onah of the sighting (`SIGHTING_ONAH`), with the onah before it (next row) | DT p. ס [69] ("חוץ מעונה בינונית שראוי לחשוש גם לעונה הקודמת, כי חוששים לעונה בינונית כלוסת קבוע"); DTH 6:5 | An Ashkenazi woman without a vest kavua keeps night and day and needs no hataras nedarim: DTH 6:5 Q&A ה, p. 93 [91] ("ת: צריכה לפרוש לילה ויום. ולא לעשות התרת נדרים"; posthumous edition only). Night and day, whatever the onset: BB 9:7 |
| The onah before onah beinonis | `vestos.onah-before-beinonis` | Kept, whatever the onset (`ALWAYS`) **override** | DT p. ס [69] ("ראוי"); DTH 6:5 Q&A, p. 93 [91] ("לכן, די לנו אם תחשוש לעונה קודם עונה בינונית ... וליום ההפלגה ויום החודש אין צריך לחשוש עונה קודם") | Not kept: SA 184:2; ROY |
| Long cycles | `vestos.long-cycles` | Set three times that she does not see before day 32, or not after day 28: onah beinonis and yom hachodesh are not kept, only the haflagah; one sighting inside ends it (`THREE_AWAY_HAFLAGAH_ONLY`) **override** | DT p. סז [76] ("כל מספר ימים שנקבע לאשה בג' פעמים, שאינה רואה לפניו או אחריו, הרי הם כוסת חצי קבוע ... ודוקא עד 28 ומ־32 אבל הרואה עד 29 או מ־31 וכ"ש מ־30, חוששת לג' התאריכים"); DTH 7:17 to 7:19 | Always kept: SA 189:1; BB 8:15. After three cycles over 30 days, onah beinonis only: ROY (YT 189:1) |
| Bedikah: which days | `vestos.beinonis-bedikah-days` | Day 30 (`DAY_30`); she stays separated until it is done | DTH 6:11 (as part F read it); KDH 155 n. י ("בכל מקרה אחרי עונה בינונית ואחרי וסת קבוע אסורה לשמש עד שתבדק"); SA 189:4 | Days 30 and 31: BB 11:1 |
| Bedikah: when | `vestos.beinonis-bedikah` | Two bedikos, at the start and the end of the onah kept (day: after sunrise and before sunset; night: at nightfall and before sunrise), and "טוב" a moch dachuk or a white cloth through the onah; a woman at work may do the last about two hours before sunset (`START_AND_END`) **override** | DTH 6:8 to 6:9 and Q&A ז, p. 94 [92] ("בודקת בדיקה פנימית יסודית בתחלת העונה ובסופה"; "ת: כשעתיים לפני השקיעה"); the cloth: Shu"t HaRav HaRashi 5748-49, 154 (in his name, by his assistant: "ואין זה חומרא בלבד, אלא חומרא הקרובה לדין"); KDH n. יא | Once, near the end: ROY TH 3:2. Once, in the day onah: BB 11:1 |

DTH 6:8 speaks of a woman who has no vest haguf and no vest of an hour. For an Or Zarua onah no bedikah is needed.

## Or Zarua (the onah before the vest)

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| For which vestos | `vestos.or-zarua-vestos` | A vest kavua (`KAVUA_ONLY`) **override** | DT p. נח [67] ("ראוי להחמיר"); DTH 6:2 to 6:5 and the Q&A on p. 93 [91] (for a kavua "טוב לחוש"; "ודיינו שהחמרנו בדבר שיש לו עיקר, היינו וסת קבוע"; for a haflagah and a date of a vest that is not kavua, "אין צריך לחשוש עונה קודם") | None: SA 184:2; ROY. Every vest: BB 9:4. KDH 155 n. ב words it with no limit: "יש מקום להחמיר ולפרש עונה קדם היום שצריכה לראות בו" |
| Before carried-over vestos | `vestos.or-zarua-carried-over` | Not kept (`NOT_KEPT`) | DTH 7:16 with the Q&A on p. 91 (part F, image): the date carried over gets no Or Zarua onah ("אבל ביום החודש לאינו קבוע - לא חוששים"). Inferred from two passages | Kept: BB 9:10 |
| On mikvah night | `vestos.or-zarua-on-mikvah-night` | Waived, with a bedikah before (`WAIVED_AFTER_BEDIKAH`) **override** | DTH 6:4 Q&A, p. 92 [90] (part F, image): she may immerse and check before relations, "ת: כן". Asked of the onah before onah beinonis; posthumous edition only | Ask a rav: BB 18:6 |

Part F reports (DT pp. נח to ס) that a woman who sees sometimes by day and sometimes by night keeps the onah before
all three dates. It was not re-read in December 2026 and is not modelled; see
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md).

## Mikvah night

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| After Shabbos or Yom Tov | `separation.mikvah-night-after-rest-day` | Stays; she prepares on the eve (`PREPARE_BEFORE`) **override** | DT p. קמה [154] ("אשה שצריכה לטבול במוצאי שבת ... תחפוף בערב שבת, ותשמור עצמה עד מוצאי שבת"); DTH p. 200 (OCR only); Rema 199:4 | She prepares that night: SA 199:4; ROY TH 3, Tevilah ד |
| The vest's own onah, or day 30 | `separation.vest-onah-on-mikvah-night` | Mikvah night stays, with a note to ask a rav (`ASK_RAV`) **override** | DTH 6:19, p. 98 [96] ("יש המתירים אותה לבעלה ויש האוסרים, לכן במקרה כזה תשאל האשה שאלת חכם"); DT p. סב (part F, image); for every vest (DTH Q&A יב, "ברור שהוא הדין לכל", OCR only) | Moves: SA 184:2 (the root's choice); BB 18:5. Immerses and stays apart on a vest kavua, stays on others: ROY |
| The night of day 31 | `separation.day-31-on-mikvah-night` | Waived (`WAIVED`); moot, as day 31 is not kept | KDH 155 n. ד | For one who keeps day 31, only a bedikah (part F) |

## The edges of the onah

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Day and night | `time.onah-edges` | Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) **(owner's decision 5)** | DT p. נח [67], printed in his lifetime ("ואסורה במשך כל יום ראשון ... מותרת היא בסוף יום ראשון מהשקיעה"); SA 184:4 | DTH 6:1, p. 90 [88], posthumous: the day onah "מהזריחה עד צאת הכוכבים", the night onah "משקיעת החמה ועד זריחתה", so the two overlap from sunset to nightfall. Custom offers it as `SUNRISE_TO_NIGHTFALL` |
| A sighting between sunset and nightfall | `vestos.bein-hashmashos-onset` | A night onset only (`NIGHT_ONLY`) **(owner's decision 7; inherited, not found)** | Not found in DT, DTH or KDH (grep for בין השמשות, שקיעה, אחר השקיעה, לפני צאת הכוכבים, ספק לילה; only hefsek, bedikah and immersion times). The root: PT 184:10 (Chavas Daas) | DTH's overlapping edges would make it both onahs for separation; it does not say how to class an onset |
| Twelve hours (Aviasaf) | `time.twelve-hours` | Not followed (`NOT_KEPT`) **(owner's decision 7)** | Not discussed (grep "י"ב שעות", "12 שעות": none). His onah is the whole day or night "אף אם יש לה שעה קבועה לראיה" (DT p. נח, part F, image); BY 184 | Bach; Shach 184:7 |

## Haflagah

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How counted | `vestos.haflagah-counted` | Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`) **(owner's decision 6)** | DTH 7:13 ("בחשוב ההפלגה יום הראיה עולה לכאן ולכאן, דהינו שיום זה נספר כיום האחרון של ההפלגה הקודמת וכיום הראשון של ההפלגה העתידה"); DTH 7:12 ("בכ' תשרי"); DT p. עא [80] ("הרואה בא' תשרי, ולאחר 20 יום בכ' תשרי"); KDH 155 n. ו ("הפלגה מונין מתחלת ראיה אחת לתחלת ראיה שניה") | DT p. סו [75] counts one example exclusively ("צריכה לחשוש ולפרוש מבעלה בכ"א תשרי"), and DT p. סז [76] mixes the two (16 days, then 2 Cheshvan); DTH corrects both (7:12, 7:16: 17 days, 3 Cheshvan). Onahs from the end of the flow: SAH |
| A longer interval after a shorter cycle | `vestos.longer-interval` | Uprooted (`UPROOTED`) | DTH 7:15, p. 104 [102] ("ואינה חוששת להפלגה ולעונה הבינונית מראיתה הקודמת"); KDH 155 n. ז, p. תקצח [620] ("אם אשה זו תראה באחד מהימים יתבטלו כל חששותיה, חוץ מחשש ליום החדש"); SA root | Kept until passed: Rema 189:13; Taz 189:18; BB 8:10 |

## Yom hachodesh

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| The date of an earlier flow, after a new flow | `vestos.yom-hachodesh-after-new-flow` | Kept once; if she does not see on it, it is gone (`KEPT_ONCE`) | DTH 7:16, p. 104 [102] ("חשש יום החדש הקודם (א' חשון) לא נעקר בראיתה החדשה"); KDH n. ז ("חוץ מחשש ליום החדש"); Rema 189:13 | Only the latest date: ROY |
| A date that fell during a later flow | `vestos.yom-hachodesh-carried` | Not carried (`NOT_KEPT`) **(inherited, not found)** | Not addressed in DT, DTH or KDH (part F and RME.md searched) | Carried a month: BB 8:3 |
| A sighting on the 30th, then a 29-day month | `vestos.missing-30th` | The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`), the same as the root, which takes it from him | DTH 7:11 Q&A ד, p. 103 ("אשה שראתה בל' בחודש, כיון שהוא ראש חודש, תחוש לראש חודש הבא, ואפילו אם יחול ראש חודש בא' בחודש חוששת ליום זה"); KDH 155 n. ה ("ראש חדש ועונה בינונית יהיו באותו יום"). DT p. סו [75] gives the general rule only ("אם ראתה בל' תשרי (שהוא ר"ח חשון) תחשוש בחודש הבא בא' כסלו") | The 29th, the 1st and the next 30th: BB 10:5 |

## During the onah

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| What is forbidden | `vestos.during-the-onah` | Relations and one bed; hugging and kissing permitted, avoided if they may lead further (`AFFECTION_PERMITTED`) **override** | DTH 6:14 (part F, image: "להלכה נוהגים להתיר חבוק ונשוק"); KDH 155 n. א ("מעיקר הדין מתרות שאר קרבות ... ויזהרו גם שלא לישן במטה אחת") | Hugging a stringency: BB 11:1. Forbidden: Taz 184:3 |

## Vest kavua

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How a pattern becomes a vest kavua | `vestos.kavua-activation` | A simple haflagah or date by itself; any other pattern once she accepts it with her rav (`AUTOMATIC_SIMPLE`) | DT p. עא [80] ("וג' הפלגות יכולות להיות רק ע"י 4 ראיות"); every kind is set by the facts in his text; the acceptance step is the app's (ADR 0017) | Every pattern only once she accepts it |
| A stray flow beside a vest kavua | `vestos.beside-kavua` | Kept for its date and haflagah; only onah beinonis is not kept (`STRAY_KEPT`) | DTH 7:8, p. 102 [100] ("צריכה לחשוש גם לוסת הקבוע וגם לשלשת התאריכים ... ויש אומרים שאינה צריכה לחשוש לעונה בינונית, וכן הלכה"); SA 189:14 | Only the kavua: ROY THK 16:11 |

Uprooting a vest kavua needs a bedikah at its time (DT p. ע [79]: "אבל אם לא בדקה, אפילו שלא ראתה, לא נעקר
וסתה"); a vest that is not kavua is uprooted without one if she felt nothing (same page). ROY holds the same.

## Pregnancy, birth, stains

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Pregnancy | `vestos.in-pregnancy` | After three full months from conception (`AT_THREE_MONTHS`) | DT p. פג [92] ("אחר ג' חודשים מלאים מתחילת העבור. (ויש חולקים ולא נוהגים להקל כמותם"); KDH n. טו; SA 189:33 | Once the pregnancy is clear: Igros Moshe YD 3:52 |
| Onah beinonis in early pregnancy when no period comes | `vestos.beinonis-in-early-pregnancy` | Days 60 and 90 too (`DAYS_60_AND_90`) **override** | DT p. פד [93] ("ואם לא ראתה בהם ממשיכה לחשוש לעונה בינונית בלבד עוד פעמיים דהיינו ביום הששים וביום התשעים") | DTH 7:85 softens it to "וטוב". Day 30 only: SA root |
| After a birth | `vestos.kavua-after-birth` | "Nursing" for 24 months, even if she does not nurse; a sighting is kept for its date (after one) and haflagah (after two), not onah beinonis, which "טוב לחוש"; a vest kavua set then counts only within the 24 months, after which her vest from before the pregnancy returns (`KAVUA_WITHIN_24_MONTHS`) **override** | DT pp. פד to פה [93 to 94] ("'מניקה' נחשבת לענין זה 24 חודשים אחרי הלידה, אף אם אשה זו אינה מניקה 24 חודש"; "אשה שקבעה וסת בימי הנקתה, צריכה לחשוש בתוך 24 חודש אלה רק לוסת שקבעה. ואין דין וסת זה כוסת לכל דבר"); KDH 155 n. טו, p. תרא [623] | No vest kavua within 24 months: SA 189:33; BB 22. Only while nursing in practice: ROY |
| A stain, or a shailah not about a bedikah answered niddah | fixed in code | Sets no vest | DT p. סט (part F, image) | |
| Blood found on a bedikah | `vestos.bedikah-blood` | A sighting: the vest is reckoned from the bedikah that found it (`AS_A_SIGHTING`), as the root | DTH 6:9 Q&A ו, p. 94 [92] ("תחשוש לווסת מהבדיקה ולא מהראיה"), said of a red spot found on a bedikah in the onah before the flow came | No vest: ROY TH 2:3. After three such periods, the onah before each vest: ROY THK 2:8. The page does not say that a bedikah alone, with no flow after it, sets a vest |

## The hefsek and the seven days

| Rule | Key | R. Mordechai Eliyahu | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Earliest day of the hefsek | `separation.hefsek-earliest-day` | Day 5 from the onset, the seven days from day 6 (`DAY_5`, the app's rule before this setting) **override** | DT p. קכז [136] ("אבל במקרים רגילים יש להמתין חמישה ימים"); DT p. קלט [148] (in the case of a wound: "והיום השישי יהיה היום ראשון לז' נקיים"); Rema 196:11 | Four days: SA 196:11; ROY. Some wait six or seven; "ראוי לא לנהוג חומרות אלו" (DT p. קמ, OCR only) |
| Bedikos in the seven days | fixed in code | Lechatchilah twice a day; bedieved day 1 and day 7, once each, the last before sunset; the hefsek does not count; only one in all seven: ask a chacham | DT pp. קלד to קלה [143 to 144] | The same in the root and ROY |
| Hefsek time and moch dachuk | fixed in code | About ten minutes before sunset, not more than half an hour lechatchilah, bedieved from mincha ketanah; moch dachuk through bein hashmashos (about 18 minutes) | DT pp. קכז, קלא [136, 140] | The same in the root and ROY, with ROY's bedieved margins |
| Yom Kippur or Tisha B'Av | fixed in code | Moves to the next night | DT p. קעא [180] ("אין לאשה לטבול בליל תשעה באב ובליל יום הכיפורים") | |
| The night of a Tisha B'Av put off from Shabbos to Sunday | `separation.tisha-bav-put-off` | Mikvah night stays, with a note to ask a rav (`ASK_RAV`) **override** | DT p. קעא [180] ("ט' באב, שחל בשבת ונדחה ליום ראשון, יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים") | Moves: the root; ROY YT 195 n. רט |
