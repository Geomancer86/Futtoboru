# R-824: Campeonato Carioca 1907-1915

Source: RSSSF Brazil (rsssfbrasil.com/tablesr/rj1907.htm .. rj1915.htm), one fetch per year, read through a summariser (the pages have broken accents; match lists, tables and notes were checked against each other, see the table check). pt Wikipedia was not read this batch, so nothing is decided by two sources; every conflict is kept in `table_exceptions_R-824.json`.

| Year | Competition | Clubs | Rows | Printed table check |
|---|---|---|---|---|
| 1907 | campeonato-carioca (LMSA) | 4 | 12 | W-D-L/GF-GA equal with the 2 walkovers as wins; Botafogo and Fluminense both champions (RSSSF Obs.; FERJ declared both in 1996) |
| 1908 | campeonato-carioca | 6 | 30 | equal with 10 walkovers awarded; the "score awarded 0-2" (9 Aug) is not in GF/GA |
| 1909 | campeonato-carioca | 6 (+Bangu, 3 annulled rows) | 33 | equal with 5 walkovers and the abandoned Haddock Lobo 2-2 Mangueira counted |
| 1910 | campeonato-carioca | 6 | 30 | equal with 5 walkovers awarded |
| 1911 | campeonato-carioca (LMSA) | 4 in table (+Botafogo disregarded, Riachuelo withdrew) | 15 + 4 Torneio Seletivo (`_playoff`) | equal excluding the Botafogo rows; RSSSF prints points LOST |
| 1912 | campeonato-carioca (LMSA Taca Colombo) | 8 | 56 | equal with 3 walkovers; Bangu GA 52 from rows v 51 printed (unexplained) |
| 1912 | campeonato-carioca-afrj (new competition) | 6 (+Petropolitano, 3 rows) | 35 | equal with 4 walkovers, 2 annulled rows left out, Petropolitano excluded |
| 1913 | campeonato-carioca (merged) | 10 | 67 | equal with 5 walkovers (three printed 1-0 WO scores are not in GF/GA, so entered without goals) |
| 1914 | campeonato-carioca | 7 | 42 | equal with 1 walkover |
| 1915 | campeonato-carioca | 7 | 43 + 3 relegation play-off (`_playoff`) | equal with 1 walkover and the Flamengo award (2-2 counted in GF/GA, a win in W-D-L) |

- 1911 has no AFRJ competition on the RSSSF page; the AFRJ exists only in 1912. 1913 is one merged championship.
- Annulled/abandoned/interrupted rows (1909 x4, 1911 x1, 1912 AFRJ x2, 1913 x1, 1915 x1) have no goals; the printed score is in the row note. The 1913 and 1915 replays are rows with goals; the 1915 note gives no home side for the replay (América listed first).
- Walkover rows: no goals, the award goes to the side opposite the printed WO marker (every printed note agrees); recorded in each row's note.
- Players' goals/scorers and referees printed by RSSSF were not entered.
- New clubs (`clubs.json`): Paulistano (Rio), Germânia (Rio), Americano (Rio), Internacional FC (Rio, AFRJ) with the RSSSF source only; Internacional of 1907 kept as the existing `internacional-rio-de-janeiro`, the AFRJ one is separate because no source links them. New competition `campeonato-carioca-afrj` in `competitions.json`.
- Brazil calendars for 1911-1915 added to the season files (1907-1910 kept as they were).

## Fold (R-824, 2026-12-05)
- `incoming/R-824/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
