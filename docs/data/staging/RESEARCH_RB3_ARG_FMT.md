# RB3-ARG-FMT: Argentine Primera formats 1965 to 1988-89

File: `formats_1965-89.json` (37 records, 281 rules: 51 sourced, 215 unverified, 15 differs). One record per tournament-year
(1965-72 are composite rows per year). Each rule has value, quote, source URLs and confidence.

## What already existed (not redone)
- Staging `proposed/arg_1967_formats_RP-ARG67.json` (RSSSF read) and `arg_formats_crossread_RP-ARG67B.json` (en Wikipedia second read):
  Metropolitano, Nacional, Promocional, Petit and Reclasificatorio 1967-72, per rule with status. Imported into the 1965-72 rows.
- `proposed/rules_1965_RP-ARG65F.json` and RP-ARG67 `1965_1966`: 1965-66 Primera. gamedata `season-1965/qualification.json`: Libertadores and
  Nacional/Regional entry edges 1966-72. Staged `league_table_<year>_argentina-*.csv`: every zone and stage table 1967-85 (zone club lists).
- Nothing for 1973 to 1988-89 formats was staged: that is what this lane adds (fetched es Wikipedia season pages plus RSSSF arg73/86/87/88/89, en 1974).

## Sources and method
es Wikipedia `Campeonato_Metropolitano_<y>_(Argentina)`, `Campeonato_Nacional_<y>_(Argentina)`, `Campeonato_de_Primera_División_<season>_(Argentina)`;
RSSSF `tablesa/arg73, 86, 87, 88, 89`; en Wikipedia 1974. WebFetch (small-model extraction, quotes as returned). The AFA "Crónicas y
Estadísticas" PDFs were not reached (no `#page=N` citations). 1973 Nacional/Metropolitano via `Campeonato_de_Primera_División_1973_(Argentina)`;
two URL guesses 404'd (es 1973 `..._de_Argentina_1973`, 1974 `Primera_División_1974`) and were not retried.

## Findings
- Points for a win is printed on no page before 1988-89; every 1965-87 value is "2, derived from the tables" (unverified). 1988-89: 3 for a win, 1 for a draw
  (es and RSSSF agree), the promedios counted 2 per win and ignored the shootout point.
- Promedios: revived in 1983 (es: last used 1957-63); 1983 window stated as two tournaments (extract), 1984 on three seasons (1982-84); from 1985-86 three tournaments,
  "2 worst averages"; 1985-86 was the last year with the points/seasons divisor. Tie-breaks at the bottom were single matches (1982 Union v Quilmes, 1986-87 Platense v
  Temperley, 1987-88 Racing C v Union).
- Libertadores: the year label on es and RSSSF is the source's own and sometimes looks a year early (1986-87 shown as 1987, 1987-88 as 1988). Two Argentine places from
  1966; when one club won both Metropolitano and Nacional, the second place was a play-off between runners-up (1975, 1976, 1979), or a reduced tournament (1974).
- Tie-break rules inside groups are never printed; only knockouts (away goals first from 1977, then extra time, then penalties) and named play-offs are.

## Conflicts (confidence `differs`)
1974 Libertadores (en: Rosario Central via the Nacional; es: reduced three-club tournament); 1976 San Telmo (relegated and promoted on one page); 1977
promotions; 1978 qualification ("el primero" vs "los dos primeros"); 1981 relegated clubs (extract names Colon, doubtful); 1984 dates/promotions; 1985-86 and
1988-89 details (promotion clubs; shootout points: es "un punto extra" vs RSSSF 2 for the winner and 1 for the loser; Liguilla final winner River Plate (es) vs a
Boca v San Lorenzo final in the RSSSF extract); 1965 promoted clubs (Lanus/Platense vs Colon/Quilmes).

## Gaps and next
- Not read this lane: the es Metropolitano/Nacional pages 1967-72 beyond staged rows; RSSSF for 1974-85 (second reads) and zone club lists of the 1976-79 Metropolitano
  (see the staged tables). Primera B and C formats are out of scope. 1983 Nacional page tail and 1985 Nacional tail (60k characters) unread.
- Next: a second read per year from RSSSF `arg75..arg85` to lift the `unverified` rows; the AFA Cronicas PDFs for printed regulations (points, tie-break order).
- Extractor-derived text can mis-state a name (checked cases are flagged); re-read before promotion to core.

## Fold (RB3-ARG-FMT, 2026-12-09)
- `incoming/RB3-ARG-FMT/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_formats_1965_89_RB3-ARG-FMT.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): folded together with RB3-ARG-FMT2: its 122 PDF rulings were applied to the records before the fold (proposed/arg_formats_1965_89_RB3-ARG-FMT.json). Each touched rule carries pdfRead (literal quote, page, ruling id); 82 confirmed or lifted, 25 rules added where FMT had none, all 15 differs settled with the earlier reading kept in readingsBefore. Rules now: 150 sourced, 156 unverified, 0 differs.
