# RB3-ARG04W: 2004-05 Primera B Metropolitana, C and D round-by-round results

Result: **0 result rows staged at every level.** The es Wikipedia season articles print no match results, so each level stops (per the brief).

## Sources (plain GET, serial, 2 s apart, HTTP 200, no Retry-After, no bot check; descriptive User-Agent, not spoofed)
- https://es.wikipedia.org/w/index.php?title=Campeonato_de_Primera_B_2004-05_(Argentina)&action=raw (28,945 bytes)
- https://es.wikipedia.org/w/index.php?title=Campeonato_de_Primera_C_2004-05_(Argentina)&action=raw (26,714 bytes)
- https://es.wikipedia.org/w/index.php?title=Campeonato_de_Primera_D_2004-05&action=raw (25,483 bytes; the "(Argentina)" title is a 404, the D article has no suffix)
- The search/prefix API was used only to find titles. No results sub-pages exist.

## What the articles contain
- B Metro: Apertura and Clausura tables, final table, promedios, Reducido and promotion playoffs (two-leg score boxes). No fixture or result matrix.
- C: Apertura, Clausura, Final por el campeonato, final table, promedios, Reducido, promotions. No result matrix.
- D: Zona Norte and Zona Sur tables, Cuadrangular, Reducido, promotion, promedios. No result matrix.
Playoff ties are already staged by RB3-ARG03B (`results_2004-05_argentina-{bmetro,c,d}_playoff`), not restaged.

## Re-sum agreement
No league results exist, so the ARG03B tables cannot be re-summed from results. Instead the article tables were compared with the ARG03B staged 2004-05 tables (W/D/L/GF/GA by position):
- B Metro Apertura: 21/21 rows identical. Clausura: 21/21 identical. Final table: same 21 rows as a set, order differs (see below).
- C Apertura, Clausura and final: 20/20 rows identical each.
- D Zona Norte / Zona Sur: differences (see below).

## Differences to ARG03B (nothing restaged)
1. B Metro final table: the article footnote says **Atlanta and Almirante Brown each had 3 points deducted** ("Se le descontaron 3 puntos"). It prints Atlanta 64 (19-10-11, 3W+D = 67) in 4th place and Almirante Brown 35 (6-20-14, 3W+D = 38) in 20th. ARG03B (RSSSF) stages 67 and 38, Atlanta 3rd and Almirante Brown 17th, with no deduction note. Positions 3/4 (Atlanta, Sportivo Italiano 65) and 17-20 (Flandria, San Telmo, Argentino de Rosario, Almirante Brown) therefore differ in order. Suggest the PM adds the deduction to those two rows' notes (es Wikipedia, confidence medium: one page, footnote only).
2. D Zona Norte: the article orders Muñiz (7-8-12, 26-36) 7th and Midland (7-10-10, 30-33, footnote "descontaron 3 puntos") 8th; ARG03B has Midland 7th, Muñiz 8th. Row numbers identical, only order differs.
3. D Zona Sur: Ferrocarril Urquiza printed 37-39 (ARG03B 34-38); Victoriano Arenas printed 33-29 (ARG03B 33-39) with a 3-point deduction footnote (printed 41 pts = 44 - 3). The article's own goal-difference column agrees with its numbers (-2, +4); the RSSSF numbers differ. With no results neither can be re-summed, ARG03B values kept.

## Gaps
- Round-by-round 2004-05 league results for Primera B Metro, C and D remain unstaged: neither es Wikipedia nor RSSSF prints them. No other site was searched (brief limits the source to es Wikipedia).
- Club names in the articles were not mapped to ids (no rows staged); ARG03B ids stand.

## Next
1. Fold the Atlanta / Almirante Brown / Midland / Victoriano Arenas deductions into ARG03B table notes.
2. Match-level results for these levels would need AFA or newspaper archives, not reachable with the sources used.

## Fold (RB3-ARG04W, 2026-12-09)
- `incoming/RB3-ARG04W/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
