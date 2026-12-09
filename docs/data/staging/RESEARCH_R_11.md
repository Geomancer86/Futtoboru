# R-11 research: Home Championship 1888-89 to 1891-92 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-11`: 0 errors (warnings only: placeholders, small squads, men in two squads).

## Counts
- era/events 23 new, one per match (id `press-<year>-<home>-v-<away>`, kind authority/press, news only, scope = the two countries), each with date,
  venue, attendance, referee, scorers and both XIs with clubs where a source gave them. The 24th match, Wales v Ireland at Shrewsbury (8 Feb 1890), already
  exists as `press-1890-wales-ireland-shrewsbury` (R-10): not duplicated, its notes get the referee and the Welsh XI through a staging correction.
- 24 matches: 1888-89 six, 1889-90 six, 1890-91 six, 1891-92 six. England played two matches on the same day in three seasons, not one:
  15 Mar 1890 (Wrexham v Wales + Belfast v Ireland), 7 Mar 1891 (Sunderland v Wales + Wolverhampton v Ireland), 5 Mar 1892 (Wrexham v Wales + Belfast v Ireland); two separate England XIs each time.
- people: 242 distinct capped men found in the XIs; 180 reused (core + staging), 62 new (27 Scots, 23 Irish, 11 English, 1 Welsh; 4 placeholders with the 1865 year: Cooke, Christian, McIlvenny, Gibb; every other birth is printed by a source).
- seasons squads: 1889-90 21 club entries (50 men), 1890-91 14 (20), 1891-92 11 (18): club as named by the cap source, only for clubs that have a club record.
- `proposed/staging_corrections.json` 136 rows: 111 person notes (cap facts appended, `new` = old notes + text), 14 born, 10 confidence placeholder -> unverified, 1 event notes.
- `proposed/core_corrections.json` 76 rows: 69 core-man notes (caps appended), 5 born (year-only core births made exact: Weir 1863-08-29, A. O. Davies 1862-12-05, Seth Powell 1862-07-11, W. H. Turner 1867-05-04, Underwood 1869-04-14), 2 squad rows
  (1888-89 core squads: Linfield + James Christian, John McVicker; Wrexham + A. O. Davies, Lea, Gillam, McCarthy). Core 1888-89 has no squad for Celtic, Cowlairs, Third Lanark, Dumbarton, Hearts, Bangor, Chirk, Cliftonville, Distillery, Ulster, Vale of Leven and others, so those capped men were not added there.

## Sources that worked (fetched with plain curl / the fetch tool)
- **englandfootballonline.com** (`http://www.englandfootballonline.com/Seas1872-00/<season>/M00nn<Opp><year>.html`): both XIs with positions, clubs, exact birth dates and caps for the 12 England matches (the fetch tool resets the connection; `curl` with a browser User-Agent works). Referees, attendance ranges from the press, team changes.
- **londonhearts.com/scotland/games/YYYYMMDD.html**: all 12 Scotland matches, both XIs with clubs and the age at the match (birth month derived from it; about one month of error, one wrong age found: Torrans).
- **RSSSF Scotland results** (`tabless/scot-intres1890.html`, `scot-intres1900.html`): full names, caps count and clubs of the Scotland XIs, Irish and Welsh XIs as names, referees, crowds.
- **Welsh Soccer Archive** `international_details.php?id=31..42` (the R-10 ids): the Welsh XI with clubs, referee and attendance of all 12 Wales matches.
- Wikipedia season pages (venue, attendance, scorers, referee) and the Wales results page. Play Up Liverpool (Wales v Ireland 27 Feb 1892: both XIs, Irish clubs) and the Northern Ireland Statistics blog (same match).

## Dead ends (not retried)
- eu-football.info: the page returns HTTP 200 with an empty body to the fetch tool and curl (bot gate, not circumvented). A search snippet quoted its Irish XI for 8 Feb 1890 (Galbraith, Bob Crone, Stewart, Billy Crone, Reynolds, Reid, Dalton, Gaffikin, Johnston, Torrans, Peden) and for 9 Mar 1889; used only to confirm names, not staged.
- newspapers.library.wales: 403. national-football-teams.com: not used (bot check, as told).
- Irish XIs of Ireland v Wales on 27 Apr 1889, 7 Feb 1891 and 8 Feb 1890 are not in any reachable source (the three matches have the Welsh XI only).

## Gaps and conflicts
- Missing XI: Ireland in Ireland-Wales 1889, 1890 (see above) and 1891. Positions are not staged (the pages give shirt order; only England pages give positions).
- Conflicts kept in event notes: referee of Wales v Scotland 15 Apr 1889 (Sinclair, London Hearts and archive; Jope, RSSSF) and of Wales v England 15 Mar 1890 (Walker, EFO/Wikipedia; McKillop, archive); attendances (Sunderland 1891, Wolverhampton 1891 15,231 v about 10,000, Tynecastle 1892 600/1,200/6,000, Bangor 1892 4,000/6,500); scorers of 4 Apr 1889 (Weir v Bassett), 2 Mar 1889 (Shelton v Weir), 28 Mar 1891 (Crawford v Stanfield), 21 Mar 1891.
- Birth conflicts (record kept, text in the man's notes): John Holt core 1865-04-10 v EFO 1866-10-16; Albert Fletcher core 1867-06-04 v EFO 1866-04-01; William Johnstone staged 1864-11-04 v London Hearts age 1865-04; Sam Gillam core 1865 v EFO "early 1867"; Alf Milward and others agree.
- Clubs with no club record (their men get no squad entry): Queen's Park (26 caps), Corinthians (38), East Stirlingshire, Kilbirnie, Kilmarnock, Partick Thistle, Montrose, Mossend Swifts, Hurlford, Chester, Builth, Oxford/Cambridge University, Old Etonians, St Columb's Court and 20 more single-cap clubs. Queen's Park, Corinthians, Kilmarnock, Partick Thistle and Chester are the useful new club records (R-26 / a Scottish clubs batch).
- 1888-89 core squads: see counts above; 1888-89 has no staging season file.
- Welsh men with no birth: most Welsh men reused from R-10 keep their year-only births (EFO printed exact dates for 14 of them, proposed as born corrections).

## Unsure id pairs / flags
- `joe-davies-1864` v `joe-davies-1870`: the Newton Heath half-back (b. 1864) is `joe-davies-1864`; the forward (Everton 1889, Chirk and Ardwick 1891, Wolves 1892 by the archive) is put on `joe-davies-1870` (RSSSF: forward capped again 1891, 1895). R-10 had assumed Chirk/Ardwick = `joe-davies-1864`; check its squads. The EFO page prints him as born 27 Aug 1871.
- `bob-roberts-1864` takes every Welsh "Robert Roberts" 1889-92 (Bolton, Preston, Rhos): London Hearts counts his caps as one man (6 caps by 1892), so `robert-roberts-1866` (WBA) is probably the same man; Robert Lee Roberts (Chester) = `bob-lee-roberts-1868`; the England keeper Robert J. Roberts (WBA, b. 1863-12-18 per EFO) = `bob-roberts-1859` (core birth 1859-04-09 disagrees).
- `jack-devey-1866` and `john-devey-1866` are two core records of the one Aston Villa man (same birth date); the cap goes to `john-devey-1866`.
- `dick-wilcock-1865` = the Welsh Soccer Archive's Albert R. Wilcock of Oswestry (R-10 doubted it). `harry-hammond-1865` = Henry Edward Denison Hammond (EFO birth 26 Nov 1866 proposed over staged 1868).
- `willie-groves-1865` = Patrick William Groves (Celtic; his Wales/Scotland caps 1889-90); the WBA squad entry R-09 doubted is the same man.
- `john-reynolds`: one man capped by Ireland (1890-91) and England (1892), `jack-reynolds-1865`.
- `arthur-dunn-1860-2`: the retired id `arthur-dunn-1860` cannot be reused.
- `william-clugston-1869` (printed John/William John), `william-gordon-1871` (Robert William Willis Gordon), `william-paul-1866` (Partick Thistle) and `william-paul-1867` (Dykebar, one cap 1891) are two men.

## Other international matches 1888-92
- No official international match outside Great Britain and Ireland was found in 1888-92 (first continental internationals are later; Uruguay v Argentina is in R-21). England, Scotland, Wales and Ireland played no other internationals in the window than the 24 Home Championship matches.
- Not read: the Canadian tour of 1888 and the Corinthian tours (not internationals); the Scotland/Ireland v Canada games.

## Next batches (ideas)
1. Queen's Park, Corinthians, Kilmarnock, Partick Thistle, East Stirlingshire, Chester club records + 1889-92 squads (Queen's Park players from London Hearts match pages and Wikipedia).
2. Ireland v Wales 1889, 1890, 1891: Irish XIs from the Belfast News-Letter via a reachable archive, plus Irish men's births (Irish FA records, nifootball.blogspot.com).
3. Cap numbers and first-cap dates of every Welsh and Irish man (EFO opponents pages, Welsh Soccer Archive player pages) to replace "earlier caps not checked" in the notes.

## Fold (R-11, 2026-12-01)
- `incoming/R-11/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 62 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 74 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 135 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 20 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1890-91/squads.json`: 9 new, 0 identical, 5 differing, 5 squads unioned
- `seasons/1891-92/squads.json`: 6 new, 0 identical, 5 differing, 5 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/staging_corrections.json: `('person', 'harry-hammond-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `bootle` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `chirk` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `distillery` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `distillery` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `wrexham` differs from the top-level record (top-level kept, sources/notes merged)
