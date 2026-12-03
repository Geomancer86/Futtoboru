# R-342: European club gap fill 5 (after R-338) - Israel, Baltics, Bosnia, Montenegro, Moldova, North Macedonia, Malta, Luxembourg, San Marino, Albania, Armenia, Azerbaijan (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages (one lv.wikipedia page for Super Nova) read through the fetch tool's small summariser (first 100,000 characters of long pages; the record note says so), so every figure is a page summary; nothing was filled from memory. A 404 = no record. No new matches or people. Country = where the club is based. Scratch scripts in `.scratch/` (not committed).

## (1) Remaining list re-run against the current clubs.json
The R-338 script was not committed, so the list was rebuilt: every club string of the 375 "Remaining" rows of RESEARCH_R_338.md was matched accent-insensitively (ASCII folding) against the current staged + core `clubs.json` (id, name, fullName, nameHistory): 0 exact matches (the 110 R-338 clubs were already out of that list); 4 loose containment hits, all checked by eye: Wolfsberg = `wolfsberger-ac`, Ferencvaros = `ferencvarosi-tc`, Liepāja (kept separate: the page calls FK Liepāja only an indirect legatee of `fk-liepajas-metalurgs`, so a new id `fk-liepaja`), Real (ambiguous, not a club). A second pass over the event table rows (2010-07-01 to 2026-07-31, European scopes) found about 200 more strings that match an existing id only by containment; the doubtful ones, read against the table rows:
- Metalac: rows read "Metalac G.M.", "Metalac Gornji Milanovac" and a Cup final at "Stadion Metalac, Gornji Milanovac": it is `fk-metalac-gornji-milanovac`, not `fk-smederevo`. Correct match, the old wrong containment was the Smederevo id.
- Union SG = `union-saint-gilloise` (the Burnley Union Star match was a wrong containment); Young = `young-boys-bern` (the Swiss tables; `belfast-ymca`, `young-fellows-zurich` are wrong); Red = `red-star-belgrade`; Manchester, Aston, Newcastle, Birmingham and North are fragments of English names (Manchester City `ardwick`, Aston Villa `aston-villa`, Newcastle United, `small-heath`, Preston North End), not clubs of their own.
- Jedinstvo: two different clubs. "Jedinstvo Ub" (Serbian Superliga 2024-25, relegated) is not staged; "Jedinstvo" in the Montenegrin 2025-26 table is Jedinstvo Bijelo Polje (staged here as `fk-jedinstvo-bijelo-polje`, page read).
- Turan: the Azerbaijani "Turan Tovuz" (UEFA removal, 2026 page text) and the Kazakh "Turan" (relegated in 2025) are different clubs; neither is staged (Turan Tovuz not reached; Kazakh Turan not read); "Turan" in Spain/Turkey rows is the player Arda Turan.
- Radnički: the Serbian rows are Radnički Niš ("Radnički Niš" in 2016-2023) and Radnički 1923 (`fk-radnicki-1923`, Kragujevac, "Radnički" in 2012-2015 rows is ambiguous); Radnik = Radnik Surdulica (`fk-radnik-surdulica`); Mladost = Mladost Lučani (`fk-mladost-lucani`); Železničar = Železničar Pančevo (`fk-zeleznicar-pancevo`). Fine as matched except bare "Radnički", left ambiguous.
- Lviv, Slavia, Universitatea, Dinamo, Dynamo, Cherno, Viktoria, Borac, Hajduk, Apollon, Europa, Institute, Cork (Cork City `cork-city-fc`), Connah's: bare short forms of several clubs; a short form cannot pick an id, so they stay open (not written as aliases).
- Mladost Donja Gorica: the page "FK Mladost Podgorica" is OFK Titograd (FK Mladost 1992-2018, a different club, Montenegrin Third League); the page does not link it to Donja Gorica, so no record and no id reuse.
- Flamurtari: the fetched `KF_Flamurtari` is the Pristina club (Kosovo, founded 22 August 1968), not Flamurtari Vlorë of the Albanian tables; not staged.
- Etar, Hoverla and Rukh Lviv unsure pairs of R-338 unchanged (no page printed a link).

## (2) Clubs written (96 clubs, 92 grounds, en + es histories)
`python tools/data/staging.py validate --incoming R-342`: 0 errors. Every club checked against the current staged and core `clubs.json` and `grounds.json` at generation time (the generator stops on an existing id; `yerevan-football-academy-stadium` already existed, so BKMA reuses it).
- Israel 5 (Ashdod, Bnei Sakhnin, Hapoel Jerusalem, Ironi Tiberias, Maccabi Bnei Reineh; "Ironi Ashdod" = F.C. Ashdod, `nameHistory` row), Lithuania 8, Latvia 8, Estonia 7, Bosnia 5, Montenegro 7, Moldova 6, North Macedonia 8, Malta 7, Luxembourg 8, San Marino 10, Albania 4, Armenia 7, Azerbaijan 6 (+ Jedinstvo counted in Montenegro).
- Within a country the clubs with most table seasons first was followed where the lists allowed; Israel and the Baltics are complete except as listed below.
- No `proposed/staging_corrections.json` row: no page showed a later name of a staged club (Liepāja, Panevėžys, Jelgava, Alki-style phoenix cases are separate ids as the pages present them; Riteriai/Trakai and Shamakhi/Inter Baku/Keşlə are one id each).

## Unsure and doubts
- Pages describe 2025-26 and 2026 events (relegations, titles, a stadium inaugurated 27 October 2025): as printed, not checked against a second source.
- Conflicting figures kept as printed in notes: Hapoel Jerusalem (1926 infobox v 2007 v 2009; founded left empty), Sutjeska (1920 v 1927), Pelister (1945 v 1924), Gabala (2005 v 1995), Jeunesse Canach (1930 v 1957), Sheriff (1996/1997/1998), Shkëndija grounds (Gostivar 4,000 v Tetovo 15,000), many capacities (infobox v text).
- Dacia Buiucani: the page prints its ground as the Nisporeni Central Stadium; kept as printed.
- Bashkimi Kumanovo: the 1947-2008 KF Bashkimi is a separate record in the federation's books, not staged; Tammeka's ground is a Tartu one (the existing `tammelan-stadion` is Finnish).

## Gaps (404 or not written)
- 404 after a retry under another title: Dinamo City (`FK_Dinamo_City`, `KF_Dinamo_City`, sq.wikipedia `FK_Dinamo_City`), Daugavpils (`FC_Daugavpils`, `FK_Daugavpils`; lv.wikipedia also 404), Harju (`JK_Harju_Laagri`, `JK_Harju`), Mladost Donja Gorica (see above), Brera (`FK_Brera_Strumica`, `FC_Brera_Strumica`), Tikvesh (`FK_Tikvesh`, `FK_Tikvesh_Kavadarci`), Hostert (`FC_Hostert`), Käerjeng (`FC_Käerjéng_97`, `FC_Kaerjeng_97`), Mondorf-les-Bains (`FC_Mondorf-les-Bains`, `FC_Mondorf_Les_Bains`), Racing Union (`FC_Racing_Union_Luxembourg`, `Racing_FC_Union_Lëtzebuerg`), Cailungo, Faetano, Tre Penne, Fiorentino (San Marino).
- Of the 404 titles named in the brief: Zira found (`Zira_FK`), La Fiorita and Tre Fiori found (`S.P._...`); Dender EH, Kazincbarcika, Concordia Chiajna, ASA Târgu Mureș not reached (time).
- Not read for time: Georgia (7), Iceland (8), Slovenia (3), Armenia Van, Azerbaijan Imishli, Karvan, Turan Tovuz, San Marino Academy U22, and the open Austria (8), Greece (11), Hungary (13), Turkey (14), Poland (7), Norway (9), Sweden (13), Wales (18) and Ireland (18) clubs; also Belgium, Croatia, Denmark, Italy, Russia, Scotland, Spain, France, Germany, Netherlands, Portugal, Czech and Slovak strings left in the R-338 list.

## Remaining (not staged): about 275 strings of the R-338 list (375 minus the 97 string-matches written here, the dead titles above kept open)

## Next
1. R-342b: Georgia, Iceland, Slovenia, Austria, Greece, Hungary (incl. Kazincbarcika), Turkey, Poland, Norway, Sweden, Wales, Ireland clubs; the 404 retries not reached (Dender EH, Concordia Chiajna, ASA Târgu Mureș).
2. Coordinates and openings for the new grounds.
3. Kosovo has no game country slug checked: Flamurtari (Pristina) waits for that.

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`); lv.wikipedia `Super_Nova`.

## Fold (R-342, 2026-12-03)
- `incoming/R-342/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 95 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 91 new, 0 identical, 1 differing, 0 squads unioned
- `text/en/history.json`: 95 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 95 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `fc-noah` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `abovyan-city-stadium` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `fc-noah` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `fc-noah` differs (the longer text kept, sources unioned)
