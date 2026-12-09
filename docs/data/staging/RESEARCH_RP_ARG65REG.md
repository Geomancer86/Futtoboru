# RP-ARG65REG: Argentine regional leagues 1965 (es Wikipedia, one request per step)

Output: proposed/leagues_1965_RP-ARG65REG.json. Scope reached: Córdoba, Tucumán, Mendoza, Bahía Blanca, Santa Fe, Rosario, Mar del Plata, Salta, San Juan champions; Nacional 1967 link. Verified = two reads of the same cell agreed.

## Key findings
- In 1965 several "Ligas" did not exist under that name: Tucumán's body was the Federación Tucumana (Liga Tucumana founded 1977-02-05 by merging three leagues); Rosario's was the Asociación Rosarina (es "Liga Rosarina de Fútbol" page covers 1905-1930 only); Santa Fe's Liga Santafesina (1931) was won in 1963-66 by "Unión (Reserva)".
- 1965 champions: Córdoba Racing (verified), Tucumán Sportivo Guzmán (verified), Mendoza Independiente Rivadavia (verified), Bahía Blanca Olimpo (verified), Santa Fe Unión (Reserva) (1 read), Rosario Newell's Old Boys (1 read), Mar del Plata San Lorenzo (1 read), Salta Central Norte (1 read), San Juan Peñarol (1 read).
- NO page read prints a 1965 first-division club list for any league (club tables are 2024/2025). Club lists in the JSON are clubs named by champions rows or Torneo Regional only; year_of_list = null. Not inferred.
- Nacional 1967: 12 directly affiliated via Metropolitano 1967 + 4 indirectly affiliated "que clasificaron por medio del Torneo Regional 1967": Central Córdoba (Santiago del Estero), Chaco For Ever (Resistencia), San Lorenzo (Mar del Plata), San Martín (Mendoza). Torneo Regional 1967: 21 league winners in 4 groups; group winners to the Nacional, losing finalists to the Promocional (full participant table in JSON, with each club's league name).
- Missing big clubs vs pack: Instituto, Racing, General Paz Juniors (Córdoba), Atlético Tucumán, Sportivo Guzmán, Olimpo, Central Norte are not in the season-1965 pack clubs.json (94 clubs; interior ones present: Talleres, Belgrano, San Martín Tucumán, Central Córdoba SdE, Independiente Rivadavia, Gimnasia Mendoza, Chaco For Ever, San Martín Mendoza, San Lorenzo MdP, Kimberley, Desamparados, Huracán I. White).
- DIFFERS: web-search snippet (not a page) said Huracán I. White won first Liga del Sur title in 1966; fetched es league page: 1966 Olimpo, 1967 Huracán; Olimpo club page agrees with Olimpo 1966. Liga Tucumana page: 1966 list says San Martín, palmarés says "Desierto".
- Club facts (single read each, verified=false): Instituto 1918-08-08, Presidente Perón opened 1951-08-15; Racing Córdoba 1924-12-14, Miguel Sancho 1948-05-27; General Paz Juniors 1914-04-27, Lacasia 1948-07-16; Atlético Tucumán 1902-09-27, José Fierro 1922-05-21; Sportivo Guzmán 1921-04-15, Humberto Rizza stands 1962-03-31, 7.155 (1970); Olimpo 1910-10-15, Carminatti 1942-01-22. Capacities printed without year are not recorded.

## D85 addition: 1966-70
- JSON key champions_1966_1970 per league (what the same pages printed; 1 read unless the _note says more). No page printed a 1966-70 first-division club list.
- Regional clubs in the Nacional (regional_qualifiers_by_year; each from that year's es Nacional page; 1967 2 reads, others 1): 1967 Central Córdoba SdE, Chaco For Ever, San Lorenzo MdP, San Martín Mendoza; 1968 Belgrano, Huracán I. White, Independiente Rivadavia, San Martín Tucumán; 1969 Desamparados, San Lorenzo MdP, San Martín Tucumán, San Martín (San Martín), Talleres; 1970 Gimnasia Jujuy, San Martín San Juan via Regional, plus plazas fijas (not Regional) Gimnasia Mendoza, Kimberley, San Martín Tucumán, Talleres.

## D85 widened scope: Torneo Regional 1967-72
- JSON key torneo_regional: per year format, every league that fed it with the club as printed, qualifiers. Pages: 1967, 1968, 1969 `Torneo_Regional_YYYY_(Argentina)`, 1971 and 1972 `Torneo_Regional_YYYY`; 1970 page 404 dead (Nacional 1970 page gives 2 Regional qualifiers + 4 plazas fijas). Formats: 1967 21 clubs, 4 groups, 4 to Nacional; 1968 preliminary + 2 two-legged rounds + 4 groups of 4 + final groups of 2, 4 to Nacional + 4 to Promocional, venues not printed; 1969 22 clubs, 5 to Nacional (fifth via a playoff since the Promocional stopped); 1971 23 clubs, 7 groups, 7 group winners + 4 plazas fijas (Córdoba, Tucumán, Gran Mendoza, Mar del Plata champions); 1972 24 clubs, 3 groups of 8, 3 direct + 1 repechaje place.
- Not sourced: venues for any year, Regional results, 1970 participant list, reserve/third teams except Unión (Reserva) in Liga Santafesina 1963-66.
- Córdoba champions 1971 Belgrano, 1972 Instituto; Tucumán 1971 San Martín, 1972 Atlético Tucumán (1 read each).

## Not reached
Liga Paranaense, Chaqueña, Correntina, Santiagueña pages; Rosario/Santa Fe non-AFA clubs; Talleres/Belgrano/other club articles; non-Wikipedia sources; RSSSF. Second read of Santafesina, Rosarina, Marplatense, Salteña, Sanjuanina tables.

## Dead (never retried)
es `Liga_del_Sur_(Argentina)` 404; es `Campeonato_Nacional_de_Primera_División_1967` 404; es `Liga_Rosarina_de_Fútbol` fetched but 1905-1930 only. Fetched `Campeonato_de_Primera_División_1967_(Argentina)` = Metropolitano page, no Regional explanation.

## Fold (RP-ARG65REG, 2026-12-08)
- `incoming/RP-ARG65REG/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/leagues_1965_RP-ARG65REG.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
