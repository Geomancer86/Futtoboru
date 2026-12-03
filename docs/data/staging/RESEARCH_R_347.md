# R-347: full 2025-26 first-team squads part 3 (partial: 24 clubs)

Model: Sonnet 5.5, about 100 minutes. Method as in RESEARCH_R_341.md / RESEARCH_R_344.md: the club's "2025-26 <club> season" page
(en.wikipedia.org; fr.wikipedia.org "Saison 2025-2026 du ..." for French clubs with no en page; de.wikipedia.org "Saison 2025/26"
for Mainz), read through the fetch tool (a small model summarised each page, so every name is unverified); squad table as dated on the
page. Births: Wikidata SPARQL through the fetch tool (exact English label, club label holding the club name among the man's full
club statements `p:P54/ps:P54`, citizenship P27 as game slug; several citizenships = nation of the club; a birth outside 1986-2012 is
rejected as a namesake; two different births for one label = placeholder). No row = `<name>-<club>-1865` placeholder. Reuse of staged men:
same name in the club's 2021-26 squad rows, or the single dated man of the name born 1986-2012, or a placeholder carrying the club id.
Squad rows list only men not already in the club-season row. `staging.py validate --incoming R-347`: 0 errors; own age check of incoming
dated men (2025 minus birth year 15..41): 0 implausible; `squad_age_check.py` 0.

## Counts
`people.json` 563 new men (52 with a Wikidata birth, the rest 1865 placeholders); `seasons/2025-26/squads.json` 24 club rows, 672 entries.

## Clubs done (24)
Ligue 1 (12): Lille, Lyon, Strasbourg, Rennes (`stade-rennais-fc`), Paris FC, Brest, Lorient, Nantes, Toulouse (`toulouse-fc`), Auxerre, Metz, Le Havre
(Toulouse, Brest, Lorient, Nantes, Auxerre, Metz, Le Havre from fr.wikipedia season pages; table dates 15 Sep 2025 to 30 Jun 2026, Toulouse undated).
Primeira Liga (3): Braga (only the goal-scorers table "as of 14 May 2026": the squad table was not found, so 20 men, not the full squad), Alverca, Nacional.
Eredivisie (6): Ajax, Feyenoord, Twente, Utrecht, AZ, Go Ahead Eagles (`go-ahead-deventer`). Bundesliga (3): Köln, St. Pauli (16 May 2026), Mainz (de.wikipedia, 15 May 2026).
Wikidata births were run for 18 of the 24 clubs only (Lille, Lyon, Strasbourg, Rennes, Paris FC, Brest, Lorient, Nantes, Toulouse, Auxerre, Metz, Le Havre, Köln, Mainz, St. Pauli,
Ajax, Twente, AZ); Braga, Alverca, Nacional, Feyenoord, Utrecht, Go Ahead Eagles are placeholders only (queries not run: the Wikidata URLs were prepared but time ran out).
Rennes: the first query used the token "rennes" and returned nothing; the club label is "Stade Rennais", rerun with "rennais".

## Dead sources
- en.wikipedia season page missing (404) or no table: Angers (fr page has no squad section in the first 200,000 characters), Toulouse/Brest/Lorient/Nantes/Metz/Auxerre/Le Havre/
  Famalicao/Vitoria SC/Gil Vicente/Estoril/Moreirense/Casa Pia/Rio Ave/Santa Clara/Arouca/Estrela/Tondela/AVS (no en page; the club article squads are dated Sep 2026 = 2026-27, not used).
- Eredivisie: no en page for Heerenveen, Groningen, Sparta, NEC, Fortuna Sittard, Heracles, PEC Zwolle, NAC, Telstar, Volendam, Excelsior; nl.wikipedia "<club> in het seizoen 2025/26" 404 or
  a disambiguation page (Heracles page names only 12 men, not used). nl.wikipedia season pages for Groningen/Heracles/PEC are disambiguation pages.
- Osasuna, Valencia, Hoffenheim, Mainz (en): raw wikitext holds transfers/scorers only, no squad table; es.wikipedia "Valencia Club de Fútbol 2025-26" and "Club Atlético Osasuna 2025-26"
  and de.wikipedia "TSG 1899 Hoffenheim/Saison 2025/26" 404.
- Feyenoord page read at offset 100000 (table at the end); Twente/Utrecht/AZ/Ajax tables sit in the first 100,000 characters.

## Clubs left
Ligue 1: Angers. Primeira Liga: Famalicao, Vitoria SC, Gil Vicente, Estoril, Moreirense, Casa Pia, Rio Ave, Santa Clara, Arouca, Estrela da Amadora, Tondela, AVS (and Braga full squad).
Eredivisie: Heerenveen, Groningen, Sparta, NEC, Fortuna Sittard, Heracles, PEC Zwolle, NAC, Telstar, Volendam, Excelsior. Retry list not solved: Valencia, Osasuna, Hoffenheim, Mallorca,
Sassuolo, Torino, Parma, Genoa, Pisa, Freiburg (no title found for Mallorca/Sassuolo/Torino/Parma/Genoa/Pisa/Freiburg in this session; not retried beyond the titles of R-344).

## Next
1. Wikidata births for Braga, Alverca, Nacional, Feyenoord, Utrecht, Go Ahead Eagles (the same query shape, club tokens "braga", "alverca", "nacional", "feyenoord", "utrecht", "go ahead").
2. Foreign-language wikis (pt/nl/it/es/de) by season-page title for the clubs left; en has no pages for most of them.
3. `staging.py dedupe` after the fold: several new placeholders may equal an older `<name>-1865` placeholder of another club.

## Fold (R-347, 2026-12-03)
- `incoming/R-347/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 563 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2025-26/squads.json`: 23 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2025-26/squads.json: `az-alkmaar` differs from the top-level record (top-level kept, sources/notes merged)
