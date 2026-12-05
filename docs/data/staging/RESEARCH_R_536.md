# R-536: births for the 1905-06 placeholder men, pair decisions

Branch `ws/R-R-536`, 2026-12-04. Sonnet lane. Neighbour lane R-535 (1906-08) untouched.

## Method
- Placeholder men listed by script (squads/1905-06 x people.json, `born` = 1865): 484 men in 56 clubs. English/Welsh League clubs hold 316 of them (Blackpool 19, Hull City 16, Ardwick 15, Clapton Orient 15, Chelsea 14, Stockport 14, Forest 13, Preston 12, Arsenal 12, Middlesbrough 11, Burton United 11, Sunderland 10, Sheffield United 10, Wolves 10, Notts County 10, Newcastle 8 ...), 154 Scottish clubs (Hearts 17, Port Glasgow 16, Airdrie 11, Kilmarnock 11, St Bernard's 11, Morton 10, St Mirren 10 ...), German clubs 13 (Leipzig 5, Pforzheim 8).
- Wikidata SPARQL (fetch tool), exact label = the staged name, full statements `p:P54/ps:P54`, birth P569 within 1860-1892, a club statement with start <= 1906 and end >= 1905 (or no span with age plausible for the squad club). All 473 distinct staged names run in 12 queries; a hit counts only when the statement's club is the staged club (Arsenal = royal-arsenal, Man City = ardwick, Leyton Orient = clapton-orient) and the Wikipedia article (sitelink) is cited. `-01-01` read as year only.
- Not applied: namesakes at another club (Frank Pearson, Willie Porter: Chelsea statements with born 1894 are wrong-item), Archie Gray (R-521 article-year conflict), Soldier Wilson (nickname), initials, and short-form mismatches (Tom Niblo for "Tommy Niblo", Dicky Bond / Dickie Bond, Sid Corfield / Sidney Corfield, Jimmy McCormick / James McCormick, Dusty Rhodes): no page prints both forms.
- Two articles read for the 27 candidates gave extra births (Alec Hellewell b. 1880 "Alexander Hellewell"; Billy Banner b. 1878 "William Henry Banner").

## Result
- `proposed/staging_corrections.json`: 43 `born` rows for placeholder men (old = 1865 by script), plus the placeholder -> unverified rows where the man was still `placeholder`. 41 are men of the 1905-06 squads: Royal Arsenal 4, Everton 4, Newcastle 3, Notts County 3, Blackburn 3, Sunderland 3, Middlesbrough 3, Stockport 3, Clapton Orient 2, Sheffield United 2, Grimsby 2, Gainsborough 2, Preston, Derby, Forest, Liverpool, Bolton, Wolves, Wednesday 1 each; 2 more (Hellewell, Banner) sit in 1904-05 squads. 443 of the 484 placeholder men of the 1905-06 squads remain (Scottish clubs 0 of 154 done: Wikidata gives nothing; German clubs 0).
- Two further rows fix births on existing ids: `john-dick-1877` 1877-01-29 -> 1876-01-29 (article infobox), `andrew-davidson-1878` 1878 -> 1878-02-24.
- `proposed/dedupe.json`: 12 rows: 9 certain (John Dick x2, Irvine Thornley x2, Andrew Davidson x2, Ernest Needham -> core `ernest-needham-1873`, Jack Bell Preston -> `jack-bell-1868`, Charlie Aston x1), 3 rejected (Jimmy McLean Preston/Orient, Jenkinson, Alf/Charlie Aston).

## The 27 R-534 candidates
R-534 left the page's long form out, so each pair has ONE staged id (nothing to merge); a dedupe row needs two ids. Decisions:
- Page prints both forms for one man (same man, certain; birth set above where placeholder): Alec/Alexander Hellewell (article title Alec, full name Alexander), Billy/William Banner (William Henry Banner); R-521's page-tied Jimmy/James Blessington (b. 1874-02-28) stays as merged there.
- Short forms of the same given name, no page read (probable, same club, same span, no other man of the surname there; no row since no second id): Robert/Bob Suart, Thomas/Tommy Thorpe, Michael/Mike Donagher, Joseph/Joe Ryalls, John/Jack Eastham, Jack/John Cuffe, William/Willie Orr, Thomas/Tommy Callaghan, Joe/Joseph Irvine, Jimmy/James Haig, Charles/Charlie Axcell, Freddie/Fred Haycock, William/Bill Oakes, William/Billy Morgan, Archibald/Archie Hubbard, Albert/Bert Hodgkinson.
- Different given names, rejected (never merged on surname): Sam vs George Dodd (the George Dodd article prints neither Sam nor the 1905-06 line-up form; its birth is two dates 1881-12-16 / 1885-02-07, so no birth row), Walter vs Billy Roberts, George vs Jack Beech, William vs Kilty Cameron, Frederick vs Gordon Coles, Jimmy vs Billy Williams, Alf vs Charlie Aston, William/Thomas/Bill Jenkinson (the Bill Jenkinson article b. 1874 has Burnley/West Ham, not Gainsborough).
- The four brief pairs: John Dick certain, Irvine Thornley certain (the page's 1883-10-11 beats Wikidata 1883-12-06), Andrew Davidson certain, Ernest Needham certain (core id kept); Jimmy McLean Preston/Orient rejected (the b. 1881 article puts him at Clachnacuddin/Bradford City/Clapton Orient/Burnley, Wikidata has him at Orient 1905-06; neither source ties him to Preston).

## Gaps / next
1. 443 placeholder men: Scottish clubs (154) need club season pages / londonhearts (Wikidata yields nil); lfchistory-only English men (Chelsea 14, Hull 16, Blackpool 19) need Wikipedia article reads under their full names (Wikidata labels often long form: Billy -> William).
2. Variant-name pass: Wikidata label forms differ (Tom/Thomas Niblo, Dicky/Dickie Bond, Sid/Sidney Corfield, Jimmy/James McCormick, Dusty/Ernie Rhodes): needs a page printing both forms.
3. Unresolved Jack Bell (Barnsley) and Dick-type Wikidata items with two birth statements (John Tait Robertson).

## Fold (R-536, 2026-12-04)
- `incoming/R-536/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
