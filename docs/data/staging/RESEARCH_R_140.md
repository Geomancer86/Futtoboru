# R-140: Italy 1939-50, Serie A tables, Grande Torino, Superga, Coppa Italia 1936-43, Italy internationals

Validated: `python tools/data/staging.py validate --incoming R-140` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: Serie A 1939-40 to 1942-43 and 1946-47 to 1949-50, 1944 Campionato Alta Italia, "1945-46 Italian football championship", Superga air disaster, Grande Torino, Torino FC, Stadio Filadelfia, Valentino Mazzola, Ferruccio Novo, Egri Erbstein, Leslie Lievesley, Roger Grava, Valerio Bacigalupo, Coppa Italia 1935-36 to 1942-43 (final data) and "1940 Coppa Italia final", Italy results 1930-49 and 1950-69, 1950 World Cup Group 3 and squads. it.wikipedia: Divisione Nazionale 1945-1946, Tragedia di Superga. query.wikidata.org SPARQL (two batches under 700 characters: exact English label, footballer, birth, place, clubs) for 36 men.
Dead (404, not retried): en.wikipedia "1943-44 Campionato Alta Italia" (the 1944 title works), "1945-46 Serie A", "1945-46 Divisione Nazionale", "1948-49 Torino FC season", "Gipo Poggi", "Football at the 1948 Summer Olympics - Men's tournament", it.wikipedia Incontri ufficiali ... 1930-1949.

## Counts (incoming/R-140)
events 49: Serie A champions 1939-40, 1940-41, 1941-42, 1942-43 (Inter, Bologna, Roma, Torino), 1944 Campionato Alta Italia (Spezia), 1945-46 (Torino, three tables: Alta Italia, Centro-Sud, final round), 1946-47 to 1948-49 (Torino), 1949-50 (Juventus) with full tables; the Superga air disaster (4 May 1949, 31 dead, the 18 players named, the youth side's last four matches); Coppa Italia finals 1936-43 (8; 1940 with both XIs); 30 Italy internationals 1939-50 (new ones; three already staged skipped: 13 May 1939 England, 16 May 1948, 30 Nov 1949) with the XI for 11 May 1947 v Hungary (ten Torino men + Sentimenti) and both 1950 World Cup XIs; people 61 new (18 Superga players, Novo, Erbstein, Lievesley, Sentimenti, 20 men of the 1940 Coppa final, 21 of Italy's 1950 squad); grounds 1 (Stadio Filadelfia, opened 17 Oct 1926, coordinates in the notes); squads `1942-43` (Torino, 3 scorers), `1946-47` (Torino, the ten of the Hungary match), `1948-49` (Torino, the 18 Superga players), `1939-40` (Fiorentina and Genova 1893 final XIs), `1949-50` (8 clubs from the 1950 World Cup squads); en + es bios for Mazzola, Novo, Erbstein.

## Tables checked in code
Every row: W+D+L = P and 2W+D = Pts, points non-increasing; goals for = goals against and wins = losses over each table: 1939-40 625, 1940-41 733, 1941-42 687, 1942-43 742, 1945-46 north 455 / centre-south 256 / final 173, 1946-47 1,064, 1947-48 1,200, 1949-50 1,265. 1948-49: goals 1,110 each way, but wins 280 against losses 281 (a page defect, staged as printed and noted in the event). Champions: Inter 1940 (44 pts), Bologna 1941 (39), Roma 1942 (42), Torino 1943 (44), Torino 1946 (final round 22 v Juventus 21), Torino 1947 (63), 1948 (65), 1949 (60; proclaimed 6 May 1949), Juventus 1950 (62). Season end dates are not printed: staged 30 June, year certainty (1949 uses 6 May, day).

## Conflicts and unsure
- Mazzola: Wikidata lists 26 and 29 Jan 1919; the article's 26 Jan is staged. Bacigalupo: Wikidata 12 Feb and 12 Mar 1924; article 12 Feb staged.
- Victim names differ by page: Agnisetta (Arnaldo/Egidio), Corina/Cortina, Biancardi/Bianciardi, D'Inca (Celestino/Celeste); Dino Ballarin is a defender-or-goalkeeper (both pages say goalkeeper). The Italian page gives the funeral on 6 May 1949; the English page gives no date.
- The Grande Torino page has maintenance banners (two references cite unrelated papers); the 1947 Italy XI comes from it and is not cross-checked against a match report. It names Lisbon only as "Portugal" and no season squads, so only men a page places in a season are in squads.
- Title counts: Grande Torino page counts 1942-43, 1945-46 to 1948-49 as five; the 1946 title is "not counted in Serie A statistics" there; the Torino page counts five titles 1942-1949 excluding the 1944 northern title (FIGC honorary 2002).
- 1940 Coppa final XIs: assigned by the scorer Celoria (list 1 = Fiorentina, manager Galluzzi; list 2 = Genova 1893, manager Garbutt); the page does not label them.
- Borelli and G. Neri births: Wikidata prints 1 Jan (year precision); staged as the year. Gipo Poggi: placeholder 1865 (no birth read). Sergio Marchi: Wikidata has two men, the Pisa-born one is staged. Schubert staged `czech-republic` (Czechoslovakia). Yugoslavia has no country slug in use; Croatia (1942) staged as croatia.
- 1947-48 table as printed: Napoli GF 50 GA 46 with 12-10-18, Triestina marked (G) guests.
- `pietro-ferraris-1912` is read as Ferraris II (Torino, Italy); not re-verified from a page that names the year.

## Gaps
- 1946-48 Torino squads beyond the ten named on 11 May 1947; names on the Grande Torino page without a birth (Bodoira, Piani, Vanz, Tomà, Gallea, Mezzadra...) not staged; 1942-43 squad is three scorers only; 1943-44 Spezia and Torino FIAT squads; the 1945-46 final-round match results and dates; Serie A coaches (not on the season pages); Italy XIs for all other matches (the results pages print none; it.wikipedia incontri page 404); Torino youth side names and scores of the last four matches; attendances for Coppa finals; stadium capacities of other grounds (Comunale, San Siro, Penzo...).
- Clubs without a staged record: Atalanta (men in 1950 squad list not given a squad), Como, Padova, Pro Patria, Palermo, Lucchese, Salernitana, Bari, Novara, Sampdoria, Liguria, Modena records not checked here.

## Next
1. Torino 1946-48 line-ups from match reports (Italian pages per season: "Torino Football Club 1946-1947" etc.) and the Primavera side of May 1949.
2. Italy national team 1939-50 line-ups from the Italian federation or it.wikipedia per-match pages; the 1948 Olympic squad.
3. Serie A 1950-51 to 1953-54 and the clubs missing a record (Atalanta, Como, Padova, Pro Patria, Palermo, Lucchese).

## Fold (R-140, 2026-12-02)
- `incoming/R-140/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 61 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939-40/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942-43/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1946-47/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948-49/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949-50/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
