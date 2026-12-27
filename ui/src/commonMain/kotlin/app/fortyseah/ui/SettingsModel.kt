package app.fortyseah.ui

import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.calendarView
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.NotificationPrefsCodec
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration

/** What she set: her minhag and its rules, her rav's answers, and what this phone keeps for itself. */
@OptIn(ModelWorkings::class)
class SettingsModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
) {
    /** The rules of her minhag, without her decisions, bedikos or a rav's answers, for the tour's made-up calendar. */
    fun minhagRules(): HalachicSettings = store.settings.minhagRules()

    fun halachic(): HalachicSettings = store.settings.halachic()

    private fun save(rules: HalachicSettings) {
        store.settings.saveHalachic(rules)
        core.revision++
    }

    /**
     * Picks a preset, with its times (ADR 0042). Custom returns to the rules she last edited in it, or else starts from
     * the minhag in use (ADR 0048), and keeps the times in use: hers do not come back once a named preset replaced them.
     */
    fun choosePreset(id: PresetId) {
        if (!core.mayEdit()) return
        val chosen =
            if (id == PresetId.CUSTOM) {
                val current = halachic()
                val stored = store.settings.storedRules()
                val start =
                    if (SettingsCodec.rules.any { it.key in stored }) {
                        SettingsCodec.decode(stored + (SettingsCodec.PRESET to PresetId.CUSTOM.key))
                    } else {
                        Presets.custom(current.base)
                    }
                start.copy(time = current.time)
            } else {
                Presets.of(id)
            }
        save(chosen)
    }

    /** Starts Custom again from the rules and times of the named preset [base], after she confirms. */
    fun startCustomFrom(base: PresetId) {
        if (!core.mayEdit()) return
        save(Presets.custom(base))
    }

    /** Sets the calendar's times; under a named minhag, she has confirmed that it becomes Custom, starting from it. */
    fun setCalendarTimes(rules: TimeRules) {
        if (!core.mayEdit()) return
        val settings = halachic()
        val custom = if (settings.isEditable) settings else Presets.custom(settings.preset)
        // Dawn is a rule of the preset, not a calendar time: it stays as it is.
        save(custom.copy(time = rules.copy(dawn = custom.time.dawn)))
    }

    /** The shitos on for each luach time, kept on this phone. */
    fun shitos(): Map<LuachZman, List<Shita>> = store.settings.shitos()

    fun setShitos(
        zman: LuachZman,
        shitos: List<Shita>,
    ) {
        store.settings.saveShitos(zman, shitos)
        core.revision++
    }

    fun resetShitos() {
        store.settings.resetShitos()
        core.revision++
    }

    /** The bedikos of the seven days she is reminded of, or none (ADR 0103). */
    fun remindOfBedikos(plan: BedikahPlan) {
        if (!core.mayEdit()) return
        store.transaction {
            store.settings.saveBedikahPlan(plan)
            // Off for good, not only while hidden: turned on again, the phone's reminders start off.
            if (plan.keepsNone) setNotificationPrefs(notificationPrefs())
        }
        core.revision++
    }

    /** Sets one rule of Custom. False when refused: under a named preset, for an option this version lacks, or here. */
    fun setRule(
        key: String,
        value: String,
    ): Boolean {
        if (!core.mayEdit()) return false
        val changed = SettingsCodec.change(halachic(), key, value) ?: return false
        save(changed)
        return true
    }

    private fun storedAutoSaveSeconds(): Int? =
        store.settings[PhoneValue.AUTO_SAVE_SECONDS]
            ?.jsonPrimitive
            ?.intOrNull

    /** Saves her rav's [answer] to [question], one of [SettingsCodec.answersTo]; null takes it back. */
    fun answerRav(
        question: RavQuestion,
        answer: String?,
    ) {
        if (!core.mayEdit()) return
        store.settings.answerRav(question, answer)
        core.revision++
    }

    /** Accepts or ignores a pattern, or (with [choice] null) takes the decision back. */
    fun decideKavua(
        pattern: KavuaPattern,
        choice: KavuaChoice?,
        cancelsOnahBeinonis: Boolean? = null,
    ) {
        if (!core.mayEdit()) return
        store.settings.decideKavua(
            pattern.key,
            choice?.let { KavuaDecision(pattern.key, it, cancelsOnahBeinonis) },
        )
        core.revision++
    }

    /** The auto-save countdown in whole seconds, 0 for off. */
    fun autoSaveSeconds(): Int = storedAutoSaveSeconds() ?: AutoSave.DEFAULT.inWholeSeconds.toInt()

    fun setAutoSaveSeconds(seconds: Int) = core.put(PhoneValue.AUTO_SAVE_SECONDS, JsonPrimitive(seconds))

    /**
     * The notification settings: per phone, never backed up. The bedikos' are off while she is reminded of none, as
     * their switch is not shown then (ADR 0103).
     */
    fun notificationPrefs(): NotificationPrefs {
        val prefs =
            store.settings[PhoneValue.NOTIFICATIONS]?.let { NotificationPrefsCodec.decode(it) }
                ?: NotificationPrefs()
        return if (halachic().bedikos.keepsNone) prefs.turned(ReminderKind.BEDIKAH, false) else prefs
    }

    fun setNotificationPrefs(prefs: NotificationPrefs) {
        // Setup, which asks for this elsewhere, was not gone through on a phone that shows another's calendar.
        val firstOn = core.viewing && notificationPrefs().allOff && !prefs.allOff
        keep(prefs)
        core.revision++
        if (firstOn && core.platform.notificationsAllowed != true) core.platform.requestNotifications()
    }

    /**
     * Another calendar came here or went, in its transaction: its reminders are off until turned on. What is hidden
     * stays hidden, a choice of privacy as the lock is. No screen reads again until that is saved.
     */
    @ModelWorkings
    internal fun startRemindersOver() {
        val old = notificationPrefs()
        val off = if (core.viewing) ReminderKind.entries.toSet() else ReminderKind.START_OFF
        keep(NotificationPrefs(off, discreet = old.discreet, discreetText = old.discreetText))
    }

    private fun keep(prefs: NotificationPrefs) =
        store.settings.put(PhoneValue.NOTIFICATIONS, NotificationPrefsCodec.encode(prefs))

    /** The countdown for this phone: the auto-save setting, scaled by the accessibility timeout. */
    fun autoSaveDuration(): Duration? =
        AutoSave.durationFor(storedAutoSaveSeconds(), core.platform::accessibilityTimeout)

    val calendarView: CalendarView get() = store.settings.calendarView

    /** Changes what is kept now, not what was last drawn, so two quick taps both count. */
    fun changeCalendarView(change: (CalendarView) -> CalendarView) {
        store.settings.calendarView = change(calendarView)
        core.revision++
    }
}
