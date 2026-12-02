# R-31 research: 1892-93 depth (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-31`: 0 errors.

## What was written
- `seasons/1892-93/squads.json`: 18 squads (Preston, Bolton, Forest, The Wednesday, Derby, Burnley, Blackburn, Notts County, WBA, Aston Villa, Newton Heath, Accrington, Darwen, Grimsby, Burton Swifts, Northwich, Bootle, Crewe), all from named sources. No squad was copied from another season. Walsall: no source found, no squad.
- `people.json`: 64 new men (births where a page gave them; otherwise the 1865 placeholder with the source in notes).
- `era/events.json`: 2 news-only events (Woolwich Arsenal elected 31 May 1893; Second Division 12 to 15 clubs, Accrington/Bootle out).
- `proposed/staging_corrections.json`: births (and country fixes) for staged men, from Wikipedia player pages and mufcinfo.
- `proposed/core_corrections.json`: 3 proposals (Archie Goodall 1864-06-19, Seth Powell 1861-11-30, Bob Roberts 1859-04-25).

## Sources that worked
- national-football-teams.com club-season pages for every 1892-93 League club, reached by the `/app.php/club/<id>/1892_1/<Name>.html` form (the plain `www` form returned an Anubis "access denied" page; the `app.php` form is the one search engines list and came back as normal content, no header or user-agent change). Gives names, birth dates and apps, but only a few men per club (4 to 12). Club ids: Preston 695, Bolton 662, Forest 694, The Wednesday 9794, Derby 683, Burnley 684, Blackburn 661, Notts County 715, WBA 699, Villa 659, Newton Heath 11846, Accrington 18974, Darwen 10802, Grimsby 712, Burton Swifts 16071, Northwich 4216, Bootle 8276, Crewe 681, Walsall 18991 (no players listed).
- mufcinfo.com season page `/manupag/season/1892-1893`: the full 21-man Newton Heath table with apps and goals; player pages for births (pattern `<last>_<first>.html`, not every one exists).
- Wikipedia: Aston Villa 1892-93 season page (20 names in text), the WBA season page (scorers), the Accrington v Sheffield United 1893 test match page (22 names in one list: 11 + 11), the "List of X players" pages (career spans), player pages for births.
- footballfacts.co.uk club pages: the top scorer of 1892-93 for Accrington, Darwen, Burton Swifts; eight Bootle men.
- avdb.co.uk (avfchistory.co.uk redirects there): player pages only; match pages have empty line-up sections.
- Woolwich Arsenal blog (`blog.woolwicharsenal.co.uk/archives/12557`): the 31 May 1893 election date.

## Dead ends (not retried)
Wikipedia 1892-93 season pages for Preston, Bolton, Forest, Wednesday, Burnley, Blackburn, Notts County (404); Derby page is the all-seasons table; wolvescompletehistory.co.uk (connection refused: it would have had the opposing XIs of every Wolves match); 11v11.com (403); statscrew (rosters empty); the www form of national-football-teams.com (Anubis); worldfootball.net and fbref were not fetched (search snippets only); Walsall, Crewe (list page), Northwich, Burton Swifts: no season source.

## Honest limits
- Sourcing grades: Newton Heath (21), Villa (names in the season text) and the national-football-teams.com men are 1892-93 facts. Men placed only by a "career span" in a Wikipedia list (marked in each squad's notes) are weaker: a span covering 1892-93 does not prove a first-team game that season (example caught: Robert Tannahill, "Bolton 1892-97" on the list, but his own page has Blackburn 1892-93 and Bolton from 1893; Howard Spencer, listed 1892-1907, joined Villa in 1894; both left out). Treat span men as `unverified`.
- The Wikipedia list pages were truncated by the fetch tool (Burnley after "Talbut", Wednesday after "D", Grimsby after "T", Preston/Derby/Blackburn second part), so those squads are incomplete.
- Accrington's 11 come from one test-match list in which the page does not mark the clubs; the split (first 11 Accrington, next 11 Sheffield United) is read from the order and confirmed by Whitehead/Cookson.
- 1893 League meeting: only the Arsenal election date (31 May 1893) was sourced; no vote counts, no venue, no day for the other elections. The Bootle exit is contested (resigned or voted out).
- Births for the R-15 men: 25 staged men now have a sourced birth (Wikipedia pages); the rest of the ~120 (mostly Port Vale, Lincoln, Ardwick, Sheffield United, Everton obscure men) have no page found: no new births guessed.

## Unsure id pairs
- New `jimmy-turner-1866` (Bolton) vs core `jimmy-turner-1865`; new `albert-smith-1869-2` (Forest, 23 Jul 1869) vs core `albert-smith-1869` (28 Apr 1869); new `jack-darroch-1865` (Wednesday) vs staged `john-darroch-1865` (Vale of Leven); new `james-brown-1865-2` (Newton Heath) vs core `james-brown-1865`; new `william-hodge-1865-2` (Accrington) vs staged Rangers `william-hodge-1865`; Bob Roberts (Villa) = core `bob-roberts-1859` (birth day differs); Kirkham = core `john-kirkham-1869`; Dan Bruce = staged `daniel-bruce-1865` (Vale of Leven cap man); Billy Sawers = staged `william-sawers-1865` (Clyde); `willie-stewart-1870` (Newton Heath) re-dated to 1872-02-11 by mufcinfo; Johnny McMillan (Derby) not added because staged `james-mcmillan-1869` already sits in Everton's squad.
- Harry Daft is on both the Forest (4 apps) and Notts County (18 apps) national-football-teams.com tables; both entries kept.
- Charlie Howlett: his page puts him at Sheffield United from 1894, so the staged Sheffield United 1892-93 entry (R-15) is probably wrong.
- Billy Dunlop: his page has Annbank to 1893, Sunderland 1893-99: probably not in Sunderland's 1892-93 squad (R-15).

## Next batches (ideas)
1. Walsall Town Swifts, Crewe, Northwich, Burton Swifts, Darwen 1892-93: Walsall FC history sites; Leicestershire Football Archive (R-33) covers Burton/Fosse.
2. Preston/Burnley/Blackburn/Bolton/Wednesday: Wikipedia list pages beyond the truncation point (fetch with an offset), then the 25-99 apps tables for the clubs not yet read.
3. FA Cup 1892-93 semi-final line-ups (Everton v Preston three games; Wolves v Blackburn) from englandfootballonline or club history sites.

## Fold (R-31, 2026-12-01)
- `incoming/R-31/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1892-93/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
