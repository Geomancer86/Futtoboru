# R-497 (PACK A): attendance and dates from stevesfootballstats.uk, 1893-94 to 1897-98

Files changed: `docs/data/results_1893-94_second.csv`, `1894-95_second`, `1895-96_second`, `1896-97_second` (date, attendance, source cells only).
Empty cells before: dates 147-ish undated League rows (first + second) and 1,496 empty crowds in League files; FA Cup files: dates empty only in qualifying rounds (+6 in 1896-97), crowds empty except finals.

## New URL forms found (via /english_league_champions_season_by_season.html and /fa_cup_results.html)
- Second Division pages exist (R-483 found them 404 under the First Division name): `division_two_1893-94.html`, `division_two_1894-95.html`, `division_two_1895-96.html`, `division_two_1896-97.html`. Each match line: date, home, score, away, crowd, ground.
- No page for 1897-98 Second Division, 1897-98 First Division or the 1897-98 FA Cup (all 404 under division_two_/football_league_division_one_/football_league_/division_one_/fa_cup_ names; the index lists them as plain text, no href).
- `fa_cup_results.html` is a season index (1871-72 to 1896-97) plus an external OneDrive link; `fa_cup_final_results.html` prints the five finals (crowds equal the CSV). No club pages exist on the site (`club_records.html` is a records page).
- The fetch tool truncates long pages: `division_two_1894-95` and `1895-96` stop at 23 Mar 1895 and 16 Mar 1896, `division_two_1896-97` has 1896-97 matches only from 1 Sep to 26 Dec 1896 (the later text of that page is other material); late-season matches could not be read.

## Cells filled (fetch tool, a row only where home, away and score match the CSV; crowd only where the CSV cell was empty and the page prints one; date only where the CSV cell was empty)
| File | Crowds added | Dates added | Empty after (date / crowd) |
|---|---|---|---|
| results_1893-94_second | 192 | 1 | 0 / 18 (page prints no crowd) |
| results_1894-95_second | 182 | 18 | 2 / 58 (page ends 23 Mar 1895) |
| results_1895-96_second | 185 | 24 | 6 / 55 (page ends 16 Mar 1896) |
| results_1896-97_second | 118 | 4 | 8 / 122 (page has Sep-Dec 1896 only) |
| results_1897-98_second | 0 | 0 | 5 / 240 (no page) |
| results_1893-94_first .. 1897-98_first | 0 | 0 | unchanged (see below) |
| facup_1893-94 .. 1897-98 | 0 | 0 | unchanged (see below) |
Total: 677 crowds, 47 dates. Source cell gets ` att:<url>` / ` date:<url>` appended (original text kept).

## First Division files (nothing filled)
- 1893-94 and 1894-95 first: the pages do not print the matches of 1-13 Jan 1894, 5-12 Mar 1894 or April 1895 (re-read with offsets); every empty-crowd row is one of those. 1895-96 first: page stops at 3 Apr 1896; the Feb matches the CSV dates 22 Feb are printed on 21 Feb 1896 (a Friday; Wikipedia and footballsite print Sat 22 Feb), so the dates differ and no crowd is taken: Aston Villa 5-2 Stoke 15,000, Bolton 4-1 Small Heath 8,000, Burnley 3-1 Wolves 12,000, Preston 6-0 Forest 4,000 are printed there. The undated 1895-96 rows (Blackburn 0-2 Derby, WBA 1-0 Sheffield United, Wednesday 1-3 Bury) carry the same 21 Feb date and were not used. Nov 1895 Sheffield United 1-2 Everton and Sunderland 3-0 Everton: page prints other results (as R-483 listed).
- 1897-98 first: no page. 1896-97 first Sheffield United v Preston: score differs (R-483).

## FA Cup files (nothing filled)
- 1893-94, 1894-95, 1895-96: qualifying rounds print no dates; only the final prints a crowd (37,000; 42,560; 48,836 = CSV). 1893-94 rounds from R1 print dates (CSV already has them).
- 1896-97: all played matches print dates; the 6 undated CSV rows are exactly the page's walkover/scratched/undated entries (and 1st Scots Guards 2-1 Windsor & Eton, which has no date on the page). Final 65.891 on `fa_cup_final_results` = 65891 CSV.
- 1897-98: no season page; the final (62,017) equals the CSV.

## Differences from filled cells (never changed)
- 1893-94 second: Woolwich Arsenal 3-1 Grimsby CSV 1893-09-25, site 23 Sep (the page lists it between 25 Sep rows); Grimsby 0-0 Newcastle CSV 1894-03-24, site 14 Apr 1894 (agrees with the footballsite Grimsby page of R-483); Ardwick 2-3 Newcastle CSV 1893-10-23, site 21 Oct. Crowd of these three rows left empty (date differs).
- 1894-95 second: Leicester 2-1 Port Vale CSV 1895-03-26, site 23 Mar (agrees with footballsite of R-483); crowd left empty.
- 1896-97 second: Notts County 3-1 Newcastle CSV 1896-09-17, site 19 Sep (agrees with the two footballsite pages of R-483); crowd left empty.
- Burton Swifts 7-0 Ironopolis (R-483 left undated): the page prints 17 Mar 1894, matching the Burton page; row was already dated by the CSV or filled as above.
- Page matches with no equal CSV row: 1894-95 second Newcastle 0-3 Grimsby (15 Sep 1894), Bury 4-1 Burslem Port Vale (10 Nov 1894), Grimsby 4-1 Newcastle (1 Dec 1894); 1895-96 second Crewe v Newton Heath 0-4 (28 Sep 1895), Burton Wanderers 2-0 Loughborough (20 Jan 1896). Not used.
- Typos on the pages read as the club: "Middlesborugh", "Crewe Alexanda", "Livepool", "Lougborough", "Loughbroough". Crowds printed `11.000` (Leicester 2-3 Newton Heath, 22 Sep 1894) and `5.000` (Leicester 3-1 Manchester City, 16 Mar 1895) were read as 11,000 and 5,000 (the printed digits). The fetch tool summarises the page; every filled row was matched to the CSV on teams and score in code, which rules out misread rows.

## Checks in code
`.scratch/verify.py` row by row against HEAD: 0 other-column changes, every changed date/crowd was empty before, source only appended; no row added or removed. `validate_staging.py --pack-ready` output for 1893-94..1897-98 identical before and after. `python tools/data/validate.py`: 0 errors (PLACEHOLDERS.md side effect reverted); `pytest -q tools/data -k "results or csv or facup or pack_ready"`: 28 passed.

## Next
- Second Division late-season crowds/dates (Mar-Apr 1895, 1896, Jan-Apr 1897) need another source; 1897-98 both divisions have no stevesfootballstats page.

## Fold (R-497, 2026-12-04)
- `incoming/R-497/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
