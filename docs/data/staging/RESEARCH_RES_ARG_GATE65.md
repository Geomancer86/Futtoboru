# RES-ARG-GATE65: Argentina Primera A 1965, per-match gate receipts (recaudacion)

## Source and method
AFA "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1965" (69 pp), https://www.historical-lineups.com/wp-content/uploads/2019/11/1965.pdf, fetched once with WebFetch (binary saved by the tool, as in RP-ARG65S / GROUNDS-A2); text layer extracted with PyMuPDF. Page text treated as data.
Per match the PDF prints, under the two line-ups: "ARBITRO: ...", "RECAUDACION: $ n" and, only for some matches, "CANCHA: <ground>". Round and date come from the "N FECHA (date)" heading. No spectator counts are printed; none were derived from receipts. Amounts are m$n (moneda nacional pesos) as printed; "$ 3.226.640" is read as 3,226,640 (dots are thousands separators); `receipts_printed` keeps the printed string.

## Counts
- 306 receipt lines = 306 matches (34 rounds x 9; each of the 18 clubs plays 34, 17 as the first-named side). Primera B and other competitions: not printed in this PDF, arrays left empty.
- Venue (`CANCHA`) printed for 20 matches only (Atlanta x12, Racing Club x3, River Plate, Estudiantes (La Plata), Central Cordoba (Rosario), Huracan, Newell's Old Boys). For the other 286 `venue` is null: the PDF prints no ground, and none is inferred (the first-named side is only presumed home).
- Total of the 306 printed receipts: 394,784,822 m$n.

## Two passes
Pass A: PyMuPDF `get_text("text")` per page in reading order. Pass B: PyMuPDF `get_text("blocks")` re-sorted by position, then parsed again. Rows matched on (round, home, away): 306/306 identical in date, round, venue, receipts and page = `verified` 306; `differs` 0. Caveat: both passes read the same text layer with the same parser (row order differed inside round 6 only); no OCR or independent human read was done.

## Club mapping
All 18 names map unambiguously (club name only) to season-1965 pack ids on origin/develop (`gamedata/season-1965/clubs.json`): `home_club_id` / `away_club_id`.

## Totals per club (trivial sums of printed receipts; "first-named side" is not proof of the home ground)
| Club id | Matches | Receipts, all its matches (m$n) | Receipts as first-named side (m$n) |
|---|---|---|---|
| argentinos-juniors | 34 | 25,997,634 | 16,366,470 |
| club-atletico-atlanta | 34 | 32,589,987 | 15,313,580 |
| banfield-athletic-club | 34 | 25,423,633 | 11,573,300 |
| boca-juniors | 34 | 113,731,956 | 52,872,670 |
| chacarita-juniors | 34 | 23,953,388 | 15,456,457 |
| estudiantes-la-plata | 34 | 35,661,326 | 19,343,620 |
| ferro-carril-oeste | 34 | 35,709,267 | 19,484,970 |
| gimnasia-y-esgrima-la-plata | 34 | 23,331,240 | 10,619,560 |
| club-atletico-huracan | 34 | 31,549,571 | 19,446,590 |
| club-atletico-independiente | 34 | 51,988,020 | 20,527,660 |
| club-atletico-lanus | 34 | 25,437,150 | 12,253,610 |
| newells-old-boys | 34 | 30,818,933 | 20,021,520 |
| platense | 34 | 31,670,566 | 16,610,726 |
| racing-club-avellaneda | 34 | 42,584,936 | 20,587,855 |
| river-plate-buenos-aires | 34 | 107,424,040 | 47,142,780 |
| rosario-central | 34 | 38,361,264 | 19,614,214 |
| san-lorenzo-de-almagro | 34 | 69,248,035 | 32,949,530 |
| velez-sarsfield | 34 | 44,088,698 | 24,599,710 |

## Fold (RES-ARG-GATE65, 2026-12-09)
- `incoming/RES-ARG-GATE65/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_gate_receipts_1965_RES-ARG-GATE65.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
