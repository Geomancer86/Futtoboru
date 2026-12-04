# R-587 research: FA Cup non-league club ids 1932-33 and 1933-34, R-584 open pairs

Branch `ws/R-R-587`, 2026-12-04. Method of R-584: the season's Wikipedia FA Cup page (`&action=raw&section=N`, tie wikilinks) then the linked club article. Range edited: `facup_1932-33.csv`, `facup_1933-34.csv`, plus the rows of `facup_1928-29.csv` / `facup_1931-32.csv` for merged or split ids. Fetch tool answers are model readings of pages. Corrections are in `proposed/staging_corrections.json` (62 rows, `old` copied by script; checked by hand, not applied by validate). New record `enfield-1919` in `clubs.json`. 1934-38 (R-585/R-586 files): verdicts below for the PM, no CSVs touched; the 1934-38 FA Cup pages were not read in this lane (time went to the 1932-34 pages and the pairs).

## Four R-583 pairs
- `boston-town-1932` -> **merged** into `boston-town` (page links Boston Town F.C. (1920s), the article of the kept id; 1 CSV row repointed, record deleted).
- `altrincham-1933` -> **merged** into `altrincham` (1933-34 page and the Cheshire Senior Cup page both link Altrincham F.C.; founded 1891 set).
- `wycombe-wanderers-1932` -> **merged** into `wycombe-wanderers` (1932-33 and 1896-97 Southern League pages both link Wycombe Wanderers F.C.; founded 1887 set; 2 rows).
- `romford-1932` v `romford`: **kept apart** by the page: the article says the 1876 club played Southern League 1909-10 and folded 1910-11; "Romford" was re-established 1929. Notes on both.

## Per slug, 1932-33 (non-League, by the script)
kept (link target = article of the id): corinthians, crook-town, dartford, darwen, denaby-united, dulwich-hamlet, folkestone, gainsborough-trinity, guildford-city, hereford-united, ilford, kingstonian, margate, scarborough, scunthorpe-united, stalybridge-celtic, workington, yeovil-town (printed Yeovil & Petter's United, link Yeovil Town F.C.).
kept with founded/notes (corrections): marine (1894), ryde-sports (1888), lloyds-sittingbourne (1927), merthyr-town (1908), nelson (1882).
repointed: spennymoor -> spennymoor-united (printed Spennymoor United, link Spennymoor United A.F.C.).
merged: boston-town-1932, wycombe-wanderers-1932 (above). kept apart: romford-1932.

## Per slug, 1933-34
kept: barnet-fc (link Barnet F.C.; article: original 1888 club ceased 1901-02, post-1919 "third instance" continues; no split), bath-city, cheltenham-town, dartford, darwen, dulwich-hamlet, folkestone, gainsborough-trinity, hayes, ilford, kettering, kingstonian, lancaster-town (link Lancaster City F.C.), margate, northfleet (link Northfleet United F.C.), oxford-city, scarborough, scunthorpe-united, workington.
kept with founded/notes: epsom-town (link Epsom & Ewell F.C.: Epsom Juniors 1918, Epsom Town 1922-34; founded 1918), north-shields (1896).
kept, nothing to set: london-paper-mills, south-bank-st-peters (stub articles, no dates).
kept, link does not tie: sutton-town (the article is the 2007 club; says an earlier Sutton Town folded 1997).
repointed: spennymoor -> spennymoor-united. merged: altrincham-1933.
newark-town: kept, **closed**: staged `newark-fc` says defunct by 1914, the Newark Town article gives Midland League 1925-33 and 1936-40: not the same club; no founding set.

## R-584 open pairs
- `horwich` / `horwich-rmi`: **closed, two clubs**: the Lancashire League page links Horwich F.C. (Horwich L&Y 1887, wound up 1900), whose hatnote says "not to be confused with Horwich RMI F.C." (the Leigh Genesis article of horwich-rmi).
- `wellingborough-town` / `-1928`: **merged** into `wellingborough-town` (1901-02 qualifying page links the same article, which prints one club 1867-2002; founded 1867, Redwell 1905-19 set; 1 row repointed). The 1888-89 page read does not print the name: unverified for that year.
- `mexborough-town` / `mexborough-athletic`: **merged** into `mexborough-athletic` (Sheffield & Hallamshire Senior Cup page prints Mexborough Town for 1910-11, 1922-23 and links Mexborough Athletic F.C.; event text repointed).
- `jarrow` / `jarrow-fc`: **closed, kept apart** (article: 1894 club disbanded 1902, new one to 1909, a later Jarrow from 1912/1920).
- `newark-town` / `newark-fc`: closed, kept apart (above).
- `enfield`: **split**: new `enfield-1919` for the 1931-32 side (article: original club disbanded after the First World War, Grange Park men took the name); 1 row repointed.
- `dagenham-town`: **open**: the page links Dagenham F.C. (1949) which does not tie; no other page found in this lane.
- Barnet 1888/1919 and Leyton: open (no page splits them).

## 1934-38 verdicts for the PM (apply in R-585/R-586 CSVs)
Rows printing Boston Town, Wycombe Wanderers, Altrincham, Spennymoor United, Mexborough Town, Horwich, Wellingborough Town, Enfield, Newark Town, Marine, Ryde Sports etc. in the 1934-38 CSVs should use: `boston-town` (not -1932), `wycombe-wanderers`, `altrincham`, `spennymoor-united` (not `spennymoor` when Spennymoor United is printed), `mexborough-athletic`, `wellingborough-town`, `enfield-1919` (post-1919), `newark-town`, `romford-1932` for a printed Romford of the 1930s, `marine`, `ryde-sports`. Do not create `*-1932/-1933` ids. The page per season still decides the link target.

## Gaps and next
- 1934-38 season pages not read (R-585/R-586 files not on research yet).
- Dagenham Town of 1929-30; Leyton; Barnet split; Jarrow 1912 start; Epsom Town 1939-46 club.
- Next: read the 1934-35..1937-38 FA Cup pages for non-League links once their CSVs land.

## Fold (R-587, 2026-12-04)
- `incoming/R-587/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 62 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
