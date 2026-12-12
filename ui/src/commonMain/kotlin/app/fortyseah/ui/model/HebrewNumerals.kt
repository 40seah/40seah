package app.fortyseah.ui.model

/**
 * A number in Hebrew letters, as Hebrew dates are written: 1 is א׳, 15 is ט״ו, 16 is ט״ז, 5787 is תשפ״ז (the
 * thousands are left out, as usual). A single letter takes a geresh, more than one take gershayim before the last.
 */
fun hebrewNumeral(number: Int): String {
    require(number > 0) { "Hebrew numerals start at 1, was $number" }
    var n = number % 1000
    if (n == 0) n = number
    val letters = StringBuilder()
    while (n >= 400) {
        letters.append('ת')
        n -= 400
    }
    for ((value, letter) in HUNDREDS) {
        if (n >= value) {
            letters.append(letter)
            n -= value
        }
    }
    when (n) {
        // Written as 9 + 6 and 9 + 7 so as not to spell part of the divine name.
        15 -> {
            letters.append("טו")
        }

        16 -> {
            letters.append("טז")
        }

        else -> {
            for ((value, letter) in TENS) {
                if (n >= value) {
                    letters.append(letter)
                    n -= value
                    break
                }
            }
            if (n > 0) letters.append(UNITS[n - 1])
        }
    }
    return if (letters.length == 1) {
        "$letters$GERESH"
    } else {
        letters.insert(letters.length - 1, GERSHAYIM).toString()
    }
}

private val HUNDREDS = listOf(300 to 'ש', 200 to 'ר', 100 to 'ק')
private val TENS =
    listOf(
        90 to 'צ',
        80 to 'פ',
        70 to 'ע',
        60 to 'ס',
        50 to 'נ',
        40 to 'מ',
        30 to 'ל',
        20 to 'כ',
        10 to 'י',
    )
private const val UNITS = "אבגדהוזחט"
private const val GERESH = '׳'
private const val GERSHAYIM = '״'
