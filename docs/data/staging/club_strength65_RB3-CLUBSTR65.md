# RB3-CLUBSTR65: why 1965 Primera B clubs rate inside the Primera A top 8 (D85, B3 research)
Proposal only (D30): no gamedata or Java change. Per-club table: `club_strength65_RB3-CLUBSTR65.csv`.
## 1. The formula today
Code: `tools/data/club_strength.py` `build_argentina` -> `proposed/club_strength_1965.json` -> `gen_fill.py` `strength_map`
(`percentile_world`) -> `band_r` = percentile +-0.10 (seeded), squeezed above GEN_SOFT_FROM to GEN_MAX_R 0.75 (`banded_r`).
- A and B: one Elo pass per division over the 1965 results (K=20, H=110, start 1500). No game links a B club with an A club.
- C and D: table rating = goal difference per game x 109.84 (fitted on A and B).
- Division level: A 0, B -90, C -170, D -240 (`ARG_PLACEHOLDER_GAPS` 90/80/70, all `placeholder`: 2 movers, MIN_GAP_CLUBS = 4).
- Rating = 1500 + Argentine offset 190 + level + the club's deviation inside its own division.
- Percentile = share of ALL 79 rated Argentine clubs (A, B, C, D) below it.
Flaw: deviations are not comparable across divisions. B's spread is sd 75.8 (44 games, 23 clubs) against A's 49.1, so Colon
(+107.6 inside B) lands at 1707.6, above the A mean 1690.0, despite the 90 gap. C (sd 106.9) and D (sd 124) are worse: Octogonal
D club general-mitre-sarandi rates 1669.7 (percentile 78), above 5 A clubs. The data has no "promoted" flag.
## 2. Sourced facts (two reads each)
- 1964 A (16 clubs): Boca 44, Independiente 38, River 37 ... Argentinos 15th, Newell's 16th. RSSSF https://www.rsssf.org/tablesa/arg64.html
  (= our `league_table_1964_argentina.csv`) and es.wikipedia "Campeonato de Primera Division 1964".
- Promoted for 1965: Lanus (B 1964 champion) and Platense (won the play-off for 2nd over All Boys, Deportivo Espanol, Nueva Chicago,
  Almagro). es.wikipedia "Campeonato de Primera Division B 1964 (Argentina)" and the 1965 A page. No relegation 1964, 1965, 1966.
- 1965 A (18 clubs): Platense 7th, Lanus 15th (our CSV 14th; es.wikipedia orders Racing/Independiente differently: suspended match,
  not this lane). https://www.rsssf.org/tablesa/arg65.html and es.wikipedia "Campeonato de Primera Division 1965".
- B 1965: Colon champion (62), Quilmes 2nd (59), promoted for 1966. 1966 A (20 clubs): Colon 16th, Quilmes 19th, Platense 17th, Lanus 14th.
  es.wikipedia "Campeonato de Primera Division 1966 (Argentina)" and `league_table_1966_argentina.csv`.
- History: the 4 promoted clubs finished 7, 14, 16, 19 of 18-20: lower third. Movers (table rating): Colon +97 in B -> -66 in A (drop 163),
  Quilmes +42 -> -58 (drop 100): mean 131.5, n=2.
## 3. Proposed rule (script data only, two parameters, no per-club patch)
1. A-B gap 90 -> **130** (movers' mean 131.5; keep the flag placeholder, n=2). C and D gaps stay 80 and 70 (levels 0/-130/-210/-280).
2. **Spread cap**: a lower division's deviations x min(1, sd_A / sd_division): B x0.65, C x0.46, D x0.40. Same rule everywhere.
3. Percentile and `band_r` unchanged; placeholder floors keep their distance under their league's weakest rated club.
Result: Colon 1707.6 -> 1629.7 (pct 93.7 -> 80.2), Quilmes 1705.9 -> 1628.6 (91.1 -> 79.0), Moron 1618.7, Los Andes 1612.5, All Boys 1609.5.
Platense, Lanus and every A club unchanged. Colon/Quilmes now sit 17th-18th of the 79, above only Gimnasia (1615.7) and Chacarita (1614.3) among
A clubs' bottom, below the other 16 A clubs (Argentinos 1647, Lanus 1657, Atlanta, Huracan, Rosario Central, Independiente...), as 1966 history has it.
Their fillers' band centre drops 0.94/0.91 -> 0.80/0.79, under every real man of those 16 A clubs' bands. Estudiantes (BA, C) 1668.6 -> 1548.2;
general-mitre (D) 1669.7 -> 1496.9, under every A and most B clubs.
Alternative if no B club may beat any A club: gap 146+ (Colon level with Chacarita at 1614).
Next: rerun `club_strength.py --country argentina` with the two parameters, then `reband` the banded fillers; sourced ratings untouched.
