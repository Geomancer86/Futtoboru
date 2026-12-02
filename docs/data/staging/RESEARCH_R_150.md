# R-150: the 1948 London and 1952 Helsinki Olympic football tournaments

Validated: `python tools/data/staging.py validate --incoming R-150` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "Football at the 1948 Summer Olympics" and "... 1952 Summer Olympics" (all matches; scorers, referees, attendances, venues; gold-final XIs; first 100,000 characters of each, the rest held only name lists), their "Men's team squads" pages (read in three slices each; 1948 Yugoslavia and 1952 Hungary/Yugoslavia/Sweden/USSR/West Germany tables complete, see gaps), "Great Britain Olympic football team" (Busby), "Wembley Stadium (1923)", "Selhurst Park", "Griffin Park", "Champion Hill Stadium", "Green Pond Road", "Ilford F.C.", "Helsinki Olympic Stadium", "Ratina Stadium", "Veritas Stadion", "Lahden kisapuisto", "Arto Tolsa Areena", "Budapest Honvéd FC", "GNK Dinamo Zagreb", "PFC CSKA Moscow", "FC Dynamo Moscow", "FC Spartak Moscow", "Csepel SC"; sv.wikipedia "Fotboll vid olympiska sommarspelen 1948" and "... 1952" (cross-check of every score, scorer, referee and attendance); hu.wikipedia "Labdarúgás az 1952. évi nyári olimpiai játékokon" (Hungary-Romania, Hungary-Italy only).
Dead (404, not retried): en "Football at the 1948/1952 Summer Olympics - Men's tournament", "Champion Hill (stadium)", "Lynn Road (stadium)", "Kupittaa Stadium", "Lahden kisapuisto" (first try), "Töölö Football Stadium" (the URL returned the page of the 2000 Bolt Arena, discarded, nothing staged from it). sv pages: line-ups "not yet written" (red link); no XIs anywhere except the gold finals.

## Counts (incoming/R-150)
events 43: 1948: 13 new matches + gold final (with both XIs, managers Raynor and Arsenijević) + tournament summary; the 3 matches already staged (Netherlands-Ireland R-139, Italy-USA and Denmark-Italy R-140) are NOT duplicated, notes appended through `proposed/staging_corrections.json` (3 event rows). 1952: 25 matches (9 preliminary, 9 first round incl. the Yugoslavia-USSR 5-5 and the 3-1 replay with a neutral context line, 4 quarter-finals, 2 semi-finals, bronze) + gold final (both XIs, Sebes and Arsenijević) + tournament summary. Every match carries score, scorers, referee, attendance, venue. Great Britain staged as `england`, Yugoslavia as `serbia`, West Germany as `germany`, USSR as `russia` (note), Republic of China as `china`, Netherlands Antilles as `netherlands`.
people 142 new (27 existing men reused); grounds 11 (Selhurst Park, Griffin Park, Champion Hill, Green Pond Road, Lynn Road, Helsinki Olympic Stadium, Töölön Pallokenttä, Ratina, Kupittaa, Lahden kisapuisto, Kotkan urheilukeskus; Wembley, Highbury, Craven Cottage, White Hart Lane, Goldstone Ground, Fratton Park reused); clubs 6 (Honvéd, Dinamo Zagreb, CSKA/CDSA Moscow, Dynamo Moscow, Spartak Moscow, Csepel) with en + es histories; squads `1948` 19 club rows, `1952` 18 club rows (Olympic squad men placed by the pages, not full club squads).
Great Britain 1948: Busby is the manager on both pages (his person record matt-busby-1909 already exists); Denmark's head coach Reg Mountford; Sweden Raynor. Managers are in event notes only (no person records).

## Conflicts and unsure
- Printed birth differs from the staged one (existing id kept): Rajko Mitić 19 Nov 1922 (page, both years) v 6 Sep 1922 staged; Vladimir Beara 28 Aug 1928 v 2 Nov 1928; Božo Broketa 24 Dec 1922 v 1921-12-24; Stellan Nilsson 22 May 1922 v 28 May 1922.
- The 1952 Yugoslavia squad row prints Zlatko Čajkovski as born 5 February 1934 (Partizan); taken as a page error for the same man as 1948 (24 Nov 1923, the RH of the 1952 final), mapped to `zlatko-cajkovski-1923`.
- Andy Aitken and James McColl (GB 1948, Queen's Park) are different men from the staged 1877/1892 namesakes: new ids with `-2`-style slugs by birth year.
- Hungary-Romania 15 July 1952: the hu page prints 14,000 and referee Nikolay Latyshev; en and sv print 10,588 (en kept, hu in the note).
- Italy-USA 1948 etc.: Caprile minutes 50' (sv) v 67' only on en; Netherlands-Ireland: the en page prints "Smith 52'" for Ireland, sv Brendan O'Kelly (R-139 note says O'Kelly).
- Yugoslavia-Turkey 1948 venue: en "Lynn Road, Ilford", sv "Cricketfield Stadium"; en used.
- The en 1948 infobox says 13 venues in 3 cities; only 11 are named. The Green Pond Road page says Turkey beat "Taiwan" (en tournament page: Republic of China).
- Ground figures: capacities of the English grounds are present-day infobox figures (not 1948); Helsinki and Finnish grounds use the 1952 venue table, the page's present figure is in the note. Lynn Road's coordinates on the Ilford page are the club header's, so none given as the ground's.
- Great Britain players are staged under the club's country (Queen's Park, Queen of the South: scotland; Belfast Celtic: ireland; Pembroke Borough, Troedyrhiw: wales; the rest england); Soviet men by club country (Dinamo Tbilisi: georgia); nationalities were not read. Ronald Phipps, Doug Smith (GB stand-bys), Branko Kralj, Nikola Radović, Gert Schuster have no birth printed: 1865 placeholders.
- West Germany's Fortuna Düsseldorf, Karlsruher FV and Karlsruher FC Phönix were mapped to the staged clubs of the same name (Phönix to `phoenix-karlsruhe`); MTK Hungária to `mtk-budapest`; Hungary's Honvéd to a new record (not the Kispest club of earlier lanes, none existed).

## Gaps
- Line-ups of all matches except the two gold finals (the tournament pages print none; the sv "Laguppställningar" article does not exist; no "Men's tournament" page).
- 1948 Yugoslavia squad: the squads page extract dropped the rows between Rajko Mitić and Franjo Šoštarić (and the row before Šoštarić); the 16 + 7 men read are staged, others, if any, are missing. 1948 Sweden/Denmark/GB squads complete. 1952 Sweden stand-bys (eight names, prose only) and the Norway, Poland, Italy, Brazil, Austria, Turkey etc. squads not staged; Great Britain 1952 (Luxembourg 5-3) squad not read.
- Club entries for men whose clubs have no record: IFK Göteborg, Degerfors IF, Djurgårdens IF, Helsingborgs IF, Örebro SK, Motala AIF (left to R-149, Scandinavian clubs), BK Frem, Esbjerg, B 93, ØB, Odense, Køge, AGF, Pembroke Borough, Barnet, Troedyrhiw, Walton & Hersham, Enfield, Barry AFC, Spartak Subotica, Vojvodina, Lokomotiva, BSK, Vasas, Dorogi Bányász, Salgótarjáni BTC, VVS Moscow, Zenit, Torpedo, Dinamo Tbilisi and the West German amateur clubs.
- Places for the Finnish towns (Helsinki, Tampere, Turku, Lahti, Kotka); Töölön Pallokenttä opening and coordinates; official reports of the Games (not on a page read).

## Next
1. The 1952 teams' squads not read (Brazil, Italy, Austria, Denmark, Poland, Turkey, Egypt, Great Britain) and the 1948 teams without squads (Italy, Netherlands, France, Turkey, Austria) with their clubs.
2. The 1954 World Cup (Switzerland) with XIs, Hungary's Golden Team lost final.
3. The missing men and clubs of the gap list: Vasas, Dorogi Bányász, Vojvodina, Spartak Subotica, VVS Moscow, Dinamo Tbilisi, Zenit Leningrad (1952 USSR men), and the Finnish places.

## Fold (R-150, 2026-12-02)
- `incoming/R-150/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 137 new, 0 identical, 5 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948/squads.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1952/squads.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gunnar-gren-1920` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nils-liedholm-1922` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bertil-nordahl-1917` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `gunnar-nordahl-1921` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `stig-nystrom-1919` differs from the top-level record (top-level kept, sources/notes merged)
