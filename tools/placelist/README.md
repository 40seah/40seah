# City list build script

Builds `places-v1.bin`, the offline city list the app downloads once at setup (ADR 0013). It reads GeoNames
files and writes the format in `engine/src/commonMain/kotlin/app/fortyseah/engine/place/PlaceFile.kt`.

Data: [GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The app's about screen must credit GeoNames.

## Publishing a new city list

1. On GitHub, run the **City list** workflow (`.github/workflows/places.yml`) from `develop` by hand. It
   downloads GeoNames, builds the file and keeps `places-v1.bin`, `SHA256SUMS` and `places.txt` (counts, size
   and hash) as the run's `places` artifact.
2. Commit those three files to the public repository [40seah/places](https://github.com/40seah/places), which
   phones download from, and add the commit and date to its README.
3. Copy the size and SHA-256 from `places.txt` into `PlaceLists.CURRENT` in
   `location/src/commonMain/kotlin/app/fortyseah/location/PlaceLists.kt`, with the file's address at that
   commit: `https://raw.githubusercontent.com/40seah/places/<commit>/places-v1.bin`.
4. Never replace a published file: the app refuses any file but the pinned one. A new list is a new commit
   there and a new pin here.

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
