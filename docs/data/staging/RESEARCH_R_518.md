# R-518 (PACK B, D56/D57): county and local cup finals 1898-99..1904-05

Branch `ws/R-R-518`, 2026-12-04. 109 press events in `era/events.json` (id `press-<year>-r518-<cup>-final`, `newsOnly`, confidence
`unverified`; `<year>` = the season's second year; Northumberland uses the printed single year 1899-1905). Method of R-452/R-455.
Sources: each cup's Wikipedia article, the Hearts season pages (Wikipedia) for East of Scotland Shield and Rosebery dates, Everton Chronicles
(bluecorrespondent.co.uk) for the Liverpool Cup 1899. Fetch tool only. Summaries returned by the fetch tool were treated as page readings; where a
reading looked inconsistent it is flagged below. No clubs created; no id duplicates a staged event (R-452 ends at 1897-98, R-455 Rosebery at 1898;
Scottish/Irish/Welsh Cup, Durand and IFA Shield finals were already staged and are not repeated).

## Finals staged per cup (1898-99 to 1904-05)
- Lancashire Senior Cup 7 (all with venue and crowd, no dates). Birmingham Senior Cup 7 (no venue/date/crowd; 1899-1900 and 1900-01 replays, first games 1-1).
- Staffordshire Senior Cup 6 (1903-04 "Trophy shared" Stoke/Wolves: no event, no score or runner-up printed - see Gaps).
- Sheffield Challenge Cup (Sheffield and Hallamshire Senior Cup page) 7, winners printed as reserve sides, staged under the parent club.
- Wharncliffe Charity Cup 6: 1900-01 final (Monk Bretton 2-1 Roundel); 1898-99 "Not played" (no event); the other five are "League format" tables, no scores.
- Liverpool Senior Cup 7 (1899-1900 replay 2-0 after 0-0). Manchester Senior Cup 7, all with printed days (1898-99 replay 29 Apr 1899; 1902-03 and 1903-04 shared).
- Nottinghamshire Senior Cup 7. Cheshire Senior Cup 7 (1898-99 awarded to Crewe, New Brighton Tower did not appear). Derbyshire Senior Cup 0 (no rows 1898-99 to 1904-05).
- Durham Challenge Cup 7 and Northumberland Senior Cup 7 (1899-1905): winners only, no runner-up, score, date.
- Glasgow Cup 7 (replays 1899-1900 and 1903-04; 1901-02 replay a walkover). Glasgow Charity Cup 7. East of Scotland Shield 7. Rosebery Charity Cup 6 (1903 missing).
- County Antrim Shield 7 (replays in 1898-99, 1899-1900, 1902-03).
- Northumberland 1898 was already staged by R-452 and is not repeated.

## Dates staged as `dateCertainty: day`
- Manchester Senior Cup: 29 Apr 1899 (replay), 4 Apr 1900, 29 Apr 1901, 26 Apr 1902, 29 Apr 1903, 30 Apr 1904 (first game), 29 Apr 1905 (cup page).
- Glasgow Cup: 12 Nov 1898 (QPFC citation title), 18 Nov 1899 replay and 25 Oct 1902 (playupliverpool citation titles on Wikipedia; that site is dead and was not fetched).
- East of Scotland Shield: 18 Mar 1899, 18 May 1901, 14 May 1904 (Hearts season pages).
- Rosebery Cup: 27 May 1899, 23 May 1900 (replay; first game 19 May at Tynecastle 3-3), 31 May 1901, 24 May 1902, 30 May 1904, 27 May 1905 (Hearts season pages).
- Everything else is `dateCertainty: year` with 1 January of the second year as a marker. Report dates were NOT turned into match dates (Liverpool Cup 1899:
  Mercury heading 28 Apr 1899; Glasgow Charity Cup: the dates on the cup page's references, 29 May 1899, 14 May 1900, 2 Jun 1902, 25 May 1903, 16 May 1904,
  29 May 1905, are publication dates).

## Gaps
- Staffordshire 1903-04 (Stoke and Wolverhampton Wanderers, trophy shared, no score/runner-up): no event staged (no final printed).
- Rosebery Cup 1903: the Hearts page lists only a semi-final (16 May 1903, Leith Athletic 3-1 Hearts at Easter Road); no final read. East of Scotland Shield 1903 and the
  1905 decisive game: no day printed.
- Derbyshire 1898-99..1904-05: no rows on the cup page. Durham and Northumberland: winners only.
- No dates, venues or crowds on the cup pages for Birmingham, Staffordshire, Nottinghamshire (venue only), Cheshire, Durham, Northumberland, Antrim, East of Scotland.
- Everton Chronicles pages 1899-1900, 1902-03, 1904-05 (April) returned 404; the 1900-01 April page read only to 100,000 characters, no county final seen. Lancashire,
  Cheshire and Liverpool Cup days therefore not sourced. Celtic season pages 1898-99 to 1904-05 print no Glasgow Cup/Charity Cup dates.
- Glasgow Cup 1903-04 and 1904-05 venues not printed; 1899-1900 and 1900-01 Glasgow Charity Cup venues not printed.

## Conflicts (kept, not resolved)
- East of Scotland Shield 1899-1900: cup page Hibernian 3-0 Hearts; Hearts season page final (5 May 1900, Easter Road) reads as a Hearts win by 3-0. No day staged.
- East of Scotland Shield 1901-02: cup page Hearts 2-1 Hibernian; Hearts season page "Hibernian 2-1 Hearts", 29 Mar 1902, Easter Road. No day staged.
- East of Scotland Shield 1904-05: cup page "after 2nd replay" Hibernian 1-0; Hearts page shows the final 15 Apr 1905 2-2 and one replay 22 Apr 1905 Hearts 0-1 (the second replay is not on the page).
- Rosebery 1900: Hearts page 3-3 draw (19 May) then replay 23 May; the replay is staged as the final result.
- Glasgow Cup 1901-02: replay printed "W/O", Celtic declined to replay (footnote).
- Manchester Cup 1903-04: abandoned replay (Bury 4-2 at 84 minutes), staged as shared.

## Clubs with no staged record (printed name kept, not created)
Sale Holmfield, Altrincham, Arnold, Royston United, Roundel, Hallam, Channing Rovers, Monk Bretton, Denaby United, Skelmersdale, Seghill, Linfield Swifts, Witton Albion
(a `witton` id exists in core; not paired). Unchecked pairings flagged in events: Manchester City = `ardwick`, `jarrow` for Jarrow (1894), `nantwich-town`, `newark-fc`,
`sutton-town-afc`, `attercliffe-fc`, `winsford-united`. Reserve sides (Sheffield, Notts, Newcastle 'A', Sunderland 'A', Everton Reserves) are staged under the parent club.

## Next
1. Rosebery Charity Cup 1903 final and 1905-1914 finals from londonhearts game pages (`scores/games/YYYYMMDDn.html`).
2. Lancashire/Cheshire/Liverpool Cup days from Everton Chronicles May pages and Bury/Blackburn season pages.

## Fold (R-518, 2026-12-04)
- `incoming/R-518/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 109 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
