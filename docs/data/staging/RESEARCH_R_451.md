# R-451 research: grounds of the 1888-93 League and Football Alliance clubs (D57)

Files (`proposed/`): `staging_corrections.json` (2 staged-ground note rows, `applied: false`, `old` copied by script from grounds.json),
`core_corrections.json` (14 core-ground rows, `old` copied by script from core grounds.json; core is read-only),
`ground_by_season_R-451.json` (8 rows on a club's ground per season in squads.json). No new ground record: every ground of the
28 clubs is already staged or in core (checked by script, all season grounds resolve; Burton Swifts 1891-92 and Preston 1892-93 had no ground set).
Sources: Wikipedia ground and club pages only (fetch tool). Heritage sites and Everton Chronicles were not reached (see Not found).
Most facts were already staged by R-07, R-23, R-80, R-418; this batch checks them against the pages and adds what was missing.

## Ground per season (club -> ground, printed moves)
| Club | Grounds 1888-93 | Printed move/dates | Check |
|---|---|---|---|
| Everton | Anfield to 1892, Goodison Park 1892-93 | Anfield from 1884 (first match 28 Sep 1884); Goodison opened 24 Aug 1892 | squads ok |
| Liverpool | Anfield 1892-93 | first match 1 Sep 1892; League from 1893-94 | ok |
| Newton Heath | North Road all seasons | to 1893, then Bank Street (staged) | ok |
| Small Heath | Muntz Street | 1877 to 22 Dec 1906 | ok |
| Sunderland | Newcastle Road | 1886 to 23 Apr 1898; first League home game 13 Sep 1890 | ok |
| Sunderland Albion | Blue House Field, Hendon | years not printed; shared with Olympic 1891-92 | ok |
| Wolves | Dudley Road to 2 Mar 1889, Molineux from 1889-90 | "moved for the start of 1889-90" | squads 1889-90 wrong (dudley-road) |
| Blackburn | Leamington Road to 1890, Ewood Park from 1890 | ten-year lease 1890, freehold 1893 | squads 1892-93 wrong (leamington-road) |
| Nottingham Forest | Gregory Ground 1885-90, Town Ground from 2 Oct 1890 | | squads 1892-93 wrong (gregory-ground) |
| Preston, Burnley, Aston Villa, Bolton, WBA, Accrington, Derby, Notts County, Stoke | Deepdale, Turf Moor, Wellington Road, Pike's Lane, Stoney Lane, Thorneyholme Road, County Ground, Trent Bridge, Victoria Ground: no move 1888-93 | | Preston 1892-93 had no ground |
| Ardwick, Sheffield Wednesday, Sheffield United, Bootle, Darwen, Lincoln, Burton Swifts, Walsall, Crewe, Grimsby, Long Eaton, Birmingham St George's | Hyde Road, Olive Grove, Bramall Lane, Hawthorne Road, Barley Bank, John O'Gaunt's, Peel Croft, Chuckery, Alexandra Recreation Ground, Clee Park to Abbey Park (30 Aug 1889), Recreation Ground, Cape Hill | Grimsby is the only move (1889) | Burton Swifts 1891-92 had no ground |

## Found (new in this batch, all in the proposed rows)
- Cape Hill (St George's): 1886-92 per Grounds list, "ready for 1886-87"; infobox c. 12,000 (core says opened 1875, capacity 5,000: two rows). No rent (brewery free use after the Alliance).
- Dudley Road: last match 2 Mar 1889 (also the 10,000 record); Wolves at Molineux from 1889-90.
- Hawthorne Road: stands opened 1889; record 20,000 (friendly v Everton 26 Dec 1889) against core capacity 5,000; last League match 15 Apr 1893.
- Anfield: first match, 20,000 "capable", rent chain, Liverpool's first match (see conflicts).
- Wellington Road (rent 5 pounds first sub-let, stands undated, last League match 22 Mar 1897), Muntz Street (lease bought 1895 for 275 pounds, Villa stand 1897 for 90 pounds), Turf Moor (800 seats plus 5,000 behind each goal, Star Stand 1891), Olive Grove (20,000 on 14 Feb 1891), Bramall Lane (Ellison's 70 pounds rent), Hyde Road (stand dates, 600 pounds 1890), Newcastle Road (first League game 13 Sep 1890).
- Wikipedia pages read that print nothing new: Stoney Lane (600-seat stand, record 20,977 Mar 1895, closed 1900), Pike's Lane (record 20,000 on 24 Feb 1894, last match 13 Apr 1895), Thorneyholme Road (record 10,000, 2 Jan 1893), Victoria Ground (1,000 stand + 4,000 bank = about 5,000, first match 28 Mar 1878), Deepdale (leased 21 Jan 1875, first association match 5 Oct 1878), Abbey Park (record 10,000 on 26 Dec 1896, 300-seat stand from Clee Park), Racecourse/County Ground (Derby 1884-95; no stands, record or rent), Sincil Bank page for John O'Gaunt's (1884-95 only), Crewe (Recreation Ground until 1896).

## Conflicts (not resolved)
- Anfield: tenancy 1884-1891 (lead) v 1884-1892 (infobox, Everton page); rent 100 to 240 pounds "by 1888" (Everton page) v 240 in 1891 (core description) v 150/250/250/125 owed (Blue Correspondent, R-418). The 6,000 pounds purchase price in the core description is on neither page read.
- Chuckery: opened 1875 (Walsall page) v 1881 (core) v foundation 1888 (earlier row).
- Trent Bridge: moved 1883 (text) v tenancy "1873-1877, 1894-1910" (infobox).
- Long Eaton Recreation Ground: 1885 (ground section) v 1884 (history section); core already corrected to 1885 by R-23.
- Walsall's later grounds: West Bromwich Road to 1896 (grounds section) v Fellows Park "start of the 1895 season" (history).
- Birmingham St George's record 12,000 v Notts County (18 Jan 1889) has no venue on the page.
- Bramall Lane page: the semi-final and Sheffield United's formation both 22 March 1889; John Street Stand 1896 v "completed in 1966".
- Core capacities that are record crowds, not capacities: Wellington Road, Leamington Road, Olive Grove (20,000 v 10,000), Hawthorne Road.

## Not found (where looked)
- Capacity, record crowd, rent or stands with dates: Clee Park, Alexandra Recreation Ground, Long Eaton, Blue House Field, Chuckery (Wikipedia pages only), Ewood Park stands before 1893, Deepdale capacity and rent, Trent Bridge, Racecourse stands.
- Club heritage sites and Everton Chronicles: not fetched this batch (time); no figure here comes from them.
- Where Forest played home games in September 1890 before the Town Ground opened; Sheffield United's first match at Bramall Lane; the day of Everton's first League match at Goodison is staged already.
- No ground opened or closed dates were inferred; staged grounds have no closed field, so closing dates sit in notes.

## Next
1. Club heritage pages (Everton Heritage Society, Wolves, Birmingham City, Forest, Wednesday) for stands and capacity before 1893.
2. Inglis-based Wikipedia pages for Football Alliance grounds (Crewe, Long Eaton, Lincoln): a dedicated source pass.
3. Apply the `ground_by_season` rows to squads.json after review (Wolves 1889-90, Blackburn and Forest 1892-93, Preston, Burton Swifts).

## Fold (R-451, 2026-12-03)
- `incoming/R-451/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/core_corrections.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/ground_by_season_R-451.json`: 7 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/ground_by_season_R-451.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
