# RB3-NAT-BRURU: Brazil and Uruguay full internationals 1965-72, managers (D88)

Files: `intl_matches_bra_uru_1965-72_RB3-NAT-BRURU.csv` (157 rows), `intl_managers_bra_uru_RB3-NAT-BRURU.csv` (44 rows). The Argentina match lists were JSON (`internationals_1965-66.json`, lineups); no ARG CSV exists, so the CSV columns are new: country, date, opponent, venue, city, home_away, competition, score_for/against (the country first), coach, confidence, sources, notes. Confidence words as ARG: `sourced` = two reads agree, `low` = one read.

## Sources (plain GET, one client)
- Brazil: RSSSF "Arquivo da Selecao Brasileira" (rsssf.org/tablesb/braz-intres*.html: per match date, class, competition, stadium, city, coach) and en Wikipedia "Brazil national football team results (1950-1969)/(1970-1989)".
- Uruguay: RSSSF "Uruguay - International Results" (uru-intres.html: date, city, score, competition) and es Wikipedia "Anexo:Partidos de la seleccion de futbol de Uruguay". en Wikipedia has no Uruguay results page for these years.
- Managers: en and pt Wikipedia Brazil lists; es and en Wikipedia Uruguay pages (years only). No federation page read.

## Matches (full internationals only)
Brazil 88: 1965 10, 1966 17, 1967 4, 1968 21, 1969 9, 1970 15, 1971 7, 1972 5. 85 sourced, 3 low.
Uruguay 69: 1965 11, 1966 10, 1967 11, 1968 8, 1969 7, 1970 9, 1971 6, 1972 7. 67 sourced, 2 low.
Excluded: RSSSF "unofficial" friendlies (v Arsenal 1965) and all Olympic qualifier/Games sides ("restritivo", coach Antoninho).
The 1967 Sudamericano: Uruguay 5 matches (Montevideo, 17 Jan-2 Feb); Brazil did not play it. Brazil v Uruguay meet 7 times, all agree on both sides.

## Gaps and conflicts
- Brazil rows only in RSSSF (low): 21 Nov 1965 v Hungary 5-3 (Moreira), 6 Nov 1968 v FIFA XI 2-1, 26 Apr 1970 v Bulgaria 0-0.
- 7 and 11 Aug 1968 v Argentina: counted official by RSSSF Brazil, left out by the ARG lane (Rio/Minas combined side). Kept, noted.
- Competition names differ: RSSSF says friendly where en Wikipedia names Copa Rio Branco 1968 (two Brazil-Uruguay games; Uruguay RSSSF/es also say Rio Branco, kept as `copa-rio-branco`), Taca Jorge Chavez/Santos Dumont (Peru, Jul 1968) and Copa Emilio Garrastazu Medici (Mexico, Sep 1970). Brazil rows keep `friendly` and say so in notes.
- Uruguay: 24 Apr 1965 (RSSSF) v 25 Apr (es) v Paraguay, Artigas Cup (low); 29 Jun 1972 v USSR is RSSSF only (low).
- Uruguay venues (stadium) and coaches per match: not found (city only); the Uruguay RSSSF page has no coach column.
- Brazil Dec 1968: en gives Yustrich 17 Dec; pt/RSSSF 19 Dec (Moreira took 17 Dec). Row low.
- Uruguay manager end years differ: Rodriguez 1976 vs 1975-77, Borras 1982-87 vs 82-86, Fleitas 1987-88 vs 87; Corazzo 1967 is es only. Rows low. All Uruguay dates are years: the switch dates inside 1965 (Milans to Viera) and 1967 are not found.

## For a code lane
- `selection-brazil-1964-feola` (to 1966-07-19): confidence low to sourced (en, pt, RSSSF agree).
- `selection-brazil-1966-interim` (no person): fill the stints Moreira 1967-06-25 to 1968-12-17 (with Zagallo, Antoninho, Yustrich stand-ins), Filpo Nunez, Froner. Saldanha and Zagallo 1970 rows: low to sourced.
- Brazil 1975-89: no rows yet (selection-brazil-1974 is a placeholder): add Brandao, Coutinho, Tele Santana x2, Parreira 1983, Edu Coimbra, Evaristo, Carlos Alberto Silva, Lazaroni (all sourced, en + pt).
- Uruguay: replace the single 1900 row with 1950-89 spells from the manager CSV (Lopez, Corazzo, Bagnulo, Castro, Fernandez, Milans, Viera, Hohberg, Porta, Schiaffino, Rodriguez, Bentancor, Maspoli, Borras, Fleitas, Tabarez); dates inside years are placeholders.
- Windows: use the match CSV dates, in particular Copa Rio Branco (Jun-Jul 1967 Montevideo, Jun 1968 Brazil), the 1967 Sudamericano (Montevideo), the 1966 and 1970 World Cups and qualifiers, Copa Roca Jul 1971 (Buenos Aires, Brazil-Argentina), Taca Independencia Jun-Jul 1972.
- Opponent names are lower-case English words, not ids; map to country ids in the code lane. Competition ids are proposals.
