# 0048. Two presets offered for now, and the rules only on Custom's page

- Status: Accepted; amends [0031](0031-booklet-rules-fixed-in-code.md),
  [0041](0041-presets-as-layers-bneh-beisecha.md) and [0044](0044-shulchan-aruch-and-sephardi-presets.md); amended by
  [0085](0085-the-chabad-preset.md), [0143](0143-minhagim-in-groups-and-a-general-ashkenazi-one.md) and
  [0161](0161-the-minhagim-open-by-group-and-a-switch-says-what-it-changes.md)
- Date: 2026-12-16

## Context

The Minhag card listed five choices and, under a named preset, every rule with its value, read-only. The owner
found it too much for the first release, and the onah row on the day card too, and decided on 16 December 2026 to
simplify both while keeping the engine whole, since some of it may come back in a better place.

## Decision

- The Minhag card and Custom's "Start from" offer only Chassidish and Sephardi (R. Ovadia Yosef), and the card
  offers Custom. Shulchan Aruch and R. Mordechai Eliyahu are hidden by `PresetId.offered`; their values, sources
  and tests stay, and a phone, backup or export that holds one still works and shows it marked. Once she leaves a
  hidden preset it is no longer listed; the app is not yet released, so only test phones can hold one.
- The list of rules is only on Custom's page. The Minhag card no longer shows a named preset's values.
- So that seeing the rules changes none of them, choosing Custom starts from the minhag in use, not from
  Chassidish, unless she edited a rule in Custom before: then that Custom returns as she left it (ADR 0041).
- The day card no longer has the row to "What an onah forbids" (0041, point 6). Its card stays under Help, Sources.

## Consequences

Offering a hidden preset again is one change to its `offered` flag.
