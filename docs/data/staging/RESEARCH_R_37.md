# R-37 research: 1892-93 squads rebuilt without national-football-teams.com (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-37`: 0 errors.

## Written
- `seasons/1892-93/squads.json`: 14 squads (Preston 9, Bolton 4, Forest 5, Wednesday 8, Derby 7, Burnley 5, Blackburn 8, Notts County 5, WBA 8, Accrington 1, Darwen 1, Burton Swifts 1, Grimsby 2, Bootle 8). Each squad's notes say which source placed which man.
- `people.json`: 1 new man (Fred Spiksley); every other man reuses a core or staged id.
- `proposed/staging_corrections.json`: 4 births (Allsopp, G. Anderson, Cassidy, Fletcher), `applied: false`.
- No squad for Northwich, Crewe, Walsall (no source with names).

## Sources
- bluecorrespondent.co.uk/1892-93/<month>.html (an Everton history site: monthly match-report pages with the OPPOSING XIs as printed by the 1892-93 papers, normal fetch, pages 240k-420k characters read in chunks). It gave surnames (some initials), not first names: a man was staged only where a Wikipedia list page or player page ALSO gives a full name and a career span covering 1892-93.
- Wikipedia "List of <club> players" pages (100+ apps lists, so many 1892-93 men are absent) and player pages.
- footballfacts.co.uk club pages (Bootle 8 men, Darwen/Burton Swifts/Accrington top scorers).
- Months read: Sep to Apr, most chunks; unread chunks (late Sep, Oct, Jan, Feb, Mar tails, all of April after 100k except one chunk) may hold more XIs (Burnley, Wednesday, Accrington, Darwen, Everton v Bolton Dec/Mar).

## Dead ends
- wolvescompletehistory.co.uk: connection refused (not retried). Wikipedia 1892-93 season pages (404 earlier). Wikipedia pages missing: John Murray (b.1868), John Forbes (b.1862), Harry Campbell (b.1869), Bill Allan, Tom Pearson, Billy Reader, Jack Hendry (disambiguation), John Somerville (disambiguation). Wikipedia Crewe list: no player before 1927. Grimsby list link for Sandy Higgins is a different man.
- Squads for Crewe, Northwich, Walsall, Darwen (beyond McKennie), Burton Swifts (beyond Worrall): only surnames in sources.

## Unsure pairs and conflicts
- Tom McInnes: Athletic News prints T. McInnes in the Notts County XI of 17 Dec 1892, but he is a Forest man from 1892 (list 1892-99); put in Forest only.
- Jimmy Oswald: Wikipedia infobox Notts County "1893", Third Lanark 1889-93; XIs of 17 Dec 1892 and 7 Jan 1893 name an Oswald at County. Kept, unverified.
- Harry Daft in both Notts County and Forest (his page: Jan 1893 move).
- John McPherson (Forest): staged `john-mcpherson-1863` (born 1863-03-01) vs a Wikipedia page "John McPherson (footballer, born 1867)": unsettled.
- Core `tom-frith-1866` (born 1866) vs Frith's page (born 1870, Grimsby 1892-99).
- Jack Darroch vs staged `john-darroch-1865`; Johnny McMillan (Derby) vs `james-mcmillan-1869` (Everton squad); Bootle "Hutchinson" in the XI = `john-hutcheson-1865` (spelling).
- Staged men whose birth dates (Becton, Cox, Bloomer, McInnes, McPherson, Tom Perry, Brandon...) came from national-football-teams.com in earlier lanes: not touched here; the squads cite other sources, but those birth fields may deserve the same drop the PM applied to R-31.

## Next batches (ideas)
1. Read the remaining Blue Correspondent chunks (offsets 300000+ of Sep-Mar pages, Feb 200000+ and April 100000+) for more opposing XIs (Wednesday, Burnley, Accrington, Darwen, Bolton league match), plus the Everton pages for Aug and May.
2. Surname-to-full-name pass for the XI men left out (Toone, Whitelaw, Bramley, McGregor, Earp, Scott, Grier, Cowan, Stewart, Horton, McCulloch, Nicholson, Hay...) via Wikipedia player pages or club heritage sites.
3. Bootle/Darwen/Crewe/Northwich/Walsall: FA Cup 1892-93 qualifying and first-round reports with XIs.

## Fold (R-37, 2026-12-01)
- `incoming/R-37/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
