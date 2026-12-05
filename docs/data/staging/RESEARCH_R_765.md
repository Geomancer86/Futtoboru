# R-765: 1898-99 short clubs (D67, England 1890s pack)

Branch ws/R-R-765. Short by `pack_ready.season_report('1898-99')['below11']`: glossop-north-end 9, walsall 6, grimsby-town 10, barnsley 7, luton-town 10, loughborough 6, darwen 8 (all men sourced).

Method: en.wikipedia API CirrusSearch regex over infobox rows (`clubs = [[Club` with `years` starting 1895-98, and a second pattern for rows starting 1890s ending 1899+), `rvsection=0` of every hit, category pages (Loughborough, Darwen 1870), seasons lists (top scorer cells), the Leicester Fosse 1898-99 season history PDF (leicestershirefootballarchive.com). A row counts only when its range covers 1898-99 (a range ending in 1898 covers 1897-98 only; a range starting 1899 does not).

Before -> after (folded scratch copy, same rule as pack_ready):
- grimsby-town 10 -> 11
- glossop-north-end 9 -> 11
- walsall 6 -> 8 (3 short)
- loughborough 6 -> 8 (3 short)
- darwen 8 -> 8 (3 short)
- barnsley 7 -> 7 (4 short)
- luton-town 10 -> 10 (1 short)

Reused staged men (only staged man of the exact name, page ties club and years): billy-tennant-1865 (Walsall 1898-1901), ted-peers-nottingham-forest-1865 (Walsall 1896-1899; page prints two births, none written), bob-donaldson-1868 (Glossop 1898-99, birth equal), bill-keech-1872 (Loughborough loan 1899, birth equal), albert-mumford-1865 (core; Fosse history prints him as Loughborough keeper, signed from Sheffield Wednesday 1896).
New men (2, unverified): Thomas Cherry (b. 1873, Grimsby 1898-1899), Willie Mercer (b. 8 Nov 1874; Glossop row `1898`, Glossop's first League season; possible later merge with william-mercer-1865, same birth, not merged on name).
No correction rows.

Checked, not added: Charles Izon (Walsall 1897-???? end unknown), Will Devey (Walsall `1898`, 0 apps), Albert Wilkes / Charles Bunyan / Charlie Aston (Walsall to 1898), Jack Dewhurst (Darwen row `1898`, 8 apps; Darwen was in the League 1891-99, so the season is not fixed), Kemplay-era Luton men (Stewart 1895-98 and 1899-1900), Arthur Fairclough (Barnsley 1898-1901 as manager), Dick Pegg (Fosse history prints surname Pegg only; his page prints no years), Loughborough surnames only in the Fosse history (Mee, Bosworth, Roulston, Tuthill, Nicholl, Ball, Ward, Davis, Parker, Beardsley), Watty Allan (staged).
Loughborough, Darwen, Barnsley, Luton: the infobox searches (both patterns) return only men already staged or not covering 1898-99; no Wikipedia 1898-99 season article exists for these clubs.

Sites live: en.wikipedia.org API and pages; footballfacts.co.uk (Barnsley and Darwen top scorer cells only; Loughborough 404; Walsall no 1898-99 names); leicestershirefootballarchive.com PDF (Fosse season, surnames for Loughborough); statcity.co.uk (Manchester City line-up only, no opposition); statscrew.com Walsall 1898 roster (empty). Dead list not used.

## Fold (R-765, 2026-12-04)
- `incoming/R-765/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1898-99/squads.json: `walsall` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `glossop-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `loughborough` differs from the top-level record (top-level kept, sources/notes merged)
