# R-555 (PACK C, D56): new countries 1905-15, gaps in the country's own language

Branch `ws/R-R-555`, 2026-12-04. Fetch tool only (es/pt/ru/sv/da/fi Wikipedia, one en page for Finland). No dead site touched; web search not used. Pages were read by a small summarising model, so every event is `unverified`. Before writing, staged events 1905-15 per country were listed by script (chile 4, mexico 8, russia 7, portugal 0, peru 0 at the start) and every new id was checked against the staged ids.

## Staged: `era/events.json` (79 press events, no clubs, no people)
- Chile Santiago association (Asociación de Football de Santiago) 1905-15: 11 (1906 not finished). Champions Atlético Unión 1905, Loma Blanca 1907, Magallanes 1908 and 1913, Gimnástico 1909/10/12, Eleuterio Ramírez 1911, Arco Iris 1914, Instituto Nacional 1915.
- Chile Valparaíso association 1905-15: 11 (Badminton 1905/06/08/12, Santiago Wanderers 1907/09/13/15, Valparaíso 1910/11, La Cruz 1914).
- Peru Liga Peruana 1912-15: 4 with the points tables as printed (Lima Cricket 1912, Jorge Chávez Nº1 1913, Lima Cricket 1914, Sport José Gálvez 1915). R-552's "inferred" 1913/1914 champions are now printed on the season pages.
- Mexico Liga Mexicana 1905-06 to 1914-15: 10 (champion and runner-up with points; Reforma x5, British Club, Club México, Club España x2).
- Portugal: Lisbon championship 1906-07 to 1914-15: 9 (champion, runner-up, third); Porto 1913-14 (Boavista) and 1914-15 (FC Porto): 2.
- Russian Empire: St Petersburg 1905-15: 22 (autumn league, spring cup with scores, ROFL "English" league as separate rows); Moscow 1909-15: 7; all-Russia championship 1912: 3 (semifinal 29 Sep, final 2-2 on 6 Oct, replay 4-1 on 20 Oct; page's Old Style dates converted by its own bracketed new style).

## Staged: `proposed/staging_corrections.json` (57 rows, `applied: false`, `old` copied by script)
- Sweden Svenska Masterskapet 1905-15: the 11 finals get day dates (sv Wikipedia season pages), score, venue and attendance in the notes (44 rows).
- Denmark: 1912-13 final 15 Jun 1913 (KB 6-2 B 1901) and 1913-14 deciding match 14 Jun 1914 (KB 4-2 B 93); 1914-15 not held confirmed (da page).
- Finland: only the 1910 final gets a date (10 Oct 1910, en page; Åbo IFK 4-2 Reipas). fi Wikipedia: every season title tried returned 404 and the Mestaruussarja page starts in 1930. 1908 (Unitas 4-1 PUS) and 1909 (PUS 4-0 HIFK) season pages print no date; 1911-15 season pages do not exist. No change to 1908/09/11/12/13/15.

## Gaps and unsure pairs
- Club ids: none linked or created. Notes name probable ties only: Magallanes (Santiago 1908, renamed 1904), Santiago Wanderers (Valparaíso league) -> `magallanes`, `santiago-wanderers`; Benfica/Sporting/Boavista/FC Porto -> existing ids (names as printed). Not tied: `badminton-santiago` is not the Valparaíso Badminton; "Valparaíso" champion not tied to `valparaiso-fc`; "Club España" vs `real-club-espana-mexico-city` and "Sport Alianza" vs `alianza-lima` (names equal, page states no tie); Pachuca A.C. vs `cf-pachuca`. No Nordic club needed a record (Swedish, Danish and Finnish winners already have ids: orgryte-is, ifk-goteborg, djurgardens-if, aik, kjobenhavns-boldklub, hjk-helsinki, hifk-helsinki).
- No club records for the new champions (Atlético Unión, Gimnástico, Lima Cricket, Jorge Chávez, Reforma AC, Carcavelos, CIF, Nevsky, Sport, Orekhovo...): the pages are league tables with no founding year or town per club.
- Chile: Atlético Unión 1903/04 and Valparaíso 1896-1904 are before the window (on the same pages). Peru: the 5 May - 8 Sep date range repeats on each season page and the 1915 page contradicts itself (8 v 9 Sep); not used. Mexico: 1911-12 shows an unexplained "3-0"; 1904-05 tie on 12 points; no match dates. Portugal: Porto 1910-11 to 1912-13 not on the page; Lisbon points and dates not printed. Russia: no dates for the St Petersburg and Moscow leagues (years only); the 1912 St Petersburg v Kiev semifinal forfeit has no date; scorer pairing in the final is inconsistent on the page.
- Swedish, Danish final scorers and line-ups not read.

## Next
1. Peru pre-1912 (Liga Peruana of 1912 predecessors, Copa de Honor), Mexico 1902-05 and the Copa Tower finals with dates (es Wikipedia season pages of the Liga Mexicana).
2. Finnish finals 1908-15 with dates: Finnish-language page title still unknown (RSSSF Finland page 404); Norwegian and Danish club ids.
3. Minimal club records for champion clubs once a club article gives town and founding (Gimnástico, Lima Cricket, Carcavelos SC, CIF, Nevsky/Sport St Petersburg).

## Fold (R-555, 2026-12-04)
- `incoming/R-555/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
