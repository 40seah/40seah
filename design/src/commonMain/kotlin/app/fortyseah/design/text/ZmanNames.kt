package app.fortyseah.design.text

import app.fortyseah.design.res.Res
import app.fortyseah.design.res.allStringResources
import app.fortyseah.design.res.zman_candle_lighting
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.RestTime
import org.jetbrains.compose.resources.StringResource

/** A calendar time's name, named by its zmanim table row (`zman_nightfall`). */
val CalendarTime.title: StringResource
    get() = Res.allStringResources.named(key)

/** The name of the time Shabbos or Yom Tov begins or ends. */
val RestTime.title: StringResource
    get() = if (begins) Res.string.zman_candle_lighting else Res.string.zman_havdalah
