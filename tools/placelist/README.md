# City list build script

Builds `places-v1.bin`, the offline city list the app downloads once at setup (ADR 0013). It reads GeoNames
files and writes the format in `engine/src/commonMain/kotlin/app/fortyseah/engine/place/PlaceFile.kt`.

Data: [GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The app's about screen must credit GeoNames.

## Publishing a new city list

1. On GitHub, publish a release from `develop` with a tag such as `places-2026.12.12`. The **City list** workflow
   (`.github/workflows/places.yml`) downloads GeoNames, builds the file and attaches `places-v1.bin`,
   `SHA256SUMS` and `places.txt` (counts, size and hash) to the release.
2. While this repository is private, phones cannot download its release files. Create a release with the same
   tag in the public repository [40seah/places](https://github.com/40seah/places) and attach the same three
   files to it (`gh release download` here, then `gh release upload` there). Once this repository is public, the
   step can be dropped.
3. Copy the size and SHA-256 from `places.txt` into `PlaceLists.CURRENT` in
   `location/src/commonMain/kotlin/app/fortyseah/location/PlaceLists.kt`, with the download URL from
   40seah/places.
4. Never replace a file on a published release: the app refuses any file but the pinned one. A new list is a
   new release and a new pin.

## Building on your machine

```sh
mkdir -p build/geonames && cd build/geonames
curl -fsSLO https://download.geonames.org/export/dump/cities1000.zip
curl -fsSLO https://download.geonames.org/export/dump/countryInfo.txt
curl -fsSLO https://download.geonames.org/export/dump/admin1CodesASCII.txt
curl -fsSLO https://download.geonames.org/export/zip/US.zip
unzip -o cities1000.zip && unzip -o US.zip US.txt && cd ../..
./gradlew :tools:placelist:run --args="--cities build/geonames/cities1000.txt \
  --countries build/geonames/countryInfo.txt --admin1 build/geonames/admin1CodesASCII.txt \
  --zips build/geonames/US.txt --source 'GeoNames (geonames.org) $(date -u +%F), CC BY 4.0' \
  --out build/places-v1.bin"
```

GeoNames changes daily, so two builds on different days give different files and hashes.
