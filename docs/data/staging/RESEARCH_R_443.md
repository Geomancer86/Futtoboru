# R-443 research: Scottish League squads 1890-91 to 1892-93 (lane, 2026-12-03)

## Result (staged men per club-season, before -> after)
Counts are staged squad lengths (every listed man has a printed source; 1865 placeholders included).
- abercorn 1890-91 11 -> 12, 1891-92 11 -> 12, 1892-93 13 -> 14 (Bob Barr, Abercorn 1889-94, own Wikipedia article)
- dumbarton 1890-91 18 -> 19, 1891-92 17 -> 18 (Duncan Stewart, Dumbarton 1887-92, Wikipedia infobox)
- rangers 1891-92 19 -> 20 (Sandy Tait, 1891-92 loan, 6 apps, Wikipedia)
- celtic 1891-92 18 -> 19, 1892-93 18 -> 19 (Michael Dunbar, Celtic 1888-93, Wikipedia)
8 placements, 4 men, all reused ids, no new people. `proposed/staging_corrections.json`: bob-barr-1865 country england -> scotland (born Kilmarnock), `applied: false`.

## Saturation (why so little)
- Every Wikipedia season page that prints names (Rangers 1890-91, 1891-92, 1892-93; Dumbarton 1890-91 play-off XI) is already staged by earlier lanes; Celtic and Hearts 1892-93 pages and the 1890-91 League page print no squads.
- londonhearts.com team pages for Cowlairs, Renton, Clyde: every match 1890-93 is already cited by a staged squad (checked by script). Cowlairs 1890-91 has only 3 Hearts matches (2 League + friendly 27 Dec 1890, all cited).
- Wikidata P54 sweep (full `p:P54/ps:P54` statements, dated spans only) for 14 clubs, name-checked against the squads: nearly every man is already staged under a variant first name (Jake/John Madden, Matt/Matthew McQueen, Jimmy/James Adams, Mick/Thomas McKeown).

## Not added (checked, judged unsafe)
- Robert Glen (Renton, Wikidata 1890-93, b. 1875, would be 15-17); Neil Kerr (Wikidata Dumbarton 1890- v Rangers 1890-91 page: conflict).
- James McBride: Renton 1890- but he went to Liverpool in 1892 (staged note), so no Renton 1892-93 row.
- Bob Blyth, Rangers 1892-93: Wikipedia gives only "1891 to 1894", infobox jumbled. Daniel Bruce (staged b. 1868 v Wikidata 1870); Bob Ferrier (Dumbarton; two staged ids with different births); Robert Buchanan (Abercorn; two staged men born 1866 and 1867); Tom McInnes (Clyde 1891-92; two staged ids).
- tom-dunbar-1865 sits in the Celtic 1892-93 squad in staging; he is the Rangers full-back of the 1891-92 table, so that placement is probably wrong (needs a check, not changed here).
- No season pages exist for Cowlairs, Renton, Clyde, St Mirren, Leith, St Bernard's; their club articles name no 1890-93 players.

## Gaps (thinnest sourced squads)
1890-91 Cowlairs 10, St Mirren 12, Abercorn 12, Celtic 13; 1891-92 St Mirren 10, Abercorn 12, Vale of Leven 11; 1892-93 Renton 11, St Mirren 11, Clyde 12, Rangers 13. No Renton, Clyde or St Bernard's 1890-91 rows.

## Next
1. St Mirren: stmirrenprogrammes.co.uk (linked from Wikipedia); Abercorn: fchd.info/ABERCORN.HTM and the cairterscorner.com club history (cited by Wikipedia, not fetched).
2. Wikipedia "Category: X F.C. players" article by article for Cowlairs, Vale of Leven, Cambuslang, Abercorn (63 players, no years on the club page).
3. Historical Kits Renton/Cowlairs pages and valeofleven.org.uk Tontine Park.

## Fold (R-443, 2026-12-03)
- `incoming/R-443/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `abercorn` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `abercorn` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `abercorn` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
