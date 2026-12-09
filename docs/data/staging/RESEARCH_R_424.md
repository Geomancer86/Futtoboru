# R-424: Pack A start state 1893-94, Northwich and Crewe to 11, lfchistory pages, Ardwick, Ironopolis

## Result (staged men in the 1893-94 squad, before -> after)
| club | before | after | how |
|---|---|---|---|
| Northwich Victoria | 9 | 11 | Tommy Tierney (Wikipedia: Northwich 1893-94, 4 apps) and Willie Almond (Wikipedia: Northwich 1893-94, 5 apps; reuses the staged Tottenham id, born 5 Apr 1868 corrected) |
| Crewe Alexandra | 10 | 11 | Robert Roberts (Wikipedia: Welsh outside-left, Crewe 1892-94, 38 league apps over two seasons) |
| Ardwick | 12 | 36 | the Wikipedia "1893-94 Ardwick A.F.C. season" squad table (full names + apps): 11 staged men placed, 7 placeholder lifts, 13 new club-suffixed men; lfchistory 4460 / 4476 agree |
| Lincoln City | 14 | 17 | Stothert, Jones, McMillan from lfchistory 4461 / 4485 |
| Small Heath | 23 | 24 | Fred Wheldon (lfchistory 4459 / 4477) |
| Middlesbrough Ironopolis | 18 | 16 | Chatt and McReddie removed (below) |
| Aston Villa / Stoke | 14 / 22 | 14 / 23 | Chatt (already in Villa) / McReddie placed |
Placeholder lifts (`proposed/staging_corrections.json`, `old` checked by hand against staging people.json): Arsenal Storrs, Buist, Shaw, Kirk; Notts County Mabbott, Kerr; Ardwick Douglas, Steele, Middleton, Whittle, Carson, Robinson, Hopkins; Almond (confidence + birth).

## Sources and method
- lfchistory.net game pages read: 4459, 4460, 4461, 4465, 4468, 4471, 4472, 4474, 4475, 4476, 4477, 4485 (1893-94 opposition XIs: Small Heath, Ardwick, Lincoln, Arsenal, Notts County, Port Vale). 4456/4457 (Lancashire League 1892-93, no opposition XI) and 4486/4487 (1894-95) are out of scope. Port Vale, Notts, Arsenal, Small Heath XIs added no new man: every full name was already staged at the club (Port Vale "Hugh McKay" = staged hugh-mackay-1865-2, not merged by spelling).
- Wikipedia articles Tommy Tierney, Willie Almond, Robert Roberts (born 1865), Bob Chatt, Wallace McReddie, Archie Hughes (born 1871), the 1893-94 Ardwick / Aston Villa / Stoke season pages; Wikidata Northwich (Q18486) and Crewe (Q19587) full `p:P54/ps:P54` club lists gave the candidates.
- Not done: Wikipedia has no Harry Barton page under the guessed title; Wikidata spans are year-only for most Northwich men.

## Blue Correspondent (task 3): nothing printable
Everton v Forest (4 Sep 1893 and 19 Jan 1894) and Everton v Darwen (21 Oct 1893 and 2 Jan 1894), pages `1893-94/september1893`, `october1893`, `january1894`: every line-up is surname-only (Allison, Ritchie, Scott, Higgins, McInnes; Kenyon, Orr, Leach, Shaw, McKnight, Sutherland...). No full name, so no man added; Darwen and Forest stay at 11.

## Ironopolis contradictions
- Chatt: decided. Wikipedia "1893-94 Aston Villa F.C. season" prints Bob Chatt as a Villa scorer on 3 Mar, 24 Mar, 14 Apr 1894; removed from Ironopolis 1893-94 (`proposed/dedupe.json`, mode remove-squad-entries-only).
- McReddie: decided. Wikipedia "1893-94 Stoke F.C. season" squad table prints Wally McReddie, 30 league apps / 10 goals; removed from Ironopolis 1893-94.
- Archibald Hughes: not decided. His own article gives Ironopolis 1892-93, Bolton 1893-94 (15 apps) but no Bolton 1893-94 season page was readable (404) and the club article lists him for 1893-94: left in the squad.
- Thomas McCairns: not decided (the Wikipedia article title tried gave 404): left in; Grimsby also still lists a duplicate pair.

## Cautions
- Ardwick Wikipedia table: "James/Joshua Hargreaves" and "Herbert/Harry Stones" skipped (two first names printed). Saddington is "William" on Wikipedia but "H Saddington" in the lfchistory XIs: Wikipedia name kept, flagged in the note. Nationality is the club country except where the page states one (not staged for the new men).
- The new Ardwick ids carry the club suffix; eric-regan-ardwick-1865 may equal the staged Port Vale placeholder eric-regan-1865 (a dedupe candidate, not proven).

## Next
1. Wikipedia 1893-94 season pages (Ardwick-style squad tables) for Lincoln City, Small Heath, Port Vale, Notts, Arsenal if they exist and are not yet cited by those squads; Newcastle done in R-420.
2. Grimsby duplicate pairs (McCairns, Jones) as a dedupe batch; Hughes/McCairns Ironopolis once a Bolton or Grimsby season page is found.
3. The 1893-94 Division One clubs still on Wikipedia-less names: Darwen, Forest from the other Blue Correspondent months (Nov, Mar, Apr pages unread).

## Fold (R-424, 2026-12-03)
- `incoming/R-424/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893-94/squads.json`: 0 new, 0 identical, 7 differing, 6 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893-94/squads.json: `northwich-victoria` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `crewe-alexandra` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893-94/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
