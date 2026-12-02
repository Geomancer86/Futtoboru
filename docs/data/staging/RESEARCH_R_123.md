# R-123: Western Europe 1914/15-1934/35 (France, Netherlands, Belgium, Switzerland)

Validated: `python tools/data/staging.py validate --incoming R-123` -> 0 errors.

## Counts
events 139 (all `press`, news-only), clubs 18 (8 with ids new to staging in France incl. Sochaux, Sete, Cannes, Montpellier, Excelsior Roubaix, CASG, Strasbourg, Fives; 4 Swiss, 1 Belgian, 5 Dutch), grounds 4, people 16 (15 with Wikidata births, Hebdin a placeholder), en + es histories for 14 clubs. No squads (see gaps).

## Sources read (WebFetch, no bot check or refusal)
en Wikipedia: Coupe de France, List of Coupe de France finals, French Football Federation, Ligue 1, 1932-33 / 1933-34 / 1934-35 French Division 1, List of Dutch football champions, KNVB Cup, 1918-19 / 1928-29 / 1934-35 Netherlands Football League Championship, Belgian First Division A, Swiss Super League, List of Swiss football champions, Swiss Cup, Football at the 1920 Summer Olympics, club pages (Sochaux, Olympique Lillois, FC Sete, AS Cannes, Montpellier, Servette, Young Boys, Lugano, Basel, Lausanne-Sport, Grasshopper, Lierse, PSV, Be Quick 1887, NAC Breda, Heracles, RCH), Stade Auguste-Bonal, Stade olympique Yves-du-Manoir; fr Wikipedia Coupe de France 1917-1918 and the France national team year pages 1920, 1925, 1930, 1934, 1935; Wikidata SPARQL (one query for 18 names). Pages were read through the fetch tool's summariser, so scores and dates are as it reported them.
Dead (404): fr Palmares de la Coupe de France, fr Excelsior Athletic Club de Roubaix, en France national team results (1904-1939), en Excelsior Athletic Club.

## Formats (for later competitions.json entries)
- France: Coupe Charles-Simon (CFI approval 28 Dec 1916), first final 5 May 1918; FFFA formed 7 Apr 1919. Professional Division 1: voted July 1930 (128-20), started 1932-33: 20 clubs in two groups of ten, group winners meet in a final (Antibes disqualified, Cannes played), bottom three of each group relegated; single 14-club league 1933-34, 16 clubs 1934-35 (30 matches, 2 points a win).
- Netherlands: five regional Eerste Klasse divisions (East, North, South, West-A/West-B) with the winners in a round-robin championship round (5 clubs, 8 matches each, 1918-19, 1928-29, 1934-35); KNVB Cup irregular (not played 1918-19, 1921-24, 1928-29, 1930-31, 1932-33).
- Belgium: one league table of 12 clubs (14 from 1920-21), no play-offs, no championship 1914-19.
- Switzerland: Serie A (top flight) champions with runners-up; Swiss Cup from 1925-26 (before it the Anglo Cup and the Och Cup).

## Conflicts and unsure
- The 1918 Coupe de France winner: the list of finals and fr page say Olympique (de) Pantin; the en Coupe de France page's table says "Olympique de Paris". Pantin used (staged club `olympique-de-pantin`). Same table names Olympique de Paris as 1921 runner-up where the list says Pantin; list used.
- AS Cannes founded 1902 (history) v 1909 (notable players); Be Quick 10 April v 4 October 1887; Servette March 1890 (rugby) v 17 Jan 1900 (infobox); PSV 1928-29: club page says a 5-1 final v Velocitas, season page a round-robin table (table used); Sochaux capacity 20,025 (stadium) v 20,005 (club).
- The KNVB Cup table carries unexplained footnote digits on some clubs; ignored.
- Georges Hebdin: Wikidata Q373761 holds two birth dates (1889 and 1895): staged as 1865 placeholder. Laurent Di Lorto 1 Jan 1909 is probably year precision only.
- `czech-republic` stands for Czechoslovakia (as R-120); Yugoslavia has no core country, so the 16 Dec 1934 France-Yugoslavia event is scoped to France only.
- Ground records: capacities are the page's current or opening figures; Charmilles 14,000 is the first-day crowd. No coordinates for Charmilles/Wankdorf/Esserberg (not printed); Bonal coordinates in its notes.

## Gaps
- No Coupe de France final XIs, no Division 1 squads, no Dutch/Belgian/Swiss squads: the pages read name no club men for a season (Sochaux key players are listed without seasons). The France year pages print minutes only, so no France XIs; the 1934 and 1930 World Cup XIs are the R-120 and earlier ones.
- Dutch, Belgian and Swiss internationals 1914-35, Belgian runners-up and the Belgian Cup, Dutch 1914-35 season pages other than three, Swiss Cup venues/dates, Stade Pershing/Bergeyre and the Coupe finals' attendances beyond the list, Olympique Lillois' ground (Stade Henri-Jooris, 15,000) not staged as a ground.
- 1920 Olympic gold: final already staged (check by the PM: the list page says awarded 2-0 after Czechoslovakia left at 39'); 12 of the 14 Belgian medal men staged here; Emile Hanse and Louis van Hege not found on Wikidata by exact name.
- Istvan Lukacs (Sete top scorer), Conrad Ross, Maurice Bailly, Etienne Mattler's club records: Lukacs and the managers not staged (no birth read).

## Next
1. Belgian and Dutch national team results 1914-35 (nl/fr Wikipedia year pages) and Swiss internationals with scorers.
2. Coupe de France line-ups via fr Wikipedia per-season pages ("Coupe de France de football 1933-1934" etc.) and Division 1 seasons' squads (Sochaux, Sete, Marseille).
3. Belgian Cup/Swiss grounds (Hardturm, Pontaise, Stade Pershing) and the Swiss Nationalliga 1931 reform.

## Fold (R-123, 2026-12-02)
- `incoming/R-123/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 139 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 13 new, 0 identical, 3 differing, 0 squads unioned
- `text/en/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jean-de-bie-1892` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `fernand-nisot-1895` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joseph-musch-1893` differs from the top-level record (top-level kept, sources/notes merged)
