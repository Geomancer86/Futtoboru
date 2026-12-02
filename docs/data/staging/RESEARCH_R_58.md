# R-58 research: era rules and authority events 1892-1900

Model: Sonnet 5.5. 17 new news-only events in `era/events.json` (no effects: core already carries every parameter that fits). `python tools/data/validate_staging.py --incoming R-58` gives 0 errors. Summary for designers: `proposed/rules_timeline.md`. Core untouched; no overlap with core or staging ids.

## Sources used
nachspielzeiten.de law-history pages (Laws 1, 3, 5, 7, 11, 12, 13, 14; each entry cites IFAB/FA/SFA proposer), Wikipedia (Penalty kick, Football League, Association Footballers' Union, Retain and transfer system), spartacus-educational.com Fwages, the1888letter.com, leicestershirefootballarchive.com.

## Findings and disagreements
- Maximum wage: Wikipedia AFU page says the FA statute dates from 1900 (Stoke's urging, removed 1904) and the League introduced the 4 pound cap and abolished bonuses in 1901; Spartacus says the FA AGM set it, effective 1901-02. Marked `disputed`; core `league-1901-maximum-wage` stays the parameter event.
- Signing-on fee ban: no source states one. Only Southern League clubs offering signing-on fees up to 100 pounds (Spartacus). Not staged.
- "1894 referee's sole authority / umpires become linesmen": the nachspielzeiten Law 5 history has no 1894 entry (1891 referee introduced, 1893 decision final, 1895 full power, 1896, 1897, 1898 time). Linesmen are in core 1891. IFAB highlights page mentions 1894 only as an offside change, unconfirmed (nachspielzeiten Law 11 has nothing 1891-1906).
- Meeting days of the 1893-1900 IFAB meetings not found; June 1 used with `dateCertainty: month` (1892: 13 Jun from R-05).
- Retain-and-transfer start 1893-94 (season) is in core.

## Effect proposals (not added)
- Baseline `rules.directFreeKicks=false` may be wrong for 1888-96: nachspielzeiten says the 1896 change banned goals direct from free kicks, implying they were allowed before. Core `ifab-1903-direct-free-kicks` sets it true again. Designers should check what the 1903 change was (indirect to direct for fouls) and whether the baseline should be true.
- Possible new parameters: `league.annualWageCap` (140 pounds, 1893, unverified), `rules.bonusesAllowed` (false from 1901-09), `ground.pitchLengthMaxYd` (200 to 130 in 1897), `rules.penaltyMustBeForward` (1896).

## Gaps (do not retry)
- Wikipedia "History of the Laws of the Game" is a 404; theifab-history.netlify.app has no dated entries.
- playupliverpool.com 1900/1901 AGM pages returned HTTP 429 (not retried around); FA AGM date May 1900 is from a search summary only.
- FA 1891 professional-registration update: nothing found beyond the 1885 rules (staged by R-12).

## Next ideas
1. League AGM minutes 1893-1901 via Papers Past / Welsh Newspapers (maximum wage, bonuses, signing-on vote and day).
2. Wikisource "Laws of the Game" 1892-1900 texts to fix IFAB meeting dates and Law 13 free-kick history.
3. AFU 1898-1901 (Bell, Cameron, Saer) officials and the Southern League defection.

## Fold (R-58, 2026-12-01)
- `incoming/R-58/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `era/events.json`: 17 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
