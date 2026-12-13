# RB3-ARG-SEG: the Argentine second tier 1965-89 (gap fill)

## What develop already held (grepped on origin/develop and origin/research)
Second-tier tables, results and movement ledgers are staged for every season 1965-89 by earlier batches: 1965/1966 (develop `docs/data/league_table_1965|1966_argentina-b.csv`),
1967-72 (RB3-ARG66B, RSSSF arg2-67..72), 1973-76 (RB3-ARG73B), 1977-80 (RB3-ARG77B), 1981-84 (RB3-ARG81B), 1985, the 1986 Apertura, 1986-87 to 1987-88 Nacional B
(RB3-ARG85B / ARG85R; movements 1985 to 1987-88), 1988-89 Nacional B (RB3-ARG88B; movements 1988-89 to 1990-91). Primera B Metropolitana / C / D tables and movements come from RB3-ARG65CD..ARG85CD.
Nothing was re-staged.

## The gap found: no promotion/relegation ledger for 1965-72
`movements_*_argentina-b` existed from 1973 only. Staged here:
`movements_1965_1972_argentina-b_RB3-ARG-SEG.csv` (57 rows; shape of RB3-ARG73B's movements file plus a `confidence` column).
Kinds: `promoted_from_primera_b_to_first_level` (11), `relegated_from_primera_b` (17, incl. "(none)" rows 1965/1966),
`promoted_to_primera_b` from C (12, played B the next season), `relegated_from_first_level_to_primera_b` (11), `champion` (4, where the champion was not the promoted club),
`disaffiliated` (1, Unión SFN 1970).

## Sources (two reads each)
1. https://www.rsssf.org/tablesa/argall.html, the divisional-movements list, first- and second-level sections (one GET; the second-level columns are unlabelled, read as
   "promoted into B" and "relegated from B", which matches the 1973-76 rows of RB3-ARG73B and the staged B tables).
2. es Wikipedia `Campeonato de Primera División B 1965 ... 1972 (Argentina)` (eight GETs, via the fetch tool). Per-season route detail also from the staged RSSSF arg2-NN notes in RESEARCH_RB3_ARG66B.md.
No bot check or 403 was met. No Wikidata. Row year = year the tournament ended; a club "promoted to B" in year N plays B in N+1.

## Per-season summary (clubs = rows in the staged B tables; format as printed)
| Season | Clubs | Format | Champion | Up to A (route) | Down to C | Up from C | Down from A |
|---|---|---|---|---|---|---|---|
| 1965 | 23 | two rounds, no relegation | Colón | Colón, Quilmes (1st, 2nd) | none | Arsenal (Sarandí) (in), Almirante Brown (to 1966) | none |
| 1966 | 22 | two rounds; Torneo Reducido of 10 for a 2nd place; no relegation | Unión (SFN) | Unión; Deportivo Español (reducido final v Nueva Chicago, Jan 1967) | none | Estudiantes (BA) | none |
| 1967 | 21 | zones A 10 / B 11; zone-winners' final; Primera reclassification; Promotional; Primera B Reclassification | Defensores de Belgrano | Tigre, Los Andes (Primera reclassification) | Talleres (RdE), Central Córdoba (ROS), El Porvenir | Liniers | Deportivo Español, Unión (SFN) |
| 1968 | 19 | one league, one round; reclassification with A for the top four; Promotional 5th-13th; Reclassification with C for the last six | Almagro | Morón, Unión (SFN) (reclassification) | Sarmiento (Jun), Deportivo Italiano, Villa Dálmine | El Porvenir | Ferro, Tigre |
| 1969 | 17 | one round; Championship stage (9) / Relegation stage (8); A and B reclassifications | Ferro | none (Banfield kept its place) | Argentino de Quilmes, El Porvenir, Dock Sud | Comunicaciones | Morón |
| 1970 | 16 | 30 rounds; Championship group 8 / Relegation group 8; playoff with A | Ferro | Ferro | Tigre, Almagro, Liniers | Talleres (RdE) | Lanús, Quilmes (Unión left the AFA) |
| 1971 | 15 | two rounds, bye each date, no reclassification | Lanús | Lanús | Defensores de Belgrano | Almagro, Tigre | Los Andes, Platense |
| 1972 | 17 | two rounds | All Boys | All Boys | Excursionistas, Deportivo Español | Defensores de Belgrano, Flandria, Unión (SFN) | Banfield, Lanús |
Seasons 1973-89 are covered by the earlier batches named above, not repeated.

## Confidence
`sourced` 55 rows (argall + es Wikipedia, or argall + the staged 1973 B table for the 1972 entries); `unverified` 1 (Arsenal (Sarandí) into B, es 1965 page only,
argall 1964 row not read); `differs` 1 (1969: RSSSF/argall "no promotion", es says Banfield "ascendió"; the two agree Banfield won the A reclassification, so it is wording).
Promotions to A: 11 sourced + 1 differs. Relegations from B: 17 sourced (2 are "none").

## Page faults kept as printed
- es 1966: lead says 24 clubs, table 22; its promotion table lists Colón/Quilmes (the 1965 pair); Platense in the scorers list but not in the clubs.
- es 1967: infobox promoted Tigre and Los Andes, text names six other clubs as the A reclassification top six.
- es 1968: reclassification tables do not match its text. es 1970: lists Comunicaciones and Almagro as "from C" yet Almagro is relegated (RSSSF: relegated). es 1972 lists Defensores as relegated in 1971, as argall does.
- es 1965: 506 vs 1,012 matches.

## Gaps
- 1965 Arsenal entry year and 1964-65 movements (argall 1964 row, es 1964 page) not read.
- First-level clubs that went down in 1965/1966: argall says none.
- No new clubs; every id exists in staging clubs.json (`-ar-unresolved` not needed). Check `liniers-1965`/`comunicaciones-buenos-aires-1965` are the same clubs as the C-tier ids (as RB3-ARG66B said).

## Next ideas
1. Second reads of 1973-89 B routes from es Wikipedia season pages (earlier batches used RSSSF mostly).
2. es Wikipedia 1986-87 "Primera B Nacional" article against the RB3-ARG85B Nacional B format.

## Fold (RB3-ARG-SEG, 2026-12-09)
- `incoming/RB3-ARG-SEG/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): movements CSV folded as-is.
