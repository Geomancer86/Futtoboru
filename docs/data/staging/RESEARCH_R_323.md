# R-323: Europe's other leagues + cup finals 2022-23 to 2024-25, Euro 2024 qualifying (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. Pages came through the fetch tool's small summariser (first 100,000 characters of each page, `offset` windows where a table lay later), so every figure is `unverified`. No people, clubs or squads added. Tables typed into scratch files (`.scratch/`, untracked) and rebuilt into events by a script that checks P = W+D+L, 3W+D less printed deductions = points, GF sum = GA sum, wins = losses, points in order (sums not applied to group/round tables; points rule not applied to halved tables); a flag is written into the note as printed, nothing inferred.

## Part 1: league seasons (42 events, all `press`, news-only, effects empty)
14 countries x 3 seasons (Switzerland, Austria, Denmark, Sweden and Norway as calendar years 2022-2024, Poland, Czech Republic, Slovakia, Croatia, Serbia, Romania, Hungary, Bulgaria, Cyprus). Champion in the id; full table(s) in the note (regular season plus championship/relegation rounds where the format splits, with the page's halving/carry-over statement; play-offs as printed).

Defects left as printed:
- Swiss Super League 2024-25: Zurich (53 points) printed below Luzern (52) on the page as read.
- Serbia 2022-23: Kolubara 6-point deduction is a page note; the regular-season row is 3W+D, the relegation-round row is 3W+D less 6 (entered as printed). Serbia 2024-25: Tekstilac Odzaci 6-point deduction the same way. Romania 2022-23: Hermannstadt "deposed with 9 points" (row shows 3W+D less 9).
- Cyprus 2022-23: AEL Limassol v Apollon Limassol declared unplayed (one match fewer for both).
- Slovakia, Serbia, Cyprus 2024-25: the page does not say whether round points were halved or carried over; the round totals equal 3W+D.
- Czech Republic 2024-25: the middle group table was unreadable (not staged). Czech 2022-23 European play-off bracket garbled (not staged).
- Slovak 2023-24 and 2024-25 effective dates are the last relegation play-off leg printed (the infobox gives only the regular-stage end).
- Every page was read only to character 100,000 (the page notes say how many characters were left unread).

## Part 2: national cup finals 2022-23 to 2024-25 (59 events, news-only)
Finals read from dedicated "YYYY ... final" pages (Italy, Spain, Germany, France, Netherlands, Portugal, Belgium: XIs, managers, captains, substitutes as printed, tied to clubs by managers, captains and scorers where the page headings were misplaced; the note says how) and from season pages with `offset` (the other countries: score, date, venue, attendance, referee, scorers as printed; no XIs, none printed). Sweden/Norway: Norway 2022 and 2023 editions (calendar-year naming).
Defects left as printed: France 2023 final blocks not tied to clubs by the page (tied by the five winner goals); Netherlands 2025 label conflicts with scorers/takers (tied by names); Belgium 2023 and Cyprus 2022-23 XIs not staged (no club tie printed); Serbia 2024-25 blocks not staged; Austria 2022-23 final printed as 30 April in the match box, 1 May in the schedule; Serbia 2023-24 21 or 23 May; Croatia 2023-24 final legs 15 and 22 May (calendar says 30 May).
NOT staged (page text cut before the final, or the final was not reached within the budget): 2022-23 Hungary, Turkey, Russia; 2023-24 Switzerland, Sweden, Hungary (a fragment with no teams), Greece, Turkey, Russia; 2024-25 Switzerland, Sweden, Hungary, Turkey, Russia; Norway 2024; Austria 2023-24 has the score only; Poland 2024-25 has the introduction's score only; Ukraine 2022-23 (the page is the 2023-24 edition). Greece 2023-24 final page text cut at the semi-finals; Greek, Turkish, Russian season pages run past 250,000 characters and the final sits beyond the 200,000 window.

## Part 3: Euro 2024 qualifying (11 events)
Groups A-J: every non-British match with date, score and venue city as printed (matches of England, Scotland, Wales, Northern Ireland, Republic of Ireland omitted and counted in the note); groups E, F, G, I, J (no British side) also carry the printed final table recomputed from the scores in code (all rows equal). Play-offs 2024: Path B (Israel-Iceland, Bosnia-Ukraine, Ukraine-Iceland), Path C (Georgia-Luxembourg, Greece-Kazakhstan, Georgia-Greece on penalties), Path A Poland-Estonia only. Group tables with a British side are not staged. Faroe Islands and Gibraltar are unknown scope countries (left out of `scope`, named in the notes). Group F: Belgium v Sweden (16 Oct 2023) abandoned at half-time, 1-1 confirmed as printed.
Pages read to 100,000 characters (groups H, I, J and the play-off page had 13,000-23,000 characters unread).

## Club names in the new events with no staged id (heuristic name match against clubs.json; no club records added)
Run a real alias check before writing records: AEL Limassol, Aris Limassol, Corvinul Hunedoara, FCSB (Steaua), Ferencvaros, Go Ahead Eagles, Hermannstadt, Kaiserslautern, Legia Warsaw, Lillestrom, Mjallby, Nantes, Omonia, Otelul Galati, Pafos, Rakow Czestochowa, Rapid Wien, Sepsi OSK, Sporting CP, TSV Hartberg, Union SG, Wolfsberg, plus Barcelona, Porto, Real Madrid (probably staged under another id). Every other club named in the league tables is also a candidate (not checked).

## Next
1. R-323b: the cup finals not reached (list above), with `offset` windows 200,000-280,000 for Greece, Turkey, Russia, Hungary, Sweden.
2. Club records for champions and cup winners 2022-25 after an alias check; Euro 2024 qualifying Path A and the groups with a British side (matches without British clubs are done).
3. Cup finals 2024-25 XIs for the countries without dedicated pages (dedicated "YYYY ... final" pages exist for some, e.g. Swiss, Austrian, Danish, Svenska Cupen finals).

## Fold (R-323, 2026-12-03)
- `incoming/R-323/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 112 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
