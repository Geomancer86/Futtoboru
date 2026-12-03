# R-292 research: Scotland, Wales and Ireland 2010-11 to 2013-14 (lane, 2026-12-02, partial)

Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (league season pages, cup final pages, UEFA group pages, Welsh/Irish/FAI Cup lists, Scotland results list, Rangers (1872) page), londonhearts.com Scotland match pages (24 matches, XIs of both sides), query.wikidata.org (births, 4 batches under 2000 characters: exact English label, footballer, full club statements `p:P54/ps:P54`). Every page was summarised by a small model: scores, scorers, minutes and attendances are unverified. Pages over 100000 characters were read in parts only where noted.

## Counts
- `era/events.json` 71: 20 champion tables (SPL/Premiership 4, First Division/Championship 4, Welsh Premier 4, IFA/NIFL Premiership 4 for 2010-14 seasons except the 2011-12 NIFL checked clean, League of Ireland 2010-13 4), the Rangers administration (14 Feb 2012) and liquidation (1 Jun 2012) lines, the Third Division 2012-13 table (Rangers champions), 4 Scottish Cup + 4 League Cup finals with both XIs, 4 Welsh Cup, 4 Irish Cup and 4 FAI Cup finals (results), 25 Scotland matches with the Scotland XI and subs (Euro 2012 qualifying, friendlies, Nations Cup 2011), Celtic in Europe (CL 2012-13 with Group G, CL 2013-14 with Group H, Europa League 2011-12 as far as the text prints).
- Tables checked in code (games, 3W+D less printed deductions = points, wins = losses, GF = GA, order); every defect is written into the event.
- `people.json` 171 (16+ placeholders), `seasons/2010-11..2013-14/squads.json` 13 club entries (finalists with a staged ground, `ground` set).
- Skipped on purpose: matches v England (Scotland v England 13 Aug 2013), every 2014 World Cup qualifier (Scotland, Wales, NI, RoI), English clubs' European ties.

## Flags (as printed, not corrected)
- Order flags (the summarised page order is not strictly by points; split and head-to-head notes may explain some): SPL 2010-11 (Motherwell 46 above Inverness 53), SPL 2012-13 (Dundee United 47 above Hibernian 51), Welsh 2010-11, 2011-12, 2012-13 (Bala 56 listed 7th), 2013-14 (Aberystwyth 51 listed 7th), IFA 2010-11 (Lisburn Distillery 48 above Coleraine 56) and 2012-13 (Coleraine 53 above Portadown 55). Welsh Premier 2012-13 also fails GF = GA (665 v 667): staged with the defect named.
- NIFL/IFA Premiership 2011-12 and 2012-13 pages: the NIFL-named 2011-12 and 2012-13 URLs gave 404; the IFA-named ones were read. First Division 2012-13 table comes from the "2012-13 Scottish Football League" page (the Championship page 404).
- Not staged: SPL 2010-11 Rangers' manager (page does not name him); Wikipedia's Dundee 2010-11 W/D/L as printed gives 69 less the printed 25-point deduction = 44.
- Scotland attendances differ between londonhearts and the Wikipedia list for 8 Oct 2010, 25 May 2011, 29 May 2011, 11 Nov 2011, 29 Feb 2012, 26 May 2012, 6 Feb 2013; both are in the events. The 12 Oct 2010 referee is printed Massimo Busacca (Netherlands) on the page. The Poland match shows half-time 1-0 with its only goal at 77'.
- 2014 Scottish Cup final: the page's headings label the first XI Dundee United but scorers, man of the match and manager are St Johnstone's; attributed that way.
- Celtic 2011-12 Europa League: page read cut off at character 100000 of 247226, no group table or dates; 2010-11 Celtic Europa League, Rangers' 2010-11 Europa League, Hearts', Motherwell's, Kilmarnock's, Aberdeen's, Inverness's, St Johnstone's qualifying ties: not reached.
- Group G head-to-head grid scores were read without dates for four of the six matchdays.

## Gaps
- Wales, Northern Ireland and Republic of Ireland internationals Aug 2010-May 2014 (incl. the Republic of Ireland's three Euro 2012 finals matches) were not staged (only their matches v Scotland appear, in the Scotland events). Welsh and Irish clubs' European ties, Welsh/Irish cup finals with scorers: not reached. Scottish Second/Third Division champions other than 2012-13 Third Division: not done.
- No squads for St Mirren and St Johnstone (no staged ground for the period). Opposing XIs are text only (no men staged), as in R-264.
- No clubs, grounds or Welsh/Irish players staged.

## Unsure id pairs
- Placeholders (16 + Vladimír Weiss, Ian Black, Nick Ross: the staged `ian-black-1924` and `nick-ross-1863` are other men): men whose Wikidata rows are ambiguous (Brad McKay 1993-03-26/1993-04-26, Frazer Wright 1978/1979, Marc McAusland, Nadir Çiftçi, Ross Draper, Scott Robinson, Steven Saunders: same man twice with one-day/month differences, not merged by inference), absent (Billy Mckay, Pa Kujabi, Shay Logan, Stephen Caldwell, Suso Santana, Tom Rogić) or with a club list cut to ten (Darren Randolph, Sam Parkin), or no row with the page's club (Steve Jones, Motherwell). Vladimír Weiss (Rangers 2011) is not the staged `vladimir-weiss-1939/1964`.
- `ben-williams-1982` (Hibernian) and `daniel-devine-1992` (Inverness) have births now; staged placeholders `ben-williams-1865`, `daniel-devine-1865` are probable same men (PM: probable pairs). `charlie-adam-1985`, `danny-wilson-1991`, `david-weir-1970` chosen explicitly among same-name rows. Ki Sung-yueng reuses `ki-sung-yueng-1989`.
- Existing ids reused by exact name alone (one non-placeholder man in staging/core with that name): not individually checked beyond an age check (16-41 in the season).

## Next batch ideas
1. Wales, Northern Ireland and Republic of Ireland internationals 2010-14 (results lists; Euro 2012 finals Croatia/Spain/Italy for RoI) and Welsh/Irish clubs in Europe.
2. Scottish clubs' European ties 2010-14 (Rangers 2010-11 Europa League, Hearts/Motherwell/Dundee United/St Johnstone qualifying), League of Ireland and IFA squads.
3. Scottish Second/Third Division and Welsh/Irish cup finals with scorers; the 2010-11 Celtic and Rangers European pages.

## Fold (R-292, 2026-12-02)
- `incoming/R-292/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 168 new, 0 identical, 3 differing, 0 squads unioned
- `seasons/2010-11/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2011-12/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2012-13/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2013-14/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `jorge-claros-1986` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `nikica-jelavic-1985` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ryan-mcgowan-1989` differs from the top-level record (top-level kept, sources/notes merged)
