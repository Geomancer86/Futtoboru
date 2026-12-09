# R-308: European leagues 2018-19 to 2021-22, cup finals, Euro 2020 qualifying (lane, 2026-12-03)

Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. English Wikipedia pages read through the fetch tool's small summariser (first 100,000 characters of each page, windows with `offset` where the table lay later), so every figure is `unverified`. No people, clubs or squads added. Tables were typed into scratch files and rebuilt into events by a script that checks P = W+D+L, 3W+D less printed deductions = points, GF sum = GA sum, wins = losses, points in order (sums not applied to group/round/cumulative tables; points rule not applied to halved/carried-over tables); a flag is written into the note as printed, nothing inferred.

## Counts (incoming/R-308/era/events.json): all `press`, news-only, effects empty
210 events: 100 league-season events (25 countries x 4 seasons; Sweden/Norway calendar years 2018-2021), 98 national cup finals (44 for Italy, Spain, Germany, France, Netherlands, Portugal, Belgium, Greece, Turkey, Russia, Ukraine; 54 for the other 14 countries), 12 Euro 2020 qualifying events (groups A-J, play-offs, group-stage dates). XIs only where the page tied each XI to its club (manager, captain, scorer); otherwise the note says why none is staged.
Sub-lane typing: leagues Switzerland..Cyprus and cups/qualifying were read by sub-agents under the same rules; I re-ran every table through the checker.

## Defects left as printed
- Russia 2018-19: sum of goals for 543 != goals against 542 on the page as read.
- Ligue 1 2019-20: Angers (28 played, 39 points) is printed below Strasbourg (27 played, 38 points); the season was ended early with unequal matches played.
- Eredivisie 2019-20: title not awarded; Ukraine 2021-22: title not awarded, standings printed as of 12 December 2021.
- Turkey 2019-20 and 2020-21: the part of the page read prints no last-match date, so the effective date is a year placeholder (31 Dec).
- Russia 2018-19: month placeholder (31 May 2019).
- Other sub-lane notes (halved points, conflicts between infobox and body dates) are in each event's note.

- Cups not played: Netherlands 2019-20 (cancelled, news line dated 24 Apr 2020 as printed), Ukraine 2021-22 (abandoned 26 Apr 2022), Norway 2020 (cancelled, noted in the 2021 event), Cyprus 2019-20 (abandoned 15 May 2020, no event). Coupe de France 2019-20 final is printed 24 July 2020 (the brief's 31 July is not on the page). Turkey Cup 2020-21 final taken from the Besiktas season page (both URLs listed). Euro qualifying events are dated 19 Nov 2019 (end of the matchday window, not a match date); matches of England, Scotland, Wales, Northern Ireland and the Republic of Ireland omitted; unknown scope countries (northern-ireland, republic-of-ireland, gibraltar, faroe-islands) are in the notes only.
- Sweden 2019-20 XI club tie is ambiguous (headings over kit images): check before use. Poland finals 2018-21 have no XIs (headings ambiguous). Slovakia 2018-19 dedicated final page not opened.
- Austria 2019-20: LASK deduction written as 12 (matches the table; the page later says the punishment was reduced to 4). Romania 2021-22 Academica Clinceni play-out row prints -43.

## Not done / source ceiling
- League pages were read only to character 100,000 (a few later windows); footnotes beyond may be missed.
- Greece 2019-20 relegation play-out table not read.

## Club names in the tables with no staged id (heuristic; no club records added)
Not checked against clubs.json in this lane; run a real alias check before writing records. Every club named in the league tables and finals of these events is a candidate.

## Next
1. Club records for champions and cup winners of the 25 countries 2018-22 after an alias check.
2. Euro 2020 qualifying scorers and dates; 2022 World Cup qualifying (UEFA) non-British groups.
3. Champions and cup winners 2010-14.

## Fold (R-308, 2026-12-03)
- `incoming/R-308/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 210 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
