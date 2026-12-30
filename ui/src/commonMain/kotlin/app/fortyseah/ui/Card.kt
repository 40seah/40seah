package app.fortyseah.ui

import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.shell.SettingTarget
import app.fortyseah.shell.res.settings_about
import app.fortyseah.shell.res.settings_language
import app.fortyseah.shell.res.settings_tour
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.custom_base
import app.fortyseah.ui.res.minhag_changes
import app.fortyseah.ui.res.settings_app_icon
import app.fortyseah.ui.res.settings_app_lock
import app.fortyseah.ui.res.settings_auto_save
import app.fortyseah.ui.res.settings_backup
import app.fortyseah.ui.res.settings_bedikos
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_discreet
import app.fortyseah.ui.res.settings_export
import app.fortyseah.ui.res.settings_how_to
import app.fortyseah.ui.res.settings_minhag
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.settings_place_lookup
import app.fortyseah.ui.res.settings_rav
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.res.settings_terms
import app.fortyseah.ui.res.sharing_every
import app.fortyseah.ui.res.sharing_server
import app.fortyseah.ui.res.sharing_share
import app.fortyseah.ui.res.sharing_show
import app.fortyseah.ui.res.sharing_title
import app.fortyseah.ui.settings.HowTo
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.shortRuleTitle
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.ui.res.where_title
import app.fortyseah.zmanim.ui.res.zmanim_other_city
import app.fortyseah.zmanim.ui.text.title
import app.fortyseah.zmanim.ui.zmanimCardTitle
import org.jetbrains.compose.resources.StringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** A card opened over Settings (or as a first-run step): a [CardKind], or one that names what it shows. */
sealed interface Card : SettingTarget {
    /** A rule of Custom's page, by its [key]. */
    data class Rule(
        val key: String,
    ) : Card {
        override val title get() = shortRuleTitle(key)
        override val under get() = CardKind.CUSTOM
    }

    /** The Minhag card for the rule with [key], searched for and changed only under Custom. */
    data class SearchedRule(
        val key: String,
    ) : Card {
        override val title get() = CardKind.MINHAG.title
    }

    /** The minhagim of a [group], to pick hers from, or [forCustom] the one that Custom is based on. */
    data class Minhagim(
        val group: MinhagGroup,
        val forCustom: Boolean = false,
    ) : Card {
        override val title get() = group.title
        override val under get() = if (forCustom) CardKind.BASED_ON else CardKind.MINHAG
    }

    /** What changes if she goes over to the preset [to], and the button that does it. */
    data class MinhagChanges(
        val to: PresetId,
    ) : Card {
        override val title get() = Res.string.minhag_changes
        override val under get() = CardKind.MINHAG
    }

    /** A row of the zmanim table, by its [key]. */
    data class Zman(
        val key: String,
    ) : Card {
        override val title get() = zmanimCardTitle(key)
        override val under get() = CardKind.ZMANIM
    }

    /** The minhagim of a [group], under Mekoros. */
    data class MekorosGroup(
        val group: MinhagGroup,
    ) : Card {
        override val title get() = group.title
        override val under get() = CardKind.SOURCES
    }

    /** What a minhag does, under Mekoros. */
    data class MekorosMinhag(
        val preset: PresetId,
    ) : Card {
        override val title get() = presetTitle(preset)
        override val under get() = CardKind.SOURCES
    }

    /** The halachos of a [topic], under Mekoros. */
    data class MekorosTopic(
        val topic: RuleGroup,
    ) : Card {
        override val title get() = groupTitle(topic)
        override val under get() = CardKind.SOURCES
    }

    /** The halacha of the rule [key], under Mekoros: every ruling on it and where each comes from. */
    data class Halacha(
        val key: String,
    ) : Card {
        override val title get() = shortRuleTitle(key)
        override val under get() = CardKind.SOURCES
    }

    /** A page of the FAQ. */
    data class Topic(
        val howTo: HowTo,
    ) : Card {
        override val title get() = howTo.title
        override val under get() = CardKind.HOW_TO
    }
}

/** The page of Mekoros on what this card sets, which its question mark opens; null for a card with no sources. */
val Card.mekoros: Card?
    get() =
        when (this) {
            CardKind.MINHAG, CardKind.CUSTOM, CardKind.BASED_ON -> CardKind.SOURCES
            is Card.Minhagim -> Card.MekorosGroup(group)
            is Card.Rule -> Card.Halacha(key)
            is Card.SearchedRule -> Card.Halacha(key)
            else -> null
        }

/** Each card that there is only one of, with the [icon] on its Settings row, or the card its row is [under]. */
enum class CardKind(
    override val title: StringResource,
    override val icon: LineIcon? = null,
    override val under: CardKind? = null,
) : Card {
    LANGUAGE(ShellRes.string.settings_language, LineIcon.GLOBE),
    MINHAG(Res.string.settings_minhag, LineIcon.BOOK),

    /** Custom's own page: the preset it is based on, then every rule, each opening its own card. */
    CUSTOM(Res.string.settings_custom, under = MINHAG),

    /** The groups to pick Custom's base from. */
    BASED_ON(Res.string.custom_base, under = CUSTOM),

    /** "Where are you?", on the first run and whenever no location is known too. */
    WHERE(ZmanimRes.string.where_title, LineIcon.PIN),

    /** Where one entry was made; for an earlier day its page asks "Where were you?". */
    ENTRY_PLACE(ZmanimRes.string.where_title),
    PLACE_LOOKUP(Res.string.settings_place_lookup, LineIcon.PIN),
    PAST_PERIODS(Res.string.settings_past_periods, LineIcon.HISTORY),
    CALENDAR(CalendarRes.string.tab_calendar, LineIcon.CALENDAR),
    AUTO_SAVE(Res.string.settings_auto_save, LineIcon.TIMER),
    BEDIKOS(Res.string.settings_bedikos, LineIcon.CHECK),

    /** Her rav's answers, and what he is to be asked each time (ADR 0162). */
    RAV(Res.string.settings_rav, LineIcon.QUESTION),

    /** The Zmanim settings page (ADR 0042): its rows open [Card.Zman] cards. */
    ZMANIM(ZmanimRes.string.tab_zmanim, LineIcon.CLOCK),

    NOTIFICATIONS(Res.string.settings_notifications, LineIcon.BELL),
    SHABBOS(Res.string.settings_shabbos, LineIcon.SUNSET),
    DISCREET(Res.string.settings_discreet, LineIcon.EYE_OFF),
    APP_LOCK(Res.string.settings_app_lock, LineIcon.LOCK),
    APP_ICON(Res.string.settings_app_icon, LineIcon.APP_ICON),
    BACKUP(Res.string.settings_backup, LineIcon.CLOUD),

    SHARING(Res.string.sharing_title, LineIcon.PEOPLE),

    /** What the other phone will see, to agree to before its code is scanned. */
    SHARE_AGREE(Res.string.sharing_share, under = SHARING),

    /** The code that brings another phone's calendar here. */
    SHARE_CODE(Res.string.sharing_show, under = SHARING),

    SYNC_SERVER(Res.string.sharing_server, under = SHARING),

    /** Only a phone that shows another's calendar has it. */
    SYNC_EVERY(Res.string.sharing_every, under = SHARING),
    EXPORT(Res.string.settings_export, LineIcon.EXPORT),
    DELETED(Res.string.settings_deleted, LineIcon.TRASH),

    /** Help: how to do each thing in the app, each opening its own page (ADR 0096). */
    HOW_TO(Res.string.settings_how_to, LineIcon.QUESTION),

    /** Help: the tour of the main screens. */
    TOUR(ShellRes.string.settings_tour, LineIcon.PLAY),

    /** Help: who rules what and where it is written, by minhag and by halacha (ADR 0158). */
    SOURCES(Res.string.settings_sources, LineIcon.BOOK),

    /** Help: every term the app explains, each opening its explanation. */
    TERMS(Res.string.settings_terms, LineIcon.GLOSSARY),
    ABOUT(ShellRes.string.settings_about, LineIcon.INFO),

    /** Report a problem (ADR 0095). */
    REPORT(DiagnosticsRes.string.report_problem, under = ABOUT),

    /** Another city for the Zmanim tab: a choice, not a setting. */
    ZMANIM_CITY(ZmanimRes.string.zmanim_other_city),
}
