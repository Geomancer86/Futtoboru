# R-166: Continental Europe 1954-55 to 1957-58

`python tools/data/staging.py validate --incoming R-166` -> 0 errors. Model: Sonnet. Fetch tool only (no curl); no bot check or refusal met.

## Counts
- events 103 (all `press`, news-only): 4 German finals with both XIs; 4 Oberliga-champion lists; 5 DDR-Oberliga seasons (1954-55, the 1955 transitional round, 1956, 1957, 1958) with tables; 4 Staatsliga and 4 Nationalliga A seasons with tables; 4 French Division 1 seasons with tables and 4 Coupe de France finals with XIs; 4 Dutch seasons (championship rounds 1954-55 and 1955-56, Eredivisie 1956-57 and 1957-58 with full tables); 4 Belgian and 4 Portuguese seasons; 4 Yugoslav, 5 Soviet and 4 Swedish seasons; 17 Austria internationals with both XIs (1954-10-31 and 1954-11-14 were already staged by R-159 and dropped); 22 European Cup ties; 8 Saarland matches plus the Saarland-joins-West-Germany line; the Honvéd 1956 line.
- clubs 6 (Karlsruher SC, Sedan, Troyes-Savinienne, Toulouse FC 1937-67, Angers SCO, Nîmes Olympique; en + es histories); people 138 new (18 placeholders at 1865, 120 with Wikidata births), 64 men reused; squads 16 (the XIs of the four German finals and the four Coupe de France finals, in seasons 1954-55 to 1957-58); Just Fontaine staged as a person with en + es bio (his record already existed).
- All 42 league tables (two of them the four-club Dutch championship rounds) checked in code before writing: W+D+L = games, 2W+D = points, points in order, goals for = goals against over the league (and points for + against = 2 x games for the DDR). The goals-against columns of the Swiss and DDR pages print a stray trailing zero (099:460 for 99-46); the code check and the printed goal difference settled each one. The 1955 DDR page also prints points with stray digits (20:60, 15:11); recomputed.

## Sources read (fetch tool)
de.wikipedia: Deutsche Fußballmeisterschaft 1954/55 to 1957/58, DDR-Fußball-Oberliga 1954/55, 1955, 1956, 1957, 1958, Österreichische Fußballmeisterschaft 1954/55 to 1957/58, Schweizer Fussballmeisterschaft 1954/55 to 1957/58, Saarländische Fußballnationalmannschaft. fr.wikipedia: Coupe de France 1954-55 to 1957-58 (XIs, scorers, coaches). en.wikipedia: French Division 1 1954-55 to 1957-58, Netherlands Football League Championship 1954-55 and 1955-56, Eredivisie 1956-57 and 1957-58, Belgian First Division 1954-55 to 1957-58, Primeira Divisão 1954-55 to 1957-58, Yugoslav First League 1954-55 to 1957-58, Soviet Top League 1954 to 1958, Allsvenskan 1954-55 to 1957-58, European Cup 1955-56, 1956-57, 1957-58 (first 200,000 characters), History of Budapest Honvéd FC, Saarland national football team, Karlsruher SC, CS Sedan Ardennes, ES Troyes AC, Toulouse FC, Angers SCO, Nîmes Olympique, Just Fontaine. austriasoccer.at: `data/lsp/l1950_59.html` and 17 match pages. Wikidata SPARQL (query.wikidata.org, fetch tool, exact label + footballer occupation, birth 1890-1945, club list shown; five batches under 1,200 characters each; Q id in each man's sources).

## Skipped on purpose
Every 1958 World Cup match and qualifier (Austria v Brazil, USSR and England in June 1958; Austria v Luxembourg 30 Sep 1956 and 29 Sep 1957 and v Netherlands 26 May and 25 Sep 1957, qualifier ties by group); the 3 July 1954 Austria v Uruguay World Cup play-off; every match v England, Scotland, Wales, Northern Ireland, Ireland, Italy and Spain (Austria v Scotland 1955 and 1956, v Wales 1955, v Italy 1956 and 1958, v Ireland 1958); every European Cup tie with Real Madrid or Manchester United; ties with Scottish, Italian and Spanish clubs were also left out (Reims v Hibernian, Milan v Saarbrücken, Rapid v Milan, Athletic v Honvéd as a match, Fiorentina's ties, Rangers' ties, Sevilla's, Glenavon's, Shamrock Rovers').

## Conflicts and unsure
- Placeholders (id year 1865): 18 men with no Wikidata item with the exact label and a matching club list: Karl Borutta, Heiner Kördell, Karl-Heinz Liese (Wikidata has a 1923 St. Pauli man only), Jean-Charles Van Gool, Marceau Sommerlinck, Raymond Wozniesko, Abdesselem Ben Mohamed, Maxime Fulgenzy, Pierre Landi, Said Ferrad, Åke Hjalmarsson, Casimir Hnatow, Karl Jaros, plus five whose only candidate item has an empty club list and so was not accepted: Guy Roussel (Q118104871, b. 1935-11-17), François Czapski (Q123345011, 1923-12-28), Kurt Schindlauer (Q123345014, 1929-01-30), Antoine Pasquini (Q123345012, 1928-03-06), Josef Foreth (Q26838411 "Ernst Foreth", 1925-02-24). The candidates are in each record's notes for a later check.
- Year-only births (Wikidata gives two days or 1 January; staged as YYYY-01-01 with a note): Rudolf Sabetzer 1934, Heinrich Büllwatsch 1935, Richard Boucher 1932, Abdelhamid Bouchouk 1925. Two Wikidata items for Jürgen Werner (1935 Hamburger SV chosen; 1942 is the DDR man) and for Albert Eloy (1927 Sedan chosen; the staged `albert-eloy-1892` is the 1913 man and was not reused); the staged `max-fischer-1889` is not the Karlsruhe Max Fischer (new 1927 record).
- Reused ids under another spelling: Heinrich Kwiatkowski = `heinz-kwiatkowski-1926`, Rudolf Rückl = `rudolf-rockl-1927`, Karl Gießer = `karl-giesser-1928`; the other reused men were found by exact name: `heinz-kwiatkowski-1926` and `rudolf-rockl-1927`.
- Austria 1957-10-13: the page table is misaligned (Austria's column read row by row); 1955-10-16 prints twelve Hungarian rows with one unnamed; 1956-04-15 prints Sabetzer as a starter and a 40' substitute. Substitution lines never say whom the man replaced.
- DDR 1956: the page says Dynamo Berlin lost two points for an unauthorised player, yet the printed row equals 2W+D. DDR 1954-55: page text says 614 goals, the table sums to 613. Belgian 1954-55 to 1957-58 and Soviet pages: tables tagged citation needed (RSSSF cited). Saar v Portugal B 1 May 1955: Oeiras (en) v Lisbon (de). Allsvenskan 1957-58: the European Cup entry year is inconsistent on the page.
- The Honvéd line cites years only: the pages give no day for the uprising, the tour or the Brazil tournament. Coach assignments on the Coupe de France 1955 and 1956 pages follow the printed order.
- Period countries used as in STAGING_SCHEMA_PROPOSALS section 8: Yugoslavia as `serbia`, the USSR as `russia`, Czechoslovakia as `czech-republic`, DDR clubs and Saarland under `germany`.

## Gaps (source ceiling)
- No Oberliga tables (Nord, West, Südwest, Süd, Berlin) and no DDR clubs as records; no West Germany internationals 1954-58 (no list page read: Austria v West Germany of 1957 and 1958 carry both XIs); no Swiss internationals except the Austria matches; no France, Belgium, Portugal, Netherlands or Hungary internationals with XIs; no Hungarian league (NB I) tables; no Yugoslav, Soviet or Swedish XIs or squads.
- European Cup ties have scores and dates but no scorers, XIs or attendances (only the first 200,000 characters of each page were read; the final of each year is not staged: Real Madrid).
- Coupe de France 1955-58 earlier rounds, Division 1 squads (Reims of Fontaine, Kopa and Piantoni), Belgian Cup, Taça de Portugal, grounds with coordinates (Colombes, Heysel, Praterstadion) were not reached.

## Next
1. West Germany internationals 1954-58 (fussballdaten.de) and the five Oberliga tables per season.
2. France, Belgium, Netherlands and Portugal internationals 1954-58 with XIs, and the Hungarian NB I 1954-58 tables.
3. Division 1 squads of Reims 1955-58 and the European Cup ties of Reims, Nice and Saint-Étienne with scorers (match pages).

## Fold (R-166, 2026-12-02)
- `incoming/R-166/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 103 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 134 new, 0 identical, 4 differing, 0 squads unioned
- `seasons/1954-55/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1955-56/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1956-57/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1957-58/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `simon-zimny-1927` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `raoul-giraudo-1932` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `robert-siatka-1934` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `rene-bliard-1932` differs from the top-level record (top-level kept, sources/notes merged)
