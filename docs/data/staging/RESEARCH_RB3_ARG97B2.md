# RB3-ARG97B2: Primera C and Primera D 1997-98, and divisional movements 1997-98 to 1999-2000

Finishes the two parts left by RB3-ARG97B (which is on `origin/research`). Names, keys and CSV shapes copied from RB3-ARG97B and RB3-ARG94B.

## Sources
- es Wikipedia season articles, raw wikitext (`action=raw`, honest UA, serial, plain GET, HTTP 200): `Campeonato_de_Primera_C_1997-98_(Argentina)` and `Campeonato_de_Primera_D_1997-98` (https://es.wikipedia.org/wiki/<title>; the D title with `_(Argentina)` is a 404). They give Apertura, Clausura, aggregate, finals, Reducido, promedios (with venues/dates only for the C finals); no round-by-round league results (same gap as RB3-ARG94B).
- RSSSF https://www.rsssf.org/tablesa/argall.html (plain GET, HTTP 200). The page is Latin-1: decoded as such, so names carry their accents (the RB3-ARG94B movements file stored them as `Col?n`-style mojibake; this one is proper UTF-8).
- Confidence: C/D tables medium-low (one article each, internal checks only); movements medium (RSSSF list rows, levels inferred from staged tables).

## Files (11 CSV + this file)
| File | Rows |
|---|---|
| league_table_1997-98_argentina-c-apertura / -clausura / -c | 18 / 18 / 18 |
| league_table_1997-98_argentina-d-apertura / -clausura / -d | 15 / 15 / 15 |
| relegation_table_1997-98_argentina-c / -d (promedios, `pts_1995-96`, `pts_1996-97`, `pts_1997-98`) | 18 / 15 |
| results_1997-98_argentina-c_playoff | 18 (championship final 2, second-promotion final 2, Reducido 14) |
| results_1997-98_argentina-d_playoff | 12 (Reducido 10 + final 2; no championship final, Juventud Unida won both halves) |
| movements_1997-98_1999-00_argentina-b | 81 (1997-98 27, 1998-99 29, 1999-00 25; all five levels) |
Totals: 99 table rows, 33 promedios rows, 30 playoff rows, 81 movement rows.

## Verification
- Every C/D table: W+D+L = played, GF total = GA total, W total = L total, points = 3W+D, printed difference = GF-GA: all pass, no printed fault found. Aggregate = Apertura + Clausura in every row (C and D).
- Promedios: season columns sum to the printed total, total / matches = printed average (3-decimal truncation), all rows.
- C promedios 16th Barracas Central (108/102) and 17th Ferrocarril Midland (72/68) are exactly equal (1.0588, both printed 1,059); Midland is printed as relegated with Claypole. No tie-break is printed (kept as printed).
- Reducido legs (C/D): the article prints only a round-heading date range and aggregate scores per team; leg 1 is stored on the first date, leg 2 on the second, home/away from the article note (first-line team is home in the deciding leg). That is an inference, flagged in each row note. Ties: C Reducido final 3-3 (Lamadrid on sporting advantage); D Reducido QF Victoriano Arenas 5-5 Villa San Carlos (advantage). D final dates (1 and 8 Aug 1998) and the C finals (20, 28 Jun; 6, 16 Aug 1998 with grounds) are printed.
- C championship final first-leg venue is printed `Estudiantes` (link `Estadio Ciudad de Caseros`); stored as printed with the link target in the note.

## Movements shape
Same as RB3-ARG94B (`movement` names, a row of year Y = moves played from Y+1, season keys `1997-98`, `1998-99`, `1999-00`). `from_level`/`to_level` (A, BN, BM, C, D) are filled only where the club sits in a staged table of the relevant season (Y for the origin, Y+1 for the destination: RB3-ARG97B BM/C/D tables and this batch's C/D 1997-98); 1999-00 destinations are blank (no 2000-01 tables). The second- and third-level lists mix Metropolitana with interior clubs (Torneo Argentino), so many levels stay blank.

## Club ids
Reused: staged and existing ids (`club-atletico-belgrano` for Belgrano (COR), `club-de-gimnasia-y-tiro`, `gimnasia-y-esgrima-de-jujuy` for Gimnasia y Esgrima SSJ, `estudiantes-buenos-aires` for Atlético Estudiantes as in RB3-ARG94B, `racing-cordoba-1965` for Atlético Racing (COR), `san-martin-mco-ar-unresolved`, `atlas-ar-unresolved`, ...).
**New `-ar-unresolved` ids (7, movements file only):** `barraca-ar-unresolved` (printed `Barraca`), `nunorco-ar-unresolved`, `huracan-oyo-ar-unresolved` (printed `Huracán (OYO)`, club not identified), `13-de-junio-ar-unresolved`, `liniers-bahia-blanca-ar-unresolved` (printed `Liniers (BHI)`), `lujan-de-cuyo-ar-unresolved`, `sportivo-italiano-ar-unresolved`, `tiro-federal-ar-unresolved` (printed `Tiro Federal`; not assigned to `tiro-federal-rosario`).
Unsure pairs for the PM:
- `Barraca` (argall third-level promoted 1997-98) is NOT `barracas-central`: that club played Primera C in 1997-98 and 1998-99 per the staged tables. Left unresolved.
- `atlas-ar-unresolved` (used by RB3-ARG94B/97B tables) vs staged `atlas-buenos-aires-1965`: likely one club.
- `racing-cordoba-1965` for `Atlético Racing (COR)`: the 1990s name of Racing de Córdoba, plausible, unverified.
- `Concepción FC` -> `concepcion-futbol-club-tucuman-ar-unresolved`; `Defensores Unidos` -> `club-atletico-defensores-unidos` (a C club in the staged 1998-99 table).
- Es Wikipedia names `Atlético Campana` = `villa-dalmine` (as RB3-ARG94B); `San Martín (B)` = `san-martin-de-burzaco-ar-unresolved`.

## Gaps
- Primera C and D league results round by round 1997-98: not staged (no source read). Primera D 1997-98 also has no ground list staged (the article table of grounds was not taken).
- Es Wikipedia D article's external links name a "Torneo Heptagonal por el 2do. Ascenso" (historiayfutbol), but the article prints a 7-team Reducido (6 quarter-finalists plus Sacachispas straight into the semi-finals); staged as printed.
- No top scorers, attendances or line-ups.

## Next ideas
1. Primera C/D league results 1994-98 from Biblioteca del Futbol Argentino / historiayfutbol (read the pages, no inference).
2. Resolve the 7 new and older `-ar-unresolved` ids with club pages (es Wikipedia), starting with Barraca, Huracán (OYO), Tiro Federal.
3. Torneo Argentino / Torneo Argentino B 1995-2000 (the interior clubs in the mixed argall lists).

## Fold (RB3-ARG97B2, 2026-12-09)
- `incoming/RB3-ARG97B2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
