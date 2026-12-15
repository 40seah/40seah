# Shulchan Aruch preset (root): the rules chosen, and who holds what

The Shulchan Aruch preset follows the Mechaber, R. Yosef Karo, Shulchan Aruch Yoreh Deah, cited by siman:seif, with the
Beis Yosef where the Shulchan Aruch is silent and he is not. It is a root preset: it names every rule. The Sephardi
presets of R. Ovadia Yosef and R. Mordechai Eliyahu are its `copy()` with overrides. For each rule: the value
chosen, who holds it, and who holds otherwise, with the key of its Custom setting. Where the Shulchan Aruch does not
speak to a rule, the row says so, and the value is a choice, marked **(choice)**, with its reason. Decided in
[ADR 0044](../adr/0044-shulchan-aruch-and-sephardi-presets.md).

Sources were read from the page images in Otzar HaChochma unless marked (OCR only). Edition: שלחן ערוך השלם,
Friedman edition, vol. טז, YD 183 to 202 (Otzar id 147781); Tur with Beis Yosef and Bach, Shiras Devorah (149282).
Page references give the printed page and, in brackets, the Otzar position. Abbreviations: SA = Shulchan Aruch YD;
BY = Beis Yosef; PT = Pischei Teshuvah; BB = בנה ביתך; ROY = R. Ovadia Yosef (TH = Taharas Habayis, THK =
Taharas Habayis Hakatzar, YT = Yalkut Yosef, Yalkut Taharah); RME = R. Mordechai Eliyahu (DT = Darchei Taharah
5746, DTH = Darchei Taharah Hashalem 5771).

## Onah beinonis

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Which days | `vestos.onah-beinonis-days` | Day 30 (`DAY_30`), the day of the sighting counted as day 1 | SA 189:1, p. סד [87] ("חוששת ליום שלשים לראייתה שהוא עונה בינונית לסתם נשים"); SA 184:12 ("שהיא שלשים יום"); Tur 189; Bach 189:1; ROY; RME | Day 30 and the date: BY and Bach 189 s.k. 15, Perishah, Taz 189:14, 17. The date only: Shach 189:1, 30. Days 30 and 31: BB 8:13. Day 31 and the date: Chavas Daas (PT 189:10) |
| How long | `vestos.onah-beinonis-length` | The onah of the sighting (`SIGHTING_ONAH`) | SA 184:2 ("צריך לפרוש ממנה עונה אחת ... בין שקבעה וסת בשלש פעמים או בפעם אחת") with 189:1; Bach 189:1 ("וצריך לפרוש עונה אחת כשהגיע יום שלשים") | Night and day: Kreisi Upleisi (via Machatzis Hashekel); SAH 189; BB 9:7. The onah before as well: RME (see `vestos.onah-before-beinonis`) |
| The onah before onah beinonis | `vestos.onah-before-beinonis` | Not kept (`NEVER`) | SA 184:2 (one onah); BY 184 rejects the Or Zarua; Taz 184:2 ("ותמוה הוא להחמיר על מה שמפורש בתלמוד לקולא, בפרט בוסתות דרבנן") | Kept ("ראוי"): RME DT p. ס [69], DTH 6:5. After a night onset: the Pupa Rav (BB 9 n. 10), Sugah 31:3 |
| Long cycles | `vestos.long-cycles` | Always kept; only a vest kavua exempts (`ALWAYS_KEPT`) | SA 189:1 ("כל אשה שאין לה וסת קבוע"), with no exemption for long cycles; the exemption by a kavua is the Taz's reading (189:1); BB 8:15 | After three cycles longer than 30 days: Sidrei Taharah 189:20; Igros Moshe YD 3:46; ROY (YT 189:1). Two or more days from day 30, three times: RME DT p. סז [76] |
| Bedikah: which days | `vestos.beinonis-bedikah-days` | Day 30 (`DAY_30`); she stays separated until it is done | SA 189:4, p. סד [87] ("ועונה בינונית שהיא לשלשים יום דינה כוסת קבוע", that is, "אסורה לשמש עד שתבדוק"); SA 184:9 with Rema ("או שהוא יום שלשים ... והכי נהוג"); BY and Bach on 189:4 | Days 30 and 31: BB 11:1 |
| Bedikah: when | `vestos.beinonis-bedikah` | Once, in the onah that is kept, near its end (`ONCE_NEAR_END`) **(choice)** | SA 184:9 ("שאר נשים צריכות בדיקה כשיגיע הוסת") says a bedikah in the onah and not when in it. Near its end follows TH 3:2 ("ועיקר הבדיקה תהיה קרוב לסוף העונה"), the nearest Sephardi statement | In the day onah, before sunset: BB 11:1, SAH 189 s.k. 1. At the start and end of the onah: RME DTH 6:8 |

## Or Zarua (the onah before the vest)

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| For which vestos | `vestos.or-zarua-vestos` | None (`NONE`) | SA 184:2, p. ו [29] ("עונה אחת"); BY 184 ("שאין לחוש בזה"); Taz 184:2; PT 184:4 calls the Or Zarua "שלא נזכר בשו"ע כלל"; ROY TH 2:1 | Every vest: Shach 184:7 (with Bach), BB 9:4. A vest kavua only: RME DT p. נח [67] ("ראוי להחמיר") |
| Before carried-over vestos | `vestos.or-zarua-carried-over` | Not kept (`NOT_KEPT`); moot, as no vest has an Or Zarua onah | as above | Kept: BB 9:10 |
| On mikvah night | `vestos.or-zarua-on-mikvah-night` | Waived (`WAIVED`); moot, as no vest has an Or Zarua onah | as above; PT 184:4 (Tiferes LeMoshe, Chasam Sofer YD 179: lenient on mikvah night even for those who keep it) | Ask a rav: BB 18:6. Not waived: Agurah |

## Mikvah night

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| After Shabbos or Yom Tov | `separation.mikvah-night-after-rest-day` | Stays; she prepares that night, after Shabbos (`PREPARE_THAT_NIGHT`) | SA 199:4, p. רטז [239] ("חל טבילתה במוצאי שבת שאי אפשר לחוף מבעוד יום תחפוף בליל טבילתה"); ROY TH 3, Tevilah ד | Rema 199:4: "ומכל מקום מנהג יפה הוא שתרחץ היטב בערב שבת ובמוצאי שבת תחוף ותסרוק מעט" (washes well on the eve, combs briefly that night); RME DT p. קמה [154] and Chassidish: prepares on the eve. When Motzaei Shabbos is Yom Tov, all agree she prepares on Erev Shabbos (SA 199:6) |
| The vest's own onah, or day 30 | `separation.vest-onah-on-mikvah-night` | Mikvah night moves (`MOVES`) **(choice)** | The Shulchan Aruch does not speak of mikvah night here. Relations are forbidden for the whole onah of every vest, kavua or not (SA 184:2, "בין שקבעה וסת בשלש פעמים או בפעם אחת"; 189:2, "ואסורה לשמש כל אותה העונה"), and day 30 is like a vest kavua (189:4). BB 18:5; Chavas Daas 184:13 | Permitted: Knesses Yechezkel 33. On a vest that is not kavua: ROY TH 2:15 ("יש לסמוך על דברי המקילים"). Ask a chacham: RME DTH 6:19 |
| The night of day 31 | `separation.day-31-on-mikvah-night` | Waived (`WAIVED`); moot, as day 31 is not kept | SA 189:1 (day 30 only) | Ask a rav: BB 18:6 |

A mikvah night moved for an onah may fall on Friday night or Yom Tov night (Rema 197:2; ADR 0043). The Rema is
the source; the Mechaber in 197:2 does not disagree that immersion in its time is a mitzvah.

## The edges of the onah

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Day and night | `time.onah-edges` | Sunrise to sunset; sunset to sunrise (`SUNRISE_AND_SUNSET`) | SA 184:4 to 5, p. י [33] ("אם רגילה לראות בהנץ החמה ... אינה אסורה אלא ביום"); PT 184:10, p. יא [34], citing Chavas Daas ("דלענין וסתות חשבינן משקיעת החמה עד צאת הכוכבים ... ללילה"); ROY TH 2:1 | Aruch Hashulchan 184:27: dawn. The day onah until nightfall: RME DTH 6:1 (posthumous) |
| A sighting between sunset and nightfall | `vestos.bein-hashmashos-onset` | A night onset only (`NIGHT_ONLY`) | PT 184:10 (Chavas Daas, as above); ROY TH 2:5 note; BB 9:2 | Both onahs: Taharah Kehalachah 24:9 to 10 (OCR only) |
| Twelve hours (Aviasaf) | `time.twelve-hours` | Not followed (`NOT_KEPT`) | BY 184 ("ומכל מקום נראה שאין לחוש לכך מאחר שהפוסקים לא הזכירוהו"), as the Taz 184:2 quotes him; Taz 184:2 ("הלכה פסוקה בידינו שאסורה כל היום אפילו אם הוא יום ארוך"); ROY TH 2:1 | Bach; Shach 184:7; Chochmas Adam 108:2 |

## Haflagah

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How counted | `vestos.haflagah-counted` | Days, onset to onset, both counted (`DAYS_ONSET_TO_ONSET`) | SA 189:2 ("שתראה ארבע פעמים וביניהם שלשה זמנים שוין"); Rema 189:13, p. עב [95] ("דהולכין תמיד אחר תחילת הראיה וכן עיקר"); its example counts both days: 1 Nissan to 20 Nissan is twenty, and "ט' באייר שהוא יום עשרים מראיית יום עשרים"; Noda BiYehuda Tinyana YD 83 (PT 189:9), days, not onahs | Onahs, from the end of the flow: SAH 189 s.k. 3; Chabad. Onahs: the "gadol echad" in Noda BiYehuda |
| A longer interval after a shorter cycle | `vestos.longer-interval` | Uprooted: only the latest interval (`UPROOTED`) | BY 189 on the Tur ("ואם לא ראתה"): if she saw in between, the longer interval is not kept (as Taz 189:18 and Shach 189:31 report him); Shach 189:31, p. עו [99] ("אבל באמת נראה עיקר דאם ראתה באחד באייר אין צריכה לחוש לט' בו"); Bach; Kreisi Upleisi; Sidrei Taharah 189:14; ROY; RME DTH 7:15 | Kept until a period passes it: Rema 189:13 ("ראתה באחד באייר או לא ראתה"); Taz 189:18 ("וכן נראה לי עיקר"); Minchas Yaakov; BB 8:10 |

## Yom hachodesh

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| The date of an earlier flow, after a new flow | `vestos.yom-hachodesh-after-new-flow` | Kept once (`KEPT_ONCE`, the app's behaviour before this setting) | Rema 189:13 ("חוששת לאחד באייר מפני ראש חודש ניסן" after a sighting on 20 Nissan); Shach 189:31 ("וחוששת נמי לעשרים באייר"); RME DTH 7:16 ("לא נעקר בראיתה החדשה") | Only the latest flow's date: ROY THK 16:12, YT 189:2 (read off his definition) |
| A date that fell during a later flow | `vestos.yom-hachodesh-carried` | Not carried (`NOT_KEPT`) **(choice)** | Not addressed in SA 189 or its commentaries (part B, "not found"). Chosen because vestos are rabbinic and "בוסתות דרבנן שומעין להקל" (Shach 189:76), and because both Sephardi presets read so | Carried a month: BB 8:3; SAH 189 s.k. 38 |
| A sighting on the 30th, then a 29-day month | `vestos.missing-30th` | The 1st, Rosh Chodesh (`FIRST_OF_FOLLOWING_MONTH`) **(choice)** | Not addressed in SA 189 or its commentaries (part B, "not found"). Chosen as RME rules: DTH 7:11 Q&A ד ("ואפילו אם יחול ראש חודש בא' בחודש חוששת ליום זה"); KDH 155 n. ה | The 29th, the 1st and the next 30th: BB 10:5. The 30th and the 1st: the Bach (as R. M. Estreicher brings it) |

## During the onah

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| What is forbidden | `vestos.during-the-onah` | Relations only; one bed, light talk and other closeness are not forbidden (`RELATIONS_ONLY`) | SA 184:2 ("ולא משאר קריבות אלא מתשמיש המטה בלבד"); Rema 184:10 ("דכל מיני קורבה ואהבה שרי מלבד תשמיש"); BY; Shach 184:6 reads the SA as permitting hugging and kissing | Hugging and kissing forbidden: Taz 184:3; Terumas Hadeshen 250. A stringency: Bach (Shach 184:6, "המחמיר בהא תבא עליו ברכה"); BB 11:1. One bed forbidden: SAH 184 s.k. 6; RME |

The help card lists "relations, one bed and light talk" for the other options; the Shulchan Aruch forbids relations
only, so `RELATIONS_ONLY` has a help card of its own.

## Vest kavua

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| How a pattern becomes a vest kavua | `vestos.kavua-activation` | A simple haflagah or date by itself; any other pattern once she accepts it with her rav (`AUTOMATIC_SIMPLE`) | SA 189:2 (every kind is set by the facts, three times; a haflagah by four sightings) and 189:13 (all in one onah). Accepting the complex patterns with a rav is the app's choice (ADR 0017), not the Shulchan Aruch's; YT 189 (pos 218 to 219, OCR only) leaves a dilug or sirug kavua to a rav in practice | Every pattern only once she accepts it (the app's other option) |
| A stray flow beside a vest kavua | `vestos.beside-kavua` | Kept: its date and haflagah, besides the kavua (`STRAY_KEPT`) | SA 189:14, p. פ [103] ("היתה רגילה לראות יום עשרים ... ושינתה ליום שלשים זה וזה אסורים"); RME DT p. סט, DTH 7:8 ("צריכה לחשוש גם לוסת הקבוע וגם לשלשת התאריכים") | Only the kavua: ROY THK 16:11; the Code of Jewish Family Purity, pp. 72 to 74 (the app today, partly) |

## Pregnancy, birth, stains

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Pregnancy | `vestos.in-pregnancy` | From three months (`AT_THREE_MONTHS`) | SA 189:33, p. צו [119] ("מעוברת לאחר שלשה חדשים לעיבורה ... אינה קובעת וסת"); 189:34 and 184:7 ("משהוכר עוברה") | Once the pregnancy is clear: Igros Moshe YD 3:52 |
| After a birth | `vestos.kavua-after-birth` | No vest kavua for 24 months, even if the child died or was weaned; a sighting then is kept as an irregular period (`EXEMPT_24_MONTHS`) | SA 189:33 ("ומניקה כל עשרים וארבעה חודש ... אפילו מת הולד או גמלתו ... ומכל מקום חוששת לראיה שתראה כדרך שחוששת לוסת שאינו קבוע"); 189:34; 184:7 | Only while nursing in practice: ROY TH 2:8. A kavua can be set, valid within the 24 months: RME DT p. פה. Vestos resume: Igros Moshe YD 3:52 |
| Onah beinonis in early pregnancy when no period comes | `vestos.beinonis-in-early-pregnancy` | Day 30 only (`DAY_30`) | SA 189:1 (day 30 "לראייתה", from her last sighting); nothing on day 60 or 90 in SA 189 or 184 | Days 60 and 90 too, until three months: RME DT p. פד ("ממשיכה"); DTH 7:85 ("וטוב") |
| A stain, or a shailah not about a bedikah answered niddah | fixed in code | Sets no vest | SA 190 (not read here); ROY TH 2:3 note ("שאין בכתמים משום וסת"); RME DT p. סט | |
| Blood found on a bedikah | `vestos.bedikah-blood` | A sighting: the bedikah is the onset, and a flow that follows belongs to the same period (`AS_A_SIGHTING`) | SA 190:54, pp. קל to קלא ("חוץ מכתמי עד הבדוק לה שהם מטמאים עד בכל שהן והרי הן כראיות לכל דבר"); RME DTH 6:9 Q&A ו ("תחשוש לווסת מהבדיקה ולא מהראיה") | No vest: ROY TH 1, 2:3 note ("ובשל סופרים הלך אחר המיקל"). No vest at first; after three periods each with such a bedikah one or two onahs before the flow, the onah before each vest is kept: ROY THK 2:8. That, and the bedikah's onah kept even once ("וטוב להחמיר"): THK 2:8, for Custom |

## The hefsek and the seven days (fixed in code today)

| Rule | Key | Shulchan Aruch | Who holds it | Who holds otherwise |
|---|---|---|---|---|
| Earliest day of the hefsek | `separation.hefsek-earliest-day` | Day 4 from the onset, the seven days from day 5 (`DAY_4`) **(owner's decision 8, applied to the root: the app does not record relations)** | SA 196:11, p. קעב [195]: "אינה מתחלת למנות שבעה נקיים עד שיעברו עליה שש עונות שלימות ... ומותרת יום חמישי יהיה ראשון לספירתה", counted from relations; with no relations, no wait (the Beis Yosef quoting the Terumas Hadeshen, in ROY TH 2, 13:11 note, p. תכב [450]; ROY: "אולם למעשה אנו נוהגים להורות כדעת מרן להקל בלא שימשה") | Rema 196:11: "ויש שכתבו שיש להמתין עוד יום אחד ... וכן נוהגין בכל מדינות אלו ואין לשנות", applied to every woman as a uniform rule (the Chasam Sofer in PT 184:4 calls waiting without relations "לא פלוג"; the app today); RME DT p. קכז ("יש להמתין חמישה ימים"). Some wait seven: Rema there ("ואין טעם בדבר") |
| Bedikos in the seven days | fixed in code | Lechatchilah twice a day; at least day 1 and day 7 | SA 196:4 (not re-read here); ROY TH 2, 13:5; RME DT p. קלה | Same in all three |
| Mikvah night on Yom Kippur or Tisha B'Av | fixed in code | Moves to the next night | Relations are forbidden on those nights (SA OC 554:18, 615:1; not read here); ROY YT 195 n. רט; RME DT p. קעא | |
| The night of a Tisha B'Av put off from Shabbos to Sunday | `separation.tisha-bav-put-off` | Moves to the next night, as on any Tisha B'Av (`MOVES`, the app's behaviour before this setting) **(choice)** | Not checked in SA OC 554 here; YT 195 n. רט moves mikvah night from "ליל ת"ב" without distinction | Ask a rav: RME DT p. קעא ("יש מתירים לטבול ולשמש, ויש אוסרים, ונוהגים להקל בזוגות חשוכי ילדים") |

Friday night when Tisha B'Av falls on Shabbos is an ordinary mikvah night (YT 195 seif ריא, p. תלד [438]: "ואפילו למנהגם, אם חל ליל טבילה בליל שבת, מותר בתשמיש המטה, ואין להחמיר"); the app already treats it so, as its Tisha B'Av is the day of the fast.
