# RP-H08: Scottish First Division 1965-66, fewer strangers (research half)

Method: one request at a time. Wikipedia season page for Dundee (full squad table, births from each man's own article). For clubs with no season page: londonhearts.com full match pages `scores/games/<yyyymmdd>1.html` of the Hearts matches (the opponent's line-up with full names), found via `scores/a1960/<club>1966.htm`. No Wikidata, no curl, no retries of dead URLs. File: `proposed/squads_1965-66_RP-H08.json`. Line-up men carry no birth and no position (neither printed); ids end `-u`. `overlapPack`/`overlapStaging` list same-name records already present: name only, NOT linked.

Dead (not retried): en.wikipedia `1965-66_{Clyde,St_Johnstone,Partick_Thistle,Greenock_Morton}_F.C._season` 404; worldfootball.net 402; statscrew roster 1965 Clyde empty table; clydefc.co.uk season page and match pages print surnames only (not used); londonhearts `a1960/<yyyymmdd>.html` and `images/` pages have no line-ups.

## Per club (real men in pack before -> proposed here)
- Clyde: 0 -> 16 (John Wright, Harry Glasgow, David G M Soutar, John McHugh, James Fraser, David [1933] White, Sam Hastings, Joe Gilroy, Kenneth Knox, Alex Bryce, Ian Duncan Stewart, Tommy McCulloch, Eddie Mulheron, Sammy Reid, Malcolm Graham McFarlane, Richard J Staite). 4 Hearts matches read (21 Aug, 11 Dec 1965, 9 Feb, 16 Apr 1966). Note: "James Yuille McLean" is printed in Clyde's 21 Aug 1965 League Cup line-up; he is also on the Dundee table (Jim McLean), not added to Clyde. 7 same-name staging records (overlap list).
- Greenock Morton: 0 -> 16 (20 Nov 1965, 19 Mar 1966). 10 same-name staging records, John Smith has 13.
- Partick Thistle: 0 -> 16 (16 Oct 1965, 12 Feb 1966). 5 same-name staging records.
- St Mirren: 0 -> 14 (25 Dec 1965, 30 Apr 1966). Both Hearts meetings read; no further source found, 2 short of 16. 8 same-name staging records (Archie Gemmill staging 1947-03-24, name only).
- Stirling Albion: 0 -> 17 (18 Dec 1965, 23 Apr 1966). James Kerray also printed for St Johnstone (Sep 1965): kept at both with separate ids, not merged.
- Hamilton Academical: 1 -> 15 proposed (25 Aug 1965, 8 Jan 1966) (+1 pack man; Stan Anderson in pack by name: overlapPack). Only 2 Hearts meetings: 15 + at most 1 = 16 if the pack man is not among them.
- St Johnstone: 2 -> 14 proposed (25 Sep 1965, 15 Jan 1966); Willie Coburn and Ron McKinven are already in the pack (overlapPack), so 12 new + 2 = 14. 2 short.
- Falkirk: 5 -> 12 proposed (27 Nov 1965, 26 Mar 1966); 4 of them (Baillie, Markie, Moran, Graham) are in the pack by name (overlapPack) -> 8 new + 5 pack = 13. 3 short.
- Dundee: 6 -> 16. 10 new from the season table (apps/goals/position as printed) with births from own articles: Carl Bertelsen 1937-11-15, Kenny Cameron 1943-07-15, Bobby Cox 1934-01-24, Ally Donaldson 1943-11-27, Jim Easton 1940-09-03, Alex Hamilton 1936-04-05, Jim McLean 1937-08-02, George Ryden 1940-07-14, Jocky Scott 1948-01-14, Sammy Wilson 1936-11-30 (article title says born 1937; infobox + lead 1936; id uses printed date). Conflicts with existing staging records (not resolved, PM to decide): Kenny Cameron staging 1943-07-02 vs article 1943-07-15; Jim McLean staging 1937-04-21 vs 1937-08-02. Staging ids with the identical full date to the article (id reused, club not shown there, confirm): bobby-cox-1934, alex-hamilton-1936, george-ryden-1940, jocky-scott-1948. Left out: Bobby Wilson (article says Dundee 1966-76, contradicts 1965-66), Davie Swan (article not fetched), John Arrol / Norrie Beattie / Tony Harvey / Alex Kinninmonth (no link on page). George Ryden: table says FW, his article says centre-half: table position kept.

## Not searched (time; no claim made)
Celtic, Rangers, Hearts, Hibernian, Aberdeen, Dunfermline, Dundee United, Kilmarnock, Motherwell: all already at 10+ real men in the pack; not touched. Season pages of St Mirren, Stirling, Hamilton, Falkirk not requested (RP-07d records them as 404). A third source (Hearts only play each club twice in the league) is needed for St Mirren, St Johnstone, Falkirk, Hamilton.

## Revision (PM rule fixes)
- Sammy Wilson: own page disagrees (title 1937, infobox/lead 1936-11-30): born null, both readings in `birth_dates_seen`. Cameron and McLean: article vs existing staging date conflict: born null, both in `birth_dates_seen`.
- Dundee Cox, Hamilton, Ryden, Scott, Cameron, McLean no longer reuse staging ids: own ids `<name>-dundee-u`; each is in the top-level `overlaps` list with the existing staging id and both dates (no link: staging shows no club).
- Men whose name matches a pack man already in the SAME club's pack squad (St Johnstone Coburn, McKinven; Falkirk Baillie, Markie, Moran, Graham) are removed from the proposed squads and listed only in `overlaps` (name only, no link). Counts now: Clyde 16, Morton 16, Partick 16, St Mirren 14, Stirling 17, Hamilton 15, St Johnstone 12 (+2 pack), Falkirk 8 (+5 pack), Dundee 10 (+6 pack).

## Fold (RP-H08, 2026-12-08)
- `incoming/RP-H08/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/squads_1965-66_RP-H08.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
