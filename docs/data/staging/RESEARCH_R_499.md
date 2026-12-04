# R-499 research: Scottish League squads 1893-94..1897-98 (lane, 2026-12-04)

## Result (staged men per club-season, before -> after)
| Club | 1893-94 | 1894-95 | 1895-96 | 1896-97 | 1897-98 |
|---|---|---|---|---|---|
| dumbarton | 14 -> 20 | 12 -> 21 | 12 -> 22 | 0 -> 25 | 0 -> 10 |
| dundee | 15 -> 24 | 15 -> 23 | 13 -> 25 | 15 -> 21 | 18 -> 29 |
| st-mirren | 14 -> 22 | 14 -> 24 | 14 -> 24 | 14 -> 21 | 13 -> 19 |
| rangers | 19 -> 19 | 22 -> 23 | 28 -> 29 | 21 -> 22 | 19 -> 21 |

73 new people (all placeholder 1865, club-suffixed ids, no Wikidata births), 4 clubs x 5 seasons of squad additions (counts include reused staged men).

## Sources
- Dundee and Dumbarton: Wikipedia "<season> Dundee F.C. season" / "Dumbarton F.C. season" player statistics tables (names as printed; surname-only rows such as "Wilson", "Morrice", "Hastings" skipped). The fetch tool returns a model-rebuilt table; Dumbarton pages are over 100,000 characters and only the first 100,000 were read (the 1897-98 table lists 11 men only, 1896-97/97-98 had no staged Dumbarton squad before).
- St Mirren: Cairter's Corner season pages cairterscorner.com/2022/04/26/1893-94/ .. 1897-98/ (appearance tables; "?" forenames and nickname-only rows skipped; nickname forenames kept as printed, e.g. Johnny Mullen, Andy Brown already staged as andrew-campbell-brown-1865).
- Rangers: Wikipedia season pages (already cited by staged squads; 6 men added that were not yet staged).
- londonhearts: every Hearts match page 1893-98 that exists is already cited by a staged squad (checked by script: 49/49/48/46/45 URLs), so no new opponent XIs.
- No season pages with names: Celtic and Hibernian 1893-94 (Wikipedia: no tables), Third Lanark 1893-94 (404).

## Method
Print names matched to staged men by surname plus forename (nickname table, same club only). Reuse only when exactly one staged man of that name is placed at that club in another season and he is at no other club that season; ambiguous pairs skipped (Bill Thomson at Dundee 1893-95: two staged William Thomsons). Not added: John Taylor St Mirren 1893-94 (jack-taylor-1872 at Dumbarton then) and 1895-96 (unsure), Hugh Mair Dumbarton 1896-97 (staged b. 1850), Thomas Johnstone St Mirren 1897-98 (staged 1888-91 man, unsure).

## Gaps / next
1. Celtic, Hibernian, Hearts opponents, St Bernard's, Third Lanark, Clyde, Renton, Queen's Park, Abercorn, Kilmarnock 1893-98: no free page with squad names found.
2. Placeholder births for the 73 new men not researched; Wikidata P54 sweep of Dundee/Dumbarton/St Mirren 1893-98 is the next step.
3. Dumbarton 1897-98 table (11 men) and the unread tail of the Dumbarton pages.

## Fold (R-499, 2026-12-04)
- `incoming/R-499/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 73 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1894-95/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1895-96/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1896-97/squads.json`: 1 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/1897-98/squads.json`: 1 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1894-95/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `dumbarton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1895-96/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `dundee` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `rangers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1897-98/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
