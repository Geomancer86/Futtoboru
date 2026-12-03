# R-325: South American club gap fill 2011-25

Validated: `python tools/data/staging.py validate --incoming R-325` -> 0 errors.

## Method
(1) A script (`.scratch`, untracked) read every row `N. Club P W-D-L GF:GA Pts` of every staged era event dated 2011-2025 whose notes carry a "columns: team, played, W-D-L" table and whose scope is one South American country (domestic leagues; Libertadores, Sudamericana, Recopa, Brasileiro, Copa do Brasil and multi-country events left out): 243 distinct (country, printed name) pairs. Each was matched, accent-insensitively, against id, name, fullName, aliases and nameHistory of staged `clubs.json` and core `clubs.json` in the same country (151 matched by the script). (2) The 92 leftovers were matched by hand against the staged club list of each country (see below). (3) Each club still missing got its es (Spanish-speaking countries) or pt (Brazil) Wikipedia page read with the fetch tool (a model summary: only what it printed is staged; "not printed" means the field is missing); pages are read to the first 100,000 characters (notes say so). Titles that 404 were retried under another title.

## Match decisions (name in the tables -> existing id; never a second id)
Argentina: Colón -> `colon-santa-fe`; Estudiantes (LP) -> `estudiantes-la-plata`; Gimnasia y Esgrima (LP) -> `gimnasia-y-esgrima-la-plata`; Unión -> `club-atletico-union-santa-fe`; Quilmes -> `quilmes-cricket-club` (the staged split note says Quilmes Athletic from 14 Oct 1901 is that id, and the es Quilmes Atlético Club page prints the same chain: Quilmes Rovers' members joined the Quilmes Cricket Club in Nov 1897, Quilmes Athletic Club 14 Oct 1901, Quilmes Atlético Club by 1945/1950; the page's founding date 27 Nov 1887 is not staged on that id; a nameHistory and founding correction is for the PM/BOOK3PRO). Belgrano of the tables (Córdoba) is NOT `belgrano-football-club` or `belgrano-athletic-club` (Buenos Aires, 1890s): new id.
Bolivia: La Paz -> `la-paz-fc`; Sport Boys -> `sport-boys` (Peru; the Bolivian Sport Boys is a different club, see below); Petrolero -> `club-independiente-petrolero` (assumed from the short table name; the Bolivian tables of 2011-25 name only Independiente Petrolero among clubs of that name).
Brazil: Corinthians -> `sport-club-corinthians-paulista`; Palmeiras -> `palestra-italia-sao-paulo`; Portuguesa -> `portuguesa-sao-paulo`; Fortaleza (Brazil) -> `fortaleza-esporte-clube`; Barreira (older lists) = Boavista-RJ, one new id.
Chile: Iquique -> `cd-iquique`; La Serena -> `deportes-la-serena`; San Marcos de Arica not staged (no page read).
Colombia: América -> `america-de-cali`; Huila -> `atletico-huila`; Quindío -> `deportes-quindio`; Fortaleza (Colombia) is not the Brazilian Fortaleza (not staged).
Ecuador: Barcelona -> `barcelona-sc`; Liga de Loja -> `ldu-loja`; Liga de Quito -> `ldu-quito`; Manta -> `manta-fc`; Independiente -> `independiente-del-valle`; Universidad Católica (Ecuador) is not the Chilean `universidad-catolica` (not staged).
Paraguay: Olimpia -> `olimpia-asuncion`.
Peru: FBC Melgar -> `foot-ball-club-melgar`; Universitario -> `universitario-de-deportes`; César Vallejo -> `universidad-cesar-vallejo`; San Martín -> `universidad-san-martin-de-porres`; **Inti Gas = Ayacucho FC**: one new id `ayacucho-fc` (the es page is headed Ayacucho Fútbol Club, founded as Inti Gas Deportes, renamed 5 Jan 2015).
Uruguay: Defensor Sporting -> `defensor-montevideo`; Peñarol -> `curcc`; River Plate -> `river-plate-fc-montevideo`; Bella Vista -> `bella-vista-montevideo`; Central Español -> `central-football-club-montevideo`.
Venezuela: Aragua -> `aragua-futbol-club`; Deportivo Petare -> `deportivo-italia-caracas` (the es page "Deportivo Miranda FC" prints the name table: Deportivo Italia 1948-96, Chacao 1996-98, Italchacao 1998-2006, Italia 2006-10, Deportivo Petare 2010-15 and 2018-23, Petare FC 2015-18, Deportivo Miranda from 2023); Real Esppor -> `deportivo-la-guaira` (page: Real Esppor Club until 11 Aug 2013); Zulia is Zulia FC (founded 30 Jun 2005), not `atletico-zulia` (1996) and not `union-atletico-maracaibo` (2001): new id `zulia-fc`; Portuguesa (Venezuela) is not `portuguesa-sao-paulo`.
Different clubs with the same short name, not merged: Macaé was created as "Botafogo Futebol Clube" (Macaé, 1990), unrelated to Botafogo of Rio and Botafogo-SP (Ribeirão Preto); Comercial (Ribeirão Preto) is not Comercial of Campo Grande; Audax Rio (Rio) is not Audax of Osasco (the table name "Audax", 1 season, left open).

## Counts (incoming/R-325)
See the end of this file (updated with each commit).

## Unsure
- `Sport José Gálvez` (es page: the 1915-16 champions of La Victoria, Lima, founded 2 May 1907) was read but NOT staged: the 2011-25 tables' José Gálvez is the Chimbote club, a different one, and the page read is the Lima club.
- Itagüí (7 seasons in the tables): the es page of Itagüí Leones is staged (founded 1944 as Deportivo Rionegro; refounded 2015) but does not mention "Itagüí Ditaires", so that the 2011-14 Itagüí of the tables is the same club is not shown by a page read.
- Quilmes: founding date 27 November 1887 (page, no minutes survive) vs the staged id founded 5 Nov 1897.
- Comercial (2 seasons): assumed Ribeirão Preto (page read prints Botafogo-SP as the rival); the tables do not print the state.

## Dead (404)
es: Club_Nacional_Potosí, Patriotas_Fútbol_Club_(Boyacá) title variants, Universidad_de_Concepción_(club_de_fútbol), Cerro_Porteño_Presidente_Franco, Zulia_Fútbol_Club under other titles tried first, Atlético_El_Vígía_Fútbol_Club, Club_Sud_América, Club_Atlético_Cerrito, Universidad_Católica_(Ecuador), Club_Sport_José_Gálvez, El_Tanque_Sisley (first try worked after Real_Mamoré). pt: Esporte_Clube_Linense, Sociedade_Esportiva_São_Bernardo, Associação_Atlética_Penapolense.
