# R-301 research: Scotland, Wales and Ireland 2014-15 to 2017-18 (lane, 2026-12-03, partial)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (league season pages, cup final pages, UEFA group pages, Euro 2016 and Euro 2012 group/knockout pages, qualifying group pages, Welsh/Irish cup season pages, Dundalk season pages, Republic of Ireland results list), londonhearts.com Scotland match pages (21 matches, XIs of both sides), query.wikidata.org (births, 5 batches under 2000 characters: exact English label, footballer, full club statements `p:P54/ps:P54`). Every page was summarised by a small model: scores, scorers, minutes and attendances are unverified. Pages over 100000 characters were read in parts only where noted.

## Counts
- `era/events.json` 88: Scottish Premiership champions 2014-15 to 2017-18 and Championship champions (8 tables, checked in code), 4 Scottish Cup and 4 League Cup finals with both XIs and substitutes, Celtic in Europe (2014-15 qualifying + Europa League, 2015-16 qualifying + group A, 2016-17 group C, 2017-18 group B), Welsh Premier League 2014-18 (4 tables), Welsh Cup finals (4), NIFL Premiership 2014-18 (4 tables), Irish Cup finals (4), League of Ireland 2014-17 (4 tables, calendar years), FAI Cup finals 2014-17 (4), Dundalk in Europe 2015 and 2016, 21 Scotland matches with both XIs (Euro 2016 qualifying and friendlies), Wales (Slovakia, Russia, v Northern Ireland, Belgium, Portugal) and Northern Ireland (Poland, Ukraine, Germany) and Republic of Ireland (Sweden, Belgium, Italy, v France) Euro 2016 finals matches with XIs, the Republic of Ireland's three Euro 2012 finals matches, Republic of Ireland results 2010-16 as list events, Wales and Northern Ireland Euro 2016 qualifying results and tables.
- Tables checked in code (games, 3W+D less printed deductions = points, wins = losses, GF = GA, order); every defect is written into the event.
- `people.json`: 57 new men (the rest of the 126 named in the Wales/NI/RoI/Scotland national XIs already exist by id), births from Wikidata, 5 placeholders (Jack Hendry, Scott McKenna, Barry Douglas, Jamie Murphy, Chris Cadden: no row with the page's club in the club list as read).
- Skipped on purpose: matches v England (Scotland v England 18 Nov 2014, 11 Nov 2016, 10 Jun 2017; Wales v England 16 Jun 2016), every 2018 World Cup qualifier and match, English clubs' European ties.

## Flags (as printed, not corrected)
- Order flags: the summarised table order is not strictly by points in Premiership 2014-15 (Dundee 45 above Hamilton 53), 2015-16 (Ross County 48 above Inverness 52), 2016-17 (Partick 42 above Ross County 46) (the split after 33 games may explain these; not verified), Welsh Premier 2014-15 (Newtown 38 above Connah's Quay 43), 2015-16 (Airbus 42 above Carmarthen 47), 2016-17 (Cardiff Met 36 above Newtown 45), 2017-18 (Cardiff Met 43 above Barry 53), NIFL 2017-18 (Ballymena 48 above Glentoran 51).
- NIFL 2014-15 fails wins = losses and GF = GA by 2 and 6 (the Coleraine/Institute result swap; written into the event). NIFL 2016-17 Portadown 13 points as 25 less the printed 12 deduction.
- 2014-15 Celtic Europa League Group D: the summary read Celtic both 2nd and 3rd; finishing place not staged. The Legia Warsaw second leg is printed as awarded 3-0 at Murrayfield; the reason is not in the text read.
- Dundalk 2016: the summary says FH advanced on away goals while Dundalk played BATE next; advancement of that tie not staged. The Europa League group table was not printed.
- Scotland v Germany 7 Sep 2014: Wikipedia list gives Westfalenstadion, londonhearts Allianz Arena; scorer minutes do not match the order printed. Scotland v Gibraltar 29 Mar 2015 prints half-time 0-0 with five goals before 45'.
- The 2015 Scottish Cup final page's team labels were out of order (XIs assigned by manager, scorers, cards). The 2016 Scottish Cup final: the 'first since 1902' fact is not on the page read and is not staged as a number.
- Scottish Premiership 2017-18 play-off result not legible; 2016-17 play-off final leg scores not printed; Championship 2017-18 play-off final legs add to 3-0, printed aggregate 2-1.
- Northern Ireland's XI v Poland (12 Jun 2016) is printed by surnames only; not resolved by inference.
- Steven Davis and Shane Duffy: Wikidata births print 1 January (possible year-only precision), kept as printed.

## Gaps
- Not reached: Wales and Northern Ireland friendlies and non-Euro competitions Aug 2014 to May 2018 and 2010-14 (the results-list pages for Wales and Northern Ireland returned 404 under every title tried), Republic of Ireland results after 13 Jun 2016 (page read cut off) incl. the Euro 2016 play-off v Bosnia and Herzegovina, Scottish clubs' European ties other than Celtic (Rangers, Hearts, Aberdeen, Hibernian, St Johnstone, Inverness, Motherwell, Dundee United), Welsh and Irish clubs' European ties other than Dundalk (The New Saints etc.: Welsh clubs in European football page 404), Celtic's 2016-17 and 2017-18 qualifying rounds, Scottish League One and Two champions, Welsh Cup finals' attendance/scorers/referees (season pages lack them), FAI Cup and Irish Cup XIs.
- No squads or clubs staged (finalists' men not staged: about 200 names; Wikidata births not queried for them). People: only the national-side men.
- League of Ireland 2018 table (read) not staged: season outside the range except its first months.

## Unsure id pairs
- Same-name rows resolved by national-side entry: Ben Davies (Wales 1993-04-24, not 1995 Liverpool), Danny Ward (Wales 1993-06-22, not 1990), James Collins (1983-08-23), Andy King (1988-10-29), David Edwards (1986-02-03), Scott Brown (Scotland 1985-06-25 with Celtic), Chris Martin (1988-11-04), Charlie Adam (1985-12-10 = existing `charlie-adam-1985`), Kevin McDonald (1988-11-04), Simon Cox (1987-04-28), Paul Green (1983-04-10).
- Existing ids reused by exact name and birth year only (not individually age-checked beyond `squad_age_check.py`).

## Next batch ideas
1. Scottish clubs in Europe 2014-18 (Rangers 2016-18, Hearts, Aberdeen, Hibernian, Motherwell, Inverness qualifiers) and Celtic's 2016-18 qualifying rounds from the UEFA qualifying-round pages (not the season pages).
2. Wales/NI/RoI results lists under the 2010s title (try the national team's "results" pages by year), the RoI v Bosnia play-off, Euro 2016 qualifying match XIs, and the finalists' squads with Wikidata births for the Scottish cup final men.
3. Welsh and Irish clubs in Europe 2014-18 (The New Saints, Bala, Connah's Quay, Linfield, Crusaders, Cork City, Shamrock Rovers) from the UEFA qualifying-round pages.

## Fold (R-301, 2026-12-03)
- `incoming/R-301/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 88 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
