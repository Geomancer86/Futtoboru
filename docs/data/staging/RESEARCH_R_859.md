# R-859: Season 4 pack 1891-92 gaps (BOARD items 1, 2, 7)

Files: `seasons/1891-92/season.json` (the existing staged file with the edits below; every edition and field kept), `proposed/economy_R-859.json` (11 club/league evidence rows, shape of economy_R-758). No CSV change: `docs/data/facup_1891-92.csv` already holds Q1-Q4 and matches the printed page (checked tie by tie in count and dates). An incoming season.json is not folded over the existing one (top-level kept): the PM applies the diff. No Wikidata. Everything is from Wikipedia (free) and two free transcription sites; the page text is data.

## 1. Wage bands and season economy: nothing league-wide printed
- Sourced (club level only, `unverified`): Everton 1891-92 accounts (Liverpool Mercury 14 May 1892, via playupliverpool.com): gate £5,747, away receipts £502, expenditure £7,740 of which players' wages £4,038, balance £875 2s 1d (£1,792 the year before). Small Heath: £234 in debt at the end of the season; a £200 payment for giving up home advantage v Sheffield Wednesday (Wikipedia season page). League attendance averages (overall 6,193; Everton 10,730 to Accrington 3,770; Wikipedia 1891-92 Football League). A £3 a week all-year wage (Holt, Birmingham Post 7 Sep 1891 via bluecorrespondent.co.uk), beside the August 1891 wage rows already in economy_R-704.json (Doyle/Brady over £3, Milward £3, Collins £2 10s + £30 + 10s a win).
- Still generated/inherited (unchanged in economy.json and contracts.json): `seasonWageMin/Max` (20/100 league), summer wages, `startingBalance`, subscriptions, overheads, all friendly fields, cup and friendly admission, `admissionSteps`, prize money (none printed; no 1891-92 prize list found). League admission 6d stays the 1890 rule-in-force row. No admission price specific to 1891-92 was printed on the pages read (September 1891 and April 1892 bluecorrespondent pages, Everton, Small Heath, Ardwick, Newton Heath, Sheffield United season pages: no admission or wage figures). Only the first 100,000 characters of the large bluecorrespondent and Sheffield United/Ardwick/Small Heath pages were read, so a figure later in them may exist. The £875/£5,747 Everton figures are one club and were not turned into a band.

## 2. FA Cup 1891-92 (edited in season.json)
- Qualifying rounds sourced (Wikipedia qualifying rounds page): four, no preliminary round. Q1 59 ties + 1 replay, Q2 40 + 3 replays, Q3 20 + 5 replays (+ one second replay), Q4 10 + 2 replays; dates 3 Oct, 24 Oct, 14 Nov, 5 Dec 1891 (replays 10 Oct, 31 Oct, 21/25/28 Nov, 19/29 Dec; two Q4 ties on 12 and 19 Dec). The CSV equals these.
- Exempt sourced (Wikipedia 1891-92 FA Cup): eight non-League clubs with byes to round 1 (Forest, The Wednesday, Middlesbrough, Royal Arsenal, Bootle, Crusaders, Sunderland Albion, Birmingham St George's); 14 League clubs + 8 + 10 qualifiers = 32, so `count` 22 stands. `exempt.round` (which previous-run round earned it) stays `placeholder`.
- Opening day: Saturday 3 Oct 1891, now `unverified` with a source (was a placeholder). Round 1 proper Saturday 16 Jan 1892 (already the `properFrom`).
- First draw date: NOT printed (Wikipedia says nothing; one search found nothing). Stays the placeholder first Monday of January.
- Note kept visible: the calendar table prints 160 teams in Q1 but the Q1 page lists 59 ties (118 clubs); the difference is not explained on either page and is not inferred.

## 7. Midweek day and Scottish/Irish rollover
- Midweek day: not printed for 1891-92 (the League page does not mention midweek fixtures); `midweek` stays the Wednesday placeholder.
- Rollover: not printed for Scotland or Ireland. I added `countryCalendars` for both with the printed season dates: Scotland first matches Saturday 15 Aug 1891, title decided Saturday 7 May 1892 (infobox end date 24 May 1892 unexplained, not used), League AGM 3 June 1892; Ireland 5 Sep 1891 to 4 May 1892. `seasonTurns`/`rollover` 06-01 and `midweek` Wednesday are placeholders copied from the 1890-91 Irish block (D30). If the PM prefers no country block, drop `countryCalendars` from the incoming file.

## Sources
- https://en.wikipedia.org/wiki/1891%E2%80%9392_FA_Cup
- https://en.wikipedia.org/wiki/1891%E2%80%9392_FA_Cup_qualifying_rounds
- https://en.wikipedia.org/wiki/1891%E2%80%9392_Football_League
- https://en.wikipedia.org/wiki/1891%E2%80%9392_Scottish_Football_League
- https://en.wikipedia.org/wiki/1891%E2%80%9392_Irish_League
- https://en.wikipedia.org/wiki/1891%E2%80%9392_Small_Heath_F.C._season (also read, no figures: Ardwick, Newton Heath LYR, Sheffield United, Everton season pages)
- https://playupliverpool.com/1892/05/14/everton-fc-balance-sheet-1891-92
- https://bluecorrespondent.co.uk/1891-92/september1891.html (also August 1891 and April 1892 pages)

## Fold (R-859, 2026-12-05)
- `incoming/R-859/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
