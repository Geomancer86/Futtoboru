# R-52: Uruguay 4 (R-48 Spanish fix, six Montevideo clubs, Segunda and cups 1903-1914, births)

## Counts (incoming/R-52)
- `proposed/es_history_fixes.json`: 6 corrected full es entries (river-plate-fc-montevideo, dublin-montevideo, bristol-montevideo, central-football-club-montevideo, reformers-montevideo, libertad-montevideo) as {kind, id, text}; same content as R-48 with accents and enye. The PM applies them over `text/es/history.json`.
- clubs 6 (colon, oriental, universal, independencia, french, intrepido; all `-montevideo`), en + es history for each (proper orthography).
- events 29, news-only: Segunda champions 1903 and 1905-1914 (11), Copa de Honor Cousenier 1905-09 and 1911-13 (8), Uruguayan Copa de Honor 1905-1914 (10).
- staging corrections 2 (Federico Crocker born 8 Jul 1889, Montevideo; placeholder to unverified).

## Sources read
Worked: es Wikipedia Colon Football Club, Oriental Football Club, Universal Football Club; en Wikipedia Colon F.C., Uruguayan Segunda Division (1903-1914), Copa de Honor Cousenier, Copa de Honor (Uruguay); RSSSF sacups/arguruhonor.html (Cousenier finals with dates) and tablesu/uruhoncuphist.html (Honor 1905, 1906, 1913, 1914 only); pl Wikipedia Federico Crocker, Juan Carlos Bertone, category of Uruguay internationals; es Wikipedia Juan Carlos Bertone.
Dead or empty: es pages for Colon (as Club Colon), French, Intrepido, Independencia (the es title is a different, Brazilian-border club), Segunda Division list; RSSSF Uruguay international player list (404); es "Anexo" of national-team players (404). national-football-teams.com appeared in search results and was not used (bot check, dead source).

## Segunda 1903-1914 (en Wikipedia, list only)
1903 River Plate, 1904 not held (civil war), 1905 River Plate, 1906 River Plate, 1907 Bristol, 1908 Central, 1909 CURCC B, 1910 Nacional B (reserves), 1911 Universal, 1912 Reformers, 1913 Independencia, 1914 Defensor (Defensor Sporting). No finals, runners-up or dates exist online. Conflict: en Wikipedia's Colon page lists a Segunda 1908 title; the Segunda list says Central 1908.

## Cups
- Cousenier (RSSSF dates): 1905 Nacional 3-2 Alumni (10 Sep); 1906 Alumni 2-2 Nacional (16 Sep), replay 3-1 (14 Oct); 1907 Belgrano Athletic 2-1 CURCC aet (20 Oct); 1908 Wanderers 2-0 Quilmes (11 Oct); 1909 CURCC 4-2 San Isidro (17 Oct); 1910 not held; 1911 CURCC 2-0 Newell's; 1912 River Plate 2-1 Racing; 1913 Racing v Nacional 1-1 then 3-2 replay (replay scorers not labelled); 1914 Nacional 1-0 Penarol (6 Dec) was Uruguay-only, not counted by Wikipedia.
- Uruguayan Copa de Honor: 1905 Nacional 5-3 Wanderers (3 Sep); 1906 Nacional 0-0 and 1-0 CURCC (15 Jul, 9 Sep); 1907 CURCC; 1908 Wanderers (Nacional runner-up); 1909 CURCC; 1910 Wanderers (Central runner-up); 1911 CURCC; 1912 River Plate; 1913 Nacional 1-0 Wanderers (2 Nov, Gorga/Gorla 85); 1914 Nacional 1-0 Penarol (6 Dec). 1907-1912 have no scores or dates online (RSSSF page lacks them).
- Dates not found are 31 Dec of the year with `dateCertainty` year.

## Births
Only Federico Crocker found (pl Wikipedia, born 1889-07-08 Montevideo, Dublin, 2 caps, debut 4 Oct 1908 v Argentina). Juan Carlos Bertone has pl/es pages (Wanderers 1906-11, 11 caps, d. 1938) with no birth. Santiago Raymonda's pages are a 1979 Argentine, not him. The pl category of Uruguay internationals has no page for Frommel, Pineyro, Fernandez de la Sierra, Panizzi, Ribeiro, Manito, Zapican, Crossley, Cibils, Lourtet, Sanz, Rincon, Carbone, Arimalo, Nebel, Pigni, Peixoto, Gorla, Zumaran, Zuazu, Cantury, Marques Castro, Cavallotti, Quaglia, Canavessi, Ronzoni, Demarchi. Seoane: pl has Arturo Seoane (not checked against the staged Pedro Seoane). pl also has a Canavesi (Adhemar) and Antonio Marques Castro, possible spellings of staged Canavessi and Carlos Marques Castro: unsure, not applied.
RSSSF has no Uruguay early-international player list online, and 11v11/national-football-teams carry no sourced births for these men.

## Unsure
- Colon founding place ("several versions"); Segunda 1908 Colon v Central; Universal 1913 position (tied on 10 with Reformers).
- French, Intrepido, Independencia: table-only records, nothing else found anywhere.

## Next
1. Uruguay 5: Nacional "Historia" and Penarol history pages for 1906-14 line-ups; Uruguay national team 1906-1914 matches with XIs (albicelestes, already used for Argentina side) to give the Uruguayan men dates.
2. Copa Competencia 1905-1914 finals (rsssf.org/tablesu/uru-ccomp<year>.html pages exist).
3. Liga Uruguaya 1906-14 top scorers and Montevideo census for the placeholders.

## Fold (R-52, 2026-12-01)
- `incoming/R-52/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/es_history_fixes.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
