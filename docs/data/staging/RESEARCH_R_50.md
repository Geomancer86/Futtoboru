# R-50 research: Hearts 1898-99 to 1900-01 via londonhearts, Rangers 1896-98 from the Cup finals (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-50`: 0 errors (warnings only). Model: Sonnet. Normal fetch tool only (londonhearts.com, en.wikipedia.org); no bot checks or refusals met. Method as R-45: full names only; an id is reused only when the same club already has that man in a staged or core squad (nickname forms Jimmy/James, Bob/Robert, Davie/David, Alex/Alexander, Willie/William, Tom/Thomas... and single-letter or two-capital initials ignored); any other same name gets a new `-1865` / `-2` id and the other ids are listed in the record's notes.

## Counts
- Pages read: the three season indexes (`/scores/sea/1898-99.html`, `1899-00.html`, `1900-01.html`) and every match page with a link: 51 of 51 in 1898-99, 55 of 55 in 1899-1900, 54 of 56 in 1900-01 (no page: 26 Jan and 2 Feb 1901 vs Queen's Park, postponed; the tie was played 9 Feb). 160 pages in all.
- people.json: 357 new men (340 at the 1865 placeholder, 17 with a Wikipedia birth set on the record: Callaghan, Somers, Veitch, Hugh Morgan, Staley (year), Shanks, Raeside (year), McOustra (year), Loney, Alex Smith (Third Lanark), Hugh McNeil (year), Quinn, Speedie, Kingsley, Carr, Niblo, McWattie).
- seasons/1898-99/squads.json: 15 clubs (Hearts 33 men, St Bernard's 23, Rangers 14, Hibernian 26, Leith 15, St Mirren 13, Celtic 16, Clyde 14, Partick Thistle 16, Third Lanark 14, Dundee 26, Newcastle United 10, Liverpool 10, Derby County 11, Kilmarnock 10). seasons/1899-1900/squads.json: 13 clubs (Hearts 38, Celtic 19, Third Lanark 19, St Bernard's 22, Hibernian 17, Rangers 16, Dundee 16, St Mirren 15, Clyde 15, Kilmarnock 14, Leith 14, Queen's Park 12, Arbroath 11). seasons/1900-01/squads.json: 16 clubs (Hearts 38, Queen's Park 24, St Bernard's 20, Leith 18, Dundee 18, Celtic 18, Third Lanark 17, Partick Thistle 15, Kilmarnock 15, Hibernian 15, Rangers 14, Greenock Morton 14, St Mirren 12, Port Glasgow Athletic 11, Arbroath 11, Newcastle United 9). Not full squads; no entry copied from another season.
- seasons/1896-97 and 1897-98: Rangers' own squads, the XI of the 1897 and 1898 Scottish Cup finals (Wikipedia pages), 11 men each, to be unioned with the R-45 Rangers entries on fold. New men there: Andrew McCreadie (1897 CH); the others are existing Rangers ids.
- clubs.json: none. Every opponent with a printed line-up already exists in core or staging; Dunfermline Athletic, Lochgelly United, West Calder, Wishaw Thistle, Inverness Caledonian, Airdrieonians, Glentoran, Boness, Stenhousemuir, Raith Rovers, Mossend Swifts and Greenock Morton (some years) printed no usable XI, so no minimal records were needed.
- era/events.json: 12 news-only events, none staged before: Scottish Cup finals 1899 (Celtic 2-0 Rangers), 1900 (Celtic 4-3 Queen's Park; year certainty, see below) and 1901 (Hearts 4-3 Celtic, 6 Apr 1901, Hearts' own win; route from London Hearts); FA Cup finals 1899 (Sheffield United 4-1 Derby), 1900 (Bury 4-0 Southampton), 1901 (Sheffield United 2-2 Tottenham, replay 27 Apr 3-1 Tottenham); Scottish League champions Rangers 1898-99 (18 of 18), 1899-1900, 1900-01; English League champions Aston Villa 1898-99 (decided on the last day, 29 Apr 1899, Villa 5-0 Liverpool), Aston Villa 1899-1900, Liverpool 1900-01.
- proposed/staging_corrections.json (plain list): 16 rows for 8 staged men whose births Wikipedia gives (born + confidence): charlie-thomson-1865 (1878-06-12), matthew-dickie-1865 (1873-08-19), robert-hamilton-1865-2 (1877-05-13), james-welford-1865 (1869-03-27), hugh-goldie-1865-3 (1874-02-10), william-orr-1865 (1873-06-20), rab-howell-1865-2 (1867, year only: the page gives 12 and 25 Oct), tommy-hyslop-1865 (1871-08-20).

## Reused ids across clubs (the one deliberate break of the same-club rule; each is one man on his Wikipedia page, matched by clubs and years)
- harry-rennie-1865 (Greenock Morton in staging) for Hearts 1898-1900 and Hibernian 1900-: Morton 1895-98, Hearts 1898-1900, Hibernian 1900-08.
- alex-raisbeck-1865 (Hibernian) for Liverpool; bobby-neil-1865 (Liverpool) for Rangers; jack-bell-1868 (Dumbarton/Everton/Hearts/Renton) for Celtic 1898-1900; david-storrier-1865 (Everton) for Celtic; hugh-goldie-1865-3 (Celtic) for Dundee 1899-1903; hugh-mcqueen-1865 (Leith, Liverpool; born 1867-10-01) for Derby County; tommy-hyslop-1865 (Rangers) for Partick Thistle 1900-01.
- George McWattie: one new id for Hibernian (1898-1900) and Queen's Park (1900-01), born 1875-04-22 (Wikipedia). The 14 May 1900 Hearts page prints him in Hearts' line-up (a guest keeper); skipped there.

## Notes
- Skipped as not full names: surname or initial-only entries (Winton, Colman, Dow, Cunningham, Millar, Giles, Brown, Smith, Blair, Barmister, Waugh, Walls, Ross at Mossend Swifts, T Davidson, A Carr, J Edgar, RS McColl (every Queen's Park XI), G Hogg (Hibernian), RC Campbell, Hamilton, Newman-1900-05-15-CH, and so on) and nicknames with no first name ("Bummer Campbell", "Jacky' Robertson"). The site's "[n]" disambiguation numbers and "(No.1)" are dropped; "Dr. Leslie Skene" is Leslie Skene.
- The 1899-1900 page of 15 Aug 1899 lists John White twice for Leith; kept once.
- The 1900 Scottish Cup final date: Wikipedia says 14 May 1900 (Hearts played Arbroath that day); a slip for April is likely, so the event is year-certain only and `unverified`.
- Scottish League event dates are month-certain at the 1st of April, as in R-45; the champions' pages give no clincher date.
- Newcastle United, Liverpool and Derby County men carry the club's country unless Wikipedia gives the nationality (Veitch, Carr, Kingsley, Howell, Staley England; Shanks and Goodall Ireland; McQueen, Methven, Niblo, Morgan Scotland).

## Gaps
- No opponent XI printed ("Team Not Available"): Greenock Morton (21 Jan 1899), Glentoran, Raith Rovers (all), Lochgelly United, West Calder, Wishaw Thistle, Boness, Dunfermline Athletic, Inverness Caledonian, Airdrieonians, Stenhousemuir, Mossend Swifts (only "Ross"), the Hibernian 23 May 1900 page, and the Hibernian 31 May 1901 page (two names).
- Births not found for most of the 340 placeholders; Wikipedia pages not found by the tried titles: Davie Crawford, Jimmy Hawthorn, Tom Turnbull, Tommy Hynds, Fred McDiarmid, Andrew McGuigan, Robert Glen, Hamilton Handling, Archie Gray, Jack Cox, George Livingstone, Sandy MacFarlane, Jim Millar, Billy Dunlop (the disambiguation gives only years), Jack Fryer (disambiguation: b. 1877 only), James Harrower (disambiguation: b. 1878 only), James Stark (page gives only 1880). Not tried: most Hearts regulars (Baird, Key, Philip, Clark, Hogg, Porteous, Houston, Bell, Walker) and Third Lanark, Dundee, Queen's Park and Kilmarnock minor men.
- The Hearts XI on Wikipedia for the 1901 final prints "Harry Allan" at centre-half; the London Hearts page prints Henry Allan, kept as `henry-allan-1865...` (existing id); no birth.

## Unsure id pairs
- Same man likely under two ids, not merged: Hearts's Harry Marshall (`harry-marshall-1865`, born 1872-11-24) and the new Celtic Harry Marshall (Celtic's 1899-1900 final XI); Hearts's Isaac Begbie and the Leith Athletic Isaac Begbie of 15 Aug 1900; Hearts's Tom Dilly (1900) and Arbroath's Tom Dilly (1901); Hearts's `alexander-hood` (Alexander R Hood, Nov 1900) and St Bernard's Alex Robertson Hood; Hearts's Robert Houston and Mark Bell (1900-01) and the St Bernard's Robert Houston and Mark Dickson Bell; Walter Fairgrieve (Hibernian, Partick Thistle, Hearts); Jimmy Millar of the Cup final XIs and the site's "Jim Miller" (Rangers; aliased to the same Rangers id); Hibernian's Peter Boyle (1901) and the Sheffield United Peter Boyle on Wikipedia (different men, no link made); Third Lanark's `alex-smith-1865-2` (born 1873-11-07) and Rangers's Alec Smith (1875-11-07).
- Two Celtic ids exist for Alexander McMahon (`sandy-mcmahon-1870`, `alexander-mcmahon-1865-2`, both 1870-10-16) and two St Bernard's ids for William Urquhart Baird; the first id was used.
- 92 of the 357 new men share a name with a man staged at another club; each such record's notes list the other ids (not merged).

## Next batch ideas
1. Hearts 1901-02 to 1903-04 by the same method (`/scores/sea/1901-02.html`), plus the Wikipedia births for the Hearts regulars and Third Lanark, Dundee and Queen's Park men not tried here.
2. Hearts 1893-94 to 1895-96 gaps from R-26 and the Rangers/Celtic 1898-1901 Scottish Cup rounds not involving Hearts.
3. Births for the 340 placeholders via the Wikipedia category pages (Scottish players of Rangers, Celtic, Hibernian, Third Lanark, Dundee, Queen's Park) and the English Derby County, Newcastle and Liverpool lists.

## Fold (R-50, 2026-12-01)
- `incoming/R-50/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 357 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 15 new, 1 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1898-99/squads.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1899-1900/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1900-01/squads.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1896-97/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
