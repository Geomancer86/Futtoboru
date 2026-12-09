# R-23 grounds 2 (Scottish, Irish, Alliance)

Sources: Wikipedia pages only (fetched 2026-12-01 with the normal fetch tool). No Inglis, no Scottish football history sites reached.
Files: `grounds.json` (8 new: hampden-park-1884, celtic-park-1892, love-street, the-oval-belfast, sincil-bank, new-logie-green, westbourne-belfast, gresty-road-1897),
`proposed/staging_corrections.json` (26 rows on 17 staged grounds: opened/ownedByClub/annualRent + notes), `proposed/core_corrections.json` (6 rows: recreation-ground opened 1881 -> 1885; notes for alexandra-recreation-ground, chuckery-ground, hawthorne-road, abbey-park).

## Findings worth reviewing
- Celtic first ground rent 50 -> 450 pounds (forced the 1892 move); staged as annualRent 50. New Celtic Park capacity about 40,000 (period figure), landlord unnamed until the 1897 purchase.
- St Mirren left Westmarch after a landlord's 100% rent rise; Love Street bought for 3,900 pounds (date not given).
- Peel Croft bought by Swifts 1890 (ownedByClub true); Drill Field leased (club bought 1914 for 1,000); Feethams owned by the cricket club.
- Core `recreation-ground` (Long Eaton) opened 1885, not 1881.

## Gaps
- Capacities/rents for the 1888-93 period are almost never on Wikipedia; modern infobox capacities were deliberately not staged.
- Dead pages (404): Grosvenor_Park_(Belfast), Solitude_(stadium), Glentoran_F.C._(1882), Wellington_Road_(stadium), Ironopolis_F.C. Pages without ground facts: Long Eaton United, Northolme (wrong page), Linfield (no capacity/rent), Chuckery, Bootle (no Hobson Street).
- Not reached: Hobson Street detail, Ulsterville/Meadow capacities, most R-08 non-League grounds, the older Logie Green, Ormeau Park.

## Next
1. R-23b: club heritage sites (Rangers/Celtic/Hearts/St Mirren histories, Linfield/Glentoran heritage, Scottish Football Historical Archive) for rents and capacities.
2. Wayback/Google Books extracts citing Inglis' League Football and the Men Who Made It for 1888-93 capacities.

## Fold (R-23, 2026-12-01)
- `incoming/R-23/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `grounds.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 5 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 21 new, 0 identical, 5 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/core_corrections.json: `('ground', 'abbey-park', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('ground', 'celtic-park-1888', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('ground', 'ibrox-park-1887', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('ground', 'tynecastle-park', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('ground', 'peel-croft', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('ground', 'john-o-gaunts', 'notes')` differs from the top-level record (top-level kept, sources/notes merged)

# R-23 grounds 2 (Scottish, Irish, Alliance)

Sources: Wikipedia pages only (fetched 2026-12-01 with the normal fetch tool). No Inglis, no Scottish football history sites reached.
Files: `grounds.json` (8 new: hampden-park-1884, celtic-park-1892, love-street, the-oval-belfast, sincil-bank, new-logie-green, westbourne-belfast, gresty-road-1897),
`proposed/staging_corrections.json` (26 rows on 17 staged grounds: opened/ownedByClub/annualRent + notes), `proposed/core_corrections.json` (6 rows: recreation-ground opened 1881 -> 1885; notes for alexandra-recreation-ground, chuckery-ground, hawthorne-road, abbey-park).

## Findings worth reviewing
- Celtic first ground rent 50 -> 450 pounds (forced the 1892 move); staged as annualRent 50. New Celtic Park capacity about 40,000 (period figure), landlord unnamed until the 1897 purchase.
- St Mirren left Westmarch after a landlord's 100% rent rise; Love Street bought for 3,900 pounds (date not given).
- Peel Croft bought by Swifts 1890 (ownedByClub true); Drill Field leased (club bought 1914 for 1,000); Feethams owned by the cricket club.
- Core `recreation-ground` (Long Eaton) opened 1885, not 1881.

## Gaps
- Capacities/rents for the 1888-93 period are almost never on Wikipedia; modern infobox capacities were deliberately not staged.
- Dead pages (404): Grosvenor_Park_(Belfast), Solitude_(stadium), Glentoran_F.C._(1882), Wellington_Road_(stadium), Ironopolis_F.C. Pages without ground facts: Long Eaton United, Northolme (wrong page), Linfield (no capacity/rent), Chuckery, Bootle (no Hobson Street).
- Not reached: Hobson Street detail, Ulsterville/Meadow capacities, most R-08 non-League grounds, the older Logie Green, Ormeau Park.

## Next
1. R-23b: club heritage sites (Rangers/Celtic/Hearts/St Mirren histories, Linfield/Glentoran heritage, Scottish Football Historical Archive) for rents and capacities.
2. Wayback/Google Books extracts citing Inglis' League Football and the Men Who Made It for 1888-93 capacities.

## Fold (R-23, 2026-12-01)
- `incoming/R-23/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `grounds.json`: 0 new, 8 identical, 0 differing, 0 squads unioned
- `proposed/core_corrections.json`: 1 new, 5 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 21 identical, 0 differing, 0 squads unioned
- No conflicts.
