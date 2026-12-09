# Modding: language packs and data packs (MOD-01, MOD-DOC)

A fan can add or fix a language (below), or add a country or a season as a data pack ("Data packs"). Themes come later.

## Where

`<game folder>/mods/language/`, next to `savegames/`. On Windows: `Documents\RndModGames\Futtoboru\mods\language\`.
Settings → Language shows the exact path. Packs are read at start: restart the game after adding one.

## A pack

One folder per pack, holding two files:

```
mods/language/catalan/
  language.json
  BaseBundle_ca_ES.properties
```

`language.json`:

```json
{ "id": "ca_ES", "name": "Català", "base": "sp_SP", "locale": "ca-ES" }
```

| Field | Needed | Meaning |
|---|---|---|
| `id` | yes | Letters, optional `_` + region (`ca`, `ca_ES`, `pt_BR`). The properties file is `BaseBundle_<id>.properties` (case ignored). |
| `name` | no | Shown in Settings, followed by "(mod)". Default: the id. |
| `base` | no | Built-in language for keys the pack lacks: `en_US`, `en_UK`, `sp_SP`, `sp_LA`. Default `en_UK`. |
| `locale` | no | BCP-47 tag for month/day names and number marks (`ca-ES`). Default: the base language's. |

The properties file is UTF-8, same keys as `futtoboru-core/src/main/resources/mods/language/BaseBundle_en_uk.properties`.
Any subset of keys is fine: a missing key falls back to the base language, then to English (UK).
Placeholders are `{0}`, `{1}`... with no MessageFormat quoting.

## Fixing a built-in language

A pack whose `id` is a built-in language (`en_UK`, ...) is not listed again: its keys replace only those keys of that
language. `name`, `base` and `locale` are ignored.

## Bad packs

A pack with broken JSON, a bad id, no or empty properties file, a file that is not UTF-8, or an id already loaded is
skipped with one line in the log (`logs/`). The game never stops for a pack.

## Data packs: a new country or season (MOD-01b, D56, D80)

A new country is data only: no Java. Start from the copyable pack in `docs/modding/template-pack/fan.template/`
(Testland, a fictional country; its README says what to rename). Full field lists are in `docs/DATA_MODEL.md`.

**Where:** `<game folder>/mods/data/<pack>/` (Windows: `Documents\RndModGames\Futtoboru\mods\data\`), read at start
after the built-in packs, in folder-name order. A pack folder is named `<yourname>.<slug>`; that string is its `id`.

**Folder:**
```
mods/data/fan.template/
  pack.json        id (= folder name), name, version, dataVersion, seasons, startSeasons, squadTarget, sources, notes, files
  ids.json         data id -> runtime number, per kind (yours alone)
  countries.json  currencies.json  authorities.json  competitions.json  pyramids.json
  clubs.json  grounds.json  people.json  recruitment/pools.json
  seasons/1900/season.json  squads.json  contracts.json  economy.json
```
- `pack.json` lists **every** file in `files`. A file present but not listed never loads (error); one listed but missing
  skips the pack. `startSeasons` are the seasons a career may start in (needs `season.json` with editions and
  `squads.json`); other seasons are rules only.
- **Ids** are lower-case slugs, unique per kind, and never change (`testland-ashby`, `ashby-man01-1870`). A rename needs
  `old -> new` in the pack's `aliases.json` (kept forever) and the new id keeps the old number.
- **Numbers:** run `python tools/data/assign_ids.py --mod <folder>`. It gives a pack without `ids.json` the lowest free
  block of 10 000 in the mod band (100 000-199 999) and numbers each new record. `ids.json` is append-only: never edit
  or delete a number; a record you remove goes into `retired`. A record with no number is an error
  (`assign_ids.py --check`).
- **Sources and confidence:** every record has `sources` (URLs or a plain line; `fictional: ...` for invented data).
  People have `confidence`: `verified`, `unverified` (default: typed from a source) or `placeholder` (made up; listed as
  a warning, never blocks). New gameplay numbers may be `placeholder` too.
- **Check:** `python tools/data/validate.py --mod <folder>` (a pack or a folder of packs) applies core's rules; it must
  say `0 errors` (an unknown field, a bad reference, a missing id number are errors; placeholders are warnings).
- **Bad pack:** no or invalid `pack.json`, `id` not the folder name, a listed file missing, no `ids.json` or a number
  range another pack uses: the whole pack is skipped with one line in the data report. A broken record inside a pack
  is skipped; a record whose id core already has loses to core.
- **Saves** name the packs they were made with; loading one whose pack is missing says so and does not crash.

## Archive: real history that play never reads (D17)

Real results and facts of seasons are reference data, laid out so they can sit in a pack without steering a match:
- `seasons/<id>/results.json`: one record per real match (`edition`, `round`, `date`, `home`, `away`, goals,
  `attendance`, `source`). No ids, no `ids.json` numbers. List it in `pack.json`.
- `seasons/<id>/history.json`: real annual-meeting outcomes. `participants` of an edition: the real members.
- Raw research (CSVs, notes) stays in `docs/data/` and `docs/data/staging/`, outside the game.

**May read:** the history screens (`history/` package) for seasons before the start season; engine calibration, in test
code. The start season's editions give the starting world (who is in which league).
**May not read:** anything that schedules, decides or plays a match, or a running career's league membership (that
comes from the save). `ReferenceDataGuardTest` fails the build if main code outside `history/` and the start path
reads them. A pack of history only (no start season) is fine; the game shows it and never plays from it.
