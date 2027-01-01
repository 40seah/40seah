package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.zman_may_lead
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.text.title
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.places.Place
import app.fortyseah.shell.AppTheme
import app.fortyseah.shell.PageStack
import app.fortyseah.shell.WhatsNewSheet
import app.fortyseah.shell.rememberNow
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.TileGroup
import app.fortyseah.zmanim.ui.ZmanSheetPage
import app.fortyseah.zmanim.ui.place.CheckTravel
import app.fortyseah.zmanim.ui.place.TravelDialog
import app.fortyseah.zmanim.ui.zmanimCardTitle
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The whole app over [model], [dark] or as the phone is. */
@Composable
fun LuachApp(
    model: LuachModel,
    dark: Boolean? = null,
) = AppTheme(model.phone, model.inFront, dark, ::luachPalette) {
    OwnZmanNames { Screens(model) }
}

@Composable
private fun Screens(model: LuachModel) {
    // As he comes back, not as it was when he left.
    val now = maxOf(rememberNow(model.inFront, model.revision, model::now), model.returnedAt)
    CheckTravel(model.locations, model.returnedAt, model.inFront, model.settingUp)
    // The tabs keep their saved state while "Where are you?" is drawn instead.
    val pages = rememberSaveableStateHolder()
    when {
        model.settingUp -> {
            PageStack(model.steps.pages, onBack = { model.stepBack(model.steps.pages.last())?.invoke() }) { step ->
                FirstRun(step, model, now)
            }
        }

        // No screen is drawn without a place; the page goes as soon as there is one.
        model.locations.needed -> {
            PlacePage(model, onBack = null)
        }

        else -> {
            pages.SaveableStateProvider(PAGES) { AppPages(model, now) }
        }
    }
}

/** The key the saved state of the pages is kept under. */
private const val PAGES = "pages"

/** The tabs of [model] with what is open over them, as the app and the tour's pictures both show them. */
@Composable
internal fun AppPages(
    model: LuachModel,
    now: Instant,
) {
    val place = model.locations.place ?: return
    val byHeight = remember(model.revision) { model.shitos.byHeight }
    LaunchedEffect(place, byHeight) { if (byHeight) model.learnHeight(place) }
    val open = model.pages.pages.last()
    TabFrame(LuachTab.entries, model.tab, model::selectTab, showTabs = open is LuachPage.Home) { modifier ->
        PageStack(model.pages.pages, onBack = model::back, isTab = { it is LuachPage.Home }) { page ->
            PageOf(page, model, place, now, modifier)
        }
    }
    if (open is LuachPage.Home) model.openZman?.let { (zman, date) -> SheetOf(zman, date, model, place, now) }
    val travel = model.locations.travel
    if (travel != null && open != LuachPage.Card.PLACE) {
        TravelDialog(
            travel,
            onUpdate = { model.pages.push(LuachPage.Card.PLACE) },
            onStayed = model.locations::stayedInPlace,
            onSeen = model.locations::sawTravel,
        )
    } else if (open is LuachPage.Home) {
        val whatsNew = remember(model.revision) { model.whatsNew() }
        if (whatsNew != null) WhatsNewSheet(whatsNew, changelogs, model::sawWhatsNew)
    }
}

/** What [page] shows: a tab, with room for the bar of tabs by [modifier], or a page over them. */
@Composable
internal fun PageOf(
    page: LuachPage,
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier = Modifier,
) = when (page) {
    is LuachPage.Home -> {
        TabPage(page.tab, model, place, now, modifier)
    }

    is LuachPage.Card -> {
        CardOf(page, model, place, now)
    }

    is LuachPage.OfZman -> {
        LuachCard(model, page, zmanName(zmanimCardTitle(page.key))) { ZmanPage(model, page.key, place, now) }
    }

    is LuachPage.OfAlert -> {
        LuachCard(model, page, stringResource(page.title)) { AlertPage(model, page, place, now) }
    }

    is LuachPage.Help -> {
        LuachCard(model, page, stringResource(page.topic.title)) { HelpPage(page.topic) }
    }
}

/** The sheet of [zman] on [date], and whether it may take Today's banner. */
@Composable
private fun SheetOf(
    zman: DayZman,
    date: LocalDate,
    model: LuachModel,
    place: Place,
    now: Instant,
) {
    if (remember(zman, model.revision) { model.shitos.isOff(AlertOf.OfZman(zman)) }) {
        // Turned off on its own page, it has no sheet to go back to.
        LaunchedEffect(Unit) { model.openZman = null }
        return
    }
    val sheet = remember(zman, date, model.revision, place, now) { model.zmanSheet(zman, date, place, now) }
    val setting =
        zman.setting.takeIf { it != LuachPage.Card.NETZ_AND_SHKIAH || model.rememberCanGoByHeight(place) == true }
    ZmanSheetPage(
        sheet,
        place,
        model.shitos.clock,
        onClose = { model.openZman = null },
        onSetting = setting?.let { { model.pages.push(it) } },
    ) {
        Section(null) {
            AlertsOfZman(model, zman)
            if (zman in TileGroup.DAY_ZMANIM) {
                val may = remember(zman, model.revision) { zman in model.todays.mayLead }
                ToggleRow(stringResource(Res.string.zman_may_lead), may, { model.todays.letLead(zman, it) })
            }
        }
    }
}

@Composable
private fun TabPage(
    tab: LuachTab,
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier,
) = when (tab) {
    LuachTab.TODAY -> TodayTab(model, place, now, modifier)
    LuachTab.ZMANIM -> ZmanimTab(model, place, now, modifier)
    LuachTab.LUACH -> CalendarTab(model, place, now, modifier)
    LuachTab.SETTINGS -> SettingsTab(model, modifier)
}
