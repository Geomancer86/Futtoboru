# R-754 research: Robertson id bug (a) and 1905-06 positions (b, D61 G2)

Branch `ws/R-R-754`, 2026-12-04. Output: `proposed/dedupe.json` (1 re-point), `seasons/{1897-98,1898-99,1903-04}/squads.json` (re-point targets), `proposed/positions_R-754.json` (R-749 row shape, season 1905-06).

## (a) thomas-robertson-1865-2: two men, not one
- Stoke 1898-99 season page: one Robertson, Tom Robertson, FB, Scotland, 31 league apps. His page (Thomas_Robertson_(footballer,_born_1877), full name John Thomas Robertson, b. 6 Jun 1877, full-back): Stoke 1894-95 and 1897-1900, Liverpool 1900-02, Southampton 1902-04.
- Liverpool 1898-99 season page: one Robertson, Tommy Robertson, MF, Scotland, 33 league apps, 10 goals (scored in Sep 1898 to Apr 1899 matches). His page (Tommy_Robertson, Thomas Robertson, b. 17 Oct 1876, outside left): Hearts 1896-98, Liverpool 1898-1902 (signed March 1898, debut April 1898), Hearts 1902, Dundee 1902-03, Manchester United 1903.
- Decision: two different men. The Liverpool man is already staged as `tom-robertson-1865` (born 1876-10-17, Hearts and Dundee squads) so NO new person record is needed (a second id would duplicate him). The PM applies: `incoming/R-754/proposed/dedupe.json` (remove-squad-entries-only of `thomas-robertson-1865-2` from liverpool 1897-98, liverpool 1898-99, newton-heath 1903-04) plus the three incoming `squads.json` that union `tom-robertson-1865` into those same squads. Apply the dedupe after the fold.
- Same bug found in two more squads: Liverpool 1897-98 (the 1877 man joined Liverpool only in 1900) and Newton Heath 1903-04 (the 1877 man was at Southampton; Tommy is Manchester United 1903). Both fixed by the same files.
- Not touched, to check later: `thomas-robertson-1865-2` people record still lists sources that belong to Tommy (londonhearts 189904171, the 1903-04 Manchester United season page, Tommy_Robertson); and his 1895-96 Stoke squad entry (his page has Hibernian 1895-97). `tom-robertson-1865` is absent from the staged Liverpool 1899-1900 to 1901-02 squads (his page covers them); only 1897-98 and 1898-99 exist as squads here.
- Liverpool men of other seasons in `thomas-robertson-1865-2`: none beyond the above.

## (b) 1905-06 positions
- List by script (pack_gate-style): staged 1905-06 squad men of the 40 clubs, core + staging people, certain/applied dedupe drops removed, no `position` on the person or in any `proposed/positions_*.json`, names two staged men share at a club removed: 711 men; 388 have an own Wikipedia article among their staged sources. G2 men with a position before: 4.5% (34/740 men).
- Route 1, season pages (medium): the 1905-06 season pages of Liverpool, Manchester United, Stoke, Port Vale, Birmingham (small-heath), Chelsea, Manchester City (ardwick) and Hull City print a position per man. GK, FB/full back, HB/half back, FW/forward and IF/CF/OF (Hull) written; DF, MF and blank labels not. Aston Villa and Blackpool pages print no positions. 404: Everton, Newcastle, Arsenal, Bristol City, Sheffield United, Sunderland.
- Route 2, own articles (low), one raw-wikitext article at a time, rules of R-749 (position in infobox or lead, staged club with a year range covering 1905-06, name ties, birth agrees). Rows and rejects below.

## Rejected, own articles
Defender / midfielder only or other group: Bartlett (both ids), Burton, Wilkes, Pearson (Villa), Hemmingfield (centre forward / defender), Bradshaw (forward, right back), Garside (striker, no years). Birth disagrees: Ronald Orr (article 1876, staged 1880). Name does not tie: Kingaby (staged Bert, article Herbert, no printed Bert seen). Not read: Raisbeck, Chorlton, McCracken, Howie, McCall (R-738 rejects).

## Result (b)
- `positions_R-754.json`: 192 rows, season 1905-06. 144 from season pages (medium), 48 from own articles (low).
- Rows per club: hull-city 28, burslem-port-vale 27, small-heath 22, newton-heath 21, stoke 21, chelsea 14, liverpool 12, sheffield-wednesday 7, aston-villa 6, blackburn-rovers 6, preston-north-end 5, everton 5, ardwick 4, newcastle-united 4, bolton-wanderers 4, royal-arsenal 4, sheffield-united 2.
- Gate (pack_gate.measure on a scratch copy of staging, 1905-06 G2 men with a position): 4.5% -> 30.3% (740 men). L1 60 not reached.
- Also read and not written (own articles): Everton: Makepeace (cricketer page, no football position), J. Taylor (blank), Abbott (inside left / left half), T. McDermott (Everton 1903-1905 only); Arsenal: Ducat (centre forward, right half), A. Gray (defender); Sheffield United: Lipsham (midfielder), Wilkinson (defender); Blackburn: S. Wolstenholme (defender), W. Whittaker (Blackburn 1900-01 only), Davies (staged Bill, article William: tie unproven), Struthers (birth 1879 vs staged 1878); Villa: Wilkes (midfielder), J. Pearson (no infobox), Kingaby; Bolton: none beyond those written.
- The two staged Billy Scott ids at Everton (william-scott-1882, billy-scott-everton-1865, same birth) both got the same row; the PM may want to dedupe them.
- Season pages with no use: Aston Villa and Blackpool (no positions); 404: Everton, Newcastle, Arsenal, Bristol City, Sheffield United, Sunderland.

## Where I stopped
About 325 of the 388 own-article men are unread (about 60 articles read) (rebuild the list by script: staged 1905-06 men with no positions_*.json row, own article among sources). Read so far, roughly in order: Liverpool, Preston, Sheffield Wednesday, Newcastle, Aston Villa, Blackburn, Bolton, Everton, part of Arsenal and Sheffield United. Not started: Derby, Sunderland, Bury, Middlesbrough, Leeds City, Nottingham Forest, Wolves, Burnley, West Brom, Bristol City, Chelsea/Blackpool/Hull/Stockport article men, Stoke article men, and the other 17 clubs. No site was dead (Wikipedia raw only; no Wikidata).

## Fold (R-754, 2026-12-04)
- `incoming/R-754/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-754.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1897-98/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1898-99/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1903-04/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1897-98/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `liverpool` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `newton-heath` differs from the top-level record (top-level kept, sources/notes merged)
