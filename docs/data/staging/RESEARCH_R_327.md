# R-327: national cup finals still missing 1998-2025 (lane, 2026-12-03)

Fetch tool only (sv/de/en Wikipedia; no bot check or refusal met); text on fetched pages treated as data. Pages were read through the fetch tool's small summariser, so every figure is `unverified`. 39 `press` news-only events in `era/events.json`, effects empty. No people, clubs or squads added. The list of unreached finals was built from the gap sections of RESEARCH_R_256/266/290/300/303/308/323 and checked against `era/events.json` by country and date (only absent finals were staged).

## Counts
- Sweden (sv.wikipedia season pages "Svenska cupen i fotboll YYYY/YYYY" or "YYYY" for 2002-2011; the main page for dates/venues/attendances of the two-legged finals): 1998-99, 1999-2000 (two legs, deciding date), 2000-01 (with both XIs and coaches), 2002 to 2017-18 (all), 2023-24, 2024-25, 2025-26 = 22 events.
- Hungary 2022-23, 2023-24, 2024-25 (dedicated "YYYY Magyar Kupa final" pages, XIs) = 3.
- Turkey 2022-23, 2023-24, 2024-25 (dedicated final pages; XIs) = 3. Russia 2022-23 (XIs), 2023-24 and 2024-25 (no XIs: page does not tie them to clubs) = 3. Greece 2023-24 (XIs) = 1. Switzerland 2023-24, 2024-25 (season pages) = 2. Norway 2013 (XIs), 2024 (XIs, shoot-out), 2025 (XIs) = 3. Taca de Portugal 2012-13 (XIs) = 1. Austrian Cup 2007-08 (two legs; de.wikipedia) = 1.

## Defects left as printed
- Sweden: 2011 final date 5 Oct (main page) vs 5 Nov 2011 (season page; the season page is used); 2007 attendance 6,877 vs 3,877; 2014-15 attendance 16,761 vs 16,671; 2000-01 penalties 9-8 (main page) vs "10-9" (season page); 1999-2000 leg scores printed inconsistently (none staged); 2012-13 introduction's "4-2 aggregate" conflicts with the match section.
- Scorers' clubs are not printed on most Swedish pages; the notes say so and where the score implies the club.
- Turkey 2022-23, Hungary 2022-23 and 2023-24, Russia 2022-23, Greece 2023-24, Portugal 2012-13: the pages' XI headings are misplaced; clubs were tied by managers, scorers or the man of the match (stated in each note). Hungary 2022-23 bookings list Nemeth (a Zalaegerszeg player) under Budafok as printed.
- Not staged for lack of a tie: Russia 2023-24 and 2024-25 XIs and shoot-out takers; Swiss 2023-24 shoot-out takers (repeated names).

## Gaps
- Sweden 1997-98 final (Orgryte 1-1 Helsingborg, replay 1-1, Helsingborg 3-0 on penalties): no date printed on either sv page, nothing staged.
- Ukrainian Cup 2022-23 was not played (the page says so): no event.
- Svenska Cupen XIs, scorers of 1998-2005 and several others are not printed on the sv pages (dedicated final articles are red links).
- Wales 2020 and 2021 cups and other countries' pre-2006 finals were not in this batch's list.

## Next
1. R-327b: clubs for the Swedish, Turkish, Russian and Hungarian finalists of these events after an alias check.
2. 2025-26 national cup finals (played May 2026) for the countries staged up to 2024-25.

## Fold (R-327, 2026-12-03)
- `incoming/R-327/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
