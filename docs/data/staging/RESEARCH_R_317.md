# R-317: Continental Europe 2022-23 to 2024-25 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); en.wikipedia.org and query.wikidata.org, no bot check or refusal met; text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters, `offset` to read on), so every figure is `unverified`. Scratch builders stayed in `.scratch/` (untracked). Tables recomputed or checked in code; British, Scottish, Welsh and Irish clubs and sides skipped as briefed.

## Counts (incoming/R-317)
- `era/events.json` 91, all `press`, news-only, effects empty:
  - Champions League 2022-23: 8 group events (groups B, C, H complete with the table recomputed in code, all rows equal; A, D, E, F, G carry only the matches between non-British clubs, no table), round of 16, quarter-finals, semi-finals (non-British ties, leg sums computed). Final (Manchester City) not staged.
  - Champions League 2023-24: same, 8 groups (C, D, H complete, tables equal), round of 16, quarter-finals, semi-finals (non-British ties).
  - Champions League 2024-25: 8 matchday events (the 18 matches of each matchday less those with Liverpool, Manchester City, Arsenal, Aston Villa or Celtic), the league phase table of 36 clubs recomputed in code from all 144 results (every row equal, points in order), knockout play-offs, round of 16, quarter-finals, semi-finals (non-British ties).
  - 9 match events with both XIs, managers, captains, substitutes and benches as printed: Champions League finals 2024 (Dortmund 0-2 Real Madrid, Wembley) and 2025 (PSG 5-0 Inter, Munich), Europa League finals 2023 (Sevilla 1-1 Roma, penalties) and 2024 (Atalanta 3-0 Leverkusen), Conference League final 2024 (Olympiacos 1-0 Fiorentina), Super Cups 2022 (Real Madrid 2-0 Frankfurt) and 2024 (Real Madrid 2-0 Atalanta), Nations League finals 2023 (Croatia 0-0 Spain, Spain on penalties) and 2025 (Portugal 2-2 Spain, Portugal on penalties). Super Cup 2023 skipped (Manchester City).
  - Euro 2024 finals: groups B, D, E, F complete with tables checked (E and F orders by the page's tie-break), groups A and C only the matches without Scotland or England (no table), round of 16 (7 ties, England-Slovakia skipped), quarter-finals (3 ties), semi-final Spain-France, with the details the page printed. Euro 2024 qualifying: final tables as printed for groups E, F, G, I, J (consistency checked in code; no match scores).
  - 33 league events (11 leagues x 3 seasons: Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Primeira Liga, Belgium, Greece, Turkey, Russia, Ukraine): full table as printed, champions, last-match date as printed, checked in code (P = W+D+L, Pts = 3W+D less printed deductions, sum GF = sum GA, sum W = sum L, points in order). Only two flags, both printed as such: Süper Lig 2023-24 Kayserispor (42 against 45) and İstanbulspor (16 against 19), footnote texts cut off in the part read, no deduction inferred. Belgium and Greece: the regular-season table is checked; the play-off tables (halved or carried-over points) are copied as printed in the note, not checked against 3W+D.
- `people.json` 121 new records: 79 men with a Wikidata birth date (exact label, full club statements p:P54/ps:P54, the club list holds the side the page places him at; country from the single P27, or when there are several the one whose senior men's national team is in his P54 list, else the first listed) and 42 placeholders (40 men and the two Arthurs; the response had no row, or a row without the club the page places him at). 164 men already staged were reused by id. Reused placeholder ids: christian-kouame, fernando, roger-ibanez, edoardo-bove, joan-jordan, pietro-terracciano, rolando-mandragora, oliver-torres (same club as the earlier page). Two placeholders `arthur-fiorentina-1865` and `arthur-bayer-leverkusen-1865`: two different men with one printed name.
- `seasons/2022-23, 2023-24, 2024-25/squads.json`: 14 club-season entries for the club finals and Super Cups (national sides are events only).

## Gaps (budget reached)
- Champions League group-stage matches of the groups with a British club carry only the matches between the others; their tables are not staged (the printed tables include the British clubs).
- Euro 2024 qualifying match scores and play-offs NOT staged; only the final tables of groups E, F, G, I, J, dated at a year placeholder (31 Dec 2023, the last matchday was not read). Groups A (Scotland), B (Ireland), C (England), D (Wales), H (Northern Ireland) skipped.
- The league phase 2024-25 matchday events are dated at the last day of each matchday window printed on the main tournament page (the match pages read print no per-match dates).
- Surname-only names on the Europa League 2024 page (bench) and Super Cup pages are in the event notes only, no person records: Adopo, Andrich, Apostolopoulos, Bakker, Boniface, Carnesecchi, Hateboer, Hložek, Hofmann, Holm, Hradecký, Iglesias, Kossounou, Lomb, Miranchuk, Pašalić, Puerta, Rossi, Scalvini, Schick, Tella, Tolói, Touré (Atalanta, Leverkusen).
- Champions League 2023-24 group H: the page text lost the away side of the last match; entered as Antwerp 3-2 Barcelona because the page's own link reads "Antwerp v Barcelona" (noted in the event). The printed table equals the computed one.
- Süper Lig 2023-24 and 2024-25 have no printed last-matchday date in the parts read (month-level placeholders, noted). 2022-23 uses the infobox end date.
- Eredivisie 2022-23 and 2024-25: relegation/play-off outcomes not read; Belgium/Greece play-off tables unchecked.
- Euro 2024 round of 16: an earlier summary read Austria-Turkey as 1-1; the dedicated match box says 1-2 (Gregoritsch 66'; Demiral 1', 59'); the box is used.
- Wikidata: some famous men came back with no row (Arda Güler, Barcola, Bove, Faraoni, Loïc Badé and others) although a row surely exists; they are placeholders per the rule; a retry with exact labels may find them.

## Unsure id pairs
- `arthur-fiorentina-1865` v `arthur-bayer-leverkusen-1865`; `marcao-1996` (Sevilla) v `marcao-athletico-paranaense-1865` (2005, probably another man); `fran-gonzalez-1865` (Real Madrid) is not the 1969 Wikidata Fran González.
- Same-name men of another era rejected: Francesco Rossi (1919, 1974, 1977), Fernando (1966-1999 rows without Sevilla), Dodô (1974, 1994, 2000), Chiquinho (1966, 1974), Tuta 1974, Mariano 1975, Fran González 1969.

## Next batch ideas
1. R-317b: Euro 2024 qualifying matches and play-offs for the non-British groups, the 2024-25 league phase matches of the British clubs' opponents with dates, the Euro 2024 group tables of A and C.
2. R-317c: League champions with tables for the other countries 2022-23 to 2024-25 (Switzerland to Cyprus, as R-308) and the cup finals 2022-23 to 2024-25.
3. A Wikidata retry for the 42 placeholders (exact labels, different spellings) and the surname-only bench men.

## Fold (R-317, 2026-12-03)
- `incoming/R-317/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 91 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 121 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2022-23/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2023-24/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2024-25/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
