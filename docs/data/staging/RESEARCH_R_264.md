# R-264 research: Scotland, Wales and Ireland 2006-07 to 2009-10 (lane, 2026-12-02)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (SPL, First Division, Welsh Premier, Irish Premier League / IFA Premiership, League of Ireland season pages; Scottish Cup, League Cup and UEFA Cup final pages; "in Scottish football" and Celtic/Rangers season pages; national-team results pages; Irish Cup, FAI Cup, Welsh Cup pages), londonhearts.com Scotland match pages (22 matches, XIs of both sides), query.wikidata.org (births, 3 batches under 2000 characters of query: exact English label, footballer, full club statements `p:P54/ps:P54`). Each page was summarised by a small model: every score, scorer, minute and attendance is unverified.

## Counts
- `era/events.json` 143: 19 champion events with full tables (8 SPL/First Division, 4 Welsh Premier, 4 Irish Premier/IFA, 3 League of Ireland; row checks in code: games, wins = losses, GF = GA, 3W+D with printed deductions = points, order); 4 Scottish Cup and 4 League Cup finals with both XIs and managers; the 2008 UEFA Cup final Zenit-Rangers (City of Manchester Stadium) with the Rangers XI and Zenit XI as text; 22 Scotland matches with both XIs (Euro 2008 qualifying incl. France 0-1 Scotland in Paris, friendlies, Kirin Cup, Wales 3-0 Scotland, Scotland 0-0 Northern Ireland); 28 Wales, 21 Northern Ireland (incl. 3-2 v Spain) and 26 Republic of Ireland matches as results; 4 Irish Cup, 3 FAI Cup and 4 Welsh Cup finals (results); 7 Europe/club events (Celtic 2006-07, 2007-08, 2008-09, Rangers 2007-08 group E table, other Scottish clubs 2008-09 and all Scottish clubs 2009-10), Gretna's collapse 2008, Livingston's 2009 demotion.
- `people.json` 125 (18 placeholders); `seasons/2006-07..2009-10/squads.json` 12 entries (finalists, `ground` set); no new clubs or grounds.
- Not staged on purpose: v England, every 2010 World Cup qualifier and match, English clubs' European ties. FAI Cup and League of Ireland 2010 and the 2010 Welsh/Irish league seasons are outside the window (2010 FAI Cup final is in November 2010).

## Flags (as printed, not corrected)
- Table print-order flags (the summarised page order, not data errors): SPL 2006-07 Hibernian 49 above Falkirk 50; SPL 2008-09 Hibernian 47 above Motherwell 48; SPL 2009-10 Hearts 48 above Hamilton 49; IFA 2008-09 Dungannon Swifts 35 above Bangor 36; IFA 2009-10 Portadown 55 above Coleraine 57. All other 14 tables check clean (including Gretna 13 = 23 - 10, Porthmadog and Caernarfon 3-point deductions, Longford 6, Cork City and Drogheda 10).
- 2008-09 First Division page: the movements section mixes 2007-08 and 2008-09 promotions/relegations; only the table notes (Livingston demoted, Airdrie United spared) are staged.
- Clinching dates are printed for SPL 2006-07 (22 April 2007), 2007-08 (22 May 2008) and 2009-10 (25 April 2010) only; the rest are season-end stand-ins (1 May; 1 November for calendar-year League of Ireland; 24 May 2009 for SPL 2008-09).
- 2008 Welsh Cup final: runner-up, venue and attendance cut off in the text read; a second read gave a row with Llanelli at Latham Park (1,510); kept as Bangor City 4-2 a.e.t. per the league page. Wales v Northern Ireland February 2007: 6 February (Wales page) vs 5 February (NI page), attendances 8,752/8,753.
- 2008 UEFA Cup final: the route to the final and Rangers' UEFA Cup scores were not printed in a readable form (route tables lost alignment); Rangers' position labels do not match squad numbers, so staged as names only. Rangers' 2007-08 UEFA Cup knockout ties, Rangers 2006-07 Europe, 2008-09 UEFA Cup group (Group A), Celtic 2008-09 qualifying are gaps (page text beyond the read window; four attempts with offsets did not return the match boxes).
- 2007-08 Celtic group: one UEFA page labels Milan/Celtic/Benfica/Shakhtar as Group D, the summary text as Group F; no table staged for it. 2009-10 Celtic v Arsenal: scores as printed, side order not resolved against the page's own "Scottish club first" note.
- londonhearts: half-time scores are Scotland first; attendances differ from the results page for 6 June 2007 (4,100 vs 4,600), 12 September 2007 (42,000 vs 43,342), 17 October 2007 (55,500 vs 29,377), 10 October 2009 (72,377 vs 61,285): both printed in the events. French and Italian substitutes' minutes are partly unprinted. Scotland v Georgia (Tbilisi) page lists "Graeme Murty (Reading)" in the XI as printed.
- Wales v Slovakia (12 September 2007, Trnava) scorers are printed without side labels; staged as printed. The Wales results page on the 2000-2019 list has no Euro 2008 qualifiers marked as World Cup; WC rows were skipped by competition label.
- Names are typed without diacritics (Sasa Papac, Lukasz Zaluska, Dusan Pernis): the exact Wikidata label with diacritics was not queried, so those men are placeholders (see below).

## Gaps
- No XIs for Wales, Northern Ireland and Republic of Ireland matches except the two against Scotland (the results pages print none). Welsh/Irish cup finals: results only, no scorers or dates beyond the Irish Cup dates.
- Welsh and Irish clubs in Europe (qualifying rounds), Scotland's 2006-07 and 2007-08 other European ties (Aberdeen, Dunfermline, Hearts, Rangers' UEFA Cup route), Intertoto Cup: not reached (the season pages read were too long; the UEFA qualifying pages were not fetched).
- Scotland squads by club (Celtic, Rangers etc. season squads), foreign opposition XIs are text only (no men staged). Squads for Queen of the South, Falkirk and St Mirren have no staged ground for the period (Palmerston Park, Falkirk Stadium, St Mirren Park are not in grounds) so no squad entry was written for them; their men are staged as people.
- League of Ireland and Welsh/Irish clubs' men, Wikidata item ids not selected (people cite the endpoint and pages).

## Unsure id pairs
- Placeholders (18): men whose exact label has no Wikidata row without diacritics or whose same-label rows do not single out one man among the clubs the pages place them at (Scott Robertson: 1985 Dundee United, two 1987 Queen of the South rows; Frazer Wright: 1978 and 1979 rows; Chris Hogg: 1985-03-12 and 1985-03-21 rows; the same name covers two men in the two sources).
- Existing ids reused by exact name alone (unique man born 1940 or later in staging/core); `david-weir-1970` (not 1863), `jackie-mcnamara-1973`, `james-morrison-1986`, `david-marshall-1985` picked explicitly. John O'Neill (Queen of the South 2008) is not reused (`john-o-neill-1958` is a different man): new placeholder.
- Steven Davis (Rangers; Northern Ireland midfielder) and Steven Fletcher, Stephen Hughes (Norwich City 1982), Charlie Adam (1985, Rangers), Kevin McCann (1987, Hibernian) chosen by the club in the list; other same-name men in Wikidata (Stephen Hughes 1976, 1984, 1986; Charlie Adam 1919, 1962; Kevin McCann 1953, 1980) were not used.

## Next batch ideas
1. Welsh and Irish clubs in Europe 2006-10 (UEFA qualifying pages with offsets), Scottish clubs' 2006-08 ties from the UEFA Cup and Intertoto pages, Rangers' 2008 UEFA Cup route from RSSSF-style pages.
2. Wales, Northern Ireland and Republic of Ireland XIs 2006-10 from a national-team archive that prints them (NI 3-2 Spain, Wales v Slovakia, RoI v Germany).
3. Welsh Cup, Irish Cup and FAI Cup finals with scorers and venues; Scottish Second/Third Division champions 2006-10; League of Ireland and IFA squads.

## Fold (R-264, 2026-12-02)
- `incoming/R-264/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 143 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 123 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/2006-07/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2007-08/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2008-09/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2009-10/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `andreas-hinkel-1982` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `jan-vennegoor-of-hesselink-1978` differs from the top-level record (top-level kept, sources/notes merged)
