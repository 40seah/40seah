package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.ReminderSchedule
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.model.Reminders
import app.fortyseah.ui.model.handledBedikos
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

/** What the phone sets its reminders from, and when it asks her to open the app. */
@OptIn(ModelWorkings::class)
class RemindersModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val settings: SettingsModel,
    private val calendar: CalendarModel,
) {
    /** The reminders over [span], and those already due that still matter; none with no place. */
    fun schedule(span: ReminderSpan): ReminderSchedule {
        val snapshot = calendar.snapshot() ?: return ReminderSchedule(emptyList(), emptyList())
        return Reminders.schedule(
            snapshot,
            settings.notificationPrefs(),
            span,
            checkedOff = handledBedikos(store.entries.active(), snapshot),
            hers = !core.viewing,
        )
    }

    /** Why this Android phone may stop the reminders, by what `Platform` names the same; asked behind the app too. */
    fun backupsNeeded(
        pausesWhenUnused: Boolean?,
        hasNeverSleepingList: Boolean,
    ): Set<BackupReminders> =
        setOfNotNull(
            BackupReminders.SAMSUNG.takeIf { hasNeverSleepingList && !core.flag(Flag.NEVER_SLEEPING) },
            BackupReminders.PAUSED.takeIf { pausesWhenUnused == true },
        )

    /** Whether a reminder about something over at [ends] may show now: not once it is, nor on Shabbos or Yom Tov. */
    fun mayRemind(ends: Instant): Boolean = core.now() < ends && calendar.snapshot()?.resting != true

    /** When to ask her to open the app, by the phone's clock, where [which] may stop reminders; none with no place. */
    fun backups(which: Set<BackupReminders>): List<LocalDateTime> {
        val snapshot = calendar.snapshot() ?: return emptyList()
        val phones = TimeZoneContext.System.currentTimeZone()
        val opened = lastOpened()?.toLocalDateTime(phones) ?: return emptyList()
        return Reminders.backups(
            snapshot,
            settings.notificationPrefs(),
            opened.date,
            core.now().toLocalDateTime(phones),
            which,
        )
    }

    /** When the app was last on screen; a rebuild of the reminders behind it does not count. */
    @ModelWorkings
    internal fun lastOpened(): Instant? =
        store.settings[PhoneValue.LAST_OPENED]
            ?.jsonPrimitive
            ?.longOrNull
            ?.let(Instant::fromEpochMilliseconds)

    /** Kept without a new [ModelCore.revision]: no screen shows it. */
    @ModelWorkings
    internal fun keepOpened() =
        store.settings.put(PhoneValue.LAST_OPENED, JsonPrimitive(core.now().toEpochMilliseconds()))
}
