# R-04 schema notes: non-players

Core has no field for non-players. `people.json` records hold only id, firstName, lastName, knownAs, born, birthArea,
country, nicknames, confidence, sources, notes; `professions.json` has trainer / secretary / committee-member but no
person record links to one, and squads list players only. So each official is a plain people record with the role,
club and dates in `notes` ("Non-player (role, club, from to until)"), and is in no squad.

Proposed (not applied):
- `people.json`: optional `profession` (id from professions.json, e.g. `secretary`, `committee-member`, `trainer`).
- New kind `officials.json` (see `officials.json` in this folder): `{id, person, club, role, from, until, confidence,
  sources}` where `from`/`until` are `YYYY[-MM[-DD]]` strings (as sourced, some are `c.` or approximate; real
  promotion would normalise), `role` in {secretary, secretary-manager, chairman, president, director, committee,
  trainer, landlord, founder}. Several rows per man are allowed (Bentley at Bolton 1885-86 and 1887-95).
- `Club.staff` / AI secretary could be seeded from these rows for the 1888-92 start seasons.
