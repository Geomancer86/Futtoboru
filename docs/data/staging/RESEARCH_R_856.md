# R-856: Argentina 1935-1940 (professional league, AFA)

Sources: RSSSF arg35.html .. arg40.html (rows), arg-hon36.html (1936 Copa de Honor rows), arghist-pro1930s.html (final tables; arg35-arg40 print none). Fetch tool only; es Wikipedia not needed. Club ids all exist (quilmes-cricket-club = Quilmes AC, as in 1930-34; talleres-remedios-de-escalada; club-atletico-atlanta = plain Atlanta, not the 1934 merger id).

| season | file | clubs | rows | table check |
|---|---|---|---|---|
| 1935 | results/league_table 1935_argentina | 18 | 306 | every club equal (P W D L GF GA) |
| 1936 Copa Campeonato | 1936_argentina | 18 | 153 | every club equal |
| 1936 Copa de Honor | 1936_argentina-honor (new competition argentine-copa-de-honor) | 18 | 153 | equal except awards, see exceptions |
| 1937 | 1937_argentina (+ _playoff) | 18 | 306 + 1 playoff | every club equal |
| 1938 | 1938_argentina | 17 | 272 | every club equal |
| 1939 | 1939_argentina (+ _playoff) | 18 | 307 (one abandoned + one awarded row) + 3 playoff rows | equal except the awarded Boca-Ferro match |
| 1940 | 1940_argentina | 18 | 306 | equal after crediting the 12 awarded rows |

Notes
- 1935: round 27 has no date printed (blank dates). Table is arghist's.
- 1936: three cups. The Copa Campeonato (traditional championship, River Plate) is the league; the Copa de Honor (San Lorenzo) is staged as its own competition because arghist prints it as a league table. Copa de Oro (River 4-2 San Lorenzo) not staged (no rows). Rows with a printed own date (e.g. "(20 Sep)") use that date; "San Lorenzo (25 Nov)" is the venue plus date of the match.
- 1937: two stages, River and Boca level after the first; the playoff River 5-3 Boca is in the playoff file with a blank date (RSSSF prints 11 Feb 1939, which looks misprinted).
- 1938: dates are printed in square brackets (round dates); one bye per round.
- 1939: first-stage playoff Huracan 2-1 Independiente (10 Dec 1939); second-place playoff River 3-3 Huracan aet, second leg printed n/p (never played; the page prints the date as 9 Nov 1941, kept out of the row).
- 1940: 12 matches awarded without a score (suspended Ferro Carril Oeste 1, Banfield 5, Chacarita 6).
- Sub-agents and Wikidata not used.

## Fold (R-856, 2026-12-05)
- `incoming/R-856/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
