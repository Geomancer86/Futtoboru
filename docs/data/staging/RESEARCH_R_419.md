# R-419 (1888-93 FACTS, D57): Blue Correspondent read finished, Geary date settled

Fetch tool only, 100,000-character offsets, bluecorrespondent.co.uk. The pages transcribe the Liverpool and away-town papers for **Everton's matches only**
(see RESEARCH_R_416.md): every count below is a floor of Everton games, not of the League.

## Pages and offsets read (page length in characters)
- 1891-92 September 424033: 200000-end (3 chunks). October 405370: 200000-end (3 chunks). December 244597: 0-end (3 chunks).
- 1891-92 January 363821: 0-end (4 chunks). February 280906: 0-end (3 chunks; the last chunk 200000-280906 read). March 234141: 0-end (3 chunks). April 242334: 0-end (3 chunks).
- May pages: 1888-89 119099 (0-end), 1889-90 127137 (0-end), 1890-91 81983 (0-end), 1891-92 65939 (0-end), 1892-93 82516 (0-end).
- Not re-read: 1891-92 Nov (R-416), the 1891-92 Sep/Oct first 200k (R-416), all of 1892-93 except May.

## Geary penalty at Bolton: settled, 29 Oct 1892
The October 1892 page prints the Bolton Wanderers 4 Everton 1 match under the Cricket and Football Field and Lancashire Evening Post headings "Saturday 29 October 1892"
and the Mercury and Athletic News of Monday 31 Oct ("on Saturday"). Quotes: Field 'Geary took the kick, but what a failure!'; Evening Post 'this player shot yards wide';
Mercury 'who made a mull of it, missing the kick'; Athletic News 'sent the ball some yards wide'. On Sat 5 Nov 1892 the November page has Derby County 1 Everton 6.
The 5 Nov event (press-1892-penalty-bolton-everton-geary-missed) is the wrong date; `proposed/staging_corrections.json` moves it to 29 Oct (announced, effective, notes; `old` copied from the staged file).
After the correction the two Bolton events are the same incident: the PM may drop the older id and keep `press-1892-penalty-bolton-everton-geary-missed-29-oct` (it carries the gate figures).
Caveat: the November page also prints Field/Evening Post Bolton items under 5 Nov headings; that heading date is the issue date of a later printing, not the match day.

## Events (102 new, newsOnly, confidence unverified)
| Season | gate rows | penalties | sendings-off | weather/ground | League/FA rulings | club meetings, finance |
|---|---|---|---|---|---|---|
| 1888-89 (May 1889) | 6 | 0 | 0 | 0 | 0 | 1 (Sunderland Albion deposit case, rule XII) |
| 1889-90 (May 1890) | 8 | 0 | 0 (Holt cautioned, Bolton 21 May) | 0 | 0 | 1 |
| 1890-91 (May 1891) | 3 | 0 | 0 | 0 | 0 | 1 (annual meeting 15 May: balance 1,792 pounds 8s 1d, receipts 8,398 pounds 14s 8d) |
| 1891-92 | 50 | 5 (3 friendly misses/scores, 2 scored; see below) | 1 (Kilner, Bootle, Lancashire Cup, recalled) | 2 (Burnley cup tie played under protest in frost 16 Jan; Bootle cup semi-final in semi-darkness) | 5 (League meeting 19 Sep: nets from 1 Nov, Blackburn fined 2 guineas; Football Council 3 Feb name ruling; League Manchester meeting 26 Feb majority ruling; FA orders cup replay; FA affiliates Liverpool club) | about 16 (Everton ground dispute, EGMs 15 Sep, 25 Jan, 15 Mar, annual meeting May with balance sheet, Houlding writ and injunction, Doyle and Brady case) |
| 1892-93 (May 1893) | 1 | 0 | 0 | 0 | 0 | 1 (season record, Groves fee, finances) |

Floors for CAL-E, Everton matches only, counting the R-386/R-412/R-416 staged items:
- Penalty kicks 1891-92, Everton League matches: 3 awards (Holt at Bolton 17 Oct, outcome not printed; Wilson missed for Sunderland 25 Dec; Latta missed v Stoke 5 Mar), 0 scored in League.
  Everton friendlies and tour 1891-92: Geary scored v Millwall 29 Mar and v Sunderland 25 Apr; Latta missed v Kilmarnock 1 Jan; Jones missed for Bolton 30 Jan;
  Carson scored for Glasgow Thistle 26 Dec. League penalty conversion 1891-92 in Everton games therefore 0 of 2 with a known outcome.
- Sendings-off in League matches 1891-92 on these pages: 0 (only Kilner, Lancashire Cup, ordered off then allowed back).
- Weather stops 1891-92 League: none; frost/snow cup tie 16 Jan (played under protest, replayed by FA order); Notts Forest 21 Sep played 35 minutes each way into semi-darkness (competition unsure: friendly per Mercury, 'league' per Daily Post).
- Attendances: Everton League gates 1891-92 range about 1,500 to 13,000 (Anfield, 21 Sep Forest 1,500 to Christmas Day Sunderland 13,000); away League gates 2,000 to 12,000 (Villa); the May 1889-91 friendlies 2,000 to 10,000.

## Gaps and conflicts
- League matches not played by Everton, League annual meetings (none printed on May pages; the 26 Feb 1892 Manchester meeting is the only League meeting text found), retained lists (only Everton items).
- Several gates carry report dates rather than match days (flagged `dateCertainty: month`).
- Competition status for post-season and tour matches is as the papers imply (friendly); 21 Sep 1891 Forest uncertain.
- The page extractor summarises each chunk; quotes are its short quotes. The Jan 1892 chunk listed Everton v Burnley League on 9 Jan and the 2 Jan match twice: only the 2 Jan Anfield 1-1 (Burnley Express) was staged.

## Next
1. 1892-93 Sep-Apr second pass for the Football Field/Evening Post figures printed only in later chunks (R-416 read them all; low yield).
2. Another club-neutral source for League matches Everton did not play (Football League AGM minutes via the Lancashire/Sunderland papers).

## Fold (R-419, 2026-12-03)
- `incoming/R-419/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 102 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
