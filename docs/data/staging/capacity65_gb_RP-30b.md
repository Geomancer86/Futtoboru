# RP-30b: 1965 ground capacities, ENG + SCO, non-Wikipedia sources
CSV: `capacity65_gb_RP-30b.csv` (ground_id, club, year, capacity, record_to_1965, confidence, url, note).

## Scope
51 League-club grounds in `season-1965-66/grounds.json` whose 1965 capacity is still the START65-05 generated
placeholder (the pack's nl65-* and other non-League filler grounds left out). Anfield skipped (ECON-ANCHOR65).
`record_to_1965` is the pack's own recordGate when dated 1965 or earlier (upper check).

## Result: 0 sourced, 6 low, 45 missing
No ground reached two agreeing 1960-1969 capacity reads. Only Dens Park has a figure with a year.
- dens-park: 40,000 (1963), low. The Dens Park Historical Trust is quoted via a search summary: the chairman
  complained of a 40,000 maximum home gate in the Milan semi-final programme. The page returned 403 to the fetch.
  It is a gate limit, one read.
- Hampden, Tannadice, Carrow Road, Rugby Park, Field Mill: no capacity; rows carry floors (biggest 1960s gate) or stand figures.

## Sources tried
- Rothmans Football Yearbook 1970-71 (archive.org `bwb_KV-622-990`) and 1971-72 (`rothmansfootball0000unse_g4f5`):
  both exist but are lending-library, so the full text returns "Item not available". This is the best lead:
  a lender with the book in hand could read the ground list.
- 1966 World Cup: no per-ground report was reachable. Secondary pages (worldcuppro) give Old Trafford 58,000, Villa Park
  52,000, Goodison 50,000, Hillsborough 43,000, Ayresome and Roker 40,000. None are in the placeholder list.
- Google Books API: quota exhausted (429), so no Inglis snippets.
- Geograph Glasgow article, Hampden official history, Scottish Football Museum, Kilmarnock FC history: no
  whole-ground 1960s capacity.
- englishfootballleaguetables.co.uk prints the largest home gate of each season: floors for every League ground,
  a useful bulk check, not a capacity.

## Gaps and next step
All 45 other grounds (Scottish ones: Airdrie, Albion Rovers, Alloa, Arbroath, Ayr, Berwick, Brechin, Cowdenbeath,
Dumbarton, East End Park, East Fife, East Stirling, Easter Road, Fir Park, Forfar, Morton, Hamilton, Ibrox, Celtic
Park, Love Street, Montrose, Partick, Queen of the South, Queens Park, Raith, Rugby Park, Shawfield, St Johnstone,
Stenhousemuir, Stirling Albion, Stranraer, Third Lanark; English: Bootham Crescent, Brisbane Road, Brunton Park,
Colchester, Oxford, Peterborough, Plainmoor, Aldershot, Scunthorpe, Sealand Road, Southend, Victoria Ground, Workington)
stay generated. To close them: a human read of Rothmans 1970-71/1971-72 (borrow on archive.org) or the Playfair Annual
1965-66, or a Google Books pass when the quota resets.
