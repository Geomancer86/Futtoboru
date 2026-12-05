# R-558 (PACK C, D56): national-side and showpiece events 1905-15

Branch `ws/R-R-558`, 2026-12-04. Fetch tool only; sources English Wikipedia pages and RSSSF. Pages were read by a small summarising model, so every event is `unverified`. Staged and core events 1905-15 were listed by script per competition before writing; nothing with the same date and teams was added.

## Per competition: found / staged / corrected / gaps
- British Home Championship 1905-14: all 60 matches already staged (6 per year, with date, venue, attendance, scorers, XIs). 1915: none played. Found 0 / staged 0 / corrected 0 / gaps none.
- England amateur internationals: the staged ones were only foreign opponents (Germany, France, Belgium, Netherlands, Denmark, Sweden). Staged now 18 vs Ireland, Wales, Switzerland and Bruges (date, venue, score from the Wikipedia results table of the England amateur team; no crowd, scorers or XI). Not staged: the 21 Sep 1906 professionals v amateurs trial (not an international), the cancelled Denmark 7/9 May 1910 pair, and any 1914-15 row after 10 Jun 1914 (the 12 Jun 1914 row was cut off on the page; the table beyond offset 200000 held none). Staged 1910-05-05 Denmark 2-1 agrees with the table (the page prose says "1-2", unresolved wording).
- FA Amateur Cup finals 1905-15: 10 finals staged (replays mentioned in notes), season only. The Wikipedia lists print no day, crowd or referee; no free page read gave one (season pages 404). Dates are year placeholders (1 April of the final's year).
- FA Charity Shield 1908-14: 1908 first match, 1908 replay, 1910, 1911, 1912, 1913 already staged; 1909 (28 Apr 1909, Stamford Bridge, 7,000, Newcastle 2-0 Northampton) staged now. 1908 replay page gives 29 Aug 1908, 50,000, 4-0: matches the staged date. No 1914 Shield (page 404, none staged). The staged 1908 year-only summary event stays as is.
- Scottish Qualifying Cup finals: 10 already staged with scores but season placeholder dates (1 Dec). No free page read prints a final date or venue (RSSSF, Wikipedia pages), so no correction rows. Wikipedia 1908-09 Scottish season page agrees with Vale of Leven 5-2 Brechin.
- Scottish Consolation Cup finals 1908-14: 7 staged (RSSSF year label; the 1909 winner appears under 1908-09 on Wikipedia, so the label is not clearly a season start). Three scores are two-leg-looking cells ("1:4 v 1:2") that the page does not explain: noted, not read as a result.
- Welsh Amateur Cup finals 1905-14: 9 staged (season, winner, score, runner-up, venue as listed); 1914-15 not played per page.
- Irish Intermediate Cup 1905-15: 10 winners staged (winner only; second elevens listed as printed). Irish Junior and Steel and Sons Cup: no free page read lists them. Irish Cup 1905-15 already staged.
- No clubs, people or grounds created or linked: no page read ties name, town and era to a staged club id.

## Gaps
- Dates for Amateur Cup, Qualifying/Consolation, Welsh and Irish cup finals; attendance and scorers for amateur internationals; England amateur matches after 10 Jun 1914.

## Next
1. A free newspaper-transcription or club-history page with 1905-15 Amateur Cup final days and crowds (Wikipedia season pages for the Amateur Cup do not exist).
2. Wikipedia "N-M Scottish football" season pages 1905-15 for Qualifying/Consolation dates.
3. Per-match pages for England amateur internationals (scorers, XIs) from a free source.

## Fold (R-558, 2026-12-04)
- `incoming/R-558/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
