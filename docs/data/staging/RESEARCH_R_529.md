# R-529 (PACK B, D56/D57): minor English leagues 1898-99 .. 1904-05, final tables

Branch `ws/R-R-529`. 40 press table events in `incoming/R-529/era/events.json` (shape of R-425/R-430: `press-<end year>-<league>-table(s)-<season>`, `newsOnly`, `unverified`, rows as `pos club [staged id] P W D L GF-GA pts`, champions, adjustments as printed). Date 30 April of the end year, `dateCertainty` season (no end dates printed; test-match dates are in the notes).

## Staged
- Southern League 1898-99..1904-05 (7 events): Division One and Two (1898-99 Division Two as London and South-West sections), Wikipedia season pages (raw wikitext through the summarising fetch tool)
- Midland League 1898-99..1904-05 (7), RSSSF `engmidlandhist`
- Lancashire League 1898-99..1902-03 (5, to its end: the page says it folded after 1902-03), RSSSF `englancashirehist`
- The Combination 1898-99..1904-05 (7), RSSSF `engcombinationhist`
- Northern League 1898-99, 1899-1900 (two divisions each) and 1900-01..1904-05 (single division) (7), Wikipedia season pages
- Western League 1898-99..1904-05 (7): Division One and Two, Wikipedia season pages (template-built tables; some are partial, see below)
No duplicates: grep of staged `era/events.json` found no table event for these leagues after 1897-98 (R-425/R-430 end there; only Southern champion events and cup finals exist for 1899-1905).

## Checks (code: P = W+D+L, Pts = 2W+D (+ printed adjustment), wins = losses, GF = GA per division)
All 57 tables (division count) pass P = W+D+L and Pts = 2W+D(+adj) on every row; the printed adjustments are inside the printed points. Mismatches that are in the source (not fixed, not inferred):
- Lancashire 1902-03: RSSSF prints 516(519) goals; rows give 516 for, 519 against (page footer says the same).
- Combination 1901-02: RSSSF prints 717(718); rows 717 for, 718 against.
- Combination 1903-04: RSSSF prints 607(619) and wins/draws/losses 131 48 133; rows give wins 131, losses 133, GF 607, GA 619.
- Combination 1899-1900: the page total line prints 309 goals (and 144-142 points); the rows sum to 307 each side (wins 59 = losses 59). The page cites The Cardigan County Times of 5 May 1900 for this table (not fetched: newspapers.library.wales is a dead site).
- Northern 1904-05: the page infobox prints 608 goals (the 1903-04 figure); rows sum to 572 each side. The summarising tool also claimed a wins/losses mismatch, but the rows as read pass wins = losses.
- Printed adjustments: Combination 1898-99 White Star Wanderers (-2), 1899-1900 Oswestry United (-2), 1901-02 Burslem Port Vale II and Chester (-2 each), 1902-03 Bangor, Winsford United and Rhyl (-2 each); Northern 1902-03 Newcastle United A and Stockton St. John's (-2 each), 1904-05 Sunderland A (-2, ineligible player); Western 1898-99 Midsomer Norton (-2, the page itself marks "2 points deducted?"), 1900-01 Division Two Fishponds (2 pts, -2 for an ineligible player, so 0).
- Goal totals equal the RSSSF footers for every Midland (646/622/783/887/927/1107/1022) and Lancashire/Combination table except as listed; Northern 1898-99 (246 and 291), 1900-01 (386), 1901-02 (293) and 1902-03 (571) equal the page infoboxes.
- Zero-played rows (expunged records, resigned clubs) are kept as printed and not counted: Southern 1898-99 Warmley, East Lancs Regiment, Trowbridge Town; 1899-1900 Brighton United, Cowes; 1900-01 Chatham Town; Midland 1902-03 Ilkeston Town; Lancashire 1898-99 FC Nelson, 1899-1900 South Shore; Combination 1899-1900 Llandudno Swifts; Western 1900-01 Weston (Bath), 1904-05 Warmley. Northern 1899-1900 Dorman Long and Shildon United (expunged, records quoted in the notes) and Western 1898-99 Warmley/Trowbridge Town (expunged, quoted) have no row.
- Western League: the pages print no position column and some tables are partial (four clubs 1899-1900, 5-6 games; Division Two 1900-01 uneven games). Rows are in page order; the pages note their own tables contained errors (Robinson, Non-League Football Tables, as source).

## Not staged
- **Birmingham & District League** 1898-1905: no free page prints tables. Wikipedia "West Midlands (Regional) League" lists champions only (1898-99 Wolverhampton Wanderers Reserves, 1899-1900 Aston Villa Reserves, 1900-01 Wolverhampton Wanderers Reserves, 1901-02 West Bromwich Albion Reserves, 1902-03, 1903-04 and 1904-05 Aston Villa Reserves; source Robinson); no season pages exist (404). No champion events written (champions-only is not the brief).
- Football League and Scottish tables are other batches.

## Ids by judgement (staged id used)
Thames Ironworks = `west-ham-united` (the staged note: founded 1895 as Thames Ironworks); Millwall = `millwall-athletic` (renamed at the end of 1902-03); Chesterfield (Midland 1898-99) = `chesterfield-town` (R-430 precedent); Bangor FC = `bangor`; Aberystwyth FC = `aberystwyth-town`; Newtown AFC = `newtown`; Chirk AAA = `chirk`; Druids Ruabon = `druids`; FC Nelson / Nelson FC = `nelson`; Whitby = `whitby-town` (R-430 precedent); Bacup = `bacup-borough` (renamed Bacup 1892); Rochdale = `rochdale-afc-1896` (founded 1896, Lancashire League 1897-98); Newark = `newark-fc` (the original 1868 club); Ilkeston Town = `ilkeston-town-1882`; Rhyl = `rhyl` (1878, not the placeholder `rhyl-1900`); Barrow = `barrow` (founded 1901, Lancashire League from 1901-02); Middleton = `middleton-fc`; Bristol East, Bristol St George, Staple Hill, Warmley, Trowbridge Town, Brotton, Loftus and the others by their staged names. None of these identity calls is tied by a page that was read; each is by name, place and date only.

## Left without an id although a staged id exists (unsure)
Nantwich (`nantwich-town`, 1884 club, page does not say the entity is the same), Wellington Town and Whitchurch (`wellington-town`/`-1892`, `whitchurch`/`-1892` are other-era placeholders), Workington FC (`workington` formed 1921), Witton Albion (staged `witton` is Witton of Blackburn), Middlewich (`middlewich-rangers`), Coalville Town FC (`coalville-town` placeholder describes another club), Chesham (1898-99; `chesham-town` is the later name, not tied), Bristol Eastville Rovers (1898-99; Bristol Rovers' earlier name was not read on a page; `bristol-rovers` not used), Shildon Athletic (`shildon-united` is another club), Stockton Vulcan, South Liverpool FC (`liverpool-south-end` not tied), Hudson's Liverpool (`hudsons` unverified).

## Reserve and A sides (no id; the first-team club is not the entity)
Barnsley II, Blackburn Rovers II, Bolton Wanderers II, Brighton & Hove Albion II, Bristol City Reserves, Bristol Rovers Reserves, Burslem Port Vale II, Burton United II, Chesterfield II and Chesterfield Town II, Derby County II, Doncaster Rovers II, Everton Liverpool II, Fulham II, Gainsborough Trinity II, Grimsby Town II, Leicester Fosse II, Lincoln City II, Liverpool II, Middlesbrough A, Millwall II, Newcastle United A, Nottingham Forest II, Notts County II, Portsmouth II, Reading II, Sheffield United II, Southampton II, Sunderland A, Swindon Town II and Swindon Town Reserves, The Wednesday II, Watford II, West Ham United II.

## Clubs with no staged club record (not created)
Barton Hill, Bedminster St Francis, Bristol Amateurs, Cotham (also Cotham Amateurs), Fishponds, Hanham, Midsomer Norton, Mount Hill, Newton-le-Willows, Paulton Rovers, Radstock Town, Warrington, Welton Rovers, Weston (Bath), Weston-super-Mare, and the clubs of the "left without an id" list that have no record at all (Nantwich 1898-1905 as a table club: the staged town record exists but is unsure).

## Next
1. Birmingham & District League 1898-1905 tables from Robinson's book or the English Non League Archive if a free page opens.
2. Staged records for the table-only clubs above (Paulton Rovers, Welton Rovers, Radstock Town, Fishponds, Cotham, Weston-super-Mare, Newton-le-Willows, Warrington).
3. Southern League 1905-06 .. and Western League end-of-decade tables (R-5xx), and Lancashire Combination 1903-05 (the Lancashire League's successor).

## Fold (R-529, 2026-12-04)
- `incoming/R-529/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
