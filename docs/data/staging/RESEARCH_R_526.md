# R-526 (PACK B, D56/D57): final tables and finals of the new countries, 1898-99 to 1904-05

Branch `ws/R-R-526`, 2026-12-04. Sources (fetch tool only, `action=raw` wikitext of en Wikipedia; de Wikipedia for the German finals; da Wikipedia for Fodboldturneringen). No dead site touched. The fetch tool summarises the page, so every table that failed a check was re-fetched as verbatim wikitext lines; the figures staged are what the pages print.

## Staged (era/events.json: 57; clubs.json: 30 minimal)
- Belgium (7): 1898-99 to 1904-05 group tables, final rounds, test matches (rows linked to existing clubs; Skill, Verviers, Olympia new).
- Switzerland (7): Serie A 1898-99 (results only; the page has no table) and 1899-1900 to 1904-05 East/Central/West/final tables with dated final matches.
- Netherlands (7): Eerste Klasse 1898-99 to 1904-05, East/West(-A/-B) tables, championship rounds and play-off legs.
- Hungary (5): championship 1901 (first season) to 1905 tables.
- Argentina (7): Primera Division 1899 to 1905 tables (1898 was staged by R-447).
- Uruguay (5): 1900, 1901, 1902, 1903 (with the 29 Aug 1904 play-off, scorers), 1905. 1904 not held (staged earlier).
- Denmark (5): Fodboldturneringen 1898-99 to 1902-03 final tables (1899-1900 had no champion).
- Italy (8): all 1898-1905 brackets with printed dates and scores; group tables for 1900, 1902 and the 1905 final round.
- Spain (4): Copa de la Coronacion 1902 and Copa del Rey 1903, 1904, 1905, every match printed with date.
- Germany (2): 1903-04 rounds and the cancelled final with the DFB vote; 1904-05 all rounds, final at Cologne.
- Table checks in code per group: wins = losses and goals for = goals against (P = W+D+L by construction; points and positions are not printed on any of these pages, so none are staged and rows carry their listed order). Ten groups fail on the page's own figures and are staged as printed, flagged "FAIL ... kept as printed" in the event: Belgium 1899-1900 Group A (GF 90 v GA 92) and 1901-02 Cup B (81 v 78); Switzerland 1900-01 West (46 v 36), 1901-02 Central (84 v 99), 1902-03 West (wins 10 v losses 12) and 1904-05 Final (10 v 9); Hungary 1902 (67 v 70); Argentina 1899 (17 v 15), 1902 (62 v 52), 1904 (wins 27 v losses 28). All re-fetched as raw wikitext lines: the pages print these numbers.
- `clubs.json` (30 new, placeholder records, names as printed): Belgium Skill FC, Verviers FC (also used for Verviétois, per the printed note that Verviers merged with Stade Wallon into C.S. Verviétois), Olympia; Switzerland Anglo-American Club, Old Boys Basel, FC Neuchâtel, Vereinigte FC St. Gallen, Fire Flies, Fortuna Basel, Excelsior Basel, Blue Stars St. Gallen, International, American Wanderers, Kickers, Floria Biel/Bienne, Weissenbühl, FC Genf; Netherlands U.D., Hercules, Velocitas, Quick 1890, RKVV Wilhelmina, Ajax Sportman Combinatie; Hungary Magyar Úszó Egylet, Műegyetemi AFC, Budapesti SC, Fővárosi TC; Denmark Østerbros Boldklub, Boldklubben Dana; Uruguay Teutonia. No founding dates: none is printed on the table pages.
- Linked, not created: C.S. Brugeois = cercle-brugge (staged fullName Cercle Sportif Brugeois); Argentine "English High School" and "Alumni" = buenos-aires-english-high-school; "Quilmes" 1900-05 = quilmes-cricket-club; FC Zürich, Grasshoppers, FC Basel etc. by exact name.

## Unsure id pairs and conflicts
- Ajax Sportman Combinatie (Dutch 1899-1905 tables) is not linked to ajax-amsterdam: the page does not say they are the same club (record created, relation open).
- "Volharding (RAP)" is linked to rap-amsterdam as the page labels it; "Teutonia" (Uruguay 1905) vs deutscher-fussball-klub-montevideo not stated: separate record, probably the same club renamed, unchecked. "Vereinigte FC St. Gallen" vs fc-st-gallen not stated. Hannoverscher FC 1896, FC Victoria Hamburg, FuCC Eintracht Braunschweig, ARBV Hannover and the other German bracket clubs are named in notes with no link or record.
- Uruguay 1903 play-off: the page prints 29 Aug 1904; the staged `press-1903-nacional-curcc-playoff` has 28 Aug 1904 (PM: correct that event or accept).
- Spain 1904: match boxes (25 and 27 March) differ from the article prose (27 and 26 March); boxes used, both noted.
- Dutch 1901-02 play-off score layout ambiguous on the page (5-3, 2-2, 3-1); no leg assigned.

## Gaps
- Not reached: Austria (Challenge Cup finals 1899-1905 are already staged as events), Bohemia (no page tried), Belgian Group B figures (the pages print rankings only), Swiss 1898-99 table (none printed), national-language editions for Italy/Spain/Netherlands/Belgium/Switzerland, RSSSF tables, German regional champions 1898-1902 (Berlin DFuCB/VDB 1898-1905 were not retried), club foundings with printed dates (table pages print none; Wikipedia club pages not fetched: those go to the next batch).
- Match dates inside leagues are not printed on the season pages; event dates are the final's printed day, else a season/year marker (stated in each event).

## Next
1. Club pages for the new placeholders (Old Boys Basel, Anglo-American, Fortuna Basel, Skill, Verviers, Hercules, Velocitas, U.D., Quick 1890, MUE, Műegyetemi AFC, Fővárosi TC, Østerbros, Dana) for founding dates and places (en/nl/de Wikipedia).
2. Bohemia (Czech Wikipedia/RSSSF, Prague championship 1896-1905) and Austria's regional leagues; Berlin DFuCB/VDB 1898-1905 and Hamburg-Altona tables 1898-1905.
3. RSSSF cross-check of the ten failing tables (Belgium, Switzerland, Hungary 1902, Argentina 1899/1902/1904).

## Fold (R-526, 2026-12-04)
- `incoming/R-526/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 27 new, 0 identical, 3 differing, 0 squads unioned
- `era/events.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `budapesti-sc` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `magyar-uszo-egylet` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `muegyetemi-afc` differs from the top-level record (top-level kept, sources/notes merged)
