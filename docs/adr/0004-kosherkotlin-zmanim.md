# 0004. KosherKotlin for zmanim and the Hebrew calendar

- Status: Accepted
- Date: 2026-12-11

## Context

KosherJava is the standard library for zmanim, Hebrew dates, Shabbos and Yom Tov, but it is JVM-only and cannot run on iOS.

## Decision

Use KosherKotlin, the Kotlin Multiplatform port of KosherJava, behind a small `Zmanim` interface in `engine`.

## Consequences

An oracle test suite (M1) compares KosherKotlin with KosherJava across many dates and cities and fails on any difference over one second. If the port drifts, fix it upstream or fork.
