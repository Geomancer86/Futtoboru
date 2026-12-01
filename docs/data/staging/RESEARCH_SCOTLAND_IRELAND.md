# HIST-04 research: Scottish Football League and Irish League, 1890-91 and 1891-92 (lane C, 2026-12-01)

Core record shapes. Validated by copying these files (squads as `seasons/<season>/squads.json`, plus the lane-C
record `donald-gow-1868` from `incoming/1891-92`) into a temp staging layout and running
`tools/data/validate_staging.py`: 0 errors (warnings only: "no position", placeholders). No id in this folder clashes with the
top-level staging pack or `incoming/1890-91`, `incoming/1891-92` or core.

## Counts
clubs 25 (13 Scottish, 12 Irish), grounds 17, places 17, people 41 (12 with a sourced birth date, 1 year-only, 28 placeholders),
events 16, squads 4 (Rangers and Dumbarton, each season), history_en 25 clubs. Country ids: core `scotland`, `ireland`
(core has no Northern Ireland id; `linfield`, already core, is `ireland`). Place areas: `scotland-lowlands`, `ulster`.

## Sources and the national-football-teams.com gap
national-football-teams.com sits behind an Anubis bot check today (WebFetch and curl both got the "Oh noes" challenge page), so
it was not used and not circumvented. Squads come from the Wikipedia season pages that have appearance tables (Rangers 1890-91
and 1891-92, Dumbarton 1890-91 and 1891-92) and birth dates from the players' own Wikipedia pages. A later lane can retry the
site by hand (URL form `/old/club/3914/1890_1/Dumbarton_Fc.html`, 3914 = Dumbarton).

## Competitions note (for a later competitions.json entry)
### Scottish Football League (1890-)
- Founded 30 April 1890 (Renton's secretary wrote to 13 clubs in March; all but Queen's Park and Clyde accepted). Started
  with 11 clubs: Abercorn, Cambuslang, Celtic, Cowlairs, Dumbarton, Hearts, Rangers, Renton, St Mirren, Third Lanark (3rd LRV),
  Vale of Leven. St Bernard's were not elected. Season 16 August 1890 to 21 May 1891.
- Format: one division, double round-robin (18 games for 10 clubs, 22 for 12), 2 points a win, 1 a draw, ranked on points only
  (no goal average), so equal points gave a shared title (1890-91, play-off 2-2 at Cathkin Park, 21 May 1891).
- 1890-91 table (P, Pts): Dumbarton 18/29, Rangers 18/29 (joint champions), Celtic 21 (4 points docked), Cambuslang 20,
  3rd LRV 15 (4 docked), Hearts 14, Abercorn 12, St Mirren 11, Vale of Leven 11, Cowlairs 6 (4 docked). Renton expelled on 30
  September 1890 for professionalism, record expunged (the League page says after five games, the season page four).
- Re-election: the bottom clubs applied at the annual meeting. 1891: Cowlairs, St Mirren, Vale of Leven and the outsider Leith
  Athletic applied; Leith replaced Cowlairs. Clyde and Renton (readmitted) also in, so 12 clubs for 1891-92.
  1892 (AGM 3 June): bottom two (Cambuslang, Vale of Leven) not re-elected, St Mirren re-elected, League cut to 10 for 1892-93.
  Number of places up for re-election and the vote counts were not found.
- 1891-92 table (P22, Pts): Dumbarton 37 (champions), Celtic 35, Hearts 34, Leith Athletic 25, Rangers 24, Renton 21,
  3rd LRV 21, Clyde 20, Abercorn 17, St Mirren 15, Cambuslang 10, Vale of Leven 5. Top scorer 1890-91: Jack Bell (Dumbarton), 20.
- Second Division created 1893 (absorbing Scottish Alliance clubs; promotion by ballot until 1922). SFA legalised professionalism
  in 1893 (560 professionals registered).
### Irish Football League (1890-)
- Founded 14 March 1890 at Lord Dufferin's Belfast Estate Office (already in `incoming/1890-91`; one week before the Scottish
  League per the Irish League page). Eight founders: Clarence, Cliftonville, Distillery, Glentoran, Linfield, Milford, Oldpark,
  Ulster (seven in Belfast, Milford in Co. Armagh).
- Format: double round-robin, 14 games each, 2 points a win and 1 a draw (Linfield 12 wins, 1 draw = 25); the table ranks on
  points, the Wikipedia page also prints goal ratio (not a tie-break source). No re-election found in the 1890-92 sources: clubs
  left by resigning or being excluded, and the league shrank to six for 1892-93.
- 1890-91 (Pts): Linfield 25 (champions, 89 goals), Ulster 21, Distillery 19, Cliftonville 17, Glentoran 13, Oldpark 10,
  Clarence 7, Milford 0 (resigned 20 January 1891; unplayed games awarded as 0-0 draws).
- 1891-92 (Pts; ten Belfast clubs, many unplayed games): Linfield 31 (champions), Lancashire Fusiliers 24, Ulster 24, Glentoran 21,
  Cliftonville 14, Distillery 12 (2 deducted), Milltown 8, Ligoniel 7, Oldpark 4, YMCA 1. Clarence out; Fusiliers, Milltown,
  Ligoniel, Belfast YMCA in. Season 5 September 1891 to 4 May 1892.

## Gaps (honest)
- Squads: only 4 of about 46 club-seasons. No Celtic, Hearts, Third Lanark or any Irish squad (the Wikipedia season pages name
  no players, and national-football-teams.com was blocked). 28 men are placeholders with year 1865 (Burnley precedent); John
  Miller is year-only (1870, from a link title); Jock Drummond's page conflicts with the Rangers page (Falkirk until 1892).
  The Dumbarton 1890-91 table was cut by the fetch tool (some rows missing); the 1891-92 table was cut after Willie Thomson.
- Positions, fan tiers, ratings: not staged. Surname-only players (Hay, Scott, Cullen, Tait...) skipped.
- Places: no populations (1881/1891 census not reached) and no lat/lon; the only 17 places listed are those needed for the clubs.
  No Belfast district beyond Ballynafeigh and Ligoniel (Cliftonville, Oldpark, Milltown districts not sourced).
- Grounds: only facts the pages state; Third Lanark's original Cathkin Park, Heart of Midlothian's early grounds, St Bernard's
  and Linfield's Ulsterville Avenue (core) not restaged; no capacities for the 1890s anywhere.
- Founding dates of Vale of Leven, Renton, Leith, Heart of Midlothian (exact day) not stated by the pages.
- Belfast YMCA details rest on a search snippet of `YMCA_F.C._(Belfast)`, not the page (unverified).
- Events: day-level dates only where the page gives one; the Celtic/3rd LRV/Cowlairs deduction, the June 1891 re-election
  meeting, the Renton readmission, the Scottish Alliance founding and the 1893 professionalism date are year-level placeholders.
  Irish Cup, Scottish Cup and Charity Cup not covered.
- Linfield (core, `ireland`, founded 1886 at the Ulster Spinning Company's mill in Sandy Row) has no staged changes. No `replaces`.
- Message keys `era.<id>` have no text in `text/*` yet.

## Ids that may clash
- `heart-of-midlothian` (not `hearts`) and `third-lanark` are my choices; a future core id may differ.
- Staged `jack-bell-1868` (Dumbarton, born 1868-10-06 by his page; Wikipedia's article title says 1869) may be the same man
  as a later Everton staging; `jack-taylor-1872`, `dickie-boyle-1869`, `neil-kerr-1871`, `david-haddow-1869` are Wikipedia-sourced
  and may be wanted by 1892-93+ lanes (Everton, Liverpool, Burnley).
- `alex-lang-1865` vs core/staged `sandy-lang-1865` (Ireland): probably different men, not checked. `john-hannah-1865` vs
  `jimmy-hannah-1868` / `david-hannah-1867`: different men.
- Lane-D top-level people (60 Scottish/Irish men) were not name-matched against these 41.
- Donald Gow is referenced by `donald-gow-1868` (staged in `incoming/1891-92`), not repeated here.

## FOLD-03 (lane D, 2026-12-01): folded into the top-level staging files
- `incoming/scotland-ireland/` merged by id into `clubs/grounds/people/places.json`, `era/events.json`, `text/en/history.json`;
  squads appended to `seasons/1890-91/squads.json` and `seasons/1891-92/squads.json` (the validator accepts them, so no
  `proposed/` folder). The folder is gone. This file was its RESEARCH.md (the competitions note above is kept as written).
- Added: clubs 25, grounds 17, people 41, events 16, history 25 clubs, squads 4, places 10 new. Seven places were already staged
  (dumbarton, renton, paisley, glasgow, govan, edinburgh, belfast): the top-level record was kept. No other id clashed.
- Name match of the 41 men against core + staged people (same surname, birth year +-1): no pair with the same first name, so
  no merge and no squad rewrite. Unsure, left separate: `alex-lang-1865` (Dumbarton, placeholder) vs core `sandy-lang-1865`
  (Burnley 1888-89, Scotland, born 1864; Sandy is short for Alexander); `john-hannah-1865` (Dumbarton, placeholder) vs staged
  `andrew-hannah-1864` (Everton, Scotland): surname only, not merged.
