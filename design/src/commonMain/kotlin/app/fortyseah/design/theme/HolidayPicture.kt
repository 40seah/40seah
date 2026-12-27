package app.fortyseah.design.theme

import app.fortyseah.zmanim.CalendarDay
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar

/** The picture of the day's holiday, or null where it has none: the one thing of ours beside KosherKotlin's holidays. */
val CalendarDay.holidayPicture: LineIcon?
    get() =
        when (holiday) {
            JewishCalendar.PESACH, JewishCalendar.CHOL_HAMOED_PESACH -> LineIcon.MATZAH
            JewishCalendar.SHAVUOS -> LineIcon.LUCHOS
            JewishCalendar.ROSH_HASHANA -> LineIcon.SHOFAR
            JewishCalendar.YOM_KIPPUR -> LineIcon.GLOSSARY
            JewishCalendar.SUCCOS, JewishCalendar.CHOL_HAMOED_SUCCOS, JewishCalendar.HOSHANA_RABBA -> LineIcon.SUKKAH
            JewishCalendar.SHEMINI_ATZERES, JewishCalendar.SIMCHAS_TORAH -> LineIcon.TORAH
            JewishCalendar.CHANUKAH -> LineIcon.MENORAH
            JewishCalendar.PURIM -> LineIcon.HAMANTASCH
            else -> null
        }
