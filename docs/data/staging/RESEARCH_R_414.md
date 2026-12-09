# R-414: PACK A last blockers (squads for 5 clubs, two Second Division results, dates)

Branch `ws/R-R-414`. Nothing here is verified; every man is `unverified` or `placeholder`.

## 1. Squads (people.json: 19 new men; seasons/<s>/squads.json)
Method: Wikidata SPARQL (query.wikidata.org, fetch tool) on full `p:P54/ps:P54` statements with `pq:P580` start, only men with an English Wikipedia article; the R-409 season rule (start year <= Y and end year >= Y+1; an open-ended span counts only its start season; zero-length spans such as 1894-1894 are not counted). Births from Wikidata where consistent with the article; otherwise `<name>-<club>-1865` placeholder. Men with no start qualifier on Wikidata (Lewis Campbell, Billy May, Charlie Leatherbarrow, James Logan, William Jones) were read from their Wikipedia articles and placed only where the article says so. Loughborough 1895-96 also takes five men whose full names the Leicestershire Football Archive 1895-96 text prints with the club (Charles Dickson, Joseph Clark, Walter Ward, Arthur Ward, Henry Middleton). Existing staged/core men are reused by id (same name + same birth year; 24 reused). Club history pages (Wikipedia Burton Swifts, Rotherham Town (1878), Burton Wanderers, Loughborough) and the club categories name no seasons; the Crewe history page does not exist (404); the Crewe category is 1,000+ names without years. Wikipedia club pages are year tables only.

Men per club-season (reused + new):
- burton-swifts: 1893-94 2, 1894-95 5, 1895-96 4, 1896-97 5, 1897-98 4
- rotherham-town: 1893-94 4, 1894-95 6, 1895-96 1
- burton-wanderers: 1894-95 6, 1895-96 7, 1896-97 4
- crewe-alexandra: 1894-95 7, 1895-96 4
- loughborough: 1895-96 10, 1896-97 4, 1897-98 2

All are far under 11: Wikidata holds only a handful of men with articles for these clubs and no free page found names whole squads (Leicestershire archive has surnames only; the Arsenal-Loughborough 1896 PDF is an image). Not a full squad; the generator fills the rest (Q-6 A).

Unsure pairs / notes:
- `billy-may-1865` (William Owen May, b. 26 Sep 1865, Burton Swifts 1895-96 per his article) and Wikidata's Teddy May (Edward Henry May, same birth date, Burton Swifts 1891-93 per his article; Wikidata says 1892-95): possibly one man; Teddy May is NOT added (the article and Wikidata disagree on years). core `billy-may-1864` (Notts County 1888-89) is another man or the same: not merged.
- Charlie Satterthwaite (Burton Swifts 1897-99) reuses `charlie-satterthwaite-1865-2` (born 1877-03-02, already staged at Bury).
- "John Hamilton, ever present in 1895-96" (archive text) is probably Wikidata's Jock Hamilton (`jock-hamilton-1872`): identity not printed, so only the Jock Hamilton id is in the squad.
- Billy Bennett (Crewe): reused `billy-bennett-1872` (already Crewe); Wikipedia's "born 1878" Billy Bennett is the Small Heath man.
- Tom Porteous (Rotherham 1894-95 per Wikidata, born 1864 there) reuses `tom-porteous-1865` (Sunderland, the same Wikipedia article, b. 21 Sep 1865).
- Will Lilley (Wikidata birth 1885), Billy Bennett: bad Wikidata births; placeholders.
- Not added: William Rose (Loughborough Town 1894-95 only), Samuel Mills (article lists both Loughborough and Woolwich Arsenal for 1895-96), Charles Booth (Loughborough 1894, open span), Arthur Brookfield (Crewe from 1896-97).

## 2. The two Second Division results (docs/data, outside incoming)
- 1895-96 second, Woolwich Arsenal v Loughborough: now 5-0 (was 6-0). Second source: the Leicestershire Football Archive 1895-96 Second Division table PDF (leicestershirefootballarchive.com, free) prints each club's home and away goals. Against the CSV grid, every club's home/away W/D/L and goals reproduce except two cells: Arsenal home GF (grid 43, printed 42) and Loughborough away GA (grid 42, printed 41). The only match that is both is Arsenal v Loughborough, so that cell is one goal too high. Loughborough's 2-1 home win on 29 Feb 1896 is also printed in the archive text. Wikipedia's page says 6-0; the 11v11 and englishfootballstats pages are dead sources and were not used. Table reproduced after the fix.
- 1896-97 second, Burton Swifts / Walsall: the Swifts-Walsall results (1-3, 5-2) were right; the two wrong cells were Blackpool's: Burton Swifts v Blackpool 2-2 (grid 2-0) and Walsall v Blackpool 2-0 (grid 2-2). Second source: Wikipedia "1896-97 Blackpool F.C. season" match table (24 Oct 1896 Burton Swifts 2-2 at Burton; 10 Apr 1897 Walsall 2-0 Blackpool at Walsall; the page prints scores home first). The fix reproduces both printed table rows (BRS 9-6-15 GA 61, WAL 11-4-15 GA 69). The Blackpool page agrees with all its other 28 grid cells; the Newcastle United, Newton Heath, Small Heath pages and the Ardwick StatCity page agree with the grid for every cell they cover (Burton Swifts and Walsall cells included).
- Printed conflicts found, not touched: Wikipedia "1896-97 Woolwich Arsenal season" prints Burton Wanderers (A) 14 Sep 1896 2-1 and Newton Heath (H) 3 Apr 1897 2-3; the league grid and the Newton Heath page give Burton Wanderers 3-0 Arsenal and Newton Heath 2-0 Arsenal. The grid was kept (the Newton Heath page agrees with it); Burton Wanderers v Arsenal rests on the grid and a Burton Wanderers season check was not found.
- `--pack-ready 1895-96` and `1896-97`: both Second Division tables "table reproduced"; the remaining blockers are the clubs not yet in core (staged) and the squads of the five clubs (still not 11 men, see section 1).

## 3. Dates
Dates were added only where a Wikipedia club season page prints the match and its score equals the CSV grid score: 1895-96 second 82 of 240 rows (Newton Heath, Burslem Port Vale, Liverpool pages), 1896-97 second 128 of 240 rows (Newton Heath, Small Heath, Woolwich Arsenal, Newcastle United, Blackpool pages). A date shared by two pages must agree, otherwise the row stays undated (none disagreed). Source column carries the page after `; date`. Not done (budget): First Division 1895-98, Second Division 1893-95 and 1897-98 (no free page checked); stevesfootballstats has no page for these seasons (R-409). Rows stay date-ordered, undated after dated.

## Next
1. Dates for the First Division 1895-98 and Second Division 1893-95 / 1897-98 from the club season pages that exist (Aston Villa, Everton, Sunderland, Blackburn, Newcastle...).
2. Squads for these five clubs: the Leicestershire archive Football News PDFs (1896-97, 1897-98) and Burton/Crewe local-history pages as free sources.
3. A Burton Wanderers season source for the Arsenal 2-1 / 0-3 conflict.

## Fold (R-414, 2026-12-03)
- `incoming/R-414/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894-95/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895-96/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896-97/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
