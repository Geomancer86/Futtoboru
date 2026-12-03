# R-395: British/Irish clubs in Europe, follow-up to R-389 (lane, 2026-12-03)

Sonnet lane, fetch tool only (English Wikipedia: club-season pages of the opponents, club pages with European tables, the 2020-21 UEFA Europa League page, the 2023-24 UEFA Europa Conference League page and the qualifying sub-pages). No bot check met. Every page was summarised by a small model, so every figure stays `unverified`. Output: `proposed/staging_corrections.json` only (21 `event` rows, field `notes`, each `old` equals the staged value and is checked in code at build time); no new events, no clubs.

## Key finding: second-leg order in the summary tables
The competition summary tables print the second-leg score in team-1-first order, not home-first. R-389 read several second legs home-first, which produced the three flagged mismatches and one wrong result (Sligo). The corrections follow club pages and match reports, not a rule alone.

## Part 1: 2020-21 Europa League second/third qualifying rounds and Cliftonville
- Shamrock Rovers 0-2 Milan, 17 Sep 2020, Tallaght Stadium, attendance 0, Ibrahimović 23', Çalhanoğlu 67' (AC Milan 2020-21 season page; UEL 2020-21 page).
- The New Saints v B36: 2-2 after extra time, B36 won 5-4 on penalties; TNS away; date not printed (round played 16-18 Sep 2020), venue and scorers not printed (TNS club page, B36 club page, UEL 2020-21 page).
- Bala Town 0-2 Standard Liège, 17 Sep 2020, Stade Maurice Dufrasne (tie moved to Liège because Bala had no suitable ground), Avenatti 19' pen., Amallah 34' (Standard Liège season page).
- Coleraine 2-2 Motherwell a.e.t., 17 Sep 2020, The Showgrounds, Doherty 49' pen. and 90' pen.; Lang 16', Watt 37'; Motherwell won the shoot-out 3-0 (Motherwell season page).
- No third qualifying round tie exists for any of the four (all out in the second round).
- Cliftonville 2024-25: the club entered in the second qualifying round (2QR), so there is no first qualifying round tie. Legs confirmed (Cliftonville 1-2 Auda, Auda 2-0 Cliftonville, 1-4) by the Cliftonville and Auda club pages. Dates, venues, scorers not readable.

## Part 2: match detail added (dates, venues, attendances, scorers as printed)
Connah's Quay v Partizan; Crusaders v Wolves (second-leg scorers not split by team: the five names printed do not read reliably against 1-4); Linfield v Qarabağ (home order settled: Linfield hosted leg 1; Qarabağ through on away goals); Bohemians v Dudelange; Crusaders v Basel; St Patrick's v Mura (2022); Crusaders v Rosenborg (second leg after extra time); TNS v Panevėžys; St Patrick's v Vaduz and v Başakşehir (second-leg stadium not read); Shelbourne v Zürich; Caernarfon v Legia (leg 1 attendance printed 0).
Shamrock Rovers v Apollon (second leg a.e.t. confirmed on the Apollon page) and Linfield v HB (scores confirmed on the HB page): no dates, venues or scorers anywhere.

## Part 3: aggregates and one wrong tie
- Shamrock Rovers v Flora 2021-22: second leg was Shamrock Rovers 0-1 Flora (Flora 2021 season page: 19 Aug 4-2 Tallinn, 26 Aug 0-1 Tallaght, aggregate 5-2). Settled.
- Newtown v Spartak Trnava 2022-23: second leg was Newtown 1-2 Spartak (Spartak page 4-1 / 2-1 agg 6-2; Newtown page 1-2 / 1-4 agg 2-6). Settled.
- Linfield v Pogoń 2023-24: second leg was Pogoń 3-2 Linfield (Linfield page 2-5 / 2-3, agg 4-8; competition page same). Settled (match reports unreadable).
- Sligo Rovers v Motherwell 2022-23: NOT a mismatch in R-389 but wrong: Sligo won 3-0 (Motherwell 0-1 Sligo 21 Jul Fir Park; Sligo 2-0 Motherwell 28 Jul, Blaney 4', Mata 90+1'), and met Viking in the third round. Confirmed by the Motherwell season page, the Sligo club page and the 2022-23 UECL page.

## Not reached (source ceiling)
- Match detail for Larne v AGF, Derry v KuPS, Haverfordwest v B36, Cliftonville v Auda, Newtown v Spartak, Linfield v Pogoń, TNS v B36, Shamrock v Apollon, Linfield v HB: the competition sub-page text is cut before the match-report blocks of those rounds, the club pages print scores only, and no season pages exist (404) for those clubs.
- The 2024-25 league phase matchdays 3-6 were not part of this batch's pages.

## Next
1. If a producer-approved second source appears for the 2023-24 and 2021-22 match-report blocks (the Wikipedia text is cut), read them for the nine ties above.
2. Check every other summary-only second leg of R-309/R-382 for the team-1-first reading (only legs with unequal scores can be wrong).

## Fold (R-395, 2026-12-03)
- `incoming/R-395/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
