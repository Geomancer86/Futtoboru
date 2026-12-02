# R-189: Rest of the world 1966-70

Validated: `python tools/data/staging.py validate --incoming R-189` -> 0 errors.

## Counts
- events 165 (all `press`, news-only): 1968 Mexico City Olympic football (all 32 matches, group tables, final standings, the final with both XIs); CONCACAF Championship 1967 (15 matches, table) and 1969 (15 matches, table); AFCON 1968 (16 matches, tables) and 1970 (16 matches, tables); 1968 AFC Asian Cup (10 matches, table); 1970 Asian Games football (23 matches, five group tables, final standings); Mexican Primera Division 1966-67 to 1970-71 full tables (1970-71 as two group tables), champions and Copa Mexico finals; Japan Soccer League 1967-70 tables and champions list; Turkish league 1966-67 to 1970-71 tables and champions list; Israel Liga Leumit 1968-69 and 1969-70 tables; Egypt Premier League 1966-67 table and the 1967-71 gap; Ghana champions 1966-70; African Cup of Champions Clubs finals 1966-70; 1967 United Soccer Association and NPSL (tables, finals), NASL 1968, 1969, 1970 (tables, finals, champions); US Open Cup finals 1966-70.
- clubs 11 (Atlanta Chiefs, Kansas City Spurs, Rochester Lancers, Oakland Clippers, Baltimore Bays, Los Angeles Wolves, Greek American AA, Elizabeth SC, TP Englebert, Ismaily, Mitsubishi Motors), people 13 (the Olympic final men not yet staged), en + es histories for all 24.

## Checks done in code
- Every league table: W+D+L = P, 2W+D = Pts, total GF = total GA (Mexico 1970-71: the two groups together, 707 each); all pass.
- Every group/round-robin table of the Olympics, CONCACAF 1967/1969, AFCON 1968/1970, Asian Cup 1968 and Asian Games 1970 recomputed from the staged scores (2 points a win): all rows agree with the printed tables.
- NPSL/NASL tables use 6 points a win, 3 a draw plus a point per goal (up to three a game); only games = W+L+T was readable and rows are quoted as printed.

## Sources read (fetch tool)
en.wikipedia season/tournament pages (listed per event); the 1968 Olympic team-squads page (Hungary and Bulgaria squads with births and clubs); de.wikipedia Olympische Sommerspiele 1968/Fussball (final XIs, substitutions, coaches).
Dead or not found: en.wikipedia pages "1967 United Soccer Association season", "1967 NPSL season", "1966-67 and 1967-68 Liga Leumit" (HTTP 404; the 1967 data came from the United Soccer Association and National Professional Soccer League (1967) pages); "List of Egyptian Premier League champions" (404). No other site was tried; no bot checks hit.

## Conflicts and unsure
- Olympic final: Bulgarian goal is Veselinov 22' (en) v Dimitrow 20' (de); Hungary goals 40/41/49/62 (en) v 41/42/49/62 (de); coach Lakat (en squads page) v Sos (de). The XIs come from the de page, names matched to the en squads page (Bulgarian names de-transliterated by that page).
- Olympic quarter-final Mexico v Spain: Cuauhtemoc, Puebla (en) and Puebla (de); the en page chunk first read it as "Mexico v France" (a page-structure glitch; the scorers Morales 34', Pereda 48' belong to Mexico v Spain, Japan v France is separate).
- Olympic group match Spain-Japan referee printed as Erwin Hieger (Austria) while the same name is Peru on 15 October.
- Brief says Cruz Azul champions "1969 and 1970": the pages give Cruz Azul 1968-69 (first title) and Guadalajara 1969-70; Cruz Azul is second in 1969-70 and fourth in Group 1 of 1970-71 (America champions).
- Japan: season pages say Toyo Industries champions 1967 and 1968 (third and fourth titles) while the JSL list prints Mazda SC (the same club's later name) in those years and 1970; Mitsubishi Motors' first title is 1969. 1970 table: Toyo Industries "fifth title".
- Title counts disagree between Turkish season pages and the champions list (Besiktas 5th/10th, Fenerbahce 5th/14th and 6th/15th, Galatasaray 3rd/4th and 4th/5th).
- 1968 NASL page: Atlanta average attendance 5,794 (table) v 5,626 (attendance table). 1967 USA final attendance 17,842 v 17,824 on one page. 1969 CONCACAF attendance 10,234 printed twice.
- Hong Kong has no country slug (omitted from scopes); Netherlands Antilles netherlands; Burma myanmar; Khmer Republic cambodia; South Vietnam vietnam; Republic of China taiwan; UAR egypt; Congo-Kinshasa democratic-republic-of-the-congo; Congo-Brazzaville republic-of-the-congo; Czechoslovakia czech-republic.
- Names in match notes are ASCII-folded where typed from the pages; XI names keep accents.
- Wikidata SPARQL was not used: the 13 new men have birth dates from the squads page (club printed there); no birthplaces staged.

## Gaps
- No line-ups printed for any CONCACAF, AFCON, Asian Cup or Asian Games match; Olympic XIs only for the final (squads for other teams not read).
- Egypt 1967-71 league not played; Ghana league has only champions (no tables, runners-up); Israel 1966-67 and 1967-68 (404) and Maccabi/Hapoel club histories not done; Mexican Segunda, Campeon de Campeones, US Open Cup results beyond finals, Egyptian and Ghanaian cups not reached.
- African Cup of Champions Clubs 1966/1967/1970 finals only as one-line summaries (the main page gives no dates or scorers).
- Clubs new to staging only for the US, Congo, Egypt and Japan; Mexican, Turkish and Israeli clubs already staged were not re-checked beyond table names; Stade d'Abidjan, Etoile Filante, Asante Kotoko 1967-70 detail, Toluca and Cruz Azul histories not written.

## Next
1. Hungary/Bulgaria/Japan/Mexico 1968 Olympic squads as squad entries; Olympic final minute-by-minute; Israel 1966-68 and Maccabi/Hapoel Tel Aviv histories.
2. Mexican Segunda and Campeon de Campeones 1966-70; Egyptian and Ghanaian cups; Stade d'Abidjan/Etoile Filante/Asante Kotoko 1966-70 continental runs; US Open Cup early rounds.
3. NASL player/coach rosters 1968 (Kowalik, McParland, Motaung, Delroy Scott) with Wikidata births.

## Fold (R-189, 2026-12-02)
- `incoming/R-189/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 165 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 24 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
