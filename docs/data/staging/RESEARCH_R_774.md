# R-774: Argentina 1894, 1895, 1896 (calendar-year seasons)

## Built
`seasons/<YYYY>/season.json` (edition `argentine-primera-division-<YYYY>`, countries `argentina`, `countryCalendars` inverted, start YYYY-01-01 as the calendar-year convention) and `history.json` for 1894, 1895 and 1896. The existing `squads.json` files of those folders are untouched (not in this batch). Sources: RSSSF arg1894/1895/1896 and en Wikipedia "<YYYY> Argentine Primera Division" (fetch tool; summaries, not verbatim pages).

- 1894: lomas-athletic, rosario-athletic-club, flores-athletic, lobos-athletic-club, st-andrews-athletic-ar, retiro-athletic-club, buenos-aires-and-rosario-railway (withdrew). Lomas Athletic champion (en: 2nd title; RSSSF names none in words).
- 1895: lomas-athletic, lomas-academy, flores-athletic, buenos-aires-english-high-school, retiro-athletic-club, quilmes-rovers. Lomas Athletic champion (en: 3rd).
- 1896: lomas-academy, flores-athletic, lomas-athletic, belgrano-athletic-club, retiro-athletic-club. Lomas Academy champion (RSSSF: decided in round 11). Events: Saint Lawrence A.C. renamed Belgrano Athletic Club (30 Apr, bracketed), Belgrano Athletic / Buenos Aires and Rosario Railway merger (17 Aug, bracketed).

## New club records
None: all members already staged (Lomas Academicals on RSSSF = lomas-academy; Quilmes Rovers = quilmes-rovers; Lanus Athletic and Rosario are staged but Lanus did not play). Saint Lawrence A.C. (the pre-rename name of Belgrano Athletic) has no separate record: the only print is the one-line Herald rename note; no founded year printed. Not added.

## Source conflicts
- 1894: en prints Rosario 6-2-2 14 (RSSSF 7-2-1 16), Flores 6-0-4 12 (RSSSF 5-0-5 10); RSSSF Lobos 4-1-5 with 9 pts does not fit 2/1.
- 1895: en swaps places 4/5 (Retiro 3-1-6 7 vs English High School 2-1-7 5); RSSSF has English High School 4th with 3-1-6 7.
- 1896: Lomas v Belgrano 1-1 (Iwa) v 2-2 (Herald); RSSSF 20 matches/16 rounds v en 21 matches; round 16 date (5 Jul) out of sequence.
- Names: RSSSF Lomas Academicals v en Lomas Academy; en "Quilmes Rowers" in a note.

## Gaps
- Points rule never stated (2/1 implied); format stated only for 1896 (en). No match lists copied; many results missing or provisional (~) on RSSSF.
- Match weekdays in the calendars are the calendar day of the first/last printed date (unverified). 1895/1896 first/last dates are bracketed (reconstructed) on RSSSF.
- en Wikipedia says 1895 was Railway's last tournament, but neither the en 1895 table nor RSSSF 1895 lists Railway (RSSSF lists it, withdrawn, in 1894). Kept as a low-confidence event.

## Fold (R-774, 2026-12-05)
- `incoming/R-774/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1894/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1895/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896/history.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1896/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
