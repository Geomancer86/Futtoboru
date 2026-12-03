# R-344: full 2025-26 first-team squads, big leagues part 2 (partial: 42 clubs)

Model: Sonnet 5.5. Method as in RESEARCH_R_341.md: each club's "2025-26 <club> season" page on en.wikipedia.org, fetched through the
fetch tool (a small model summarised each page, so every name is unverified); the squad (or appearances) table as dated on the page
(dates range from 10 Sep 2025 to 25 May 2026; some pages print no date; men who left before the date are mostly missing). Births from
the Wikidata SPARQL endpoint through the fetch tool: exact English label, a club label containing the club's name among the man's full
club statements (`p:P54/ps:P54`), citizenship P27 as the game slug (United Kingdom read as england); men with several citizenships get
the nation of the club as country; a Wikidata birth outside 1986-2012 is rejected as a namesake unless a veteran is confirmed by hand
(Modric, Cazorla, Pedro, Pavoletti, Trimmel, Sippel, Gulacsi); no row means a `<name>-<club>-1865` placeholder. Reuse: a staged man of
the same name born 1986-2012, or a placeholder carrying the club id, is reused (preferring the one in the club's squad rows since
2012). Squad rows list only men not already in the club-season row. Rejected namesakes: Pablo Ibanez 1981, Roberto Fernandez 1956,
Hugo Alvarez 1985, Jose Neto 1935. `python tools/data/staging.py validate --incoming R-344`: 0 errors; own age check of incoming
squad entries (dated men, 2025 minus birth year, 15..41): 0 implausible; `squad_age_check.py` 0.

## Counts
`people.json` 819 new men (240 with a Wikidata birth, the rest 1865 placeholders; many academy boys have no club
statement); `seasons/2025-26/squads.json` 42 club rows (1132 entries).

## Clubs done (42)
England: Everton, West Ham United. Portugal: Benfica (`sport-lisboa-e-benfica`, page title "2025-26 S.L. Benfica season").
La Liga (13): Villarreal, Betis, Celta, Getafe, Real Sociedad, Espanyol, Athletic Bilbao (`athletic-club-bilbao`; `athletic-club` also
exists in clubs.json, the two ids should be merged by the PM), Sevilla, Alaves, Elche, Levante, Girona, Oviedo.
Serie A (13): Roma, Como, Milan, Juventus, Atalanta, Bologna, Lazio, Udinese, Cagliari, Fiorentina, Lecce, Cremonese, Hellas Verona
Bundesliga (11): RB Leipzig, Stuttgart, Leverkusen, Frankfurt, Augsburg, Union Berlin, Gladbach, Hamburg, Bremen, Wolfsburg,
Heidenheim.
Ligue 1 (2): Marseille, Monaco.

## Dead sources (page has no squad table in the text read)
SC Freiburg (season page "Players" section empty; the club page squad is dated 1 Sep 2026 = 2026-27, not used), Valencia, Osasuna,
Hoffenheim, St. Pauli, Mainz (pages without a squad table in the first 100,000 characters read; St. Pauli/Mainz may hold one later in the page), Real Mallorca
(title 404), Sassuolo, Torino, Parma, Genoa, Pisa (titles tried 404: "US Sassuolo Calcio", "U.S. Sassuolo Calcio", "Torino FC", "Torino F.C.",
"Parma Calcio 1913", "Parma Calcio", "Genoa CFC", "Pisa SC").

## Clubs left
La Liga: Valencia, Osasuna, Mallorca (titles/tables to find). Serie A: Sassuolo, Torino, Parma, Genoa, Pisa. Bundesliga: Freiburg,
Hoffenheim, Mainz, St. Pauli, Cologne (`1-fc-koeln`). Ligue 1: Lille, Lyon, Lens (row exists), Nice (row exists), Rennes, Strasbourg,
Toulouse, Brest, Lorient, Angers, Nantes, Metz, Auxerre, Le Havre, Paris FC. Primeira Liga: Braga and 16 others. Eredivisie: 17 clubs
(Ajax, Feyenoord, Twente, Utrecht, AZ and NEC have only the final-XI rows).

## Next
1. Remaining clubs above; for a page with no table in the first 100,000 characters, read `offset=100000`/`200000` (Everton, West Ham and
   Benfica kept the table at the end of the page, under "Appearances and goals").
2. Placeholder births through Wikipedia player pages (the Wikidata label-plus-club filter returns about 35 percent of a squad).
3. Merge `athletic-club` and `athletic-club-bilbao` (two club ids for one club).

## Fold (R-344, 2026-12-03)
- `incoming/R-344/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 819 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2025-26/squads.json`: 39 new, 0 identical, 3 differing, 3 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2025-26/squads.json: `real-sociedad` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `lazio` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `vfb-stuttgart` differs from the top-level record (top-level kept, sources/notes merged)
