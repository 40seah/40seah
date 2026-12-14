# City list build script

Builds `places.bin`, the offline city list that ships inside the app (ADR 0033). It reads GeoNames files and
writes the format in `zmanim/src/commonMain/kotlin/app/fortyseah/engine/place/PlaceFile.kt`.

Data: [GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The app's about screen must credit GeoNames.

## Updating the city list

1. On GitHub, run the **City list** workflow (`.github/workflows/places.yml`) from `develop` by hand. It
   downloads GeoNames, builds the file and keeps `places.bin`, `SHA256SUMS` and `places.txt` (counts and size)
   as the run's `places` artifact.
2. Commit that `places.bin` as `zmanim-ui/src/commonMain/composeResources/files/places.bin`, with the counts from
   `places.txt` in the pull request. The next app release carries it.

## Building on your machine

```sh
mkdir -p build/geonames && cd build/geonames
curl -fsSLO https://download.geonames.org/export/dump/cities1000.zip
curl -fsSLO https://download.geonames.org/export/dump/countryInfo.txt
curl -fsSLO https://download.geonames.org/export/dump/admin1CodesASCII.txt
curl -fsSLO https://download.geonames.org/export/zip/US.zip
curl -fsSLO https://download.geonames.org/export/dump/IL.zip
curl -fsSLO https://download.geonames.org/export/dump/PS.zip
unzip -o cities1000.zip && unzip -o US.zip US.txt && unzip -o IL.zip IL.txt && unzip -o PS.zip PS.txt && cd ../..
./gradlew :tools:placelist:run --args="--cities build/geonames/cities1000.txt,build/geonames/IL.txt,build/geonames/PS.txt \
  --countries build/geonames/countryInfo.txt --admin1 build/geonames/admin1CodesASCII.txt \
  --zips build/geonames/US.txt --source 'GeoNames (geonames.org) $(date -u +%F), CC BY 4.0' \
  --out zmanim-ui/src/commonMain/composeResources/files/places.bin"
```

GeoNames changes daily, so two builds on different days give different files and hashes.
