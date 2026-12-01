# Staging pack (D42)

New historical content (1.0 seasons 1888-89 to 1891-92) is written here first, in the core JSON shapes, and checked
by `python tools/data/validate_staging.py`. The loaded game data does not change; promotion into
`futtoboru-core/src/main/resources/gamedata/core` is a later lane.

**Never edit core for this before 15 Dec** (goldens and the v0.6.2 tag).

## Layout (same names as core)
- `clubs.json`, `grounds.json`, `people.json`, `era/events.json`, `text/en/history.json`
- `places.json`: the proposed `places` kind (see `docs/design/PLACES_DATA_PROPOSAL.md`); checked by the staging tool only
- `seasons/<season>/squads.json`: a season folder may also hold other core season files

Each file starts as `[]` (`{}` for text) and holds only new or replacing records.

## Rules
- Every record has a stable lower-case slug `id`, a `confidence` and non-empty `sources` (D14); no source, no record.
- Confidence: `verified` (a primary or cited source says so), `unverified` (secondary, to be checked), `placeholder`.
- An id that already exists in core is an error unless the staged record carries `"replaces": true`.
- An unknown field is an error, as in core. Run `python tools/data/validate_staging.py` and `--promote-dry-run`.
- Runtime ids (`ids.json`) are not staged: the tool numbers the records in its temp copy only.
