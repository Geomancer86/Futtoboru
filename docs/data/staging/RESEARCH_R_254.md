# R-254: Continental Europe 2002-03 to 2005-06 (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-254`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages came through the fetch tool's small summariser, so every score is `unverified`; the summariser swapped line-up headings on the finals pages (each event says the XIs are assigned by player identity, managers and captains). Model: the R-244 layout.

## Counts (incoming/R-254)
- `era/events.json` (all `press`, news-only):
  - Champions League 2002-03 to 2005-06: first, second and third qualifying rounds (non-British ties, legs summed in code against the printed aggregates, all equal), every first and second group-stage group (groups with a British club carry only the matches between the other clubs, no table; the other groups carry tables recomputed in code, all equal to the printed ones), non-British round-of-16, quarter-final and semi-final ties, and the 2003 final (Juventus 0-0 Milan, shoot-out, both XIs) and 2004 final (Monaco 0-3 Porto, both XIs). The 2005 and 2006 finals are another lane's.
  - UEFA Cup finals 2004 (Valencia 2-0 Marseille) and 2005 (Sporting CP 1-3 CSKA Moscow) with XIs; Super Cups 2003 (Milan 1-0 Porto) and 2004 (Porto 1-2 Valencia) with XIs (2002 was staged by R-244; 2005 involves Liverpool).
  - Euro 2004: qualifying groups 1-4 and 8 in full with tables (recomputed, equal to printed), groups 5, 6, 7, 9 and 10 without the matches of Scotland, Northern Ireland, England, Wales and the Republic of Ireland (no tables), the 3 play-off ties without a British or Irish side; the finals groups A, C and D with scorers, venues, attendances and tables, group B without the England matches, 3 non-England quarter-finals, both semi-finals, and the final Greece 1-0 Portugal (4 July 2004, Estadio da Luz) with both XIs.
  - League tables checked in code (P = W+D+L, points = 3W+D, goals for = against) for Serie A, La Liga, Bundesliga, Ligue 1, Eredivisie, Primeira Liga, Belgian First Division and the Greek Alpha Ethniki, 2002-03 to 2005-06 (32 events) with champions, relegated clubs, top scorers and season dates as printed.
- `people.json`: new men for the finals XIs (Wikidata births from 3 SPARQL batches of under 2000 characters, exact English label, footballer, one of his clubs matching the club the page places him at; a man with two or more candidate births, or none, is a placeholder 1865-01-01). Men already staged (2002 World Cup squads and earlier lanes) are reused by name + one candidate in the plausible birth range.
- `seasons/2002-03`, `2003-04`, `2004-05/squads.json`: club-season entries for the XIs and used substitutes of the club finals (national sides are events only).

## Left as printed (code check found a defect or an event the page treats specially)
- Serie A 2005-06: the page's table is post-Calciopoli (Milan, Fiorentina and Lazio points each exactly 30 below 3W+D; Juventus last and relegated). The 2006 verdict is staged only as the page prints it, in one neutral sentence. The 2004-05 title is shown on the page as not awarded (stripped), as printed.
- La Liga 2003-04 (Racing Santander minus 1), Bundesliga 2003-04 (Kaiserslautern minus 3), Greek 2002-03 (PAS Giannina printed -65 pts, 3W+D is 25) and 2004-05 (Aris minus 3) are point deductions the pages print; Belgian 2005-06 table goals for 778, against 773 (printed). Mechelen 2002-03 started on minus 9 per the page but its row prints 18 points (not touched); Lommel's voided row is not staged.
- Group matches carry no dates on the pages read, so group and knockout events use a placeholder date (year certainty); qualifying rounds carry the printed second-leg round date when printed (2002-03 rounds 2 and 3 do not print it).
- The 2002-03 second qualifying round has one Belgian tie cut off at the club name (Club Brugge likely, not inferred), not staged. The 2003-04 second qualifying round text was cut after Tirana v GAK.
- Euro 2004 qualifying play-offs: the page text as summarised was inconsistent for Scotland v Netherlands and Russia v Wales (not staged anyway, British sides); the other 3 ties are staged with the printed legs (home-away).
- Euro 2004 group C's UEFA page is read as printed; the Georgia v Russia abandoned match (12 Oct 2002) and its replay (30 Apr 2003) are noted in the group-10 event.
- 2004-05 Champions League group C's third club was read as Ajax from the second fetch (the first fetch labelled the row Ajax and the match links Irtysh; the table check passes with Ajax).

## Gaps (not staged)
- League champions with tables for Turkey, Russia, Ukraine and the other leagues (Scandinavia, Eastern Europe, Switzerland, Austria, Scotland skipped); national cup finals with XIs.
- The 2003 UEFA Cup final (Porto v Celtic), the 2006 UEFA Cup final (Sevilla v Middlesbrough) and every British tie are other lanes'. UEFA Cup rounds before the finals; Euro 2004 squads and XIs other than the final; match scorers of group matches in the Champions League.
- Wikidata Q-ids were not captured (the summariser returned label, birth date and clubs); the source line names the endpoint.

## Next
1. Turkey (Süper Lig), Russia, Ukraine, Switzerland, Austria, Scandinavia, Eastern Europe 2002-03 to 2005-06 with tables checked in code, and the national cup finals with XIs.
2. UEFA Cup rounds 2002-03 to 2005-06 (non-British ties) and the 2003 and 2006 finals' non-British context.
3. Euro 2004 squads and group-match XIs (Wikidata births for the national-team men).

## Fold (R-254, 2026-12-02)
- `incoming/R-254/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 115 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 115 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2002-03/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2003-04/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2004-05/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
