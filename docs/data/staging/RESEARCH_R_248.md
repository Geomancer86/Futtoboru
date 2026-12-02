# R-248 research: Scotland, Wales and Ireland 1998-99 to 2001-02 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-248`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (season, league, cup and European pages, national results pages, FAI/Irish/Welsh cup lists), londonhearts.com Scotland match pages (21 matches with both XIs), query.wikidata.org (births, 3 batches of about 30 labels).

## Counts
- `era/events.json` 119: the SPL's founding (1998); SPL champions 1998-99 to 2001-02 and Scottish First Division champions (8 events) with full tables checked in code (W+D+L, 3W+D, wins = losses, GF = GA, order); League of Wales, Irish League and League of Ireland champions (12 events, tables checked); 4 Scottish Cup finals with both XIs and managers; 4 League Cup finals (results, scorers, semi-finals; no XIs on the pages); Welsh Cup, Irish Cup and FAI Cup finals (results only); Rangers and Celtic in Europe 1998-2002 (8 events, Rangers' two group tables checked); 21 Scotland matches (Euro 2000 qualifying and friendlies, both XIs from londonhearts); Wales (7 friendlies, 8 Euro 2000 qualifiers + a record event), Northern Ireland (8 friendlies + the Euro 2000 group results), Republic of Ireland (Euro 2000 qualifiers, the play-off v Turkey, friendlies) as results.
- `people.json` 77: 71 with a Wikidata birth (exact label, footballer, a club of a staged line-up in his Wikidata club list), 6 placeholders (Andy Dow, Barry Nicholson, Dominic Matteo, Gabriel Amato: the club a page places him at is cut off in the Wikidata list; Enrico Annoni: two birth dates for one item; Stephen Caldwell: no row returned).
- `seasons/1998-99, 1999-2000, 2000-01, 2001-02/squads.json`: 2 entries each (the Scottish Cup finalists, with `ground` = the club's home ground).

## Flags (as printed, not corrected)
- SPL 2001-02 is printed in post-split order (Dunfermline 45 above Kilmarnock 49): one order flag. League of Wales 1999-2000: Inter Cardiff -1 and Conwy United -3 deductions (points flags are those two rows). League of Ireland 2001-02: St Patrick's Athletic -15 (flag).
- Celtic 1999 Cwmbran Town attendance 8,920 equals the 2000 Jeunesse Esch figure (doubtful). Celtic v Vitoria 1998 second leg prints three Celtic and one Vitoria scorer against 2-1. Celtic v HJK 2000 second leg: score 1-2 aet with two HJK scorers (does not fit). Rangers 2001-02 Anzhi: one leg printed.
- The Wikipedia Scotland results page prints scores from Scotland's side (Germany v Scotland shown 1-0); the londonhearts match pages were used for every Scotland score. The Wales results page prints Wales' score first (checked: 7-16 goals, 3 wins, 5 losses for the group); NI and RoI pages print home first. Scotland v Republic of Ireland 2000: Wikipedia prints Burley 16' for Scotland, londonhearts an own goal at 2' (Burley); both goals are not staged, the londonhearts form is.
- Scottish Cup finals: the pages do not say who each substitute replaced; pairings by minute are the lane's reading, marked in the notes.
- Gabriel Amato, Craig Moore and Scott Wilson each have another Wikidata row with a post-2000 birth date (children); ignored.
- A small model summarised each page; scores, scorers and attendances stay unverified.

## Gaps
- Wales Euro 2000 qualifying and friendlies, Northern Ireland and Republic of Ireland: no XIs (pages print none). Northern Ireland results Sep 1998 to Dec 1999: the page truncates after 1995; only the group results (no dates) and the RoI v NI friendly (29 May 1999) are staged.
- Welsh Cup, Irish Cup and FAI Cup finals: results only, no scorers or XIs; FAI Cup 1999 replays are a reading of the list's '(R)' marks.
- Scottish clubs' European ties other than Rangers and Celtic (Aberdeen, Hearts, Kilmarnock, St Johnstone, Dundee United, Hibernian), Welsh and Irish clubs in Europe 1998-2002, Intertoto Cup; Celtic 2000-01 and 1999-2000 pages read in two parts only (later pages may hold more). Celtic's 2001-02 Champions League group table is not printed.
- Scottish First Division and SPL top-scorer/award lists beyond the headlines; Scottish Second Division; play-off 1999-2000 (not played).
- Foreign opposition XIs are text only; no clubs staged for Livingston, Stranraer, Inverness CT, Ross County (no club records created).

## Unsure id pairs
- 69 existing ids were reused by exact name alone (unique person born 1940 or later in staging/core): e.g. Neil Sullivan, Colin Hendry, Paul Lambert; not re-checked on Wikidata.
- `rab-douglas-1972` covers both "Robert Douglas" (2001 Scottish Cup final page) and "Rab Douglas" (londonhearts); same Celtic goalkeeper, as the club and period agree.

## Next batch ideas
1. Scottish, Welsh and Irish clubs in Europe 1998-2002 beyond Rangers and Celtic (UEFA Cup, Intertoto, Cup Winners' Cup 1999), read from the season pages.
2. Wales/Northern Ireland/Republic of Ireland XIs 1998-2002 from a national-team archive page that prints them, and the missing NI 1996-99 results.
3. Scottish clubs' squads 1998-2002 from club-season pages (Rangers, Celtic, Hearts, Hibs, Aberdeen).

## Fold (R-248, 2026-12-02)
- `incoming/R-248/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 119 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 77 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1998-99/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1999-2000/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2000-01/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2001-02/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
