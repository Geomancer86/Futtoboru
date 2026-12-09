# R-405 (PACK A, D56): 1893-94 and 1894-95 League core

Branch `ws/R-R-405`. Files: `seasons/1893-94/{season,history,squads}.json`, `seasons/1894-95/{season,history}.json`, `people.json` (42 new men), `proposed/era_events_R-405.json`.

## Sources
Wikipedia 1893-94 and 1894-95 Football League, FA Cup and test-match pages; Steve's Football Stats (First Division dates; its Second Division pages 404); playupliverpool.com (26 May 1893 AGM, Preston Chronicle transcript); Wikidata SPARQL P54 full statements (start year <= 1893, end year >= 1894 or open) for the 1893-94 men; Wikipedia 1893-94 Newcastle United, Newton Heath, West Bromwich Albion season pages and the Ironopolis page for named men.

## Done
- season.json x2: First/Second participants in table order, FA Cup `format` with real exemptions (22 of 32 both years), calendar (1893-94 opens 2 Sep 1893, no Christmas bar because matches were played on 25 Dec; 1894-95 opens 1 Sep 1894).
- history.json x2: final tables, cup finals, test matches, the May 1893 AGM with the printed vote (First Division 16 -> 20 motion lost 14-13; Liverpool and Ironopolis refused), the May 1894 AGM outcomes.
- 1893-94 squads: 20 of 31 clubs now have 11+ men that count as sourced.

## Gaps
- **May 1894 AGM**: day, place and all vote counts not found (playupliverpool has no report; Bury, Leicester and Burton Wanderers pages give the year only). Record is confidence `low`.
- 1893 re-election votes and Accrington/Bootle exits: no vote counts.
- 1894-95 last League day: not found (`closes` is a placeholder); Second Division match dates not read (Steve's pages 404).
- 1893-94 clubs still under 11: Darwen 0, Burton Swifts 0, Rotherham Town 0 (no squad record at all), Northwich Victoria 2, Ironopolis 3, Newcastle United 4 (24 staged men are `placeholder` records, so they do not count), Grimsby 5, Walsall 5, Crewe 5, Nottingham Forest 8, Ardwick 9. Wikidata has no P54 spans for Darwen, Burton Swifts or Rotherham; no club history page read gave names.
- 1894-95 squads: not part of this batch's scope (1893-94 is the start season); 25 of 32 clubs under 11, 12 with no squad record.
- Wikidata rows skipped as ambiguous (same-name staged placeholders): John Murray (Blackburn), David Weir (Bolton), John Miller (Wednesday), William Dickson (Stoke), Johnny McMillan (Derby), Dennis Hodgetts (Villa), William Campbell (Newton Heath), Robert Roberts (Crewe), Jimmy Yates, William Mellor, John Brodie, Archie Bastock, Owen Williams, and Jack Gordon / Lachie Thomson / Walter Place (conflicting birth dates or two items).
- New men: country defaults to England (nationality not read); births are year-only where Wikidata shows 1 Jan; unknown births use 1865. `from` is derived at promotion from first squad season (SEASON_PACKS), no field added.
- `--pack-ready` only knows 1889-90..1892-93 and needs `docs/data/results_1893-94_first/second.csv`, `league_table_*` rows and `facup_1893-94.csv` (and the 1894-95 set) in `docs/data/`, plus `1893-94`/`1894-95` in `pack_ready.SEASONS` and `DIVISIONS` as two Leagues. With the members read from season.json instead, the only blockers left are the missing CSVs, 3 clubs without a squad record (Darwen, Burton Swifts, Rotherham Town) and 14 clubs not in core (all staged).
- Scottish professionalism 1893 is already staged (press-1893-sfa-professionalism-legalised); nothing new. Missing params: `league.secondDivisionClubs` 15/16 and `league.secondDivisionReElection` 3 from 1894, proposed in `proposed/era_events_R-405.json`.

## Next
1. Club-history pass for Darwen, Burton Swifts, Rotherham Town, Northwich, Ironopolis, Grimsby, Crewe, Walsall (Wikipedia club pages and local histories).
2. Reference CSVs for 1893-94 and 1894-95 (results, tables, FA Cup) so `--pack-ready` can reproduce the tables.
3. 1894-95 squads and the May 1894 AGM from newspaper transcripts.

## Fold (R-405, 2026-12-03)
- `incoming/R-405/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 42 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/era_events_R-405.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 6 new, 0 identical, 17 differing, 16 squads unioned
- `seasons/1894-95/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `middlesbrough-ironopolis` differs from the top-level record (top-level kept, sources/notes merged)
