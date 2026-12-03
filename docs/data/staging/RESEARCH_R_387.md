# R-387: League meetings 1889-92, ballots, FA Cup qualifying rounds

Branch `ws/R-R-387`. All text read through the fetch tool (a small model reads each page), so everything is `unverified`.

## Staged (era/events.json, 19 events, all news-only, history only per D17)
- FA Cup qualifying rounds, every printed tie with replays: 1889-90 (4 rounds), 1890-91 (preliminary + 4 rounds),
  1891-92 (4 rounds). Source: the three Wikipedia "FA Cup qualifying rounds" pages. 1889-90 and 1890-91 came back as full
  tables; 1891-92 only after re-asking round by round (the first ask was refused as "verbatim copying"), and one 1891-92
  second-round row (Reading / 93rd Highland Regiment / Bedminster) was flagged garbled by the extractor, so it is marked.
  Note labels such as "disqualified" are the extractor's rendering of the page's footnote text; check against the page before promotion.
- 1892 ballot, full table of 11 clubs (League season page): events `league-1892-r387-ballot-votes-full`.
- 1890 Sunderland travel-cost offer (History of Sunderland A.F.C.).
- Alliance side (not League): 1889 meetings (Midland Hotel Derby; Douglas Hotel Manchester), 1890 election (Stoke in for
  Long Eaton Rangers), 1891 election (Lincoln City by one vote, Birmingham Daily Post 11 May 1891), Dec 1891 joint League/Alliance
  signing-on fee limit of 10 pounds.
- Already staged and not repeated: 1889 re-election, 1890 election, 1891 ballot with all 10 figures
  (`league-1891-election-ballot-votes`), 23 March 1892 Birmingham meeting, 1888 founding meetings.

## Gaps (source ceiling)
- **Dates and venues of the League annual meetings of 1889, 1890, 1891 and May 1892: not printed on any page read.**
  Read: Wikipedia season pages 1888-89 to 1891-92 (League, Alliance, Stoke, Sunderland, Newton Heath, Ardwick), Football League,
  Re-election (Football League), History of Sunderland, Harry Lockett (only the 1888 Anderton's meeting), stevesfootballstats,
  the1888letter, fchd.info. Only the 23 March 1892 Birmingham meeting has a date and town (the1888letter, quoting Twydell).
- Rule changes at those meetings (goal nets, penalty kick, two divisions): no page read ties them to a League meeting. The
  two-division decision is 23 March 1892 (resolved in principle) and the May 1892 election; penalty and goal nets are IFAB
  (June 1891) and are staged elsewhere.
- Dead sources (403, not circumvented): southportfootballclub.co.uk / southportcentral.co.uk ("A History of Admission to
  the Football League", Non League Matters, would carry vote tallies), englishfootballleaguetables.co.uk.
- Newspapers only, not readable: Athletic News, Sheffield Independent 14 May 1892 p. 7, Birmingham Daily Post 11 May 1891,
  Derby Daily Telegraph 10 May 1889, Sheffield Independent 7 March 1891, Manchester Evening News. Twydell's book.
- Wikipedia "1892 Football League election" does not exist (404); the 1892 figures sit on the season page.
- Separate Second Division ballot figures (a vote for the 12 places): not printed anywhere read.

## Conflicts / unsure
- stevesfootballstats says Newton Heath "received a solitary vote" under 1889; Wikipedia gives Newton Heath 0 votes in 1891
  and a rejected application in 1890, 1 vote only for Sunderland Albion in 1891. Not staged.
- stevesfootballstats: "Aston Villa and Bolton tied on 19 points; neither would face re-election" (season not clear on the
  page; not staged).
- Stoke 1891: some pages say "elected", others "re-elected" (Stoke were out of the League for 1890-91). Staged as printed (elected, 7 votes).
- Alliance "Sunderland did not attend" (1889): the page does not say Sunderland Albion; kept as printed.

## Next batch ideas
1. FA Cup proper rounds 1889-90 and 1891-92 (first round to semi-finals) as round events, like the 1890-91 ones.
2. Birmingham Daily Post / Athletic News via any free archive (archive.org full texts of "The Football League 1888-1988" or Tony Brown's histories) for meeting days.
3. Football Alliance meetings by season from the Alliance season pages (rules, fines, the Stoke 10 pound fine, 1891).

## Fold (R-387, 2026-12-03)
- `incoming/R-387/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
