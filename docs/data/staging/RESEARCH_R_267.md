# R-267: Rest of the world 2006-10 (partial)

Validated: `python tools/data/staging.py validate --incoming R-267` -> 0 errors. Every page read through the fetch tool (a small model's read of each en.wikipedia page); names as printed (accents kept in notes, dropped in ids). Skipped by brief: 2010 World Cup qualifiers/matches, South American national-team matches (no Gold Cup 2007/2009 match involved a South American side), Turkey, Russia.

## Done (254 events, 49 people)
- Beijing 2008 Olympic men's football: all 32 matches (24 group, 4 QF, 2 SF, bronze, gold Argentina 1-0 Nigeria, Di Maria 58') with group tables; Argentina and Nigeria squads (births and clubs as printed on the squads page; men already staged reused, Riquelme's birth already staged).
- AFCON 2008 (Egypt champions; all 32 matches), AFCON 2010 (Egypt; the 29 matches played, Togo's cancelled matches and the bus attack in one neutral line as the page prints it), Asian Cup 2007 (Iraq; all 32 matches), Gold Cups 2007 (all 25 matches) and 2009 (all 25 played matches). Final-standings events for each.
- AFC and CAF Champions League 2007-10: finals and semi-finals as far as the pages print them.
- MLS 2007-10: conference tables (points verified), the four MLS Cups with both XIs, subs, cards, managers; Beckham's LA Galaxy move (announced 11 Jan 2007; effective 11 July or 1 July 2007: the page conflicts).
- Mexico: Apertura 2006, Clausura 2007, Apertura 2007, Clausura 2008 with tables (points verified in code) and every liguilla tie; Apertura 2008 to Bicentenario 2010: tables, champions, final aggregates as printed.
- J.League 2007-10 final tables (verified), K League 2007-10 tables and champions, A-League 2006-07 to 2009-10 ladders and the four Grand Finals with XIs, Israeli Premier League 2006-07 to 2008-09 tables and 2009-10 champions.
- Births: men of the MLS Cup 2009 XIs/benches via Wikidata (full club statements, club check passed).

## Gaps
- Beijing final XIs not printed on en/es Wikipedia (finalists' squads staged instead).
- AFCON/Asian Cup/Gold Cup/Beijing line-ups and cards not printed. AFCON 2008 Tunisia-Angola referee's country cut off. Gold Cup 2009 semi-final Costa Rica-Mexico: scorers, venue, referee not printed.
- MLS playoffs 2007-10 scores (brackets unlabelled); MLS Cup births other than 2009.
- Mexico liguilla ties for Apertura 2008 onwards; K League playoff scores; A-League finals series scores; Israeli 2009-10 middle/bottom tables; AFC CL 2008-10 semi-final details.
- Club pages with en + es histories for new clubs: not reached; no new clubs.

## Unsure
- Men reused where an id with the same stem and birth year already existed in staging (not verified to be the same man, e.g. Andy Williams 1977).
- MLS Cup / A-League Grand Final line-up blocks were assigned to teams by the fetch read through managers and scorers (page headings out of order).

## Next
1. Wikidata births for MLS Cup 2007/2008/2010 and A-League Grand Final men; club pages en + es (Pachuca, Toluca, Monterrey, Jeonbuk, Seongnam, Sydney FC, Melbourne Victory, Urawa, Gamba Osaka, Etoile du Sahel, TP Mazembe).
2. MLS playoffs 2007-10, Mexican liguilla 2008-09 to 2009-10, K League playoffs, A-League finals series pages.
3. CONCACAF Champions League 2007-10, Israeli 2009-10 playoff tables.

## Fold (R-267, 2026-12-02)
- `incoming/R-267/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 254 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
