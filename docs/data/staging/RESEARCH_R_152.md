# R-152: USA, Mexico, Cuba, Costa Rica and the CCCF 1900-50

Validated: `python tools/data/staging.py validate --incoming R-152` -> 0 errors.

## Counts
- events 135 (all `press`, news-only): USFA founding (5 Apr 1913) and FIFA membership (1913-14), the American Football Association's end (1924); National Challenge Cup finals 1914-15 to 1949-50 as one list (36 finals with scores and venues); American Soccer League founding (7 May 1921), champions list 1921-33, season events with tables for 1921-22 to 1926-27, the 1928-29 halves, Fall 1929, and champions-only events for 1927-28 and 1930; the 'soccer war' (24 Sep 1928); second ASL founding with divisional champions 1933-44 and champions 1944-50; Mexico: Liga Mexicana amateur league (founded 19 Oct 1902, champions and runners-up to 1920), Primera Fuerza (founded 28 Aug 1922, champions to 1942-43), FMF 1927, Copa México finals 1932-33 to 1949-50, Parque Asturias (opened 1 Mar 1936), Parque Necaxa (14 Sep 1930), the professional Liga Mayor (1943-44 table and the 16 Apr 1944 play-off; seven season events with full tables to 1949-50), the 1950 withdrawals; Cuba champions 1912-50; Costa Rica federation (13 Jun 1921) and champions 1921-50; the CCCF Championship 1941, 1943, 1946 and 1948 (4 table events and all 57 matches with referees where printed and scorers); 33 internationals of the United States and Mexico not already staged (no XIs, see gaps).
- clubs 9 (Fall River F.C. Marksmen, Bethlehem Steel, Real Club España, Asturias, Necaxa, Atlante, León, Saprissa, Alajuelense), en + es histories for all; grounds 4 (Parque Asturias, Parque Necaxa, Mark's Stadium, Bethlehem Steel Athletic Field); people 7 (6 with a Wikidata birth: Archie Stark, Harold Brittan, Davey Brown, Andy Stevens, Adalberto López, Carlos Humberto Toledo; Jaime Meza a placeholder), en + es histories for Stark and Brittan.
- Reused staged ids (not re-staged): Billy Gonsalves, Bert Patenaude, Tom Florie, Isidro Lángara, Horacio Casarín, Ricardo Saprissa, Ernst Pauler, Alex Jackson (1905), Luis Pérez (1906), Hilario López (1907), Julio Lores (1908); clubs Club América and Guadalajara already staged and left alone.

## Checks done in code
- All four CCCF tables equal the tables computed from the 57 staged match scores (P, W, D, L, GF, GA, Pts for every team).
- All seven Mexican professional tables: every row W+D+L = P and 2W+D = Pts; only 1945-46 fails a column sum (wins 206 v losses 208), left as printed.
- ASL tables: the page prints W L D for 1926-27, 1928-29 (both halves) and Fall 1929 (converted to W D L here; the order was found by testing 2W+D = Pts). Remaining page errors are left as printed and listed in each event (1921-22 and 1922-23 Harrison S.C. row; 1924-25 Philadelphia 8 pts v 10, goals 906:907; 1926-27 two rows and goal sums). 1925-26 (percentage-based, four bad rows), 1927-28 and 1930 do not reconcile, so no rows are staged for them.

## Sources read (fetch tool, no bot check or refusal)
en Wikipedia: U.S. Open Cup and List of U.S. Open Cup finals, American Soccer League 1921-33 and 1933-83, ASL season pages 1921-22, 1922-23, 1923-24, 1924-25, 1925-26, 1926-27, 1927-28, 1928-29, Fall 1929, 1930, United States Soccer Federation, American Football Association (1884-1924), Fall River Marksmen and Fall River F.C. (1931-32), Bethlehem Steel F.C., Liga Mexicana de Football Amateur Association, Primera Fuerza, Copa México, the 1943-44 to 1949-50 Mexican Primera División seasons, List of Mexican football champions, Real Club España, CF Asturias, Parque Asturias, Club Necaxa, Atlante F.C., Club León, Cuba's Campeonato Nacional (list), Liga FPD, Deportivo Saprissa, L.D. Alajuelense, CCCF Championship and its 1941, 1943, 1946, 1948 pages, the US and Mexico results pages; Wikidata SPARQL (one batch of 12 names, under 1000 characters).
All pages were read through the fetch tool's summary of the page, which can slip on columns (it did on the ASL W/D/L order); everything staged was therefore checked in code where a check exists.
Dead (404): Soccer_War_(United_States), Real_Club_España_(Mexico), Asturias_F.C._(Mexico), C.F._Asturias, Club_Atlante_F.C., Cuban_National_Championship_(football), Costa Rica/Cuba results pages, Club_Deportivo_Herediano.

## Conflicts and unsure
- Soccer-war date: league page 27 September, 1928-29 page 24 September 1928; footnotes give both 1928 and 1929 (24 Sep 1928 used).
- USA v Ireland 1924: results page 16 June (Dublin), the staged event 12 June.
- Mexico v USA third match 1937: US page 26 Sep, Mexico page 25 Sep; the 1947 NAFC Mexico v Cuba is printed 17 July (Mexico page only).
- 1946 CCCF top scorer: Toledo (edition page) v Jaime Meza (CCCF page). 1943 CCCF title unresolved on the page (El Salvador v void).
- León 1947-48: the honours table says champion, the club narrative says it lost a tiebreaker; the season page has León champion after a play-off v Oro. Necaxa founding place (Mexico City v Puebla). Asturias dissolved 1950 v 1996. Mexico Atlante 1916 'Sinaloa' founding date taken from its page.
- Juan Carreño has two Wikidata births (1907-08-14 and 1909-08-14): not staged. Carlos Humberto Toledo (Guatemala) is not the Toledo who scored for El Salvador in 1941 (the page does not say).

## Gaps
- No XIs for any international: the US, Mexico and Honduras/El Salvador results pages and the CCCF pages print none (separate CCCF squads articles exist and were not read). Cuba and Costa Rica internationals other than the CCCF were not found. US and Mexico World Cup and Olympic matches are staged by earlier batches and were skipped, as were the 1934 and 1949 qualifiers.
- No ASL tables for 1927-28, 1930, 1931-33; no Cup final dates; no Mexican amateur-era tables (only champions); Copa México 1941-42 and Primera Fuerza finals scores thin; Herediano, Cartaginés, La Libertad, Pachuca, Reforma, Juventud Asturiana, Centro Gallego, Real Iberia not staged as clubs (Herediano page 404).
- Coordinates: only Parque Asturias prints them (in the notes). Mark's Stadium has no opening date or coordinates; Parque España and Estadio Nacional (San José) were not read.
- No squads: no page read names a club's players for a season.

## Next
1. CCCF squads articles (1941, 1943, 1946, 1948), the USA's 1916-1950 line-ups (US Soccer archives or RSSSF if reachable) and the Cuba/Costa Rica/Mexico internationals of the 1920s-40s.
2. Mexican amateur-era Primera Fuerza tables (RSSSF) and Copa México finals dates; Cuba's Real Iberia, Juventud Asturiana, Centro Gallego; Costa Rica's Herediano, Cartaginés, La Libertad (try es.wikipedia).
3. ASL 1927-28, 1930-33 tables and the second-ASL seasons; Wikidata births for the rest of the ASL top scorers (Nilsen, Nehadoma, Best, Paterson, McIntyre).

## Fold (R-152, 2026-12-02)
- `incoming/R-152/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 135 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
