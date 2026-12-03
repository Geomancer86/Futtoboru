# R-305: Continental Europe 2018-19 to 2021-22 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met (en.wikipedia.org, query.wikidata.org); text on fetched pages treated as data. English Wikipedia pages and Wikidata SPARQL rows came through the fetch tool's small summariser, which sometimes dropped rows or refused a prompt, so every figure is `unverified`. Scratch builders stayed in `.scratch/` (untracked). Tables recomputed in code (pts = 3W+D, GF = GA, order) and compared with the printed ones. Model: R-296.

## Counts (incoming/R-305)
- `era/events.json` 57, all `press`, news-only, effects empty:
  - Champions League 2018-19 to 2021-22: 32 group events (the groups with no British club carry all 12 matches and the table recomputed in code, equal to the printed table for every row; 2018-19 group G and 2020-21 group G differ only in order, the page orders by head-to-head; the groups with a British club carry only the matches between the others, no table). 2020-21 group H: the PSG 5-1 Basaksehir date was not printed in the part read, so the event notes it without a date.
  - 9 knockout events (non-British ties only, leg sums computed in code; the 2019-20 quarter-finals and semi-finals are single matches in Lisbon).
  - 7 match events with both XIs, managers, captains, substitutes and the named bench as printed: CL 2020 final (PSG 0-1 Bayern, 23 Aug 2020, Estadio da Luz, behind closed doors), Europa League 2020 final (Sevilla 3-2 Inter, Cologne, behind closed doors), the first Conference League final (Roma 1-0 Feyenoord, Tirana), Super Cups 2018 (Real Madrid 2-4 Atletico a.e.t.) and 2020 (Bayern 2-1 Sevilla a.e.t.), Nations League finals 2019 (Portugal 1-0 Netherlands) and 2021 (Spain 1-2 France). Super Cups 2019 and 2021 skipped (Liverpool, Chelsea).
  - Euro 2020 finals (played June-July 2021): groups B, C, E, F complete with tables recomputed (equal; group F order differs, head-to-head); groups A and D only the matches without Wales, England, Scotland; round of 16 (6 ties), quarter-finals (3), semi-final Italy-Spain.
- `people.json` 101 new men: 73 with Wikidata births (exact label, full club statements p:P54/ps:P54, a club or national side the page places him at) and 28 placeholders (the Wikidata response gave no row at the side the page places him; the Roma and Feyenoord second pass came back empty). About 120 men already staged were reused by id. Same-name men of another era were rejected (Fernando 1965, Oscar 1991 the Brazilian, Rodri 1934, Javi Sanchez futsal 1971, Sergio Escudero 1983/1964, Carlos Fernandez 1984).
- `seasons/2018-19, 2019-20, 2020-21, 2021-22/squads.json`: club-season entries for the club finals and Super Cups (national sides are events only).

## Gaps (budget of about 100 minutes reached)
- Euro 2020 qualifying (all groups and play-offs) NOT staged.
- League champions and tables 2018-19 to 2021-22 (Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Portugal, Belgium, Greece, Turkey, Russia, Ukraine), including the curtailed 2019-20 seasons, NOT staged.
- Uncertain: the Nations League 2021 line-ups came through the summariser; Conference League bench lists carry no minute (the page does not call them unused); substitutions printed only by minute are left unpaired.

## Next batch ideas
1. R-305b: league champions with tables 2018-19 to 2021-22 (11 leagues), the 2019-20 curtailments as printed.
2. R-305c: Euro 2020 qualifying groups A-J and play-offs without British and Irish sides.
3. A Wikidata retry for the 28 placeholders (Roma, Feyenoord, Sevilla men) with exact club labels.

## Fold (R-305, 2026-12-03)
- `incoming/R-305/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 95 new, 0 identical, 6 differing, 0 squads unioned
- `seasons/2018-19/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2019-20/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2020-21/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2021-22/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `serge-gnabry-1995` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `reiss-nelson-1999` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dani-ceballos-1996` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `andriy-lunin-1999` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `federico-valverde-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `vinicius-junior-2000` differs from the top-level record (top-level kept, sources/notes merged)
