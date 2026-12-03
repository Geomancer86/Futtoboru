# R-344: full 2025-26 first-team squads, big leagues part 2 (in progress)

Model: Sonnet 5.5. Method as in RESEARCH_R_341.md: each club's "2025-26 <club> season" page on en.wikipedia.org, fetched through the
fetch tool (a small model summarised each page, so every name is unverified); the squad table as dated on the page (dates range from
10 Sep 2025 to 25 May 2026; men who left before the date are mostly missing). Births from the Wikidata SPARQL endpoint through the fetch
tool: exact English label, a club label containing the club's name among the man's full club statements (`p:P54/ps:P54`), single P27
citizenship as the game slug (United Kingdom read as england); men with several citizenships get the nation of the club as country; a
Wikidata birth outside 1986-2012 is rejected as a namesake unless the man is a known veteran (Modric, Cazorla, marked by hand); no row
means a `<name>-<club>-1865` placeholder. Reuse: a staged man of the same name born 1986-2012, or a placeholder carrying the club id,
is reused (preferring the one in the club's squad rows since 2012). Squad rows list only men not already in the club-season row.
Rejected namesakes: Pablo Ibanez 1981, Roberto Fernandez 1956, Hugo Alvarez 1985, Jose Neto 1935.

## Clubs done
See `seasons/2025-26/squads.json` rows of this folder (club ids): everton, west-ham-united, sport-lisboa-e-benfica, villarreal-cf,
real-betis, rc-celta-de-vigo, getafe-cf, real-sociedad, rcd-espanyol, athletic-club-bilbao, sevilla-fc, deportivo-alaves, elche-cf,
levante-ud, girona-fc, real-oviedo, as-roma, como-1907, ac-milan, juventus, atalanta-bc.

## Dead sources (page has no squad table in the text read)
SC Freiburg (season page "Players" section empty; the club page squad is dated 1 Sep 2026 = 2026-27, not used), Valencia, Osasuna,
Mallorca (page title 404). Sassuolo, Torino, Parma titles tried: 404.
