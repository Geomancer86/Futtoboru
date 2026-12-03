# R-380: births for the R-377 placeholder men, and the four skipped squads

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, country, confidence rows), `proposed/dedupe.json`.

## Method (as R-349)
1. Club 2025-26 season page on en.wikipedia (title from `list=prefixsearch`, wikitext via `action=raw`): a small model listed `Display => link target` of the squad and appearances rows (every name unverified). Fenerbahce: tail of the page (offset 100000) read for four men.
2. The link targets were looked up on query.wikidata.org by their English Wikipedia sitelink (`schema:name`, batches under 2000 characters): P569 kept at day precision only (a lower-precision value beside one day-precision value was ignored: Scipioni, Relvas, Sotiček, Gyamfi), P1532 country when single, else a single P27; two values (or "United Kingdom"/none) = no country row. A row is written only when the placeholder's name equals the link target without its parenthesis; two different day-precision births = placeholder (Leroy, Bénie Traoré, Bwomono, Sokler, Güvenç, Byskov, Ocheretko, Elmaz).
3. Birth year outside age 15..41 in 2025 rejected (none). Era-split check against pre-1950 squad rows: none of the ids appears there.
4. Dedupe: the same first+last name and the same full birth date as an already dated staged man (13 pairs, e.g. Daiki Hashioka, Mathias Jorgensen, Zaniolo).

## Counts
289 placeholder men get a birth (744 rows: born, country where it differs from the club nation, confidence -> unverified); 13 dedupe rows (certain).
Clubs: Olympiacos, PAOK, AEK, Panathinaikos, Salzburg, Rapid, Basel, Copenhagen, Midtjylland, Shakhtar, Dynamo Kyiv, Slavia, Aberdeen, Galatasaray, Fenerbahce.

## Gaps
- Men with no link in the table, a different link name (Hatzidiakos/Chatzidiakos, Kyriakopoulos/Giorgos, Victor Bak/Victor Bak Jensen, Marlon Santos, Isaque, Pedro Henrique, Robert, Cvetkovic), or no Wikidata item/birth stay placeholders.
- Aberdeen/Galatasaray/Fenerbahce: only the misses were queried (R-377 part 1 already set the others).
- Country rows `rwanda` and `liberia` are new country slugs in people.json.

## Squads not added (dead sources)
- Trabzonspor: tr.wikipedia prefixsearch "2025-26 Trabzonspor sezonu" returns only "2005-06 Trabzonspor sezonu"; the club article prints no squad.
- Sturm Graz, Young Boys: de.wikipedia has no "Saison 2025/26" page (prefixsearch empty); the club articles print the squad of Sep/Oct 2026 ("Saison 2026/27", "Stand: 8. September 2026"), which is another season, not copied.
- Sparta Prague: cs.wikipedia season pages end at "AC Sparta Praha 2022/2023"; the club article's squad is dated Sep 2026, not copied.

## Next
1. Wikidata births for the Aberdeen/Galatasaray/Fenerbahce/Celtic/Rangers men that R-377 part 2 did not reach, and for the 2024-25 pages of the same clubs.
2. Trabzonspor/Sturm/YB/Sparta: look for a 2025-26 squad on a source that prints the season (club site is not a source we fetched).

## Fold (R-380, 2026-12-03)
- `incoming/R-380/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 744 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
