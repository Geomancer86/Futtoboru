# RB3-ENG66-75-GOALS: English League scoring 1966-67 to 1974-75 (D91)

Data: `eng_goals_1966-75_RB3-ENG66-75-GOALS.csv`, 36 rows (9 seasons x 4 divisions), all `verified`.
Method: RSSSF `engpaul/FLA/<season>.html` prints every club's home and away W/D/L/F/A; summed per division. Matches
and goals then agree with the Wikipedia season page infobox for all 36 divisions (second source). Sum of home goals
against equals sum of away goals for, a built-in check. One quirk: 1973-74 Fourth shows 551 matches in the RSSSF rows
(Wikipedia 552, goals identical); the CSV uses 552.

Goals a game by season (First / Second / Third / Fourth):
- 1966-67: 3.00 / 2.95 / 2.98 / 2.72
- 1967-68: 3.03 / 2.82 / 2.77 / 2.69
- 1968-69: 2.63 / 2.57 / 2.58 / 2.49
- 1969-70: 2.62 / 2.61 / 2.65 / 2.65
- 1970-71: 2.36 / 2.47 / 2.49 / 2.77
- 1971-72: 2.51 / 2.58 / 2.55 / 2.71
- 1972-73: 2.51 / 2.50 / 2.48 / 2.44
- 1973-74: 2.40 / 2.39 / 2.47 / 2.47
- 1974-75: 2.63 / 2.24 / 2.59 / 2.55

Period means (match-weighted), goals a game; home win / draw / away win share:
- 1966-70 First: 2.82; 49.5 / 27.3 / 23.3 %. All four divisions: 2.73; 51.0 / 27.3 / 21.8 %.
- 1971-75 (1970-71 to 1974-75) First: 2.48; 49.0 / 28.9 / 22.2 %. All four: 2.51; 50.6 / 28.5 / 20.9 %.
- Drops: 1967-68 3.03 to 1968-69 2.63 (First); 1970-71 First is the low, 2.36.

Proposed bands (placeholder bands become sourced; keep drift room of about 0.15 each side):
- England 1966-70, First Division gpg 2.65-3.00 (season range 2.62-3.03, mean 2.82); all divisions 2.55-2.90 (mean 2.73).
  Home wins 47-53 %, draws 24-31 %, away wins 19-25 %.
- England 1971-75, First Division gpg 2.35-2.65 (season range 2.36-2.63, mean 2.48); all divisions 2.40-2.65 (mean 2.51).
  Home wins 47-53 %, draws 26-31 %, away wins 18-24 %.
- Existing unsourced bands 2.6-3.1 and 2.35-2.85 are too wide at the top: the engine's 3.2 is about 0.4-0.7 too high.
- Dated `era/scoring.json` rows: split at 1968-69 rather than 1970, since the step down is 1968-69 (2.6, not 3.0). Suggest
  a 1966-68 row (target ~2.9 a game) and a 1968-75 row (target ~2.5); the `goals` factor is for CAL to tune, not set here.
- Draw share rises from 23-25 % (1966-68) to 27-32 % (1968-75), against the 1965-66 band of 22-28 %.
