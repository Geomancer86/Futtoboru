# R-111 research: England 1926-27 to 1928-29 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-111`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (League season pages 1926-27, 1927-28, 1928-29; FA Cup final pages 1927-29; Cardiff City 1926-29 and Huddersfield Town 1926-29 season pages; Dixie Dean, Hughie Gallacher, Teddy Wakelam, Derek McCulloch, Torquay United, Carlisle United, Plainmoor, Brunton Park, "1927 in British radio", "1926-27/1927-28/1928-29 in English football"), soccerhistory.co.uk and efcstatto.com (Dean's 60th goal), and the Wikidata SPARQL endpoint (query.wikidata.org through the fetch tool; per club: players with that club in P54, exact label + surname, born 1865-1912). No curl. Dead (not retried): 11v11.com and thestar.co.uk (403), arsenal.com history page (404), national-football-teams.com (not used). 404 Wikipedia pages: 1926-27 Newcastle United, 1928-29 Sheffield Wednesday, 1927-28 Everton, 1926-27 Arsenal season squads, "BBC Radio commentary on football". No squad copied from another season.

## Counts
- era/events.json 21: 12 champion events (First, Second, Third North, Third South for 1926-27, 1927-28, 1928-29) each with the FULL 22-club table as printed (W-D-L GF-GA Pts; all 12 checked: W+D+L = 42, 2W+D = points, goals for = goals against, wins = losses, points descending; the one exception is Stockport County 1926-27, printed 49 = 51 minus the two-point deduction); the three FA Cup finals with both XIs, routes and scorers; the first BBC League commentary (22 Jan 1927) and the first FA Cup final commentary (23 Apr 1927); Dean's 60th goal (5 May 1928); Stockport's points deduction (26 Mar 1927); Torquay United and Carlisle United as new members.
- people.json 85 new: 69 with a Wikidata birth, 16 placeholders (listed below); Hughie Gallacher (b. 1903-02-02) and Dixie Dean (b. 1907-01-22) as persons. 3 men reused from staging (Elvet Collins, Billy Watson `billy-watson-1865-2`, Alex Finney placeholder reused with a proposed birth correction) plus the R-106 Huddersfield men (Barkas, Brown, ... born-match) and Keenor, Farquharson, Len/Willie Davies, George Blackburn, Billy Hardy, Tom Wilson, Billy Smith, Mercer etc.
- seasons squads 10, all with `ground`: Cardiff City 1926-27 (26, includes the 1927 Cup-winning XI), 1927-28 (24), 1928-29 (30); Huddersfield Town 1926-27 (24), 1927-28 (24, includes the 1928 final XI), 1928-29 (26); the XIs only (marked) of Arsenal 1927, Blackburn Rovers 1928, Bolton Wanderers 1929, Portsmouth 1929. `royal-arsenal` = Arsenal.
- clubs.json 2 (Torquay United, Carlisle United), grounds.json 2 (Plainmoor, Brunton Park), places.json 2 (Torquay, Carlisle), text/en/history.json 2 clubs + Gallacher and Dean bios, proposed/staging_corrections.json 2 (Alex Finney's birth and confidence).

## Flags
- Dean's 60th: sources disagree on the score and crowd. soccerhistory.co.uk and a search summary give Everton 3-3 Arsenal at over 48,000 (Shaw twice, Dean hat-trick, 60th about the 82nd minute); efcstatto.com implies 3-1 and about 60,000 (and says it does not state the score). The event keeps 3-3 and the disagreement. The Dixie Dean Wikipedia page gives the 60 goals but not the date or opponent, so 5 May 1928 v Arsenal rests on those two sites and the brief. "Charlie Buchan's last match" is from one secondary source only.
- First League commentary (22 Jan 1927): Wikipedia says Teddy Wakelam with C. A. Lewis; a search summary says Arsenal's history page credits George Allison (page 404 when fetched, so not used). The match was Arsenal 1-1 Sheffield United. FA Cup final commentators (Allison and McCulloch) are from the 1927 final page; the McCulloch page names only him.
- FA Cup final 1928 page: both lists printed under swapped headings (as in R-104/R-106); assigned by the scorers (Roscamp, McLean for Blackburn; Jackson for Huddersfield) and captains (Healless, Stephenson). 1929 likewise (Bolton: Butler, Blackmore, Seddon captain; Portsmouth: McIlwaine captain). 1929 Bolton route: Leicester City given as 2-1 and 1-2 on the page.
- 1927 final scorer: Ferguson, 74 minutes, via goalkeeper Dan Lewis's elbow (page text).
- Champion dates are the end of the season, month only (1 May each year); no clinching days found. Everton's 1928 page: the exact title-clinching day is not on the League page.
- Top scorers' clubs: First Division 1926-27 Trotter (37) and 1928-29 Dave Halliday (43) have no club on the League pages; Trotter is The Wednesday's per "1926-27 in English football" (the page lists him under The Wednesday).
- Nationality: printed on the Huddersfield pages (Scotland: Campbell, Jackson, Steele, George Wilson, Devlin; Ireland: Cumming; Wales: Evans, Lewis); Scotland for Hughie Ferguson, Billy Hardy (staged), Gallacher, Jock Hutton, Tommy McLean, Jock Gilfillan and Wales for Bob John, Ireland for Alec Mackie: by career, not printed on the pages read. Everyone else defaults to England, so several Welsh Cardiff men (Keenor, Nelson, Farquharson, Curtis...) and Arsenal's Lewis, Kennedy etc. are probably mis-marked.
- Wikidata labels that differ from the football name: Jock Crawford = Q4934890 "Bobby Crawford" (matched by surname + Blackburn only), Tommy McLean = Q6207404 "Jock McLean" (surname + Blackburn only), Jimmy Nelson = "James Nelson" (Q6140321), Jock Hutton = "John Hutton", Harry Healless = "Henry Healless", Jim McClelland = "Jimmy McClelland". Sam Smith (Cardiff, 2 apps) and William Roberts matched by surname + Cardiff only. Birth years that are Wikidata 1 January (year only really): Billy Mercer 1892, Willie Campbell 1900, Percy Richards 1906, William Roberts 1907.
- Billy Smith (Huddersfield): the id is the staged `billy-smith-1865-2` from R-106 (Wikidata has two Huddersfield Billy Smiths, 1895-05-23 Q1179736 and 1900-11-19 Q4913320; the famous inside-forward is taken as the first); no correction was proposed for him.
- 1927-28 First Division: seven clubs on 39 points (Wednesday to Portsmouth, 14th-20th); Tottenham (38) and Middlesbrough (37) went down.
- Aberdare Athletic failed re-election in 1927 and Torquay United came in the same year; the pages do not say Torquay replaced them directly, nor the vote counts.

## Unsure id pairs
- `billy-watson-1865-2` (Huddersfield) reused; Wikidata has only a Billy Watson Snr. (1893-12-31) in the Huddersfield list, not matched.
- `frank-moss-1865` (b. 1895-04-17, earlier staged) is a different man from Cardiff's Frank Moss (new placeholder `frank-moss-1865-2`).
- `david-watson-1865` (Scotland, older) is not Portsmouth's David Watson (`david-watson-1865-2`); `jack-smith-1898` (Portsmouth, Wikidata) is a new man distinct from `jack-smith-1895` (Bolton 1926); `tom-watson-1902` (Cardiff) is not `tom-watson-1859`.
- `hughie-gallacher-1903` vs staged `hugh-gallacher-1865` (b. 1870, an earlier man); `fred-cook-1865` (Portsmouth 1929) vs `fred-cook-1863`.
- `hughie-ferguson-1898` (Cardiff) vs the older staged Fergusons; `jimmy-munro-1905` vs `jimmy-munro-1865`; `george-wilson-1905` (Huddersfield) vs the older staged George Wilsons.

## Gaps
- Squads: Newcastle United 1926-27, Everton 1927-28 and Sheffield Wednesday 1928-29 have no source (the Wikipedia season pages are 404 or hold no table); Middlesbrough, Manchester City, Stoke City, Bristol City, Millwall, Grimsby, Charlton and the Second/Third Division champions not tried. Arsenal, Blackburn, Bolton and Portsmouth only as Cup-final XIs. No position or appearance data kept.
- 16 placeholder births: John Jennings, Potter Smith, George Tysoe, Joe Hillier, Albert Miles, Thomas Helsby, Emlyn John, Frank Moss (Cardiff); Willie Rankin, George Thornewell (Blackburn); George Gibson (Bolton); Thomas Bell, David Thackeray, Jack Weddle, David Watson, Fred Cook (Portsmouth); plus Billy Watson (reused).
- Grounds: no capacities or rents for Plainmoor or Brunton Park in the 1920s; Wembley 1923 already staged.
- League AGM dates and vote counts (1927, 1928, 1929), the Charity Shields (Cardiff beat Corinthians in 1927, Everton beat Blackburn in 1928, per the English-football pages), the first numbered shirts (25 Aug 1928, not on the pages read), Dean's Everton squad and the 1927-28 Everton title-clinching date.

## Next batch ideas
1. England 1929-30 to 1931-32: Arsenal's first title (1930-31), the 1930 Cup (Chapman), Sheffield Wednesday back-to-back, Newcastle 1932 "over the line" final, Dean's later years; with the Wembley Wizards 1928 (Scotland 5-1 England) as an international event.
2. Squads for the 1926-29 champions (Newcastle 1927, Everton 1928, Wednesday 1929, Middlesbrough 1927 and 1929, Manchester City 1928) from other sources (club heritage sites, englandfootballonline, Wikidata per club).
3. Births and nationalities for the 16 placeholders and the Welsh/Scottish/Irish men on the Cardiff, Arsenal and Portsmouth lists (Wikipedia player pages, Welsh Football Data Archive).

## Fold (R-111, 2026-12-02)
- `incoming/R-111/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 84 new, 0 identical, 1 differing, 0 squads unioned
- `places.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `stan-davies-1898` differs from the top-level record (top-level kept, sources/notes merged)
