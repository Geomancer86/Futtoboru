# R-718 research: G1 towns and capacity for the 1892-93 / 1893-94 pilot

Branch `ws/R-R-718`, 2026-12-04. Fetch tool only.

## How pack_gate measures
- Towns: `town_present(club, name, places)` over staged + core `places.json`: a place whose `id` equals the club id, or the club id starts with `<place id>-`, or the club name starts with `<place name> `. Clubs carry no `town` field, so the match is by id/name only.
- Capacity: the club's squad `ground` id has a numeric `capacity` in `grounds.json` (core + staged), or a numeric `capacity` row for that ground and season in `proposed/ground_history_R-703.json`.

## Failing clubs (script)
Towns, 1892-93: everton, stoke, notts-county, ardwick, burton-swifts. 1893-94 adds newcastle-united, royal-arsenal.
Capacity, 1892-93: everton (goodison-park), nottingham-forest, wolverhampton-wanderers, burton-swifts, northwich-victoria, lincoln-city, burslem-port-vale. 1893-94 adds newcastle-united, royal-arsenal, rotherham-town.

## Added
- Places `everton` (district) and `ardwick` (district), area and coordinates as printed on their Wikipedia pages.

## Not fixable without a duplicate place or a gate change
- stoke, notts-county, burton-swifts, newcastle-united, royal-arsenal: the town exists (`stoke-upon-trent`, `nottingham`, `burton-upon-trent`, `newcastle-upon-tyne`, `plumstead`) but the id/name matcher cannot link it (place id is not the club id nor a `-` prefix of it). No duplicate place added. Fix belongs in the gate (a `club.town` field or alias); the club schema lacks it, so no field was invented.

## Capacity: nothing dated found
- Goodison Park (bluecorrespondent, June 1893): only a 6,000 crowd at a sports day.
- Molineux (Wikipedia): 4,000 crowd 7 Sep 1889; no capacity.
- St James' Park (Wikipedia): first capacity 30,000 from 1899, after the seasons.
- Peel Croft: record crowd 5,500 on 10 Dec 1892; a crowd, not a capacity.
- Town Ground Nottingham: a covered 1,000-capacity stand (1890) is one stand, not the ground.
- Athletic Ground Cobridge: a 1,000-capacity grandstand, undated. Clifton Grove: no figure. Manor Ground: 33,000 undated infobox (note only).
- Drill Field, John O'Gaunt's: earlier lanes (R-23, R-07) found only a modern figure or none.
No capacity row written.

## Fold (R-718, 2026-12-04)
- `incoming/R-718/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `places.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
