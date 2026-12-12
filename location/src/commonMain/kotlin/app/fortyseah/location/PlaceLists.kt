package app.fortyseah.location

/**
 * The city list release this version of the app accepts. Changing it means publishing a new release with the
 * city list workflow (see tools/placelist/README.md) and copying the size and SHA-256 it prints here.
 */
object PlaceLists {
    /** GeoNames data of 2026-12-12: 172,329 towns and cities and 41,488 US ZIP codes. */
    val CURRENT: PlaceListPin =
        PlaceListPin(
            url = "https://github.com/40seah/40seah/releases/download/places-2026.12.12/places-v1.bin",
            sha256 = "374d3d6d9f60923b04708e6cf5bff0fc88e71194f227ed27da3e1cf308e83ea9",
            sizeBytes = 11_272_511,
        )
}
