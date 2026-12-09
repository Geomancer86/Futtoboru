# R-751 research: 1898-99 same-club duplicates + printed positions (D61 G2)

Branch `ws/R-R-751`, 2026-12-04. Output: `proposed/dedupe.json` (10 rows), `proposed/positions_R-751.json` (39 rows, season "1898-99").

## Part 1: same-club duplicates
Script: every pair in one 1898-99 staged squad (all clubs) with equal surname and equal or short/long first name (Tom/Thomas, Jack/Jock/John, Billy/William, Rab/Rab...): 13 pairs. 3 were already dropped by applied merges (Campbell at Rangers/Celtic) or are two men (Sohr I and II, ac-viktoria-wien).
- Certain (10): Crawford (Rangers), Bobby Neill (Rangers), Jack Bell (Celtic), Ghee, Peddie, Reid (Newcastle), Rab Howell (Liverpool), Edward/Teddy Parsons (Stoke), Foulke and Morren (Sheffield United). Each page prints one man of that name covering the season (his own article with a club year range, or the 1898-99 Newcastle season page for Reid). The dropped ids were all staged from opposing-side match pages (lfchistory) or a single season page, placeholder or 1865-style births. No id was re-minted under an applied drop.
- Probable / kept apart: none. Not merged: Sohr I / Sohr II (two brothers' ids).
- Weak spots: Morren's page gives one span 1896-1904 for six clubs, no Sheffield United year range (the 1899 FA Cup final page prints Tom Morren CH for Sheffield United, so the season is covered); Foulke's page names no other Foulke at the club.

## Part 2: printed positions
- 1898-99 season pages that print a position per squad man (medium, season-specific): Burslem Port Vale 7 rows (GK/FB/HB/FW), Small Heath 10 (Full back/Half back/Forward), Liverpool 2 (GK, FW), Stoke 4 (FB/HB/FW), Manchester City page for staged `ardwick` 3, Newcastle United 4 (GK, FW).
- 1899 FA Cup final page (medium): Sheffield United line-up RB/RH/CH/CF/IL/GK, 5 rows (Thickett, Harry Johnson, Tom Morren as tommy-morren-1865, Hedley, Almond).
- Own articles (low, career-long) for ids kept by the merges: Bobby Neill, Jack Bell, Rab Howell, David Crawford: 4 rows.
- Total 39 rows. DF/MF-only labels (Liverpool, Newcastle, Man City season pages) are not written. Left out for name tie: Jonathan Staley (staged `jonathon-staley-1865`), Johnny/John Harvey (Newcastle), Tom Robertson (id `thomas-robertson-1865-2` sits in both Liverpool and Stoke squads: two men under one id, left alone), Bill Smith (City page also prints S. Smith).
- Dead / no use: lfchistory match pages print no positions; Wikipedia 1898-99 British Home Championship prints no line-ups; englandstats.com redirects to its error page; Blackburn 1898-99 season page 404; Villa and Blackpool season pages print no positions (Blackpool intro only: Fletcher GK, Scott defender). Semi-final line-ups with positions and eu-football.info were not reached.

## Result (scratch copy, pack_gate G2 men with a position, 1898-99)
- 54.4% (273/502) after R-748; with the 10 merges only 55.2% (273/495); with merges + positions 62.6% (310/495). L1 needs 60.
- Still a bug in staging noted: `thomas-robertson-1865-2` is one id for two clubs (Stoke FB, Liverpool MF).

## Fold (R-751, 2026-12-04)
- `incoming/R-751/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_R-751.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
