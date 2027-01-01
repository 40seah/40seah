# What the two apps show

Why the screens are as they are, where someone changing them would likely undo a decision by mistake. How to build a
screen and word a text is in [screens.md](../rules/screens.md) and [text.md](../rules/text.md). Each app's own rules are
in [40seah.md](../rules/40seah.md) and [zmanim-app.md](../rules/zmanim-app.md). What they say is here only where the
reason is needed.

## Both apps

### Pages

- **What does not fit scrolls,** one scroll a page. Picking a layout by guessing its height was tried and dropped. The
  few exceptions are in [screens.md](../rules/screens.md).
- **Back on another tab goes to Today,** and only from Today does it leave the app. A change within a page, such as
  another city on 40seah's Zmanim tab, is no step for Back: its own switch undoes it.
- **A tap on the tab already on show goes back to today.** The Today button stays all the same: nothing on the screen
  shows that the tab does this, and Android gives a screen reader no tap on a tab already chosen.
- **Quick settings are in a strip behind the page,** pulled down or opened by the handle. It shows itself once, also
  with less motion.
- **Turning or folding the phone does not start the screen anew,** so an open window and what is typed in it stay. A
  passphrase never goes into the state that Android saves outside the app.
- **There is one date picker, Material's, with Hebrew dates in its heading.** No picker on both phones knows the Hebrew
  calendar, so a Hebrew month is found by its civil dates.

### The month calendar

- **It never scrolls: a month is whole on its sheet.** Where no month fits, as on a phone on its side, it says to turn
  the phone or make the window bigger. What gives way first is in `WeekLines` and `WholeWeeks`, and the text of the
  weeks is never smaller than normal.
- **The times of Shabbos and Yom Tov or the other calendar's dates, never both.** Together they were too much.
- **A holiday is a small picture on its first day in each week and a line on the others,** with no words and nothing in
  the key, so that the calendar stays clean. A tap on the day names it, and also Rosh Chodesh and the fasts, which have
  no mark but for a line on Tishah B'Av.

### Notifications, and an app opened for the first time

- **One that comes too late shows nothing.** A sleeping phone can hold an alarm for hours, even into Shabbos, so
  `AlarmReceiver` asks again, as it goes off, whether it may still show.
- **The tour plays the app's own pages on a made-up day, in memory only.** It reads nothing of the user's but, in
  40seah, her minhag, and it saves nothing but that it was seen. When a page's steps change, its `TourPage` has to
  change too.

## 40seah

### Today

- **The first thing it says is "Permitted" or "Apart".** Permitted has a check mark too, since crimson and green are the
  colors that people most often cannot tell apart. The word is not "Separated", which is also a couple's step toward
  divorce.
- **A glow behind the round button means niddah, the seven clean days or an onah.** While she is permitted there is only
  a green ring, and the button is pale though a sighting comes next: a large crimson button on most days was annoying.
- **The line of the next onah has its date only from a week away.** "Thursday daytime" alone reads as this week's.
  It has no count of days: the line under "Permitted" gives that, unless she needs a bedikah first.
- **One card at most stands at the top:** an old shailah that keeps her apart, then what an update changed, then an
  offer.
- **After an update it says which of her entries now count for another day,** for her last three periods, since only she
  can put them right. It does not list what follows from them, such as another mikvah night.
- **The bell shows the notifications again until what they are about is over,** as one is easily swiped away before a
  long Yom Tov. They are worked out again and not read from the phone, so this needs no permission.
- **The hidden celebration is stored nowhere,** not even in a log or a report, and runs only while she is permitted.

### Entries and the calendar

- **An entry made for now saves itself after 10 seconds,** or the time she sets, or not at all if she turns that off. A
  touch anywhere stops the countdown for good, and so does a Back that she holds, or the entry would save while she
  cancels it. Leaving the app saves only an entry still counting down. None counts down while the app asks when it was,
  nor a mikvah entered before its night.
- **Every entry opens on the same page, a shailah too,** so all are changed and deleted the same way. On the list of
  open shailos a swipe answers OK at once, but Niddah asks first and says what it changes.
- **The wait for a hefsek is an outline and not a paler crimson.** The dates have to be read on a tint and the tint has
  to show in daylight, which leaves two crimsons too close to tell apart. An outline is also seen without color.
- **An onah's reasons are folded under "Why".** Shown at once, they crowded the card.

### Reminders

- **They keep coming when the app is not opened.** An iPhone never wakes the app for a reminder, so it is given 60 days
  ahead, 58 reminders at most: it holds 64, and the rest are for asking her to open the app. Android is given 8 days and
  wakes the app daily, but it pauses an app that is long unused, and Samsung does so sooner. So where a phone may stop
  them, it first asks her to open the app.
- **A hefsek is reminded of every day until one is entered,** and never on Shabbos or Yom Tov. One note before those
  says where she stands.
- **Only the hefsek deadline asks for the exact minute.** The others may come some minutes late.
- **A locked phone shows only "Reminder", "Shabbos" or "Yom Tov",** unless the phone itself is set to show everything.
  Unlocked, a reminder with a time names its city, since after a trip it goes by the old one until she opens the app.
  She can have it say only "Reminder", or words of her own, there too.

### Words, Help and Settings

- **A term is explained by a tap on it.** It is marked in the text, `[words](term_key)`, in each language, as looking
  for the words would link wrong ones. It is underlined only where it first is on a page, or a page would fill with
  links. A notification has no marks.
- **Today has no link to the FAQ,** by decision.
- **Mekoros reads from the presets who holds what,** so no second list can disagree with them. Its texts are in English
  and Hebrew only, and a phone in Yiddish shows the Hebrew.
- **The search in Settings reads the lists its pages are drawn from,** so nothing is listed twice.
- **A setup question that an update adds is asked once,** by the number of its `SetupStep`. The numbers never go down.

### Its icon

- **The stores show מ׳, and the app on Android starts as a plain ring,** since a user found the letters too telling. She
  can pick one of seven. An iPhone has to start on the store's icon, so there setup asks.
- **On Android a change of icon closes the app,** so she is asked first. Android would do it anyway, at a moment of its
  own.

## The Zmanim app

### Whose shitos he goes by

- **One choice sets every zman:** the Gra, where it starts, the Baal HaTanya or Ateret Torah. A preset has only the
  times that KosherKotlin gives in that name, and for the rest the Gra's. Do not add a time to one from elsewhere.
- **A zman that has shitos can go by any the library has,** but for chatzos, and none can be typed in. What the library
  warns of is said beside the shita. One that a new version of the library adds fails `LibraryShitosTest` until it is
  listed.
- **Only what he changed is stored,** so a correction to a preset reaches everyone else. Another preset replaces his
  changes, so it asks first and names them.
- **He changes a shita where he sees it:** his own row on a zman's sheet opens that zman's page, and Back goes to the
  sheet again, by what he picked. The sheet has no buttons of its own to change it, which would be a second place to set
  it. Nothing marks the row as one that opens, by the owner's wish, so that the sheet stays as clean as it was; the tour
  shows him that it does. Havdalah is at his tzeis or at 8.5 degrees, so its sheet names the one it is at that day, his
  tzeis where they are the same, and its row opens tzeis. Chatzos has one shita, so its row opens nothing. Netz and
  shkiah open only where a height can be picked.
- **Shabbos and Yom Tov end at 8.5 degrees, or at tzeis if that is later,** in every preset and whatever tzeis he picks.
  An early tzeis is not to be relied on for the end of Shabbos.

### Its Today

- **The day turns at nightfall,** and until 12 AM a zman of the coming day has a mark on its tile. Chatzos halaylah has
  none, as it is tonight's. Shabbos is over only at its own end, also where his tzeis is earlier.
- **The banner opens on what is over first:** a time of chametz, a fast's end, candle lighting. The order of the rest is
  in `HalachicClock.today`.
- **It stays on the card he left,** also when he leaves the app for a while, so that he does not have to swipe again. It
  goes to the one that leads when the day turns, his card is over or another takes the lead. The next zman leads where
  nothing else does, so it takes him only from the card that led. An app that the phone had ended opens afresh.
- **The next zman is a tile too, also while it is on the banner.** Left out, it would be nowhere on the page while the
  banner is on another card, and brought back only then it would move the tiles at each swipe.
- **No tile is lifted while the next zman leads.** The one lifted on other days is the first of his tiles to come, and
  the banner's is the first of those he lets lead it, so both would be called next: Shkiah over a lifted Plag. Where
  another card leads, a swipe to the next zman can still show the two together.
- **A tap on Today, or on a widget, always shows it at its top, on the card that leads.** Options that he pulled open
  while on Today stay open, as he opened them himself and they cover nothing.
- **Coming back moves no tile unless a zman has passed,** and then each goes to its place once. Motion each time he opens
  the app is too much; the owner kept only the sun coming across the banner, and the nudge that names a new card.
- **A time over by his shita alone is not called passed.** It is struck through with a caution, and says by which shita
  he can still make it, and until when.
- **Nothing but what he moves himself moves under his finger.** What passed goes to the foot only once he neither holds
  a tile nor scrolls. A library for dragging was weighed and not taken: the pin, the bin and the order of the day would
  still be ours.
- **There is no Siddur tab until there is a siddur.**
- **Both dapim are KosherKotlin's, and the other daily learning is `limudim`'s,** each with its library's names.

### Alerts, widgets and the compass

- **An alert comes at the exact minute, and never once its zman is over,** when it is no use. One missed while the phone
  was off still comes if there is time. Where Android 12 does not allow that, it comes up to ten minutes early, and the
  Alerts page says so.
- **There is none from candle lighting to havdalah,** by the times the app shows. The one for the Omer waits for
  havdalah.
- **A widget says how long is left only where it is drawn on time each minute,** or "in 42 min" would be wrong. A second
  alarm, ten minutes on and not exact, is there for one case: when he takes the permission back, Android 12 drops the
  exact ones and tells the app nothing.
- **West of Eretz Yisroel the compass shows mizrach large and Yerushalayim small.** In America one faces mizrach (Aruch
  HaShulchan OC 94:7; Rav Henkin, Gevuros Eliyahu, siman 43). Elsewhere abroad Yerushalayim is large, and also where it
  is almost straight north. He can pick either. In Eretz Yisroel there is only Yerushalayim.
- **Yerushalayim is by the map** (Levush, in Mishnah Berurah 94:11), and he can pick the shortest way over the globe.
  Which mark is large does not go by that choice. In Yerushalayim no direction is shown, as the phone's place is not
  known closely enough.
- **It opens only from the pull-down on Today.** The owner wanted no tile for it and no row in Settings.
- **Whether it is off is judged by the earth's field at the place,** and not by Android's own report alone, which stays
  good near metal.
- **When the compass may be off, the number itself turns gray and says "about".** A check mark or an exclamation mark
  beside it could be taken for "this is the right way" or the wrong one.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| Pages, tabs and Back | `FillOrScroll`, `TabFrame`, `HomePager`, `PageStack`, `PullDown` | `FillOrScrollTest`, `HomePagerTest`, `PageMotionTest`, `PullDownTest`, `ConfigChangesTest` |
| The month calendar | `CalendarScreen`, `WeekLines`, `CalendarView` | `WeekLinesTest`, `CalendarViewTest`, `TabsScreenshotTest` |
| The tours | `Showcase`, `TourPages`, `TourCalendar`, `TourDay` | `TourTest`, `TourCalendarTest` |
| 40seah's Today and its countdown | `TodayScreen`, `UpdateCheckModel`, `AutoSave` | `ScreenshotTest`, `UpdateCheckTest`, `AutoSaveTest` |
| 40seah's reminders | `Reminders`, `ReminderSpan`, `BackupReminders` | `RemindersTest`, `ScheduledRemindersTest`, `ReminderDeliveryTest` |
| Terms, Help, search, setup | `Term`, `HowTo`, `psakim`, `searchableSettings`, `SetupStep` | `StringsTest`, `MekorosTest`, `SettingsSearchTest`, `SetupQuestionsTest` |
| 40seah's icons | `HomeIcon`, `AndroidIcon`, `IosIcon` | `LauncherIconTest`, `AppIconTest` |
| Whose shitos | `ZmanimPreset`, `ShitosKeeper`, `DayZman.setting` | `ZmanimPresetTest`, `LibraryShitosTest`, `ZmanSettingTest` |
| The Zmanim app's Today | `HalachicClock.today`, `TodayKeeper`, `TileDrag`, `BannerPlace` | `TodayTest`, `TodayTabTest`, `TileOrderTest`, `BannerPlaceTest` |
| Alerts and widgets | `HalachicClock.rings`, `ALERTS`, `HomeWidgets` | `AlertsTest`, `AlertDeliveryTest`, `NextZmanWidgetTest` |
| The compass | `Place.facing`, `CompassCheck` | `FacingTest`, `CompassCheckTest`, `CompassPageTest` |
