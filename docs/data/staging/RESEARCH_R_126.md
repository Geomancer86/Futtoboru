# R-126 research: England 1938-39 and the 1939-40 abandonment (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-126`: 0 errors (113 new warnings, the usual no-position / XI-only / placeholder kinds). Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (1938-39 Football League, 1939 FA Cup final, 1939-40 Football League, 1939-40 in English football, Football League War Cup, Wartime League, and player/manager pages), rsssf.org (England international results 1930-39, `tablese/eng-intres30.html`, which DOES print an England line-up, captain, referee and coach for every match) and the Wikidata SPARQL endpoint (exact en label, footballer, birthplace, clubs). No curl. Wikipedia 404: `England_v_Germany_(1938)`, `Wartime_football_in_England`, `Harry_Walker_(footballer,_born_1916)`, `Patsy_Gallacher_(footballer,_born_1913)`, `Frank_Gallimore`. rsssf `eng-intres1930.html` 404 (the real page is `eng-intres30.html`).

## Counts
- `era/events.json` 16 new: 4 champion events (First Everton, Second Blackburn Rovers, Third North Barnsley, Third South Newport County) each with the FULL 22-row table, all four checked in code (22 rows, W+D+L = 42, 2W+D = points, GF = GA, wins = losses, points descending) before writing; FA Cup final 29 April 1939 (Portsmouth 4-1 Wolverhampton Wanderers) with both XIs, captains, managers, route; 8 England matches new (14 May 1938 Berlin Germany 3-6 England with the salute; 21 May Zurich; 26 May Paris; 22 Oct 1938 Cardiff; 15 Apr 1939 Hampden; 13 May Milan; 18 May Belgrade; 24 May Bucharest) each with the full England XI, clubs, captain, referee; the 1939-40 League abandonment (First Division table after three matches, checked in code); the regional wartime leagues with winners; the 1940 War Cup final (West Ham 1-0 Blackburn, Wembley 8 June, 42,399).
- `people.json` 39 new: 36 with a sourced birth (Wikidata for 31, Wikipedia pages for 5 whose Wikidata club list failed the test: Harry Walker, Lew Morgan, Jimmy Guthrie, Guy Wharton, and the managers), George Allison (1883-10-24), Wilf Wild (1893, year only), Johnny Cochrane (1865 placeholder, born Paisley, no date anywhere I read).
- `seasons/1938-39/squads.json`: Portsmouth (`fratton-park`) and Wolverhampton Wanderers (`molineux`), the XIs of the final only (marked).
- `proposed/staging_corrections.json` 47 rows (not applied): births, nationality and confidence for 10 of the 14 R-121 placeholders; England XIs appended to the notes of the four existing 1938-39 England events (9 Apr 1938 Scotland, 26 Oct 1938 Rest of Europe, 9 Nov Norway, 16 Nov Northern Ireland); note rows for Muirhead (Preston manager 1936-37), Clem Stephenson (Huddersfield manager 1929-42, birth already 1890-02-06), Bob Kelly (Stockport manager 1936-38), Frank Buckley (Wolves manager).
- No new clubs or grounds (Fratton Park, Molineux, Portsmouth, Wolves all staged/core).

## R-121 placeholders: result
Linked (born, nationality, club test by the player's page): Tom Smith 1909-10-04 (Kilmarnock/Preston, captain 1938), Charlie Thomson 1910-12-11 (Charles Morgan Thomson, Sunderland), Patsy Gallacher = Patrick Gallacher 1909-08-21 (Sunderland 1929-38), Sandy McNab 1911-12-27, Jimmy Dougal 1913-10-03 (page says he played the 1937 final), Joseph Beresford = Joe Beresford 1906-02-26 (Preston 1935-, 1937 runner-up), Jack Smith 1910-09-15 (Sheffield United GK; the page does not say he played the final), Johnny Spuhler 1917-09-18, Fred Rowell 1918-12-31 (1937 Shield for Sunderland on his page), Alexander Hastings 1912-03-17, Willie MacFadyen 1904-06-23 (1938 final on his page).
Not linked: Alex Hall (Alec Hall of Grimsby 1909 and Alex Hall 1908 Hibernian do not fit; no Sunderland page found), Frank Gallimore (no page), Jackie Milne (his page: Blackburn 1935-37, Arsenal 1937-39: not Arsenal in 1936; the staged 1936 entry may be a mis-print of the Wikipedia page or another Milne, left as is).
Corrections to review: `patsy-gallacher-1865` is linked to Patrick Gallacher by club and position only (the Patsy Gallacher article is the Celtic man); `jack-smith-1865-4` likewise by club.

## Flags
- Brief says the League stopped "after three matches (3 Sep 1939)": the page says the last fixtures were Saturday 2 September (the kick-off 26 August; three games each), the abandonment follows the 3 September declaration of war. The event is dated 3 Sep and says so.
- 1939 final: the page headings are swapped (Portsmouth XI under the Wolves heading); assigned by captain, manager and scorers. Positions printed as GK, RB, LB, RH, CH, LH, OR, IR, CF, IL, OL.
- The Wartime League page was read through the summarising fetch and is internally inconsistent (eight divisions, 8,000 / 15,000 gates, a fifty-mile limit); only the winners (from the 1939-40 in English football page) are stated firmly, the rest is marked unconfirmed in the event. The start date is a month (October 1939).
- Berlin 1938: the salute is sourced to the Stanley Matthews article (order via the FA from the British government); no dedicated match article was reachable, so no German XI and no detail of who gave the order beyond that page.
- RSSSF names differ from Wikidata: John Robinson = Jackie Robinson (Sheffield Wednesday), Leslie Smith = Les Smith (Brentford), Albert Beasley = Pat Beasley (staged `pat-beasley-1913`), Walter Boyes = Wally Boyes (`wally-boyes-1913`), Michael Fenton = Micky Fenton, Alec Scott = Alex Scott (Wolves, Wikidata label), William Morris = Bill Morris (one id for England and Wolves). Eddie Hapgood, Ken Willingham, Alf Young, Matthews, Bastin, Copping, Drake, Male, Worrall were already staged (reused). Ronnie Dix has two Wikidata births (12 and 5 Sep 1912, first used); Don Welsh, Tommy Rowe have no country on Wikidata (England assumed).
- Dedupe candidates: `bill-morris-1913` (new) v the placeholder `bill-morris-1865` (another era unless proven); Wikidata `Jimmy Guthrie` Q6200260 lists Crystal Palace and Dundee only (Portsmouth from his Wikipedia page).
- Top scorers named in the champion events (Billington, Hunt, Morton) get no people records. Jack Tinn (Portsmouth manager) and referee T. Thompson are named in the event only; Theo Kelly (Everton manager) and Reg Taylor (Blackburn) were not read.
- Task wording "Bob Kelly / Johnny Cochrane / Tom Muirhead": Bob Kelly (staged `bob-kelly-1893`) was Stockport manager to 1938, not a 1938-39 manager of a club here; Muirhead (`tommy-muirhead-1897`) managed Preston only in 1936-37; both only got notes.

## Gaps
- England 1938-39 away/home matches before the 1938 Berlin tour have all XIs now; the German, Swiss, French, Welsh, Scottish, Italian, Yugoslav and Romanian XIs are not read (RSSSF page gave England only). Wembley coordinates/capacity not read. League AGM votes (Ipswich Town elected) and re-election votes not read. The 1938 Charity Shield squads (September 1938, season 1938-39) are not staged.
- Full 1938-39 club squads: none (final XIs only).

## Next batch ideas
1. The England opponents of 1938-39 (Germany XI of Berlin 1938, Italy 1939, Scotland 1939) from per-match pages, plus Hampden 149,269 crowd context.
2. The 1938 Charity Shield (Arsenal v Preston, September 1938) squads and the 1939 FA Cup semi-finals (Portsmouth 2-1 Huddersfield, Wolves 5-0 Grimsby) with XIs.
3. Wartime football 1939-45: the regional leagues' tables, the War Cups, guest players and the Wembley wartime internationals.

## Fold (R-126, 2026-12-02)
- `incoming/R-126/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 45 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/1938-39/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'charlie-thomson-1865-2', 'country', '"scotland"')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'charlie-thomson-1865-2', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
