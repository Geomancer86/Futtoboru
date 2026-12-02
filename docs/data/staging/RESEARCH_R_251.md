# R-251: Rest of the world 1998-2002 (partial)

Validated: `python tools/data/staging.py validate --incoming R-251` -> 0 errors. Skipped by brief: every 2002 World Cup qualifier/match, every South American national-team match (Gold Cup 2000 Colombia/Peru incl. the final, Gold Cup 2002 Ecuador), Turkey (R-246). All pages read through the fetch tool (a model's read of each page); names as printed, accents dropped in event notes.

## Counts
- events ~419 (all `press`, news-only), people 34 new Olympic squad men + 17 final-XI men (Wikidata births for 19 Corinthians/Vasco men), 1 staging correction (placeholder birth).
- Sydney 2000 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold), group tables, standings; gold medal match Spain 2-2 Cameroon (5-3 pens) with both XIs, subs, managers; birth/club of all 22 Spain and 19 Cameroon squad men (squads page, ids in the final's event).
- AFCON 2000 (32 matches, penalties of the third-place match and final) and 2002 (32 matches, final with both XIs from the final page), Asian Cup 2000 (26 matches; final has no line-ups on the page), Gold Cups 2000 and 2002 (all matches without a South American side). Group tables recomputed in code from the staged matches: all agree with the printed ones.
- 2000 FIFA Club World Championship: all 13 matches + final (Corinthians v Vasco, 0-0, 4-3 pens, XIs and cards), 19 men with Wikidata births (exact label + Corinthians/Vasco in the club list, enwiki article cited), 9 placeholders (Indio, Kleber, Marcelinho, Paulo Miranda, Gilberto, Amaral, Felipe, Alex Oliveira, Donizete); corrections give births to staged 1865 placeholders.
- MLS 1999-2002: regular-season tables (checks pass), every playoff match, the four MLS Cups with both XIs, U.S. Open Cup finals 1999-2002 (MLS 1998 and the Open Cup 1998 were already staged by R-237).
- Mexico Primera: Invierno 1998 to Verano 2002 (8 tournaments): all group tables (Invierno 2000 and Verano 2002 totals do not balance as printed; noted), every liguilla match, champions.
- J.League 1999-2002: championship legs, stage winners and notes; K League 1998-2002 champions; CAF Champions League finals 1998-2002 (both legs); Asian Club Championship finals 1998-99 to 2001-02; Israeli champions 1998-99 to 2001-02.

## Conflicts and unsure
- Olympic: Spain no. 14 Amaya's name was cut off on the squads page read (birth/club taken with the match page's name); the Chile goal by Olarra is not marked own goal on the page.
- Gold Cup 2000 final date printed as 7 Feb on the page (outside the tournament window); AFCON 2002 final date 10 Feb vs 13 Feb inside the final page; AFCON 2002 final line-up headings swapped on the page (assigned by manager).
- MLS 2002 playoff listing is ambiguous (series scored in points; sudden-death row without date); MLS Cup 2001 and 2002 line-up tables were misaligned, assigned by manager/goalkeeper.
- Mexico: several scorers unlabelled by side; Verano 1999 second-leg final goals unattributed.
- Edilson (Corinthians) Wikidata 1970-09-17 but the cited enwiki title says born 1971.
- J.League overall tables 1999-2001 are internally inconsistent on the page and were not staged.

## Gaps (not done, source ceiling or time)
- J.League 1998 (page 404) and full J.League/K League tables; K League tables and playoffs; Israeli league tables (1998-99 page 404); Gold Cup matches with South American sides; Asian Cup 2000 final XIs.
- Clubs new to staging with en + es histories (none added this batch); births for MLS Cup, AFCON 2002 final and Mexican men.
- US Open Cup 1999-2002 dates/scorers; African/Asian Cup Winners' Cups and CAF Cup.

## Next
1. Club pages (en + es) for Corinthians, Vasco da Gama, Necaxa, Pachuca, Toluca, Santos Laguna, Morelia, Kashima, Shimizu, Suwon, Seongnam, Hearts of Oak, Raja and the MLS clubs not staged, then births for MLS Cup XIs via Wikidata.
2. J.League and K League full tables, Emperor's Cup, Israeli tables.
3. AFCON/Asian Cup squads pages for births of the finalists.

## Fold (R-251, 2026-12-02)
- `incoming/R-251/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 419 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 51 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
