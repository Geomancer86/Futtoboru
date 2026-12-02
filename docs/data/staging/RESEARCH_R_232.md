# R-232: South America 1995-98 (Libertadores, Intercontinental, Supercopa, CONMEBOL, Recopa, Mercosur, Copa América 1995 and 1997, Argentine and Brazilian leagues)

Validated: `python tools/data/staging.py validate --incoming R-232` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en Wikipedia: 1995-98 Copa Libertadores (season and Finals pages), 1995-98 Intercontinental Cup, 1995-97 Supercopa Libertadores, Copa CONMEBOL, Recopa Sudamericana (first 100,000 characters), 1998 Copa Mercosur, 1995 and 1997 Copa América, 1995-96 to 1998-99 Argentine Primera División, 1995-98 Campeonato Brasileiro Série A. es Wikipedia: Copa Libertadores 1995 (group matches with dates and venues), 1996 (group matches), 1997 (groups), 1998 (pre-group and groups). The fetch tool returns a model summary of each page, not raw text; every table was recomputed in code (3 points a win in this era).
Skipped as briefed: every 1998 World Cup qualifier and match, every tie with a European club except the Intercontinental Cup.

## Counts (incoming/R-232)
- events 98: Libertadores champion events 1995-98 (every group match, groups recomputed, every knock-out tie with legs; 1998 pre-Libertadores group) plus 8 final-leg events with both XIs; 4 Intercontinental Cup events (Tokyo, both XIs, referees, cards, shoot-outs); Supercopa 1995, 1996, 1997 (ties, 1996-97 final legs), Copa CONMEBOL 1995 and 1996, Recopa 1995-98 (lines only), Copa Mercosur 1998 (final legs, play-off, champion); Copa América 1995 and 1997 (26 matches each with scorers, venues, attendances, referees) plus 2 champion events with recomputed group tables; Argentina Apertura/Clausura 1995-98 (5 full tables, 2 top-three lines); Brasileiro 1995-98 (tables of 1996, 1997, 1998; 1995 champions only).
- people 190 new placeholders (1865, nationality = club country, not printed); men reuse a staged or core id by unique name. squads 1995-98: three clubs per season at most (XI clubs of the finals and Intercontinental Cups).

## Checks in code
- All 25 Libertadores group tables 1995-98 and all 6 Copa América group tables equal the printed standings (points 3-1-0, GF, GA); the 1998 pre-Libertadores table too. 1995 Group 1: the English page table (River Plate 11:6, Independiente 8:8, Cerro 12 against) disagrees with every match list; the Spanish page match list and table (11:3, 5:7, 13 against) agree and are used.
- Knock-out aggregates equal the printed legs in all Libertadores and Supercopa ties.
- Supercopa 1996 group of three: the printed points (Racing 6, Argentinos Juniors 1) differ from the match list as read (5 and 3); kept as read, flagged in the event.
- Argentina: 1995 Apertura sum GF 455 against GA 459 (Huracán shows 20 played), as printed; Brasileiro 1996 Coritiba 29 points (3W+D = 30) and 1997 Atlético Paranaense 28 (5 points deducted per the page).

## Conflicts and unsure
- 1995 Libertadores final: attendance 48,500 / 54,200 and 52,000 / 49,000, first goal minute 26' / 35' between the season and Finals pages; both kept in the events. 1996 final first-leg goal 26' (narrative implies about 24').
- Libertadores 1996 group 1: English page ambiguous; Spanish page list used (table recomputed equal).
- Copa Mercosur 1998: the legs (2-1 and 3-1) give Palmeiras 4-3 on aggregate, yet a play-off is listed; staged as printed, unexplained.
- Copa América 1997 Brazil 3-2 Mexico: the scorer Romero (own goal) is credited to Colombia on the page; staged as printed. 1995 and 1997 final line-ups are not printed on the pages read.
- Recopa pages: no dates; 1997 and 1998 teams and scores not printed (page cut at 100,000 of 120,993 characters). Copa CONMEBOL and Supercopa 1995: no dates or scorers, year-end placeholders.
- 1998 Brasileiro quarter-final legs of Santos-Sport and Corinthians-Grêmio do not add to the printed aggregates.
- Two ids exist for Sporting Cristal in staging (`sporting-cristal`, `sporting-cristal-lima`); squads here use `sporting-cristal-lima`: merge pair for the PM.

## Gaps (not reached in the time budget)
- Part 3 other leagues: Brasileiro 1995 tables, Paulista, Carioca, Uruguay, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela champions 1995-98; Argentina 1997 Apertura and 1998 Clausura full tables.
- Part 4: no club pages read (clubs new to staging: Trujillanos, ESPOLI, Atlético Bucaramanga, Minervén, Mineros de Guayana, Guabirá, Deportivo Cali, Atlético Zulia and others); no Wikidata birth batches for the 190 placeholders.
- Supercopa 1997 preliminary rounds and group; Libertadores 1997 and 1998 knock-out dates (Spanish pages cut at 100,000 characters).

## Next (ideas)
1. Other league champions 1995-98 with tables from es/pt season pages; Brasileiro 1995 tables.
2. Club pages (en + es, pt) for the unstaged Libertadores clubs; Wikidata births for the finals and Intercontinental XIs.
3. Copa América 1995/1997 line-ups from es pages; Libertadores 1997/1998 knock-out dates from es pages beyond 100,000 characters.

## Fold (R-232, 2026-12-02)
- `incoming/R-232/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 98 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 189 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1995/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1996/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1997/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1998/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `emerson-1865` differs from the top-level record (top-level kept, sources/notes merged)
