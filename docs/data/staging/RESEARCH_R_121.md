# R-121 research: England 1935-36 to 1937-38 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-121`: 0 errors (205 new warnings, the usual no-position / XI-only / placeholder kinds). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1935-36, 1936-37, 1937-38; FA Cup final pages 1936-38; FA Charity Shield pages 1936-38; Ted Drake; Battle of Highbury; England results 1930-59 list), rsssf.org (England international results 1930-39) and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool: births by exact en label, birthplace P19, country for sport P1532, clubs P54). No curl. englandfootballonline.com refused the fetch (ECONNRESET): dead, not retried. Wikipedia 404: `List_of_England_national_football_team_results_(1930-1939)` and similar names (the real page is `England_national_football_team_results_(1930-1959)`).

## Counts
- events.json 38: 12 champion events (First, Second, Third North, Third South for 1935-36, 1936-37, 1937-38), each with the FULL 22-row table; all 12 checked in code (22 rows, W+D+L = 42, 2W+D = points, goals for = goals against, wins = losses, points descending) before the file was written, 0 failures. 3 FA Cup finals (1936 Arsenal 1-0 Sheffield United, Drake 74'; 1937 Sunderland 3-1 Preston; 1938 Preston 1-0 Huddersfield aet, Mutch penalty 119') with both XIs, captains, managers and routes; 3 Charity Shields (1936 Sunderland 2-1 Arsenal, 1937 Manchester City 2-0 Sunderland, 1938 Arsenal 2-1 Preston); Drake's 7 goals at Villa Park (14 Dec 1935, Aston Villa 1-7 Arsenal); the Battle of Highbury (England 3-2 Italy, 14 Nov 1934) with both XIs; 18 England home internationals 1932-38 (Wembley, Highbury, White Hart Lane, Stamford Bridge, Blackpool, Newcastle, Goodison, Molineux, Stoke, Middlesbrough, Old Trafford; RSSSF dates, venues, attendances, scorers).
- people.json 79 new: 65 with a Wikidata birth (strict rule: exact label and a club of the event in his Wikidata club list), 14 placeholders (1865, country assumed England). Reused: George Male, Hapgood, Herbie Roberts, Hulme, Alex James, Bastin, Frank Moss (1909), Britton, Swift, Dale, Bobby Marshall (1903), Bray, Toseland, Herd, Tilson, Brook, Leslie Jones, Mountford, Alf Young, Monti, Orsi. The nine other Italy men of 1934 are new (Attilio Ferraris is not `pio-ferraris-1899`).
- seasons squads (XIs only, marked, all with `ground`): 1935-36 Arsenal (`royal-arsenal`), Sheffield United; 1936-37 Sunderland, Preston North End, Arsenal (Shield XI); 1937-38 Preston, Huddersfield Town, Manchester City (as `ardwick`, Shield XI), Sunderland (Shield XI).
- clubs, grounds: none new (all already staged).

## Flags
- Cup final headings swapped or misplaced on the 1936, 1937 and 1938 pages and the 1936, 1937, 1938 Shield pages: all assigned by the players. No shirt numbers on the 1936-38 final pages (clubs declined numbering in 1937).
- 1938 final: the page says the first FA Cup final broadcast on television; the brief says televised in full. Event text keeps both.
- Charity Shield 1936: the Arsenal XI (Swindin, L. Compton, Joy, Milne, Kirchen, Davidson, D. Compton) is as the page lists it, no positions. The 1938 Shield was played in September 1938 (season 1938-39): event only, no squads.
- Wembley 1936 and 1938 both show attendance 93,267 on RSSSF: looks like a copy error, kept as read. The Wikipedia results list (1930-59), via the summarising fetch, gave dates and venues that disagree with RSSSF for several 1932-36 rows (and Italy "14 Nov 1935"): RSSSF and the Highbury article were used and Wikipedia's list was not. The unofficial 21 Aug 1935 Hampden match is excluded. The 26 Oct 1938 Rest of Europe match is unofficial for FIFA (caps awarded by the FA).
- Placeholders (strict club test failed or no Wikidata hit): Alex Hall, Charlie Thomson, Patsy Gallacher, Sandy McNab, Jimmy Dougal (Sunderland/Preston), Frank Gallimore, Joseph Beresford, Tom Smith (Preston), Jack Smith (Sheffield United GK), Johnny Spuhler, Fred Rowell, Alexander Hastings, Willie MacFadyen, Jackie Milne. Several probably exist on Wikidata under another label; a later lane can match them from their Wikipedia pages. Jimmy Gorman (b. 1910) is new: the staged `jimmy-gorman-1865` (b. 1882) is another man; Charlie Thomson 1878 (`charlie-thomson-1865`) and Patsy Gallacher 1881 (Celtic) are earlier men.
- Wikidata: Ceresoli (14 May / 14 June 1910), Bertolini (13 Nov / 13 Sep 1904), Serantoni (12 / 11 Dec 1906) carry two birth statements (first used); Watmough 1 Jan may be year-only; Denis Compton's birthplace reads only "Middlesex" (left blank); Gorman has no birthplace or country (England assumed). Peter Doherty is stored as `ireland` (born Magherafelt).
- 1937-38 Second Division table is citation-needed on its page. Re-election and transfer notes (Walsall to the South 1936, Mansfield 1937, Southport and Port Vale marker 1938) are as the pages show them; no election dates or vote counts are on the pages. After Gillingham's failed re-election in 1938 the page names no replacement club.
- 1936 Cup final route for Sheffield United and the other routes come from the final pages only.

## Gaps
- England XIs for the 18 home internationals other than Highbury: no per-match source reachable (RSSSF page has scorers only; englandfootballonline dead). Wembley coordinates and capacities not read.
- Full-season squads 1935-38 for any club (only final and Shield XIs); managers' births (Allison, Cochrane, Davison, Muirhead, Stephenson, Taylor, Wild) not staged; League AGM dates and votes; top-scorer men (Richardson, Finan, Bell, Dawes, Steele, Bowers, Harston, Payne, Lawton, Henson, Roberts, Crawshaw) named in text, no people records; the Third Division scorers' clubs.

## Next batch ideas
1. England 1938-39 (Everton champions, Portsmouth Cup win over Wolves, the 1938 Shield squads) and the last pre-war internationals (May 1939 tours).
2. The 1934-38 England away matches and the Italy/Germany/Hungary visits with line-ups from a reachable per-match source.
3. A placeholder sweep for the 14 men above and the managers (Allison, Cochrane, Wild, Muirhead, Stephenson).

## Fold (R-121, 2026-12-02)
- `incoming/R-121/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 38 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 69 new, 0 identical, 10 differing, 0 squads unioned
- `seasons/1935-36/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `hugh-odonnell-1913` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bud-maxwell-1913` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `eraldo-monzeglio-1906` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luigi-allemandi-1903` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `attilio-ferraris-1904` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `luigi-bertolini-1904` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `enrique-guaita-1910` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `giuseppe-meazza-1910` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `giovanni-ferrari-1907` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `tom-smith-1865-2` differs from the top-level record (top-level kept, sources/notes merged)
