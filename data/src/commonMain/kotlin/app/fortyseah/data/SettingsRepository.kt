package app.fortyseah.data

import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.store.Setting
import app.fortyseah.store.SettingScope
import app.fortyseah.store.StoredSettings
import app.fortyseah.store.readAs
import app.fortyseah.store.recordJson
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ZmanimTable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement

/** A setting of the calendar: a rule, a calendar time, a kavua decision, a rav's answer or the bedikos. */
internal class CalendarSetting(
    override val key: String,
) : Setting {
    override val scope get() = SettingScope.SHARED
}

/** The luach times 40seah's Zmanim page can have, each with its shitos; the zmanim app has them all (ADR 0144). */
val OFFERED_SHITOS: Map<LuachZman, List<Shita>> =
    listOf(LuachZman.DAWN, LuachZman.MIDDAY).associateWith { it.shitos.take(2) }

/** Those on until she chooses: dawn at 16.1° and midday. */
val STARTING_SHITOS: Map<LuachZman, List<Shita>> = OFFERED_SHITOS.mapValues { (_, shitos) -> shitos.take(1) }

/** 40seah's settings: this phone's own as [StoredSettings] keeps them, and her minhag, which is shared. */
class SettingsRepository internal constructor(
    private val store: LocalStore,
) : StoredSettings(store, { STARTING_SHITOS }) {
    /** Her minhag alone: a named preset as it is, or Custom with the rules she edited and the zmanim table's times. */
    fun minhagRules(): HalachicSettings {
        val settings = SettingsCodec.decode(storedRules())
        return if (settings.isEditable) {
            settings.copy(time = ZmanimTable.timeRules(settings.time) { text(CalendarSetting(it)) })
        } else {
            settings
        }
    }

    /** The halachic settings the engine uses: her minhag, with her kavua decisions, bedikos and rav's answers. */
    fun halachic(): HalachicSettings = halachic

    /** Read from some sixty rows, and asked for with every answer of the engine. */
    private val halachic by store.kept {
        SettingsCodec.withRavAnswers(
            minhagRules().copy(kavuaDecisions = kavuaDecisions(), bedikos = bedikahPlan()),
            ravAnswers(),
        )
    }

    /** The bedikos of the seven days she is reminded of, a shared row; none until she turns them on (ADR 0103). */
    fun bedikahPlan(): BedikahPlan =
        get(bedikos)?.readAs<Map<Int, List<Int>>, BedikahPlan> { days ->
            BedikahPlan.of(days.mapValues { (_, numbers) -> numbers.mapNotNull(BedikahTime::of).toSet() })
        } ?: BedikahPlan.NONE

    fun saveBedikahPlan(plan: BedikahPlan) =
        put(bedikos, recordJson.encodeToJsonElement(plan.times.mapValues { (_, t) -> t.sorted().map { it.number } }))

    /** Her rav's answers, one shared row each (ADR 0087), so they back up, sync and stay whatever the preset. */
    fun ravAnswers(): Map<RavQuestion, String> =
        RavQuestion.entries.mapNotNull { q -> text(ravKey(q))?.let { q to it } }.toMap()

    /**
     * Saves her rav's [answer] to [question], and clears a Custom value of its rule, so taking the answer back leaves the
     * preset; null clears the answer, so the preset's way is kept again.
     */
    fun answerRav(
        question: RavQuestion,
        answer: String?,
    ) {
        store.transaction {
            putOrRemove(ravKey(question), answer?.let(::JsonPrimitive))
            SettingsCodec.ruleFor(question)?.let { remove(CalendarSetting(it.key)) }
        }
    }

    private fun ravKey(question: RavQuestion) = CalendarSetting(RAV_PREFIX + SettingsCodec.optionKey(question))

    /** The stored rule values by key, Custom's included while another preset is chosen. */
    fun storedRules(): Map<String, String> =
        SettingsCodec.names.mapNotNull { key -> text(CalendarSetting(key))?.let { key to it } }.toMap()

    /**
     * Saves [settings] in one transaction: their rule rows ([SettingsCodec.rows]) and their times in the zmanim table,
     * writing only the rows whose value changed.
     */
    fun saveHalachic(settings: HalachicSettings) {
        // Her rav's answers as stored and as read, whatever [settings] carry, so no rule he set is written as Custom's.
        val rows = SettingsCodec.rows(settings.copy(ravAnswers = SettingsCodec.fitting(ravAnswers())))
        saveRows(rows + ZmanimTable.rows(settings.time, Presets.of(settings.base).time), ::CalendarSetting)
    }

    /** A new phone's preset, until she picks one, this one too, or her calendar comes with its own (ADR 0143). */
    fun startOnNewPhonesPreset() = putStart(preset, JsonPrimitive(PresetId.NEW_PHONE.key))

    /** She went on with the preset a new phone marked: it is her pick from now on. */
    fun pickMarkedPreset() {
        this[preset]?.let { put(preset, it) }
    }

    /** Whether its preset is only what a new phone started on, which she never picked. */
    internal fun isStartingPreset(): Boolean = isAtStart(preset)

    /** The user's answers to suggested kavua patterns, one shared row each, so they back up and sync. */
    fun kavuaDecisions(): List<KavuaDecision> =
        under(KAVUA_PREFIX).mapNotNull { (key, value) ->
            value.readAs<StoredKavuaDecision, KavuaDecision> { stored ->
                KavuaChoice.entries.firstOrNull { it.name.lowercase() == stored.choice }?.let {
                    KavuaDecision(key, it, stored.cancelsOnahBeinonis)
                }
            }
        }

    /** Saves the user's answer to a pattern; null clears it, so the pattern is offered again. */
    fun decideKavua(
        key: String,
        decision: KavuaDecision?,
    ) {
        if (decision == null) return remove(CalendarSetting(KAVUA_PREFIX + key))
        val stored = StoredKavuaDecision(decision.choice.name.lowercase(), decision.cancelsOnahBeinonis)
        put(CalendarSetting(KAVUA_PREFIX + key), recordJson.encodeToJsonElement(stored))
    }

    companion object {
        /** Each kavua decision is stored under this prefix and the pattern's key. */
        const val KAVUA_PREFIX = "kavua."

        /** Each answer of her rav is stored under this prefix and the question's key. */
        const val RAV_PREFIX = "rav."

        /** The bedikos she is reminded of: each day's number to its times' numbers. */
        const val BEDIKOS = "bedikos"
        private val bedikos = CalendarSetting(BEDIKOS)
        private val preset = CalendarSetting(SettingsCodec.PRESET)
    }
}

/** A kavua decision as its row's value. Null is left out, so the starting value still applies. */
@Serializable
private class StoredKavuaDecision(
    val choice: String,
    @SerialName("cancels-onah-beinonis") val cancelsOnahBeinonis: Boolean? = null,
)
