# Data model v2 (P2-4)

Producer decisions (2026-11-27, `docs/ROADMAP.md`): **D11** stable string ids, **D14** all data in JSON like
DarkBlade, **D15** one people table plus season squads, v0.4 saves are not migrated. The patterns come from
DarkBlade's book data (`assets/books`, `BookValidator`, `EntityIds`, `SaveMigrations`).

## Layout
```
futtoboru-core/src/main/resources/gamedata/
  index.txt                  packs in load order (a folder inside a jar cannot be listed)
  core/                      the base pack; a mod is another folder with its own pack.json
    pack.json                id, name, version, dataVersion, seasons, files (every file, explicitly); optional
                             startSeasons (LOAD-02: seasons a career may start in, a subset of seasons; core: 1888-89); ARG-PLAY-6:
                             optional level (D61 "L1".."L3", the gate level the pack reached), sources (strs), notes;
                             squadTarget (int, default 11: men per squad; promote_season and fill_pack_squads both read it).
                             The start season (first listed, else the first season read) gives the start state
                             (squads, editions, League members); every other season gives rules only (calendar,
                             contracts.json, economy.json) and reference, never read by play (D17)
    continents.json countries.json professions.json occupations.json names.json
    competitions.json        football-league, fa-cup (type LEAGUE / CUP); optional re-election rule (G-08): reElectionPlaces,
                             reElectionFrom/Until (season start years), annualMeetingAfterDays, annualMeetingConfidence;
                             SCO-CUP2: a cup that was not played has `suspendedFrom`/`suspendedUntil` (season start
                             years, inclusive) and `suspendedSources`; the game opens no edition of it in those seasons;
                             C2-18a: `openFrom` (season start year) = the first season the cup engine opens an edition
                             (League Cup, Charity Shield); `pyramidStage: true` = never (the test matches);
                             ARG67-19: `abandoned` rows (`season` start year, `after` = `final-first-leg`, dated `note`,
                             `sources`): that edition ends after the final's first leg with no champion
                             (`CompetitionEdition.abandonedNote`; the cup page says "not completed") (Copa Argentina 1970);
                             SCO-1890: a league founded during the game has `founded` (datetime) and `founders` (club
                             ids): the founders' squads (in the start season's squads.json) are built as of that day,
                             after the start world, and the clubs enter the game on it (scottish-league, 30 Apr 1890)
    clubs.json               identity only: name, fullName, founded, country, sources
    grounds.json             stadiums: capacity, value, rent, description, sources; optional history (GRD-01)
    people.json              every real person once: firstName, lastName, born, country, confidence, sources
    aliases.json             old id -> new id, per kind, kept forever
    people/same_man_links.json  SAME-MAN-B (D108, core only): {links: [{id, people, basis, confidence, note,
                             evidence}]}, written from docs/data/staging/ by tools/data/promote_same_man.py; a link is a
                             printed tie or two reads of different sources, never inferred. When a pack holding
                             people[1:] is loaded, those records fold onto people[0] (an alias each, numbers kept);
                             error: two of its ids in one club's squad of one season, or people[0] in no loaded pack
    ids.json                 data id -> runtime number, per kind, append-only (P2-5)
    seasons/1888-89/
      season.json            start, countries, editions (league + cup, with participants), calendar (P2-14)
      squads.json            per club this season: ground, balance (optional), players (person ids), positions, dribbling (E-01)
      nationality_modifiers.json  region_modifiers.json
      contracts.json         wage bands per club standing, squad sizes (G-04, see below)
      economy.json           money per club standing outside wages: balance, admission, subscriptions (G-12a)
      results.json           real results of the season: reference data only (D17), see below
```
What changes from season to season (ground, balance, squad) lives in the season folder; what is permanent
(a club, a person) lives once at pack level. A player who moves or plays several seasons is one person.

### Mod packs: `<game folder>/mods/data/<pack>/` (MOD-01b, D56)
Optional packs (later season packs such as pack A 1893-98, third-party mods) ship as folders next to the saves, not
in the jar. `GameData` reads them after the classpath packs, in folder-name order; each folder is a pack with the core
layout: its own `pack.json` (`id` = the folder name; third-party mods use `author.slug`), and its **own `ids.json`**
with a number range no loaded pack uses (a third-party mod: the next free block of 10 000 of the mod band, a
season pack: a pack-band block, see "Runtime numbers"; `python tools/data/assign_ids.py --mod
<folder>`). A pack may add seasons (`seasons/<id>/season.json`, rules only unless in `startSeasons`), squads in another
pack's season (its clubs in the 1888-89 start world), clubs, grounds, people, competitions, era `events.json` (never a
second `baseline.json`) and `startSeasons` (appended; the first loaded start season stays the default).
  A start season's `season.json` may list `freeAgents` (person ids, START-89b): men free on its first day, put among the
  game's free agents (position and tier 2-3 ability given at load); a squad's `balance` is that club's start balance.
- **Skipped as a whole** (one error in the `DataReport`, the game starts without it): no or invalid `pack.json`, `id`
  not its folder name, a listed file missing or not JSON, no `ids.json`, a range overlapping a loaded pack's. A folder
  without `pack.json` is ignored (warning). **Inside a loaded pack** a broken record is skipped as in core, and a
  record whose id a loaded pack already has is the broken one (core always wins). An era events file that the era
  profile refuses is left out on its own (the core era stays).
- **Saves:** the header's `packs` list names every pack read. Loading a save whose pack is not installed gives
  `LoadResult.Status.MISSING_PACK` with the pack ids (bundle text `save_missing_pack`), never a crash.
- **Checks:** `python tools/data/validate.py --mod <folder>` (a pack folder or a folder of them) runs the same rules
  after core; an era message key missing from the game's bundles is a warning for a mod (a language pack, MOD-01, can
  give the text), an error in core. Test fixture: `futtoboru-core/src/test/resources/mods-fixtures/data/`.

## Identity
- **Data ids** are lower-case slugs, unique per kind, compared ignoring case: `preston-north-end`, `deepdale`,
  `fa-cup-1888-89`. People: `first-last-birthyear` (`fred-dewhurst-1863`), with `-2` when taken.
  Mods use `author.slug` so they can't clash with the core pack.
- **An id never changes**, even if the name or birth year inside the record is corrected later (the id is a
  label, not data). If a rename is unavoidable: add `old -> new` to `aliases.json` and a row to the rename log
  below, in the same commit.
- **Runtime ids** (slice 2) are `Long`s handed out by one `IdAllocator` per game, saved with the game, never
  reused. Data records carry their `dataId`; generated people, contracts, matches, messages and jobs get only a
  runtime id. No more `currentTimeMillis`, `null` or negative ids.
- **Saves** (slice 3) store data ids for data and runtime ids for game objects, never copies of records, plus
  a `saveVersion`. The `legacyId` / `legacyIds` fields used for the switch are gone (slice 2).

## Runtime numbers: `ids.json` (P2-5)
Each pack has an append-only registry `ids.json`: `range` (the pack's block of numbers, see the bands below), `next`
(the next free number, never lowered), `ids` (kind -> data id -> number) and `retired` (kind -> ids removed for good).
The game uses the number as the record's runtime id, so a save that holds runtime ids keeps pointing at the same
records when the data is corrected.

**Number bands (ID-SPACE, 5 Dec).** A pack's `range` lies inside one band (validate.py, `GameData`, `IdAllocator.bandOf`):

| Band | Numbers | Who |
|---|---|---|
| core | 1-89 999 | `core` only (cut to 49 999 by PACK-AR93, widened back on 5 Dec for the staged people a promotion numbers) |
| country | 90 000-99 999 | `season-1893` (PACK-AR93, Argentina) |
| mod | 100 000-199 999 | third-party mods: `assign_ids.py --mod` gives each the lowest free block of 10 000 (an older mod's 100 000 block still loads) |
| pack | 200 000-899 999 | season and start packs (in the jar or as mod folders, D56), one block of 10 000 each |

Pack blocks taken: 800 000 season-1889-90, **810 000-819 999 reserved for `season-1890-91` (PACK-90)**, 820 000 season-1891-92 (PACK-91),
700 000 season-1892-93, 600 000 season-1893-94, 500 000 season-1898-99, 400 000 season-1905-06, 300 000
season-1919-20, 200 000 season-1925-26 (each `x00 000-x09 999`). The English start packs once declared 100 000 each
and used under 2 000; ID-SPACE cut each range to its first block of 10 000, so no number moved. **Hand-out order** for
a new pack (`validate.free_block`, used by `assign_ids.py` and `build_start_pack.py`): its reserved block if
`RESERVED_BLOCKS` names it, else the highest slab of 100 000 first (800 000, 700 000, ... 200 000) and the lowest free
block of 10 000 inside it, skipping blocks reserved for other packs; so PACK-91 got 820 000 and the next pack gets 830 000. That
leaves 61 free pack blocks. Reserve a block for a planned pack by adding it to `RESERVED_BLOCKS` in validate.py and to
the list above. A pack that would outgrow 10 000 numbers needs a new rule (a second block is not supported).
- **Checks:** a range crossing a band edge, a non-core pack in the core band, a shipped pack in the mod band or a pack
  in another pack's reserved block is an error; `tools/data/test_id_space.py` diffs every number against the
  ids.json of the pre-ID-SPACE tree, `origin/develop` and `HEAD` (a number never changes or vanishes).
- **Adding a record:** run `python tools/data/assign_ids.py` (gives it the next free number, touches nothing else).
- **Removing a record:** leave its entry and add its id to `retired`; the number is never handed out again.
- **Renaming:** only the alias (above); the new id inherits the old id's number.
- `validate.py` checks it: every record has a number, numbers unique across kinds and packs, inside the range and
  below `next`; an entry without a record must be retired or an old (aliased) id. `assign_ids.py --check` fails when
  a record has no number. Numbers 900 000-999 999 are for objects built at load (copies, random contracts): the start
  world takes 900 000-949 999, the later clubs (founding-day entrants, their grounds and men) 950 000+ so a new
  start-world record never shifts them (PARITY-IDS); 1 000 000+ for play; inbox letters count on their own from
  1 000 000 000 000 (POL-03), so writing a letter never shifts a match id.

## Quality: confidence and sources
Every person has `confidence`: `unverified` (typed by hand from the cited pages, may have errors; the default),
`placeholder` (filler, e.g. Burnley's 21 players with a made-up 1865 birth year) or `verified` (checked against a
source). Records keep their `sources` (the URLs from the old file headers). The open questions are in
[data/REVIEW_1888-89.md](data/REVIEW_1888-89.md); the biggest one: several 11-player cup rosters are copies of
each other (Sheffield Wednesday / Heeley, Sunderland Albion / Notts Rangers / Walsall, ...) and must be rebuilt.

## Validation (run on every data change)
```
python tools/data/validate.py          # errors block, warnings feed the review
python -m pytest tools/data            # validator tests
```
Errors: invalid JSON, an **unknown field** (catches typos), a missing field, a bad id or date, a duplicate id or
legacy id, a reference that doesn't resolve (after aliases), an alias that points nowhere or shadows a live id,
a file present but not listed in `pack.json` (it would never load) or listed but missing.
Warnings: a person in several squads, a squad under 11, no first name, an age outside 15-45, placeholders.

## Slices
1. **JSON pack, converter, validator, review list** (this). `tools/data/convert_legacy.py` writes the pack from
   `mods/*.txt`; the game still reads the `.txt` files, so nothing changes in play.
2. **Java loader**: `GameData` reads the packs (libGDX `Json`) with the same strict checks, `IdAllocator`,
   `dataId` on the models, editions from `season.json` instead of the lists hard-coded in `ScriptsLoader`, the
   hard-coded `mods/seasons/18/` paths gone, files read as UTF-8. Then the legacy loaders, `mods/**/*.txt`
   (except language bundles) and `convert_legacy.py` are deleted and the JSON is the only copy.
3. **Saves v1** (with P2-5): ids instead of copies, `saveVersion`, numbered slots, folder fixes, a save -> load
   round-trip test and a fixture save kept for future migrations.
4. **Data review** (WORKSTATION lane): work through the review list, rebuild the copied cup rosters from
   sources, mark checked people `verified`.

### How slice 2 is built (notes where the code differs from the plan above)
- `system/data/GameData` reads the packs from the classpath (`gamedata/`) with the rules of `validate.py`; a
  broken record is skipped and reported in a `DataReport` (logged at startup), never a crash. An unresolved
  entry of a *list* of references (a squad player, an edition participant) is dropped from the list instead of
  skipping the whole squad or season. "Present but not listed" is checked only when the folder can be listed
  (not inside the jar); `validate.py` stays the full check.
- Runtime ids: data records get their `ids.json` number (slice 3; the first registry kept the load-order ids of
  slice 2); objects built at load from the data (players' random contracts, the copies below, the IFAB,
  nationality modifiers) get 900 000+, so every data-side id is below 1 000 000. The game's `IdAllocator` lives in `SaveGame` and starts at 1 000 000.
  A `Player` keeps the id of its `Person` (it is the person's football role, not a second object).
- A person listed in several squads of a season (the copied rosters) still plays for each: the first squad gets
  the canonical `Person`, later squads a runtime copy with the same `dataId`; lookups by data id return the
  canonical one. Slice 4 fixes the data.
- League founders and cup entrants come from the editions in `season.json`; code compares professions by data id
  (`Profession.MANAGER`...), never by number.

### How slice 3 (saves v1, P2-5) is built
- `system/save/SaveCodec`: a header (`saveVersion`, game and data versions, packs, `savedAt`, a `summary` for the
  load list), the `game` fields, then one table per kind of game object (authorities, competitions, editions,
  leagues, clubs, persons, players, matches), each object once, sorted by runtime id; anywhere else a game object is
  its runtime id. Countries, continents, professions, occupations and a ground's facts are their data id, re-linked
  on load to the database's objects. A reference that doesn't resolve is reported and left out, never a crash.
- Loading rebuilds the database objects from the data, reads the save, then binds the lookups
  (`DatabaseLoader.getClubById` and the rest) to the game's objects: one object per club, person, competition.
- `SaveMigrations` holds one step per version (1 -> 2: E-01 position + dribbling); a file without `saveVersion` (v0.4) is
  listed as "older version" and not loaded. The first real v1 save is kept in `src/test/resources/saves/`.

## Real results: `seasons/<id>/results.json` (E-00b)
A list of matches, one record each: `edition` (an edition id of that season), `round` (cups: R1, R1r = replay,
R2r2, SF, F...), `date`, `home`, `away`, `homeGoals`, `awayGoals`, `attendance`, `venue` (neutral grounds only),
`source` (the source codes of `docs/data/RESULTS_<season>.md`), `notes`. A walkover has no date and no goals and sets
`walkover` to the club that went through. No ids, so no `ids.json` numbers. Written from the research CSVs by
`python tools/data/results_csv_to_json.py` (`--check` in the tests); `docs/data/check_results_1888-89.py` recomputes
the table from it. **Decision D17: reference data only.** Read by the history screens (`history/`, seasons before the
game's start season) and by calibration tests; never to schedule or decide a match (`ReferenceDataGuardTest`).

## Ratings (RAT-01, D39)
An optional `ratings` object on a squad entry, keyed like `positions`: `{ "<person id>": { "tier": 1-5, "roles": [...],
"source": "..." } }`. Tier and roles set the man's attributes at load from his own seed fork; no entry = the generated
attributes. Method, tier rules and tables: [data/history/RATINGS_1888-89.md](data/history/RATINGS_1888-89.md).
RAT-E4 (D62): an entry scored from evidence carries `"R"` (0-1) and `"confidence"` (0-1) instead of a tier: key
attributes centred on 9 + 10R with the physical/mental age step ([design/RATINGS_FROM_EVIDENCE.md](design/RATINGS_FROM_EVIDENCE.md)
3.3, 3.5); shown as tier 1 + floor(4.999R). A hand `tier` wins over `R` when both are given. One of the two is required.

## Positions and dribbling (E-01)
Two optional objects on a **squad entry** (`seasons/<id>/squads.json`), keyed by a person id of that squad's `players`:
```
"positions": { "john-goodall-1863": { "position": "centre-forward", "source": "players-1888-89" }, ... },
"dribbling": { "jack-southworth-1866": { "value": 18, "source": "<doc / URL that says so>" } }
```
- **Why the squad entry, not the person:** a position is a fact of one season (D15: what changes per season lives in
  the season folder). Players changed lines over a career (Drummond "utility man", Weir "centre-half/forward",
  Hendry a centre-forward at WBA and a defender at Stoke in the same season), and a person in two squads can play
  different roles in each. The person record stays identity only. Dribbling is a skill as of that season too.
- **`position`**, the slots of the 2-3-5 (Java `data/Position`, with a `Line` GOAL/BACK/HALF/FORWARD):
  `goalkeeper`, `full-back`, `half-back`, `right-wing`, `inside-right`, `centre-forward`, `inside-left`, `left-wing`.
  Backs and halves carry no side (the sources rarely give one); the five forward slots do.
- **`source`** of a position: `players-1888-89` = the slot is named in `docs/data/history/PLAYERS_1888-89.md` (its
  bios cite their own pages); `players-1888-89-line` = only the line is named there ("forward", "winger", "inside
  forward", "defender"), the slot inside it was assigned to complete that squad's 2-3-5; `placeholder` = not in the
  doc, assigned in squad order to the slot the squad is shortest of (so every squad can field a 2-3-5). H-04 added
  `wp-season-1888-89` / `wp-season-1888-89-line` (the club's 1888-89 Wikipedia season article), `wp-player` /
  `wp-player-line` (the player's own Wikipedia article) and `fa-cup-final-1889`; their meaning and every URL are in
  `docs/data/history/POSITIONS_1888-89.md`. A new code goes in both `tools/data/validate.py` and `GameData`.
  POS-91: the source may also be the page itself (an http(s) link, from a `proposed/positions_*.json` row), and
  `position` may be `forward` when the source names the line only: the game gives such a man the least-held forward
  slot of his squad (centre, insides, wings; `GameData.squadPositions`). `build_start_pack.py --evidence` carries
  these rows and the RAT-E1 evidence ratings into a season pack.
  1888-89 now: 117 / 47 / 81 / 40 / 41 / 12 / 2 sourced, 208 `placeholder` of 548 squad places (League clubs: 4).
  Replace placeholders as sources are found (keep the source honest).
- **`dribbling`** (D19-7): same 3-23 scale as every attribute. Most players have no source: the game **derives** it
  from his other attributes, `round(0.35 dexterity + 0.25 trickShots + 0.25 acceleration + 0.15 speed)` clamped to
  3-23 (`PlayerAttributeGenerator.deriveDribbling`, integer maths, no dice: the random stream is unchanged). A squad
  value overrides that and must cite its source (1888-89: Southworth "Prince of Dribblers", Archie Hunter "a prince
  of dribblers", both 18).
- Errors: an unknown field, a bad enum, a key that is not a player of the squad, a dribbling value outside 3-23 or
  with an empty source. A squad player without a position is a warning. No new ids (no `ids.json` change).
- **No position in the data** (generated players, a squad player without an entry, an old save): the game assigns
  one without dice (`PositionAssigner`): a squad gap takes the line, then slot, the squad is shortest of; a generated
  player the line his seeded attributes suit best. Dribbling then drifts and ages like every other attribute.
- **Saves v2:** `Player.position` (enum name) and `Player.dribbling`. The v1 -> v2 step in `SaveMigrations` adds
  dribbling (sourced, else derived from the saved attributes) and the position from the club's squad entry.

## Contract bands (G-04): `seasons/<id>/contracts.json`
One record per club **standing**: `league` (a club of a league that season), `other`, `amateur` (only this band lists
`clubs`; 1888-89: the three old boys' clubs). Money in **shillings a week**, as the sources give it (the game keeps
pounds, 20s = GBP 1): `seasonWageMin/Max` (the playing season, Sep-Apr), `summerWageMin/Max` (close season, May-Aug),
`seasonWageMax` / `summerWageMax` may be the word `"none"` (WAGE-NOCAP: no maximum wage at all, e.g. the Football League after 18 Jan 1961): the game then reads the top of the club's own wage band (`recruitment/wages.json`, leading / middling / small) instead,
`amateurExpenses` (an amateur takes no wage); optional `country` (WAGE-NOCAP-SCO, `scotland`): a band with it is read only by the clubs of a league on that country's calendar (the Scottish League: no maximum wage ever, Chester Report 1968 para 185), before the band of the club's standing, which every other club keeps; one band per standing and country; Scottish bands start in 1893 (professionalism legal), earlier seasons have none; shares 0-1: `professionalShare`, `summerPayShare`; squads:
`minimumSquad` (a club signs free agents below it at the 1 May rollover), `squadSize` (the most a committee retains);
`confidence`, `sources`, `notes`. Sourced (docs/data/history/RECRUITMENT_1888-1900.md 4.1-4.5): one-season articles,
20-50s in the season and 20s summer pay for a good 1888 man, amateurs unpaid. Everything else is `placeholder`
(D30 A3). A later season without the file uses the latest earlier season's bands. No ids. Errors: share outside 0-1,
negative money, min above max, `minimumSquad` under 11, two bands of one standing, `clubs` outside `amateur`.
Saves: the new `PlayerContract` fields (`season`, `summerWage`, `weeklyExpenses`, retained-list marks) and
`SaveGame.freeAgents` are optional; an older save derives the season from the start, the end on 30 April, no summer
pay (no `saveVersion` bump).
## Club economy (G-12a): `seasons/<id>/economy.json`
One record per club **standing** (the contract band's: `league`, `other`, `amateur`). `startingBalance` (pounds, a
new game; a squad's own `balance` wins), admission in pence `leagueAdmissionPence`, `cupAdmissionPence`,
`friendlyAdmissionPence` (charged by the club selling the gate); shares 0-1: `friendlyCrowd` (a friendly's daily
sale against a League match's; `friendlyCrowdMax`, an int, the most it draws, 0 = the ground), `overheads` (of the base staff, ground upkeep, kit, office and sundry costs; rent is
the ground's), `friendlyChance` (an AI club with a free Saturday Sep-Apr seeks a friendly); `subscriptions` (members,
pounds a year, booked weekly with the week's expenses as income); `confidence`, `sources`, `notes`. Sourced: League
admission 4d (Burnley 1888-89; Bolton 3d/6d); the rest is `placeholder` (D30). A later season without the file uses
the latest earlier one. No ids. Errors: negative money or admission, a share outside 0-1, two records of one standing.
Optional (G-13, visitors of a friendly, estimates): `friendlyGuarantee` (shillings, 60/20/10 by the visitors' standing) and `friendlyGateShare` (0-1, 0.5): the home club pays the visitors the larger of the two.
Saves: `ClubExpenses.subscriptions` is optional (no `saveVersion` bump).
## History facts and texts (H-05, D30)
Approved shape of `docs/design/HISTORY_DATA_PROPOSAL.md`; the research is in `docs/data/history/`. Nothing here is
used by gameplay yet; `GameData` only loads and exposes it (`nicknames`, `nameHistory`, `squadFanTiers`,
`historyText`, `DataRecord.refs("rivals")`).
- **`clubs.json`** (all optional): `origin` (`church cricket works school old-boys rugby merger other`), `nicknames`
  (`{name, from?, to?, period?, sources}`; `period: true` = sourced as used at the time, else a later name; the game
  shows only period names in-season), `rivals` (club ids; symmetric by convention, one-sided = warning),
  `nameHistory` (`{name, from, to?, sources}`).
- **`people.json`**: `nicknames` (same shape), `knownAs` (display name where it differs).
- **`seasons/<id>/squads.json`**: `fanTiers` `{person-id: 0-5}`, the club's fans' tier of a player at the season start;
  keys must be players of the squad; missing = derived default (1 sourced, 0 placeholder). Scale: 0 unknown, 1 squad
  player, 2 local favourite, 3 crowd idol, 4 club hero, 5 legend (`PLAYERS_1888-89.md`).
- **`text/<lang>/history.json`** (listed in `pack.json`, UTF-8; `en` is the fallback): `{"club": {id: {hook, history[],
  seasons{season: text}, sources[]}}, "person": {id: {bio, sources[]}}}`. Keys are data ids (aliases followed); season
  keys must be seasons; `sources` is required and must be http(s) links; another language may only hold keys that exist
  in `en` (orphan = error, missing = warning).
- **Not done:** `kit` (colours and patterns per season squad): its shape is to be agreed with H-03 (era kit) first.
  Saves do not store a runtime fan meter yet.
- Data filled so far: the 12 League clubs of 1888-89 (origin, nicknames, rivals, nameHistory), every tiered player,
  club and season text for all 35 clubs, 178 player bios. Origin, nicknames and rivals of the FA Cup clubs are not done.
## Recruitment and languages (R-02, R-11a)
Pack-level files, each record with a stable id and an `ids.json` number (kinds `rule`, `wage`, `origin`,
`origin-club`, `area`, `language`), except the rate rows. Design: `docs/design/RECRUITMENT_AND_TRIALS.md` §6, §10;
facts: `docs/data/history/RECRUITMENT_1888-1900.md`, `LANGUAGES_LITERACY_1880-1914.md`.
- **`confidence`** of rules, wages, origins, areas and rate rows: `high` / `medium` / `low` (the research grades),
  `estimate` (no direct source; `sources` says what it is anchored on) or `placeholder` (gameplay tuning, D30 A3). Only
  `estimate` and `placeholder` may have an empty `sources`. Money is in **pence** (240 to the pound).
- `recruitment/rules.json`: `rule` (registration, residence, second-registration-consent, registration-wait,
  scottish-professional-ban, retain-and-transfer, max-wage), `from` / `until` (`until` = first day no longer in force),
  `body`, `appliesTo`, and the value the kind needs (`miles` + `years`, `days`, `pence`).
- `recruitment/wages.json`: `type` `example` (one man's sourced terms: `weeklyPence`, `summerWeeklyPence`, `club`,
  `person`) or `band` (`minWeeklyPence`..`maxWeeklyPence` for a `standing` leading / middling / small / any).
- `recruitment/origins.json` (D28 Q12): backstories with `occupations`, `sourceKinds` (design §3.1), `nudges`
  (attributes, whole numbers -2..2) and `literacyShift` (-1..1). `recruitment/origin_clubs.json`: period works, church
  and Scottish clubs (`kind`, `place`, `area`, optional `club` it became, `origins`).
- `languages.json` (`countries` = where it is the school language), `areas.json` (rate areas of England, Wales,
  Scotland, Ireland; `weight` = share of the country's 1881 people, adding up to 1 per country), `language_rates.json`
  (rows for an `area`, a list of `countries` or nobody = the default row, a `bornFrom`..`bornUntil` band, and some of
  `speaks` / `only` (non-English languages), `signsMen` / `signsWomen`, `parentsBorn` (country shares),
  `readWriteIfSigns` (levels 1-4, adding to 1)). A lookup takes, per field, the area row, else the country row, else
  the default; for one target and field the bands never overlap. `people.json` may give a sourced `birthArea`.
- **Person languages (saves v3):** `languages` = `[{language, speak, understand, readWrite}]` (levels 0-4, home
  language first), `homeLanguage`, `birthArea`, `parentsOrigin` (country id or absent). Generated by
  `LanguageGenerator` on `fork("database").fork("lang:" + dataId)` (generated people: `lang:id:<runtime id>` or the
  people stream), never from football attributes. The v2 -> v3 step in `SaveMigrations` runs the same generator.
- `recruitment/pools.json` (R-03, kind `pool-region`, design §3.2): candidate pool regions with `country`, birth
  `area`, `places`, the game `clubs` at home there (each club in one region), `size` (pool at the close season),
  `monthly` (arrivals a month in season), `sourceKinds`, `originClubs`, `localClubs` (name patterns, `{place}`),
  `foreignBorn` (country -> share of men born there, D28 Q13), `upbringing` (`style`, `tendencies` = small whole
  attribute nudges each taken with `chance`, Q14) and `people` (real men first, Q2: `person`, `from`..`until` season
  start years, `kind`, `playsFor`, optional `position`; never a man of that season's squads, never under 17).
  ARG-POOL, optional: `community` (a country: a man born in the region takes its names and home language, the
  British community of Buenos Aires) and `careerCountries` (the region is built only in a career whose countries
  include one of them; absent = every career, so England careers never see the Argentine regions).
- `professions.json` has `trainer`, `secretary`, `committee-member` (R-09). A person's `judgement` (saves, optional):
  `physical` / `technical` / `mental` / `keeper` (3..23), `bias` (local, pace, size, scots, flair), `network` (pool
  regions). Every club's trainer and AI secretary are in `Club.staff`; the player's club's secretary is the player.
  G-05's `CommitteeMember` has the same optional `judgement`.
- **Candidates (saves, optional fields, saveVersion stays 3):** `SaveGame.candidates` = `[{player, region,
  sourceKind, origin, originClub, playsFor, upbringing, tendencies, arrivedAge, real, season, since, status}]` (the
  player and his person in the usual tables, not in `allPlayers`), `candidatePoolSeason`, `candidateArrivalsMonth`.
  A save without them gets the pools of its day on load.
- **Perception (R-04, saves, optional, saveVersion stays 3):** `SaveGame.knowledge` = `[{observer, player, minutes}]`
  (what the player's club's observers have watched: `p<personId>` or `c:<club>:<name>`), `knowledgeCounted`. The
  per-attribute error is not saved: it is drawn from `fork("perceive:<observer>:<player>:<attribute>")`. A save
  without them counts the club's played matches once (`Perception.ensure`).
- `recruitment/newspapers.json` (R-05, kind `newspaper`): papers that take adverts: `name`, `place`, `region` (the
  pool the replies come from), `founded`, `costPence`, `replies` (expected per advert), `replyMinDays`..`replyMaxDays`.
  `recruitment/agents.json` (kind `agent`, fictional, placeholder): `region`, `feePence` (per man), `names` (men a
  letter), `inflate` (points he talks them up, 0-2).
- **Shortlists (R-05, saves, optional, saveVersion stays 3):** `SaveGame.shortlist` = `[{club, player, source,
  suggestedRole, suggestedBy, detail, status, since, due, letter, feePence}]` (one per club and man; source letter /
  advert / tip / agent / released / own; status due / offered / unpaid / listed / ignored), `adverts` = `[{club,
  newspaper, wanted, placed, costPence, replies}]`, `notRetainedListSeason`; `Person.previousClubId` (the club he last
  left). An advert or an agent's fee is one `ClubExpenses` record of period type `ONE_OFF`.
  TRF-09: an `SaveGame.approaches` entry whose fee crossed moneys keeps `fromCountry`, `toCountry`, `feeCurrency` (the
  buyer's book money), `feeOriginal` (the fee in it), `feeReceivedCurrency` (the seller's) and `feeRate` (seller's units
  per buyer's unit on the day of the move); all absent for a fee in one money (optional, no save step).
- Java: `GameData` checks the same rules; `RecruitmentData` and `LanguageData` (from `DatabaseLoader`) are the
  read-only lookups.

## Governing bodies, schema v2 (GBH-02, D64)

`core/era/bodies.json` records keep their v1 fields (`id`, `name`, `from`, `meets`, `majority`, `members` /
`memberClubs`, `seats`, `confidence`, `sources`, `notes`, `charter`). Every field below is optional; a v1 body loads and
plays exactly as before (`LivingHistoryData.Body`, test `BodySchemaV2Tests`). D42: no new core body rows before 15 Dec.

    "kind": "national", "country": "wales", "authority": "fa-wales",
    "parents":  [ { "id": "ifab", "from": "1886-06-02", "until": "1900-01-01" } ],
    "members":  [ { "id": "a", "weight": 1, "from": "1881-01-01", "until": "1890-01-01" } ],
    "powers":   [ { "power": "laws", "from": "1886-06-02", "until": "1892-01-01", "note": "..." } ],
    "offices":  [ { "id": "president", "seats": 1 } ],
    "dissolved": "1905-01-01",
    "founding": { "anchor": "1880-01-01", "by": "clubs", "pressure": null },
    "majority": { "default": 0.5, "laws": 0.667 }

- `kind`: international, national, league, county, regional or federation. `country` and `authority` are ids;
  `authority` must be in `authorities.json`.
- Dated rows (`parents`, `members`, `powers`): `from` and `until` optional, `until` after `from`; `Body.parentOn`,
  `membersOn`, `powersOn(date)` read them. `parents[].id` must be a body, not founded after the link starts.
- `powers[].power`: laws, eligibility, wages-transfers, competition, internationals, discipline or grounds.
- `dissolved`: a date after `from`; `Body.alive(date)`. `founding.anchor` is within a day of `from`.
- `majority`: a share (0.5, 1] or `{default, <power>: share}`; `Body.majority(power)`.
- A body with no `meets` sits nowhere yet. Unknown fields are rejected. `validate.py` (`check_bodies`, `check_body_v2`,
  `check_body_links`) and the loader apply the same rules; pytest `test_body_*` in `tools/data/test_data.py`.

## Grounds through time (GRD-01, D61 F4)

HON-a: a ground record may list `"estimates": ["capacity", "value", "landValue", "annualRent"]`, the figures that are game
estimates; the ground card shows a quiet "estimated" beside them ("Show estimate marks"). A capacity step with a
`placeholder` confidence and a record gate of that confidence read the same.

A `grounds.json` record may carry its history; every field below is optional and a record without them loads and plays
exactly as before. D42: no historical values go into `gamedata/core` before 16 Dec (research goes to staging first).

    "capacityHistory": [ { "from": 1890, "capacity": 15000, "confidence": "estimate", "sources": [...] }, ... ],
    "works":           [ { "date": "1892-05", "kind": "stand", "name": "Town End", "places": 4000,
                           "confidence": "...", "sources": [...] }, ... ],
    "recordGate":      { "date": "1888-10-06", "attendance": 14000, "confidence": "...", "sources": [...] },
    "closed":          { "date": "1920-05-01", "successor": "<ground id>", "confidence": "...", "sources": [...] },
    "floodlights":     { "date": "1957-10-01", "confidence": "...", "sources": [...] }

- `floodlights` (FU-FLOODLIT): the day the ground's lights were switched on. At the start of a game (and when a club
  arrives with a later pack) a ground whose date is on or before the day has `GroundWorks.FLOODLIGHTS` already built
  (`Floodlights.fitFromData`, AI and player alike), but only where the country's era rule allows lights that day
  (`league.floodlitMatches`; Argentina from the placeholder event `afa-1950-floodlit-matches`). The generated 1965
  Argentine grounds carry a placeholder date of 1960-01-01 where their notes say "floodlights yes".
- `capacityHistory`: from the season starting in `from` (a start year) the ground holds `capacity`. The game reads the
  latest entry on or before the save's start season; with no entry that early, or no history, the record's single
  `capacity` (`GroundHistory.capacityFor`, called by `DatabaseLoader` where it builds a ground, so gates, attendance,
  GatePrice and the pitch size all see that season's figure). Entries in strictly rising `from` order, `capacity` > 0.
- `works`: a stand built or enlarged (`date` is `yyyy`, `yyyy-mm` or `yyyy-mm-dd`; `kind`, `name`, `places` are
  free reference facts). Dates in order and not before `opened`.
- `recordGate`: the largest crowd (a crowd, not a capacity), `attendance` > 0, not before `opened`.
- `closed`: the ground closed or the club moved out on `date`; `successor` is the id of the ground that took over
  (must exist, not itself; omit when the club folded or none is known). Not before the works and the record gate.
- Every entry needs `sources` (links) or `"confidence": "placeholder"` (D30); `confidence` is required and uses the
  data confidence scale (`high`, `medium`, `low`, `estimate`, `placeholder`).
- Checked by `tools/data/validate.py` and `GameData` alike (specs `ground_capacity`, `ground_work`, `ground_record`,
  `ground_closed`, `ground_floodlights`; rules `check_ground_fact`, `check_ground_history`).

## Places (PLACE-01, D61 F7)

A pack may ship `places.json`: towns, cities, villages and districts with their population by year. Kind `place`, runtime
numbers in `ids.json` as for any kind. No core pack has the file before the promotion of 16 Dec (D42: staging holds the
researched figures, `docs/data/staging/places.json`; its single `population` object becomes one entry of the list
below when it is promoted). Nothing in gameplay reads the data yet beyond the club link.

    { "id": "preston", "name": "Preston", "kind": "town", "area": "lancashire", "country": "england",
      "aliases": ["Preston, Lancashire"], "lat": 53.759, "lon": -2.699,
      "population": [ { "year": 1881, "population": 96500, "confidence": "high", "sources": [...] }, ... ],
      "confidence": "high", "sources": [...], "notes": "..." }

- `kind`: `city`, `town`, `village` or `district` (a part of a larger town, e.g. Bootle in Liverpool's area).
  `country` is a country id (required); `area` an `areas.json` id (the county or rate area, optional); `aliases` other
  spellings; `lat` / `lon` optional (within +-90 / +-180).
- `population`: optional list, `year` strictly rising, `population` > 0, `confidence` (data scale) and `sources`.
  `Place.populationFor(year)` gives the latest figure on or before that year, and nothing for an earlier year or a
  place with no list (callers cope; no figure is interpolated).
- Every place and every population entry needs `sources` or `"confidence": "placeholder"` (D30). Unknown fields are
  errors. Checked by `tools/data/validate.py` and `GameData` alike (specs `place`, `place_population`; rules
  `check_place`).
- A club may carry `"place": "<place id>"` (optional, must resolve): `Club.getPlace()`; `DatabaseLoader.getPlaceByDataId`.
## Season calendar and neutral grounds (P2-14, D30 A9)
Two optional blocks in `seasons/<id>/season.json`; the rules the generated schedule follows (D17: never the real
fixture list). A season without them keeps the latest earlier season's, one year on; no data at all = the code
defaults in `CalendarRules.DEFAULTS` (the 1888-89 rules).
```
"calendar": {
  "league": { "opens": {"onOrAfter": "09-08", "weekday": "saturday", "confidence": "unverified", "source": url},
              "closes": {"onOrBefore": "04-20", ...}, "midweek": "wednesday", "noMatchOn": ["12-25"], "sources": [...] },
  "cups": [ { "competition": "fa-cup", "opens": {...10-01 saturday...}, "firstDraw": {...01-01 monday, placeholder...},
              "laterDraws": "open-draw", "drawDaysAfterRound": 2, "final": {"onOrBefore": "03-31", ...},
              "properFrom": "02-01", "daysBetweenRounds": 14, "earlyRoundsOn": "wednesday", "maxEarlyRounds": 8,
              "sources": [...] } ] }
editions[fa-cup-1888-89].neutralVenues: { "rounds": [ {"round": "semi-final", "grounds": [...], "confidence": ...},
              {"round": "final", "grounds": ["kennington-oval"], ...} ], "gate": "association", "gateConfidence": ...,
              "sources": [...] }
```
- A **date rule** is a month-day (`MM-DD`) and a weekday: the first such weekday on or after it (`onOrAfter`) or the
  last on or before it (`onOrBefore`), exactly one; July-December fall in the season's first year, January-June in
  the next. Each rule has its own `confidence` (and `source`), so a placeholder day is marked where it is.
- **Cup:** `opens` = the edition starts and its creation script runs (1888-89: 6 Oct, the first qualifying round);
  `firstDraw` = the first round is drawn on or after it (7 Jan 1889, placeholder); `laterDraws` `open-draw` = each
  later round is drawn once the round before is decided, `drawDaysAfterRound` days after its date at the earliest
  (`bracket` = paired by the first draw); round dates as P2-11 (fortnightly Saturdays back from `final`, from
  `properFrom`; extra rounds on `earlyRoundsOn`).
- **ARG65-06 (optional):** league `breakFrom`/`breakTo` (month-days, inclusive): a winter break on which the league plays no day.
- **START65-10 (optional):** league `extraDays` (month-days every division plays on, whatever the weekly rhythm:
  holiday and Easter fixtures, a midweek opening; the other match days spread over the rest) and cup `roundDays`
  (the proper rounds' own month-days, earliest first, instead of fortnightly Saturdays back from `final`).
- **START65-11 (optional):** cup `groupDays` (a groups stage's match days), `legPairs` (first leg, second leg, first
  leg, second leg...: the days of the two-legged rounds' second legs). A `roundDays` date that is not a Saturday is a
  midweek round: the League keeps only that day free, its replay goes to the next free midweek, and a tie whose club
  has a League fixture that day moves to the next free midweek (`CupClashes`; the League fixture never moves).
  **LC65-SF:** `tieDays` = extra first-leg days of a round's ties (a day that is not a `roundDays` entry belongs to the latest round
  day before it; the round's ties take [round day, extra days...] in bracket order), with its own `legPairs` pair.
- **Neutral grounds:** the cup rounds (`final`, `semi-final`, `quarter-final`, counted back from the final) played
  at a neutral ground, with the candidate grounds; the game draws one per tie when its clubs are known
  (`fork("venue:<match>")`), never a club's own nor one another tie uses that day; a replay stays there. `gate`:
  `association` (the FA keeps it: 1888-89), `shared` (equal halves), `home` (the club drawn at home). The match
  stores the ground id as `Match.venue` (saved; empty = the home club's ground).
- **Other countries (MC-03):** `season.json` may add `countryCalendars`: a list of `calendar` blocks, each with
  `country` (id); a country with none follows `calendar`. Extra fields: `inverted` (calendar-year season, every month
  in the start year, label `1891` not `1891-92`), `seasonTurns` (MM-DD, month a date starts the next season, default
  04; January when inverted), `rollover` (MM-DD, the world rollover day, default 05-01; next calendar year when
  inverted), `league.founding` (MM-DD, the league's founding day when its authority is not founded that year,
  default 04-17). `SeasonCalendar.forSeason(year, country)`, `startYearOf(date, country)`, `label()`, `rolloverDay()`.
- Errors (both validators): an unknown field or weekday, a bad month-day, a rule with no or two anchors, two
  calendars for one cup, a round listed twice, a round with no ground, an unknown ground or competition.

## Injuries (G-02, D19-3)
`injuries.json` (pack level, kind `injury`, one record per kind): `kind` `knock` (plays on) / `passenger` (stays on,
worth `strengthWhileHurt` of a fit man; no substitutes in 1888) / `carried-off` (leaves, the side plays short; comes
back on as a passenger with `returnChance`), `chancePerMatch` (per man per match, 0..1), `minDays`..`maxDays` (days
out after the match; 0 = fit for the next one), `confidence` + `sources` as above (all `estimate` now: no injury
rates for the era were found). Both validators: each kind once, 0 <= minDays <= maxDays, chances 0..1. A kind left
out keeps the code default (`InjuryRules`). Saves: `Player.injury` (kind, since, until, daysOut, matchId) and
`Match.home/awayInjuries` (person, kind, minute, returned minute, days out) are optional fields (no saveVersion bump).

`health/influenza.json` (FLU-01, spec `influenza_wave`, no runtime ids): one record per influenza wave, `arrivals`
(`region` = a pool region id of `recruitment/pools.json`, `date` = the day it reaches it), `weeks` it stays, `share`
of a squad laid low over it (0..1), `minDays`..`maxDays` abed. All `placeholder` (D30) with sources for the waves'
existence and spread. A man struck gets `Player.injury` of kind `influenza` (no match roll, not in `injuries.json`).

`health/tuning.json` (VH-2a, spec `vice_tuning`, no runtime ids): one record per tuning number of the vice, illness
and treatment systems: `group` (`drink-habits`, `drink-rumours`, `influenza`, `constitution`, `temperament`,
`treatments`), `key`, `value`, and an era `from`..`to` (season start years: 1888 = 1888-89; no `to` = from then on).
`id` = `<group>-<key>-<from>`, stable. All `placeholder` (D30, gameplay tuning; any historical claim goes to the
staging pack first, D42). The code keeps its own defaults (`codeDefaults()`) and uses them when no entry covers the
season; a test pins the shipped values to those defaults. Validators: known group, id form, eras without overlap or
gap from 1888 to 1891 (`VicesTuning`, `validate.py` `check_vice_tuning`).

`health/treatments.json` (FIX-TREAT65, spec `treatment_option`, no runtime ids): the treatments of an injury letter by date:
`option` (`REST`, `DOCTOR`, `PLAY`, `CORTISONE`, `OPERATION`; the saved choice names, never renamed), `from`..`to` (dates,
no `to` = from then on), the words (`nameKey`, `whyKey`, `doneKey`, `doneWrongKey`, `whyRestKey`), optional numbers
(`daysShare`, `wrongChance`, `wrongShare`, `feeKnock|Passenger|CarriedOff` in pence, `riskKnock|...`; absent = the tuned
code default) and the injury filter (`kinds`, `kneeOnly`, `minBaseDays`). `Treatments.options(treatment)` is the filtered
list the letter, the committee and the AI clubs use. All `placeholder` (D30). Validator: `check_treatment_options`.

`training/tuning.json` (TR-1, spec `training_tuning`, no runtime ids): the same shape as `health/tuning.json` for the
numbers of training: `group` (`venues`, `arrivals`, `methods`, `regime`, `fatigue`, `session-lead`, `profiles`), `key`,
`value`, an optional `text` (a district id, where the value is only a marker), era `from`..`to`, `id` =
`<group>-<key>-<from>`. All `placeholder` (D30). `TrainingTuning` loads it; the code keeps its constants as defaults
and uses them when no entry covers the season; a test pins the shipped values to those defaults. Validator:
`check_training_tuning` (the same id, era and 1888-91 coverage rules as the vice tuning).

`internationals/home_championship.json` (CALL-UP, D44, spec `international_match`, no runtime ids): one record per
Home Championship match 1888-89 to 1891-92: `date`, `home`/`away` (country ids), `venue`, `competition`. All
`placeholder`: copied from the staged R-11 records until the staging is promoted (after 15 Dec); no result is kept
(D17). Saves: `Player.callUpDate`, `callUpMatch`, `callUpActive` are optional fields (no saveVersion bump).

NAT-01 (NATIONAL_SIDES §6, no runtime ids; data only, `NationalData.of(data)` loads them, NAT-02/03 read them): the
`international_match` spec gains optional `kickOff`, `stage`, `group`, `assemble`/`release` (days), `neutral`, `score`
(history only, D17); a record without them is the one-day call-up of today. Three new files, all `placeholder` (D30)
with the design and a Wikipedia page as sources until B-NAT-1 sources them: `internationals/competitions.json`
(`international_competition`: `kind` round-robin/tournament/knockout, `from`/`until` years, `sides`, `groups`,
`pointsForWin`, `tieBreaks`), `internationals/selection.json` (`national_selection`: `country`, dated `from`/`until`
with no overlap per country, `mode` committee/committee-manager/manager/technical-commission, optional `person`,
`clubMustRelease`, `leagueStops`, `picksAbroad`) and `internationals/sides.json` (`national_side`: one per `country`,
`tier` 1-4, `strength` 0-1, `colours`, `homeGrounds`, `standingSquad` person ids for T4). Validator: `check_international_competitions`,
`check_national_selection`, `check_national_sides`; tests `NationalDataTests`, `tools/data/test_internationals.py`.

NAT-02 (NATIONAL_SIDES 2, schema only, no shipped rows yet, no behaviour): `international_competition` gains `body` (authorities.json id)
and dated `format` / `entry` blocks (`from`/`until`, oldest first, no overlap; `entry.slots` = `{body, count, teams?}`); new pack
files `internationals/editions.json` (`tournament_edition`: a sourced draw in `finals`, or `qualifying` slots + `seeded`/`seed`),
`windows.json` (`national_window`: `body`, dated, `kind` friendly/tour/qualifier/finals, `months` or `dates`, `assembleDays`,
`releaseDays`, `maxMatches`, optional travel rule `gapNearDays`/`gapFarDays`/`freezeDays`: days between an AI side's legs, same or other confederation, and the days before a tournament it plays in which it may not travel) and `posts.json` (`national_posts`: `body`, dated, `posts[]` role/count/appointedBy/contractMonths,
`budget{currency, perYear, covers, travelNear?, travelFar?}` (NAT-17: the yearly ledger on `NationalSideState` books wages, away trips and the selection row's `matchFee`; a hard cap refuses hires and trips once spent), `dualRole`, `friendlyRule`). `national_selection` gains optional `leagueStopKinds`, `perClub`,
`squads[]`, `quota`, `eligibility`, `playerMayRefuse`, `matchFee` + `matchFeeCurrency`, `amateurOnly`. `NationalData` reads all of
them; validators `check_tournament_editions`, `check_national_windows`, `check_national_posts`, `check_national_refs`; tests
`NationalSchemaTests`, `tools/data/test_national_schema.py`.

H-14d (D80): a tournament is data. Any `internationals/tournament_*.json` (listed in `pack.json`) holds `tournament_fixture`
records (`competition` = the id in `competitions.json`; group matches name `home`/`away`, knockouts `homeSlot`/`awaySlot`
such as `1:A`, `W:sf1`); `Tournament` plays every competition that has fixtures and `TournamentCallUps` calls men up.
The competition record carries optional `nameHistory` (`{from, until?, name, sources}`: the period name shows by date, `name`
is the fallback), `noticeDays`, `squad`, `players`, `quota` (goal, back, half, forward), `gain` (winners, finalists,
semi-finalists, quarter-finalists, others) and `finalReplay`; a missing field takes the placeholder default.

## Training (G-09)
`training/` (pack level; ids 1036-1061), from RECRUITMENT_1888-1900.md 6.3/6.6; numbers `estimate`/`placeholder`:
`activities.json` (`training-activity`: `group` physical/technical/rest, trained `attributes` of that group,
`condition` per session, `injury` per man per session), `intensities.json` (`training-intensity`: `trainedShare`, `up`,
`down`, `condition` and `injury` multipliers), `plans.json` (`training-plan`: era default week `monday`..`saturday`
activity refs, `intensity`, `cupWeek`, `from`/`until` years), `weeks.json` (`training-week`: a week away before a cup
tie, sourced `example`, `days` 1-7, `activities`, `intensity`, `costPence`, `condition` boost, `injury`),
`templates.json` (`training-template`, TR-2t: era-week/cup-week/recovery/pre-season, `monday`..`saturday`, `intensity`,
optional `aiFromMonth`/`aiUntilMonth`; ids 1073-1076), `rules.json` (`training-rule`: `id` + `value`: condition start/decay/match/pivot/result weight, trainer scale, recovery
cut, training-injury days, week window, AI chance/balance, history weeks). Code defaults in `TrainingRules` equal the
shipped files. Saves: `Club.training` (`ClubTraining`: days, intensity, chosen, weeks, current, reports) and
`Player.condition` are optional fields (saveVersion stays 3).

## Committee night (D36-8a)

`committee/rules.json` (pack level, `committee-rule`: `id`, `value`, `confidence`; ids 1077-1082), all `placeholder`: `confidence-threshold`, `rate-base`, `rate-per-point`, `rate-max`, `new-post-days`, `min-gain` (read by `CommitteeNight`).
`morale/rules.json` (pack level, `spirits-rule`: `id`, `value`, `confidence`; ids 1084-1096), all `placeholder`: `level`, `min`, `max`, `drift`, `picked`, `left-out`, `win`, `loss`, `wage-short`, `wage-met`, `fine`, `long-injury-days`, `long-injury` (read by `Spirits`, MOR-01a). Save: `Player.spirits` (optional, absent reads as level).

`discipline/rules.json` (pack level, `discipline-rule`: `id`, `value`, `confidence`; ids 1097-1111), all `placeholder`: the rate (`man-week-rate`, `low-spirits-weight`, `first-month-days`), the answer (`reply-days`, `low-spirits-below`, `lenient`, `accept-gain`, `out-spirits`), the fine band (`fine-min`, `fine-max`, `fine-step`, `repeat-days`) and the offence-kind weights (`kind-absence`, `kind-late-train`, `kind-drink`; kinds sourced in kind). Read by `DisciplineCases` (DIS-01). Save: `SaveGame.disciplineCases`, `Player.suspendedUntil`, `Match.homeOutIds/awayOutIds` (all optional).

`finances/rules.json` (pack level, `finance-rule`: `id`, `value`, `confidence`; ids 1168-1190), all `placeholder` (CAL-01e, the 1888 constants `ExpenseCalculator` had): ground-value shares a year (`ground-upkeep-share` 0.05, `pitch-upkeep-share` 0.02), fallbacks (`default-ground-value`, `default-ground-capacity`), weekly pounds as min/max draw bands (`kit-*` per man, `trainer-*`, `groundsman-*`, `admin-*`, `medical-*`, `insurance-*`, `training-*`, `entertainment-*`), `capacity-per-groundsman`, `secretary-wage` (1.50) and `close-season-admin` (0.5). Read by `FinanceRules` (code defaults equal the shipped values). ECO-08: money figures carry `baseYear` and `currency` (absent = 1888, `gbp`); `Inflation.costFactor` carries a figure to the game date by the `price_index` ratio from its base year (Off: frozen at the career start). Admission takes no price factor.

`contracts/advice.json` (pack level, `advice-rule`: `id`, `value`, `confidence`; ids 1112-1150), all `placeholder`: the retained-list advice (RET-02b). Trainer thresholds (`form-*`, `*-share`, `age-*`, `condition-poor-below`, `long-injury-days`, `spirits-low-below`) and weights (`w-<reason>`), his verdict cuts (`trainer-keep-from`, `trainer-cheap-from`, `cheap-wage-share`); committee thresholds (`wage-low-upto`, `wage-high-from`, `crowd-*-tier`) and weights that only order its reasons (its verdict is `CommitteeView`, the 1 May rule). Read by `engine/contracts/RetainedAdvice`.

`officials/officials.json` (classpath, outside the packs: `gamedata/core` is frozen; REF-01): the placeholder pool of match officials, `referees` (`id`, `name`, `town`, `strictness`, `eye`) and `umpires` (`id`, `name`, `strictness`, `eye`), invented names, traits 0-100 `placeholder` (D30). Read by `engine/officials/OfficialsPool`; nothing is saved (a fixture's officials are a pure function of it).

## Match officials (REF-02, D68)
Real referees, umpires and linesmen as the papers printed them, history only (D17); a played match still draws its
officials from the invented REF-01 pool. Two kinds in the core pack, read by `history/OfficialsHistory`, shown on the
History screen ("Officials of the season") and on the page of a man who is also a person.
- `match_official` (`officials.json`; kind `match-official`): `id` (`official-<slug>`), `printedName`, `place`, `person`
  (a `people.json` id, only where evidence ties the man: Marindin, Clegg, C. J. Hughes), `personCandidate` + `candidateNote`
  (a hint, never followed), `sameSurnamePrinted` (ids deliberately not merged), `confidence`, `sources` (non-empty).
- `official_season` (`official_seasons.json`; kind `official-season`): `id` (`<official>--<season>--<role>`), `official`,
  `season` (`1888-89`), `role` (`referee` | `umpire` | `linesman`), `association`, `place`, `matches` (`date`, `competition`
  `football-league` | `fa-cup` | null, `home`/`away` club ids (plain text: a club may live in a later pack, so `OfficialsHistoryTest` checks they resolve in the whole world), `homePrinted`/`awayPrinted`, `eventId`, notes, `flags`,
  `printedRole`, `source`), `confidence`, `sources`. Match dates fall inside the season (error); `umpire` only before and
  `linesman` only from the `ifab-1891-referee-linesmen` effective day (warning, read from era/events.json).
  Every count is a floor: the source transcribes Everton's matches and the FA Cup finals only.

## World bodies and memberships (W65-03, D73)
FIFA (1904) and the confederations (`conmebol`, `afc`, `uefa`, `caf`, `concacaf`, `ofc`) are `authorities.json`
records (level 1, sourced founding day). A country row may carry `memberships`: `{body, from, until?, confidence?,
sources, notes?}`, one per spell (the British associations: three FIFA spells). `body` is an authorities.json id; a
spell never starts before the body's founding day, spells in one body run oldest first without overlap (a partial
`until` covers its year or month), and they lie inside the country's own `from`/`until`. Lookup:
`engine/era/Bodies.memberOn(country, body, day)`; nothing in gameplay reads it yet (CONT-xx will).

W65-04: `era/bodies.json` holds FIFA (`kind: world`), CONMEBOL, UEFA and CONCACAF (`kind: confederation`) and the
associations of T1/T2 plus the Irish, Welsh, CONMEBOL and Mexican ones (`kind: national`). An association's
FIFA/confederation `parents` are its country's `memberships` as full dates (`until` exclusive), clipped to the body's
life (FFF from 1919, `dfb` 1900-1940, `dfb-1950` for West Germany); the world body's `members` mirror them seat for
seat (`tools/data/test_world_bodies.py`). Powers sit on T2 bodies only; none meets. A body may carry `nameHistory`
(`{from, until?, name}`, the country rule): the `aafl` is today's AFA (`LivingHistoryData.nameOn`).

## Competitions v2: pyramids, format blocks, qualification (C2-01, D73)
Schema ([COMPETITIONS_V2.md](design/COMPETITIONS_V2.md) §2); nothing in the game reads it yet. C2-03 ships England
1888-1939 as the code plays it: pyramid `england-fl` (levels, test matches 1892-93..1897-98, automatic from 1898-99,
Third Division moves, re-election exits), the FA Cup's 1888 `format`/`stages` and its exemption edges, `table` blocks
on the League divisions; `football-league-second` moved into core (number kept via `moved`). Specs and rules are the same in `validate.py` and `GameData` (`CompetitionsV2Checks`). A season key
(`from`/`until`) is `1888-89`, `1899-1900` or `1891` (calendar year); `until` is never before `from`.
- `pyramid` (`pyramids.json`; kind `pyramid`): `id`, `name`, `body` (an authorities.json id: one pyramid per body,
  D73 Q1), `country`, `levels` (`from`, `until`, `level` 1 = top, `divisions` = competition ids; several = regional
  groups), `links` (`from`, `until`, `upper`, `lower`, `up`/`down`/`exit` = ordered move lists, `eraKey`), `feeders`
  (names), `belowLevel` (optional int: a regional pyramid ranks below this national level, default its country's pyramid depth; ARG67-04b), `sources`, `confidence`. A link's levels must be in `levels`; `up`/`down` need `upper`. A move has `kind`
  (`auto` count|perGroup, `testMatches` pairs, `playoff` places, `promocion` upperPlaces+lowerPlaces, `round`
  groupSize+count, `reElection` count+body, `election` body, `averages` seasons, `assign` by, `closed`, `expand`
  targetSize) plus `pairing`, `legs`, `venue`, `tie`, `format`, `qualify`, `minSeasons`, `chairs`, `fillFrom`, `eraKey`.
- Competition records (D73 Q2) gain three lists of dated blocks: `format` (`entry` {`optIn`, `pyramid`, `levels`,
  `qualifyingRounds`, `properClubs`, `exempt` [{`who` holder|level|previous-run|data, `round`, `level`, `count`}]},
  `qualificationDay` MM-DD, `venue`, `finalGround`), `table` (`points` [win, draw, loss], `order` starting with
  `POINTS`, `tableTie` {title|promotion|relegation: ORDER|PLAYOFF_NEUTRAL|PLAYOFF_TWO_LEGS}, `deductions`, `eraKey`) and
  `stages` (`kind` knockout|groups|table|bracket, `rounds` = a round or range of `Q1..`, `1..`, `QF`, `SF`, `F` such as `1-SF`,
  `legs` 1|2, `draw`, `tie` = ordered list of EXTRA_TIME, AWAY_GOALS, AGGREGATE (two legs only), REPLAY:SWAP|SAME|NEUTRAL
  (`*` = until decided), PLAYOFF_NEUTRAL, COIN_TOSS, LOTS, PENALTIES, UPPER_STAYS, SHARED, CORNERS; groups need
  `groupSize` + `qualify`; ARG67-28: `bracket` = a staged knockout whose clubs join at the stage their `K<n>` INVITATION
  edge names, `draws` one line per stage of `W<i>`/`E<i>` tokens read in pairs, `winners` history's for an unplayed
  world). Every block may carry `sources`, `confidence`, `notes`.
- `qualification` (`qualification.json`, no id): `to` (competition), `from`, `until`, `qualificationDay`, `edges`
  (`source` LEAGUE_PLACE with exactly one of `competition`/`pyramid`+`level`/`topFlights` and `places`; CUP_WINNER and
  CUP_RUNNER_UP_IF_DOUBLE with `competition`; HOLDER; INVITATION `clubs`; NOMINEE; PYRAMID `pyramid`; STAGE `stage`),
  `constraints` (oneClubPerCity, notAlreadyIn), `excludeIfIn`, `perAssociation`, `fallback` (NEXT_PLACE, RUNNER_UP,
  NONE), `sources`, `confidence`. C2-13 (read by `engine/cup/Qualification`): record `count` (most clubs the edges
  name; a pack format's exempt count wins) and `closed` (only the named clubs enter: a continental cup); edge `stage`
  `L16`/`QF`/`SF`/`F`, `fill` (a table edge walks down to the cap), `round` (the round its clubs enter), `fallback` and
  `qualificationDay` of its own. Edges in order, one entry per club; a taken club passes its place on by the fallback.
  ARG67-03 (schema only, ARG67-04 plays it): an `authorities.json` body may carry `kind` (international, national, league,
  county, regional, federation) and a dated `nameHistory` [{from, until?, name}] (oldest first, inside `founded`..`dissolved`);
  a `regional` body has its own pyramid (one pyramid per body, the body's country, levels dated inside its life); a
  `LEAGUE_PLACE` edge may carry `season` (`current` | `previous`: which season of the league feeds the entry).
  ARG67-04 (`engine/season/RegionalLeagues`): a regional division is **full** in a season when its season-pack
  edition lists only clubs with squads (a league of the world, AI matches on the instant result unless its `depth`
  says otherwise), else **names only** (no league, a seeded table of the edition's club names); it runs only where its
  country has a national league in the career. A `countryCalendars` entry may carry `body` (a regional authority id
  of that country): the body's divisions play on that calendar. An older save gains the full divisions on load.

- ER66-04: a `continental/<id>.json` competition may carry `names` (`from` season key, `name`, optional `organiser` body,
  `confidence`, `sources`): the same id under a dated name and organiser (`fairs-cup` is the "UEFA Cup" run by `uefa`
  from 1971-72; read by `ContinentalCompetitions.Competition.at(key)`), and `trophyPlayoffs` (one-off history matches
  outside any edition). A rename keeps the id, so no `aliases.json` row.

## Currencies (ECO-01, D73)
`core/currencies.json`, kind `currency` (read by `engine/finances/Currencies`; the engine still counts in pounds until
ECO-04/05): `id`, `name`, `symbol`, `code`, `minorUnits` (minor units per main unit: 240 for £sd, 100, 1 for whole
lire), `display` (`sd`/`decimal`), `from`, `until`, `redenominations` (`date`, `to`, `ratio` = old units per new unit,
optional `minorUnits`/`display` after it; `to` the money itself with ratio 1 = a display switch, Decimal Day 1971),
`sources`, `confidence`. A country row may carry dated `currencies: [{currency, from, until}]` (in order, no overlap,
only the first open at the start and the last open at the end); `currencyPerPound`/`goldPerPound` stay read for old data.

`core/exchange_rates.json` (ECO-02), spec `exchange_rate`, no runtime ids (read by `engine/finances/FxRates`):
`id`, `currency`, `date` (holds until that money's next record; before its first, the first holds), `pivot` (`gold` =
the gold of a pre-1914 pound, `usd`, `gbp`), exactly one of `perPivot` (money per pivot unit) / `inPivot` (pivot units
per money: US$ 2.80 a pound), `regime` (gold/paper/peg/float/controlled), `market` (official default, free),
`sources`, `confidence`. A record may sit in the money before or after a redenomination (the `Currencies` ratio bridges it).

`core/price_index.json` (ECO-07), spec `price_index`, no runtime ids (read by `engine/finances/PriceIndex`; the
today's-value hover reads the `england` series): `id`, `country`, `currency` (the country's money on that day), `date`,
`index` (price level counted in that money), `sources`, `confidence`. Straight lines between records in fractional
years; the first holds before, the last after; redenominations are rebased by the `Currencies` ratio. A country with no
records uses the `england` level through the dated exchange rate (placeholder stand-in, ECONOMY_1965 Q10 A).

`core/finances/admission.json` (ECO-12, spec `admission_price`, read by `AdmissionTables`): `id`, `country`, `currency`, `date`, `price` (the League's minimum adult admission from that day), optional `monthly`. ADM-REGION, optional scope: `region` (a pool region id of `recruitment/pools.json`, the club's own region in the game's season) and/or `clubs` (club ids), with `date` as from and optional `until`. A club reads the most specific row in force: club list > region > country (a scoped row sets the price for those clubs only; AI clubs the same). Scoped rows are their own series: dates in order within one scope, `clubs` never empty. `sources`, `confidence`.

`core/finances/gate_shares.json` (ECO-12, GATE65-01), spec `gate_share`, no runtime ids (read by `engine/finances/AdmissionTables`): `id`, `country`, `date`, `visitorsShare` (the visitors' share of a League gate after the levy) and `levy` (share of the gross gate to the league's pool), both 0-0.5; optional `cupVisitorsShare` and `cupLevy`, also 0-0.5: the same two for a cup tie at a home ground (`cupLevy` = the competition's expenses, no club books it; the visitors take `cupVisitorsShare` of the rest). Without them a country has no cup rule and the home club keeps a cup gate. `sources`, `confidence`; all `placeholder` until researched (D30).

## Staff anchors (STAFF-ANCHOR)
`<pack>/staff/anchors.json`, spec `staff_anchor`, no runtime ids (read by `engine/jobs/StaffAnchors`, hooked in `Registrations.daily`
beside the TRF-16 `transfer_anchor`s; Historical careers only, Living and Sandbox ignore it): a dated real change in a club's staff
post. `club`, `outgoing` (optional) and `incoming` are data ids (a man or club absent from the save leaves the anchor skipped),
`role` a profession id (`secretary` is the manager's top post, `trainer`), `incomingName` the name as printed. On the day an AI
club's outgoing man leaves and the incoming man takes the post (a vacant or runtime-generated post is filled too); at the
player's own top post nothing happens, at another post of his club he gets a letter, never forced.

## Transfer markets (TRF-02, D73)
`core/transfers/markets.json`, spec `transfer_market` (read by `engine/recruitment/TransferMarkets`): one row per
country and `from` day, holding until the country's next row; a country without a row (or a day before its first)
trades under `england`'s, which must exist. Fields: `system` (`FREE`/`RETAIN_1893`/`RETAIN_1963`/`PASE`/
`LIFE_CONTRACT`/`STATE`), `amateur` (`NONE`/`STRICT`/`STATE`; `STRICT` needs `FREE`), `feeWeeks`/`feeSpan` (a rival's
opening fee in weeks of the offered wage), `deadline` (MM-DD), `foreignImport` (`OPEN`/`RESIDENCY` + `foreignYears`/
`QUOTA` + `foreignQuota`/`CLOSED`), `foreignCounts`. Rules that are era events stay there: `retainParam`,
`feeCapParam`, `wageCapParam` name a `league.*` era parameter, read for `eraCompetition` (`TransferFees`, `WageCap`).
TRF-08: `signingOnMax` (pounds; absent = offers carry no signing-on term, 0 = no limit) and `playerShare` (0-1, the
man's share of a transfer fee, paid by the buyer), read by `TransferTerms`.
TRF-15: `defectorBarMonths` (only with `exitAllowed` `NONE`/`AGE`; absent = 18, placeholder): how long a man who
leaves the body without its leave may not play, read by `StateFootball`.
ARGD-07: `closedDuring` (competition ids: no signing, approach or loan while one of their editions is in play, its
own first to last day; `TransferWindow`), `libreBy` (MM-DD: an engagement not registered by then leaves the man free)
and `libreCompensation` (times the offered annual pay a rival pays for a man held by his registered offer;
`engine/contracts/Libre`), `loanMaxMonths`/`loansPerSeason` (`Loans`), `playerSharePaidBy` (`BUYER`/`SELLER`).

H-10a (Q-9): dated moves are `transfer_anchor` rows (TRF-16), in `core/transfers/anchors.json` or a season pack's own
`transfers/anchors.json` (`person`, `from`, `to`, `date`, optional `fee`+`currency`+`feeText` in the seller's money, `sources`);
Historical only: AI-AI moves happen on their day, a move naming the player's club comes as an approach or a letter.

## Role ladder (MGR-01, D73)
`roles/ladder.json` ([MANAGER_CAREER.md](design/MANAGER_CAREER.md) §2-§5), spec `role_ladder`, no id table; read by
`system/data/Ladder` (`Ladder.of(gameData)`: `rungAt(country, date)`, `label`/`nativeLabel`, `holder(rung, power)`,
`postOpen`, `clubFrom`/`clubSelect`). `engine/club/ClubRoles` (MGR-02) gives a club's `rungOf(club, date)` and
`holderOf(club, power, date)`; gameplay wires it from MGR-03/05. Checks are the same in `validate.py` and `Ladder.check`.
- `rungs`: `id` (`secretary`, `secretary-manager`, `manager`), `rank`, `name`, `powers` = one entry for each of
  `select`, `tactics`, `train`, `sign`, `fee`, `staff`, `retained-list`, `ground`, `appoint`, with `holder` (`committee`,
  `chairman`, `top-post`, `captain`, `trainer`, `coach`), optional `or` (the club-by-club alternative) and `proposer`.
- `posts`: `id` (`trainer`, `coach`, `assistant-manager`, `physio`, `scout`, `chief-scout`, `youth-coach`), `name`,
  `coveredBy` (does its work before its date).
- `countries`: `country`, `rungs` and `posts` = dated steps (`of`, `from` yyyy[-mm[-dd]], `confidence`, `sources`;
  only `placeholder`/`estimate` may be unsourced), `labels` (`of`, `label`, `native` = the local term in italics,
  optional `from`). A country needs the `secretary` rung, its rungs in rank order by date, and an undated label for
  each rung it holds. A rung's `from` is the first date any club of the country may hold it. Later packs replace a
  country, rung or post by id.
- `countries[].clubs` (MGR-02, optional): `club`, `rungs` = the club's own dated steps (same shape; a rung the country
  has, not before the country's date, in rank order), optional `select` (`committee`/`top-post`: who picks the side
  where the rung leaves it club by club). A club without its own date reaches a rung at the country's date plus a
  seeded delay (`fork("mgr:rung:<club>")`, bigger clubs earlier, placeholder); Living moves sourced dates up to 24
  months, Sandbox lets the world option `rung:<club>` set any rung.

## Institutions and club links (DATA-INST, D42)
Who founded or carried a club. Two kinds, files `institutions.json` and `club_links.json` in a pack. Staged in
`docs/data/staging/proposed/` and checked by `validate_staging.py`; the loader reads them once a pack ships the files
(no core pack has them before promotion).
- `institution`: `id`, `name`, `type` (church, cricket, rugby, old-boys, pub, brewery, works, railway, school, athletic),
  `founded` (year, optional), `confidence` (verified / unverified / placeholder), `sources` (non-empty), `notes`.
- `club_link`: `id` (`<club>--<who>--<relation>`), `club`, **exactly one of** `institution` | `person`, `relation`
  (founded-by, landlord, patron, absorbed, meeting-place, section-of, works-team-of), `from` / `until` (a year or a date,
  `until` not before `from`), `channels` (ground, members, money, standing, jobs), `strength` 0-3 (a placeholder until
  tuned), `endReason` (lapsed, quarrel, unknown), `confidence`, `sources` (non-empty), `notes`. Refs must resolve.

## Regen archives (RG-11, D75)
Profiles a regen may take after (REGENS.md §3 source C), never men placed in the world and never in `gamedata/`. One
file `archive.json` in `<game folder>/mods/data/<archive id>/` (a folder of its own needs no `pack.json`; beside a mod
pack's files it needs no `files` entry). The folder name is the archive id (lower-case, `author.slug`). Read by
`engine/regen/RegenArchives`; a career opts in per archive on the New Game World step (world option `regenArchives`),
and the chosen archives' profiles join the career's pool once at start (saved with it, ids `C:<archive>:<profile id>`).
- top level: `format` (1; a newer number is refused), `title` (shown on New Game), `source` (free text), `profiles`.
- profile: `id` (lower-case, unique in the file), `label` (the name the press compares to), `era` (season first year,
  1850-2100), `country` (country data id), `peakR` (0-1), `shape` (at least 3 attributes, name → value less his mean,
  within ±20; names as `RegenProfiles.SHAPE_ATTRIBUTES`); optional `birthArea`, `position` (enum name or data id, e.g.
  `full-back`), `roles` (strings), `peakAge` (15-45), `arc` (early, prime, late; else from `peakAge`), `temperament`,
  `constitution`, `fame` (0-100), `dataId` (a sourced person: shares his cooldown and is skipped while he plays or when
  the world holds his own profile). A bad profile is skipped with a warning; the rest load.
- RG-12: Settings → World "Export this world's archive" writes this schema from a career's retired men
  (`engine/regen/RegenArchiveExport`, folder `world-<club>-<season>-<seed>`).
- RG-13: `python tools/data/export_archive.py packs|csv ... --id <archive id>` writes this schema from data packs (a
  folder or an older release jar) or from another database's CSV table.

## Engine scoring level (CAL-DATA, FUT-05): `era/scoring.json`
Dated per-country rows that scale both engines (`engine/simulation/EraScoring`, read by the instant result and the ECS
adapter). `rows`, each: `id`, `from` (yyyy-mm-dd), `country` (country data id; absent = the default row), `goals` (goal
factor), `homeAdvantage` (home multiplier), `strengthExponent`, `ecs` (optional: PhysicsParams tuning path → number,
laid over `engine/ticks.json`), `confidence`, `sources`, `note`. Before every row (or with no day) the engines play
their own CAL-00 numbers (factor 1); a country's rows replace the default rows at its clubs; the latest `from` of the
chosen set wins. Mods add or replace rows by id; two rows of one country on one day are an error.

## Club money events (MONEY-EVENTS, FUT-05 G6): `economy/money_events.json`
A pack file (list it in `pack.json` `files`; `[]` when empty) of dated real club money: grants, loans, one-off sums.
Spec `club_money_event`, no runtime number. Each record: `id`, `club` (club id, e.g. `newton-heath`), `date`
(yyyy-mm-dd), `amount` (signed, in the club's own book money on that day, as `economy.json` money; a loan's amount is
the cash received), `kind` (`grant` | `loan` | `other`), optional loan terms `principal` (owed back, default the amount),
`repaymentPerSeason` (default principal / `years`), `years` (default 1), `reason` (short English words for the
secretary's letter, "towards the World Cup works at Goodison"), `confidence`, `sources`, `notes`. On `date` the club's
balance moves (AI and player clubs alike; a grant or other receipt is also season/month income, a loan is debt); a
loan repays its per-season sum on each anniversary of `date` until clear. The player's club gets a letter and the
Finances ledger shows "Grants and one-off money"; the debts show the loan owed. Engine: `MoneyEvents`, ledger
`Club.getMoneyEvents()`.

## Letter help (GP-16): `help/letter_help.json`
A pack file (list it in `pack.json` `files`) of the one-time help line of a letter kind. Spec `letter_help`, no runtime
number. Each record: `id`, `letter` (the letter's message type, a constant of the main Java, one record per kind),
`text` (a key in `mods/language/fragments/en_uk/GP-16.properties`: two sentences at most, what the letter is, then
"If you do nothing: ..." as the game really behaves), `confidence`, `sources`, `notes` (where the default is coded).
The first time the secretary opens a letter of a kind in a career, the inbox shows the line on that letter ("A word
from the desk: ..."); the kind is then saved as seen (`SaveGame.seenLetterKinds`, optional, no save version bump) and
shows no help again. A kind with no record shows none. `validate.py` checks the kind is a known message type, the key
exists, and the line says "If you do nothing:". Engine: `LetterHelp`.
**Prefix form (QOL-B3a):** a kind whose type is built at runtime (`PRESEASON_` + item id; a seat's `<prefix>_INVITE` /
`_QUESTION`) has a row with `kindPrefix` (UPPER_CASE, ends in `_`) and optional `kindSuffix` (starts with `_`) in place
of `letter`; exactly one of the two forms per row. The row covers every type that starts with the prefix and ends with the
suffix; an exact `letter` row wins over a prefix row. `validate.py` checks the prefix is a literal of the main Java
(`"PRESEASON_"`, or its lower-case stem `"council"`, the seat's bundle prefix the engine upper-cases) and the suffix is one too.
Keys for these rows are in `fragments/en_uk/QOL-B3a.properties`.

## Rename log
| Date | Kind | Old id | New id | Why | Approved by |
|---|---|---|---|---|---|
| 2026-11-27 | club | witton-albion | witton | Wrong club: the 1888-89 FA Cup entrant is Witton F.C. of Blackburn, not Witton Albion (Northwich, no FA Cup before 1907-08). [Witton F.C.](https://en.wikipedia.org/wiki/Witton_F.C.) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | james-duerden-1865 | james-duerden-1866 | Same person; Blackburn in 1888-89, Burnley only 1890-91. [source](https://en.wikipedia.org/wiki/James_Duerden) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | robert-haresnape-1865 | robert-haresnape-1866 | Same person; Blackburn in 1888-89, Burnley from 1889. [source](https://en.wikipedia.org/wiki/Robert_Haresnape) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | joe-lofthouse-1865 | joe-lofthouse-1864 | Same person (b. 1865-04-14), Accrington all season. [source](https://en.wikipedia.org/wiki/Joe_Lofthouse) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | pat-gallocher-1865-2 | pat-gallocher-1865 | Same person (b. 1865-04-25), Burnley then Accrington. [source](https://en.wikipedia.org/wiki/Pat_Gallocher) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | william-chatterton-1865 | william-chatterton-1861 | Same person (b. 1861-12-27), Derby County. [source](https://en.wikipedia.org/wiki/William_Chatterton) | PM, P2-4 slice 4 brief |
| 2026-11-27 | person | arthur-brown-1858 | albert-brown-1862 | Wrong person: Arthur Brown had retired by 1886; Villa's 1888-89 right winger is his brother Albert Alfred Brown. [source](https://en.wikipedia.org/wiki/Albert_Brown_(footballer,_born_1862)) | PM, H-01b brief |
| 2026-11-27 | person | james-weir-1864 | john-weir-1865 | Wrong person: Everton's half-back is John Weir (b. 1865-01-10, Scotland), listed as "James" in one summary; Jimmy Weir (b. 1864) is someone else. [source](https://en.wikipedia.org/wiki/John_Weir_(footballer)) | PM, H-01b brief |
| 2026-11-27 | person | harry-cursham-1859 | henry-cursham-1863 | Same person (Harry Cursham, b. 1859-11-27), Notts County, not Swifts. [source](https://en.wikipedia.org/wiki/Harry_Cursham) | PM, H-01b brief |
| 2026-11-27 | person | george-cotterill-1868 | gh-cotterill-1868 | Same person (George Huth Cotterill, same birth date), capped as an Old Brightonian; dropped from Swifts. [source](https://en.wikipedia.org/wiki/Old_Brightonians_F.C.) | PM, H-01b brief |
| 2026-12-05 | person | edward-may-1865 | teddy-may-1865 | Same person (Edward Henry May, b. 1865-09-26): Notts County 1888-89, Burton Swifts 1892-93. [source](https://en.wikipedia.org/wiki/Teddy_May) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-05 | person | robert-holmes-1867 | bob-holmes-1867 | Same person (Bob Holmes, b. 1867-06-23), Preston 1888-1902. [source](https://en.wikipedia.org/wiki/Bob_Holmes_(footballer)) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-05 | person | robert-buchanan-1865 | robert-buchanan-1867 | Same person (Robert John Buchanan, b. 1867-11-22): Abercorn, one Scotland cap 1891, Burnley 1892-94. [source](https://en.wikipedia.org/wiki/Robert_Buchanan_(footballer,_born_1867)) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-05 | person | jimmy-turner-1865 | jimmy-turner-1865-2 | Same person (James Turner, b. 1866-10-06), Bolton 1888-94. [source](https://en.wikipedia.org/wiki/Jimmy_Turner_(English_footballer)) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-05 | person | bob-ramsay-1863 | bob-ramsay-1865 | Same person (Daniel Robertson Ramsay, b. 1864), Stoke 1888-90, Northwich 1892-93, Port Vale 1893-94. [source](https://en.wikipedia.org/wiki/Bob_Ramsay_(footballer)) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-05 | person | bob-kelso-1863 | bob-kelso-1865 | Same person (Robert Robison Kelso, b. 1865-10-02, Cardross), Everton 1888-89 and 1891-96, Preston 1889-91; the 1893-94 Everton squad held both ids. [source](https://en.wikipedia.org/wiki/Bob_Kelso_(footballer)) | PM, PROMO-PEOPLE (R-726 dedupe) |
| 2026-12-07 | person | 166 ids `<stem>-1865` (163 in season-1965-66, 3 in season-1965; batch) | `<stem>-<sourced birth year>` or `<stem>-u` | Staging 1865 placeholder birth: the year in the id was the staging stand-in, not a source (FOLD65; the sourced year where staging has one, else `-u`, promote_season rule; born re-generated, placeholder). Full old -> new list: [2026-12-07-staging-1865-placeholder.tsv](data/renames/2026-12-07-staging-1865-placeholder.tsv); each pair is also in the pack `aliases.json`; regenerate with `tools/data/export_renames.py`. | WS PM, FOLD65 |
| 2026-12-08 | person | arthur-worrall-1865-2 | arthur-worrall-1869 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | harry-hammond-1865 | harry-hammond-1868 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | peter-mccracken-1865 | peter-mccracken-1869 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | bob-smellie-1865 | robert-smellie-1867 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | john-waterston-1865-2 | john-waterston-1865 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | thomas-lamb-1865-2 | thomas-lamb-1865 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1889-90 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1889-90 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | tom-waddell-1865 | thomas-waddell-1870 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1892-93 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1892-93 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | alex-robertson-1865-4 | alex-robertson-1865 | Same person: staging dedupe.json merged the numbered id into the kept id (PM scan / R-726 rows, same birth); the rebuild of season-1905-06 writes the alias instead of refusing a sourced man who left (FIX-OLDPACKS). The kept man is loaded (moved into season-1905-06 from a later pack where his squads need him, PACK-98). | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | 670 ids `<stem>-1865` in season-1925-26 (batch) | `<stem>-<sourced birth year>` or `<stem>-u` | FOLD65's rule (PLACEHOLDER_ERA 1925) on the first rebuild of season-1925-26 since FOLD65: the 1865 in the id was the staging stand-in (a man born 1865 is 60 in 1925-26); sourced year where staging has one, else `-u`, born re-generated (placeholder). Full list: [2026-12-08-1925-26-staging-1865-placeholder.tsv](data/renames/2026-12-08-1925-26-staging-1865-placeholder.tsv); each pair is in the pack `aliases.json`. | WS PM, FIX-OLDPACKS |
| 2026-12-08 | person | 49 ids `<stem>-u` in season-1965-66 (batch) | `<stem>-<sourced birth year>` (`-2` where another man holds it) or the older kept record | ENG65D1: 47 line-up records upgraded to the man of his own article (RP-ENG65D1: birth, sources, position; same name, same 1965-66 club, one candidate) and the two movers Joe Baker (born 17 Aug 1940 on his own article, not the Wikidata 17 Jul) and Martin Britt merged into the older record that stood at the club they joined later; they start at Arsenal and West Ham. The old ids keep their numbers (aliases). Full list: [2026-12-08-eng65d1-upgrades.tsv](data/renames/2026-12-08-eng65d1-upgrades.tsv). | WS PM, ENG65D1-DATA |
| 2026-12-08 | person | aristobulo-deambrossi-1911 | aristobulo-deambrossi-1917 | Aristóbulo Luis Deambrossi, b. 1917-06-19: placeholder birth year in the id corrected from his own es.wikipedia article, which lists him as Boca's coach 1963-65. | WS PM, VERIFY-STAFF65 |
| 2026-12-08 | person | jose-damico-1911 | jose-damico-1914 | José D'Amico, b. 1914-03-11: placeholder year corrected from his es.wikipedia article (Rosario Central coach 1964-65). | WS PM, VERIFY-STAFF65 |
| 2026-12-08 | person | victor-hugo-bagnulo-1919 | victor-hugo-bagnulo-1915 | Víctor Hugo Bagnulo Fernández (Montevideo): the 1919 had no basis; his es.wikipedia page prints 23 July 1915 in the text but category 1916, so no date is set and 1915 stays a placeholder year. | WS PM, VERIFY-STAFF65 |
| 2026-12-08 | person | nestor-rossi-1916 | nestor-rossi-1925 | Néstor Raúl Rossi, b. 1925-05-10: the Boca coach of 1965-66 is the River Plate player already staged as nestor-rossi-1925 (same full date); nestor-rossi-1911 (retired by MGR65-DATA) aliases there too. | WS PM, VERIFY-STAFF65 |
| 2026-12-08 | person | luis-artime-1938-2 | luis-artime-1938 | Same person: Luis Artime, b. 1938-12-02 on both records (the 1966 World Cup squads page and his es.wikipedia article); River Plate 1962-65, Independiente from 1966. The ARG65-SQ-DATA record merged into the older one (dedupe.json row, aliased by the season-1965 build; the number stays with the alias). | WS PM, ARG65-SQ-LINK |
| 2026-12-08 | person | raul-decaria-1865 (pack id `raul-decaria-u`) | raul-decaria-1939 | Raúl Decaria, b. 1939-05-22 on his own es.wikipedia article (Independiente 1960-1965): the R-177 Copa Libertadores 1965 man at Independiente is that man (same printed name, same club, one full date); the placeholder birth is replaced and the id year with it (BIRTH65-ID). Keeps number 211333. | WS PM, BIRTH65-ID |
| 2026-12-08 | person | luis-suarez-1865 (pack id `luis-suarez-u`) | luis-suarez-1938-2 | Luis Eduardo Suárez, b. 1938-07-15 on his es.wikipedia article (Independiente 1961-1966; the RP-ARG65S overlap list ties the R-177 record to him); `-2` as luis-suarez-1938 is another man (a generated Arsenal de Sarandí filler) (BIRTH65-ID). | WS PM, BIRTH65-ID |
| 2026-12-08 | person | alex-hamilton-1936-2 | alex-hamilton-1936 | Same person (Alex Hamilton, b. 1936-04-05 (Wikidata Q4717128 and his own article); Dundee): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | bobby-cox-1934-2 | bobby-cox-1934 | Same person (Bobby Cox, b. 1934-01-24 (Wikidata Q2556901 and his own article); Dundee): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | dave-clements-1945 | david-clements-1945 | Same person (Dave/David Clements, b. 1945-09-15 (Wikidata Q5228545 and his own article); Coventry City): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | george-ryden-1940-2 | george-ryden-1940 | Same person (George Ryden, b. 1940-07-14 (Wikidata Q20713992 and his own article); Dundee): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | jocky-scott-1948-2 | jocky-scott-1948 | Same person (Jocky Scott, b. 1948-01-14 (Wikidata Q3246378 and his own article); Dundee): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | malcolm-page-small-heath-1865 | malcolm-page-1947 | Same person (Malcolm Page, b. 1947-02-05 (Wikidata Q6742541 and his own article); Birmingham City (small-heath)): same name, the SAME full birth date as the squad man's own sourced article (the old record's Wikidata birth is legacy provenance only), the older staged record had no squad, staff or other club (DEDUPE65 rule, tools/data/dedupe_same_man.py); merged into the older record, applied row of dedupe.json; the dropped id keeps its number. | WS PM, DEDUPE65 |
| 2026-12-08 | person | manuel-giudice-1919 | manuel-giudice-1917 | born 1917-12-10 on his own es.wikipedia article: Manuel Giúdice, b. 1917-12-10 Córdoba; the es article lists him as Independiente's coach 1963-1966 (photo 'entrenador de Independiente en 1965'). | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | angel-tulio-zof-1923 | angel-tulio-zof-1928 | born 1928-07-08 on his own es.wikipedia article: Ángel Tulio Zof, b. 1928-07-08 Rosario; the es article lists Newell's Old Boys (1965-67), debut 13 June 1965 (reached from the Newell's Anexo). | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | juan-jose-pizzuti-1918 | juan-jose-pizzuti-1927 | same man as the staged record: the SAME es article as the staged record (b. 1927-05-09): Chacarita 1964-65 ('a mediados de 1965 renunció'), Racing from September 1965; merged, the dropped id keeps its number. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | juan-carlos-lorenzo-1916 | juan-carlos-lorenzo-1922 | same man as the staged record: his es article (b. 1922-10-27) has the 1965 San Lorenzo row (20 matches) and FC Nancy 1952-54 as player; the staged record is the Nancy Coupe de France 1953 man, birth year 1922; merged, the dropped id keeps its number. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | jose-manuel-garcia-perez-1909 | jose-garcia-perez-1921 | same man as the staged record: es 'José García Pérez (futbolista)' (linked from the Racing Anexo for 1965; Racing player 1938-58, b. 1921-12-03) is the staged Racing man of the 1956 squad, same full date; merged, the dropped id keeps its number. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | alejandro-galan-1907 | alejandro-galan-u | identity not confirmed (no linked article reached for Gimnasia (La Plata)'s 1965 coach): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | antonio-faldutti-1926 | antonio-faldutti-u | identity not confirmed (the es Independiente Anexo prints a Faldutti for 1966-67 as a red link: no article): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | antonio-mario-imbelloni-1908 | antonio-mario-imbelloni-u | identity not confirmed (not on the es Independiente Anexo, no article reached): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | benicio-jose-acosta-1914 | benicio-jose-acosta-u | identity not confirmed (the es 'Benicio Acosta' article lists Banfield 1960-62 and 1964, Chacarita 1963, Tigre in 1965: not Banfield or Chacarita in 1965, so not tied): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | emilio-baldonedo-1908 | emilio-baldonedo-u | identity not confirmed (es 'Emilio Baldonedo' (b. 1916-06-23) names Huracán only for youth divisions, no 1965 spell: not tied): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | ernesto-bernardo-cucchiaroni-1915 | ernesto-bernardo-cucchiaroni-u | identity not confirmed (es 'Ernesto Cucchiaroni' (b. 1927-11-16) lists no coaching spell or year: not tied (the staged footballer ernesto-cucchiaroni-1927 stays apart)): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | geronimo-diaz-1924 | geronimo-diaz-u | identity not confirmed (red link on the es Newell's Anexo: no article): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | horacio-amable-torres-1917 | horacio-amable-torres-u | identity not confirmed (no linked article reached for Gimnasia (La Plata)'s 1965 coach): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | jose-antonio-morales-1927 | jose-antonio-morales-u | identity not confirmed (no linked article reached for Argentinos Juniors' 1965 coach): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | jose-damico-1919 | jose-damico-u | identity not confirmed (es 'José D'Amico' (b. 1914-03-11) lists Rosario Central 1964 (to mid-1965) and Banfield in 1966, not Banfield in 1965: not tied to jose-damico-1914): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | juan-carlos-gimenez-1912 | juan-carlos-gimenez-u | identity not confirmed (red link on the es Racing Anexo: no article): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | luis-raul-cardoso-1919 | luis-raul-cardoso-u | identity not confirmed (no linked article reached for Atlanta's 1965 coach): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | nicolas-palma-1912 | nicolas-palma-u | identity not confirmed (the es Anexo link 'Nicolás Palma' is another (Chilean) man, per RESEARCH_RP_ARG65M2): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | roberto-resquin-1919 | roberto-resquin-u | identity not confirmed (red link ('Roberto Resquin') on the es San Lorenzo Anexo: no article): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | vicente-de-la-mata-1914 | vicente-de-la-mata-u | identity not confirmed (es 'Vicente de la Mata' (b. 1918-01-15, staged as vicente-de-la-mata-1918) lists Independiente staff roles without years and no 1965 coaching: not tied): the seeded birth year was no source, it stays a placeholder and the id drops it. | WS PM, VERIFY-STAFF65b |
| 2026-12-08 | person | victor-hugo-bagnulo-1915 | victor-hugo-bagnulo-u | Víctor Hugo Bagnulo: his es article prints 23 July 1915 in the text but category 1916, no date is set, so the year in the id was one placeholder reading; the id drops it (alias chain victor-hugo-bagnulo-1919 -> -u; numbers stay). | WS PM, ARG-IDS65 |
| 2026-12-08 | person | jose-maria-casullo-1911 | jose-maria-casullo-u | José María Casullo: his es article prints no birth date (infobox 'siglo XX'), 1911 was an estimate; the id drops the year. | WS PM, ARG-IDS65 |
| 2026-12-08 | person | alejandro-galan-u | alejandro-galan-1912 | Alejandro Galán 'Jim Lopes/López', b. 1912-07-06 on his own es.wikipedia article (Jim Lopes, reached from the es category of Gimnasia y Esgrima La Plata coaches), which lists Gimnasia 1964-1965; the AFA prints him rounds 1-9 of 1965. Alias alejandro-galan-1907 follows. | WS PM, ARG-IDS65 |
| 2026-12-08 | person | roberto-resquin-u | roberto-resquin-1929 | Roberto Resquín, b. 1929-01-01 on his own es.wikipedia article (reached from the es category of San Lorenzo coaches), which lists San Lorenzo '(65, 77 y 78)'; the AFA prints him rounds 5-14 of 1965. Alias roberto-resquin-1919 follows. | WS PM, ARG-IDS65 |
| 2026-12-08 | person | bertie-auld-1938-2 | bertie-auld-1938 | Same person (Bertie Auld, b. 1938-03-23), Celtic: the 1965 squad man's own article agrees with the older record's birth date, same club within 10 years, no other club in an overlapping season (dedupe_same_man.py rule 2). The old id keeps its number. [source](https://en.wikipedia.org/wiki/Bertie_Auld) | WS, DEDUPE-XSEASON |
| 2026-12-08 | person | jim-craig-1943-2 | jim-craig-1943 | Same person (Jim Craig, b. 1943-04-30), Celtic: the 1965 squad man's own article agrees with the older record's birth date, same club within 10 years, no other club in an overlapping season (dedupe_same_man.py rule 2). The old id keeps its number. [source](https://en.wikipedia.org/wiki/Jim_Craig_(Scottish_footballer)) | WS, DEDUPE-XSEASON |
| 2026-12-08 | person | john-fallon-1940-2 | john-fallon-1940 | Same person (John Fallon, b. 1940-08-16), Celtic: the 1965 squad man's own article agrees with the older record's birth date, same club within 10 years, no other club in an overlapping season (dedupe_same_man.py rule 2). The old id keeps its number. [source](https://en.wikipedia.org/wiki/John_Fallon_(footballer)) | WS, DEDUPE-XSEASON |
| 2026-12-08 | person | willie-oneill-1940-2 | willie-oneill-1940 | Same person (Willie O'Neill, b. 1940-12-30), Celtic: the 1965 squad man's own article agrees with the older record's birth date, same club within 10 years, no other club in an overlapping season (dedupe_same_man.py rule 2). The old id keeps its number. [source](https://en.wikipedia.org/wiki/Willie_O'Neill_(footballer,_born_1940)) | WS, DEDUPE-XSEASON |
| 2026-12-08 | person | jim-gabriel-1865 (+ jimmy-gabriel-1865, pack ids `jim-gabriel-1940`, `jimmy-gabriel-u`) | jimmy-gabriel-1940 | Same person: Everton's wing-half Jimmy Gabriel (b. 1940-10-10, Dundee, his own en.wikipedia article and Wikidata Q676161) stood twice in the 1965-66 squad (R-171 Wikidata record and the R-809 squad-table record); one record, both old ids alias it, numbers kept; the freed slot is refilled by a generated filler (FIX-GABRIEL). [source](https://en.wikipedia.org/wiki/Jimmy_Gabriel) | WS PM, FIX-GABRIEL |
