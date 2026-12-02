# R-160: Western Europe 1950-51 to 1953-54 (France, Netherlands, Belgium, Portugal)

`python tools/data/staging.py validate --incoming R-160`: 0 errors. Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts
- events 56 (all `press`, news-only): 4 French Division 1 seasons with full tables (Nice 1951 and 1952, Reims 1953, Lille 1954), 4 Coupe de France finals with XIs, 4 Dutch championship rounds with tables, 1 neutral NBVB/KNVB professional-split event (founded 20 Dec 1953, merger signed 25 Nov 1954, joint league from 28 Nov 1954), 4 Belgian seasons with tables (Anderlecht 1951 and 1954, Racing FC de Liège 1952 and 1953) plus the Belgian Cup final of 6 June 1954, 4 Primeira Divisão seasons with tables (Sporting 1951-54), 4 Taça de Portugal finals with XIs, 27 internationals of France, Belgium, the Netherlands and Portugal.
- clubs 4 (OGC Nice, FC Nancy, US Valenciennes-Anzin, EVV Eindhoven; en + es histories); people 127 (Raymond Kopa as a person with en + es bio; 49 placeholders); squads 16 (final XIs: France in seasons 1950-51 to 1953-54, Portugal in calendar years 1951-54); 21 existing staged men reused, 0 existing records edited.
- All 16 tables checked in code: W+D+L = played, 2W+D = points, points in order, goals for = goals against (totals: France 1016, 1051, 962, 948; Netherlands 86, 51, 42, 48; Belgium 825, 873, 825, 822; Portugal 732, 706, 623, 683). No page row needed a correction.

## Sources read (fetch tool)
en Wikipedia: French Division 1 1950-51 to 1953-54, Netherlands Football League Championship 1950-51 to 1953-54, Belgian First Division 1950-51 to 1953-54, Primeira Divisão 1950-51 to 1953-54, 1951-54 Taça de Portugal finals, Belgian Cup, Eredivisie, OGC Nice, AS Nancy, Valenciennes FC, FC Eindhoven, Raymond Kopa, Portugal national team results (1940-1959; read to 1954). fr Wikipedia: Coupe de France 1950-51 to 1953-54 (XIs), Equipe de France en 1950-54, Equipe de Belgique en 1950-54, Coupe de Belgique 1953-54. nl Wikipedia: Nederlandse Beroeps Voetbalbond, match lists Netherlands v Sweden (two XIs), Finland, Norway, Denmark. Wikidata SPARQL (query.wikidata.org, fetch tool, batches under 1,900 characters, exact label + footballer occupation, the man's club list had to hold the club of his final, age 15-42 at the final checked in code).
Dead (404): en "Netherlands national football team results (1950-1959)", nl Nederlands voetbalelftal in 1952, nl "Lijst van voetbalinterlands Nederland (mannen)".

## Skipped on purpose
Every 1954 World Cup match, and (to be safe) the 1954 qualifiers (France v Luxembourg x2, Belgium v Finland and Sweden, Portugal v Austria); every match v England, Scotland, Wales, Northern Ireland, Ireland, Italy, Spain, West Germany, Austria or Switzerland. Belgium v Netherlands 1950, France v Belgium/Netherlands 1950 and Belgium v France 1950 were already staged.

## Conflicts and flags
- Coupe de France 1951: the page says Sunday (box) and Saturday (text) for 6 May 1951. Coaches 1952 and 1954 are not labelled on the pages; assigned by the order printed (1952 Andoire Nice / Gerard Bordeaux; 1954 Berry Nice / Roessler Marseille). Nancy 1953: coach Jacques Favre is also the goalkeeper in the XI.
- Taça de Portugal 1951-54: the en pages print the club headings mismatched to the lineups; every XI was assigned by the scorers (and managers), as the fetch tool also flagged. 1952 Sporting XI and 1954 Sporting XI are by scorers (Albano/Rola/Martins; Martins/Mendonca). Referees marked citation needed on the pages.
- 1952-05-22 Belgium v France: Mermans goal minute 28 (Belgium page) v 52 (France page); half-time 1-2 fits 28. 1951-10-27 Netherlands v Finland: venue Rotterdam (summary table) v Helsinki (match section). 1951-11-25 and 1951-04-15 scorers are surnames only.
- Level-on-points pairs are not tie-broken on the pages: Nice/Lille 41 (1951), Reims/Bordeaux 46 (1954), Anderlecht/Berchem 38 (1951), many Portuguese pairs (listed in each event).
- Wikidata matches that rest on a differing label: Lambertus De Harder = Wikidata "Bertus de Harder" (Bordeaux in his club list), Jose de Bastos = "Jose Bastos" (Benfica), Cor Van der Hart, Leo Cecchini (case/accent only). Rejected (club not in his list or an unrelated man): Ernest Nunge (only Lyon listed), Pacheco Nobre (only Academica listed), Fernando Mendonca (Deportivo), Jose Maria, Galileu Moura, Jose Miguel, Hector Cesar Gonzales (not found): placeholders. Year-only births where Wikidata gives two days or 1 January: Lorenzo, Cuissard, Leturgeon.
- `joaquim-pacheco-setubal-1865` (Setubal) is a different man from the new `joaquim-pacheco-1926` (Sporting 1952, Wikidata Q6206331); R-151 had listed the Sporting man as an unsure pair. `jose-maria-guimaraes-1865` and the Porto 1953 Jose Maria (`jose-maria-porto-1865`) and `pinto-de-almeida-belenenses-1865` and the Setubal Pinto de Almeida are kept apart on club.
- FC Nancy founding year is unsure (page: 1910 as Union sportive Frontiere; infobox 1967).
- Country on new people is the country of their club career.

## Gaps
- No France, Belgium or Portugal national XIs: the year pages print squad tables with unlabelled match columns, so none are staged; only the two Netherlands v Sweden XIs (nl list) are in the event notes. Dutch internationals against Switzerland/others excluded or not found (Olympic 1952 already staged); no Dutch top scorers; no Division 1 squads, no Coupe de France rounds before the final, no Taca rounds, no grounds (Colombes, Stade du Ray, Heysel, Jamor) staged: no page read gave coordinates and capacities for the period.
- The Belgian Cup final 1954 score and venue (page cut off), the NBVB final table, Primeira Divisao top scorers, Division 2 champions.

## Next
1. Grounds: Stade Yves-du-Manoir (Colombes), Stade du Ray, Heysel (1930), Estadio Nacional do Jamor with coordinates and capacities.
2. Division 1 squads 1950-54 (Reims of Kopa/Batteux, Nice, Lille) and Coupe de France earlier rounds from the fr season pages.
3. Per-match pages for France, Belgium and Portugal internationals 1950-54 to get XIs (match lists on the federation or per-match pages), and Dutch matches v other opponents 1950-54.

## Fold (R-160, 2026-12-02)
- `incoming/R-160/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 56 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 127 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950-51/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951-52/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1951/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952-53/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953-54/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1953/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1954/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
