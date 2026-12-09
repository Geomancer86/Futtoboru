# R-548 research (PACK C): Irish League and Irish Cup 1910-11 to 1914-15; club records

Branch `ws/R-R-548`, 2026-12-04. Files in `docs/data/`: `irish_results_<s>.csv` 1910-11..1914-15 (56, 56, 90, 56, 56), `irishcup_<s>.csv` (15, 16, 15, 16, 8). Incoming: `clubs.json` (4 records). Tests `test_r548_*` in `tools/data/test_pack_ready.py`. Method of R-546 (Wikipedia season pages, grids undated).

## Checks
- Irish League: all five staged table events (`press-191x-irish-league-*`) already exist; none added. Grids rebuild the printed tables for every club except two breaks, both pinned in the test:
  1. 1911-12: the page's grid gives Shelbourne W3 D3 L8 GF12 GA30 and Cliftonville W2 D1 L11 GF14 GA39; the page's table (raw wikitext re-read: `win_SHE=2 ... ga_SHE=33`, `win_CLI=3 ... ga_CLI=36`) prints 2 3 9 12 33 and 3 1 10 14 36. Both are balanced overall; the grid cells were re-read from the raw wikitext rows and match. Grid kept as printed, table kept in the staged event.
  2. 1914-15: the page's grid gives Glentoran W6 D5 L3 GF27 GA18 (17 pts) and Linfield W9 D3 L2 GF27 GA10 (21 pts); the page's table (raw wikitext re-read) prints them the other way round (Glentoran 2nd on 21, Linfield 3rd on 17). The staged event follows the table (Glentoran 21, Linfield 17). Not changed: no second free source (RSSSF irish15/irish-league pages 404). If the grid is right the runner-up was Linfield.
- Irish Cup: progression checked in code; finals agree with the staged final events (crowds from the events: 1910-11 first match 16,000; 1912-13, 1913-14, 1914-15 20,000). No placeholder dates on existing events; no correction rows needed.

## Oddities kept as printed
1. 1910-11: first round Bohemians v Glentoran is a walkover to Bohemians (Glentoran had won 1-0, expelled after a protest; the page's note); second round Derry Celtic v Linfield walkover to Derry Celtic (Linfield won 3-2, replay ordered, Linfield refused). Both rows have empty goals. Distillery v Derry Celtic needed three replays. Final 0-0 on 25 Mar 1911 (Dalymount Park), replay 2-1 on 15 Apr 1911; the staged event says the replay venue is not listed while a fetch summary said Dalymount Park: left empty.
2. 1911-12: the IFA split. Original cup unfinished: first round only St James's Gate 2-1 Dublin University was played (five junior/reserve ties printed as not played, not staged); second and third rounds played; the two semi-finals are rows with empty goals ("not played"), Linfield declared winners (staged event). The breakaway New Irish Cup rounds are `N-R1`, `N-SF`, `N-F` (23 Mar to 2 Apr 1912; final 20 Apr 1912 at Grosvenor Park, Belfast Celtic 2-0 Glentoran, no attendance printed). Linfield's entry as Belfast Blues is id `linfield`.
3. 1913-14: Distillery v Glentoran took four replays; semi-final Glentoran v Shelbourne three replays (Glentoran 2-1 in the third). 1914-15 page begins at the quarter-finals.
4. Scorer names (finals) are noted in the source cell and not copied (goal counts or who-scored-which not clear on the pages).

## Club ids
- `derry-celtic` → `st-columbs-hall-celtic` in all Irish CSVs 1905-06 to 1912-13 (R-519 precedent: the Derry Celtic F.C. article is the same club; staged record nameHistory Derry Celtic 1893-96, "still usually called Derry Celtic", Irish League 1900-01 to 1912-13). The R-546 files and tests were changed (id columns and test strings only). No `derry-celtic` record is created.
- Reused: `tritonville`, `glenavon`, `st-jamess-gate`, `dublin-university` and the usual Belfast/Dublin sides.
- New in `incoming/R-548/clubs.json`: `stevenston-united` (sourced: Wikipedia article, founded 1913, Warner Park, dissolved 1922, Scottish Cup quarter-final 1913-14; not linked to `stevenston-thistle`), `royal-irish-regiment`, `reginald` (placeholders, name as printed, no page), `derry-guilds` (placeholder, 1912-13 Irish Cup, no page).

## Next
1. Irish League and Irish Cup dates (club season pages); 1911-12 junior-club first-round ties.
2. A second source for the 1914-15 Glentoran/Linfield order and the 1911-12 Shelbourne/Cliftonville figures (Irish League Archive, RSSSF).

## Fold (R-548, 2026-12-04)
- `incoming/R-548/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
