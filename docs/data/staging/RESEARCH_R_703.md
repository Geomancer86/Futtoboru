# R-703: grounds by date, 1892-93 and 1893-94 League clubs (D61 Q-5, G2)

Method: staged `grounds.json` and core grounds read first (ids, aliases, dated notes); every ground's English Wikipedia article read through
the fetch tool (a small model summarised each page, so everything is `unverified`: spot-check before promotion), plus stevesfootballstats
match lists for North Road and Barley Bank. Evidence only as printed for that ground and year; an undated figure stays undated (kept in
`capacityNote`, never in `capacity`). No other source was reachable for free: only Wikipedia and stevesfootballstats were used.

## Output
- `proposed/ground_history_R-703.json`: 58 rows (34 grounds x the seasons they were a League home), the staging schema has no
  capacity-by-season or works field, so this is a sidecar. Row shape:
  `{id "<ground>-<season>", ground, season, capacity (int or null: only a figure printed with a year on or before the season),
  capacityNote, works [{date, what, cost}], recordGate [{crowd, date, opponent, event, scope}], opened, tenancy, source [urls],
  confidence, notes, newGround?}`. `works` and `recordGate` hold only entries dated up to the end of that season; a year-only date equal to the
  season's end year (month unprinted) and undated works go into `notes`.
- `proposed/staging_corrections.json`: 1 row (`athletic-ground-cobridge.opened` None -> 1886, `old` copied by script).
- `grounds.json`: 1 new ground, `west-bromwich-road-walsall` (Walsall 1893-96, capacity just over 4,500); no duplicate (only `fellows-park-walsall` and core `chuckery-ground` exist).

## Filled (all 34 grounds have opened/tenancy where printed)
- Capacity with a year: North Road 15,000 (1891), Hyde Road 'less than 5,000' (1887, note only), Muntz Street about 10,000 (c.1877, note),
  Paradise Ground 14,000 (infobox, 1893-94), West Bromwich Road 4,500 (1893). Everything else: no dated capacity exists on the pages.
- Works (year, cost where printed): Goodison Park stands GBP 1,640 (1892); Hyde Road Main Stand GBP 1,500 (1889) and GBP 600 improvements (1890);
  Ewood Park freehold GBP 2,500 (1893); Turf Moor stands 1885 and 1891; Muntz Street GBP 90 stand 1897 (after both seasons, in notes only);
  North Road two 1,000-seat stands 1891; Manor Ground main stand and banks (c.1893, no cost).
- Record gate to date: Wellington Road 26,849 (7 Jan 1888 v Preston); Newcastle Road 21,000 (1891 v Everton, day unprinted); Pike's Lane 14,000 League
  (28 Mar 1891) and 20,000 (24 Feb 1894 v Liverpool); Olive Grove 20,000 (14 Feb 1891 v WBA, 'probably a record'); Thorneyholme Road 10,000
  (2 Jan 1893 v Blackburn); North Road about 15,000 (4 Mar 1893 v Sunderland); Peel Croft 5,500 (10 Dec 1892); Hawthorne Road 20,000 (26 Dec 1889 v Everton);
  Barley Bank 14,000 (18 Mar 1882 v Blackburn); Rotherham Clifton Grove 3,000 League high (1893).

## Gaps
- No capacity by season exists on Wikipedia for any 1892-94 ground (Deepdale, Victoria Ground, Molineux, Trent Bridge, Ewood Park, Turf Moor,
  Olive Grove, Racecourse Ground, Peel Croft, Drill Field, John O'Gaunt's, Alexandra Recreation Ground, St James' Park, Manor Ground: none). Needs
  club histories or The Ultimate Directory (not free). Staged/core capacities for these are undated estimates.
- Records of gate not printed before 1895: Deepdale, Victoria Ground, Turf Moor, Ewood Park, Molineux, Trent Bridge, Muntz Street (record 1905), Abbey Park (1896),
  Drill Field, John O'Gaunt's, Alexandra Recreation Ground, St James' Park, Manor Ground, Paradise Ground.
- Not covered: Bank Street, Clayton (Newton Heath 1893-94; no staged ground) and the Invicta Ground; Bury (League from 1894, outside the pair).
- Evidence anomalies for the PM: (1) staged 1893-94 squad for Lincoln City names `sincil-bank`, but Wikipedia prints the move from John O'Gaunt's as 1895;
  (2) staged 1893-94 squads leave `ground: null` for Grimsby, Burton Swifts, Walsall (to `west-bromwich-road-walsall`), Crewe, Ardwick, Rotherham, Northwich;
  (3) staged `hyde-road` capacity 40,000 is the 1904 figure (note already says so); (4) Port Vale's season page gives 2,000 (1 Oct 1892) as the highest home gate but its
  match log 3,000 (25 Mar 1893); (5) the Trent Bridge infobox tenancy (1873-77, 1894-1910) conflicts with its text (from 1883); (6) Newton Heath record 15,000 v Sunderland
  4 Mar 1893 is 13,000 on stevesfootballstats; (7) Anfield: Liverpool's first League home match 9 Sep 1893 per Wikipedia (5,000 v Lincoln), the staged Paradise note says the
  2 Sep game was away.
- Core grounds (deepdale, wellington-road, pikes-lane, turf-moor, victoria-ground, stoney-lane, ewood-park, olive-grove, racecourse-ground, trent-bridge, thorneyholme-road, muntz-street,
  bramall-lane, abbey-park, hawthorne-road, alexandra-recreation-ground, chuckery-ground, anfield) cannot be corrected in staging; their dated figures live only in the sidecar.

## Fold (R-703, 2026-12-04)
- `incoming/R-703/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `grounds.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/ground_history_R-703.json`: 58 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
