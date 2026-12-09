# R-80 research: English grounds 1895-1914 (lane, 2026-12-01)

Validated with `python tools/data/staging.py validate --incoming R-80`: 0 errors, 0 new warnings. Model: Sonnet. English Wikipedia pages only (read through the fetch tool's summarising model, so numbers are as it printed them); no bot check or refusal met. No Inglis or club heritage sites reached.

## Counts
- `grounds.json` 15 new: villa-park, roker-park, owlerton-hillsborough, the-hawthorns, st-andrews-birmingham, stamford-bridge, old-trafford, highbury, ayresome-park, elland-road, burnden-park, city-ground-nottingham, meadow-lane-1910, boleyn-ground-upton-park, the-den-1910. Coordinates in notes. Capacity only where the page gives an opening-period figure (Villa Park 40,000, Hawthorns 35,500, St Andrew's 75,000 page estimate, Old Trafford 80,000, Roker Park 50,000 by 1913).
- `clubs.json` 2 new minimal clubs: chelsea (1905), leeds-city (1904).
- `proposed/staging_corrections.json` 16 rows: notes on goodison-park, hyde-road, molineux (+ ownedByClub false), white-hart-lane, baseball-ground-derby; club notes linking sunderland, sheffield-united, middlesbrough, ardwick, newton-heath, liverpool, royal-arsenal, millwall-athletic, west-ham-united, tottenham-hotspur to their grounds and years.
- `proposed/core_corrections.json` 18 rows: notes for core anfield, ewood-park, bramall-lane, deepdale, meadow-lane-1886; ewood-park ownedByClub false -> true (freehold bought 1893); ground-link rows for core clubs (everton, aston-villa, west-bromwich-albion, small-heath, sheffield-wednesday, bolton, forest, notts-county, derby, wolves, preston, blackburn).

## Squad ground changes for the PM (the correction tool cannot target squad rows)
Set `ground` in `seasons/<s>/squads.json`:
- aston-villa 1900-01, 1901-02, 1902-03: None -> `villa-park` (1896-97 wellington-road is right; the move was for 1897-98, no staged squad for 1897-1900).
- liverpool 1901-02, 1902-03: None -> `anfield`.
- ardwick 1901-02, 1902-03: None -> `hyde-road`.
- small-heath 1901-02, 1902-03: None -> `muntz-street` (St Andrew's only from 1906-07).
- sheffield-united 1891-92, 1897-98, 1901-02, 1902-03: None -> `bramall-lane` (1891-92: the club played at Bramall Lane from 1889).
- derby-county 1902-03: None -> `baseball-ground-derby`.
- sunderland 1895-96: None -> `newcastle-road` (Roker Park from 1898-99; no staged squad after 1895-96).
- 1892-93 squads with None: preston-north-end `deepdale`, bolton-wanderers `pikes-lane`, nottingham-forest `town-ground-nottingham`, sheffield-wednesday `olive-grove`, derby-county `racecourse-ground`, burnley `turf-moor`, blackburn-rovers `ewood-park`, notts-county `trent-bridge`, west-bromwich-albion `stoney-lane` (from the 1891-92 grounds; not re-sourced here).
- BUG candidate: everton 1896-97 has `anfield`; Everton were at `goodison-park` from 1892 (and liverpool 1896-97 is at anfield). Fix to `goodison-park`.
- No staged squad exists yet for the new grounds' seasons (Hawthorns 1900-01 onward, Roker 1898-99 onward, Hillsborough 1899-1900 onward, Old Trafford 1910-11, Highbury 1913-14): set the ground when those squads are added.

## Findings worth reviewing
- Villa Park rent 300 pounds a year (Flower & Sons) until the 1911 freehold (8,250 pounds); Hillsborough bought for 5,000 pounds; Hawthorns leased from Sandwell Park Colliery, freehold 1913; Elland Road rent 75 pounds (Leeds City, 1904); Burnden Park leased at 130 pounds a year; Highbury 21-year lease "for 20,000 pounds" (page's wording).
- hyde-road capacity 40,000 is right for 1904 onward (two-thousand-pound improvements), wrong for 1888-92 (R-07 flag): consider a capacity-by-season pass.
- Pre-1914 records found: Hillsborough 43,000 on 4 Feb 1914 (cup replay, wall collapse; opponent not named); Hawthorns 48,057 v Aston Villa 4 Oct 1913 (the page's list dates it 1901, uncertain); Hyde Road 41,709 v Sunderland 1913; Elland Road over 22,500 v Bradford City, 30 December (year uncertain). Others: no record on the page.

## Gaps
- Not fetched or without data: Wikipedia has no page "The Den (1910)"; the Den page gives no opening day, first match or capacity. Highbury's page URL is Arsenal_Stadium. Boleyn Ground page gives no first match or rent.
- Pre-1914 record crowds for Villa Park, Anfield, Goodison, Old Trafford (58,000 for the 1911 cup final replay is the largest mentioned), Roker, Stamford Bridge, St Andrew's, Ayresome Park, Burnden Park, City Ground, Molineux, Upton Park are not on the pages. The Wikipedia Anfield page gives no brewery link or Houlding rent.
- Ewood Park's 70,886 (1913) and Villa Park's 104,000 (1911) are implausible and were not staged.
- Rent was found for few grounds; Inglis' League Football and the Men Who Made It is the missing source.

## Next
1. R-80b: club heritage sites and Wayback/Google Books extracts for rents, capacities and record crowds 1895-1914 (Villa, Sunderland, Wednesday, Arsenal, Spurs).
2. Squad ground pass: apply the list above and add `ground` when 1897-1914 squads are researched; Spanish text for chelsea and leeds-city.
3. Grounds 4: Cathkin/Celtic 1895-1914 developments, Hampden/Ibrox disasters (Ibrox 1902), Second Division grounds (Craven Cottage, Valley Parade, Filbert Street, Fratton Park, The Dell) for capacities and records.

## Fold (R-80, 2026-12-01)
- `incoming/R-80/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
