# R-234 research: Scotland, Wales and Ireland 1994-95 to 1997-98 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-234`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (season, cup final, European competition and national results pages), londonhearts.com Scotland match pages (21 matches with both XIs), query.wikidata.org (births, 8 batches).

## Counts
- `era/events.json` 120: Scottish Premier Division (Rangers 1995-97, Celtic 1998) and First Division champions, League of Wales, Irish League and League of Ireland champions 1994-98 (20 events), each with the full table checked in code (W+D+L, 3W+D points, wins = losses, GF = GA, order); 4 Scottish Cup finals with both XIs; 4 League Cup finals (no XIs on the pages); Welsh, Irish and FAI Cup finals (results only, Welsh 1995 final with both XIs in the note); Rangers in the Champions League (qualifying 1994, 1995, 1997 and the group tables 1995-96, 1996-97); 10 other European ties events (many ties per event) of Scottish, Welsh and Irish clubs; 21 Scotland matches with both XIs (Euro 96 qualifying, Kirin Cup, friendlies, the Euro 96 finals v Netherlands and Switzerland, Wales 1997); Wales 14, Northern Ireland 9, Republic of Ireland 17 matches (incl. the Euro 96 play-off v Netherlands at Anfield, 13 Dec 1995) without XIs, and the Euro 96 group 6 table.
- `people.json` 54: 50 with a Wikidata birth (exact label, a club in his Wikidata list that a staged line-up places him at), 4 placeholders (Brian McLaughlin: two Wikidata men list Celtic; Pat Bonner: no exact label; Paul Harvey and Tom Brown: no matching club in the Wikidata list).
- `seasons/1994-95..1997-98/squads.json`: 2 entries each (the two Scottish Cup finalists, with `ground`), only men with a staged id.

## Flags (as printed, not corrected)
- First Division 1994-95 goals 466 v 461 and 1997-98 450 v 456 (printed tables do not balance).
- Irish League 1994-95: the page marks seven clubs relegated, which cannot be a result, so the marks are not reproduced.
- 1994 Champions League qualifying: AEK 2-0 and Rangers 1-0 legs but aggregate printed 3-0. Attendance conflicts: San Marino 1995 (1,738 v 2,738), Finland 1995 (35,505 v 35,018), Colombia 1996 (8,500 v 5,000), Wales v Albania 1994 and Germany 1995 both 15,791. Greece and Sweden pages print "Greece 1-0" and half-time scores home-first and away-first inconsistently (as printed).
- Scotland v USA 1996: the londonhearts table is jumbled (Burley twice, McCall/Collins/Jess places); Dundee-based Scotland XI settled from the clear names only. Welsh Cup 1995 final: both XIs under one heading; sides assigned by scorers and managers. 1997 Scottish Cup final: sides assigned by the managers' labels.
- A small model summarised each page; scores, scorers and attendances stay unverified.

## Gaps
- Scotland matches from June 1997 (friendlies Nov 1997 to May 1998 not read; the Wikipedia results page truncates after match 588), Wales April-May 1998, Northern Ireland after Sep 1995, Republic of Ireland Dec 1997 to May 1998 (pages truncated); no XIs for Wales, Northern Ireland or the Republic of Ireland (pages print none).
- Scottish League Cup finals 1994-97: no XIs on the pages; 1994 scorer sides not assigned. Welsh Cup 1996-98 scorers and XIs; Irish Cup and FAI Cup scorers and XIs.
- European ties after the first or preliminary round for all four seasons (Celtic, Aberdeen, Rangers' later rounds not read); Intertoto Cup not read; Rangers group-match dates.
- The Scottish Second Division, play-off scores other than Aberdeen v Dunfermline, scorers and awards beyond the page headlines.
- Foreign-born men in Scottish cup-final XIs are not staged as people (as R-217): Pierre van Hooijdonk, Rudi Vata, Gordan Petric, Erik Bo Andersen, Gilles Rousset, Pasquale Bruno, Sergio Porrini, Lorenzo Amoruso, Joachim Bjorklund, Stale Stensaas, Gennaro Gattuso, Thomas Flogel, Stephane Adam, Stefano Salvatori, Gerhard Fellner, Craig Moore. Opposition XIs of internationals are text only.
- Unsure id pairs: existing ids used by name for ambiguous names after a Wikidata club check (Andy Walker 1965, John Robertson 1964, Peter Grant 1965, Gordon Marshall 1964, Andy Smith 1968, John Brown 1962, Andy Gray 1964); new id david-weir-1970 (existing david-weir ids are 1863-born namesakes).

## Next batch ideas
1. Later rounds of the 1994-98 European competitions for Scottish, Welsh and Irish clubs (read each page past offset 100000), Celtic and Aberdeen first rounds, Intertoto Cup.
2. Scotland, Wales, Northern Ireland and Republic of Ireland matches Nov 1997 to May 1998 plus Wales/NI/RoI XIs from other sources (e.g. national team archive pages).
3. Scottish clubs' squads 1994-98 (Rangers, Celtic, Hearts, Aberdeen, Motherwell, Kilmarnock) from club-season pages.

## Fold (R-234, 2026-12-02)
- `incoming/R-234/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 120 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1994-95/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1995-96/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1996-97/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1997-98/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
