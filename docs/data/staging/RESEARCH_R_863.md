# R-863 research notes

Scope: 1891-92 squads at Scottish, Irish and Welsh clubs, men with no position in any staged positions_*.json (209 men).
Checked: 52 Wikipedia articles (one request at a time) plus 3 other pages. Written: 20 rows in `proposed/positions_R-863.json`.

## Findings on sources
- 1891-92 British Home Championship page, welshsoccerarchive international pages: no positions printed.
- englandfootballonline Ire/Wal/Sco 1892 match pages: ECONNRESET twice, treated as dead.
- docs/data/staging/proposed/international_caps_*.json holds no positions.
- About 150 of the 209 men are generated placeholders (birth year 1865, no article); not checked.

## Skipped (article read, no tie to the 1891-92 club or no usable position)
- Frank Watt (Rangers): article gives no years.
- James McGhee (Celtic): Celtic only 1888-1890.
- William Blair (Third Lanark): Third Lanark 1897-1902 only.
- Neil Munro (Abercorn), Archie McCall (Renton), William Bowie (Clyde), George Bowman (Montrose), Bill Cunningham (Ulster), William Gulliland, Donald Sillars, Tom Waddell, William Sellar (Queen's Park): no club years and/or no position printed.
- Daniel Paton (Vale of Leven): club only 1889-1890.
- Bob Brown (Cambuslang): infobox rows ambiguous, positions mixed.
- John McCorkindale (Clyde): no Clyde years.
- James Henderson (Leith Athletic): 1892-93 only.
- Billy Crone (Distillery): defender, left-back or left-half, mixed.
- Robert Davies b.1869 and b.1861 (Wrexham): two staged men share the name at one club; also Davies 1869 was at Caergwrle in 1891-92.
- Thomas Waddell 1870 / Tom Waddell 1865 (Queen's Park): two staged ids, same name.
- David Stewart (Queen's Park): infobox gives Queen's Park 1900-1903, text ambiguous.
- John Lambie (Queen's Park): no 1891-92 spell.
- William Lambie (Queen's Park): infobox starts 1892, 1891-92 only inferred.
- Bob Foyers (staged at St Bernard's): article puts him at Hearts 1891-95, club mismatch.
- Alex Christie (St Bernard's): club years 1894 on.
- Isaac Begbie (Hearts): no usable club years.
- Jerry Reynolds (Celtic): Celtic 1895-1899.
- Billy Anderson (Leith Athletic), nifootball blog: earliest season 1896/97.
- Jimmy Adams (Hearts): guessed article URLs returned 404.
- Welsh and Irish internationals with no article in the staged data (Torrans, Gaffikin, Dalton, McKeown, Gordon, Milne, Spencer, Stewart, Clugston, Williamson, Ben Lewis, Joseph Turner, Billy Owen, Robert Mills-Roberts and others): no source printing positions was reachable.
- All remaining placeholder men: no article, nothing to tie by name and club.

## Spot-check before promotion
- Joseph Lindsay and Archie Bastock: position only from the stub notice "a forward".
- Walter Bruce: Wikipedia infobox starts 1891, a cited source says c.1893.
- David Ellis: one row under Mossend Swifts; the Hearts squad holds the same id.

## Fold (R-863, 2026-12-05)
- `incoming/R-863/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-863.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
