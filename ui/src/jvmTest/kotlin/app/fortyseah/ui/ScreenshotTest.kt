package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.SemanticsProperties.HideFromAccessibility
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fortyseah.data.BedikahSlot
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.motzei_shabbos
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.BedikahFact
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.facts.RestState
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.facts.tone
import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahPreparation
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.assertContrast
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.runOn
import app.fortyseah.screenkit.scrollsUpAndDown
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whereDrawn
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.Reminder
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderText
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.status
import app.fortyseah.ui.parts.INNER_SHARE
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.day_times
import app.fortyseah.ui.res.offer_past_add
import app.fortyseah.ui.res.offer_past_body
import app.fortyseah.ui.res.offer_past_title
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.status_bedikah_counted_as_missed
import app.fortyseah.ui.res.status_bedikah_starts_again
import app.fortyseah.ui.res.status_for_rav
import app.fortyseah.ui.settings.RecentlyDeleted
import app.fortyseah.ui.text.onahTimes
import app.fortyseah.ui.text.reminderText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.OfferCard
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes

/** The checks read ring pixels rather than compare whole images, which differ with each machine's fonts. */
@OptIn(ExperimentalComposeUiApi::class)
class ScreenshotTest : ScreenshotTests() {
    private val night = Instant.parse("2026-12-17T22:11:00Z")
    private val states: Map<String, TodayView> =
        mapOf(
            "1-permitted" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Countdown(3f / 14f),
                    listOf(StatusLine.NextOnah(Onah.NIGHT, LocalDate(2026, 12, 24), aWeekAway = false)),
                    permittedDays = 3,
                ),
            "1a-weeks-ahead" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Countdown(1f),
                    listOf(StatusLine.NextOnah(Onah.DAY, LocalDate(2027, 1, 28), aWeekAway = true)),
                    permittedDays = 21,
                ),
            "1b-after-a-bedikah" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Countdown(3f / 14f),
                    listOf(
                        StatusLine.NextOnah(Onah.NIGHT, LocalDate(2026, 12, 24), aWeekAway = false),
                        StatusLine.BedikahFirst,
                    ),
                    afterBedikah = true,
                ),
            "2-onah" to
                TodayView(
                    Action.SIGHTING,
                    Ring.Solid(Tone.ONAH),
                    listOf(
                        StatusLine.OnahNow(Onah.NIGHT),
                        StatusLine.OnahTimes(night, night + (14 * 3600).seconds, OnahReason.ONAH_BEINONIS),
                    ),
                ),
            "3-separated" to
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 3),
                    listOf(StatusLine.Separated(3), StatusLine.EarliestHefsek(LocalDate(2026, 12, 10))),
                ),
            "4-hefsek-day" to
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 5),
                    listOf(
                        StatusLine.HefsekToday,
                        StatusLine.HefsekBy(Instant.parse("2026-12-10T21:29:00Z"), LocalDate(2026, 12, 10)),
                    ),
                ),
            "4b-awaiting-hefsek" to
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 5),
                    listOf(StatusLine.AwaitingHefsek, StatusLine.NextHefsek(night, LocalDate(2026, 12, 11))),
                ),
            "5-seven-days" to
                TodayView(
                    Action.MIKVAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 3),
                    listOf(StatusLine.DayOfSeven(3), StatusLine.MikvahNight(LocalDate(2026, 12, 17))),
                ),
            "6-mikvah-night" to
                TodayView(
                    Action.MIKVAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 7),
                    listOf(StatusLine.MikvahTonight, StatusLine.AfterNightfall(night, LocalDate(2026, 12, 17))),
                ),
            "7-shailah" to
                TodayView(
                    Action.MIKVAH,
                    Ring.Segments(Tone.SEVEN_DAYS, 7, 2),
                    listOf(StatusLine.DayOfSeven(2), shailahPending),
                ),
        )

    private val shailahPending get() = StatusLine.ShailahPending("asked", LocalDate(2026, 12, 11))

    private fun today(view: TodayView) =
        TodayState(
            view,
            LocalDate(2026, 12, 11),
            DayName.Weekday(DayOfWeek.FRIDAY),
            HebrewLocalDate(5787, HebrewMonth.TEVES, 1),
            brooklyn,
        )

    private val thursday = LocalDate(2026, 12, 17)
    private val longOnah = StatusLine.OnahTimes(night, night + (14 * 3600).seconds, OnahReason.BEDIKAH_ONAH)
    private val checkFirst = StatusLine.BedikahMissing(MissingBedikah(7, asked = false, thursday, checkFirst = true))
    private val prepare = StatusLine.PrepareMikvah(MikvahPreparation(thursday, yomTov = true, thatNight = true))

    /** The night after Shabbos has its own name, and its day and the night before it are Shabbos's and Friday's. */
    @Test
    fun theNextOnahOnTheNightAfterShabbosIsMotzeiShabbos() =
        inEveryLanguage { tag, _ ->
            val shabbos = LocalDate(2026, 12, 26)

            fun next(
                onah: Onah,
                date: LocalDate,
            ) = composed { keep ->
                keep(plainTerms(statusText(StatusLine.NextOnah(onah, date, aWeekAway = false), brooklyn.timeZone)))
            }
            val motzei = string(DesignRes.string.motzei_shabbos)
            assertTrue(next(Onah.NIGHT, shabbos).endsWith(" · $motzei"), "${next(Onah.NIGHT, shabbos)} in $tag")
            listOf(next(Onah.DAY, shabbos), next(Onah.NIGHT, shabbos.plusDays(-1))).forEach {
                assertFalse(motzei in it, "$it in $tag")
            }
        }

    /** Its weekday alone would be taken for this week's. */
    @Test
    fun theNextOnahHasItsDateOnlyFromAWeekAway() =
        inEveryLanguage { tag, _ ->
            val jan28 = LocalDate(2027, 1, 28)
            Onah.entries.forEach { onah ->
                val (near, far) =
                    listOf(false, true).map { aWeekAway ->
                        composed { keep ->
                            keep(plainTerms(statusText(StatusLine.NextOnah(onah, jan28, aWeekAway), brooklyn.timeZone)))
                        }
                    }
                assertFalse("28" in near, "$near in $tag")
                assertEquals("$near, ${composed { keep -> keep(dayMonthText(jan28)) }}", far, tag)
            }
        }

    /** Every line that says a time, a day or a night. */
    private val linesWithACity =
        listOf(
            StatusLine.EarliestHefsek(thursday),
            StatusLine.NextHefsek(night, thursday),
            StatusLine.HefsekToday,
            StatusLine.HefsekBy(night, thursday),
            StatusLine.SevenDaysBegin,
            StatusLine.MikvahNight(thursday),
            StatusLine.MikvahTonight,
            StatusLine.AfterNightfall(night, thursday),
            StatusLine.OnahTimes(night, night + (14 * 3600).seconds, reason = null),
            longOnah,
            StatusLine.NextOnahToday(Onah.NIGHT, night, thursday),
            StatusLine.NextOnahToday(Onah.DAY, night, thursday),
            StatusLine.NextOnah(Onah.NIGHT, thursday, aWeekAway = false),
            prepare,
        )

    private val linesWithNoCity =
        listOf(
            StatusLine.Separated(3),
            StatusLine.AwaitingHefsek,
            StatusLine.DayOfSeven(3),
            StatusLine.BeforeMikvah,
            StatusLine.OnahNow(Onah.NIGHT),
            shailahPending,
            StatusLine.PredictionsPaused(EntryType.BIRTH),
            StatusLine.BedikahNeeded,
            StatusLine.BedikahFirst,
            StatusLine.BedikahBestOn(thursday),
            StatusLine.BedikahMissing(MissingBedikah(1, asked = true, thursday)),
            checkFirst,
            StatusLine.Cautioned(Caution.MIKVAH_EARLY),
        )

    @Test
    fun everyLineWithATimeOrADayNamesItsCity() {
        val city = checkNotNull(brooklyn.label)
        inEveryLanguage { tag, _ ->
            val said = { lines: List<StatusLine> ->
                composed { keep -> keep(lines.map { statusText(it, brooklyn) }) }
            }
            assertEquals(emptyList(), said(linesWithACity).filterNot { it.endsWith(" · $city") }, "no city in $tag")
            assertEquals(emptyList(), said(linesWithNoCity).filter { city in it }, "a city in $tag")
            val entry = textsDrawn { EntryShot(sampleModel(night).apply { entry.press(Action.SIGHTING) }) }
            assertTrue(entry.any { ", $city" in it }, "the entry screen's sunset in $tag: $entry")
        }
    }

    @Test
    fun aMissingBedikahEndsInAskYourRavOnlyWhereItIsForTheRav() =
        inEveryLanguage { tag, _ ->
            val (noted, forRav) =
                listOf(false, true).map { rav ->
                    val missing = MissingBedikah(1, asked = false, thursday, forRav = rav)
                    composed { keep -> keep(statusText(StatusLine.BedikahMissing(missing), brooklyn)) }
                }
            assertEquals(composed { keep -> keep(stringResource(Res.string.status_for_rav, noted)) }, forRav, tag)
            assertTrue(forRav.length > noted.length, tag)
        }

    @Test
    fun aDaySevenNotInItsTimeSaysWhenTheSevenDaysStartAgain() {
        val missed = MissingBedikah(7, asked = false, thursday, recorded = true, countedAsMissed = true)
        inEveryLanguage { tag, _ ->
            val (counted, again) =
                listOf(missed, missed.copy(byOtherDays = true)).map {
                    composed { keep -> keep(statusText(StatusLine.BedikahMissing(it), brooklyn)) }
                }
            assertEquals(string(Res.string.status_bedikah_counted_as_missed, 7), counted, tag)
            assertEquals(string(Res.string.status_bedikah_starts_again, 7), again, tag)
        }
    }

    /** What the day card works out for her place, beside its entries: its line, its onahs and its times. */
    @Test
    fun aDaysCardNamesHerCityByItsOnahsAndTimes() {
        val model = sampleModel(Instant.parse("2026-12-11T17:00:00Z"))
        val day =
            (0..60).firstNotNullOf { ahead ->
                model.calendar.day(LocalDate(2026, 12, 11).plusDays(ahead))?.takeIf { it.onahs.isNotEmpty() }
            }
        val mikvahDay = mikvahDay()
        inEveryLanguage { tag, _ ->
            val end = " · ${brooklyn.label}"
            val card = textsDrawn { DayCardContent(day, {}, {}, {}) }
            assertTrue(string(Res.string.day_times) + end in card, "the times in $tag: $card")
            val onahs = composed { keep -> keep(day.onahs.map { onahTimes(it, brooklyn) }) }
            assertTrue(card.containsAll(onahs) && onahs.all { it.endsWith(end) }, "the onahs in $tag: $card")
            val status = composed { keep -> keep(plainTerms(statusText(checkNotNull(mikvahDay.status), brooklyn))) }
            val mikvah = textsDrawn { DayCardContent(mikvahDay, {}, {}, {}) }
            assertTrue(status in mikvah && status.endsWith(end), "the line in $tag: $mikvah")
        }
    }

    private val saved = freshStore().entries
    private val morning = Instant.parse("2026-12-06T14:05:00Z")
    private val bedikah = saved.add(EntryType.BEDIKAH, morning, jerusalem, slot = DAY_SLOTS.first())
    private val ticked = BedikahTick(DAY_SLOTS.first(), TickState.DONE, bedikah)

    @Test
    fun anEntryOnADaysCardNamesItsOwnCity() {
        val day =
            mikvahDay().copy(
                entries =
                    listOf(
                        saved.add(EntryType.SIGHTING, morning, brooklyn),
                        bedikah,
                        saved.add(EntryType.MISSED_BEDIKAH, morning, london),
                    ),
                bedikos = listOf(ticked),
            )
        inEveryLanguage { tag, _ ->
            val card = textsDrawn { DayCardContent(day, {}, {}, {}) }
            val (here, there) =
                composed { keep -> keep(listOf(brooklyn, jerusalem).map { timeText(morning, it.timeZone) }) }
            assertTrue("$here · ${brooklyn.label}" in card, "the sighting in $tag: $card")
            assertEquals(2, card.count { it == "$there · ${jerusalem.label}" }, "the bedikah, twice, in $tag: $card")
            assertTrue(london.label in card, "an entry with no time names its city alone in $tag: $card")
        }
    }

    @Test
    fun aBedikahCheckedOffNamesItsOwnCityOnTodayAndInTheWeek() {
        val today = today(states.getValue("5-seven-days")).copy(ticks = listOf(ticked))
        val week = listOf(BedikahDay(LocalDate(2026, 12, 6), 3, listOf(ticked), isToday = true))
        inEveryLanguage { tag, _ ->
            for (page in listOf<@Composable () -> Unit>({ TodayShot(today) }, { Week(week) })) {
                val texts = textsDrawn(content = page)
                assertTrue(texts.any { it.endsWith(" · ${jerusalem.label}") }, "in $tag: $texts")
            }
        }
    }

    @Composable
    private fun Week(days: List<BedikahDay>) = BedikahWeekScreen(days, { _, _ -> }, {}, {})

    @Test
    fun aDeletedEntryNamesItsOwnCity() {
        val store = freshStore()
        store.entries.delete(store.entries.add(EntryType.SIGHTING, morning, jerusalem).id)
        val model = AppModel(store, NoPlatform).also { it.locations.chooseDefaultPlace(brooklyn) }
        inEveryLanguage { tag, _ ->
            val texts = textsDrawn { Column { RecentlyDeleted(model) } }
            assertTrue(texts.any { it.endsWith(" · ${jerusalem.label}") }, "in $tag: $texts")
        }
    }

    @Test
    fun aDeletedMissedBedikahShowsItsDayAndCityAndNoTime() {
        val store = freshStore()
        store.entries.delete(store.entries.add(EntryType.MISSED_BEDIKAH, morning, brooklyn).id)
        val model = AppModel(store, NoPlatform)
        val texts = textsDrawn { Column { RecentlyDeleted(model) } }
        val day = composed { keep -> keep(shortDateText(brooklyn.dateOf(morning))) }
        assertTrue("$day · ${brooklyn.label}" in texts, "$texts")
    }

    @Test
    fun aDeletedMikvahEnteredByDayShowsTheNightBeforeAsItsOwn() {
        val store = freshStore()
        val afternoon = Instant.parse("2026-12-06T19:00:00Z")
        store.entries.delete(store.entries.add(EntryType.MIKVAH, afternoon, brooklyn).id)
        store.entries.delete(store.entries.add(EntryType.MIKVAH, morning, brooklyn).id)
        val texts = textsDrawn { Column { RecentlyDeleted(AppModel(store, NoPlatform)) } }
        assertTrue("Motzei Shabbos, Dec 5 · ${brooklyn.label}" in texts, "$texts")
    }

    /** AM and PM as people say them, and never apart from their time. */
    @Test
    fun yiddishSaysAmAndPmOnScreenAndInAReminder() =
        inLanguage("yi") { _, _ ->
            val store = freshStore()
            store.entries.delete(store.entries.add(EntryType.SIGHTING, morning, brooklyn).id)
            val gone = textsDrawn { Column { RecentlyDeleted(AppModel(store, NoPlatform)) } }
            assertTrue(gone.any { "9:05\u00A0AM" in it }, "$gone")
            val night = morning + 12.hours
            val apart =
                ReminderText.RestStatus(
                    false,
                    RestState.SeparatedPart(listOf(morning..<night)),
                    hefsekDue = false,
                )
            val reminder = Reminder(ReminderKind.REST_STATUS, morning, apart, night)
            val said =
                runBlocking { reminderText(reminder, NotificationPrefs(), brooklyn.timeZone, false, "ברוקלין").text }
            assertTrue("9:05\u00A0AM" in said && "9:05\u00A0PM" in said, said)
        }

    @Test
    fun aHefsekAndAMikvahShowNoTime() {
        val deleted = freshStore()
        val entries =
            listOf(EntryType.HEFSEK, EntryType.MIKVAH).map { type ->
                deleted.entries.delete(deleted.entries.add(type, morning, brooklyn).id)
                saved.add(type, morning, brooklyn)
            }
        inEveryLanguage { tag, _ ->
            val time = composed { keep -> keep(timeText(morning, brooklyn.timeZone)) }
            val card = textsDrawn { DayCardContent(mikvahDay().copy(entries = entries), {}, {}, {}) }
            val gone = textsDrawn { Column { RecentlyDeleted(AppModel(deleted, NoPlatform)) } }
            assertEquals(2, card.count { it == brooklyn.label }, "each names its city alone in $tag: $card")
            assertEquals(2, gone.count { it.endsWith(" · ${brooklyn.label}") }, "in $tag: $gone")
            assertTrue((card + gone).none { time in it }, "in $tag: $card $gone")
        }
    }

    /** Thursday Dec 10 on the calendar, the mikvah night of the sample separation, looked at four days before. */
    private fun mikvahDay(): DayState {
        val clock = TestClock(Instant.parse("2026-12-06T13:00:00Z"))
        val store = freshStore(clock).also { it.add(sampleSeparation()) }
        val model = AppModel(store, NoPlatform, clock).also { it.locations.chooseDefaultPlace(brooklyn) }
        return checkNotNull(model.calendar.day(LocalDate(2026, 12, 10), clock.now()))
    }

    /** The states whose lines are not the longest, with the link under them. */
    private val cityStates = listOf("4-hefsek-day", "4b-awaiting-hefsek", "5-seven-days", "6-mikvah-night")

    @Test
    fun theLinesNamingACityAreWholeAtEverySizeWithTheirLink() =
        wholeInEveryWindow(
            "today-city",
            cityStates.associateWith { name ->
                @Composable { TodayShot(today(states.getValue(name)), onChangeLocation = {}) }
            },
        )

    /** The longest lines, chips and rows that name a city, in the shortest upright window and the narrowest. */
    @Test
    fun theLongestTextsNamingACityAreWholeAtTheLargestFont() {
        val afterSunset = BedikahDate(thursday, tooLate = true, tooEarly = null)
        val late = ticked.copy(entry = bedikah.copy(place = brooklyn), fact = BedikahFact(bedikah.id, afterSunset))
        val ticks = listOf(late, late.copy(slot = DAY_SLOTS.last()))
        val full = states.getValue("2-onah")
        val pages =
            mapOf<String, @Composable () -> Unit>(
                "onah" to {
                    val onah = full.copy(lines = listOf(StatusLine.OnahNow(Onah.NIGHT), longOnah))
                    TodayShot(today(onah).copy(ticks = ticks), onChangeLocation = {})
                },
                "prepare" to {
                    val lines = listOf(StatusLine.NextOnahToday(Onah.NIGHT, night, thursday), prepare)
                    TodayShot(today(full.copy(lines = lines)), onChangeLocation = {})
                },
                "day" to {
                    val day = mikvahDay().copy(entries = listOf(bedikah), bedikos = ticks, preparation = prepare)
                    DayCardContent(day, {}, {}, {})
                },
                "week" to { Week(listOf(BedikahDay(thursday, 7, ticks, isToday = false))) },
            )
        inEveryLanguage { tag, rtl ->
            for (window in listOf(TestWindow.SPLIT, TestWindow.TINY)) {
                for ((name, page) in pages) {
                    val shot = "city-long-$name-${window.name.lowercase()}-$tag"
                    drawnWhole(shot, window, rtl, LARGEST_FONT, asPage = true, content = page)
                }
            }
        }
    }

    @Test
    fun everyRingStateInLightAndDark() {
        for ((name, view) in states) lightAndDark("today-$name") { TodayShot(today(view)) }
    }

    @Test
    fun eachBedikahAskedForInLightAndDark() =
        inEveryLanguage { tag, rtl ->
            for ((name, today) in todays) if ("bedikah" in name) lightAndDark("today-$name-$tag", rtl) { today() }
        }

    @Test
    fun hebrewAndYiddishTodayLayOutRightToLeft() {
        inLanguage("he") { tag, rtl ->
            themed("today-$tag-seven-days", rtl) { TodayShot(today(states.getValue("5-seven-days"))) }
            themed("today-$tag-weeks-ahead", rtl) { TodayShot(today(states.getValue("1a-weeks-ahead"))) }
        }
        inLanguage("yi") { tag, rtl ->
            themed("today-$tag-weeks-ahead", rtl, dark = true) { TodayShot(today(states.getValue("1a-weeks-ahead"))) }
        }
    }

    @Test
    fun theOfferSitsUnderTheDateAndAboveTheStatusInEveryLanguage() {
        val offer =
            listOf(
                Res.string.offer_past_title,
                Res.string.offer_past_body,
                Res.string.offer_past_add,
                ShellRes.string.offer_dismiss,
            )
        val state = today(states.getValue("1-permitted"))
        inEveryLanguage { tag, rtl ->
            lightAndDark("today-offer-$tag", rtl) { TodayShot(state, card = offered(Offer.PAST_PERIODS)) }
            lightAndDark("today-reminders-off-$tag", rtl) { TodayShot(state, card = offered(Offer.REMINDERS_OFF)) }
            val texts = offer.map(::string)
            val tops =
                nodesDrawn(rtl, content = { TodayShot(state, card = offered(Offer.PAST_PERIODS)) }) { node ->
                    textsOf(node).map { it to node.boundsInRoot }
                }.toMap()
            texts.forEach { assertTrue(it in tops, "$it on Today in $tag") }
            val others = tops.filterKeys { it !in texts }.values.sortedBy { it.top }
            val date = others.first()
            val title = tops.getValue(texts.first())
            val lowest = texts.maxOf { tops.getValue(it).bottom }
            assertTrue(date.bottom <= title.top, "the offer is under the date line in $tag")
            assertTrue(others.drop(1).all { it.top >= lowest }, "the offer is above the status in $tag")
            assertFalse(texts.first() in textsDrawn { TodayShot(state) }, "no offer unless asked for in $tag")
        }
    }

    private fun offered(offer: Offer) = @Composable { OfferCard(offer, {}, {}) }

    /**
     * Today plain, with each bedikah an onah or a missed day 7 asks for, and as full as it gets: the offer, open
     * shailos and the seven days' bedikos under the status.
     */
    private val todays: Map<String, @Composable () -> Unit> =
        mapOf(
            "plain" to { TodayShot(today(states.getValue("1a-weeks-ahead"))) },
            "bedikah-in-onah" to {
                val ticks = listOf(BedikahTick(BedikahSlot.AfterOnah, TickState.OPEN, inOnah = true))
                TodayShot(today(states.getValue("1b-after-a-bedikah")).copy(ticks = ticks))
            },
            "bedikah-before-mikvah" to {
                val ticks = listOf(BedikahTick(BedikahSlot.BeforeMikvah, TickState.OPEN))
                val view = states.getValue("6-mikvah-night").run { copy(lines = listOf(checkFirst, lines.last())) }
                TodayShot(today(view).copy(ticks = ticks, inSevenDays = true))
            },
            "bedikah-before-mikvah-done" to {
                val ticks = listOf(ticked.copy(slot = BedikahSlot.BeforeMikvah))
                TodayShot(today(states.getValue("6-mikvah-night")).copy(ticks = ticks, inSevenDays = true))
            },
            "bedikah-best-on" to {
                val ticks = listOf(BedikahTick(BedikahSlot.AfterOnah, TickState.OPEN))
                val view = states.getValue("2-onah").copy(lines = listOf(StatusLine.BedikahBestOn(thursday)))
                TodayShot(today(view).copy(ticks = ticks))
            },
            "full" to {
                val ticks = DAY_SLOTS.map { BedikahTick(it, TickState.OPEN) }
                TodayShot(
                    today(states.getValue("5-seven-days")).copy(ticks = ticks, inSevenDays = true),
                    2,
                    card = offered(Offer.PAST_PERIODS),
                )
            },
        )

    /** The button is round, 280 dp on an upright phone, and takes the room left: 72 dp where the page scrolls. */
    @Test
    fun inEveryWindowTodayIsWholeAndItsButtonTakesTheRoomLeftDownToItsLeast() =
        wholeInEveryWindow("today", todays) { name, window, fontScale, scene ->
            val buttons =
                Action.entries.map { a -> composed { it(stringResource(Res.string.record_action, typeName(a.type))) } }
            val (faces, scrollers) =
                scene.whereDrawn({ node -> descriptionsOf(node).any { it in buttons } }, { it.scrollsUpAndDown() })
            val face = faces.single()
            val diameter = face.width / INNER_SHARE
            assertTrue(abs(face.width - face.height) < 1, "round: $name")
            assertTrue(diameter in LEAST - 1..FULL + 1, "between its least and its full size: $name")
            if (window == TestWindow.PHONE && fontScale == 1f && "plain" in name) {
                assertTrue(diameter > FULL - 1, "full size: $name")
            }
            // A button below its full size that the page does not scroll for would leave room it could take.
            if (diameter < FULL - 1) {
                assertEquals(diameter < LEAST + 1, scrollers.isNotEmpty(), "at its least where it scrolls: $name")
            }
        }

    /**
     * Each action's label, at the small size, the first size past it, and about 100, 140 and 280 dp, with and
     * without the ring, at the normal and the largest text: whole, and hidden from screen readers, which hear its name.
     */
    @Test
    fun theButtonsLabelFitsAtEverySize() =
        inEveryLanguage { tag, rtl ->
            for (ring in listOf(null, Ring.Countdown(1f))) {
                for (diameter in listOf(LEAST, LEAST + 1, 100f, 140f, FULL)) {
                    for (fontScale in FONT_SCALES) {
                        val ringed = if (ring == null) "plain" else "ringed"
                        val name = "round-button-${diameter.toInt()}-$ringed-x${fontScale.toInt()}-$tag"
                        val buttons =
                            @Composable {
                                Column {
                                    for (action in Action.entries) {
                                        RoundButton(action, typeName(action.type), ring, {}, diameter = diameter.dp)
                                    }
                                }
                            }
                        drawnWhole(name, TestWindow.PHONE, rtl, fontScale, content = buttons, check = { scene ->
                            val hidden =
                                scene.placedNodes().flatMap { node ->
                                    layoutsOf(node).map { HideFromAccessibility in node.config }
                                }
                            assertEquals(
                                List(Action.entries.size) { true },
                                hidden,
                                "each label laid out and hidden: $name",
                            )
                        })
                    }
                }
            }
        }

    /** Ring pixels: the first segment is full color, the last is track, and right to left mirrors them. */
    @Test
    fun ringFillsInTheReadingDirection() {
        val p = Palette.LIGHT
        for (rtl in listOf(false, true)) {
            val read = { bitmap: Bitmap ->
                val first = 360.0 / 14 // the middle of the first segment, clockwise from twelve o'clock
                val last = 360.0 - first
                val at = { deg: Double -> bitmap.around(RING_RADIUS, if (rtl) -deg else deg) }
                assertClose(p.status.sevenDaysRing, at(first), "first segment, rtl=$rtl")
                assertClose(p.status.sevenDaysTrack, at(last), "last segment, rtl=$rtl")
            }
            themed("ring-seven-days-${if (rtl) "rtl" else "ltr"}", rtl, width = SIZE, height = SIZE, read = read) {
                RoundButton(Action.MIKVAH, "Mikvah", Ring.Segments(Tone.SEVEN_DAYS, 7, 3), {})
            }
        }
    }

    /**
     * Permitted alone quiets the face, and the quiet label reads at 4.5:1 on it as lit, beside the label; every other
     * tone, and no ring, keep the sighting's own fill.
     */
    @Test
    fun theFaceIsQuietOnlyWhilePermitted() {
        for (ring in Tone.entries.map { if (it == Tone.PERMITTED) Ring.Countdown(1f) else Ring.Solid(it) } + null) {
            val name = "round-button-face-${ring?.tone?.name?.lowercase() ?: "plain"}"
            val read = { p: Palette, bitmap: Bitmap ->
                val quiet = ring?.tone == Tone.PERMITTED
                // A plain button's face fills the whole of it, so the same spot sits a little further out.
                val at = if (ring == null) FACE_SAMPLE / INNER_SHARE else FACE_SAMPLE
                val face = if (quiet) p.status.quietSighting else p.status.sighting
                assertClose(face, bitmap.around(at, FACE_SAMPLE_ANGLE), name)
                if (quiet) {
                    // Just above and below the label, from a third of the face left of center to a third right of it.
                    for (x in -3..3) {
                        for (y in listOf(-1, 1)) {
                            val lit = bitmap.fromCenter(FACE * x / 10, FACE * y / 10)
                            val where = "$name label at ($x, $y) on #${p.background.toString(16)}"
                            assertContrast(where, p.status.onQuietSighting, lit, 4.5)
                        }
                    }
                }
            }
            lightAndDark(name, width = SIZE, height = SIZE, read = read) {
                RoundButton(Action.SIGHTING, "Sighting", ring, {})
            }
        }
    }

    /** The face fades from quiet to full as permitted ends, and changes at once when animations are off. */
    @Test
    fun theFaceFadesAsPermittedEnds() {
        val p = Palette.LIGHT
        for (reduced in listOf(false, true)) {
            var ring: Ring by mutableStateOf(Ring.Countdown(1f))
            val face = { image: Image -> image.usePixels { it.around(FACE_SAMPLE, FACE_SAMPLE_ANGLE) } }
            whileComposed(SIZE * SCALE, SIZE * SCALE, Density(SCALE.toFloat()), content = {
                CompositionLocalProvider(LocalReduceMotion provides reduced) {
                    RoundButton(Action.SIGHTING, "Sighting", ring, {})
                }
            }) { scene ->
                assertClose(p.status.quietSighting, face(scene.render()), "quiet before, reduced=$reduced")
                ring = Ring.Solid(Tone.ONAH)
                val partway = scene.runOn(FADE_FRAMES, scene.render(FRAME_NANOS), FRAME_NANOS)
                val full = p.status.sighting
                assertEquals(reduced, close(full, face(partway)), "full partway only when reduced")
                val faded = (FADE_FRAMES + 1) * FRAME_NANOS
                val settled = scene.runOn(SETTLING_FRAMES, scene.render(faded), faded)
                assertClose(full, face(settled), "full once settled, reduced=$reduced")
            }
        }
    }

    /** At every size, every action's outline stays inside the ring: just past the face's circle, nothing is opaque. */
    @Test
    fun everyOutlineFitsInsideTheRing() {
        for (diameter in listOf(LEAST, 100f, 140f, FULL)) {
            for (action in Action.entries) {
                val size = diameter.toInt()
                val name = "round-button-${action.name.lowercase()}-$size"
                val read = { bitmap: Bitmap ->
                    val past = diameter.dp * PAST_FACE
                    val solid =
                        (0 until 360 step 5).filter {
                            bitmap.around(past, it.toDouble(), diameter) ushr 24 > SEE_THROUGH
                        }
                    assertTrue(solid.isEmpty(), "$name draws past its face at $solid degrees")
                }
                themed(name, width = size, height = size, read = read) {
                    RoundButton(action, action.name, Ring.Segments(Tone.NIDDAH, 5, 0), {}, diameter = diameter.dp)
                }
            }
        }
    }

    /** The pixel [radius] from the center of a button [diameter] wide, [deg] degrees clockwise from twelve o'clock. */
    private fun Bitmap.around(
        radius: Dp,
        deg: Double,
        diameter: Float = FULL,
    ): Int {
        val a = Math.toRadians(deg - 90)
        return fromCenter(radius * cos(a).toFloat(), radius * sin(a).toFloat(), diameter)
    }

    /** The pixel [dx] right of and [dy] below the center of a button [diameter] wide. */
    private fun Bitmap.fromCenter(
        dx: Dp,
        dy: Dp,
        diameter: Float = FULL,
    ): Int = at((diameter / 2).dp + dx, (diameter / 2).dp + dy)

    /** Whether every channel of [argb] is within [TOLERANCE] of [expected]'s. */
    private fun close(
        expected: Int,
        argb: Int,
    ) = listOf(16, 8, 0).all { abs((expected shr it and 0xFF) - (argb shr it and 0xFF)) <= TOLERANCE }

    private fun assertClose(
        expected: Int,
        argb: Int,
        what: String,
    ) = assertTrue(
        close(expected, argb),
        "$what: expected #${expected.toString(16)}, got #${(argb and 0xFFFFFF).toString(16)}",
    )

    private companion object {
        /** The round button's least and full sizes, in dp. */
        val LEAST = Sizes.SmallRoundButton.value
        val FULL = Sizes.RoundButton.value

        /** The full button's square, in whole dp, for an image of it alone. */
        val SIZE = FULL.toInt()

        /** A ringed button's face, the part that is tapped. */
        val FACE = Sizes.RoundButton * INNER_SHARE

        /** From the button's center to the middle of its ring. */
        val RING_RADIUS = Sizes.RoundButton / 2 - Sizes.RingInset - Sizes.RingWidth / 2

        /** Just past the face's circle (0.39 of the button, 220 of 280), well short of the ring, as a share of it. */
        const val PAST_FACE = 0.4f

        /** Above this alpha a pixel is the face itself, not its soft shadow. */
        const val SEE_THROUGH = 200

        const val TOLERANCE = 12

        /** A spot on a ringed face clear of its label and nearly clear of its highlight and shade. */
        val FACE_SAMPLE = FACE / 2 * 0.58f

        /** A tenth of a second of frames: partway through any of the theme's fades. */
        const val FADE_FRAMES = 6
        const val FACE_SAMPLE_ANGLE = 60.0
    }
}
