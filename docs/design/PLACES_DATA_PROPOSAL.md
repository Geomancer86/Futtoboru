# Places data proposal (DATA-01, D42)

Status: proposal to BOOK3PRO (owner of validator and loader). Nothing here is in core yet. Staging prototype:
`docs/data/staging/places.json`, checked by `tools/data/validate_staging.py`.

## Why
Towns and cities exist today only as free strings (`areas.json` `places`, club names, person notes). The 1.0 seasons
(1888-89 to 1891-92) need a real country > region (area) > town hierarchy for clubs, grounds, birthplaces, travel
and recruitment, each sourced with a confidence (D14).

## The `places` kind
File `places.json` (a list), kind `place`, in the pack root next to `grounds.json`.

| Field | Rule |
|---|---|
| `id` | stable lower-case slug (`preston`, `bootle`); unique per kind; gets a number in `ids.json` |
| `name` | display name, required |
| `kind` | `city`, `town`, `village` or `district` |
| `area` | core `areas.json` id (the rate area it lies in); or |
| `country` | core `countries.json` id; at least one of `area` / `country` is required |
| `population` | optional `{ "count": n, "year": yyyy }` (census year, e.g. 1881) |
| `lat`, `lon` | optional numbers, decimal degrees |
| `confidence` | `verified`, `unverified` or `placeholder` (as people and clubs) |
| `sources` | required, non-empty list of strings |
| `notes` | optional text |

When both are given, `area`'s country must equal `country` (validator warning-to-error rule). `district` is a
part of a city (Everton in Liverpool) and may later get an optional `within` place id; not needed for v1.

## References from other kinds (all optional)
- `club.town`: place id, where the club is based (a club keeps `country`).
- `ground.place`: place id of the ground; a ground without one is unchanged.
- `person.birthplace`: place id; the free `notes` text stays for unknown towns.
- Aliases: `aliases.json` gets a `place` table, like the other kinds, for renamed ids.
- Dangling ids are errors, resolved after aliases, as every other reference.

## Validator changes (validate.py)
1. Add `"place"` to `KINDS` (the registry also lists it; `assign_ids.py` numbers it).
2. `PACK_FILES["places.json"] = ("place", "place")` and a `place` spec in the record-field table (same
   unknown-field error as other records).
3. Checks: the table above, plus `area` and `country` resolve, `population.year` within 1000..2100, `lat` within
   +-90 and `lon` within +-180, unique id.
4. New optional fields `town` (club), `place` (ground), `birthplace` (person) with a reference check to kind `place`.
5. Warning: a core area whose `places` string has no matching place name (see the mapping below).
`validate_staging.py` already implements steps 3 and the id/confidence/sources rules and can be folded in.

## Loader changes (Java, GameData and records)
1. Read `places.json` in pack order into a `Place` record (`id`, `name`, `kind`, `areaId`, `countryId`,
   `population`, `lat`, `lon`, confidence, sources) with a `PlaceRepository` lookup by data id and runtime number.
2. `Club`, `Ground`, `Person` get nullable `townId` / `placeId` / `birthplaceId` resolved after load.
3. Saves store runtime numbers only (already the rule), so no save change; old saves simply have no places.
4. A pack without `places.json` loads as before (the file is optional in the manifest), so goldens do not change.
5. Packs listing `places.json` need the `dataVersion` bump only when the loader requires it.

## Mapping the `areas.json` `places` strings
Each area has `"places": ["Preston", "Blackburn", ...]` (names used by recruitment to place a man in a rate area).
- Staged places carry `area` = the area id and `name` = that string, so the old strings are derivable:
  `places(area) = [p.name for p in places if p.area == area]`.
- Migration: keep the strings in v1 and add a validator warning when a string has no place with that name in that
  area, or a place sits in no area string. When all areas agree, the strings become redundant and are dropped in a
  later dataVersion; until then recruitment reads the strings as today (no behaviour change).
- Towns that fall in a catch-all area keep `area` of that area; a town in a country with no area uses `country`.

## Open questions for BOOK3PRO
- Whether `district` needs `within` now, or later.
- Whether `lat`/`lon` should be required for `city` only (for a future map screen).
- Where historic county boundaries (1888) differ from modern ones: proposed `notes`, not a field.
