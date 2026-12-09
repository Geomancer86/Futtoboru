# R-494 (PACK A): club records for the Irish and Welsh cup clubs 1893-98 on slugs

Sources: Wikipedia club articles read through the fetch tool (page summaries by a small model, unverified): Carnarvon Ironopolis, Knighton Town, Market Drayton Town, Wem Town, Barry Town United, Welshpool Town, Dundalk F.C., Swansea City; Mountain Ash Town 404. Cup rows and printed venues from the CSV sources (R-491).

## Result
- `clubs.json`: 33 new records, id = the CSV slug (so the 15 irishcup/welshcup CSVs need no id change; irish_results had no missing slug; every id now resolves).
- Sourced (Wikipedia, confidence low): `carnarvon-ironopolis` (Caernarfon, 1891, dissolved 1903), `knighton` (Knighton Town, 1887, linked: semi-finalists 1896-97 = the CSV semi-final).
- Placeholders with a source note: `barry-district`, `dundalk`, `market-drayton`, `wem`, `welshpool-united`, `swansea` (articles read, no stated link to the 1890s side).
- Name-only placeholders (27 more incl. regiment sides as `england`, as the R-431 precedent): town only where the name or a printed venue states it, in notes.

## Unsure pairs (R-491), decided from sources
- `carnarvon-ironopolis` vs `carnarvon-athletic`: SEPARATE (1891-1903 factory team vs 1876-1893; neither page links them).
- `knighton`: LINK to Knighton Town (name, town, 1896-97 semi-final).
- `welshpool-united` vs `welshpool-town`: LEAVE (page names "Welshpool United" only for 1888-89 and post-WWI).
- `swansea` / `swansea-association` / `swansea-town` (1912), `newport` / `newport-county` (1912), `dundalk` / `dundalk-gnr` (1903; page names no 1890s association club), `barry-district` / `barry`, `buckley-town` / `buckley`, `rhyl-town` / `rhyl-amateurs` / `rhyl`, `mold-alyn-stars` / `alyn-stars-gwersyllt`, `north-end` / `derry-north-end`, `hibernians-1895` / `derry-hibernians`, `royal-west-kent-regiment` / `2nd-west-kent-regiment`: LEAVE apart, each record's notes name the possible pair; no source states a link.

## Gaps / next
- `barry-district` may be the 1892 Barry and Cadoxton District of the Barry Town page (names undated): needs a dated source.
- Remaining placeholders have no article found; Welsh/Irish newspaper sources are dead or unreached.

## Fold (R-494, 2026-12-04)
- `incoming/R-494/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 33 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
