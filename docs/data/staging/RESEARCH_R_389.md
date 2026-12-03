# R-389: Welsh, Irish and Northern Irish clubs in Europe 2019-20 to 2024-25 (lane, 2026-12-03, partial)

Sonnet lane, fetch tool only (English Wikipedia: the `UEFA ... qualifying` pages and their `(first and second round matches)` / `(third and play-off round matches)` sub-pages for the Conference League, the Conference League league phase and group stage, club-season pages where they exist (2019-2023 Dundalk, 2023 Shamrock Rovers), and the "football clubs in European competitions" list pages). No bot check or refusal met; `action=raw` returned 404 so the pages were read in 100000-character offsets. Every page was summarised by a small model, so every figure is `unverified`. Events only (`era/events.json`): 67 `press` news events, one per club-season, 150+ ties (both legs with date, venue, attendance and scorers where the page prints them; summary-table ties say so). Scope: the club's own game country (Northern Irish clubs `ireland` as in core).

## Code checks (scratch `.scratch/build.py`, untracked)
- Aggregate and advancing club are computed from the leg scores in code and compared with the printed aggregate. Three ties disagree and are staged as printed with the word MISMATCH in the text: Shamrock Rovers v Flora (UECL 2021-22 play-off: legs read 4-2 and 1-0, printed aggregate 5-2 to Flora); Newtown v Spartak Trnava (2022-23 second qualifying round: legs 4-1 to Spartak and 2-1 to Newtown, printed 6-2 to Spartak); Linfield v Pogoń Szczecin (2023-24: legs read 5-2 to Pogoń and 3-2 to Linfield, printed 8-4 to Pogoń).
- Summary tables print second legs from the first-named club's side; where the match report disagreed (Caernarfon v Crusaders, FCB Magpies v Derry 2024-25) the match report was followed and the text says so. Shamrock Rovers v Ferencváros 2022 play-off second leg: summary 0-1, match detail Lyons 89' (1-0, aggregate 4-1) - detail followed.
- Group/league-phase tables: Shamrock Rovers 2022-23 Group F (0 W, 2 D, 4 L, 1-10, 2 pts) and 2024-25 league phase (3-2-1, 12-9, 11 pts), Larne (1-0-5, 3-12, 3 pts) and TNS (1-0-5, 5-10, 3 pts) agree with the six scores summed in code; Dundalk 2020-21 Group B (0-0-6, 8-19) agrees.

## Coverage
Staged: every UEFA tie read for the 2019-20 to 2024-25 seasons of Dundalk, Shamrock Rovers, Cork City (2019-20), St Patrick's Athletic, Bohemians, Derry City, Shelbourne, Sligo Rovers, Linfield, Larne, Coleraine, Crusaders, Glentoran, Cliftonville, TNS, Connah's Quay, Bala, Barry, Newtown, Caernarfon, Haverfordwest, Penybont (Cardiff Met 2019-20 was already staged by R-309). Rangers 2021-22 quarter-final first leg (the second leg is R-382's 14 April event), and the semi-final v RB Leipzig (both legs). The 2022 Europa League final was already staged by R-309 in full detail (not repeated). Ties already staged by R-309 (the 2019-20 to 2021-22 Champions League first qualifying rounds, Linfield 2020-21 preliminary round, Cardiff Met 2019-20) are skipped and named in each event's text.
2018-19: the Teams sections of the Champions League and Europa League qualifying pages (Cork, Crusaders, TNS in the Champions League; Dundalk, Cliftonville, Shamrock, Derry, Coleraine, Glenavon, Connah's Quay, Bala, Cefn Druids, Cork in the Europa League) do not list Bohemians, St Patrick's, Linfield, Larne, Glentoran, Sligo or Shelbourne: they were not in Europe that season, nothing to stage.

## Not reached
- 2020-21 second qualifying round onwards for Shamrock Rovers (after Ilves), TNS (after Žilina), Bala Town (after Valletta): the competition page read ends before those rounds (text capped at about 300000 characters) and no sub-page exists for that season; the list pages did not print them. Coleraine's second round (v Motherwell) is a summary line only. Derry/Bohemians/Barry/Glentoran/Cork/Sligo/Cliftonville/Crusaders/Larne 2020-21: none in Europe or not shown.
- Match detail (dates, venues, scorers) for the summary-only ties: 2019-20 second qualifying round (Connah's Quay v Partizan, Shamrock v Apollon Limassol, Linfield v HB, Crusaders v Wolverhampton) and Linfield v Qarabağ play-off (home order not printed); 2021-22 Bohemians v Dudelange, Larne v AGF; 2022-23 Sligo v Motherwell, Crusaders v Basel, Newtown v Spartak Trnava, St Patrick's v Mura; 2023-24 Linfield v Pogoń, Haverfordwest v B36, Crusaders v Rosenborg, Derry v KuPS; 2024-25 St Patrick's v Vaduz and Başakşehir, Shelbourne v Zürich, Cliftonville v Auda, Caernarfon v Legia, TNS v Panevėžys; matchdays 3-6 of the 2024-25 league phase (scores only); the Shamrock Rovers v Flora tie (dates, venues, scorers).
- Cliftonville 2024-25 first qualifying round (the page read lists only the second round), Cardiff Met after 2019-20 (no tie seen), Cork City after 2019-20 (none seen), Bohemians/Shelbourne/Sligo 2023-24 (not in the entry lists read).
- Welsh clubs' Champions League first qualifying rounds 2022-23 onward are staged (TNS v Linfield 2022, Häcken 2023, Dečić 2024); Penybont, Haverfordwest and Caernarfon appear only where the pages printed a tie.
- Clubs: none staged (opponents named in text only; `remaining_clubs.py --check` not run for the many opponents).

## Next
1. Club-season pages (`2020-21 The New Saints F.C. season` style) or the UEFA site-free route for the 2020-21 Europa League qualifying rounds 2-3 and play-off.
2. Match-detail pass for the summary-only ties listed above (the match-report pages sit in the second half of each sub-page).
3. Opposition clubs from Gibraltar, Faroe, Andorra, Luxembourg named here as club/ground records.

## Fold (R-389, 2026-12-03)
- `incoming/R-389/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 67 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
