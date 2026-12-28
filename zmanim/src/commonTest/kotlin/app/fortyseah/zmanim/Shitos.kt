package app.fortyseah.zmanim

/** Each of [zmanim] by its shita of this [key]. */
internal fun shitosBy(
    key: String,
    vararg zmanim: LuachZman,
): Map<LuachZman, List<Shita>> = zmanim.associateWith { listOf(checkNotNull(it.library.of(key)) { "$it $key" }) }
