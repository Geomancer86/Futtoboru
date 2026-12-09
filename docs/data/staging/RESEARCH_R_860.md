# R-860 (Season 4 pack 1891-92 gaps G1/G2, items 3, 4, 6)

Sources read (free, one at a time): en Wikipedia "1891-92 Irish League" (table, results grid, footnotes, prose), "1891-92 Scottish Football League" (table, joining prose). RSSSF guesses (three URLs) returned 404: no RSSSF Irish page was read.

## 3. Irish League 1891-92
- `irish_table_1891-92.csv`: the printed table, 10 clubs (GR column dropped). Distillery 12 pts after 2 deducted; Lancashire Fusiliers and Milltown labelled Withdrew; Oldpark resigned 20 Apr 1892 (fixtures awarded to opponents); YMCA resigned 19 Dec 1891 (fixtures void).
- `irish_results_1891-92.csv`: the 65 played rows kept unchanged plus the 25 missing grid cells (90 = 10 x 9) as rows without goals, each with the printed footnote in `source`:
  - 9 goalless awards, "walkover award": footnote b (goalless away win) Distillery v Lancashire Fusiliers, Milltown v Cliftonville, Oldpark v Cliftonville, Oldpark v Milltown; footnote d (goalless home win) Lancashire Fusiliers v Oldpark, Ulster v Ligoniel, Milltown v Oldpark, Ligoniel v Oldpark, Oldpark v YMCA.
  - 14 footnote a ("Match not played, no rating"), all Distillery or YMCA fixtures, which the prose says were declared void.
  - Oldpark v Distillery: a dash with no footnote, no award printed; counted as nothing.
  - Lancashire Fusiliers v Distillery: footnote c says it was not played and each team got a point at 0:0 (prose: Fusiliers "awarded 1 point for an unplayed match against Distillery"); no goals, no result.
- Dates: the page prints NO match date, so none of the 25 rows (and none of the existing 65, already undated) has one. The only dates printed are season 5 Sep 1891 - 4 May 1892, Clarence withdrew 1 Sep, Fusiliers awarded their opening-fixture win 18 Apr 1892, Distillery fine "2 February 1882" (typo for 1892), expelled 10 Feb, reinstated 24 Feb, Glentoran fined 12 Apr, YMCA resigned 19 Dec 1891, Oldpark 20 Apr 1892. No free dated source was found, so no date was inferred. Nine of the 25 are awards, the rest were never played, so a played-match date does not exist for them.
- Table check: the 65 played rows plus the 9 awards (W/L, no goals) reproduce played/won/drawn/lost/points of all 10 rows, and GF/GA for 8 of 10. Exceptions kept as printed: Ulster GA 34 printed, 33 from the grid; Glentoran GF 81 printed, 80 from the grid. Linfield v Lancashire Fusiliers is a 0-0 row in the existing CSV (the printed Fusiliers D2 needs it). No score taken from a table.
- `seasons/1891-92/season.json`: whole file with all existing editions kept plus `irish-league-1891-92` (10 participants) and `scottish-league-1891-92`; countries now england, ireland, scotland. NOTE: `staging.py fold` keeps the top-level season.json when one exists (conflict reported), so the PM must apply these two editions into the top-level file by hand.

## 4. Scottish League 1891-92 (12 clubs)
- No staged Scottish edition existed for 1891-92 (only the English two); the "11" is not in staging. Edition `scottish-league-1891-92` added with 12 participants from the page's final table: dumbarton, celtic, heart-of-midlothian, leith-athletic, rangers, renton, third-lanark, clyde, abercorn, st-mirren, cambuslang, vale-of-leven. Page: "Clyde and Leith Athletic both applied to join the league while league members agreed to increase the number of teams to 12"; Cowlairs failed re-election; Cambuslang and Vale of Leven not re-elected. Season 15 Aug 1891 - 24 May 1892.
- Clubs: `clyde` and `leith-athletic` already exist in staging `clubs.json` with sources (Clyde founded 1877, Leith Athletic 1887); also in pack folders season-1892-93 and season-1889-90. No club record created.
- Results: `docs/data/scottish_results_1891-92.csv` already has all 132 rows with dates, 22 each for Clyde and Leith (42 distinct games incl. their two mutual ones). Nothing to add. Games spot-checked against the page: Clyde 10-3 Vale of Leven (15 Aug 1891), Clyde 3-10 Hearts (3 Oct), Leith 10-0 Vale of Leven (19 Sep).

## 6. Squads with no loaded club record
- All eight (broxburn-shamrock, clyde, falkirk, kilmarnock, llanberis, montrose, mossend-swifts, old-etonians) already have a sourced record in staging `clubs.json` (founded, country; grounds exist for clyde, falkirk, kilmarnock, montrose, mossend-swifts; none printed for the period for broxburn-shamrock, llanberis, old-etonians). So no new clubs.json in this batch, nothing duplicated.
- What is missing is only a record in a loaded pack folder: clyde is in `season-1892-93`, falkirk in `season-1905-06`, kilmarnock in `season-1898-99`; broxburn-shamrock, llanberis, montrose, mossend-swifts and old-etonians are in no pack folder. There is no `season-1891-92` pack folder on this branch (PACK-91 builds it), so the PACK-91 promotion must carry these eight records from staging. No squad should be dropped: every one is a sourced partial squad ("not a full squad").

## Fold (R-860, 2026-12-05)
- `incoming/R-860/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
