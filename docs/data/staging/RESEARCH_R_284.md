# R-284 research: placeholder births part 2 (lane, 2026-12-02)

Births only, no new records. `proposed/staging_corrections.json` holds 14 men (28 rows: born + confidence placeholder -> unverified). Sources through the fetch tool only: query.wikidata.org SPARQL (URLs under 2000 characters) and the Wikipedia article linked from each Wikidata item (sitelinks cited). No curl, no dead site.

## Method
As R-281: per club group, all men whose full `p:P54/ps:P54` list holds a club item and whose English label matches `^FirstName.*Surname$` of a staged placeholder (accents as `.`); then a second query for the club list and the en/es/pt/de sitelinks of each candidate. Accepted only when: one Wikidata man fits the staged id at a club the squads place him at, no other Wikidata man fits at that club, one birth statement at day/month/year precision, age 15-45 in the staged seasons, and a Wikipedia article exists to cite. Club items (checked by label): Real Zaragoza Q10308, Real Union Q726810, Real Valladolid Q10319, Sporting de Gijon Q12278, Real Sociedad Q10315, CE Europa Q856024, Real Betis Balompie Q8723, Racing Club de Ferrol Q843396, Sporting CP Q75729, Academica Q243235, S.C. Olhanense Q621259, C.S. Maritimo Q216503, C.F. Os Belenenses Q216510, Vitoria S.C. Q223450, Vitoria F.C. Q208585, G.D. Estoril Praia Q634829, Atletico Clube de Portugal Q757422, Club Athletico Paranaense Q506832, A.D. Sao Caetano Q290940, Esporte Clube Bahia Q10275139/Q198032/Q131238202, Flamengo Q17479/Q27044292/Q5136515, Botafogo de Futebol e Regatas Q106946565, Corinthians Q28681033/Q9208238/Q7579318, Flores Athletic Club Q8563923, Lomas Athletic Club Q3109337, Belgrano Athletic Club Q2400665, St. Andrew's Athletic Club Q54869782, Quilmes Atletico Club Q775966, Barracas Athletic Club Q9165982, Lobos Athletic Club Q6663820, Retiro Athletic Club Q9307574. No club item found by label for Old Caledonians, Paulistano (only a disambiguation page), Germania, Mackenzie (Q64853796 is a New Zealand school): those men were not queried.

## Counts (1865-placeholder men in squads of these clubs; (a) counted apart)
| Country | Placeholders at the listed clubs | Checked (first + last name, club item found) | Births found | Left |
|---|---|---|---|---|
| Spain (b) | 81 | 49 | 4 | 77 |
| Spain (a) | 18 men with an item, no club statement | 18 (es article exists for 2) | 1 | 17 |
| Portugal | 149 | 110 | 5 | 144 |
| Brazil | 52 (+39 at Paulistano/Germania/Mackenzie without a club item) | 12 | 4 | 48 (+39) |
| Argentina | 107 (the clubs' men; Old Caledonians and Paulistano-type clubs have no Wikidata footballers) | 107 | 0 | 107 |
| Total | | | 14 | |

Argentina: only 8 Wikidata men matched at the clubs; 6 carry century precision "1900" (Carlos Buchanan, Haroldo Ratcliff, Eduardo Duggan, Haroldo Grant, Ricardo Coulthurst, Jorge Howard: skipped), W. Stocks (initial only, Wilfredo Stocks Q9374400 1883-04-05: never infer), William Leslie (Q9374854, 1890 year precision: age 9 in the staged 1899 squad, fails). Wikidata holds almost no men of the 1890s-1900s Buenos Aires clubs.

## Accepted (14)
Spain: francisco-pineda (Q3751032, 1959-01-31, Real Zaragoza), jesus-solana (Q2628934, 1964-12-25), francisco-uria (Q1381567, 1950-02-01, Sporting de Gijon), jose-trino-arizcorreta (Q5691332, 1902-09-01, Real Sociedad; Wikidata label Trino Arizcorreta), manuel-yarza (part a: es.wikipedia prints "Vigo, 1884" and Madrid Foot-Ball Club 1904-08, Espanol F.C. 1908-11; Q109312719 also 1884, year precision).
Portugal: carlos-gomes (Q2939353, 1932-01-18), manuel-marques-sporting (Q2805250, 1917-08-08), joao-martins (Q3187281, 1927-09-03), henrique-david-atletico (Q5716671, 1926-12-05, label Henrique Ben David), jose-ramos-maritimo (Q6293793, 1899-04-21).
Brazil: alan-bahia (Q1027361, 1983-01-14), andre-rocha (Q2307210, 1984-08-19), tiago-cardoso (Q2919690, 1984-05-08) all Athletico Paranaense 2005; nei-dias (Q23893188, 1953-05-10, Flamengo 1981).

Same-man pairs for the PM (same name, same birth, dated id already staged; the dedupe tool should merge): francisco-pineda-1865 = francisco-pineda-1959 (1959-01-31, Madrid 1980-81 and Zaragoza 1985-86 are both in his Wikidata list); francisco-uria-1865 = francisco-javier-uria-1950 (1950-02-01).

## Not accepted, never guessed
- Part (a), 16 of the 18: no es/pt/de article exists (only the en article, which the method does not use): manuel-vallarino, mario-giralt, miguel-de-valdeterrazo, rafael-molera, alfonso-sena, eustaquio-celada, antonio-alonso, cipriano-prada, jose-manuel-kindelan, jose-carruana, miguel-sena, mariano-lacort, bonifacio-echeverria, apolinario-rodriguez (no Wikipedia article at all), luis-belaunde, jose-maria-castell.
- quincho-yarza (Q109312729): the es article gives conflicting births (infobox 1881, lead "ca. 1883", body "anterior a 1884"); it names Madrid FC 1904-07 and Vigo FC 1907-09. Left.
- Wikidata man found, no Wikipedia article in en/es/pt/de to cite: xavier-bonet for javier-bonet (Q19302021, 1898-09-30, CE Europa; Xavier/Javier variant), juvenal-silva (Q16040527, 1922-12-24, Sporting), verissimo-alves (Q16041251, 1920-05, Sporting).
- Club mismatch: joaquim-pacheco-setubal (Q6206331, 1926-03-30; his club list has Sporting and PSP, not Setubal).
- Age rule failed: antonio-sousa-maritimo (Q611428, 1957), carlos-fernandes-sporting (Q2939410, 1978), francisco-palmeiro-olhanense (Q5483775, 1932, age 12 in 1945), jose-neto-academica (Q6294001, 1956), jose-pedro-belenenses (Q667706, 1978).
- Same-name second man in Wikidata, not at the staged club: carlos-gomes (Q5042339 Carlos Martinho Gomes, Atletico CP: accepted for the Sporting man only).
- Spanish names with no Wikidata man at the listed clubs: all others of the 49 (89 label hits were modern men of other first names).
- Portuguese and Argentine early clubs without a Wikidata item (Old Caledonians) or Brazil's Paulistano, Germania, Mackenzie: not queried.

## Next batch ideas
1. Single-name men (Brazilian and Spanish nicknames) through the pt/es article linked from the match page that printed them.
2. The 16 part (a) men: es/pt/de articles do not exist; only the en articles could confirm (needs a brief change: allow the en article when it names the club and the birth).
3. Clubs already queried by R-281 but with first names that differ by accent (Wikidata `skos:altLabel` and es/pt labels, not queried here).

## Fold (R-284, 2026-12-02)
- `incoming/R-284/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
