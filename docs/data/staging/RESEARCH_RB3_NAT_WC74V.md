# RB3-NAT-WC74V: World Cup 1974-86 and Copa America 1975-89 against NAT-D-ED74

Checked `origin/b3/NAT-D-ED74` (editions.json, competitions.json) against en/es Wikipedia tournament and
qualification pages (RSSSF not reachable by the fetch tool; two Wikipedia languages used as the second read for the
Copa dates). Detail: `intl_editions_1974-89_RB3-NAT-WC74V.csv` (73 rows, 17 "no").

## Confirmed (no change)
- World Cup hosts, opening and final days for 1974 (13 Jun-7 Jul), 1978 (1-25 Jun), 1982 (13 Jun-11 Jul), 1986 (31 May-29 Jun).
- Sides and group counts (16/4, 16/4, 24/6, 24/6) and 2 points for a win.
- Slot counts per confederation in editions.json: 1974 UEFA 9 / CONMEBOL 4 / 1+1+1; 1978 10 / 3 / 1+1+1; 1982 14 / 4 / 2+2+2;
  1986 14 / 4 / 2+2+2 (counting hosts and holders inside their confederation).
- Every UEFA and CONMEBOL qualifier group stored for 1974, 1978 and 1982 is a correct subset of the real group
  (modelled sides only); 1974 Chile via the USSR walkover, 1978 Brazil and Peru, Hungary over Bolivia.
- Copa host 1987 Argentina, 1989 Brazil, no fixed host 1975/79/83; 1989 opens 1 Jul, closes 16 Jul; 1975 closes 28 Oct; 1987 closes 12 Jul.

## Fix list for NAT-D-ED74
1. **World Cup stages, 1974 and 1978:** `format` stages are `group, quarter-final, semi-final, final`. Real: first round
   (4 groups of 4), then a **second group stage** (2 groups of 4), group winners play the final (third-place match too).
   Use `group, second-group, final`. (1982 `group, second-group, semi-final, final` and 1986 round-of-16 are right.)
2. **tieBreaks, 1974, 1978, 1982, 1986:** `goal-average` is wrong; FIFA used **goal difference** (then goals scored, lots).
   `goal-average` stays correct for 1970 and before.
3. **Copa America dates:**
   - 1975 opens **1975-07-17** (Chile 1-1 Peru), not 08-03.
   - 1979 closes **1979-12-11** (play-off at Amalfitani, Buenos Aires), not 12-05 (opens 07-18 is right).
   - 1983 closes **1983-11-04** (Brazil 1-1 Uruguay, Salvador; final legs 27 Oct and 4 Nov), not 10-16 (opens 08-10 is right).
   - 1987 opens **1987-06-27** (Argentina 1-1 Peru), not 06-25.
4. **Copa America sides and format:** every edition is stored as `sides 5` / one round robin; `editions.json` qualifying says 10, so the
   two disagree. Real, all 10 CONMEBOL sides:
   - 1975: 3 groups of 3, home and away (A ARG/BRA/VEN, B BOL/CHI/PER, C COL/ECU/PAR); group winners + holder Uruguay to home-and-away semis.
   - 1979: 3 groups of 3 home and away (A CHI/COL/VEN, B ARG/BOL/BRA, C ECU/PAR/URU); holder Peru bye; semis Peru-Chile, Paraguay-Brazil;
     final home and away, tie decided by a third match on neutral ground.
   - 1983: 3 groups of 3 home and away; holder Paraguay bye; semis Peru-Uruguay, Paraguay-Brazil (Brazil on a draw of lots); two-leg final.
   - 1987: host Argentina, 3 groups of 3, single round robin, holder Uruguay bye, semi-finals, third place, final.
   - 1989: host Brazil, **2 groups of 5**, top two of each to a final round-robin of four.
   Semi-final pairing/seeding rule is not stated by en/es Wikipedia (leave `placeholder`).
5. **1986 qualifier groups:** none stored. Real: UEFA 7 groups (see CSV), Belgium beat the Netherlands in the UEFA play-off, Scotland beat
   Australia (OFC); CONMEBOL G1 ARG/PER/COL/VEN, G2 URU/CHI/ECU, G3 BRA/PAR/BOL with the final play-off won by Paraguay.
6. **Note text:** the "(not re-read)" and "closing day not re-read" notes can go once 1-4 land; confidence for the verified dates may move
   from `placeholder` to `sourced`. 1982 UEFA group 7 on en wiki is internally inconsistent (East Germany shown to advance, Poland
   qualified); Poland is correct (known result).

Not checked: RSSSF tables, FIFA pages (not reachable); Argentina staged ARG research was not needed for these facts.
