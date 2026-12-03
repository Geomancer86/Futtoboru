# ALL-00 research: the Football Alliance 1889-92

Lane b3/ALL-00 (BOOK3PRO). Folder `incoming/ALL-00/` for the PM to fold (`python tools/data/staging.py fold ALL-00`).
`validate_staging.py --incoming ALL-00`: 0 errors.

## Counts
- `proposed/competition_football-alliance.json`: the competition record (ALLIANCE.md section 7 fields, placeholders marked),
  3 seasons (members, champion, adjustments, who left), 4 meetings, 1892 League votes, point deductions, flag, gates context, gaps.
- `era/events.json`: 8 events (founding ballot, Albion points award, 1890 re-election with seven applicants, Forest -2, 1891
  election of Ardwick/Burton/Lincoln, Albion leaves, Grimsby/St George's -2, Stoke friendly fine).
- `people.json`: 6 new men (Darwen 1891-92: T. and W. Marsden, Leach, Nightingale, D. Owen, R. Smith; 3 are placeholders).
- `seasons/*/squads.json`: 1888-89 Newton Heath +4 (now 13), Darwen +2; 1889-90 Darwen 2, Albion 2, St George's 1;
  1890-91 Darwen 1, Albion 4, St George's 2; 1891-92 Darwen 8, St George's 2. Reused ids: william-tait-1864, john-mitchell-1861,
  alf-farman-1869, george-owen-1865, william-holden-1860, billy-mcowen-1871, michael-mcavoy-1865 and others (core or staged).
- Reference CSVs (D17, never read by play), in `docs/data/`: `alliance_results_1889-90/1890-91/1891-92.csv` (132 matches each,
  no dates), `alliance_table_*.csv` (final tables with adjustments), `alliance_gates_1889-92.csv` (106 dated matches with
  attendance, from the Newton Heath, Ardwick and Small Heath season pages). The three results grids were checked against the
  printed tables: every club's P/W/D/L/GF/GA matches; points match 2W+D except the four sourced adjustments.

## Sources
Wikipedia: Football_Alliance, the three season pages (grids, notes), the League pages, club pages (Birmingham St George's,
Long Eaton Rangers, Bootle (1879), Sunderland Albion, Darwen (1870)), Newton Heath/Ardwick/Small Heath season pages;
RSSSF https://rsssf.org/tablese/engfootalliancehist.html (read: tables 1889-92, no grids or dates);
https://the1888letter.com/the-football-alliance-teams-who-didnt-make-the-league/ (read); mufcinfo 1889/90 squad; Wikidata
SPARQL (P54 with start/end years) and Wikipedia infoboxes for the men. Not reachable: national-football-teams (bot check),
historicalkits (403), darwenfc.co.uk history (404), newspapers (cited by Wikipedia, not read).

## Conflicts found
- Meeting place of the founding: Midland Hotel, Derby (Wikipedia Football_Alliance) vs Douglas Hotel, Manchester (the1888letter).
- Wikipedia on the ballot: Long Eaton "unsuccessful" and also given a place by the chairman's casting vote over Witton.
- Albion's reason to leave: half the visitors' train fares (Alliance page) vs 75% with a 50% offer refused (Albion page).
- Albion's 1890-91 loss: over 700 vs over 1,000 pounds on the same page.
- 1889-90 Newton Heath at Long Eaton, 22 Mar 1890: season page 3-1 (LER 1-3), Alliance grid Long Eaton 0-3 Newton Heath. Grid kept.
- 19 Dec 1891 Ardwick v Newton Heath gate: 10,000 (Ardwick page) vs 13,000 (Newton Heath page). Both kept in `note`.
- Small Heath page labels two matches with the wrong venue (19 Sep 1891 at Burton, 16 Apr 1892 v Forest at home); corrected by the grid.
- billy-mcowen-1871 is in the staged 1888-89 Darwen row (Wikidata 1888-89); his Wikipedia article has Blackburn Rovers 1888-89
  and Darwen 1889-92. Left in place and flagged; the PM may drop him from 1888-89.
- george-owen-1865 (core: Wrexham) used for Newton Heath's "G. Owen" because the staged 1889-90 Newton Heath row already does;
  identity unverified.

## Gaps (source ceiling)
- Darwen 1888-89: only Holden and Entwistle are sourced (no line-up or season page exists): not 11. Design allows staged men plus
  generated placeholders (ALLIANCE.md section 7). Newton Heath 1888-89 now has 13 sourced men (Gale and Walton are surname only).
- Long Eaton Rangers: Billy Hutchinson only (1890). Bootle: no new men beyond the existing 6/3/3; Wikipedia's Bootle category
  gives years only for Watson, McFarlane, Evans, Cain, Holt.
- Founding day, AGM days 1889-92 and the vote totals of the Alliance meetings: only in newspapers (titles listed in the record).
- Alliance gates for clubs other than Newton Heath, Ardwick, Small Heath (only partial for St George's, Bootle, Albion, as text).
- Which nine clubs agreed to found the league; Halliwell and Witton are not staged as clubs.
- Squads for the other Alliance clubs (Crewe, Grimsby, Walsall, Lincoln, Burton, Forest, Wednesday): not this batch.
- Authority enum has no `football-alliance`: events use `press` (schema proposal stands).

## Next batch ideas
1. Club-history sites for Darwen, Lincoln, Burton, Grimsby, Crewe, Walsall squads; a Darwen 1888-89 line-up from a newspaper transcription.
2. The Football Alliance Match by Match (SoccerData) if any excerpt or the Owl Football Historian pages are readable: dates, gates, line-ups.
3. Wages and signing-on fees (Dec 1891 League/Alliance limit of 10 pounds, the1888letter) for RS-89.

## Fold (ALL-00, 2026-12-03)
- `incoming/ALL-00/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/competition_football-alliance.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1888-89/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1888-89/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `sunderland-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1889-90/squads.json: `birmingham-st-georges` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `sunderland-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `birmingham-st-georges` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `darwen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `birmingham-st-georges` differs from the top-level record (top-level kept, sources/notes merged)
