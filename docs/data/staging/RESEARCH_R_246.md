# R-246: Europe's other leagues 1994-95 to 2001-02 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-246`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met; several wrong guesses at Wikipedia titles returned 404 and were retried under the right title (Russia `Russian_Top_League` 1994-97 but `Russian_Top_Division` 1998-2001; Ukraine `Ukrainian_Premier_League`). Pages came through the fetch tool's small summariser, so every figure is `unverified`.

## Counts (incoming/R-246)
- `era/events.json` 141, all `press`, news-only, one per final table (a split season has one event per stage). Each note lists the table as printed and the code check (W+D+L = P, points rule by best fit of 2 or 3 per win, points in order, wins = losses, GF = GA). Stage tables whose points carry a halved bonus are checked without a points rule (the note says so).
- Leagues and seasons: Eredivisie, Primeira Liga, Belgian First Division 1998-99 to 2001-02 (1994-98 were staged by R-236); Greece 1994-95 to 2001-02; Turkey 1998-99 to 2001-02 (1994-98 staged by R-237); Switzerland NLA 1994-95 to 2001-02 (qualification round + championship round; Nationalliga B not staged); Austria 1994-95 to 2001-02; Denmark 1994-95 to 2001-02 (1994-95 as autumn and spring stages); Sweden 1994 to 2001; Norway 1994 to 2001; Russia 1994 to 2001; Ukraine 1994-95 to 2001-02; Poland 1994-95 to 2000-01; Czech Republic 1994-95 to 2001-02; Croatia 1994-95 to 2001-02; Romania 1994-95 to 2001-02; FR Yugoslavia (`serbia`) 1994-95 to 2001-02; Hungary 1994-95 to 1999-2000; Bulgaria 1994-95 to 2000-01.
- Calendar-year leagues (Sweden, Norway, Russia) carry the calendar year as the season; the date is the printed last day where the page gave one, otherwise a year-certainty placeholder.
- No people, clubs or squads were added (see Not done).

## Defects left as printed (code check)
- Portugal 1998-99 GF 810 vs GA 809; Norway 1995 VIF Fotball 37 points vs 39 from 3W+D; Norway 1996 GF 638 vs GA 641; Poland 1999-2000 GF 674 vs GA 675; FR Yugoslavia 1996-97 GF 533 vs GA 530; Bulgaria 2000-01 GF 551 vs GA 552; Hungary 1995-96 Pecs 23 vs 26 (one extra defect: Gyor 35 vs 38 and points out of order in 1994-95); Romania 2001-02 Rapid 50 vs 51; Croatia 2000-01 points out of order (Sibenik 43 listed below NK Zagreb 38, a probable summariser slip).
- Greece 1995-96 PAOK (flag [c]) 38 vs 41 and 1996-97 Aris ((R)[a]) 35 vs 38; Russia 1997 KAMAZ 21 vs 27; Austria 1998-99 Vorwaerts Steyr 12 vs 15 (the page text names a 3-point deduction for licence criteria, the numbers were not adjusted). Footnote letters are as printed; their texts were not read.
- Bulgaria 1998-99 has five defects (three clubs 1-3 points under 3W+D and GF 716 vs GA 720): treat that table as unreliable until read again.
- Switzerland 2001-02: the infobox names Aarau and Luzern as relegated while the championship table carries (R) on Lugano and Sion; Belgium 2001-02 table marks (R) on Molenbeek (10th) and Aalst; unresolved.

## Not done (source or time)
- Tables not staged: Poland 2001-02 (split championship/relegation groups with halved points, the summary was unreliable), Hungary 2000-01 and 2001-02 (summary gave only 12 and 6 rows), Bulgaria 2001-02 (6 rows only), Croatia 1995-96, 1997-98, 1998-99 first stages (only the final championship group is staged, labelled), FR Yugoslavia 1994-95 and 1995-96 (only a 10-club final stage read), Swiss Nationalliga B and the NLA promotion/relegation groups, Denmark 1994-95 relegation stage, relegation play-offs, the 1.Liga of Turkey before 1998 (R-237), Scotland (skipped, staged).
- National cup finals with XIs for all of these countries: not started.
- Clubs: no club records, grounds or en/es histories were added; the clubs named in the tables were not checked against staged ids and aliases. Next batch idea: grep the club names in these events against `clubs.json`, then write records for champions, cup winners and runners-up from club pages.
- Top-scorer lines come from the summariser, some without a club.

## Sources (fetch tool)
en.wikipedia season pages of each league and season named above (URLs in each event's `sources`).

## Next
1. Cup finals 1994-95 to 2001-02 with XIs (Portugal, Greece, Turkey, Switzerland, Austria, Denmark, Sweden, Norway, Russia, Ukraine, Poland, Czech Republic, Croatia, Romania, Yugoslavia, Hungary, Bulgaria).
2. Club gap fill from these tables (champions, cup winners, runners-up first) with en + es histories and grounds.
3. Re-read Bulgaria 1998-99 and the unstaged Hungary, Poland, Bulgaria final seasons.

## Fold (R-246, 2026-12-02)
- `incoming/R-246/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 141 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
