# R-247: South American club gap fill

Validated: `python tools/data/staging.py validate --incoming R-247` -> 0 errors.

## Method
(1) A script (`.scratch`, untracked) read every row `N. Club P W-D-L GF:GA Pts` in the notes of the staged 1995-2002 South American league events (84 events with checked tables, Argentina, Brazil, Chile, Colombia, Ecuador, Paraguay, Peru, Bolivia, Venezuela, Uruguay; 288 distinct printed names) and matched each against core + staged clubs by accent-insensitive name, fullName, aliases, nameHistory and id, in the same country; the leftovers got a looser token check. (2) Club pages were read with the fetch tool (es for Spanish-speaking countries, pt for Brazil; en only for Olmedo, whose es titles 404). The tool returns a model summary, so every record carries only what the summary printed; where it said "not printed" the field is missing. Pages were read to the first 100,000 characters (notes say so).

## Match decisions (name in the tables -> existing id)
Peñarol -> `curcc`; Palmeiras -> `palestra-italia-sao-paulo`; Corinthians -> `sport-club-corinthians-paulista`; Sport -> `sport-club-do-recife`; Vasco -> `vasco-da-gama`; Juventus-SP -> `juventus-sao-paulo`; Racing (Arg.) -> `racing-club-avellaneda`; Colón -> `colon-santa-fe`; Estudiantes (LP) -> `estudiantes-la-plata`; Gimnasia y Esgrima (LP) -> `gimnasia-y-esgrima-la-plata`; Barcelona (Ecuador) -> `barcelona-sc`; Dep.Quito -> `deportivo-quito`; Dep.Cuenca -> `deportivo-cuenca`; LDU(Q) / LDU de Quito -> `ldu-quito`; Olimpia -> `olimpia-asuncion`; Atlético Colegiales -> `colegiales-lambare`; Universitario -> `universitario-de-deportes`; Wilstermann -> `jorge-wilstermann-cochabamba`; Defensor Sporting -> `defensor-montevideo`; River Plate (Uruguay) -> `river-plate-fc-montevideo`; Racing Montevideo -> `racing-club-montevideo`; Bella Vista -> `bella-vista-montevideo`; Independiente Santa Fe -> `santa-fe`; Minervén del Callao -> `minerven`; Deportivo Italchacao and Deportivo Chacao -> `deportivo-italia-caracas` (its nameHistory prints both); Deportivo Táchira FC -> `deportivo-tachira`; Deportivo Trujillanos -> `trujillanos-fc`.
- **Unión Atlético Táchira = `deportivo-tachira`** (settled): the Táchira page's "Cambios de nombre" table prints Unión Atlético Táchira 1986, then Deportivo Táchira FC again in 1999. `proposed/staging_corrections.json` carries the nameHistory (San Cristóbal FC 1974, Deportivo San Cristóbal 1975, Unión Atlético Táchira 1986-99). The page's history text dates the merger with Atlético San Cristóbal to the early 1980s, the table to 1986.
- **Central Español = `central-football-club-montevideo`** (already staged from the Central Español page; the Central Español name from 1971 is added as a correction).
- **Wanka, Pesquero, Sipesa, Aurich-Cañaña**: one club each: `cd-wanka` (Ovación Miraflores -> SIPESA -> Pesquero -> Wanka) and `juan-aurich` (Aurich-Cañaña 1993-96).
- Different clubs with similar names, not merged: `alianza-lima` is not Alianza Atlético (Sullana, `alianza-atletico-sullana`); `maldonado-athletic-club` (Argentina) is not Deportivo Maldonado (`cd-maldonado`); Zulia FC (founded 2005, read) is not the 1990s Zulianos FC; Carabobo FC (1997) is the renamed Valencia FC (1964), kept as one record with Valencia in its nameHistory.
- Left open: `Estudiantes FC` vs `estudiantes-de-merida` (no page read says one name; the Mérida page was not re-read).

## Counts (incoming/R-247)
- 40 clubs, 37 grounds (capacities and openings only where printed), en + es histories for each, pt for the 6 Brazilian clubs, 2 name-history corrections (Táchira, Central).
- Champions and runners-up first: Olmedo (Ecuador 2000 champion), Nacional Táchira (Venezuela 2001-02 champion), 12 de Octubre (Paraguay 2002 runner-up), Unión Atlético Táchira (1998-99 runner-up, settled), Real Potosí (Bolivia 2001 third), Delfín (Ecuador Serie B runner-up 2001); then by number of tables: Independiente Petrolero, Real Santa Cruz, Mogi Mirim, Volta Redonda, Huracán Buceo, Deportes Tolima, Cortuluá, Alianza Atlético, Unión Minas, O'Higgins, Envigado, Atlético Huila, San Lorenzo (Paraguay), and so on.

## Page flags (kept as printed)
Capacity or date pages contradict themselves for Olmedo (Serie B titles 2 v 3), Independiente Petrolero, Destroyers (opening 1939/1940/1941), Cortuluá, Envigado (opening year ambiguous, not staged), Atlético Torino (1952 v 1957), Nacional Táchira (Pueblo Nuevo 38,755 and 1976 here, 42,000 and 1974 on the Deportivo Táchira page), Carabobo.

## Dead (404)
es: Nacional_Táchira_Fútbol_Club, Club_Deportivo_Independiente_Petrolero, Club_Atlético_Huracán_Buceo, Real Cartagena under Club_Real_Cartagena, Atlético_Zamora_Fútbol_Club, Portuguesa_Fútbol_Club_(Venezuela), Club_Atlético_Tacuarembó; en Nacional_Táchira; pt Esporte_Clube_Araçatuba, Associação_Atlética_Matonense. Other titles worked (see the source URLs).

## Remaining without an id (68 table names)
Argentina 4: Gimnasia y Esgrima (J), Unión, Deportivo Español, Gimnasia y Tiro. Bolivia 7: Unión Central, Mariscal Braun, Stormers, Deportivo Municipal, Iberoamericana, Ciclón, Atlético Pompeya. Brazil 15: Rio Branco, Araçatuba, Matonense, Barreira, Entrerriense, Ferroviária, São José, Botafogo de Ribeirão Preto, Campo Grande, Novorizontino, América-SP (América de São José do Rio Preto?), Cabo Frio, Cabofriense, Santo André, Serrano (not the Nova Friburgo parent without a page). Chile 2: Rangers, Regional Atacama. Ecuador 6: Green Cross, LDU Portoviejo, 9 de Octubre, Calvi, Dep.Quevedo, Audaz Octubrino. Paraguay 5: Sport Colombia, Humaitá, Resistencia, Universal, Deportivo Recoleta. Peru 11: San Agustín, La Loretana, Sport Coopsol Trujillo, Estudiantes de Medicina, León de Huánuco, Guardia Republicana, Alcides Vigo, José Gálvez, Lawn Tennis, I.M.I., Deportivo UPAO. Uruguay 9: Paysandú Bella Vista, Villa Española, Juventud Las Piedras, Sud América, Frontera Rivera, Rocha, Fénix, Basáñez, Plaza Colonia. Venezuela 8: El Vigía FC, Zulianos FC / Nueva Cádiz, Portuguesa FC, Deportivo Galicia, Internacional de Lara, Atlético Zamora, UD Lara. (Variant spellings in the same table, such as Rio Branco-SP, are counted once.)

## Next (ideas)
1. The 68 above, Uruguay and Peru first (Sud América, Villa Española, Fénix, Plaza Colonia; José Gálvez, Sport Coopsol, La Loretana), Brazilian clubs by pt page under their full names (Esporte Clube Rio Branco, Associação Atlética Araçatuba...).
2. Re-read Estudiantes de Mérida for the "Estudiantes FC" question.
3. Grounds of the R-247 clubs: coordinates, none were read.

## Fold (R-247, 2026-12-02)
- `incoming/R-247/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 39 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 37 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 39 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 39 new, 0 identical, 1 differing, 0 squads unioned
- `text/pt/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `deportes-tolima` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `deportes-tolima` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `deportes-tolima` differs (the longer text kept, sources unioned)
