# R-279: Gap 8, squads 1910-11 to 1929-30 (the thinnest decades for squads)

Validated: `python tools/data/staging.py validate --incoming R-279` -> 0 errors. Every page read through the fetch tool (a small model's read of each page); no site refused, no bot check met. Wikidata births by SPARQL (query.wikidata.org through the fetch tool): label match, footballer, full club statements `p:P54/ps:P54`; a birth is used only when the man's club list holds a club the page places him at (France/Italy candidates were checked one by one against a second query of every candidate's full club list; Scottish rows accept only a sampled club that matches the squad club). Everything else is an 1865 placeholder (Burnley precedent). Scratch files in `.scratch/` (untracked).

## Count (script `python tools/data/squad_thin_report.py [--incoming R-279]`)
Squad rows per starting year, per club country (a calendar-year folder `1913` and a split folder `1913-14` both count to 1913; the 20 seasons 1910-11 to 1929-30; the country comes from staging + core `clubs.json`).

### Before

Squad rows per starting year (calendar-year and split-season folders merged)

| Country | Rows | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| argentina | 128 | 5 | 8 | 12 | 14 | 6 | 0 | 7 | 7 | 0 | 6 | 5 | 8 | 7 | 6 | 6 | 4 | 5 | 8 | 6 | 8 |
| scotland | 85 | 19 | 18 | 18 | 20 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 |
| england | 73 | 10 | 9 | 8 | 8 | 8 | 0 | 0 | 0 | 0 | 2 | 3 | 4 | 4 | 3 | 2 | 3 | 2 | 2 | 3 | 2 |
| spain | 59 | 4 | 2 | 2 | 4 | 2 | 2 | 2 | 2 | 2 | 2 | 6 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 13 |
| uruguay | 31 | 4 | 3 | 1 | 1 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 2 | 3 | 7 | 2 | 0 | 0 | 5 | 0 |
| germany | 30 | 2 | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| italy | 25 | 0 | 0 | 0 | 0 | 2 | 1 | 0 | 0 | 0 | 1 | 10 | 1 | 0 | 10 | 0 | 0 | 0 | 0 | 0 | 0 |
| france | 23 | 0 | 8 | 0 | 15 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| brazil | 20 | 5 | 2 | 3 | 2 | 8 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| austria | 16 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 | 1 |
| hungary | 15 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 |
| wales | 12 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| bolivia | 7 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 4 | 0 | 0 |
| portugal | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 1 | 2 | 1 | 0 | 0 | 0 |
| ireland | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| czech-republic | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| all | 533 | 49 | 52 | 46 | 66 | 29 | 4 | 11 | 11 | 4 | 16 | 29 | 23 | 20 | 31 | 23 | 20 | 20 | 25 | 24 | 30 |

### After (with incoming/R-279)

Squad rows per starting year (calendar-year and split-season folders merged)

| Country | Rows | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 | 26 | 27 | 28 | 29 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| argentina | 128 | 5 | 8 | 12 | 14 | 6 | 0 | 7 | 7 | 0 | 6 | 5 | 8 | 7 | 6 | 6 | 4 | 5 | 8 | 6 | 8 |
| scotland | 100 | 19 | 18 | 18 | 20 | 3 | 3 | 3 | 3 | 3 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 |
| england | 73 | 10 | 9 | 8 | 8 | 8 | 0 | 0 | 0 | 0 | 2 | 3 | 4 | 4 | 3 | 2 | 3 | 2 | 2 | 3 | 2 |
| spain | 59 | 4 | 2 | 2 | 4 | 2 | 2 | 2 | 2 | 2 | 2 | 6 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 13 |
| france | 47 | 0 | 8 | 0 | 15 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| italy | 35 | 1 | 1 | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 1 | 10 | 1 | 1 | 10 | 1 | 2 | 0 | 1 | 1 | 0 |
| uruguay | 31 | 4 | 3 | 1 | 1 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 2 | 3 | 7 | 2 | 0 | 0 | 5 | 0 |
| germany | 30 | 2 | 2 | 2 | 2 | 0 | 0 | 0 | 0 | 0 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| brazil | 20 | 5 | 2 | 3 | 2 | 8 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| austria | 16 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 | 1 |
| hungary | 15 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 |
| wales | 12 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| bolivia | 7 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 4 | 0 | 0 |
| portugal | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 1 | 2 | 1 | 0 | 0 | 0 |
| ireland | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| czech-republic | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| all | 582 | 50 | 53 | 47 | 67 | 32 | 7 | 14 | 16 | 9 | 18 | 31 | 25 | 21 | 33 | 26 | 24 | 22 | 28 | 27 | 32 |


Zero cells before: Netherlands, Belgium, Switzerland, Czechoslovakia in all 20 seasons; France 1910, 1912, 1914-29; Italy 1910-13, 1916-18, 1922, 1924-29; Austria 1910-14; Hungary 1910-15; Scotland 1914-24; England 1915-18; Germany 1914-18 (no championship in the war); Argentina 1915, 1918; Uruguay 1915-20, 1926-27, 1929. Spain already had 2 or more rows every year (Copa del Rey finals, R-84 and later lanes) and Germany its finals (2 rows a year), so neither was touched; Argentina and Uruguay were not touched either (not in the time budget).

After this batch (in `incoming/R-279`, not yet folded): 49 squad rows in 20 season folders, 362 new people (151 with a Wikidata birth, 58 surname-only men, 165 other placeholders), 3 new clubs, 14 existing placeholders re-pointed (12 corrections: birth + confidence), 103 men reused from staging.

## Done
- France, Coupe de France finals 1917-18 to 1929-30 (both XIs, 22 squad rows; fr.wikipedia season pages, the finale section past 100,000 characters read with the fetch offset): 1918 Olympique v FC Lyon, 1919 CASG v Olympique, 1920 CA Paris v Le Havre, 1921 Olympique v Red Star, 1922 Red Star v Stade rennais, 1924 OM v FC de Cette, 1925 CASG v FC Rouen (final and replay united), 1926 OM v AS Valentigney, 1927 OM v US Quevilly, 1928 Red Star v CA Paris, 1929 Montpellier v Sete, 1930 Sete v RC France. Where the page prints surnames only (1918 and 1929 finals) the men are surname-only placeholders. The printed 'Olympique' is staged as `olympique-de-pantin` (the 1918 winner; `casg-paris` already records the 1919 final against Olympique de Pantin). New minimal clubs: `fc-lyon`, `as-valentigney`, `us-quevilly`. Substitutes the pages do not assign to a team are left out.
- Italy, champions' Rosa from the club season pages on it.wikipedia (Rosa tables; coach where printed): Pro Vercelli 1910-11, 1911-12, 1912-13; Casale 1913-14; Genoa 1922-23 (Garbutt); Bologna 1924-25, 1925-26, 1928-29 (Felsner); Juventus 1925-26; Torino 1927-28 (Cargnelli). The pages print no final XIs (the Pro Vercelli 1911 'formazione tipo' is a typical XI, not a match line-up, not used).
- Scotland wartime league 1914-15 to 1918-19 from londonhearts.com match pages (the Hearts matches v Celtic and Rangers; the 'Opponents' list is the other club named in the page header): Celtic and Hearts every season, Rangers every season (1914-15, 1915-16 and 1916-17 from one match each); 15 rows, partial squads, not full seasons. Champion labels are not asserted (not read on a page of this batch).

## Not done / gaps
- Spain: Copa del Rey 1910-29 already staged; regional champions (Campeonato Regional Centro/Norte/Catalunya/Sur) not read. The en.wikipedia Copa final pages have misaligned club headings (read by earlier lanes by scorers and managers); the 1928 page was read to 100,000 of 104,667 characters.
- Italy: no final XIs are printed; Pro Vercelli 1920-21 page 404, 1921-22 Novese/Pro Vercelli, Genoa 1914-15, Inter 1909-10 (page read: 21 men, but season 1909-10 is outside the window, not staged), Prima Categoria final pages, 1926-27 Torino (title revoked) not read.
- Germany: champions' finals already staged; no champions' squads beyond the final XIs.
- France: Coupe de France 1923 (Red Star v Sete: the fr page final section lies beyond the readable part, not found), USFSA/CFI champions 1910-19 and the early Division champions not read.
- Netherlands, Belgium, Switzerland, Austria 1910-14, Hungary 1910-15, Czechoslovakia: no page found that prints a squad or XI (only the 404 en.wikipedia Ferencvaros season page was tried; nl/de/hu/cs club-season or champion pages not read). England 1915-19 regional champions: not read. The en.wikipedia Celtic season pages 1915-16 and 1918-19 print no squad (league table and results only).
- Wikidata: men without a footballer with an exact label and a matching club are placeholders. Birth dates of `-01-01` are staged as year only; a blank-node date was dropped; implausible dates (1850-01-01, 1953-01-01, Archie Garrett 1919) were dropped.

## Unsure pairs
- `Jules Devaquez` (Olympique 1920-21, OM 1926-27) and `Jules Dewaquez` (1919, OM 1925-26): one man (Wikidata Q709100), staged under one id; the 1917-18 surname-only `Devaquez` is a separate placeholder row (probably the same man).
- `Paulo Innocenti` (Bologna 1924-25, Wikidata Q388752, b.1902) and `Paolo Innocenti` (Bologna 1925-26, no match): probably one man.
- `Giovanni Gallina` (Casale 1913-14): the existing placeholder was given Wikidata Q3107198's birth (1892, year only) by correction.
- Mario Della Grisa (b.1905) is 17 in Genoa's 1922-23 Rosa: Wikidata puts him at Genoa, plausible.
- `James Martin` in Hearts 1915-16 is not the Rangers man (b.1893, Q20712150): his club list shows no Hearts statement, so the Hearts row is a placeholder.

## Next
1. Spain regional champions (es.wikipedia Campeonato Regional pages) and the Copa 1915-29 squads beyond the final XI; Italy Prima Categoria finals and the Pro Vercelli/Novese 1920-22 pages.
2. londonhearts mining 1914-19 (every Hearts match) for Hearts and all opponents' wartime squads; England wartime regional leagues need a source (englandfootballonline, club heritage sites).
3. Netherlands/Belgium/Switzerland/Austria/Hungary/Czechoslovakia: try nl/de/hu/cs Wikipedia club-season or champion pages and RSSSF national championship pages with squads.

## Fold (R-279, 2026-12-02)
- `incoming/R-279/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 362 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915-16/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916-17/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917-18/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918-19/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922-23/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
