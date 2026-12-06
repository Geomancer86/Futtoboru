# R-881: Colombia, Ecuador (Guayaquil), Bolivia (La Paz), Venezuela 1951-1955 (continues R-876)

Sources: es Wikipedia "Campeonato colombiano 1951..1955"; "Campeonato de Guayaquil" (list page: champions, runners-up, the pro top level) and the season pages "Campeonato de Futbol del Guayas 1951..1954"; "Competiciones oficiales del futbol paceno" (table "Campeonato Profesional Paceno (1950-1976)"); "Anexo: Historial de la Primera Division de Venezuela". Pages read through the fetch tool's page summary (no raw text), once each; the many table-v-rows differences below may include summary transcription slips. No page printed the same club on both sides of a match. Names staged without accents.

| Country, season | Clubs | Table | Rows | Table check | Gaps |
|---|---|---|---|---|---|
| Colombia 1951 | 18 | full | 306 | 1/18 (17 in exception) | no match dates; page infobox says 210 matches |
| Colombia 1952 | 15 | full | 210 (1 awarded, no goals) | 3/15 (12 in exception) | no match dates; round-10 fixture mis-keyed (Manizales 30 games, Nacional 26) |
| Colombia 1953 | 12 | full | 132 (10 awarded, no goals) | 2/12 (10 in exception) | Bucaramanga withdrew; fecha dates printed and staged |
| Colombia 1954 | 10 | full | 86 of 90 | 8/10 (2 in exception) | 4 fixtures with no printed score and 6 matrix walkovers not staged |
| Colombia 1955 | 10 | full | 135 | 10/10 | none |
| Ecuador 1951 | 8 | full | 52 (R-884) | 0/8 (8 in exception) | no match dates (span 5 Jul-25 Nov); round 14 printed identical to round 7, not staged |
| Ecuador 1952 | 8 | full | 56 | 2/8 (6 in exception) | no match dates (span 21 Jun-22 Nov) |
| Ecuador 1953 | 9 | first stage | 72 + 6 final cuadrangular (playoff csv) | 3/9 (6 in exception) | no match dates; cuadrangular table only in edition notes |
| Ecuador 1954 | 9 | first stage | 72 + 9 playoff (consolation, promotion) | 4/9 (5 in exception) | no match dates; consolation table not staged (does not agree with its matches) |
| Ecuador 1955 | 9 | first stage | 71 + 6 final cuadrangular (playoff csv) (R-884) | 4/9 (5 in exception) | no match dates; round 16 prints Norte America twice, one line not staged |
| Bolivia (La Paz) 1951-1955 | 2 named each | none | none | none | champion and runner-up in notes, no CSV |
| Venezuela 1951-1955 | 2 named each | none | none | none | champion and runner-up in notes, no CSV |

Notes:
- Ecuador: from 1951 the professional Campeonato de Guayaquil is the top level, so a new competition `guayaquil-professional-championship` (incoming competitions.json) is used; the amateur one ended in 1950. Norte America is staged as the existing norteamerica-guayaquil, Barcelona as barcelona-sc, Panama as panama-sporting-guayaquil (the pages print no links).
- Bolivia: same competition id `la-paz-football-association-championship` as 1950, which es Wikipedia names the first Campeonato Profesional Paceno season.
- Colombia 1953: walkover and award rows have no goals; the printed table counts the printed walkover scores. Fecha 6 Union Magdalena 1-2 Boca Juniors is a replay (first game 3-1 annulled).
- New clubs (9): sporting-barranquilla (not merged with sporting-colombia, printed "Sporting" only), deportivo-manizales and atletico-manizales (not merged with once-deportivo-de-manizales / deportes-caldas-manizales), rio-guayas-guayaquil, everest-guayaquil, reed-club-guayaquil, chacarita-guayaquil, ferroviarios-guayaquil, deportivo-vasco-caracas.
- Seasons 1951-1955 gain countries colombia, ecuador, bolivia, venezuela (calendars: Ecuador spans as printed, others placeholder); every existing edition, country and calendar kept.

## R-884 verify (re-read of R-881 before folding)

Method: es Wikipedia pages fetched again through the fetch tool, round lists copied line by line in a second pass and compared by script with the staged rows (names mapped to the staged ids). RSSSF (tablesk/kol51, kol55, kolom51) answered 404, so no second source was reachable; no Wikidata. No R-881 row was a summary slip: the re-read matches the staged rows exactly for every round of Colombia 1951-53 and Guayaquil 1951-54.

| Season | Clean before | Clean after | Rows changed | Remaining exception clubs |
|---|---|---|---|---|
| Colombia 1951 (34 fechas, 306 rows) | 1/18 | 1/18 | none | 17 (the page's table disagrees with its own fecha lists) |
| Colombia 1952 (30 fechas, 210 rows) | 3/15 | 3/15 | none | 12 (fecha 10 of both rounds lists Manizales as resting although it plays; Atletico Nacional is the club missing from those lists) |
| Colombia 1953 (22 fechas, 132 rows) | 2/12 | 2/12 | none | 10 (table counts printed walkover scores; Quindio v Santa Fe printed 1-0 but the footnote awards Santa Fe) |
| Colombia 1955 | 10/10 | 10/10 | none | 0 |
| Guayaquil 1951 | 3/8 | 0/8 | round 14 (4 rows) removed | 8 |
| Guayaquil 1952 (56 rows) | 2/8 | 2/8 | none | 6 |
| Guayaquil 1953 (72 rows) | 3/9 | 3/9 | none | 6 |
| Guayaquil 1954 (72 rows) | 4/9 | 4/9 | none | 5 |
| Guayaquil 1955 (new) | - | 4/9 | 71 rows + 6 cuadrangular + table staged | 5 |

Findings, with the printed lines:
- Colombia 1951 fecha lists match the rows ("Millonarios 2 - 1 Huracan de Medellin" fecha 1, "Santa Fe 7- 3 Atletico Nacional" fecha 18, "Deportivo Samarios 12 - 1 Universidad Nacional" fecha 19). Printed table: "1 Millonarios 60 34 28 4 2 98 29", "3 Cucuta Deportivo 48 34 21 6 7 93 56", "17 Universidad Nacional 14 34 5 4 25 48 126". The page prints no walkover or award. The inconsistency is on the page itself.
- Colombia 1952: fecha 10 of the first round "Descansa: Deportivo Manizales" beside "Deportivo Samarios 3-1 Deportivo Manizales" (same in the second round). Footnote "La Dimayor resolvio darle la victoria por Walkover al Deportivo Samarios" (second round fecha 2, Bucaramanga): staged as an award without goals.
- Colombia 1953: footnote of fecha 19 "Santa Fe aviso previo al partido que no tenia los carnes de los jugadores ... la Dimayor decreto la victoria por Walkover para el Milagroso". The lines of Bucaramanga's other 8 matches print scores only (0-1, 1-0), no WO; they stay staged as awards because the page says Bucaramanga withdrew and its matches count as losses.
- Colombia 1955 third place: the table row is "3 Deportes Quindio 37 27 15 7 5 66 37 +29"; "Caldas" is only the department label in the club table (footnote "En esa epoca aun no existia el departamento de Quindio, fundado en 1966"). Table and match lists both say Quindio: staged deportes-quindio stays, no conflict, no Caldas club involved.
- Guayaquil 1951: the lists of round 7 and round 14 are the same four matches and scores (Barcelona 1-2 Reed CF, Emelec 2-2 Patria, Everest 3-1 9 de Octubre, Rio Guayas 3-2 Norte America), same in two fetches. Not a real second round (Barcelona v Reed at home twice), so the 4 round-14 rows are removed. For the next reader: the printed table's goals equal the rows only with the duplicate counted (Rio Guayas 36 gf with, 33 without), so the table was built from the same repeated list; the true round-14 results are not printed in anything read.
- Guayaquil 1952: the page prints no flag on the Norte America row (the R-881 note is withdrawn); table and rows differ anyway.
- Guayaquil 1955 round 16 as printed: "Valdez 2-0 Emelec", "Ferroviarios 1-1 Everest", "Patria 1-1 Norte America", "Espanol 1-2 Norte America"; 9 de Octubre and Barcelona absent. The table fits only if the Patria line is a 9 de Octubre match (inference, not staged). The Patria v Norte America line is held back (exception filed). The final cuadrangular (6 matches) is in results_1955_ecuador_playoff.csv, its cumulative table only in the edition note. Espanol uses the existing id espanol-guayaquil (1937 amateur Guayaquil club of the same name and division; no new club record).

Left: second sources for Colombia 1951-53 (RSSSF paths not found); Colombia 1954 not re-read (outside this batch); Bolivia and Venezuela unchanged.

## Fold (R-881, 2026-12-06)
- `incoming/R-881/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
