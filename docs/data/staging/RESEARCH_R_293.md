# R-293: Rest of the world 2010-14 (partial)

Every page read through the fetch tool (en.wikipedia.org only; a small model summarised each page, long pages read with offsets). Model: R-267. Skipped by brief: 2014 World Cup qualifiers/matches, South American national-team matches, Turkey, Russia.

## Done (262 events, 23 new people; 13 squad men reused from staging)
- London 2012 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold Mexico 2-1 Brazil) with group tables; Mexico and Brazil squads with births and 2012 clubs as printed (people already staged were reused).
- AFCON 2012 (Zambia) and 2013 (Nigeria): every match, group tables, final standings. Asian Cup 2011 (Japan): every match, tables, medal positions. Gold Cups 2011 (Mexico) and 2013 (United States): every match, tables, standings.
- AFC Champions League finals 2010-14 with both XIs, subs, cards and managers (2013 and 2014 both legs). CAF Champions League finals 2010-14 both legs plus semi-final legs as printed. CONCACAF Champions League finals 2009-10 to 2013-14 as far as printed (no scorers on the pages).
- MLS 2010-14: conference tables (points verified in code) and the five MLS Cups with both XIs, subs, cards, managers.
- Liga MX Apertura 2010 to Clausura 2014: 8 tables (points verified), champions, finals aggregates where printed.
- J.League Division 1 2010-14, K League 2010-14, Chinese Super League 2010-14 final tables (points verified; the two 6-point CSL 2013 deductions as printed), A-League 2010-11 to 2013-14 ladders and the four Grand Finals with XIs.

## Gaps
- London 2012 final XIs, cards and substitutions: not printed on the en tournament page or the es tournament page (no other source reached); squads staged instead.
- AFCON, Asian Cup, Gold Cup line-ups and cards: not printed. AFCON 2012 Botswana-Guinea venue not printed; its attendance/referee line follows the Guinea scorers in a fragmentary read. AFCON 2013 Group B Ghana 3-0 (opponent and date not printed in the read): staged without naming the opponent, month-level date. Gold Cup 2013 USA-El Salvador QF date not printed (month-level).
- Gold Cup 2011: Costa Rica-Honduras QF scorers not assigned to a side by the page; Mexico-Guatemala partly cut off.
- CAF CL 2010/2012 semi-final second legs: printed scores do not match the aggregates in their order; quoted as printed. CONCACAF CL 2012-13 final score order likewise.
- MLS, Liga MX, K League playoffs/liguilla scores (bracket text unlabelled); Liga MX finals other than those printed; Clausura 2011 final inconsistent on the page (UNAM by the infobox).
- Israeli Premier League 2010-14 tables: not reached. Club pages with en + es histories for new clubs: not reached (no new clubs added). Wikidata births for the CL/MLS Cup/A-League Grand Final men: not reached (only the Olympic squads carry births, from the squads page).
- Table events with no printed final matchday carry `dateCertainty: season` and an approximate end-of-year or Grand Final date.

## Unsure
- Men reused where an id with the same name and birth year already existed (not verified to be the same man).
- MLS Cup 2012/2013/2014, AFC CL 2013/2014 and A-League Grand Final 2013/2014 line-up blocks were assigned to teams from managers/scorers because the page headings were out of order or misplaced.

## Next
1. Israeli Premier League 2010-11 to 2013-14 tables and champions; Wikidata births for the Champions League finals' and MLS Cup men.
2. Club pages en + es: Monterrey, Santos Laguna, Tigres UANL, Guangzhou Evergrande, Jeonbuk, Pohang, Western Sydney Wanderers, Brisbane Roar, Central Coast Mariners.
3. Liguilla and MLS playoff brackets from the individual playoff pages; CAF/AFC CL group stages.

## Fold (R-293, 2026-12-03)
- `incoming/R-293/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 262 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 22 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `danilo-1991` differs from the top-level record (top-level kept, sources/notes merged)
