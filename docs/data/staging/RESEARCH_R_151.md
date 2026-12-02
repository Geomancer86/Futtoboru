# R-151: Portugal 1914-50 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-151`: 0 errors. Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.
Counts: events 74 (16 Primeira Liga champion seasons 1934-35 to 1949-50 with full tables, 18 Campeonato de Portugal finals 1921-22 to 1937-38 incl. the 1932 replay, 10 Taça de Portugal finals, 28 Portugal internationals not yet staged, 2 ground openings), clubs 15 (en + es + pt histories), grounds 6, people 208 (71 with a Wikidata birth, 137 1865 placeholders; `oscar-tarrio-1909` and `alejandro-scopelli-1908` reused from staging), squads 26 (the final XIs in calendar-year seasons 1923-26 and 1939-49).

## Sources
en.wikipedia: Primeira Liga / Primeira Divisão seasons 1934-35 to 1949-50 (tables), "Taça de Portugal" (finals list incl. the Campeonato de Portugal finals with dates), "1939 ... 1949 Taça de Portugal final" (XIs), club pages (Benfica, Sporting, Porto, Belenenses, Académica, Vitória de Setúbal, Atlético CP, Estoril, Olhanense, Marítimo, Barreirense, Carcavelinhos, Vitória de Guimarães, Boavista, Casa Pia), "Portugal national football team results (1921-1939)" and "(1940-1959)". pt.wikipedia: season pages (top scorers, 1947-48 table), "Final do Campeonato de Portugal de 1921-22 ... 1925-26", Estádio do Lumiar, Campo das Salésias, Estádio do Campo Grande, Estádio das Amoreiras, Campo da Constituição, Estádio Nacional do Jamor. Births: Wikidata SPARQL (query.wikidata.org through the fetch tool, club-label queries, each URL under 400 characters; man matched by his printed name and his club list).
404: en "Estádio Nacional (Portugal/Oeiras)", pt/en "Final da Taça ..." for 1946-47, pt "Campeonato de Portugal de 1937-38" and season pages 1935-36/1936-37/1934-35 under the "Campeonato da Liga" title (found under "Primeira Liga de ..."), rsssf.org/tablesp/port48.html, pt "Lista de jogos da Seleção" and es "Anexo:Partidos de la selección de Portugal" (not read past the 1920s).

## Tables checked in code (rows balance, 2W+D = points, points order, GF = GA)
All sixteen tables balance. One correction: the en 1947-48 page prints Atlético CP 11-3-12 56-61 25 (goal totals 819 v 831); the pt page prints 11-4-11 69-62 26 and balances (832); the pt row is used. Goal totals: 258, 240, 265, 247, 273, 431, 292, 695, 539, 456, 496, 638, 933, 832, 745, 773.

## Conflicts and flags
- The fetch tool summarises pages, and the en Taça final pages print the two XIs under mismatched headings. Every XI was assigned by the scorers (or the manager) and each squad note says so. 1943 Vitória de Setúbal: 11 outfield names plus an unnamed goalkeeper (12 men), so the XI may include a man who played in goal. 1942 Vitória de Guimarães and 1944 Estoril: the second list by elimination.
- pt Campeonato de Portugal final pages (1921-22 to 1925-26) are the only ones; the XIs of 1923, 1924, 1925 (both sides) and Marítimo 1926 were assigned by scorers. 1921-22 line-ups (about 15 names a side, no sides labelled), the 1924 Porto XI and the 1926 Belenenses XI (6 names) are not staged. Pages 1926-27 to 1937-38 do not exist (red links).
- Dates: 1925 final 28 June in the pt text, 24 June 1923 in its infobox. 1923 venue: Campo da Senhora da Saúde (match text) v Estádio de São Luís (infobox) v "Santo Estádio" (en list). 1928-29 final: 3-1 (pt table) v 2-1 (en list). 1942 Taça final: 12 June (en list) v 12 July (en final page). 1946 Taça final venue: Estádio Nacional (lists) v Estádio do Lumiar (en final page).
- Top scorers: 1934-35 Soeiro 17 (pt infobox) v 14 (table); 1949-50 Julinho 28 (table, infobox) v 40 (prose). Julinho 24 in 1942-43 is as printed.
- 1944-45 Belenenses and Sporting level on 27; 1937-38 Benfica and Porto level on 23; 1947-48 Sporting and Benfica level on 41: no tie-break is printed.
- Estádio do Lumiar: opened 1914, used by Sporting from 1937 (pt page, unexplained). Estádio do Campo Grande: owned by Lisboa FC (text) or Sporting (infobox); Benfica from 1940 or about 1941.
- Estádio Nacional: no original capacity read (37,593 today), so none staged. Estádio das Antas (1952) and Estádio da Luz not staged.
- Internationals: the en results pages print scorers only, no line-ups, so no Portugal XI is staged. The 1921-50 matches already in staging (Spain, Italy, France, Hungary, Austria, Germany, Ireland, Wales, Scotland, England, Olympic 1928) were skipped; 28 new ones added. The two en pages are read only to 1939 and to 1950 respectively (later parts truncated by the tool).

## Unsure id pairs (not merged)
`manuel-marques-sporting-1865` (captain of Sporting 1941-48) v Wikidata Manuel Soares Marques (1917-08-08, Sporting); `cipriano-nunes-sporting-1865` v Wikidata Cipriano Santos (1901-10-13, Sporting); `francisco-gomes-belenenses-1865` v Francisco Gomes da Costa (1919, Porto); `francisco-gatinho-belenenses-1865` v Wikidata Francisco Gatinho (1909-03-22, Benfica list); `francisco-eloi-benfica-1865` v Wikidata Elói (1920-06-29); `joaquim-pacheco-setubal-1865` v Wikidata Joaquim Pacheco (1926, Sporting). `manuel-da-costa-1916` (Académica 1939 and Benfica 1943) and `alberto-gomes-1915` (Académica 1939, Belenenses 1940) are one id each, as the names match; `antonio-martins-1913` and `jose-maria-antunes-1913` share a birth day on Wikidata.

## Gaps and next
1. Segunda Divisão and the regional championships; Campeonato de Portugal rounds before the finals; the 1926-27 to 1937-38 finals' line-ups (no page found); Taça rounds before the final.
2. Clubs not staged though in the tables: Académico, Leixões, União de Lisboa, Unidos do Barreiro (CUF), Elvas, Sporting da Covilhã, Lusitano de VRSA, Braga, Salgueiros, Famalicão, Sanjoanense, Oliveirense, Leça; grounds Campo da Rainha, Antas (1952), Bessa, Tapadinha, Restelo (1956).
3. Portugal internationals 1921-50 with line-ups (federation or per-match pages), the other Violinos' births via Wikipedia, births for the 137 placeholders (zerozero or Wikipedia pt articles), and the rest of the 1940-50 Portugal results pages (read to the end).

## Fold (R-151, 2026-12-02)
- `incoming/R-151/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 74 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 208 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1944/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1945/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
