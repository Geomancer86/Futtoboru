# R-789: match officials, proposed data shape (for the code lane)

Proposal only. Nothing here is loaded, validated or promoted yet. Data: `proposed/match_officials_R-789.json`, converted from
R-423's `proposed/officials_real_1888-93.json` (136 officials as printed, 185 match rows, 156 season-role rows; Everton's matches
and the FA Cup finals only: the Blue Correspondent transcribes Everton's papers, so every count is a floor).

## Era truth (dated law)
Core `era/events.json` `ifab-1891-referee-linesmen`: announced 1891-06-02, **effective 1891-09-01**, `rules.officials` becomes
`REFEREE_AND_LINESMEN`. Before it: one **umpire per side** plus a **referee** (off the pitch, appeal-driven). After: referee on the
pitch, the umpires become **linesmen**. So `role` is era-bound: `umpire` only for dates before 1891-09-01, `linesman` only from it,
`referee` always.

## Kinds (two, one file each when promoted)
1. **`match_official`** (`officials.json` in a pack, or staged `proposed/`): the man or the printed name.
   `id` (`official-<slug>`), `printedName` (as the source prints it; OCR forms kept), `place` (town or club as printed, or null),
   `person` (a `people.json` id or null), `personCandidate` + `candidateNote` (hint only, never followed), `sameSurnamePrinted`
   (ids deliberately NOT merged), `confidence` (`unverified` here), optional `sources`.
   Only 3 of 136 carry `person` (Marindin, Clegg, C. J. Hughes): the ones whose FA Cup final staged `proposed/officials.json`
   already ties to a staged man. A null `person` is a real official with no birth data; promotion may generate a runtime Person.
2. **`official_season`** (`official_seasons.json`, pack level, one row per official, season and role): `id`
   (`<official>--<season>--<role>`), `person` (an `official` id, not a people id: named for the D15 pattern), `season` (`1888-89`),
   `role` (`referee` | `umpire` | `linesman`), `association` (county FA only when printed, e.g. "Cheshire Association"; else null),
   `place`, `matches` (below), `sources` (non-empty), `confidence`.
   Rename `person` to `official` in the final schema if the code lane prefers; the staged file keeps R-789's draft names.

## How a match refers to its officials
A League match has **no stable id** (fixtures are generated; results live in CSV reference data, D17). A match ref is the natural key
`{season, competition, date, home, away}` with club ids, kept in the `matches` rows: `date`, `competition` (`football-league` |
`fa-cup` | null when unprinted), `home`, `away` (club ids), plus `competitionPrinted`, `homePrinted`, `awayPrinted`. An FA Cup final
also carries `eventId` (the id in `proposed/cup_final_lineups_1888-93.json`, e.g. `fa-1891-cup-final-blackburn-notts`). Optional
`printedNote`, `matchNote`, `flags`, `printedRole`, `source` per row. Game code reads these as **history only (D17)**: a match the
player plays still draws its officials from the invented `officials/officials.json` pool (REF-01); real rows may seed that pool's
names for real clubs/years later, never decide a played match.

## Validation rules (for `validate_staging.py`, later)
- ids unique; every `official_season.person` resolves to a `match_official.id`; every non-null `match_official.person` resolves to a person.
- `role` in {referee, umpire, linesman}; `umpire` rows dated before 1891-09-01, `linesman` rows from 1891-09-01 (read the date from the
  era event, not a constant). A row whose printed role disagrees keeps it in `printedRole` with flag `era-role-mismatch` (4 rows:
  Jan 1892 "umpire" rows, likely linesmen mis-named; the staged role is `linesman`) and is a warning, not an error.
- `season` matches the match dates (1 Jul to 30 Jun); `home` / `away` / `eventId` resolve to staged or core ids; `sources` non-empty.
- A person is linked only by evidence; same name or same surname alone is never a merge (`sameSurnamePrinted` lists the near names).
- Flags `competition-not-printed`, `competition-disputed`, `date-from-report`, `date-unresolved`, `weak` stay as warnings; rows with
  competition null are history-only.

## Loader and tests
- Loader: `OfficialsHistory` (read-only, beside `engine/officials/OfficialsPool`), reads `officials.json` + `official_seasons.json`
  when a pack ships them; lookup `officialsFor(season, date, home, away)`.
- Tests: JSON round trip of both kinds; era rule (umpire before / linesman after 1891-09-01) against `ifab-1891-referee-linesmen`;
  reference resolution; headless check that a played match never reads these rows (D17 guard).
- Data gap: no non-Everton League match has a staged referee (needs paid newspaper archives); umpires are mostly surnames with a side marker.
