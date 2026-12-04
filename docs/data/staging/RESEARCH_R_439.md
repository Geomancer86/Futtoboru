# R-439 (PACK A): club records for the 92 FA Cup 1893-97 slugs of R-435

Branch `ws/R-R-439`. Sources: English Wikipedia club pages read through the fetch tool (page summaries, so facts are unverified; "not printed" items left out); no other site. Pages read: Coalville Town, Gresley, Stafford Rangers, Oxford City, Sittingbourne, Slough Town, Weymouth, Enfield, Leytonstone, Dover, Faversham Town, Civil Service, Staple Hill, Sheepbridge Works, Redditch United, Hebburn Argyle, Hunslet (association football), Stapleford Town, Hucknall Town, Wath Athletic, Eastbourne (disambiguation), Jarrow, Parkgate. 404: Port Sunlight, Swadlincote Town, Hexham, Bulwell United, Newstead Byron, Peterborough F.C.

## Result
- 92 slugs: 83 new records (id = slug; 14 with a page that states a founding year, 69 placeholders: name as printed, town only where the name states it, FA Cup pages as source) + 9 links to existing records.
- Links (CSV ids replaced, 38 id cells in facup_1893-94..1896-97, checked in code: only home_id/away_id changed, same row count): 1st-coldstream-guards -> first-coldstream-guards, 1st-scots-guards -> first-scots-guards, bacup -> bacup-borough (Irwell Springs renamed Bacup 1892), moss-bay-exchange -> mossbay-exchange, singers-coventry -> coventry-city (founded as Singers FC 1883), thames-ironworks -> west-ham-united (founded 1895 as Thames Ironworks), bristol-south-end -> bristol-city (founded 1894 as Bristol South End), eastville-rovers -> bristol-rovers (Eastville Rovers 1884-), royal-engineers-training-battalion -> retb-chatham (same full name).
- Pairs decided: `west-herts` = `watford-rovers` (renamed West Herts 1893, per the staged Watford F.C. page; kept as an id because of table/cup references, note added by correction row). `chesterfield-fc` is NOT a duplicate of `chesterfield-town` (R-329: 1919 club; the 1893-97 "Chesterfield" ties already use chesterfield-town); note added by correction row, R-435's "probably the same" withdrawn.

## Left open (placeholders, no link)
royal-ordnance vs royal-ordnance-factories (Woolwich; names differ, no page says one club), rendal vs rendel, notts-wanderers vs mellors, enfield (Enfield Spartans until 1900), jarrow (1894 original club), coalville-town (1926 club vs 1878 hatnote), dover (many incarnations), peterborough, leeds, st-lukes, wellington-afc, kimberley (not the Argentine record).

## Next
1. Second sources (FCHD, local histories) for the 69 placeholders, starting with the multi-tie clubs (Weymouth, Coalville Town, Royal Ordnance, Wath, Hebburn, Kimberley, Newstead Byron, Sheepbridge, Redditch).
2. West Herts: CSV rows keep `west-herts`; a later promotion pass can rename them to `watford-rovers`.

## Fold (R-439, 2026-12-03)
- `incoming/R-439/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 83 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
