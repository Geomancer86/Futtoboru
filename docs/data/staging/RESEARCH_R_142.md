# R-142: the 1950 World Cup (Brazil)

Validated: `python tools/data/staging.py validate --incoming R-142` -> 0 errors.

## Sources read (fetch tool, no block, no dead site)
en.wikipedia: "1950 FIFA World Cup" (qualification, venues, summary), "... qualification", "... Group 1", "... Group 2", "... Group 3", "... Group 4", "... final round", "... squads" (read in three slices; the extractor dropped the Brazil and England rows of slice one only partly, Chile's first five rows came from the first slice), "Maracanazo", "Independência Stadium", "Estádio Vila Capanema", "Estádio Ilha do Retiro", "Estádio dos Eucaliptos", "Ademir Menezes", "Jules Rimet", "Alcides Ghiggia", "Juan Alberto Schiaffino", "Obdulio Varela", "FK Partizan", "Red Star Belgrade", "HNK Hajduk Split", "Malmö FF", "IFK Norrköping", "IF Elfsborg", "The Strongest", "Club Bolívar", "Club América", "C.D. Guadalajara"; pt.wikipedia "Sport Club Internacional".
Dead (404, not retried): en "1950 FIFA World Cup Final Round" (the lower-case "final round" works), "Estádio Independência" (a disambiguation page; "Independência Stadium" works), "Estádio Durival Britto e Silva" (Vila Capanema works), "Real Club España (Mexico)". Wikidata not used (the squads page prints births).

## Counts (incoming/R-142)
events 22: the 20 finals matches not yet staged (Group 1 x6, Group 2 x6, Group 3 Sweden-Paraguay, Group 4 Uruguay-Bolivia, final round x6) with scorers, referees, crowds and both XIs (manager, page position labels; final-round matches 1, 3, 4 and 5 carry names only where the extract lost the labels), plus the qualifying note and the tournament summary; the two Group 3 matches staged by R-140 (Sweden 3-2 Italy, Italy 2-0 Paraguay) are NOT duplicated: `proposed/staging_corrections.json` appends the missing Sweden and Paraguay positions, the Group 3 table and the group context to their notes (2 event note rows). The decider Uruguay 2-1 Brazil (16 Jul 1950, Maracanã, Friaça 47, Schiaffino 66, Ghiggia 79) and USA 1-0 England (29 Jun 1950, Belo Horizonte, Gaetjens 38) carry both XIs.
people 184 new (Jules Rimet, the 1950 squad men not yet staged; 95 existing men reused); grounds 4 (Independência, Ilha do Retiro, Vila Capanema, Eucaliptos; Maracanã and Pacaembu already staged); clubs 11 (Partizan, Red Star Belgrade, Hajduk Split, Malmö FF, IFK Norrköping, IF Elfsborg, The Strongest, Bolívar, Club América, Guadalajara, Internacional Porto Alegre) with en + es histories and a pt history for Internacional; squads `seasons/1950/squads.json` 77 club rows (208 of the 278 squad men; the rest play for clubs without a record); person bios en + es for Ademir, Varela, Rimet, Ghiggia, Schiaffino; corrections 4 (the two event notes; Víctor Rodríguez Andrade's 1865 placeholder born -> 1927-05-02 and confidence -> unverified).
Brazil's and Spain's single-name men are staged as printed (first name empty, `knownAs`). Yugoslavia staged as `serbia` (proposal 8); Hajduk is `croatia`.

## Conflicts and unsure
- Same man, different printed birth (existing id reused, not changed; the squads page value is printed here): Zizinho (staged 14 Sep 1921, page 1922), Ademir (staged 8 Nov 1922 = his own article; the squads page extract printed 6 Nov), Noronha (staged 25 Nov 1918, page 25 Sep), Vicente Arraya (1922 v 1921), José Bustamante (1921 v 1922), Mario Mena (28 Jul 1928 v 28 Feb 1927), Jimmy Dickinson (staged 1925-04, page 25 April), Alfredo (year-only 1920 staged, page 1 Jan 1920).
- Squads-page extraction is coarse: Brazil, England, Mexico, Spain, Switzerland, Yugoslavia, Chile slices came back as one-line lists from a summariser; counts per team look right (22 Brazil, 21 England, 22 Mexico, 22 Spain, 22 Switzerland, 22 Yugoslavia, 22 Chile, 20 Bolivia, 22 Italy, 22 Paraguay, 21 Sweden, 18 United States, 22 Uruguay), but a birth day could be wrong on any row; re-check at promotion. Mexico's Navarro, Paraguay's Baez and Armando González have no birth printed (1865 placeholders); Paraguay's Enrique Avalos, Alberto González and Marcelino Vargas are year-only.
- The Independência page prints USA-England as 19 June; the group, main and squads pages say 29 June (29 June staged). The page also opens the ground on 25 June 1950.
- Attendances: the decider 173,850 paid on the final-round page, 199,954 on the main page, "possibly over 200,000" (Maracanazo page); all three are in the event note. The Spain-Chile 29 June crowd (19,790) comes from the Group 2 page only (the main page extract was cut off).
- The group pages' team headings are misaligned (Group 2, 3 and the decider); each XI was assigned by its manager. Group 1 XIs were assigned the same way and match the scorers.
- The 1950 final round had no final: the table decided the title (Uruguay 5 points, Brazil 4).
- Position labels for final-round matches 1, 3, 4, 5 were lost in the extract and are not staged.
- Peñarol is staged under `curcc`, Real Madrid under `madrid-fc`, Arsenal under `royal-arsenal`, Manchester United under `newton-heath`, Palmeiras under `palestra-italia-sao-paulo`, Atlético Bilbao under `athletic-club`, Lausanne-Sport under `lausanne-fcc`, as earlier seasons do. Central Español (two men) not mapped: unsure it is the staged `central-football-club-montevideo`.
- Ilha do Retiro's opening date is garbled in the extract (only "July 4, 1937"): staged by year. Vila Capanema capacity: 10,000 on the 1950 venue table, 20,000 on its own page (10,000 staged).

## Gaps
- Squad rows missing for clubs without a record (their men are in people.json): Real España, Atlas, Asturias, Marte and six other Mexican clubs; La Chaux-de-Fonds, Cantonal Neuchâtel, Young Fellows and five other Swiss clubs; Dinamo Zagreb, Naša Krila; Litoral de Cochabamba (5), Ferroviario La Paz (4) and three other Bolivian clubs; Atalanta (2), Valladolid; five Swedish clubs; all ten United States clubs (Simpkins-Ford 5, Philadelphia Nationals 3); Central Español (2).
- Not done: referees and managers as person records; Group 1 and final-round XIs for the position labels lost; the qualifying matches (dates and scores) one by one; Maracanã construction details beyond the staged ground; India's withdrawal source beyond the qualification page.

## Next
1. The clubs of the gap list that have en pages (Real España, Atalanta, Valladolid, Dinamo Zagreb, Litoral, Ferroviario, the US clubs) as records, then their squad rows.
2. The 1950 qualifying matches one by one (Group 5-6 Europe, Americas) with dates and scores.
3. 1954 World Cup (Switzerland) as the next in the series, or the 1948 Olympic tournament.

## Fold (R-142, 2026-12-02)
- `incoming/R-142/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 184 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1950/squads.json`: 76 new, 0 identical, 1 differing, 1 squads unioned
- `text/en/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- `text/pt/history.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1950/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
