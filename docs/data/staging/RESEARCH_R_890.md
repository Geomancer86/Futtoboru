# R-890: Sao Paulo 1963-1965, Mexico 1960-61 and 1961-62 (continues R-887, R-886)

Every page was read through the fetch tool's summary (a small model), so a score may be misread. Each table was checked against the rows by script; a club that differed was re-read once, and every difference left is an exception, not a correction. Competitions `campeonato-paulista-lpf-pro` (`_sao-paulo-lpf` files) and `campeonato-de-primera-fuerza-mexico` (`_mexico`). Sources: RSSSF Brasil sp1963..sp1965 (rows, tables), pt Wikipedia season pages (cross-check, club link names); RSSSF tablesm mex61, mex62.

## Sao Paulo (club ids as R-887/R-882/R-877; Portuguesa Santista = `portuguesa-santista-santos`, America = `america-fc-sao-jose-do-rio-preto` as the pt Wikipedia 1964/1965 pages link it)
- **1963:** 16 clubs, 240 rows, 12 May to 17 Dec (RSSSF prints dated matches, no rounds). Palmeiras champions (final 11 Dec Palmeiras 3-0 Noroeste, an ordinary league row); Jabaquara relegated (printed). **Table equals the rows for 14 clubs; Portuguesa (printed 27 pts, 8-11-11, 36-43; rows 28, 9-10-11, 38-43) and Noroeste (printed 26, 10-6-14, 39-53; rows 25, 10-5-15, 39-55) differ.** Their 60 lines were re-read once and equal the rows; exception filed, table kept as printed. pt Wikipedia 1963 prints no table (only Palmeiras' campaign, which agrees with the rows used); cross-check limited to the champion and final.
- **1964:** 16 clubs, 240 rows, 4 Jul to 16 Dec. Table equals the rows for all 16; pt Wikipedia table identical (it prints "2" for Portuguesa's position, a typo). Santos champions; the pt page calls the 13 Dec Santos 3-2 Portuguesa "jogo do titulo"; it is an ordinary league row (noted). Esportiva relegated.
- **1965:** 16 clubs, 240 rows, 4 Jul to 16 Dec. The first read dropped two matches (America v Juventus 15 Aug 3-1 and Ferroviaria v Port. Santista 15 Aug 0-1; found because four clubs differed from the table, the club-pair lines were then read verbatim and both are printed). Table equals the rows for all 16; pt Wikipedia table identical. Santos champions; XV de Piracicaba and Ferroviaria relegated.
- **New club:** `esporte-clube-sao-bento` (RSSSF "Sao Bento-SP"; pt Wikipedia 1964/65 link it to Esporte Clube Sao Bento, no city), not merged with the 1914 capital club or `sao-bento-sao-caetano-do-sul` on name alone.

## Mexico (RSSSF mex61, mex62; all club ids existing except Nacional)
- **1960-61:** 14 clubs, 26 rounds, 182 rows, dates only for rounds with one printed date (rounds 1, 3, 5, 12, 15, 17, 19, 26), otherwise blank with the date line in the note. Round 4 Atlas v Guadalajara (2-0) and America v Morelia (3-0) were postponed and are staged once on their own date, 2 Oct 1960 ("Pending Matches Round 4"). Round 16 America v Leon (suspended by storm 20 Oct, 0-0 on 21 Oct) and round 21 Oro v Atlas (suspended by storm 11 Dec, 1-0 on 12 Dec, goal at 6 minutes) are one row each, note "replay". Guadalajara champions, Celaya relegated, Nacional (Guadalajara) promoted (printed). Interrupted 31 Oct to 17 Nov for the Mexico-USA qualifiers. **Table equals the rows for 13 clubs; Atlas printed GF 38, rows 39** (all 26 Atlas lines re-read, agree with the rows); exception filed.
- **1961-62:** 14 clubs, 26 rounds, 182 rows, table equals the rows for every club. Guadalajara champions, Zacatepec relegated, UNAM promoted (printed). Suspended 15 Oct to 15 Nov for the Mexico-Paraguay qualifiers. Round 8 Oro v Atlante "postponed by rain" 2 Aug, played 3 Aug (one row). Venue notes (Estadio Jalisco, Parque Felipe Martinez Sandoval for Nacional's home matches) are in the row notes.
- **New club:** `nacional-guadalajara` (printed "Nacional [Guadalajara]"). Monterrey = `monterrey-mexico-1956` as in R-886.
- Season records 1960-61 and 1961-62 created minimal (they had only squads).

## Not staged / left over
- Mexico: Copa Mexico, Campeon de Campeones, second division; Sao Paulo: Torneio Rio-Sao Paulo and other cups.
- pt Wikipedia was not cross-checked for Mexico (RSSSF only).
- Mexico 1960-61 notes on goalscorers and ground are not carried.

## Fold (R-890, 2026-12-06)
- `incoming/R-890/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1960-61/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1961-62/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
