# R-122: Central Europe 1914-35 and the Mitropa Cup 1927-35

Validated: `python tools/data/staging.py validate --incoming R-122` -> 0 errors.
Counts: people 72 (about 50 with Wikidata births; the rest placeholders at 1865), clubs 3 (Admira Wien, Viktoria Zizkov, Bocskai), grounds 5 (Hohe Warte, Praterstadion, Letna, Ulloi ut, Hungaria korut), events 90 (Mitropa founding, 8 finals and the 1932 abandoned semi-final/scratched final; Austrian champions 1915-35 (21), Hungarian 1917-35 (19), Czechoslovak 1925-35 (11); three professional-league events; the end of the Wunderteam unbeaten run on 7 Dec 1932 and 24 matches 22 Feb 1931 to 10 Dec 1933), squads 8 (final XIs of 1927, 1928, 1930, 1931, marked as XIs not squads), en + es histories for 7 clubs and Meisl and Sindelar.

## Sources
Fetch tool, en Wikipedia: Mitropa Cup and the season pages 1927-1935 (finals with dates, venues, scorers, attendances, referees; XIs only for 1927, 1928, 1930, 1931), Wunderteam, Hugo Meisl, Matthias Sindelar, List of Austrian football champions, Austrian Football Bundesliga, Nemzeti Bajnoksag I, Czechoslovak First League, Austria national football team results (1930-1959), club pages (Admira, Viktoria Zizkov, Bocskai, First Vienna, Ferencvaros, MTK, Hakoah) and stadium pages (Hohe Warte, Ernst-Happel-Stadion, Letna, Stadion Albert Florian). Wikidata SPARQL (query.wikidata.org) for births. Web search for the two named XIs (England 4-3 Austria 1932: englandstats, englandfootballonline, eu-football; Austria 5-0 Scotland 1931: a German match report on austriasoccer.at and the gottfriedfuchs blog).
Dead: en Wikipedia "Austria national football team results (1930-1939)" and "(1914-1929)" (404; the pages are 1930-1959 and 1902-1929, and the 1914-29 part of the latter lay beyond the 100000 characters read, so Austria matches 1914-29 are not staged); "Scotland v Austria (1931)" (404).

## Conflicts and unsure
- Czechoslovakia is staged as `czech-republic` (proposal 8) on every record. Raymond Braine is `belgium`, John Dick `scotland`.
- 1930 second leg 11 vs 12 Nov (11 used); 1933 second leg 8 vs 9 Sept (9 used). The 1935 second leg is printed "Masaryk-Stadion, Prague" and is not linked to Letna.
- Scotland 1931 scorer minutes differ (results page: Schall 27', Zischek 29', 69', Vogl 49', Sindelar 79'; another source Schall 8', Zischek 13', Sindelar 77'). The Austria XI comes from a German match report seen only through a search summary.
- Unbeaten run: 14 matches 12 Apr 1931 to 23 Oct 1932 by the results page, "until 7 Dec 1932" on the Meisl page (the England loss ends it).
- Wikidata duplicates and doubts: Hiden (9 or 19 March 1909), Adelbrecht, Frithum, Kohut, Meisl (a second item 1878), Karl Gall (two men), Johann Hoffmann and Johann Richter (many namesakes), Erdl matched to the article Franz Ertl, John Dick (article title 1876, Wikidata 1877-01-29; not proven to be the staged placeholder `john-dick-1865`), Ferdinand Hajny (new placeholder, not the staged Miroslav Hajny).
- Hungarian 1914-16 championships are "unofficial" in the table and 1914-15 was cancelled; the page lists champions only (no runners-up). The Czechoslovak page has no 1926 row ("1925-26" is given as Sparta). Austrian wartime format is not described. SV Amateure (1923-24, 1925-26) is Austria Wien. The Ferencvaros page lists Mitropa wins 1928 and 1937 only (the 1935 final comes from the season page).
- Bocskai is a Debrecen club (the page).

## Gaps (source ceiling)
- XIs of the 1929, 1933, 1934, 1935 finals (pages print none; 1932 had no final); Austria XIs other than 16 May 1931 and 7 Dec 1932; Austria matches 1914-30 and 1934-35; Hungarian runners-up; Vienna clubs' squads per season.
- Grounds: Pfarrwiese, Slavia's Eden, Hakoah's Prater ground, MTK capacity.
- Not staged as clubs: Roma, Fiorentina, Napoli, Gradjanski Zagreb, BSK, Hajduk Split, Kladno, Teplice, Zidenice, Plzen, Szeged, Brigittenauer AC, SC Rudolfshuegel (names only in event notes).

## Next
1. Hungary 1914-35 season pages (runners-up, scorers, Sarosi, Schlosser), the Austrian Cup from 1919, the Czechoslovak Cup.
2. Austria, Hungary and Czechoslovakia matches 1914-30 from the 1902-1929 results page beyond character 100000, with XIs from de/hu/cs Wikipedia.
3. Mitropa Cup rounds before the final (dates, scorers) and the 1920s Sparta/Slavia squads.

## Fold (R-122, 2026-12-02)
- `incoming/R-122/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 72 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 7 new, 0 identical, 2 differing, 0 squads unioned
- `text/es/history.json`: 7 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - text/en/history.json: club `first-vienna-fc` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `hakoah-vienna` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `first-vienna-fc` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `hakoah-vienna` differs (the longer text kept, sources unioned)
