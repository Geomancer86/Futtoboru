# R-321 research: Scotland, Wales and Ireland 2022-23 to 2024-25 (lane, 2026-12-03, partial)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (league, cup and results-list pages), londonhearts.com Scotland match pages (30 matches), query.wikidata.org (births, club-filtered batches, full club statements `p:P54/ps:P54`). Every page was summarised by a small model: scores, scorers, minutes and attendances are unverified.

## Counts
- `era/events.json` 132:
  - Scottish Premiership 2022-23, 2023-24, 2024-25 (3 tables checked in code, play-offs, Europe places, scorers), Scottish Championship 2022-25 (3 tables, Hamilton's 15-point deduction 2024-25 checked), Cymru Premier 2022-25 (3; the 2024-25 split stage tables checked per stage), NIFL Premiership 2022-25 (3; 2024-25 per section), League of Ireland 2022, 2023, 2024 (3 tables checked).
  - Cup finals: Scottish Cup 2023, 2024, 2025 and League Cup Feb 2023, Dec 2023, Dec 2024 (6, both XIs, benches, cards, shoot-outs), Welsh Cup 2023-25 (3), Irish Cup 2023-25 (3), FAI Cup 2022-24 (3); no XIs on the Welsh, Irish and FAI pages.
  - Scotland internationals 21 Sep 2022 to 9 Jun 2025: 30 matches (not v England 12 Sep 2023, no World Cup qualifier) from londonhearts.com with both XIs where printed (Nations League 2022-23 and 2024-25 and the play-off v Greece, Euro 2024 qualifying, friendlies, the three Euro 2024 finals matches v Germany, Switzerland, Hungary). The opposition XI is printed only for 13 of them.
  - Wales 24, Northern Ireland 24 (v Scotland 26 Mar 2024 already staged from londonhearts), Republic of Ireland 23 internationals Sep 2022 to Jun 2025 from the results lists (score, venue, attendance, scorers; no XIs, referees or half-time scores on the lists). Skipped: every match v England, every 2026 World Cup qualifier (Wales Mar-Jun 2025), Wales's three 2022 World Cup matches (already staged), RoI v Scotland 24 Sep 2022 (staged from londonhearts).
- `people.json` 144: 64 with a Wikidata birth (club or Scotland-national-side check; country from the single P27, or for the United Kingdom / none the nation of the club or side as in earlier batches), 80 placeholders (1865: the exact label returned no man whose club list holds the club the page places him at, or none, or two men; many Rangers, Celtic and Scotland men fall here because the Wikidata club list lacks the club). Includes `quini-1989`.
- `seasons/<s>/squads.json`: Olympiacos 2023-24 (Quini), plus 9 cup-final squads with `ground`: Celtic, Rangers 2022-23 to 2024-25, Aberdeen 2023-24 and 2024-25, Inverness Caledonian Thistle 2022-23 (ground ids `celtic-park-1892`, `ibrox-park-1899`, `pittodrie`, `caledonian-stadium`).

## Item (0): Quini
The staged `quini-1949` (Sporting Gijon, 1978) was the wrong man. The 2024 Conference League final event names "Quini (91', for Francisco Ortega)". Wikidata: Q6206493, born 1989-09-24, club list holds Olympiacos F.C. (also Granada, Rayo Vallecano, Real Madrid Castilla); en.wikipedia "Quini (footballer, born 1989)": Joaquin Jose Marin Ruiz, Fernan Nunez, Spanish, Olympiacos 2023-24. Staged as `quini-1989` and added to the `olympiacos-fc` 2023-24 squad. The review entry in `proposed/squad_age_review.json` can be marked resolved by R-321.

## Flags (as printed, not corrected)
- Table order and arithmetic defects are written into each table event (the summariser jumbled several: Premiership 2022-23 Motherwell 50 below St Mirren 46; 2023-24 Dundee 42 above Aberdeen 48; 2024-25 Hearts 52 below St Mirren 50 and Dundee United 53 / Aberdeen 53 above Hibernian's neighbours; Cymru Premier 2022-23 and 2023-24 order; NIFL 2023-24 Carrick Rangers 50 below Coleraine 46). The split-stage tables (Cymru 2024-25, NIFL 2024-25) report "wins != losses" because each half is checked alone; this is not a defect of the pages.
- League of Ireland 2022 Derry City and Dundalk both 66 points, 18-12-6; Premiership 2024-25 page marks both Ross County and St Johnstone '(R)'.
- 2025 Scottish Cup final: the summary credits the own goals the opposite way round to the scorers' names (Dorrington own goal, Schmeichel own goal); kept as printed. The page's team headings were misaligned.
- 2025 Scotland v Iceland: the XI prints Lewis Ferguson twice (the page's link points to Max Johnston); the Greece (a) page prints Max Johnston under Lewis Ferguson's link. Scotland v Gibraltar 3 Jun 2024: the XI prints 12 names.
- Printed half-time scores that do not match the scorers' minutes: Turkey v Scotland 16 Nov 2022, France v Scotland 17 Oct 2023, Georgia v Scotland 16 Nov 2023, Germany v Scotland 14 Jun 2024, Portugal v Scotland 8 Sep 2024, Greece v Scotland 20 Mar 2025; unexplained 'R' markers on several londonhearts rows (not read as red cards).
- Wales, NI and RoI results lists were read in 100000-character parts; the summariser printed some Northern Ireland scores NI-first for away matches (noted as "printed Northern Ireland first").

## Gaps (not reached in the time)
- Scottish clubs' European ties 2022-25: the club season pages carry the European sections beyond the first 100000 characters (Celtic 2022-23 and 2024-25, Rangers all three seasons, Aberdeen, Hearts, Hibernian, Kilmarnock, St Mirren, Dundee United, Motherwell, Ross County not read); the Celtic 2023-24 Champions League group (the table is in the staged R-317 group event) is the only part seen. Welsh, Irish and Northern Irish clubs' European ties not read.
- Opposition men of the internationals (named in the event notes only), Scottish Cup and League Cup finalists' Wikidata births for the 80 placeholders (the club-list check failed), Wales/NI/RoI XIs (no page prints them; the NI-Scotland 26 Mar 2024 NI XI is not printed on londonhearts).
- Scottish Championship and Cymru Premier clinch dates (not printed; event dates are noted as the last printed date), Welsh Cup 2023 scorers, attendances, Irish and FAI Cup XIs.

## Next batch ideas
1. Scottish, Welsh and Irish clubs in Europe 2022-25 from the club season pages read at offset 100000 (UCL/UEL/UECL sections), one event per club and season.
2. Births for the 80 placeholders by a per-man search at the club the page places him at (for example from each player's Wikipedia infobox), then `placeholder_born_dupes.py`.
3. Wales, Northern Ireland and Republic of Ireland match pages with line-ups from a lineup source other than Wikipedia (not bot-checked), and the 2025-26 Nations League and 2026 World Cup seasons are out of this batch.

## Fold (R-321, 2026-12-03)
- `incoming/R-321/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 132 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 143 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/2022-23/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2023-24/squads.json`: 3 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2024-25/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jefte-1865` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2023-24/squads.json: `olympiacos-fc` differs from the top-level record (top-level kept, sources/notes merged)
