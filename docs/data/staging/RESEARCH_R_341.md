# R-341: full 2025-26 first-team squads, big five + Portugal/Netherlands (partial: about 30 of 137 clubs)

Model: Sonnet 5.5. Sources through the fetch tool only (a small model summarised each page, so every name and figure is unverified):
the clubs' own "2025-26 <club> season" pages on en.wikipedia.org (the first-team squad table, dated on the page; men who
left before the table date are mostly missing) and the Wikidata SPARQL endpoint (exact English label, footballer, full club
statements `p:P54/ps:P54`, citizenship P27, batches under 2000 characters). `python tools/data/staging.py validate --incoming R-341`:
0 errors; own check of the incoming squad entries (age at 2025, dated men): 0 implausible.

Rules used: a man is reused by name when exactly one staged/core man of the name sits in that club's squad rows since 2015
(or the one same-name man of the right era moved there; namesakes of another era were rejected: Miguel Gutierrez 1931/1956,
Alex Scott and James Hill of 1889 Hearts, Evanilson of 2002 Dortmund, Rodrigo Mora 1987, Nuno Santos 1978, Francisco Silva 1986,
Antonin Kinsky 1975, Tiago Silva 1979, Diogo Fernandes 1985, Nico Gonzalez of Juventus vs Manchester City). A new man gets a Wikidata
birth only when his club list holds the club and the label gives one man there, else a `<name>-<club>-1865` placeholder
(country = nation of the club). Country = single P27, or with several the national team in his club list (Sweden for Bardghji), else the
nation of the club. Early-name clubs reused (`ardwick`, `newton-heath`, `royal-arsenal`, `madrid-fc`, `athletic-club-de-madrid`).
Squad entries list only men not already in the club-season row. Players who left before the page's table date and men printed only
in the Transfers section are not included.

## Counts (`incoming/R-341/`)
- `people.json` 375 new (about 110 with a Wikidata birth, the rest 1865 placeholders; many are academy boys with no club statement).
- `seasons/2025-26/squads.json` 29 club rows, 710 entries (men not yet in the row).

## Clubs done (29)
Premier League (16 of 20): Arsenal, Manchester City (`ardwick`), Manchester United (`newton-heath`), Aston Villa, Liverpool, Bournemouth, Sunderland,
Brighton, Brentford, Chelsea, Fulham, Newcastle United, Leeds United, Nottingham Forest, Tottenham Hotspur, Burnley, Wolverhampton Wanderers, Crystal Palace
(18 in all; Everton and West Ham United squad tables not found in the first 200,000 characters of their pages).
La Liga: Barcelona, Real Madrid (`madrid-fc`), Atletico Madrid (`athletic-club-de-madrid`), Rayo Vallecano.
Serie A: Inter, Napoli. Bundesliga: Bayern Munich, Borussia Dortmund. Ligue 1: Paris Saint-Germain. Primeira Liga: Porto, Sporting CP. Eredivisie: PSV.

## Clubs left (not started)
Premier League: Everton, West Ham United (page squad table not located). La Liga: Villarreal, Real Betis, Celta Vigo, Getafe, Valencia, Real Sociedad,
Espanyol, Athletic Bilbao, Sevilla, Alaves, Elche, Levante, Osasuna, Mallorca, Girona, Oviedo. Serie A: Roma, Como, AC Milan, Juventus, Atalanta, Bologna, Lazio,
Udinese, Sassuolo, Torino, Parma, Cagliari, Fiorentina, Genoa, Lecce, Cremonese, Hellas Verona, Pisa. Bundesliga: RB Leipzig, VfB Stuttgart, Hoffenheim, Bayer Leverkusen,
SC Freiburg (the page's Players section printed no rows), Eintracht Frankfurt, Augsburg, Union Berlin, Gladbach, Hamburger SV, Werder Bremen, Wolfsburg, St. Pauli (and
Mainz, Heidenheim, Cologne if in the table). Ligue 1: 17 other clubs. Primeira Liga: Benfica (URL title not found), Braga and 15 others. Eredivisie: 17 other clubs.

## Gaps and notes
- Dortmund/PSG/Spurs pages were read to 100,000 characters only; squad tables sat in the first part.
- Some page titles 404 (Benfica; PSG with ".F.C." title; the working PSG title is "2025-26 Paris Saint-Germain FC season").
- Wikidata club lists are often incomplete, so many first-team men stay placeholders; a retry through Wikipedia player pages would give births.
- Bayern, Barcelona and Madrid tables are as dated on the page (Jan to May 2026): players sold earlier are absent.
- Duplicate ids to dedupe after the fold: `evann-guessand-1865` vs `-2001` (2001 used), `rayan-ait-nouri`, `rodri`, `bradley-barcola`, `sam-johnstone` (1865 vs dated).

## Next
1. The remaining 108 clubs in the order above (Spanish, Italian, German, French, Portuguese and Dutch champions first are done; then the rest by league).
2. Placeholder births through Wikipedia player pages.

## Fold (R-341, 2026-12-03)
- `incoming/R-341/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 375 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2025-26/squads.json`: 18 new, 0 identical, 11 differing, 11 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2025-26/squads.json: `internazionale-milano` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `fc-bayern-muenchen` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `crystal-palace` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `rayo-vallecano` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `tottenham-hotspur` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `sporting-clube-de-portugal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `athletic-club-de-madrid` differs from the top-level record (top-level kept, sources/notes merged)
