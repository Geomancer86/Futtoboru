# R-415 research: Football League annual meetings 1889-93 (D57)

Branch `ws/R-R-415`. Method: archive.org full-text search snippets (fetch tool) and Blue Correspondent monthly pages. Everything is `unverified` (a small model reads each page).

## Per meeting
| Meeting | Result |
|---|---|
| 1889 annual meeting | NOT FOUND: no day, hotel or chair on any page read. Everton's own AGM, 6 Jun 1889 (Sandon Hotel, Houlding), is the club's. |
| 1890 annual meeting | NOT FOUND: day and venue not printed. Leads only: Management Committee minutes 28 Mar 1890 (Vamplew, Mason) and 30 May 1890 (Mason), topics not shown. |
| 1891 annual meeting | NOT FOUND: day and venue not printed (Inglis snippet: McGregor, Sudell re-elected unopposed; Stoke/Darwen 7 votes each already staged). A snippet of Football in Sheffield (1962/64) places "an important meeting of the Football League" in Sheffield on 20 Apr 1891; a follow-up query did not return it again, kind of meeting unknown, not staged. |
| 1892 annual meeting | NOT FOUND (13 May is inferred in the staged event; Inglis: expansion settled at the 1892 Annual Meeting, venue cut off). One fetch-tool run rendered "Queen's Hotel, Sunderland" for a snippet; re-runs did not reproduce it, so it is NOT staged. |
| 1893 annual meeting | NOT FOUND beyond staged 31 May 1893; Athletic News 22 May 1893 says "the League meeting next Friday" (26 May by count): conflict in the evidence list. |
| Special meetings 1888-93 | none new (23 Mar 1892 Birmingham already staged). |

## Dead or limited
- playupliverpool.com: HTTP 429, Retry-After 3600, on the home page, twice in the run: dead for this run, no workaround. Best remaining candidate for the meeting reports: retry in a later batch, one page.
- Blue Correspondent: May and June pages 1889-93 plus Mar 1890, Mar 1892 and May 1889 read in full: only Everton's own meetings (6 Jun 1889 Sandon Hotel; 9 Jun 1890 Anfield Road Board School; 16 May 1891 College Hall; 18 May 1892 Presbyterian school; 26 Jun 1893 Royal Street), no League meeting report. R-416 reads the other months.
- archive.org FTS: Inglis snippets give vote tables without years; queries with many terms return nothing, 3-4 phrase queries work. Magpies (Notts County) and Ridehalgh (Blackpool) snippets are not 1889-93 League meetings.

## Staged
`proposed/era_money_R-415.json`: one source addition to the 6d minimum row (Vamplew note lines 28 Mar 1890 and 13 May 1890) and four evidence items. No history.json entries and no corrections: nothing printed a new date, venue or vote.

## Next
1. playupliverpool.com League meeting pages after the rate limit, one page at a time.
2. Inglis snippets with exact per-club vote phrases ("Sunderland", "Stoke", "Darwen") to attach years.
3. Football in Sheffield 20 Apr 1891 meeting via shorter FTS phrases.

## Fold (R-415, 2026-12-03)
- `incoming/R-415/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/era_money_R-415.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
