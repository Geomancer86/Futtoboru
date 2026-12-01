# R-04 club officials (first pass)

27 men in `people.json` (13 `unverified` with Wikipedia person pages, 14 `placeholder`: names from "List of <club>
managers" pages but no birth data, 1865 placeholder). `proposed/officials.json` has the role/club/date rows; shape
notes in `proposed/schema_notes.md`. Validator: 0 errors.

Sources: Wikipedia "List of <club> managers" (Aston Villa, Everton, Preston, Blackburn, Bolton, WBA, Burnley, Derby,
Notts County, Stoke, Wolves, Accrington Stanley, Sunderland, Sheffield Wednesday, Man United, Nottingham Forest,
Birmingham, Man City, Grimsby, Crewe, Lincoln, Walsall) and the person pages cited per record.

Coverage: secretaries/secretary-managers for Villa, Everton, Preston, Blackburn, Bolton, WBA, Stoke, Wolves,
Sunderland, Newton Heath, Sheffield Wednesday, Ardwick, Small Heath, Crewe, Lincoln, Walsall; chairmen/patrons McGregor,
Sudell, Houlding; Burnley committee man Bradshaw.

Gaps (no named official on Wikipedia for 1888-92): Burnley secretary, Derby County (first named W.D. Clarke, 1895),
Notts County (committee only), Accrington, Nottingham Forest, Grimsby, Darwen, Bootle, Burton Swifts, Long Eaton,
Birmingham St George's, Sunderland Albion; trainers and ordinary committee men everywhere. Wikipedia pages do not
list chairmen (except Houlding, Sudell, McGregor, Furniss). Pre-1888 holders (Rawthorne, Struthers, Norris, Fielding,
Worrall at Wolves to 1885) and post-1892 ones (Parlby at Ardwick 1893) were left out.
Not fetched (HTTP 404 on guessed titles): Tom Rawthorne, Alexander Nisbet, George Worrall pages.
Id-pair caution: `harry-bradshaw-1853` (Burnley official) is not the player `harry-bradshaw-1873`; Furniss is "Ardwick",
Wikipedia lists his tenure under Manchester City.

Next ideas: (1) club-history sites/local newspaper pages for trainers and committees (Burnley, Derby, Notts County,
Forest); (2) Football League founding meeting delegates 1888 (clubs' representatives) with first names; (3) schema
promotion of `officials.json` into core with `profession` links.

## Fold (R-04, 2026-12-01)
- `incoming/R-04/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 27 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
