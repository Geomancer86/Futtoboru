# R-724: start squads 1925-26 and 1919-20 from club and statistics sites (D61 Q-5)

Branch ws/R-R-724. Count: `pack_ready.season_report` (sourced, non-placeholder) on a folded scratch copy.

Sites live: townenders.com (Swindon Town archive: season squad page + one profile per man with full name, birth date); statscrew.com worldfootball rosters (printed rosters with birth dates; only some club-seasons filled); national-football-teams.com club/season pages (1-4 men per club-season). Dead or empty: rotherhamweb.co.uk (403), nottscountyhistory.co.uk, norwichcityhistory.co.uk, stanleyarchive.co.uk (no host), swindon-town-fc.co.uk (moved to townenders), prideofnottingham (403), statscrew rosters for South Shields/Clapton/Notts 1920 (empty); no club history site found for Barrow, Watford, Halifax, Ashington, Durham, Norwich, Rotherham.

Before -> after (11 needed): Swindon 6 -> 15, Notts 1925-26 8 -> 13, Clapton Orient 9 -> 11, Derby 1919-20 10 -> 11, Sheffield Wednesday 1919-20 10 -> 11, Notts 1919-20 7 -> 10, South Shields 6 -> 7, New Brighton 8 -> 9, Southport 8 -> 10, Aberdare 7 -> 8. Clubs under 11: 1925-26 16 -> 13, 1919-20 3 -> 1.

Method (a): staged placeholder of the exact printed name at that club gets the printed birth (21 men, 42 correction rows). (b) 4 new men (Swindon: Alexander Wall, James Clark, Charles Petrie, Cyril Henry Daniel, TownEnders full names). Reused staged men with a printed birth: `danny-shea-1887` at Clapton (NFT prints Danny Shea 6 Nov 1887; same club 1924-25, same birth staged), `frank-jefferis-southport-central-1884` (NFT Jefferis, Frank 3 Jul 1884, Southport 1925/26).

Not written: Swindon Ted Nash (page prints Teddy only); Notts Len Barry (sites print Leonard only); Clapton Jack Townrow (site prints John); Watford Bert Smith (NFT 1896-01-04 vs staged 1890-01-04: conflict); BPA Billy Matthews (NFT 14 Apr 1897 vs staged Liverpool man 16 Apr 1897); New Brighton Jimmy Dunne (staged `jimmy-dunne-1905` has year only, not tied); Notts Arthur Davis (no birth printed).
Note: `george-streets-1865` birth comes from the StatsCrew 1925-26 roster (same exact name, same club, one staged Streets, Notts 1919-20). `jimmy-bagshaw-1865` (Notts) and `james-bagshaw-1885` (Derby) are likely one man, not merged.

## Fold (R-724, 2026-12-04)
- `incoming/R-724/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 26 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 0 new, 0 identical, 0 differing, 3 squads unioned
- No conflicts.
