package app.fortyseah.location

/**
 * The city list release this version of the app accepts. Changing it means publishing a new release with the
 * city list workflow (see tools/placelist/README.md) and copying the size and SHA-256 it prints here.
 *
 * The file is served from a fixed commit of the public repository 40seah/places, so phones can download it while
 * the code repository is private (GitHub serves a private repository's release files only to signed-in members).
 */
object PlaceLists {
    /** GeoNames data of 2026-12-12: 172,329 towns and cities and 41,488 US ZIP codes. */
    val CURRENT: PlaceListPin =
        PlaceListPin(
            url =
                "https://raw.githubusercontent.com/40seah/places/" +
                    "592c24963bc323bc30628ee8b76634da18173ba5/places-v1.bin",
            sha256 = "374d3d6d9f60923b04708e6cf5bff0fc88e71194f227ed27da3e1cf308e83ea9",
            sizeBytes = 11_272_511,
        )
}
