# R-180: Continental gaps 1962-63 to 1965-66 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-180`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts
- `era/events.json` 83 (all `press`, news-only): 54 league-season events with the full table in the note (Austria Staatsliga A 1962-63..65-66; Hungary 1962-63, the 1963 half-season, 1964, 1965, 1966; Switzerland; Yugoslavia; USSR 1963-66; Czechoslovakia; Poland; Romania 1963-64..65-66; Bulgaria; DDR-Oberliga; Sweden 1962-66; Denmark 1962-66; Norway 1963-66), each table checked in code (W+D+L, 2W+D, order, wins = losses, GF = GA); 20 Cup Winners' Cup (12) and Fairs Cup (8) round events (ties v British/Irish clubs, Albania and Cyprus skipped); Taca de Portugal finals 1963-66 and Coupe de France finals 1963-66 (scores, scorers, venues, referees; no XIs printed); the 1966 Cup Winners' Cup final, Borussia Dortmund 2-1 Liverpool, with both XIs (asked for explicitly although v England).
- `people.json` 7 new men (Dortmund XI of the 1966 final), all with a Wikidata birth (exact label, footballer, club list holds Borussia Dortmund).
- `seasons/1965-66/squads.json` 2 entries (the two XIs of the 1966 final); `clubs.json` 1 (Gornik Zabrze); `text/en` + `text/es` history for it.

## Table checks
All tables pass except what the pages themselves print: Hungary 1963 (goals for 237 v against 246); Yugoslavia 1965-66 (points deductions for Zeljeznicar 6, Hajduk 5, Tresnjevka 5) and Czechoslovakia 1964-65 (Sparta -2): named in the notes.

## Unsure
- Cup tie lists were read through a page summary of 100,000-character chunks: scores are `unverified`; several Fairs 1965-66 aggregates (Bordeaux-Sporting, PAOK-Wiener Sport-Club, Red Star-Fiorentina) and Fairs 1963-64 ties are as printed and flagged. The Fairs 1965-66 second round was left out (the summary gave inconsistent figures, e.g. Valencia v Basel). Fairs rounds 1962-63..64-65 from the round of 16 on were not read (the second chunk of each page).
- `paul-borussia-dortmund-1865` (R-176) is probably the new `wolfgang-paul-1940`; `hans-sturm-1935` is not `wilhelm-sturm-1940`. Not merged.
- `victor-benitez-1935` v `victor-benitez-1936`: no page read that settles it; no dedupe proposed.

## Gaps
- USSR 1962 (two-stage table) and Romania 1962-63 (27 games, Viitorul dissolved) not staged; Norway has no 1962 table (league began 1963 in the page's form).
- No XIs for the Taca de Portugal and Coupe de France finals (pages print none). Dinamo Zagreb already had a record; no other club with 3+ staged men and no record was checked.
- Fairs Cup quarter-final ties and the Cup Winners' Cup 1962-63 second legs' dates for several ties not printed.

## Next
1. Fairs Cup 1962-65 round-of-16 and later non-British ties; Fairs 1965-66 second round re-read.
2. Club records for Koln, Dukla (exists), Penarol, Ferencvaros squads; Wikidata births for the European Cup 1963-66 placeholders.
3. USSR 1962 and Romania 1962-63 tables; Greek, Turkish, Dutch and Belgian full tables 1962-66.

## Fold (R-180, 2026-12-02)
- `incoming/R-180/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 83 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 4 new, 0 identical, 3 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `lothar-emmerich-1941` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sigfried-held-1942` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wolfgang-paul-1940` differs from the top-level record (top-level kept, sources/notes merged)
