# R-109: Germany 1919-1926 (German finals 1920-26, regional champions, DFB amateur rules, internationals)

Validated: `python tools/data/staging.py validate --incoming R-109` -> 0 errors.
Counts: clubs 9, grounds 7, places 4, people 145 (113 with Wikidata births, 32 placeholders at 1865), events 50 (7 finals + the 1922 replay, 6 regional-champion summaries, 3 DFB amateur-rule events, 24 internationals 1920-26 with XIs, 9 club foundings/openings), squads 14 (the two XIs of each final 1919-20 to 1925-26), en + es histories for 9 clubs.

Ids reused: `1-fc-nuernberg`, `spvgg-fuerth`, `hertha-bsc`, `sportpark-ronhof-fuerth`, `sc-germania-hamburg`, `hamburger-sc-1888` (predecessors, not split), people `georg-wellhofer-1893`, `hans-schmidt-1893`, `hugo-fick-1891`, `georg-wunderlich-1893`, `eduard-pendorf-1892`, `paul-pompner-1892`.

## Sources
English Wikipedia: the seven German football championship pages 1920-1926 (XIs, results, referees, attendances); Southern, Western, Northern and Central German football championship; Germany national team results 1908-1929 (results, scorers, attendances, referees); Hamburger SV, FC Bayern Munich, Borussia Dortmund, FC Schalke 04, Eintracht Frankfurt, FSV Frankfurt, SC Union 06 Berlin, FC Wacker München, Deutsche Bank Park, Football in Germany. de.wikipedia: Deutsches Stadion (Berlin). DFB Datencenter (Germany 4-3 Austria, 13 Jan 1924, XI). fussballdaten.de match pages (Germany's XI for the other 23 internationals; the pages print a "Kader im Spiel" list of 11 and no formation, so positions are not staged). bpb.de "Der lange Weg zum Profi" and fussball.de / hfv-online.de (via a web search summary) for the DFB amateur rules. Wikidata SPARQL (births, matched by exact German label; Q ids in each person's sources).

## Format (for a later competitions.json entry)
- 1920: 8 clubs (seven regional champions plus holders Fürth), knockout, one match per tie, 16 May to 13 June; 1921: 7 champions, Nürnberg (holders) bye in the quarter-finals; 1922: 8 clubs (regional champions plus holders), 21 May to 6 Aug, the final abandoned twice (darkness after 189 minutes; Nürnberg down to seven men) and no champion; 1923: 7 regional champions only (no holder, as 1922 had no champion), VfB Königsberg with a bye and a quarter-final replay; 1924: 7 champions, Duisburg bye; 1925: enlarged to 16 clubs (champions and runners-up of the regional championships, plus extra qualifiers) with a round of 16; 1926: 16 clubs again (Southern Cup winner and a third Western place added).
- Neutral venues: Frankfurt 1920, Düsseldorf 1921, Berlin 1922-24, Frankfurt Waldstadion 1925-26. Attendances 27,000 to 64,000 (1923). Referees: Bauwens (Cologne) 1920-22, Brucker (Stuttgart), Seiler (Mittweida), Guyenz (Essen), Spranger (Glauchau).
- Finals: 1920 Nürnberg 2-0 Fürth; 1921 Nürnberg 5-0 Vorwärts 90; 1922 HSV 2-2 Nürnberg and 1-1 (both abandoned, no champion); 1923 HSV 3-0 Union Oberschöneweide; 1924 Nürnberg 2-0 HSV; 1925 Nürnberg 1-0 a.e.t. FSV Frankfurt; 1926 Fürth 4-1 Hertha BSC.
- Regional champions are in the six `press-1920-26-*` events (Southern, Western, Northern, Central, Brandenburg, Baltic and South-Eastern).

## Conflicts and unsure
- 1920 page: the region column attaches Nürnberg and Fürth to the wrong titles in the extracted table (Fürth listed as Southern champion and holder); the matches are consistent.
- 1922 Northern championship: the page's table gives HSV as champion, its text says none was decided.
- 1925 qualifiers: the extracted table is garbled (Duisburg listed twice, VfR Mannheim as a Western third place, a nameless Southern extra qualifier). Western 1925: the Western page says Duisburger SV, the German-championship page Schwarz-Weiß Essen. Southern 1925 runner-up: FSV Frankfurt or VfR Mannheim.
- 1926 Southern: the Southern page table appears to swap Bayern and Fürth; the German-championship page and the Bayern page say Bayern won (followed).
- 1924-01-13 Germany 4-3 Austria: the English page has Auer 24, Franz 35, 42 pen., 72; the DFB Datencenter has Auer 22, Franz 33, 41 pen., 73 and Austrian goals at 68, 78, 83.
- Fussballdaten half-time scores and goal minutes differ from the English results page for several matches; XIs were taken from fussballdaten only (Datencenter for 1924-01-13). Some Wikipedia name forms differ (Heiner/Heinrich Stuhlfauth, Lony/Leonhard Seiderer, Tull/Otto Harder, Ali/Albert Beier, Hanne/Johannes Sobek, Sepp/Josef Herberger and Pöttinger) and were matched.
- Wikidata duplicates with two birth dates (J. Müller, Leuschner, Tewes, Au, Kutterer, Ritter), a Papua New Guinea birthplace for Hörgreen, and namesakes (Karl Schneider: two men, club not known; Karl Schulz: three items; Hans Lang by name only). 32 men are placeholders: obscure finalists whose Wikidata items are 1850-01-01 or 1900-01-01 stubs were deliberately not used.
- Union Oberschöneweide: the page says the current SC Union 06 Berlin was founded in 1950 and that the predecessor was FC Olympia (1906); stored as a separate club (`sc-union-oberschoeneweide`, founded 1906), distinct from `union-92-berlin`. BFC Vorwärts 90 has no founding year (its Wikipedia page 404).
- Brief premise: there was no 1925 Wiesbaden debate. The DFB board met in Hannover in February 1925 and rejected professionalism; the Bundestag in Wiesbaden that took up professional football was in October 1932 (sources disagree on its outcome). The 1925 event is staged as Hannover; the 1932 Wiesbaden meeting is outside this batch (next-batch idea).
- Germany played no international in 1923 (the results page goes from 2 July 1922 to 13 January 1924).

## Gaps (source ceiling)
- Positions of the international XIs (fussballdaten prints squads without formation), Germany coaches (the DFB page names none; Otto Nerz first match 31 Oct 1926 per the results page; Bob Glendenning appears on the 1926 page without a stated role), substitutions beyond those noted.
- Final XIs for the quarter- and semi-finals; scorers outside the finals; Baltic, South-Eastern and Berlin regional pages (Berlin-Brandenburg page 404; Baltic and South-Eastern not read).
- Zabo, Rothenbaum, Ronhof capacities and openings; Bayern, Dortmund, Schalke grounds before 1926 (pages silent); the Max-Morlock page does not cover the Zabo; the de.wikipedia Zabo page 404; the Rothenbaum article not reached (disambiguation only).
- Births: 32 placeholders (list in people.json notes); birthplaces are in notes only (no place ids per man).
- No histories for people (Stuhlfauth, Kalb, Harder had no biography page read); sportspeople pages not fetched.
- Place coordinates for the four new places are the Wikipedia infobox values from memory, not re-read in the session (confidence unverified).

## Next
1. Germany 1926-1933 (Southern, Western and Northern leagues, the 1932 Wiesbaden Bundestag and the Berufsspieler-Satzung, the 1927 to 1933 finals, Otto Nerz era internationals).
2. German clubs of the Ruhr and Berlin: Schalke 04 1926-34, Dortmund 1926 Rote Erde, Hertha BSC, Arminia Bielefeld, Duisburger SpV, Holstein Kiel 1926 with XIs and births via Wikidata; the placeholder men of this batch (32) via de.wikipedia player pages.
3. Quarter- and semi-final XIs and the 1925-26 round-of-16 clubs (Fortuna Leipzig, Altonaer FC 93, Breslauer SC 08, Norden-Nordwest) with the 1919 Northern/Central champions.

## Fold (R-109, 2026-12-02)
- `incoming/R-109/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 50 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 145 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922-23/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
