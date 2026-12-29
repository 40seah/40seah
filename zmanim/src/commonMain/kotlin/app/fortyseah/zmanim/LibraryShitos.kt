package app.fortyseah.zmanim

import io.github.kdroidfilter.kosherkotlin.metadata.ZmanAuthority

/** The shitos of a zman: the [common] ones, as printed luchos have them, and every [other][others] KosherKotlin has. */
class ShitaList internal constructor(
    val common: List<Shita>,
    val others: List<Shita>,
) {
    val all: List<Shita> = common + others

    /** The shita stored by [key], or null when this version has none by it. */
    fun of(key: String): Shita? = all.firstOrNull { it.key == key }
}

/** Whose shita a time is, where KosherKotlin tells it by a name and not by a measure. */
enum class Authority(
    val key: String,
    internal val named: (ZmanAuthority) -> Boolean,
) {
    GRA("gra", { it == ZmanAuthority.GRA }),
    BAAL_HATANYA("baal-hatanya", { it == ZmanAuthority.BAAL_HATANYA }),
    ATERET_TORAH("ateret-torah", { it is ZmanAuthority.AteretTorah }),
    AHAVAT_SHALOM("ahavat-shalom", { it == ZmanAuthority.AHAVAT_SHALOM }),
    OHR_HACHAIM("ohr-hachaim", { it == ZmanAuthority.OHR_HACHAIM }),
}

/** Tzeis's shitos. An app whose calendar has a nightfall typed in does not offer them. */
val TZEIS_SHITOS: ShitaList by lazy {
    ShitaList(
        listOf(
            Shita("8.5-degrees") { it.tzaisGeonim8Point5Degrees },
            Shita("72-minutes") { it.tzais72Minutes },
            Shita("72-seasonal-minutes") { it.tzais72Zmanis },
            Shita("50-minutes", ShitaWarning.NEW_YORK) { it.tzais50Minutes },
        ),
        OTHER_TZEIS,
    )
}

/** Every shita of this luach time, but of chatzos, which has the [LuachZman.shitos] alone (ADR 0135). */
val LuachZman.library: ShitaList get() = LUACH_SHITOS.getValue(this)

private val LUACH_SHITOS: Map<LuachZman, ShitaList> by lazy {
    LuachZman.entries.associateWith { ShitaList(it.shitos, OTHERS[it].orEmpty()) }
}

/** Three quarters of a mil of 18 minutes, which [HalachicClock.threeQuartersOfAMilAfterSunset] reads too. */
@Suppress("DEPRECATION")
internal val THREE_QUARTERS_OF_A_MIL =
    Shita("13.5-seasonal-minutes", ShitaWarning.ASK_A_RAV) { it.tzais13Point5MinutesZmanis }

@Suppress("DEPRECATION")
private val OTHER_TZEIS =
    listOf(
        THREE_QUARTERS_OF_A_MIL,
        Shita("20-minutes") { it.tzais20Minutes },
        Shita("3.7-degrees") { it.tzaisGeonim3Point7Degrees },
        Shita("3.8-degrees") { it.tzaisGeonim3Point8Degrees },
        Shita("4.42-degrees", ShitaWarning.ASK_A_RAV) { it.tzaisGeonim4Point42Degrees },
        Shita("4.66-degrees", ShitaWarning.ASK_A_RAV) { it.tzaisGeonim4Point66Degrees },
        Shita("4.8-degrees", ShitaWarning.ASK_A_RAV) { it.tzaisGeonim4Point8Degrees },
        Shita("5.95-degrees") { it.tzaisGeonim5Point95Degrees },
        Shita("6-degrees") { it.tzaisBaalHatanya },
        Shita("6.45-degrees") { it.tzaisGeonim6Point45Degrees },
        Shita("7.083-degrees") { it.tzaisGeonim7Point083Degrees },
        Shita("7.67-degrees") { it.tzaisGeonim7Point67Degrees },
        Shita("ateret-torah") { it.tzaisAteretTorah },
        Shita("9.3-degrees") { it.tzaisGeonim9Point3Degrees },
        Shita("9.75-degrees") { it.tzaisGeonim9Point75Degrees },
        Shita("60-minutes") { it.tzais60Minutes },
        Shita("90-minutes") { it.tzais90Minutes },
        Shita("90-seasonal-minutes") { it.tzais90Zmanis },
        Shita("96-minutes") { it.tzais96Minutes },
        Shita("96-seasonal-minutes") { it.tzais96Zmanis },
        Shita("16.1-degrees") { it.tzais16Point1Degrees },
        Shita("18-degrees") { it.tzais18Degrees },
        Shita("19.8-degrees") { it.tzais19Point8Degrees },
        Shita("120-minutes", ShitaWarning.ONLY_STRICTER) { it.tzais120Minutes },
        Shita("120-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.tzais120Zmanis },
        Shita("26-degrees", ShitaWarning.ONLY_STRICTER) { it.tzais26Degrees },
    )

/**
 * The shitos of each luach time that its own list leaves out. Not read from the library's `allZmanim`: its times have no
 * name to store one by, and what it warns of is in its notes alone. `LibraryShitosTest` checks none is missing.
 */
@Suppress("DEPRECATION")
private val OTHERS: Map<LuachZman, List<Shita>> =
    mapOf(
        LuachZman.DAWN to
            listOf(
                Shita("26-degrees", ShitaWarning.ONLY_STRICTER) { it.alos26Degrees },
                Shita("120-minutes", ShitaWarning.ONLY_STRICTER) { it.alos120Minutes },
                Shita("120-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.alos120Zmanis },
                Shita("19.8-degrees") { it.alos19Point8Degrees },
                Shita("19-degrees") { it.alos19Degrees },
                Shita("18-degrees") { it.alos18Degrees },
                Shita("16.9-degrees") { it.alosBaalHatanya },
                Shita("96-minutes") { it.alos96Minutes },
                Shita("96-seasonal-minutes") { it.alos96Zmanis },
                Shita("90-seasonal-minutes") { it.alos90Zmanis },
                Shita("60-minutes") { it.alos60Minutes },
            ),
        LuachZman.MISHEYAKIR to
            listOf(
                Shita("12.85-degrees") { it.misheyakir12Point85Degrees },
                Shita("9.5-degrees") { it.misheyakir9Point5Degrees },
                Shita("66-seasonal-minutes", ShitaWarning.GREAT_NEED) { it.misheyakir66MinutesZmanis },
                Shita("60-seasonal-minutes") { it.misheyakir60MinutesZmanis },
            ),
        LuachZman.LATEST_SHEMA to
            listOf(
                Shita("mga-120-minutes", ShitaWarning.ONLY_STRICTER) { it.sofZmanShmaMGA120Minutes },
                Shita("mga-96-minutes") { it.sofZmanShmaMGA96Minutes },
                Shita("mga-96-seasonal-minutes") { it.sofZmanShmaMGA96MinutesZmanis },
                Shita("mga-90-minutes") { it.sofZmanShmaMGA90Minutes },
                Shita("mga-90-seasonal-minutes") { it.sofZmanShmaMGA90MinutesZmanis },
                Shita("mga-19.8-degrees") { it.sofZmanShmaMGA19Point8Degrees },
                Shita("mga-18-degrees") { it.sofZmanShmaMGA18Degrees },
                Shita("feinstein-mga-18-degrees") { it.sofZmanShmaMGA18DegreesToFixedLocalChatzos },
                Shita("feinstein-mga-16.1-degrees") { it.sofZmanShmaMGA16Point1DegreesToFixedLocalChatzos },
                Shita("feinstein-mga-90-minutes") { it.sofZmanShmaMGA90MinutesToFixedLocalChatzos },
                Shita("feinstein-mga-72-minutes") { it.sofZmanShmaMGA72MinutesToFixedLocalChatzos },
                Shita("feinstein-gra") { it.sofZmanShmaGRASunriseToFixedLocalChatzos },
                Shita("16.1-degrees-to-sunset") { it.sofZmanShmaAlos16Point1ToSunset },
                Shita("16.1-degrees-to-7.083-degrees") {
                    it.sofZmanShmaAlos16Point1DegreesToTzaisGeonim7Point083Degrees
                },
                Shita("3-hours-before-midday") { it.sofZmanShma3HoursBeforeChatzos },
                Shita("ateret-torah") { it.sofZmanShmaAteretTorah },
                Shita("baal-hatanya") { it.sofZmanShmaBaalHatanya },
            ),
        LuachZman.LATEST_SHACHARIS to
            listOf(
                Shita("mga-120-minutes", ShitaWarning.ONLY_STRICTER) { it.sofZmanTfilaMGA120Minutes },
                Shita("mga-96-minutes") { it.sofZmanTfilaMGA96Minutes },
                Shita("mga-96-seasonal-minutes") { it.sofZmanTfilaMGA96MinutesZmanis },
                Shita("mga-90-minutes") { it.sofZmanTfilaMGA90Minutes },
                Shita("mga-90-seasonal-minutes") { it.sofZmanTfilaMGA90MinutesZmanis },
                Shita("mga-19.8-degrees") { it.sofZmanTfilaMGA19Point8Degrees },
                Shita("mga-18-degrees") { it.sofZmanTfilaMGA18Degrees },
                Shita("feinstein-gra") { it.sofZmanTfilaGRASunriseToFixedLocalChatzos },
                Shita("2-hours-before-midday") { it.sofZmanTfila2HoursBeforeChatzos },
                Shita("ateret-torah") { it.sofZmanTfilaAteretTorah },
                Shita("baal-hatanya") { it.sofZmanTfilaBaalHatanya },
            ),
        LuachZman.LATEST_EATING_CHAMETZ to
            listOf(
                Shita("mga-72-seasonal-minutes") { it.sofZmanAchilasChametzMGA72MinutesZmanis },
                Shita("baal-hatanya") { it.sofZmanAchilasChametzBaalHatanya },
            ),
        LuachZman.LATEST_BURNING_CHAMETZ to
            listOf(
                Shita("mga-72-seasonal-minutes") { it.sofZmanBiurChametzMGA72MinutesZmanis },
                Shita("baal-hatanya") { it.sofZmanBiurChametzBaalHatanya },
            ),
        LuachZman.MINCHA_GEDOLAH to
            listOf(
                Shita("ateret-torah") { it.minchaGedolaAteretTorah },
                Shita("baal-hatanya") { it.minchaGedolaBaalHatanya },
                Shita("baal-hatanya-later-of-two") { it.minchaGedolaBaalHatanyaGreaterThan30 },
                Shita("feinstein-gra") { it.minchaGedolaGRAFixedLocalChatzos30Minutes },
                Shita("ahavat-shalom") { it.minchaGedolaAhavatShalom },
                Shita("ohr-hachaim") { it.minchaGedolaOhrHaChaim },
                Shita("mga-72-minutes") { it.minchaGedola72Minutes },
                Shita("mga-16.1-degrees") { it.minchaGedola16Point1Degrees },
            ),
        LuachZman.MINCHA_KETANAH to
            listOf(
                Shita("ahavat-shalom") { it.minchaKetanaAhavatShalom },
                Shita("feinstein-gra") { it.minchaKetanaGRAFixedLocalChatzosToSunset },
                Shita("baal-hatanya") { it.minchaKetanaBaalHatanya },
                Shita("ateret-torah") { it.minchaKetanaAteretTorah },
                Shita("mga-16.1-degrees") { it.minchaKetana16Point1Degrees },
            ),
        LuachZman.PLAG_HAMINCHA to
            listOf(
                Shita("16.1-degrees-to-sunset", ShitaWarning.ONLY_STRICTER) { it.plagAlosToSunset },
                Shita("feinstein-gra") { it.plagHaminchaGRAFixedLocalChatzosToSunset },
                Shita("baal-hatanya") { it.plagHaminchaBaalHatanya },
                Shita("ahavat-shalom") { it.plagAhavatShalom },
                Shita("ohr-hachaim") { it.plagHaminchaYalkutYosef },
                Shita("16.1-degrees-to-7.083-degrees") { it.plagAlos16Point1DegreesToTzaisGeonim7Point083Degrees },
                Shita("ateret-torah") { it.plagHaminchaAteretTorah },
                Shita("mga-60-minutes") { it.plagHamincha60Minutes },
                Shita("mga-72-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha72MinutesZmanis },
                Shita("mga-90-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha90Minutes },
                Shita("mga-90-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha90MinutesZmanis },
                Shita("mga-96-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha96Minutes },
                Shita("mga-96-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha96MinutesZmanis },
                Shita("mga-120-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha120Minutes },
                Shita("mga-120-seasonal-minutes", ShitaWarning.ONLY_STRICTER) { it.plagHamincha120MinutesZmanis },
                Shita("mga-16.1-degrees", ShitaWarning.ONLY_STRICTER) { it.plagHamincha16Point1Degrees },
                Shita("mga-18-degrees", ShitaWarning.ONLY_STRICTER) { it.plagHamincha18Degrees },
                Shita("mga-19.8-degrees", ShitaWarning.ONLY_STRICTER) { it.plagHamincha19Point8Degrees },
                Shita("mga-26-degrees", ShitaWarning.ONLY_STRICTER) { it.plagHamincha26Degrees },
            ),
        LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS to
            listOf(
                Shita("13.5-minutes-before-7.083-degrees") { it.bainHashmashosRT13Point5MinutesBefore7Point083Degrees },
                Shita("13.24-degrees") { it.bainHashmashosRT13Point24Degrees },
            ),
    )
