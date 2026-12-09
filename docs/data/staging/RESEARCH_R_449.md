# R-449 (PACK A, D56/D57): German regional championships, Danish tournament, Dutch club histories, 1893-98

Branch `ws/R-R-449`, 2026-12-03. Sources (fetch tool only): de Wikipedia (DFuCB season pages 1893/94 to 1897/98, VDB season page 1897/98, Verband Deutscher Ballspielvereine, Hamburg-Altonaer Fussball-Bund, Sueddeutsche Fussballmeisterschaft), da Wikipedia (Fodboldturneringen), nl Wikipedia (HFC_Haarlem, Koninklijke_HFC, Go_Ahead_Wageningen, RC_&_VV_Victoria, Victoria_Rotterdam, Celeritas). No dead site touched.

## Staged
- `era/events.json` (16): five DFuCB Berlin First Class final tables 1893-94 to 1897-98 (the 1897-98 one is the printed standing of 19 May 1898, 5 clubs), the VDB Berlin 1897-98 table with the Britannia-Preussen playoff, VDB founding 11 Sep 1897, Hamburg-Altonaer Bund founding 20 Oct 1894 and three Hamburg-Altona A-Klasse champion events, five Danish Fodboldturneringen champions 1893-94 to 1897-98 (AB x3, KB x2; no tables printed).
- Table checks in code: P = W+D+L, points = 2W+D, goals for = goals against. Wins = losses passes except 1893-94 (25 v 27: unplayed games of the club that left were counted for opponents, noted in the event). The fetch tool prints goals/points with trailing zeros ("017:500" = 17-5): decoded against the printed quote column, and two or three ambiguous against-goal figures (Normannia 0-27, Berliner CC 0-4 in 1895-96; Argo 0-72 in the VDB) fixed by the equal-totals check.
- `clubs.json` (16 new, all Berlin, minimal, no founding year because none is printed beyond the year in the club's name): The English FC, Allemannia, Stern, Frankfurt 1885, Tasmania 1890, Berliner CC 1883, Columbia 1891 Adlershof, Normannia, Eintracht 1891, Belle-Alliance, Berliner FC 1893, Fortuna 1894, Preussen, Brandenburg 92, Akademischer BC 1897, Argo.
- Linked, not created: viktoria-89-berlin, bfc-germania-1888, hertha-bsc (BFC Hertha 1892), berliner-sv-1892 (= BTuFC Britannia 1892), bfc-vorwaerts-90 (assumed the 1890 club of the same name: staged note says no founding; unchecked), sc-germania-hamburg, altonaer-fc-93, akademisk-boldklub, kjobenhavns-boldklub.
- `proposed/staging_corrections.json` (6 club note/field rows, `applied: false`): HFC Haarlem v Koninklijke HFC, Koninklijke HFC founding dispute, Go Ahead Wageningen (founded 4 Dec 1886; merged with Victoria 14 Sep 1903 into GVC), Victoria Wageningen, Victoria Rotterdam.

## Decisions from the pages
- The nl pages say HFC Haarlem (1 Oct 1889; Haarlem 1955-80, FC Haarlem 1980-92, HFC Haarlem 1992-2010) and Koninklijke HFC are different clubs and give the 1890/1893/1895 titles to Koninklijke HFC: the staged hfc-haarlem note that claims those titles is corrected. Which club the "HFC Haarlem" row of the 1897-98 West table is, neither page says (nl calls HFC the short form of Koninklijke): left as staged, still unsure.
- Sueddeutsche Meisterschaft: the page prints 1897/98 as "nicht ausgetragen" (not held); the first round is 1898/99. Nothing to stage for it.

## Unsure id pairs / conflicts
- VDB founding: 11 Sep 1897 (VDB page, season page) v 1 Sep 1897 (Berlin champions list page); 11 Sep used.
- BFC Tasmania 1890: dissolution letter 17 Jun 1895 (1894-95 page) v listed among clubs that left the DFuCB in Jan 1898 (1897-98 page text); not reconciled.
- RC en VV Rotterdam v Victoria Rotterdam v "RC & VV Victoria" (17 Nov 1881): the nl page for the last gives the full name Rotterdamsche cricket- en voetbalvereeniging Victoria and never mentions the others; no founding set on victoria-rotterdam.
- bfc-vorwaerts-90 identity with BFC Vorwaerts 1890 assumed.

## Gaps
- Celeritas: nl "Celeritas" is a disambiguation page (Feyenoord was called RVV Celeritas 1909-12; no 1890s founding); other nl titles 404. Go Ahead Wageningen has a page (GVC); RC en VV has no page found; PW Enschede not reached; no RSSSF page tried for these.
- German: no Hamburg-Altona tables, no 1893-94 Hamburg champion, no per-season Hamburg pages tried; DFuCB Second Class tables not fetched (winners only); cricket champions not staged; the Berlin VDB 1897 season is the Britannia season (tables above). Hamburg tables may exist on season pages not located.
- Denmark: da Wikipedia gives only champions for Fodboldturneringen; no tables, dates, organiser (KBU pages print nothing for 1893-98); Copenhagen cup finals not found.

## Next
1. Hamburg-Altona season pages and Norddeutsche pages (de Wikipedia) for tables; DFuCB Second Class tables.
2. RSSSF Netherlands/Denmark 1893-98 pages for Danish tables and Dutch club foundings (Celeritas, RC en VV, PW Enschede).
3. Link or stage BFC Vorwaerts 1890 and Tasmania 1890 history (de Wikipedia club pages).

## Fold (R-449, 2026-12-03)
- `incoming/R-449/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
