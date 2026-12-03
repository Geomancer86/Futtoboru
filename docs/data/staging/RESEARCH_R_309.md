# R-309 research: Scotland, Wales and Ireland 2018-19 to 2021-22 (lane, 2026-12-03, partial)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (league season pages, cup final pages, UEFA group and qualifying pages, Scotland results list), londonhearts.com Scotland match pages (28 matches, XIs of both sides). Every page was summarised by a small model: scores, scorers, minutes and attendances are unverified. Pages over 100000 characters were read in parts only where noted.

## Counts
- `era/events.json` 79: Scottish Premiership and Championship champions 2018-19 to 2021-22 (8 tables checked in code, the two curtailed 2019-20 seasons decided on points per game written as printed), Cymru Premier 2018-22 (4 tables) + Welsh Cup 2019, 2020 (cancelled), 2022, NIFL Premiership 2018-22 (4 tables) + Irish Cup 2019-22 (4 finals), League of Ireland 2018-21 (4 tables) + FAI Cup 2018-21 (4 finals), Scottish Cup finals 2019-22 (4, XIs), League Cup finals 2018-21 (2018 and 2019 with XIs; 2020-21 and 2021-22 scorers only), Celtic and Rangers Europa League groups 2018-22 (8, tables checked), Rangers v Eintracht Frankfurt 2022 final with XIs, six qualifying-round events for Welsh, Irish and Northern Irish clubs and Celtic, Scotland 28 matches with both XIs (Nations League 2018-19 and 2020, Euro 2020 qualifying, the two play-offs, Euro 2020 v Czech Republic and Croatia, Nations League B 2020).
- No people, clubs or squads staged.

## Flags (as printed, not corrected)
- Order or arithmetic defects are written into each table event (Premiership 2018-19 Hearts 51 above St Johnstone 52; 2019-20 tables ordered by points per game; Cymru Premier 2018-19 Cardiff Met 51 seventh; 2020-21 Cymru and NIFL table rows in an order that does not follow points; NIFL 2021-22 Glenavon 54 above Coleraine 51; Scottish Premiership 2021-22 Ross County 41 above Livingston 49 and Aberdeen/Hibernian rows; these look partly like summariser errors).
- Scotland v Kazakhstan 21 Mar 2019 half-time is printed 0-2 (Kazakhstan's side) on londonhearts, not checked against the scorers. Cyprus v Scotland 16 Nov 2019 half-time does not match the scorer minutes. Scotland v Czech Republic 14 Jun 2021 lists Jack Hendry as captain as printed.
- Play-off semi v Israel 8 Oct 2020: the page lists Callum Paterson both in the XI and as a substitute; kept as printed.
- Celtic v Sarajevo 2019 qualifying legs: summary scores and aggregate disagree; flagged in the event.
- Rangers 2018-19 group G: Villarreal's table position and three of Rangers' six results were not read.
- 2019 FAI Cup final: the summary's scorers (Duffy, McEneff) are not assigned to sides.

## Gaps (not reached in the time)
- Wales (Euro 2020 matches, friendlies, Nations League), Northern Ireland and Republic of Ireland internationals 2018-22: not fetched. Results lists for those sides and the Wales/NI Euro 2020 match pages are the next batch.
- Scottish clubs' European qualifying ties other than the ones listed (Rangers 2018-22, Aberdeen, Hibernian, Kilmarnock, Motherwell, St Johnstone, Hearts, Dundee United); Celtic/Rangers knockout ties in Europe; Welsh, Irish and Northern Irish ties not listed above (the UEFA qualifying pages are 270000-370000 characters; the fetch tool showed only the first 100000, i.e. the preliminary and first rounds).
- League Cup 2020-21 and 2021-22 XIs (the final pages were a disambiguation page and the season pages carry no XIs); the 2018-19 Welsh Cup final venue and scorers; Irish Cup and FAI Cup XIs (not on the pages read); League of Ireland 2022 and League Cup / Challenge Cup of the smaller leagues.
- Scotland v England matches, every World Cup 2022 qualifier and match: skipped on purpose.
- People with Wikidata births and squads with `ground`: none staged (the XIs are in event notes only; ids for about 300 men would need the births batches).

## Next batch ideas
1. Wales, Northern Ireland and Republic of Ireland results lists 2018-22 and the Euro 2020 matches of Wales (match pages with XIs), Northern Ireland and Republic of Ireland Euro 2020 qualifying play-offs.
2. Scottish, Welsh and Irish clubs in Europe 2018-22 from the UEFA qualifying pages read at offsets, or from each club's season page.
3. Wikidata births and squads for the Scottish cup and League Cup finalists and the Scotland XIs of this batch (the men are named in the event notes).

## Fold (R-309, 2026-12-03)
- `incoming/R-309/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 79 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
