# R-219: Continental Europe 1986-87 to 1989-90 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-219`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so scores are `unverified`.

## Counts (incoming/R-219)
- `era/events.json` 171 (all `press`, news-only): 28 league tables checked in code (Bundesliga, Serie A, La Liga, Eredivisie, French Division 1, Primeira Divisao, Belgian First Division, 1986-87 to 1989-90); 103 European Cup ties without a British or Irish club (first round to semi-finals, legs with scorers where printed; aggregates checked in code against the legs); the four European Cup finals (Porto 2-1 Bayern 1987, PSV v Benfica 1988 on penalties, Milan 4-0 Steaua 1989, Milan 1-0 Benfica 1990) with both XIs, substitutes and managers; Cup Winners' Cup finals 1987-90 and UEFA Cup finals 1988-90 (both legs) and Super Cups 1986-89 with XIs in the notes; Euro 1988: 7 qualifying groups (tables recomputed in code from the results for groups 1, 2, 3, 5; groups 4, 6, 7 only the non-British matches), 6 Group 1 matches, Netherlands v USSR, both semi-finals and the final with both XIs; DFB-Pokal finals 1987-90 and Copa del Rey finals 1987-90 (XIs for the Copa).
- `people.json` 76 new men: 66 with a Wikidata birth (exact label, footballer, club list holding the club the page places him at; Evani year only, Wikidata gives 1 January), 10 placeholders (1865). 33 existing men reused by id (exact name, not placeholders) and 2 existing placeholders reused (Joao Pinto at Porto, Gabi Balint).
- `seasons/1986-87` to `1989-90/squads.json`: 8 club-season entries from the four European Cup finals (XI, substitutes). Other finals' men stay in the event notes only.
- No new clubs: Bayern, Porto, PSV, Benfica, Milan, Steaua reuse staged ids.

## Tables checked in code
25 of 28 clean. Left as printed: Serie A 1986-87 (Udinese 15 points, 9 below 2W+D; no reason read), Serie A 1987-88 (Empoli 20 points, a 5-point penalty noted on the page), La Liga 1986-87 (a six-club championship group from a larger competition, so wins != losses by design). French Division 1 1988-89 is on three points for a win (table recomputed that way).

## Sources read (fetch tool)
en.wikipedia: 28 league season pages, European Cup season pages 1986-87 to 1989-90 (first 200,000 characters), the four European Cup finals, Cup Winners' Cup finals 1987-90, UEFA Cup finals 1988-90, Super Cups 1986-89, UEFA Euro 1988 (first 100,000 characters), Euro 1988 final, UEFA Euro 1988 qualifying (first 100,000 characters), DFB-Pokal 1986-87 to 1989-90, Copa del Rey finals 1987-90. query.wikidata.org SPARQL (seven batches, 340-460 characters).

## Skipped on purpose
Every tie and final with an English, Scottish, Welsh or Irish club (Celtic, Rangers, Linfield, Glentoran, Dundalk, Derry City, Shamrock Rovers; Dundee United's 1987 UEFA final), Ireland's and England's Euro 1988 matches, matches v British nations (qualifying groups 4, 6, 7 reduced to non-British matches), the Intercontinental Cups and every 1990 World Cup match and qualifier.

## Conflicts and unsure
- Home/away of each European Cup leg is not staged (the summariser does not settle it); scores are first-named club first.
- 1986-87 first-round second legs: the date is printed for four ties only; the others use 1 Oct 1986 (dateCertainty month). Besiktas v APOEL walkover is dated 5 Nov 1986 (month).
- 1987-88 Benfica v Partizani: first leg 4-0 and a disqualification; the second leg is printed both as 0-3 and as a walkover, so no aggregate is asserted. 1988-89 Milan v Red Star second leg: 9 Nov abandoned in fog at 1-0, replayed 10 Nov 1-1 a.e.t.
- 1989-90 Bayern v 17 Nentori first leg: scorers not staged (the summary put them on the wrong sides).
- 1987-88 Super Cup second leg: the page prints Ajax's manager as Spitz Kohn and the same eleven for both legs as the first. Euro 1988 final attendance 62,770 in the match box and 72,308 in the summary.
- Placement of line-ups under swapped headings (1988 CWC, 1988 UEFA first leg, 1989 UEFA second leg, 1990 UEFA, Copa del Rey 1988-90) was done by scorers, managers and names, as the notes say.
- `hans-gillhaus-1963` (existing) has country scotland: probably an error of an earlier lane (he is Dutch, same birth date); not changed. `lothar-matthaus-1865`, `augusto-inacio-1865`, `antonio-andre-1865`, `paulo-futre-1865`, `rui-aguas-1865`, `tudorel-stoica-1865` and `diamantino-1865` in staging are probably the same men as the new `*-year` records: dedupe candidates for the PM (new id kept, placeholder to merge).
- Steaua: Wikidata club lists use FCSB; accepted as the same club (as in R-214).
- Placeholders: Festas, Silvino, Samuel, Alvaro, Hernani, Vata, Jose Carlos, Diamantino, Dan Petrescu, Petre Bunaciu (new; Wikidata had no exact-label footballer row, or none whose clubs hold the club) and the reused Joao Pinto and Gabi Balint.

## Gaps (source ceiling and time)
- Eastern European league tables 1986-90, Dutch/Belgian/Portuguese cup finals, Coppa Italia and Coupe de France finals not read; DFB-Pokal finals print no XIs; DFB-Pokal 1988 final detail cut off.
- Euro 1988 group matches other than the six Group 1 games (no XIs except the final), semi-final XIs, qualifying dates and scorers; the last 50,834 characters of the Euro 1988 page and the Euro 1988 qualifying page after 100,000 characters.
- Cup Winners' Cup, UEFA Cup rounds before the finals; the last ~50,000 characters of each European Cup season page; first-round first legs for 1989-90 beyond the printed scores; second-leg scorers for a few first-round ties.
- Squads for the Cup Winners' Cup, UEFA Cup, Super Cup, Euro 1988 and Copa del Rey men (XIs are in the event notes only).

## Next
1. Cup Winners' Cup and UEFA Cup 1986-87 to 1989-90 non-British ties round by round; Eastern European league tables 1986-90; Coppa Italia and Coupe de France finals.
2. Euro 1988 squads page (national-team men with Wikidata births) and the group-match XIs; KNVB Cup, Taca de Portugal and Belgian Cup finals.
3. Full club squads for Milan 1987-90, Real Madrid 1986-90 (Quinta del Buitre), PSV 1987-89, Napoli 1986-87 and 1989-90 with Maradona.

## Fold (R-219, 2026-12-02)
- `incoming/R-219/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 171 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 76 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1986-87/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1987-88/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1988-89/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1989-90/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
