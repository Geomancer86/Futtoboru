# R-488 (PACK A): undated 1893-98 League results and empty crowds

Files changed: `docs/data/results_1893-94_first.csv`, `1894-95_first`, `1895-96_first`, `1897-98_first`, `1897-98_second` (attendance/date/source cells only). Empty cells before: dates 147 undated, crowds 1,496 empty (1893-94..1897-98).

## Filled (24 cells)
| File | Dates | Crowds |
|---|---|---|
| results_1893-94_first | 0 | 1 (Preston 2-4 Everton 13 Jan 1894, 10,000) |
| results_1894-95_first | 0 | 1 (Everton 2-1 Wolves 8 Apr 1895, 8,000) |
| results_1895-96_first | 0 | 2 (Everton 1-1 Bolton 6 Apr 1896, 15,000; Stoke 1-2 Everton 11 Apr 1896, 3,000) |
| results_1897-98_first | 0 | 19 (Everton matches, Liverpool Mercury figures) |
| results_1897-98_second | 1 (Grimsby 3-0 Blackpool, 19 Mar 1898) | 0 |
| others (1893-94 second, 1894-95 second, 1895-96 second, 1896-97 first/second, 1897-98 second except above) | 0 | 0 |
Total 24 (23 crowds, 1 date). Undated left: 146.

## Sources read (fetch tool)
- stevesfootballstats.uk `football_league_division_one_1893-94.html` and `..._1894-95.html`: none of the 23 + 29 empty-crowd matches is printed. The 1893-94 page lacks the January/early-March 1894 matches and the 1894-95 page stops at 25 March 1895 (April matches missing; its 22 Sep 1894 and 27 Dec 1894 lines print different results: Everton 6-1 Forest on 15 Sep; Wolves 1-1 WBA). Nothing filled from it.
- Everton Chronicles (bluecorrespondent.co.uk) monthly pages: 1893-94 Jan; 1894-95 Sep 1894, Apr 1895; 1895-96 Nov 1895, Feb 1896, Apr 1896; 1897-98 Sep to Apr. Rule: a crowd is filled only when every printed figure for the match agrees (one paper's single figure counts; "about/quite/some" qualifiers dropped to the number). Papers' report dates on the page are issue dates, not match dates; the CSV date was kept.
- Wikipedia `1897-98 Blackpool F.C. season` (raw): prints "19 March ... travelled to Grimsby Town. The home side won 3-0" (19 Mar 1898 is a Saturday); the Lincoln and home-Grimsby matches have no printed date ("eight days later" is arithmetic, not used) and no crowds. `1897-98 Derby County F.C. season` is a redirect; Blackburn/Bolton/Bury/Notts County/Preston/Sheffield Wednesday/WBA have no 1893-98 season pages (allpages prefix listing), so the 56 undated 1897-98 First Division rows stay. R-472/R-480 scorer rows carry dates but no scores, so they are not a same-score source.
- Not reached: Port Vale season pages (Port Vale rows are already dated), Burton/Crewe/Grimsby/Lincoln/Notts County pages for the 1894-98 Second Division rows (no season pages exist in the Wikipedia prefix listing).

## Left empty because Everton Chronicles figures conflict (spread)
1893-94: Darwen 3-3 Everton 10,000 / 10,000 / 12,000; Everton 2-0 Newton Heath 7,000 / 6,000. 1894-95: Forest 2-3 Everton 8,000 / 6,000; Everton 2-3 Derby 1,000 / 15,000 (one reads "a thousand"); Sunderland 2-1 Everton 20,000 / 18,000 / 15,000 / 20,000+; Villa 2-2 Everton 5,000 / 5,000 / 4,000. 1895-96: Sheffield United 1-2 Everton 6,000 / 10,000 (two stages of the match, same paper); Derby 2-1 Everton 8,000 / 9,000. 1897-98: Liverpool 3-1 Everton 27,000 start / 30,000; Villa 2-1 Everton 25,000 / 30,000; Wednesday 1-0 12,000 / 14,000 / 16,000; Stoke 1-1 4,000-5,000 (range); Preston 1-1 3,000 / 2,000; all four April matches (Forest, Derby, Stoke, Sunderland). No figure printed: Notts County 3-2 Everton, Sheffield United 4-1 Everton (30 Oct 1897; not in the October page). Not found in the text read (pages truncated): Sunderland 3-0 Everton 22 Feb 1896 (read to 200,000 chars).

## Date conflicts of RESEARCH_R_483.md
- Bolton 2-0 Sunderland: stevesfootballstats 1893-94 prints 23 Mar 1894 (6,000), matching the CSV; the footballsite Sunderland page (23 Apr) is the odd one. CSV unchanged.
- Preston 3-1 Forest and Small Heath 1-0 Burnley (1894-95): stevesfootballstats 1894-95 prints both on 21 Mar 1895, as the CSV; the Forest and Burnley footballsite pages (23 Mar) are the odd ones. CSV unchanged.
- The other 5 (Grimsby 0-0 Newcastle, Burton Swifts 7-0 Ironopolis, Leicester 2-1 Port Vale, Notts 3-1 Newcastle 1896, and the two score conflicts) have no third source found; left as they were.

## Checks in code
Row by row against HEAD: 24 rows changed, only date (empty before), attendance (empty before) and source (original text kept, ` att:<url>` / ` date:<url>` appended) cells; teams and scores identical; no row added, removed or reordered. `validate_staging.py --pack-ready all`: every 1893-98 division "table reproduced" (unchanged). `python tools/data/validate.py`: 0 errors (PLACEHOLDERS.md reverted). `pytest -q tools/data -k "results or csv or pack_ready"`: 28 passed.

## Next
- 1897-98 First Division and the Burton/Crewe/Grimsby/Lincoln/Notts County Second Division rows need a dated fixture source (club history sites, Wikipedia season grids with dates on other titles); none found free here.
- Everton Chronicles pages for the remaining matches only help Everton; other clubs have no equivalent free monthly archive found.

## Fold (R-488, 2026-12-03)
- `incoming/R-488/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
