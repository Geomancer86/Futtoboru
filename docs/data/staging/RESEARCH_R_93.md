# R-93 research: seasons 1911-12 and 1912-13 structure (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-93`: 0 errors (warnings only). Model: Sonnet. Sources: en.wikipedia.org through the fetch tool only (no curl, no bot check met, national-football-teams.com not used). No squad copied from another season. R-92 (1909-11) untouched.

## Counts
- era/events.json 12: Blackburn Rovers (1912) and Sunderland (1913) First Division champions, Derby County (1912) and Preston North End (1913) Second Division champions (full 20-club tables as printed), league-1912 and league-1913 promotion/relegation/re-election events, Lincoln City elected 1912, FA Cup final 1912 (0-0) and replay (Barnsley 1-0 West Brom, Bramall Lane) and final 1913 (Aston Villa 1-0 Sunderland, 121,919) with XIs and routes, Charity Shield 1912 (Blackburn 2-1 QPR) and 1913 (Professionals 7-2 Amateurs, both XIs).
- seasons/1911-12/squads.json 10 entries, seasons/1912-13/squads.json 9 entries, each with `ground` (all grounds already staged). people.json: 197 new 1865 placeholders; the rest reuse existing ids. clubs.json 0, grounds.json 0. No core corrections.

## Verified against sources
- Tables, champions, promotion/relegation: the 1911-12 and 1912-13 Football League pages. 1912: Preston and Bury down, Derby and Chelsea up (Derby champions on goal average 2.643 v 1.882, 54 points each). 1913: Notts County and Woolwich Arsenal down, Preston and Burnley up.
- 1912 election: Gainsborough Trinity (20th) failed re-election, nine votes to Lincoln City's 27 (Gainsborough Trinity page); Lincoln are 'New Club in League' on the 1912-13 page. Glossop and Leeds City, the other bottom clubs, stayed. 1913: Blackpool re-elected; no club failed and the page names no newly elected club.
- The 1911-12 League page's infobox lists Grimsby Town as 'New Team in League'; Grimsby's own page says they replaced Lincoln City after failing re-election in 1910 and winning the Midland League (the 1911 vote belongs to R-92's 1910-11).
- Swapped XI headings: 1912 Cup final (one XI per club printed for both matches; assigned by scorer Tufnell) and 1913 Cup final (Villa's XI under 'Sunderland'; assigned by scorer Barber and captains). 1912 Shield and 1913 Shield headings agree with the scorers. The 1912 Shield page gives no XIs; the 1913 pairing comes from the table order.
- Wikipedia's 1911-12 and 1912-13 Football League pages print no AGM dates or vote counts (month placeholders).

## Squad method (R-43 rule)
- Season-page squad tables: 1911-12 Birmingham (as `small-heath`), Liverpool, Manchester City (as `ardwick`), Stoke, QPR; 1912-13 the same five. Text-named only: Manchester United (as `newton-heath`) and Aston Villa both seasons (flagged not a squad). XI only: Barnsley and West Brom 1911-12 (Cup final), Sunderland 1912-13 (Cup final), Villa 1912-13 includes the Cup XI. Grounds for Oakwell, The Hawthorns, Roker Park and Old Trafford come from club records (the pages name none). Not copied between seasons; each note names its page.
- Reuse rule: an existing id was reused when it already stands in a squad of the same club or the same name is a single dated id (Buchan 1891, Cuggy 1889, Horace Bailey 1881...), else a new placeholder was made (different men of one name are common).

## Gaps
- No season page (404) for Blackburn, Everton, Newcastle, Bolton, Sheffield Wednesday, Sunderland, West Brom, Middlesbrough, Spurs, Sheffield United, Notts County, Oldham, Preston, Bury 1911-12 (and the equivalent 1912-13 clubs); the Bradford City, Chelsea, Derby and Arsenal pages have no player table (Chelsea names Whittingham and Woodward only, Arsenal names Randall only); Huddersfield Town pages have a table (Leeds Road, 24 and 21 men) but `huddersfield-town` and Leeds Road are not staged yet (R-92 is adding the club); Blackpool 1911-12 has surnames only. Second Division clubs Clapton Orient, Hull, Fulham, Grimsby, Leicester, Bristol City, Forest, Stockport, Glossop, Leeds City, Burnley, Wolves, Barnsley (except Cup XI), Lincoln, Bradford PA and First Division clubs above: no online squad.
- Derby 1912-13 page has only a season row (top scorer Harry Leonard, 15).
- Positions, births and nationalities of the new men (England default; several Scots/Irish at Liverpool carry their printed nationality).
- The 1912 Shield XIs and referee are not on Wikipedia.

## Unsure id pairs
- Same-name men where the reuse rule picked an existing id (check by dedupe): Sam Hardy (Liverpool `sam-hardy-1865-2`, also used for the Villa 1912-13 entry; two other Sam Hardy ids exist), Jimmy Harrop, Harold Halse (reused from Man Utd to Villa), Horace Bailey (-1881), Harold Hardman (-1882), George Utley (-1887), Bobby McNeal (-1891), Joe Dines (-1886), Harry Welfare (-1888), Edwin Hughes (-1885), Frank Cuggy (`francis-cuggy-1889`), Charlie Buchan (-1891).
- New ids next to same-name men at other clubs (possible same man): Jack Hall, Charlie Millington, Billy Lacey, Billy George (`william-george-1874` not used), Jack Kidd/John Kidd, Alex King, Enoch West, Alf Whyman/Alfred Whyman, Tommy Gracie/Thomas Gracie, George Travers, George Baddeley, Fred Buck, Fred Pentland, Charlie Thomson, Henry Martin/Harry Martin, James Richardson, Harry Low/Henry Low.

## Next batches
1. Squads for the table-less clubs from the "List of X players" pages and cup pages (Blackburn, Everton, Newcastle, Bolton, Wednesday, Sunderland, WBA, Middlesbrough, Spurs, Sheffield United, Notts County, Oldham, Preston, Bury, Derby, Burnley), 1911-13.
2. Births via Wikipedia categories (R-71 method) for the new men; Huddersfield 1911-13 squads once R-92 is folded.
3. Seasons 1913-14 and 1914-15 structure (Blackburn 1914, Everton 1915; Oldham Second Division 1914, Derby 1915; Villa/Sheffield United Cups; Charity Shield 1914; the war stop).

## Fold (R-93, 2026-12-02)
- `incoming/R-93/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 175 new, 0 identical, 22 differing, 0 squads unioned
- `seasons/1911-12/squads.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `willie-gildea-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `thomas-greer-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bill-hastings-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jack-mckay-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ephraim-longworth-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `donald-mckinlay-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `james-speakman-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `augustus-beeby-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `joe-dorsett-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-wynn-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jonathon-smith-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `len-wall-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `albert-lindon-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `horace-henshall-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `clem-stephenson-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `dickie-downs-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `bob-glendenning-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `wilfred-bartrop-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-tufnell-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `george-lillycrop-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `sam-blott-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `harry-ness-1865` differs from the top-level record (top-level kept, sources/notes merged)
