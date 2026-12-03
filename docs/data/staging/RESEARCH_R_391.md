# R-391: global club-gap scan, staged events before 1960 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. English/Spanish/Portuguese/German Wikipedia pages and austriasoccer.at pages read through the fetch tool's small summariser, so every figure is a page summary. No new matches or people. Country = where the club was based. Titles of club pages were taken from links on the event's source page or on a league/competition page (the link lists were asked of the fetch tool for each source page), never guessed.

## Name scan (1)

Script `.scratch/gap.py` (not committed; a generalisation of `tools/data/remaining_clubs.py`: all regions, any cutoff date). It reads the 6054 staged events dated before 1960-01-01 (`era/events.json`, announced date), takes club-like strings from the notes by six patterns (a name in brackets after a player in a line-up; `A n-n B` scores; `A v B`; `Name n` or `Name n pts` table rows; keyword lists after champions / runners-up / winners / beat / finalists / relegated / promoted; and the like), and strips junk (dates, ordinals, `GF n GA`, 3-letter country codes, competition words, countries, places, competitions, grounds and people already staged). A name counts as matched when its accent-insensitive fold (o-slash, l-stroke, ss, ae...) equals the fold of the id, name, fullName, any nameHistory name or any `aliases.json` club alias of a staged (top level + incoming) or core club, or an early name from the brief (Manchester United -> newton-heath etc.). It then tries a looser match with club-type tokens dropped (FC, CF, SC, AC, SV, FK...). Names that match nothing are ranked by the number of events naming them (a ranking, not a count of matches). The pattern extraction is noisy: a first pass gave 27,000 strings, 9,700 after the junk filters; about 430 of them occur in 2 or more events and were screened by hand (`.scratch/probe.py` lists the existing ids that share all name tokens with each string).

Result: of the ranked strings, 23 are written in this batch, 25 are aliases or short forms of a staged club (below), 158 share tokens with a staged club (short forms such as Wolves, Schalke, Hearts or Nuernberg, or a same-name club in another place: not gaps until a page says so) and 159 have no staged id at all. Persons, stadiums and fragments that slipped through the filters were removed by hand where seen; the long tail (1-2 events) still holds some of them.

## Written in R-391 (22 club records, 5 grounds, 4 nameHistory corrections)

Wacker Wien (85 events), Estudiantil Porteño, El Porvenir, Progresista, Alvear, Del Plata, London Caledonians, Cork United, Cork Athletic, Ferrobádminton, Sportfreunde Breslau, VfB Königsberg, Mariscal Sucre, Vila Isabel, Sírio, Dolphin, Old St Mark's, Port Clarence, Oldbury Town, Wellington St George's, Iberia SC, Wismut Karl-Marx-Stadt (as `fc-erzgebirge-aue`, with the page's name chain).

Checked and not written because already staged under a short name: Halliwell (`halliwell`), Staveley (`staveley`), Heywood Central (`heywood-central`).

## Ranked list: names with no staged or core id (events naming them)

| Rank | Events | Name | Status |
|---|---|---|---|
| 1 | 82 | Wacker Wien | written: sc-wacker-wien |
| 2 | 19 | Estudiantil Porteño | written: estudiantil-porteno |
| 3 | 12 | El Porvenir | written: club-el-porvenir |
| 4 | 11 | London Caledonians | written: london-caledonians |
| 5 | 10 | Ferrobádminton | written: club-deportivo-ferrobadminton |
| 6 | 9 | Alvear | written: club-atletico-alvear |
| 7 | 9 | Iberia | written: iberia-sport-club |
| 8 | 9 | Cork United | written: cork-united |
| 9 | 8 | Progresista | written: club-progresista |
| 10 | 8 | Iberia SC | written: iberia-sport-club |
| 11 | 8 | Sportfreunde Breslau | written: vereinigte-breslauer-sportfreunde |
| 12 | 8 | FC Wien | no id |
| 13 | 8 | Cork Athletic | written: cork-athletic |
| 14 | 7 | Del Plata | written: club-atletico-del-plata |
| 15 | 7 | VfB Königsberg | written: vfb-koenigsberg |
| 16 | 7 | Hespanha | no id |
| 17 | 7 | Mariscal Sucre | written: mariscal-sucre-fc |
| 18 | 7 | Dorogi Bányász | no id |
| 19 | 6 | Notts Forest | no id |
| 20 | 6 | Velocitas | no id |
| 21 | 6 | Villa Isabel | written: vila-isabel-futebol-clube |
| 22 | 6 | Sírio | written: esporte-clube-sirio |
| 23 | 6 | Titania Stettin | no id |
| 24 | 6 | Dolphin | written: dolphin-fc-dublin |
| 25 | 6 | Wismut Karl-Marx-Stadt | written: fc-erzgebirge-aue |
| 26 | 6 | Gorton Villa | no id |
| 27 | 6 | Nantwich | no id |
| 28 | 5 | Llanelly | no id |
| 29 | 5 | Koninklijke HFC | no id |
| 30 | 5 | Sportivo del Norte | no id |
| 31 | 5 | Uruguay Onward | no id |
| 32 | 5 | Boca Alumni | no id |
| 33 | 5 | Dulwich Hamlet | no id |
| 34 | 5 | Tennis Borussia | no id |
| 35 | 5 | Once Deportivo | no id |
| 36 | 5 | Salgótarjáni Bányász | no id |
| 37 | 5 | CDNA Sofia | no id |
| 38 | 5 | PSIM Yogyakarta | no id |
| 39 | 5 | Persibaya Surabaya | no id |
| 40 | 5 | Whitburn | no id |
| 41 | 5 | Old St Mark's | written: old-st-marks |
| 42 | 5 | Whitby | no id |
| 43 | 5 | Gateshead NER | no id |
| 44 | 4 | Preston NE | no id |
| 45 | 4 | London Welsh | no id |
| 46 | 4 | Old Malvernians | no id |
| 47 | 4 | Amílcar | no id |
| 48 | 4 | Lusitano | no id |
| 49 | 4 | São Christóvão | no id |
| 50 | 4 | Dock Sud | no id |
| 51 | 4 | San Fernando | no id |
| 52 | 4 | Gimnástico FC | no id |
| 53 | 4 | SV Amateure | no id |
| 54 | 4 | FC Locarno | no id |
| 55 | 4 | Santarém | no id |
| 56 | 4 | Evergreen United | no id |
| 57 | 4 | CDNA | no id |
| 58 | 4 | Waterside | no id |
| 59 | 4 | Dalhousie | no id |
| 60 | 4 | Hyderabad City Police | no id |
| 61 | 4 | Old Wykehamists | no id |
| 62 | 4 | Hunts County | no id |
| 63 | 4 | Scarborough | no id |
| 64 | 4 | Port Clarence | written: port-clarence |
| 65 | 4 | Beeston | no id |
| 66 | 4 | Old St Paul's | no id |
| 67 | 4 | Brierley Hill Alliance | no id |
| 68 | 3 | Old Foresters | no id |
| 69 | 3 | Frem | no id |
| 70 | 3 | Welshpool | no id |
| 71 | 3 | Llandrindod Wells | no id |
| 72 | 3 | Real Fortuna F | no id |
| 73 | 3 | Gateshead | no id |
| 74 | 3 | Simmering | no id |
| 75 | 3 | Amateure | no id |
| 76 | 3 | Villa Urquiza | no id |
| 77 | 3 | Argentino del Sud | no id |
| 78 | 3 | LMDT | no id |
| 79 | 3 | Hillsborough | no id |
| 80 | 3 | Cholín | no id |
| 81 | 3 | Real Fortuna FC | no id |
| 82 | 3 | Wacker Halle | no id |
| 83 | 3 | SC Breslau 08 | no id |
| 84 | 3 | Benrath | no id |
| 85 | 3 | PSV Chemnitz | no id |
| 86 | 3 | La Chaux-de-Fonds | no id |
| 87 | 3 | SC Wacker Wien | written: sc-wacker-wien |
| 88 | 3 | Cantonal Neuchatel | no id |
| 89 | 3 | FC La Chaux-de-Fonds | no id |
| 90 | 3 | New Bedford Whalers | no id |
| 91 | 3 | Calcutta Customs | no id |
| 92 | 3 | Unión Callao | no id |
| 93 | 3 | Lokomotive Stendal | no id |
| 94 | 3 | Roter Stern Belgrad | no id |
| 95 | 3 | Westfalia Herne | no id |
| 96 | 3 | Wuppertaler SV | no id |
| 97 | 3 | Cervena Hviezda Bratislava | no id |
| 98 | 3 | Petone | no id |
| 99 | 3 | PSM Makassar | no id |
| 100 | 3 | Leopards Douala | no id |
| 101 | 3 | Wad Madani | no id |
| 102 | 3 | LFLS Kaunas | no id |
| 103 | 3 | Royal Irish Rifles | no id |
| 104 | 3 | Folkestone | no id |
| 105 | 3 | Norwich CEYMS | no id |
| 106 | 3 | Notts Olympic | no id |
| 107 | 3 | Oldbury Town | written: oldbury-town |
| 108 | 3 | Attercliffe | no id |
| 109 | 3 | Southwick | no id |
| 110 | 3 | Schorne College | no id |
| 111 | 3 | Belper Town | no id |
| 112 | 3 | Kilnhurst | no id |
| 113 | 3 | Great Bridge Unity | no id |
| 114 | 3 | Matlock Town | no id |
| 115 | 3 | 1st Highland Light Infantry | no id |
| 116 | 2 | GEBA | no id |
| 117 | 2 | Sociedad Sportiva Argentina | no id |
| 118 | 2 | União Lapa | no id |
| 119 | 2 | Paissandu | no id |
| 120 | 2 | Schlesien Breslau | no id |
| 121 | 2 | Victoria Hamburg | no id |
| 122 | 2 | Wacker Leipzig | no id |
| 123 | 2 | Askania Forst | no id |
| 124 | 2 | Prussia Königsberg | no id |
| 125 | 2 | Morton 3rd | no id |
| 126 | 2 | SC Brasil | no id |
| 127 | 2 | Liberal Argentino | no id |
| 128 | 2 | Monchín | no id |
| 129 | 2 | Real Vigo SC | no id |
| 130 | 2 | CD Patria Aragón | no id |
| 131 | 2 | Viktoria Forst | no id |
| 132 | 2 | Alemannia 90 | no id |
| 133 | 2 | Fortuna Leipzig | no id |
| 134 | 2 | Breslauer SC 08 | no id |
| 135 | 2 | Lanark 4th | no id |
| 136 | 2 | Chemnitzer BC | no id |
| 137 | 2 | Sülz 07 | no id |
| 138 | 2 | Preußen Krefeld | no id |
| 139 | 2 | Meidericher SpV | no id |
| 140 | 2 | Breslau 08 | no id |
| 141 | 2 | Beuthen 09 | no id |
| 142 | 2 | VfB Bielefeld | no id |
| 143 | 2 | Hindenburg Allenstein | no id |
| 144 | 2 | Vorwärts RaSpo Gleiwitz | no id |
| 145 | 2 | VfL Benrath | no id |
| 146 | 2 | Brigittenauer AC | no id |
| 147 | 2 | SC Nicholson | no id |
| 148 | 2 | SK Slovan Wien | no id |
| 149 | 2 | IFK Eskilstuna | no id |
| 150 | 2 | De Spartaan | no id |
| 151 | 2 | Beogradski SK | no id |
| 152 | 2 | Kladno | no id |
| 153 | 2 | SK Kladno | no id |
| 154 | 2 | Estudantes | no id |
| 155 | 2 | Genova 1893 | no id |
| 156 | 2 | Royal Tilleur | no id |
| 157 | 2 | Royal Berchem Sport | no id |
| 158 | 2 | Spora Luxembourg | no id |
| 159 | 2 | Royal FC Malinois | no id |
| 160 | 2 | Stade Francais | no id |
| 161 | 2 | SV Waldhof 07 | no id |
| 162 | 2 | Gimnástico | no id |
| 163 | 2 | Berchem Sport | no id |
| 164 | 2 | Skovshoved | no id |
| 165 | 2 | Dulwich | no id |
| 166 | 2 | Kearny Scots | no id |
| 167 | 2 | New York Americans | no id |
| 168 | 2 | El Sekka El Hadid | no id |
| 169 | 2 | Lahore | no id |
| 170 | 2 | Cameronians | no id |
| 171 | 2 | 1938 South Wales Borderers | no id |
| 172 | 2 | Altinordu | no id |
| 173 | 2 | Radium | no id |
| 174 | 2 | Deportivo Samarios | no id |
| 175 | 2 | Motala AIF | no id |
| 176 | 2 | Larvik Turn | no id |
| 177 | 2 | Eik Tonsberg | no id |
| 178 | 2 | Berliner SV | no id |
| 179 | 2 | Chemie Leipzig | no id |
| 180 | 2 | EDOSz SE Budapest | no id |
| 181 | 2 | AGF Aarhus | no id |
| 182 | 2 | FC Lüttich | no id |

## Aliases and short forms (no new id)

Name string -> staged id (a `nameHistory` row is proposed only where a page printed the years; rows in `proposed/staging_corrections.json`):

- Lanark (62) -> third-lanark
- Estudiantes LP (36) -> estudiantes-la-plata
- Wiener Sportclub (35) -> wiener-sport-club
- Ferencvaros (26) -> ferencvarosi-tc
- Atlética das Palmeiras (11) -> athletica-das-palmeiras-sao-paulo
- Arenas de Guecho (10) -> arenas-club-getxo (nameHistory row)
- Ferencvaros Budapest (9) -> ferencvarosi-tc
- Atlético Bilbao (9) -> athletic-club (unchecked)
- RUC Irún (8) -> real-union
- FC Schalke (8) -> fc-schalke-04
- Vörös Lobogó (8) -> mtk-budapest (nameHistory row)
- Madrid F.C (7) -> madrid-fc
- Sevilla F (7) -> sevilla-fc
- Gimnasia y Esgrima LP (7) -> gimnasia-y-esgrima-la-plata
- Ambrosiana-Inter (7) -> internazionale-milano (nameHistory row)
- Ambrosiana (7) -> internazionale-milano (nameHistory row)
- Ujpesti TE (6) -> ujpest-fc
- Inter Milan (6) -> internazionale-milano
- CDKA Moscow (6) -> cska-moscow
- Honvéd Budapest (6) -> budapest-honved
- VIJ Batavia (6) -> persija-jakarta (nameHistory row)
- AB Kobenhavn (4) -> akademisk-boldklub
- Køge BK (3) -> hb-koge (unchecked)
- KB København (2) -> kjobenhavns-boldklub (unchecked)
- Vörös Lobogó Budapest (2) -> mtk-budapest (nameHistory row)

Proposed nameHistory rows (4): `mtk-budapest` (Textiles SE 1950, Bástya SE 1951, Vörös Lobogó SE 1952), `internazionale-milano` (Ambrosiana 1928, Ambrosiana-Inter 1932, Internazionale 1945; the page's own heading says 1929-1955, so the years conflict), `persija-jakarta` (V.B.B. 1928, V.I.J. 1929, Persidja 1942; the spelling VIJ Batavia is not printed, so it is in the notes), `arenas-club-getxo` (four denominations 1909-1984). These were checked by hand (the validator does not apply them).

## Names that share tokens with a staged club (check by eye before any id)

Ypiranga (36) ['club-athletico-ypiranga-sao-paulo', 'ypiranga-futebol-clube-erechim']; Porteño (34) ['porteno-athletic-club', 'cerro-porteno']; Newell's (30) ['newells-old-boys']; Alumni (22) ['buenos-aires-english-high-school']; Wolves (22) ['los-angeles-wolves', 'warri-wolves-fc']; Universitario (22) ['universitario-de-deportes', 'universitario-de-la-paz', 'cd-tecnico-universitario', 'centauros-villavicencio', 'universitario-de-sucre', 'club-universitario-de-pando', 'universitario-de-vinto', 'club-deportivo-universitario-del-beni']; Estudiantes (19) ['estudiantes-buenos-aires', 'estudiantes-la-plata', 'estudiantes-de-merida', 'estudiantes-de-rio-cuarto']; Nürnberg (17) ['1-fc-nuernberg']; Slavia (17) ['slavia-prague', 'slavia-sofia', 'pfc-lokomotiv-plovdiv', 'fk-mlada-boleslav', 'fc-tatran-presov', 'fk-usti-nad-labem', 'fc-slavia-mozyr']; Millwall (16) ['millwall-athletic']; Schalke (16) ['fc-schalke-04']; Ruabon Druids (15) ['druids']; Sud América (14) ['america-football-club-rio']; Hearts (13) ['accra-hearts-of-oak-sc', 'kelty-hearts-fc']; Dundalk (13) ['dundalk-gnr']; Admira (13) ['sk-admira-wien', 'fc-admira-wacker']; Sucre (13) ['universitario-de-sucre']; Wanderers (12) ['montevideo-wanderers-uruguay', 'burton-wanderers', 'santiago-wanderers', 'pawtucket-free-wanderers', 'queen-of-the-south-wanderers', 'scottish-wanderers-sao-paulo', 'wycombe-wanderers', 'dundee-wanderers']; Walsall Town Swifts (12) ['swifts', 'walsall']; Port Vale (12) ['burslem-port-vale', 'port-fc-thailand']; Union (11) ['burnley-union-star', 'union-fc-ixelles', 'real-union', 'union-92-berlin', 'union-saint-gilloise', 'us-tourcoing', 'us-parisienne', 'us-boulonnaise']; Gimnasia y Esgrima (10) ['gimnasia-y-esgrima-buenos-aires', 'gimnasia-y-esgrima-la-plata', 'gimnasia-y-esgrima-de-jujuy', 'gimnasia-y-esgrima-de-mendoza']; Sportivo Almagro (10) ['club-almagro']; Sporting CP (10) ['sporting-clube-de-portugal']; Belgrano de Rosario (9) ['club-atletico-belgrano']; Sportivo Buenos Aires (9) ['sportivo-palermo-buenos-aires']; Kaiserslautern (9) ['1-fc-kaiserslautern']; Atlético de Bilbao (9) ['atletico-clube-de-portugal']; Lomas (8) ['lomas-athletic', 'lomas-academy']; Viktoria (8) ['viktoria-89-berlin', 'ac-viktoria-wien', 'viktoria-zizkov', 'fc-viktoria-plzen']; Boca (8) ['boca-juniors', 'boca-juniors-de-cali', 'deportes-tolima']; Inter (8) ['fk-inter-bratislava', 'associacao-atletica-internacional-limeira', 'nk-inter-zapresic', 'inter-miami-cf', 'inter-ilfov-clinceni', 'fc-inter-turku', 'shamakhi-fk', 'internacional-futbol-club-de-palmira']; RdE (8) ['talleres-remedios-de-escalada']; Rovers (8) ['quilmes-rovers', 'watford-rovers', 'grantham-rovers', 'doncaster-rovers', 'oswaldtwistle-rovers', 'westminster-rovers', 'white-rovers-paris', 'rovers-athletic-club-quilmes']; Real Iberia (8) ['iberia-havana']; Newcastle (7) ['newcastle-west-end', 'newcastle-east-end', 'newcastle-united', 'newcastle-jets']; Hannover (7) ['hannover-96']; Racing Paris (7) ['racing-club-montevideo', 'paris-fc']; Bella Vista (7) ['bella-vista-montevideo']; Vasco (7) ['vasco-da-gama']; Boston (7) ['boston-river']; Norrköping (6) ['ifk-norrkoping']; San Francisco (6) ['san-francisco-bay-blackhawks', 'universitario-de-sucre']; Dublin Freebooters (5) ['dublin-montevideo', 'freebooters']; Español F (5) ['central-football-club-montevideo', 'rcd-espanyol', 'club-espanol-de-madrid']; Madrid F (5) ['madrid-fc', 'club-espanol-de-madrid', 'madrid-moderno', 'sociedad-gimnastica-madrid', 'athletic-club-de-madrid', 'rayo-vallecano']; River (5) ['fall-river-rovers', 'fall-river-olympics', 'fall-river-east-ends', 'river-plate-buenos-aires', 'river-plate-fc-montevideo', 'fall-river-fc-marksmen', 'boston-river', 'guayaquil-city']; Santander (5) ['racing-santander', 'real-santander']; KRC Mechelen (5) ['kv-mechelen']; Rotherham Swifts (5) ['swifts']; Shrewsbury T (4) ['shrewsbury-town']; Linfield Belfast (4) ['linfield']; Newcastle United 2nd (4) ['newcastle-united']; Vigo (4) ['real-vigo-sporting', 'rc-celta-de-vigo']; Cardiff Corinthians (4) ['corinthians']; Arenas Club de Guecho (4) ['arenas-club-getxo']; Real Vigo S (4) ['real-vigo-sporting', 'rc-celta-de-vigo']; Duisburger SpV (4) ['duisburger-sv']; Terézvárosi (4) ['terezvarosi-tc']; Huddersfield (4) ['huddersfield-town']; Essen (4) ['rot-weiss-essen']; Western (4) ['wolverton-lnwr', 'western-sydney-wanderers']; Bayern (4) ['fc-bayern-muenchen']; Fortuna (4) ['fortuna-duesseldorf', 'fortuna-sittard', 'fc-jeunesse-canach']; Gate (4) ['st-jamess-gate']; Racing Club de Paris (4) ['racing-club-avellaneda', 'racing-club-montevideo']; Nacional do Jamor (4) ['nacional-uruguay', 'nacional-asuncion', 'cd-nacional-madeira']; Setúbal (4) ['vitoria-futebol-clube-setubal']; Unirea Tricolor (4) ['unirea-tricolor-bucuresti']; Kinizsi (4) ['kecskemeti-te']; Rochester (4) ['rochester-lancers']; Gravesend (4) ['gravesend-united']; Forest (3) ['forest-green-rovers', 'nottingham-forest']; KOSB (3) ['kosb-belfast']; Cliftonville Belfast (3) ['cliftonville']; San Martin (3) ['san-martin-athletic-club', 'universidad-san-martin-de-porres', 'club-atletico-san-martin-san-juan', 'club-atletico-san-martin-tucuman']; Provincial (3) ['cd-provincial-osorno', 'club-de-deportes-provincial-curico-unido', 'buriram-united']; La Plata (3) ['estudiantes-la-plata', 'gimnasia-y-esgrima-la-plata']; Comercio (3) ['union-comercio', 'deportes-santa-cruz-chile']; Copenhagen XI (3) ['fc-kobenhavn']

## Unsure

- Hespanha (7 events, Paulista 1936-39): the pt.wikipedia 1936 LPF table links the label to Jabaquara Atlético Clube; link text and target differ, so no id was assigned. Sportivo del Norte (5 events): the 1922-23 en.wikipedia tables link it to Club Atlético Colegiales (Argentina); same caution. Sportivo Almagro links to Club Almagro (`club-almagro` is staged: probably the same; not changed).
- Evergreen United (4 events): the FAI Cup page links it to the Cork Celtic F.C. article and says Cork Celtic's record includes it; not staged (Cork Celtic page not read).
- Over Wanderers (FA Cup 1890-91): the page of Winsford United prints Over Wanderers as the 1883 founding name; no Winsford id is staged, so a Winsford record with that name history is a next-batch item.
- Wacker Wien: the 1971 merger with Admira-Energie Wien produced Admira/Wacker (staged `fc-admira-wacker`); kept as two ids. The text of `sc-wacker-wien` rests on the austriasoccer.at club page only (no Wikipedia link was found on the source pages).
- Crusaders (FA Cup 1890-91, linked to Crusaders F.C. (England), a club of 1859-1870): not staged, the page's dates do not fit a 1890 club, so left open.

## Gaps (not read)

- The ranked names above with status `no id` and no record were not read in this run for time; the order is the research order.
- Pages read to the fetch tool's first 100,000 characters only (Persija Jakarta, MTK, FC Erzgebirge Aue, Inter): later sections not read.

## Next
1. Continue the ranked list from the top (Velocitas, Titania Stettin, Dorogi Bányász, Gorton Villa, Nantwich, Koninklijke HFC, Dulwich Hamlet, Whitburn, Whitby, Gateshead NER, Tennis Borussia, Dock Sud, San Fernando, Boca Alumni, Old Malvernians, London Welsh), taking each page title from a link on the event's source page.
2. Staged-name check of the 158 token-sharing names with one page each (many are the staged club under a short name).
3. Rerun `.scratch/gap.py` after each fold (a copy of the script can live in tools/data if the PM wants it).

## Sources (fetch tool)
en/es/pt/de.wikipedia club pages and the source pages of the events (URL in each record's `sources`); austriasoccer.at (Wacker Wien club page and the cup page).

## Fold (R-391, 2026-12-03)
- `incoming/R-391/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
