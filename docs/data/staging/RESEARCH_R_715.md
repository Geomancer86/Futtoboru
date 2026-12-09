# R-715: ratings evidence gaps, caps and honours (D61 Q-5, G2)

Branch `ws/R-R-715`, 2026-12-04. File: `proposed/evidence_R-715.json` (63 rows, person-club-season, only the fields filled plus person/club/season/source; `capsCountry` is an extra key next to `caps`).

## Filled
- caps (27 rows): England caps from the line-ups on englandstats.com (matches.php?mid=42..52, 1891-94): each line-up prints "Nth of M caps", so the count to the last match of the season is the printed N, not counted by me. Season cut = last England match of the season (1 Apr 1893; 7 Apr 1894). Wales: Charlie Parry from the dated table on his Wikipedia page (7 Mar 1891, 21 Mar 1891, 13 Mar 1893 = 3 to 1892-93). Rows: Everton (Holt, E. Chadwick, Milward, Geary, Howarth, Parry), Sunderland (Porteous), Stoke (Rowley, Clare, Underwood, Schofield), Small Heath (Charsley), Sheffield United (Whitham), Aston Villa (Devey, Hodgetts), Notts County 1893-94 (Toone, Shelton, Daft). Howarth: 4 to 1892-93 (3 of them as a Preston man, same cap series 4th of 5 on 4 Apr 1891; the Everton club page lists only his 1894 cap).
- honours (53 rows, {kind, year, competition, club}): FA Cup finalists 1893 (Everton line-up, 1893 final page), Everton League champions 1891 (1890-91 season page squad table, men with League apps; the page's table is flagged "citation needed"), Sunderland champions 1892 and 1893 (season pages; 1892 only for men in the 1891-92 squad table), Notts County cup winners 1894 and finalists 1891 (final pages), Aston Villa finalists 1892 (Devey, Hodgetts), Howarth cup winner 1889 (Preston). Year = year the season ended. Not entered: champions 1889/1890 (Preston) and 1894 (Villa), no squad tables read.

## Gaps
- League apps/goals: not filled. Everton 1892-93: the Wikipedia page prints total appearances only, and national-football-teams.com prints one unlabelled "M/G" (same numbers as the totals, no competition); nothing split by me. Liverpool 1892-93 and Villa 1892-93 unchanged. evertonresults.com 404.
- caps: only English men at rowed clubs and Parry; Scotland (Anglo-Scots were not capped before 1896, Scottish clubs are not rowed) and Wales/Ireland others not tried; English men whose last cap was before 1890 (e.g. Calderhead) are not caught because only the 1890-94 line-ups were read. Arthur Henfrey (Notts 1893-94, 0 apps) skipped: identity with the capped Corinthians man not shown.
- No source dead-listed was used; no curl.

## Fold (R-715, 2026-12-04)
- `incoming/R-715/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/evidence_R-715.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
