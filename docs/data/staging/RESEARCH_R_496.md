# R-496 research: attendance fill from stevesfootballstats.uk (1888-93)

Source: stevesfootballstats.uk season pages `football_league_1889-90.html`, `football_league_1890-91.html`, `football_league_1891-92.html`, `football_league_division_two_1892-93.html`, `fa_cup_1888-89.html` .. `fa_cup_1892-93.html` (fetch tool, one page at a time). Caveat as in R-493: not proven independent of the Wikipedia season pages. The fetch tool summarises pages with a small model, so rows were matched only where home team, away team, score and date all agree with the CSV row (checked in code, `.scratch/apply.py`); no row was matched on a looser key.

Check in code (`.scratch/check.py`, against origin/research): only `attendance` and `source` cells changed; every changed attendance cell was empty before; every changed source cell is the old text + ` att:<url>`; row counts and headers equal.

## Counts (empty attendance cells before -> filled)
| File | Empty before | Filled | Left empty | Why left empty |
|---|---|---|---|---|
| results_1889-90 | 45 | 43 | 2 | site prints no crowd: 1890-03-01 Burnley 7-0 Bolton, 1890-03-17 Bolton 2-2 Burnley |
| results_1890-91 | 60 | 60 | 0 | |
| results_1891-92 | 1 | 1 | 0 | 1892-04-02 Bolton 1-2 Aston Villa = 10,000 (the CSV has 182 rows, the page 178; 4 CSV rows have no page row) |
| results_1892-93_second | 17 | 0 | 17 | the page prints no crowd for exactly these 17 matches (all Burton Swifts / Northwich / Crewe etc. rows); 112 filled cells equal the page, 0 differ |
| facup_1888-89 | 147 | 0 | 147 | page prints a crowd only for the final (27,000 = CSV) |
| facup_1889-90 | 146 | 0 | 146 | final only (20,000 = CSV) |
| facup_1890-91 | 158 | 0 | 158 | final only (23,000 = CSV) |
| facup_1891-92 | 167 | 0 | 167 | final only (32,810 = CSV) |
| facup_1892-93 | 189 | 0 | 189 | final only (45,067 = CSV) |
Total filled: 104. Qualifying and proper rounds of the cup pages print no crowd (1888-89 page read in full; the other four were asked for every printed crowd and returned the final alone).

## Filled cells where the site prints a different figure (CSV kept, not changed)
Columns: date, home, away, score, CSV crowd, stevesfootballstats crowd.

### results_1889-90 (33)
| date | home | away | score | CSV | site |
|---|---|---|---|---|---|
| 1889-09-14 | aston-villa | notts-county | 1-1 | 4500 | 6500 |
| 1889-09-14 | derby-county | west-bromwich-albion | 3-1 | 6000 | 4000 |
| 1889-09-14 | preston-north-end | stoke | 10-0 | 7000 | 9000 |
| 1889-09-28 | derby-county | notts-county | 2-0 | 2500 | 4000 |
| 1889-09-28 | west-bromwich-albion | aston-villa | 3-0 | 10122 | 8000 |
| 1889-10-05 | derby-county | everton | 2-2 | 2500 | 3000 |
| 1889-10-05 | notts-county | stoke | 3-1 | 3500 | 3000 |
| 1889-10-12 | accrington | notts-county | 1-8 | 3000 | 1500 |
| 1889-10-12 | wolverhampton-wanderers | stoke | 2-2 | 3800 | 1000 |
| 1889-10-19 | stoke | bolton-wanderers | 0-1 | 3500 | 3000 |
| 1889-10-26 | blackburn-rovers | burnley | 7-1 | 4000 | 2000 |
| 1889-10-26 | bolton-wanderers | notts-county | 0-4 | 3500 | 5000 |
| 1889-10-26 | everton | accrington | 2-2 | 8000 | 9000 |
| 1889-11-02 | everton | stoke | 8-0 | 7500 | 12000 |
| 1889-11-09 | notts-county | aston-villa | 1-1 | 5500 | 4000 |
| 1889-11-09 | stoke | everton | 1-2 | 1500 | 3000 |
| 1889-11-16 | blackburn-rovers | notts-county | 9-1 | 5000 | 6000 |
| 1889-11-30 | blackburn-rovers | west-bromwich-albion | 5-0 | 6600 | 1000 |
| 1889-12-14 | notts-county | wolverhampton-wanderers | 0-2 | 2000 | 3000 |
| 1889-12-21 | notts-county | derby-county | 3-1 | 1500 | 3000 |
| 1889-12-28 | blackburn-rovers | everton | 2-4 | 12000 | 10000 |
| 1889-12-28 | wolverhampton-wanderers | west-bromwich-albion | 1-1 | 8500 | 6000 |
| 1890-01-04 | blackburn-rovers | stoke | 8-0 | 4000 | 2000 |
| 1890-01-04 | west-bromwich-albion | notts-county | 4-2 | 4700 | 1500 |
| 1890-01-11 | notts-county | bolton-wanderers | 3-5 | 2000 | 4000 |
| 1890-02-08 | accrington | west-bromwich-albion | 0-0 | 2100 | 2000 |
| 1890-02-18 | notts-county | blackburn-rovers | 1-1 | 2500 | 4000 |
| 1890-02-22 | accrington | everton | 5-3 | 6000 | 5000 |
| 1890-03-01 | preston-north-end | notts-county | 4-3 | 7000 | 3000 |
| 1890-03-01 | stoke | accrington | 7-1 | 2500 | 2000 |
| 1890-03-08 | everton | west-bromwich-albion | 5-1 | 8400 | 10000 |
| 1890-03-13 | notts-county | accrington | 3-1 | 4000 | 2000 |
| 1890-03-15 | everton | derby-county | 3-0 | 12000 | 10000 |

### results_1890-91 (33)
| date | home | away | score | CSV | site |
|---|---|---|---|---|---|
| 1890-09-06 | accrington | burnley | 1-1 | 8000 | 7000 |
| 1890-09-06 | west-bromwich-albion | everton | 1-4 | 5600 | 3000 |
| 1890-09-13 | everton | wolverhampton-wanderers | 5-0 | 8000 | 10000 |
| 1890-09-13 | preston-north-end | west-bromwich-albion | 3-0 | 8500 | 5000 |
| 1890-09-20 | west-bromwich-albion | sunderland | 0-4 | 8537 | 7000 |
| 1890-09-27 | aston-villa | west-bromwich-albion | 0-4 | 12000 | 8000 |
| 1890-10-04 | everton | derby-county | 7-0 | 12000 | 5000 |
| 1890-10-04 | west-bromwich-albion | burnley | 3-1 | 6000 | 3000 |
| 1890-10-11 | aston-villa | everton | 2-2 | 5000 | 12000 |
| 1890-10-11 | blackburn-rovers | sunderland | 3-2 | 10000 | 8000 |
| 1890-10-11 | burnley | bolton-wanderers | 1-2 | 7500 | 7000 |
| 1890-10-11 | notts-county | west-bromwich-albion | 3-2 | 4900 | 8000 |
| 1890-10-18 | sunderland | accrington | 2-2 | 4000 | 5000 |
| 1890-10-25 | bolton-wanderers | sunderland | 2-5 | 4000 | 5000 |
| 1890-10-25 | everton | west-bromwich-albion | 2-3 | 9200 | 8000 |
| 1890-11-01 | sunderland | blackburn-rovers | 3-1 | 14000 | 12000 |
| 1890-11-08 | blackburn-rovers | everton | 2-1 | 15000 | 10000 |
| 1890-11-15 | everton | sunderland | 1-0 | 12000 | 15000 |
| 1890-11-22 | blackburn-rovers | burnley | 5-2 | 4000 | 3000 |
| 1890-11-22 | derby-county | west-bromwich-albion | 3-1 | 4000 | 2000 |
| 1890-12-06 | burnley | west-bromwich-albion | 5-4 | 5500 | 7000 |
| 1890-12-06 | wolverhampton-wanderers | everton | 0-1 | 6500 | 8000 |
| 1890-12-13 | derby-county | everton | 2-6 | 4000 | 3000 |
| 1890-12-15 | notts-county | sunderland | 2-1 | 2000 | 8000 |
| 1890-12-20 | burnley | notts-county | 0-1 | 4500 | 5000 |
| 1890-12-26 | everton | accrington | 3-2 | 14000 | 16000 |
| 1891-01-01 | everton | aston-villa | 5-0 | 9000 | 10000 |
| 1891-01-03 | everton | notts-county | 4-2 | 12000 | 13000 |
| 1891-02-21 | preston-north-end | sunderland | 0-0 | 3500 | 15000 |
| 1891-03-07 | burnley | preston-north-end | 6-2 | 7000 | 6000 |
| 1891-03-14 | bolton-wanderers | west-bromwich-albion | 7-1 | 5200 | 4000 |
| 1891-03-14 | sunderland | preston-north-end | 3-0 | 5000 | 4000 |
| 1891-03-21 | bolton-wanderers | burnley | 1-0 | 4500 | 6000 |

### results_1891-92, results_1892-93_second, all facup files: no differing figure.

R-493's still-open crowd conflicts (Everton v Notts 1891-01-03, WBA v Sunderland 1890-09-20, WBA v Notts 1890-01-04) appear in the lists above (12000 v 13000, 8537 v 7000, 4700 v 1500); the CSV is unchanged.

## Fold (R-496, 2026-12-04)
- `incoming/R-496/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
