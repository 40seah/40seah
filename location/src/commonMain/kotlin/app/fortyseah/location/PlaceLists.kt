package app.fortyseah.location

/**
 * To change it, publish a release with the city list workflow (tools/placelist/README.md) and copy its size and
 * SHA-256 here. Served from the public 40seah/places repository, so phones need no sign-in.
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
