# R-259 research: Scotland, Wales and Ireland 2002-03 to 2005-06 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-259`: 0 errors. Model: Sonnet. Sources through the fetch tool only: en.wikipedia.org (SPL, First Division, Welsh Premier, Irish League, League of Ireland season pages; Scottish Cup, League Cup and UEFA Cup final pages; "in Scottish football" season pages; national-team results pages; UEFA qualifying pages; club pages), londonhearts.com Scotland match pages (28 matches, both XIs), query.wikidata.org (births, 4 batches under 2000 characters: exact English label, footballer, full club statements `p:P54/ps:P54`).

## Counts
- `era/events.json` 161: 8 SPL/First Division champion events and 4 Welsh, 4 Irish League, 5 League of Ireland tables (21 tables with W+D+L, 3W+D (deductions applied), wins = losses, GF = GA and order checked in code; flags below); 4 Scottish Cup finals and 4 League Cup finals with both XIs, substitutes and managers; the 2003 UEFA Cup final Celtic-Porto (Seville) with both XIs; 11 Scottish clubs-in-Europe events (every tie with leg scores; Celtic 2002-03 with scorers); 7 Welsh/Irish clubs-in-Europe events (qualifying rounds that were visible); 4 Welsh Cup, 4 Irish Cup and 5 FAI Cup finals (results only); 28 Scotland matches with both XIs (Euro 2004 qualifying including the play-off v Netherlands, friendlies, Kirin Cup) and 21 Wales, 24 Northern Ireland, 27 Republic of Ireland matches as results (the pages print no XIs).
- `people.json` 150 (18 placeholders), `clubs.json` 4 (livingston, inverness-caledonian-thistle, ross-county, gretna), `grounds.json` 4, `seasons/2002-03..2005-06/squads.json` 3+4+4+4 entries (finalists of the cup finals, `ground` set). Squad ages: 0 implausible (checked on the incoming people too).
- Not staged on purpose: v England, 2006 World Cup qualifiers and matches, English clubs' European ties. The 2005 title decider is one neutral event line (Motherwell 2-1 Celtic, Hibernian 0-1 Rangers, as the season page prints it).

## Flags (as printed, not corrected)
- Table order flags (print order, not data errors): SPL 2002-03 Dundee 44 above Hibernian 51; SPL 2004-05 Motherwell 48 above Kilmarnock 49; SPL 2005-06 Aberdeen 54 above Inverness CT 58; Irish League 2002-03 Institute 42 above Ards 46. All other tables check clean.
- 2004-05 SPL final day: the page cites Hibernian-Rangers as 21 May and Motherwell-Celtic as 22 May 2005; the event is dated 2005-05-22 with season certainty. Clinching dates are not printed for most seasons: season-end stand-ins (1 May; 1 November for calendar-year League of Ireland seasons).
- Celtic 2002-03: the Celta de Vigo return is dated 13 February 2003 on one page and 12 December 2002 on the other; Stuttgart home leg 20 or 21 February. Hearts v Bordeaux 2003-04 is printed with the same date (6 November) for both legs. Welsh Cup 2004-05 runners-up place printed as "2005-06 runners-up" on the 2004-05 league page.
- Irish League 2003-04 Cliftonville-Armagh City play-off: the summary reads 4-1 on aggregate with legs 0-3 and 1-1 (does not add up as printed). Several 2004-05 and 2005-06 UEFA Cup qualifying aggregates on the summary tables do not match the printed legs (Longford-Carmarthen, Vaduz-Longford): staged as legs only.
- Republic of Ireland v Norway (April 2003): one read printed a friendly dated 30 April 2003, the other no date and "Euro 2004 qualifying"; staged as the friendly with the conflict noted. Wales v Russia play-off attendances 30,000/28,500 and 73,026/73,062 differ between pages (both printed).
- londonhearts prints half-time scores with Scotland first. Faroe Islands 2-2 Scotland and Spain 1-1 Scotland (abandoned after 59 minutes, floodlight failure) kept as printed. Scotland v Sweden (17 Nov 2004) prints Tommy Burns as manager. Manager of Rangers/Wales/NI/RoI/opponents mostly not printed.
- Summary-model reads of the Wikipedia pages: every score, scorer and attendance is unverified.

## Gaps
- No XIs for Wales, Northern Ireland and Republic of Ireland (results pages print none; the Euro 2004 play-off page prints none for Russia v Wales). Welsh/Irish cup finals: results only, no scorers or dates.
- Scottish clubs' ties (Intertoto, Celtic's other rounds), Welsh and Irish clubs: the UEFA qualifying pages were read to character 100000, so second and later qualifying rounds and the Intertoto Cup are not staged; 2003-04 UEFA Cup qualifying page does not exist under the name tried. Dates and venues missing for 2004-05/2005-06 UEFA Cup first-round ties.
- Foreign opposition XIs are text only (no men staged). League of Ireland 2006 (and its FAI Cup final) is the calendar season after 2005-06; staged because the season pairing is ambiguous.
- Wikidata item ids were not selected in the SPARQL, so people cite the endpoint and the pages, not the item URL.

## Unsure id pairs
- 85 existing ids reused by exact name alone (unique man born 1940 or later in staging/core); `alex-rae-1946` (Bury) was NOT reused: the Rangers man is new `alex-rae-1969`. `andy-gray-1955/1964` not reused: Bradford City's Andy Gray is new `andy-gray-1977`.
- Aliases: "Robert Douglas" = `rab-douglas-1972`; "Stephen Crawford" (Dunfermline and Dundee United) = `stevie-crawford-1974`; "Jaimie McAllister" = `jamie-mcallister-1978`.
- `scott-thomson-1966` is the goalkeeper printed "Scott Y. Thomson" (2004); the 2006 midfielder "Scott Thomson" is a separate placeholder `scott-thomson-1865`. `david-fernandez-1865` covers a Celtic man (2003) and a Livingston man (2004) with the same printed name: possibly one man.
- Wikidata club lists were read to 12 labels for 2 of 3 batches (Scott McDonald's Motherwell, James Grady and others accepted on a Scottish club in the shown part). Burton O'Brien: Wikidata nationality South Africa, Scotland U21 in the club list; country set to scotland.
- Country field for men whose Wikidata nationality is "United Kingdom": the club/national side the pages place them at (the R-232 convention).
- Existing placeholders `stephen-caldwell-1865`, `robert-malcolm-1865` (R-248) reused; `barry-nicholson-1865` (R-248) still exists next to the new sourced `barry-nicholson-1978` (run `placeholder_born_dupes.py` / dedupe at fold).

## Next batch ideas
1. Intertoto Cup and later qualifying rounds 2002-06 for Scottish, Welsh, Irish clubs; Scottish Challenge Cup finals; Scottish Second/Third Division champions.
2. Wales, Northern Ireland, Republic of Ireland XIs 2002-06 from a national-team archive that prints them; Scotland 2002-06 squads by club (Celtic, Rangers, Hearts, Hibs, Aberdeen) from club-season pages.
3. Welsh Cup, Irish Cup and FAI Cup finals with scorers and dates from the cup pages.

## Fold (R-259, 2026-12-02)
- `incoming/R-259/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 161 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 150 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002-03/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2003-04/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2004-05/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2005-06/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
