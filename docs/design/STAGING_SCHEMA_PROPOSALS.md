# Staging schema proposals (D44, T-02)

Status: proposals to BOOK3PRO (owner of `validate.py`, `GameData` and the loader). Nothing here changes core before
15 Dec. Counts are from the staging pack on 2026-12-01 (`docs/data/staging/`, after R-68): 3,602 staged people, 371
clubs, 187 grounds, 217 places, 598 era events, 673 squad entries in 38 season folders, 137 official rows.
`python tools/data/promote_staging.py --dry-run` regenerates most numbers (`docs/data/staging/promotion_report.md`).
Each section: problem, evidence, proposal, migration, validator change. One decision per section is enough.

## 1. Person ids that bake in a placeholder birth year
**Problem.** DATA_MODEL ids are `first-last-birthyear`; a man with no known birth gets 1865 (the core Burnley
precedent). The year in the id then reads as a fact, and it stays wrong once a birth is found (ids never change).
**Evidence.** 3,231 of 3,602 staged ids end in `-1865` (453 of them `-1865-2`, `-3`...); 2,656 still carry born
`1865`/`1865-01-01`; 542 already have a sourced birth that is not 1865 (`harry-hammond-1865` born 1866-11-26,
`tom-mcknight-1865` 1868-04). Core: 149 `-1865` ids, 29 with another real year (`jem-bayliss-1865` b. 1863).
5,186 squad references point at staged `-1865` ids. 828 would clash if the year were simply dropped (330 stems are
shared by two or more placeholders; 117 ids are initials only, `j-smith-1865`).
**Options.**
- (a) New ids without a year (`john-smith`, then `john-smith-2`): clashes decide the suffix by load order, so the
  numbering is arbitrary and changes when a batch lands in another order. Rejected.
- (b) **`-u` suffix for "year unknown"** (`john-smith-u`, `john-smith-u2`): readable, never claims a year, unique
  per stem by the same `-2` rule as today; a later sourced birth changes `born` only (the id is a label).
- (c) Keep the ids and add aliases: no work, but every new research batch adds more misleading ids.
**Recommendation: (b) for staged people, (c) for core.** Staged ids have no `ids.json` number and no save points at
them, so renaming them now is free; the 149 core ids are in saves and keep their ids (no alias needed).
**Migration.** One `staging.py rename-people` run before promotion (to write: same machinery as `split-club`,
rewrites squads, officials, dedupe/corrections rows, events' text keys); placeholder ids whose man now has a sourced
birth get his real year instead of `-u`. Lanes switch the brief line "1865 placeholder" to "`-u` id, born omitted
or `1865` with confidence placeholder" (PLAN.md lane brief).
**Validator.** Accept person ids matching `-\d{4}(-\d+)?$` or `-u\d*$`. Warning: a `-yyyy` id whose `born` year
differs and the record is newer than the rule (staging only, core is grandfathered). Error in staging: a new
placeholder person with a `-1865` id.

## 2. A `places` kind
**Problem.** Towns exist only as strings; the 1.0 seasons need country > area > town for clubs, grounds, births,
travel and recruitment. **Evidence.** 217 staged places (210 with lat/lon, 103 with a census figure; England 86,
Scotland 42, Wales 17, Ireland 14, Brazil 12, Argentina 10), checked only by `validate_staging.py`.
**Proposal.** As written in [PLACES_DATA_PROPOSAL.md](PLACES_DATA_PROPOSAL.md): kind `place`, `places.json`, optional
references `club.town`, `ground.place`, `person.birthplace`, `aliases.place`. Areas for South America are staged as
proposals (`proposed/areas_brazil.json`, `areas_uruguay.json`) and should land with it, so `area` resolves there too.
**Migration.** Copy `places.json` as is (`promote_staging.py` counts it under "needs a schema change"); fill the
references in a later data lane (no record has them yet). **Validator.** The PLACES proposal's list; the staging
checks (`check_places`) are the reference implementation and can be lifted unchanged.

## 3. Officials and roles
**Problem.** Core people are identity only; the secretary career (D41, D44) needs who ran which club or body when.
**Evidence.** `proposed/officials.json`: 137 rows `{id, person, club, role, from, until, confidence, sources}`
(R-04 notes: `proposed/schema_notes_R-04.md`). 123 of the 137 men are in no squad. 34 distinct `role` strings, of
which 25 are free text ("secretary (secretary-manager)", "president and chairman; ground landlord"). `from` is
`yyyy-mm-dd` 82x, `yyyy` 36x, `yyyy-mm` 13x, plus `c.1880`, `1888/89` and empty. 40 rows put a **body** in `club`:
`argentine-association-football-league` 15, `fa` 10, `football-league` 6, `irish-football-association` 3,
`football-alliance` 2, `football-association-of-wales` 2, `irish-football-league`, `scottish-football-association`.
**Proposal.** New pack file `officials.json`, kind `official`: `id`, `person`, exactly one of `club` (club id) or
`body` (authority id, see section 5), `role` from an enum (`secretary`, `secretary-manager`, `manager`, `chairman`,
`president`, `vice-president`, `treasurer`, `director`, `committee`, `trainer`, `captain`, `founder`, `landlord`,
`referee`, `umpire`), optional `title` (the sourced wording), `from`/`until` as `yyyy[-mm[-dd]]` with an optional
`dateCertainty` (`day month year circa`, as era events), `confidence`, `sources`, `notes`. A man may hold several rows.
**Migration.** A script maps the 25 free-text roles to enum + `title` (first word wins; listed in the report for a
PM check), moves the 40 body rows from `club` to `body`, turns `c.1880` into `1880` + `circa`.
**Validator.** Field table, enum, person/club/body resolve, `from` <= `until`, one of club/body. Loader: seeds
`Club.staff` and the AI secretaries of the start season from rows that cover its opening day.

## 4. Lat/lon on grounds
**Problem.** Travel, derbies and maps want ground positions; grounds have none. **Evidence.** 0 of 187 staged and
43 core grounds have coordinates as fields; 28 staged grounds carry their own in `notes` ("Coordinates 53.7019,
-2.2..." on `barley-bank`, `molineux`, `north-road`) and 14 more quote their town's (`boca-wilde-ground`: "Place:
Wilde, Avellaneda (-34.7000, -58.3167)"). No ground has a town (squads carry the ground, clubs a country).
**Proposal.** Optional `lat`, `lon` (decimal degrees, same rule as places) and `place` (section 2) on grounds; a
period caveat goes in `notes` (several grounds moved within a town). **Migration.** A one-off script lifts the 28
note coordinates into fields (the 14 town ones become `place` links) (staging correction rows, so the change is reviewable); the rest stay empty.
**Validator.** Range checks as places; warning when a ground's coordinates are more than 30 km from its `place`.

## 5. Non-English authorities for era events
**Problem.** `era_event.authority` is the enum `ifab fa football-league press`, so every other body's decision is
filed as `press` news with a country scope. **Evidence.** 491 of 598 staged events are `press`; 254 of them are
scoped to countries outside the UK (Argentina 86, Uruguay 92, Brazil 49 scope rows...), 97 to Scotland/Wales/
Ireland, and about 115 are really body decisions (`press-1890-scottish-league-formed`,
`press-1893-sfa-professionalism-legalised`, `press-1893-argentine-association-football-league-refounded`).
**Proposal.** A pack file `authorities.json` (kind `authority`: `id`, `name`, `country`, `founded`, optional
`dissolved`, `parent` (e.g. a league under its association), `sources`): `sfa`, `faw`, `ifa`, `scottish-league`,
`irish-league`, `football-alliance`, `aafl` (1891, 1893-), `fifa` (1904), Uruguayan and Brazilian leagues. The
enum stays for code-known bodies; `authority` then accepts the enum or an `authorities.json` id. Officials'
`body` (section 3) uses the same ids. **Migration.** A mapping table id-prefix -> authority for the ~115 events
(script + PM check); events keep their ids (`press-...` is a label). **Validator.** `authority` resolves; a
non-enum authority's event must be `newsOnly` until the code knows that body's effects.

## 6. Competitions for staged leagues and calendar-year seasons
**Problem.** Core `competitions.json` has two records (`fa-cup`, `football-league`); staged research covers about
twenty more, with tables only in prose. **Evidence.** League tables live in `RESEARCH_R_08.md` (Northern, Midland,
Lancashire leagues 1889-92), `RESEARCH_R_64.md` (Scottish League 1892-1900), `RESEARCH_R_51.md` (AFA/FAF 1912-14,
markdown tables), `RESEARCH_R_63.md` (Southern League), `RESEARCH_SCOTLAND_IRELAND.md`; 58 staged events scope a
core competition, none can scope the others. 22 of the 38 staged season folders are calendar years (`1891`,
`1893`...`1914`: Argentina, Uruguay, Brazil). Core seasons are `yyyy-yy` and `SeasonCalendar.startYearOf`
(`engine/temporal/SeasonCalendar.java:73`) turns the season at one month (`CalendarRules.SEASON_TURNS`, April) for
every competition. No staged season folder has a `season.json`, so none of their squads would load.
**Proposal.** (1) Competition records as core's, plus `country`, optional `authority`, `from`/`until`; tables stay
research (D17 reference data) until a season pack needs them, as `seasons/<id>/results.json`-style `tables.json`.
(2) A season id is `yyyy-yy` (northern) or `yyyy` (calendar year); `season.json` gets `calendar.turns` (`MM-DD`,
default `04-01`) so `startYearOf` reads the season's own turn (post-1.0 code, D43). **Migration.**
`promote_staging.py` drafts competition entries from the tables it can parse (report only); a PM check names the
ids. **Validator.** Season folder names match `^\d{4}(-\d{2}|-\d{4})?$`; a calendar-year season needs
`calendar.turns`; a staged squads file without a `season.json` in core or staging is an error at promotion time
(warning in staging).

## 7. Squads that are "men a source names"
**Problem.** A staged squad is the men a source places at that club that season, not a playable roster: no
positions, often under 11. The game needs 11+ with positions to field a 2-3-5. **Evidence.** 350 of 673 staged
squad entries have fewer than 11 men (136 have exactly one: a capped man at his club), none has `positions`, 336
have no `ground`; `validate_staging.py` reports 6,687 "no position" and 350 "only N players" warnings.
**Proposal.** Keep the research meaning and say it: an optional squad field `kind`: `full` (a playable roster, the
default in core) or `named` (sourced names only). At load, a `named` squad is completed the way `PositionAssigner`
already completes gaps: generated men fill it to the season's `minimumSquad` (contracts.json), positions follow
`placeholder` rules; history screens show only the named men. A club whose squad is `named` and has no `ground`
is a non-playable club for that season (it can appear in news and cups only). **Migration.** The promotion script
marks every staged squad under 11 or without positions `named`. **Validator.** `kind` enum; "only N players" and
"no position" warnings apply to `full` squads only (that alone removes ~7,000 of the 7,299 staging warnings).

## 8. Historical countries missing from core

Core `countries.json` has no Yugoslavia (Kingdom of Serbs, Croats and Slovenes 1918, Yugoslavia 1929), so R-112 staged the
1930 World Cup Yugoslav men and matches as `serbia` with a note on each. Proposal: add period countries with `from`/`until`
(`yugoslavia` 1918-1992, later also `czechoslovakia`, `ussr`, `irish-free-state`, `dutch-east-indies`) and repoint those staged records at
promotion. Until then a staged `serbia` on a 1918-1992 record means Yugoslavia.
Also staged this way: Czechoslovakia as `czech-republic` (R-120, R-122, R-130) and the Dutch East Indies 1938 team as `indonesia` (R-130). The USSR (1952 Olympics, R-150) is staged as `russia` with a note, and Great Britain Olympic sides as `england`. Hong Kong has no core slug (R-168 left it out of event scopes) and Curaçao is staged under `netherlands` (R-167, R-168); both need entries. Albania and Cyprus now have core slugs (`albania`, `cyprus`; checked by R-278, 2026-12-02), so R-176's skipped ties can be staged. Still missing: `faroe-islands`, `northern-ireland` (R-273), Hong Kong, Curaçao, Bermuda, Puerto Rico, American Samoa, Tahiti.

## 9. Refounded and rebranded clubs: one id or two (open, producer call)

Staging keeps **two ids** where a club was refounded or taken over and the sources disagree on continuity, and links them
in each record's notes. Examples: `sv-austria-salzburg` (the 1933 club, refounded by supporters in 2005) vs
`red-bull-salzburg` (the 2005 Red Bull club, whose page says the 1933 history was restored while the owner called it a new
club); `fc-swarovski-tirol` vs `fc-tirol-innsbruck`; `universitatea-craiova` vs FC U Craiova; Kayserispor vs Kayseri
Erciyesspor (names swapped in 2004). Two ids can be merged later by an alias (`aliases.json`), never split, so this is the
safe default. **Decide:** keep two ids (default), or merge per case into the successor the game shows.

## 10. National-side squads (open, producer call)

Squad rows need a club, so men who appear only in a national-team XI (AFCON, Arab Cup, Asian Cup, Nations League) get no squad row; R-376 had 419 such placeholder men and the PM did not fold them (orphans; ids listed in RESEARCH_R_376.md). The 2026 World Cup rows (R-330) placed each squad man under his club instead.
Options: (A) keep club-only squads and stage national-team men only when a club row places them (current); (B) add a national-side squad file per tournament (`seasons/<s>/national_squads.json`: {country, competition, players}) so XI men have a home; (C) a `nationalCaps` list on the person. Recommendation: B, small and additive.


## 11. Era-event activation fields (D61 Q-2, ACT-01 spec)

Optional fields on every era event (`era/events.json`, core and staged), so the same event serves a dated season start and
Living History (where the world, not the calendar, decides when a rule comes in). Absent fields mean `activation: "E"`,
`earliest: null`, `coded: false` for validator purposes.

| field | values | meaning |
|---|---|---|
| `activation` | `Q`, `V`, `T`, `E`, `S` | **Q** quality of life: on in all seasons, no vote. **V** votable: a meeting may bring it earlier or later in Living History, driven by `pressure`. **T** technology floor: cannot precede an invention date (`earliest`), then follows the event date or a vote. **E** event: wars and dated records fire on their date; disasters and scandals emerge from world state in Living History. **S** sandbox only. |
| `earliest` | ISO date or `null` | For T: the invention or first-use date below which the event cannot fire. For V: an optional earliest date a meeting could pass it. |
| `pressure` | string or `null` | For V: the world pressure that drives a vote. Vocabulary: `injuries`, `scoring`, `crowd-safety`, `solvency`, `wages`, `league-size`, `discipline`, `officiating-disputes`, `time-wasting`, `fixture-congestion`, `competitiveness`. Add words only with a reader. |
| `coded` | boolean | True when every effect param has an EraRules/`EraProfile.Resolved` reader in code. False means news only or an unmapped param; give the reason in `reason`. |

Validator (later, not in this lane): enum check on `activation`; `earliest` is a date; `pressure` required when `activation` is V and `coded` is true; a T event must have `earliest`. First triage of all core events and the staged `rule`/`equipment` events: `docs/data/staging/proposed/activation_ACT-01.json` and `docs/data/staging/ACT-01_REPORT.md`.
