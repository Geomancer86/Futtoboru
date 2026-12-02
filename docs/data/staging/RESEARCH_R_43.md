# R-43 research: Blue Correspondent 1893-94 and 1894-95 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-43`: 0 errors.

## Written
- `seasons/1893-94/squads.json`: 13 partial squads (Sheffield United, Wolves, Forest, Derby, Villa, Burnley, WBA, Blackburn, Preston, Newton Heath, Small Heath, Wednesday, Stoke).
- `seasons/1894-95/squads.json`: 13 partial squads (Sheffield United, Wolves, Forest, Derby, Villa, Burnley, WBA, Blackburn, Preston, Small Heath, Wednesday, Stoke, Liverpool).
- `people.json`: 10 new men (Steve Smith, Howard Spencer, William Foulke, John McMillan, Tom McLintock, Archie Livingstone, Adam Ogilvie, Archie Brash; placeholders John Murray (Blackburn) and Hugh Dunn (Preston)). Every other man reuses a staged/core id.
- `proposed/staging_corrections.json`: 1 (Harry Thickett born 1872, placeholder 1865 staged).

## Staged coverage before this batch
1893-94 held only Scottish clubs plus Sunderland (13 squads); 1894-95 held 17 (Scottish, Everton 13, Wednesday 11, Stoke 11, Sunderland 11). No English League club other than Sunderland had a 1893-94 squad. Sunderland, Everton and the Scottish clubs were not touched.

## Sources
- bluecorrespondent.co.uk month pages 1893-94 (Sep to Apr, all chunks) and 1894-95 (Sep, Oct, Nov, Dec in the first 100k chars; Jan to Apr in 0-300k): Everton's first-team opponents' XIs, surnames only, normal fetch tool.
- Wikipedia "List of <club> players" (100+ apps) pages for Sheffield United, Wolves, Forest, Derby, Bolton, Villa, WBA, Burnley, Blackburn, Preston, Stoke, Wednesday, Liverpool, Manchester United, Birmingham City, Notts County, Bury; player pages for the new men. A man was staged only where a list/page gives his full name and a span covering the season. The extracts were taken from the first ~100k characters of each list page, so later-debut men may have been missed.

## Surname-only men not resolved (not staged)
- 1893-94: Wolves Haynes, Black, Griffiths, Owen, Edge; Forest Stewart, McCracken, Collins, Brodie; Derby Docherty, Keay, Allan, Towie (Derby "Keay" = probably Keay, Derby 1893-?); Bolton Gardiner, Paton, Dickenson, Hughes, Tannahill, McArthur, Willocks, Ferguson, Wilson, Bentley (Bolton list covers 100+ apps only; none of these appear); Villa Elliott, Welford, Gillan (= Gillam), Wooley; WBA Crone, Taggart, Williams, Norman; Burnley Hillman, Crabtree, Molyneux, Espie, King, Turnbull; Blackburn Watts, Marshall, Whitehead, Hargreaves, Sorley, Haydock, Calvey; Newton Heath Hall, Fall, Davidson, Rothwell, Peden, Graham; Darwen (whole XI: Kenyon, Orr, Leach, Shaw, Maxwell, Fish, Eastwistle, McKnight, Sutherland, Smith, McKenna, Marr); Preston Sharp, Grier, Cunningham, McCane, Beckton, Cowan, Pinnell, Nidds, Stormont, Roy, Dickson; Wednesday Webster, Miller, Betts, Jamieson, Earp, Langley; Stoke Dowds, Clarkson, Sawers, Foster, Cain; Accrington (whole XI: Howarth, Matthews, Ditchfield, Chadwick, Pendergast, Frame, Laurie, Gray, Brown, Broadley, Gillespie, Whittaker, Duerdin, Shuttleworth); Bury (Lowe, Gillespie, Barbour, Allsopp, Clegg, Wyllie, Spence, Skea, Calvert); Notts County (Toone, Harper, Bramley, Calderhead, Shelton, Watson, Donnelly, Bruce, Daft: friendly 24 Apr 1894); Liverpool Reserves (Rennie, Millett, Duckett, Kendrick, Newall, Powell, Crawford, Travis, Braniff, Bicknall: 1 May 1894 Liverpool Cup final, Everton Combination); Wrexham; Southport Central, Third Lanark, Rangers, Celtic, Hearts (friendlies).
- 1894-95: Villa Welford, Russell, Dorrell, Wilkes, Elliott; Burnley Johnson, Mullineux, Turnbull; WBA Williams, Crone, Taggart, Hutchinson, Newell, Higgins, Richards, Banks; Bolton (Sutcliffe, Somerville, Jones, Paton, Weir, Freebairn, Tannahill, Henderson, Settle, Cassidy; staged from 1892-93 only); Blackburn Killean, Cleghorn, Haydock, Gordon, Hargreaves, Whitehead; Preston Barr, Smith, Henderson, Orr, Cunningham, Pinnell; Wolves Halsall, Hassell, Dunn, Griffiths, Haynes, Black, Fleming, Bunch, Nurse, Bell, Edge; Derby Harvey, Brooks, Hamilton, Orr, Paul; Sheffield United Docherty; Stoke Dale, Hemmings, Clawley, Merton, Sandilands, Grewer; Liverpool McCann, Kerr, Curran, Drummond, Whitehead, Dunlop, Hughes, Becton; Forest Stewart, McCracken, Carnelly, Rose, Collins; Small Heath Oliver, Purves, Izon, Partridge; Sunderland McNeil, McCreadie; Leicester Fosse 26 Apr 1895 (Thraves, Smith, Thompson, Gordon, Seymour, Lord, Hill, McArthur, Miller, Skea, Davies).

## Unsure or left out on purpose
- Charlie Howlett: printed "Howlett, goal" in the Sheffield United XI v Everton 2 Sep 1893, and the Wikipedia list gives United 1889-1894, but his own page says Gainsborough Trinity to 1894 and Sheffield United from 1894. Conflict: not staged. Staged `charlie-howlett-1865` is in no squad.
- Wednesday "Davies/Davis" (XIs 1893-95) may be Harry Davis (b.1873, Wednesday 1892-99 per list) = staged `harry-davies-1865` (Sheffield Wednesday 1891-92): not staged in these squads. Wednesday's 1894-95 squad already holds `fred-spiksley-1865`, a duplicate of `fred-spiksley-1870` used here; same man.
- Stoke "Dickson": used `billy-dickson-1866` (1892-93) for 1893-94; the 1894-95 squad holds `bill-dickson-1865`; probably the same man (William Dickson 1892-96 per the list). Stoke "Robertson" (Jimmy 1892-93 staged vs Thomas Robertson 1894-1900 on the list): not staged.
- Sheffield United "Hill" (Bob/Walter) and "Lilley": not staged (no list row seen). Burnley Place sen/jun (Walter Place b.1869 and b.1872 on the list): not staged, ambiguous with `walter-place-1865`.
- Bury 1893-94: list gives Barbour, Millar, Clegg, Davidson, Ross, Plant from 1894; the XIs are April 1894, so left out.
- Liverpool 1894-95 backs "McLean (d)/(j)" and "Hannah (a)": not on the list rows seen; not staged.
- John Murray (Blackburn) and Hugh Dunn (Preston) are placeholders: names only from the lists, no player page read.

## Next batches (ideas)
1. Wikipedia player pages for the Wolves, Bolton, WBA, Preston, Blackburn surnames above (the "List of ... players" pages used cover 100+ apps; the 25-99 app lists, where they exist, may carry the rest), and the second halves of the Sheffield Wednesday, Burnley, Preston and Blackburn list pages (only 0-100k chars read).
2. Rest of the 1894-95 pages: Sep 100k+, Oct 100k+, Nov 100k+, Dec 100k+, Jan 300k+, Feb 100k+ (Everton v Preston/Sheffield United read), Mar 200k+, Apr 300k+.
3. Everton's own squad 1893-94 (none staged) from the same pages: Everton XIs are printed on each report.

## Fold (R-43, 2026-12-01)
- `incoming/R-43/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 11 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1894-95/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
