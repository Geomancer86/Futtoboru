# R-244: Continental Europe 1998-99 to 2001-02 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-244`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so every score is `unverified`; the summariser swapped line-up headings on the finals pages (each event says how the XIs were assigned: by managers and scorers).

## Counts (incoming/R-244)
- `era/events.json` 125 (all `press`, news-only):
  - Champions League 1998-99 to 2001-02: first, second and third qualifying rounds (one event per round, ties with legs and aggregates checked in code), every group without a British club (tables recomputed in code and compared with the printed ones: all equal), groups with a British club carry only the matches between the other clubs (no table), both group stages 1999-2000 to 2001-02, non-British quarter- and semi-finals, and the three finals with both XIs, substitutes and managers (Real Madrid 3-0 Valencia 2000, Bayern 1-1 Valencia 2001 with the shoot-out, Leverkusen 1-2 Real Madrid 2002).
  - Cup Winners' Cup final 1999 (Mallorca 1-2 Lazio), UEFA Cup finals 1999 (Parma 3-0 Marseille) and 2002 (Feyenoord 3-2 Dortmund), Super Cups 2000 (Real Madrid 1-2 Galatasaray, golden goal) and 2002 (Real Madrid 3-1 Feyenoord), all with XIs. The 1998, 1999 and 2001 Super Cups involve British clubs (skipped).
  - Euro 2000: qualifying groups 2, 4, 6, 7 in full with tables (recomputed, equal to printed), groups 1, 3, 5, 8, 9 without the matches of Wales, Northern Ireland, England, the Republic of Ireland and Scotland (no tables), the two play-offs (Israel-Denmark, Slovenia-Ukraine); the finals matches without England (3 of group A, groups B, C, D with scorers, venues, attendances and tables, 4 quarter-finals, 2 semi-finals with the Italy-Netherlands shoot-out) and the final France 2-1 Italy (golden goal, Trezeguet) with both XIs.
  - League tables checked in code: Serie A, La Liga, Bundesliga and French Division 1, 1998-99 to 2001-02 (16 events) with champions, relegated clubs, top scorers and season end dates.
- `people.json` 85 men: 72 with a Wikidata birth (4 SPARQL batches of about 850 characters each, exact English label, footballer, one of his clubs matching the club the page places him at; the Q-id is the source), 13 placeholders (1865-01-01). 86 men of the finals reuse existing ids (name match, one candidate, birth year plausible for 1999-2002); about 9 name matches were rejected as a different man (Dani 1951, Edson 1933/1959, Cesar Sanchez 1935, Leonardo 1969, Marcelino 1955, the Barcelona Gerardo, Paulo Sergio 1954).
- `seasons/1998-99`, `1999-00`, `2000-01`, `2001-02`, `2002-03/squads.json`: 16 club-season entries (the XI and used substitutes of the club finals; national sides are events only).

## Left as printed
- Serie A 1998-99 (Empoli 20 points, 4-10-20), La Liga 2000-01 (wins 282, losses 281) and Bundesliga 1999-2000 (Eintracht Frankfurt 39 points): the code check found a defect; each event lists it. Nothing is inferred (a deduction or a page misprint).
- Group matches carry no dates on the pages read, so group and knockout events use a placeholder date (year certainty); qualifying rounds carry the printed second-leg round date.
- Euro 2000 qualifying group 5 (England): Sweden v Poland/Bulgaria/Luxembourg and the away matches are as the summariser printed them; qualifying has no dates.
- The 1999-2000 Maribor v Genk qualifier (page aggregate 5-4) has no legs in the text read.

## Gaps
- Not staged: Belgian, Greek, Turkish, Portuguese, Dutch, Scandinavian and Eastern European league tables 1998-2002; national cup finals; UEFA Cup and Cup Winners' Cup rounds before the finals; Euro 2000 squads and XIs other than the final; Champions League group-match scorers; Euro 2000 qualifying scorers.
- The 1865 placeholders already in staging for the final's men (Makelele, Geremi, Gerardo and others) were reused, not corrected.

## Next
1. The remaining leagues of the brief (Eredivisie, Primeira Liga, Belgium, Greece, Turkey, Scandinavia, Eastern Europe) 1998-99 to 2001-02 with tables checked in code, and the national cup finals.
2. UEFA Cup and Cup Winners' Cup 1998-99 to 2001-02 round by round (non-British ties).
3. Euro 2000 squads (Wikidata births for the national-team men) and the group-match XIs.

## Fold (R-244, 2026-12-02)
- `incoming/R-244/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 125 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 85 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1998-99/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1999-00/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2000-01/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2001-02/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002-03/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
