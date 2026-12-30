# Yiddish

Source: ADRs 0066 and 0089. Read this before you write or change a single Yiddish word: a string in any `values-yi`
file, either app's `CHANGELOG.yi.md` or `iosApp/iosApp/yi.lproj`. Both apps go by this one list.

## How to write it

- Write the Yiddish people speak today in Chassidish homes, not the literary, YIVO or Germanized Yiddish of books,
  newspapers and dictionaries. If you would need a dictionary to be sure of a word, it is the wrong word.
- When people say the English word, write the English word in Yiddish letters: סעטינגס, אפדעיט, פייל, רעפארט,
  קענסל, מאוד. Never coin or revive a Yiddish word for it.
- Unpointed spelling: no פּ, אָ, ײַ or ִ. The one exception is the language's own name, ייִדיש, in the language
  picker.
- Speak to the user as איר, with the plural command: קלויבט, שטעלט, דריקט, סעיווט. Never the singular קלויב or שטעל.
- Genders: דער דאטום (plural דאטומס), די רעקארד, דער נומער, דער פייל, די עפ (plural עפס), דער פאון (plural פאונס).
- When a word you need is not below and you are not sure people say it, write the spoken word, list it in the pull
  request for the owner to check, and add the owner's choice to the table in the same change.

## Words

Each word, halachic term and spelling has one row. `StringsTest.noYiddishTextUsesAWordTheRulesForbid` reads the
Never column and fails when a Yiddish string or changelog of either app has one of its words at the start of a word. A
Never word followed by its sense in brackets is wrong only in that sense, so reviewers check it, not the test.

| Write | Never |
|---|---|
| די זיבן ריינע טעג | |
| אפגעשיידט, מותר (the status word) | |
| זי האט געזעהן (in a sentence), ראיה (on labels and in rules) | געזען |
| הפסק טהרה, ליל טבילה, היינט ליל טבילה (always in full) | טבילה נאכט, טבילה־נאכט |
| אפגעשטופט, אפשטופן (a mikvah night or a Tisha B'Av put off) | אפגעלייגט, אריבער |
| פלעק (a stain) | |
| נץ החמה, ליכט צינדן | |
| חצות היום, חצות הלילה (the names of the two times) | חצות בייטאג, חצות ביינאכט |
| אידיש, אידישע (the language, the calendar) | העברעיש, יידיש |
| בודק געווען, זענט איר בודק געווען? | געבדקט, געבודקט |
| וועג (her cycle, in plain text) | ציקל |
| סדר, סדרים (a pattern of vestos) | מוסטער |
| האלט (a vest kavua in effect) | אין קראפט |
| סעיוו (the button), סעיוון, סעיווט, געסעיווט (an entry, a file) | אפהיטן (to save), היט אפ (to save), אפגעהיטן (saved) |
| סעטינגס | איינשטעלונגען |
| סעטינגס (a preset's or rule's values) | ווערטן |
| נומער (a value typed in) | ווערט (a value) |
| מאכט אן אפדעיט, אפדעיט | דערנייערן, דערנייערט |
| וואס איז ניי | וואס איז נייעס |
| פייל | טעקע |
| רעפארט | באריכט |
| הערה, הערות | באמערקונג, נאטיצן |
| רשימה | ליסטע |
| מאוד (שבת מאוד, דיבאג מאוד) | מאדע, מאָדע |
| אדוואנסט | פארגעשריטן |
| קענסל | אנולירן |
| איבערשפרינגען | איבערהיפּן |
| קלויבט, אויסקלויבן, אויסגעקליבן | קלייב, אויסקלייב |
| טוישן (a record), געטוישט | רעדאקטירן, געביטן |
| דאטא | דאטן |
| קאנעקשן | פארבינדונג |
| ספליט סקרין | צעטיילט |
| ווידזשעט, ווידזשעטס (on the phone's home screen) | |
| עקן (the edges of a widget) | ברעגן |
| סי לעוועל | ים־שפיגל |
| טעסט ווערסיע | פרובירונג |
| אינדערפרי (a morning slot) | פארמיטאג, פרימארגן |
| AM, PM (beside a clock time) | אינדערפרי (beside a clock time), נאכמיטאג (beside a clock time) |
| פארנאכט | אוונט |
| ביינאכט (at night) | ביי נאכט |
| מער פונקטליך, פונקטליכע | גענוי |
| געוויזן (an option offered) | אנגעבאטן |
| אוועקגעסוויפט (a notification) | אוועקגעווישט |
| ערלויבן, ערלויבט | דערלויבן, דערלויבט |
| וואס איר האט זיך געריכט | ערווארט |
| יעצט, יעצטיגער | איצט |
| נאכאמאל (one word) | ווידער |
| דערפאר | דעריבער |
| ווי (as a file, as reminders) | אלס |
| לויט דעם | דערלויט |
| חוץ אויב | סיידן |
| דאטום, דאטומס | דאטע |
| איין מאל | איינמאל |
| וויפיל | וויפל |
| נאנט | נאענט |
| ווייניגער | ווייניקער |
| פרייטאג | פרייטיק |
| נאכנישט | נאך נישט |
| עפ (the app, plural עפס) | אפליקאציע |
| סירקל (the shape) | קרייז |
| קאמערע | |
| טיים זאון (a time zone) | |
| פאון (the phone, plural פאונס) | טעלעפאן, טעלעפאנען, פאונען |
| וואו | ווו |
| רונדן, גערונדעט (a time, to the minute) | |
| סעקונדעס | |
| אינדערוואכן (on a weekday) | |
| געגנט (the area around a city) | |
| אויסגעלאשן (off) | אפגעלאשן |
| אנגעצינדן (a screen kept on) | |
| היים (the home page) | היים בלאט |
| האלט אן (press and hold; an onah that lasts) | האלט צו (press and hold) |
| דער פריערדיגער טאג | דער טאג פאר דעם, דעם טאג פאר דעם |
| ענדיגט זיך (Shabbos, Yom Tov, a fast) | גייט אויס, גייען אויס |
| אדורך, אדורכגיין (a time that has passed) | פארביי (a time that has passed) |
