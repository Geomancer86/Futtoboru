# R-237: Rest of the world 1994-98 (partial)

Validated: `python tools/data/staging.py validate --incoming R-237` -> 0 errors. South American clubs and national sides and every 1998 World Cup qualifier/match were skipped; Brazil's Gold Cup matches are left to the South American lane (only the 1996 final and the 1998 semi-final, both Mexico or US matches, are staged, as one entry each).

## Counts
- events 295 (all `press`, news-only), people 45 (36 new + 9 Wikidata births), clubs 5 (en + es histories).
  - Atlanta 1996 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold) + final standings with group tables recomputed in code (agree with printed points and goals); gold medal match carries both XIs, substitutes, managers. Women's tournament as 4 entries (final, bronze, semi-finals, standings); group games not read. Squads/births of Nigeria and Argentina (36 men, from the squads page).
  - AFCON 1996 (29 matches, 3 points a win, Nigeria's withdrawal noted) and 1998 (all 32 matches); AFC Asian Cup 1996 (all 26 matches, final with both XIs); Gold Cup 1996 and 1998 (non-Brazil matches). Group tables agree with the printed ones in every AFCON and Asian Cup group.
  - MLS 1996-98: regular-season tables (W+SOW+L = GP, Pts = 3W+SOW, GF = GA, all pass), every playoff match, MLS Cups with XIs and managers; U.S. Open Cup finals 1994-98 (no dates or scorers on the page).
  - Mexico Primera 1994-95 to 1997-98: six group-table events (W+D+L = P, points, GF = GA all pass) and every liguilla tie with both legs.
  - J.League 1994-98 stage tables / league table (checks pass) and every Suntory Championship leg; K League champions; CAF Champions Cup finals 1994-98; Asian Club Championship 1994-95 to 1997-98 finals rounds; Turkish 1.Lig and Israeli Liga Leumit tables 1994-98 (checks pass).
- clubs: D.C. United, Chicago Fire (`chicago-fire-mls`), Jubilo Iwata, Orlando Pirates, ASEC Mimosas.

## Sources read (fetch tool)
en.wikipedia pages for each tournament/season named above, MLS Cup 1996/97/98 pages, List of U.S. Open Cup finals, club pages for the five clubs, query.wikidata.org SPARQL (one batch under 2000 characters). 404: `1997_African_Cup_of_Champions_Clubs`, `1998_...` (the CAF Champions League titles worked).

## Conflicts and unsure
- The fetch tool returns a model's read of each page. MLS Cup XIs: the pages' line-up headings were swapped or misplaced; blocks were assigned by names, goals and substitutions. MLS Cup 1996: Sanneh's goal 72' vs 73' between two pages (both noted).
- Olympic 1996 Mexico v Nigeria: the score (0-2) came from the first read; the second read showed only the Nigeria scorers. The page's printed overall ranking (Nigeria 15 pts, Brazil 12 at third) does not follow the medal order; only medals staged.
- Mexico: several scorer-side attributions are unlabeled on the pages and are marked as such; Verano 1997 Group 1 row 1 (Toros Neza) came from an earlier read; the 1998 Verano final's Necaxa entries (Montes de Oca 1', Aguinaga 2') may be own goals (page silent).
- J.League: the 1996 `Suntory Final Series` has no detail on the page.
- Event dates for season tables and unprinted finals are placeholders with year certainty.

## Gaps (not done)
- Women's Olympic group matches; Asian Cup 1996 and AFCON squads/births; XIs for matches other than the finals named above.
- Emperor's Cup, Asian Cup Winners' Cup, CAF Cup Winners' Cup, Turkish Cup, Israeli State Cup finals; K League tables and finals details; US Open Cup dates/scorers; Mexico Copa/regular-season matches.
- Clubs new to staging without a page read (Urawa, Cerezo, Kashiwa, Vissel, Kyoto, Avispa, Consadole, JEF, Bellmare, Verdy, Toros Neza, Pachuca, Celaya, Morelia, Veracruz, Suwon, Ilhwa, Persepolis, Al-Nassr, Dalian ...).
- Births for the Olympic final's non-squad men and the MLS/Mexican XIs beyond nine players.

## Next
1. Club pages and en + es histories for the clubs listed above (Wikipedia club pages), then Wikidata births for the MLS Cup and Olympic-final men.
2. Emperor's Cup 1994-98, K League season tables, Turkish Cup, Israeli State Cup, CAF/Asian Cup Winners' Cups.
3. AFCON 1996/98, Asian Cup 1996 and Gold Cup squads pages for births.

## Fold (R-237, 2026-12-02)
- `incoming/R-237/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 295 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 31 new, 0 identical, 14 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `uche-okechukwu-1967` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `emmanuel-amunike-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jay-jay-okocha-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `victor-ikpeba-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `daniel-amokachi-1972` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sunday-oliseh-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jose-chamot-1969` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `javier-zanetti-1973` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `roberto-sensini-1966` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `diego-simeone-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ariel-ortega-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jaime-moreno-1974` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `marco-etcheverry-1970` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `carlos-valderrama-1961` differs from the top-level record (top-level kept, sources/notes merged)
