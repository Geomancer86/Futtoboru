# RB3-ARG-CAP2: grounds of the Argentine Primera and Nacional clubs, 1973-89

Output: `grounds_period_capacity_1973-89_RB3-ARG-CAP2.json` (71 rows keyed by ground id; JSON parses with `json.load`, utf-8). Shape follows RB3-ARG-CAP: `capacities[]` (value, years, status, quote, sources), plus `works`, `moves`, `largestDatedCrowd`.

## Result
- 71 grounds. 32 have a researched row (opening, works, moves, notes); 39 are crowd-only (interior and small clubs, no ground source read).
- Capacities: 21 entries. sourced 1 (Newell's about 32,000 from 1973, two reads of the same es page), unverified 16, differs 4. The rest have no 1973-89 capacity printed: the es pages of Boca, Independiente, Racing, Estudiantes, Argentinos, Platense, Colon, Union, Belgrano, Atletico Tucuman print none dated to the window.
- Rule kept: a derived lower bound is not a capacity. `largestDatedCrowd` is the largest `ENTRADAS` (tickets sold) in the staged MATCHDAY2/3 CSVs for the ground where the match was printed (or, if the ground is blank, the home club's ground, except where a known displacement applies). Labelled lower bound only, confidence `unverified`. Ground basis is in each row (`printed` or `assumed-home`).

## The 1978 works (es Wikipedia)
- River, Monumental: club-run remodel without Ente Autarquico Mundial 78 money; third upper tier, wooden seats, Autotrol scoreboard, lighting. River played at Huracan 1977-78 (CSV 29 + 14 home matches).
- Velez, Amalfitani: works from 1977, new south high platea in 1978; capacity 49,540 (text) / 49,543 (infobox) / 49,318 (WC table). Velez played at Ferro in 1977.
- Rosario Central, Arroyito: EAM 78 built the upper popular stands and the other half of the platea alta; 46,755 after the works (WC table: 41,465). Central used Newell's ground 1976-78 per CSV (reason not printed).
- Cordoba (Kempes): new, EAM 78, opened 16 May 1978; WC table 46,986. Talleres, Instituto, Racing (C) and Belgrano then used it.
- Mendoza (Malvinas Argentinas, first Ciudad de Mendoza): new, opened 14 May 1978, architect Vinoly; 42,000 (mendoza.gov.ar) vs 47,542 (WC table); renamed 1982.
- Mar del Plata (Minella): new, opened 21 May 1978; WC table 42,563, es page 35,180 (current) and a 42,373 crowd on 2 Jun 1978.

## Moves and shared grounds
- San Lorenzo: Gasometro closed 2 Dec 1979, demolished 15 Aug 1981; CSV shows 1980 Huracan, 1981 Ferro, 1983 Velez, 1984 Atlanta, 1985-87 Boca, 1987-89 Huracan.
- Racing: Cilindro closed 17 May 1981, reopened 12 Oct 1983; six host grounds listed by es.
- Argentinos: home matches at Ferro from 1983 (es), CSV 1983-89. Platense: Atlanta 1976-81, new Vicente Lopez ground 22 Jul 1979, lights 29 Sep 1982; Deportivo Armenio used it 1987-89.
- Gimnasia y Esgrima de Jujuy: 23 de Agosto opened 18 Mar 1973. Talleres left La Boutique at the end of the 1970s and came back in 1989.

## Conflicts
1. Boca-River Nacional final, 22 Dec 1976 at Racing: es 100,090, CSV ENTRADAS 69,099.
2. Argentinos: es says first-division use ended 1981 but the move to Ferro is 1983; CSV shows Atlanta 1974-82.
3. Velez capacity three figures; Central, Mendoza, Mar del Plata WC table vs stadium page.
4. Monumental opening 25 vs 26 May 1938 on the same page; Ferro 1904 vs 1905.
5. WC table to stadium mapping is inferred from a flattened page (one read).

## Sources and limits
- es.wikipedia stadium pages (read once each through the fetch tool, which summarises; pages over 100,000 chars read only to that offset), en La Doble Visera, mendoza.gov.ar. Not reached: RSSSF, club sites, El Grafico.
- Dead (404, never retried): es Estadio_Malvinas_Argentinas_(Mendoza), Estadio_Libertadores_de_America_(Doble_Visera), Estadio_Manuela_Pedraza_y_Cramer, Estadio_Gigante_del_Norte, Estadio_Eva_Peron_(Junin).
- Not covered: Tigre, Temperley, All Boys, Nueva Chicago, San Telmo, Deportivo Espanol, Gimnasia y Tiro (Salta), Chaco For Ever, Cipolletti, Godoy Cruz, San Martin (Mendoza), and the 39 crowd-only grounds. Ids not in the 1965 pack are `proposed` (`idStatus`).
- CSV caveat: 15 of the 71 grounds' crowds come from blank-ground rows assumed at the home ground; the unmapped printed names (Palpala, Ledesma, Lipton, Olimpo Bahia Blanca and others, about 130 rows) are left out.

## Next
1. Second reads (stadium pages are one read each) and the interior and Gran Buenos Aires clubs not covered.
2. A Spanish-press or RSSSF source for the 1976 final crowd and capacities by year.
3. Resolve the WC table mapping by reading each venue's own page for 1978.

## Fold (RB3-ARG-CAP2, 2026-12-09)
- `incoming/RB3-ARG-CAP2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_period_capacity_1973_89_RB3-ARG-CAP2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): folded like RB3-ARG-CAP as proposed/grounds_period_capacity_1973_89_RB3-ARG-CAP2.json. The 4 differs capacities (Minella, Malvinas Argentinas, Arroyito, Amalfitani, all 1978) set to value null at the fold with the lane's figure in readings and the other figure(s) in the quote; largestDatedCrowd stays a lower bound, never a capacity.
