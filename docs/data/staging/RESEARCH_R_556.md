# R-556 (PACK C, D56): club ties for the R-552/R-555 champions 1905-15

Branch `ws/R-R-556`, 2026-12-04. Fetch tool only: es/pt/ru/tr Wikipedia club pages and the league pages' link targets (en Istanbul Football League). No dead site touched, web search not used. Pages were read through a summarising model, so every record is as unverified as the source events. Staged clubs.json was searched by country + normalised name (core has no club of these countries). Events carry no club scope, so the ties are correction rows on `notes` (`old` copied by script from era/events.json): 102 rows in `proposed/staging_corrections.json`, each appending "R-556 club ids: champion = ...; runner-up = ...".

## Linked to an existing staged id (page ties name, town and era)
- Chile: `magallanes` (es page: Asociacion de Santiago titles 1908 first, 1913; San Bernardo/Santiago; renamed 1904), `santiago-wanderers` (es: Valparaiso league 1909, 1913, 1915; the 1907 text says "first win" but a caption says 1907 league champion: inconsistent, linked), `valparaiso-fc` (es 'Valparaiso Football Club': Football Association of Chile 1910, 1911; city of Valparaiso), `santiago-national` (runner-up only, name tie).
- Mexico: `real-club-espana-mexico-city` (Club Espana 1913-14, 1914-15; staged page lists the same titles), `cf-pachuca` (en page: Pachuca Athletic Club 1895, Liga Mexicana from 1902, Copa Tower 1907-08 and 1911-12).
- Peru: `alianza-lima` (es Alianza Lima: founded 1901 as Sport Alianza, Lima, first Liga Peruana match 5 May 1912; es 1913 page links 'Sport Alianza' to it; runner-up 1914).
- Portugal: `sport-lisboa-e-benfica`, `sporting-clube-de-portugal`, `futebol-clube-do-porto`, `boavista-futebol-clube` (names and cities of the staged records; pt pages for the regional championships print the names unlinked or as names).
- Paraguay (7): guarani-asuncion, olimpia-asuncion, nacional-asuncion, libertad-asuncion, cerro-porteno, atlantida-sport-club-asuncion, sol-de-america-asuncion (the es Primera Division table links Club_Guarani, Club_Olimpia, Club_Nacional_(Paraguay), Club_Libertad, Club_Cerro_Porteno, Atlantida_Sport_Club, Club_Sol_de_America_(Asuncion): the staged articles; the page does not print the league's seat, Asuncion comes from the staged records).
- Istanbul: `galatasaray-sk`, `fenerbahce-sk`, `altinordu-idman-yurdu` (runner-up 1910-11 'Progress FC': the en page links Progress FC to the Altinordu article; staged record is 'founded 1909 as Progres...').

## New records (clubs.json, 32 with the placeholders)
- Chile (8): badminton-valparaiso 1898, gimnastico-arturo-prat-santiago 1903, club-atletico-union-santiago 1897, loma-blanca-santiago 1904, eleuterio-ramirez-santiago 1904, arco-iris-santiago 1904, la-cruz-valparaiso 1897, gold-cross-valparaiso 1901 (all es pages 'con sede en la ciudad de ...').
- Mexico (5): reforma-athletic-club-mexico-city 1894, british-club-mexico-city (social club 1899, football 1901), popo-fc-mexico-city 1908 (Churubusco), club-mexico-city-1910, rovers-fc-mexico-city 1912.
- Peru (4): lima-cricket-and-football-club 1859, jorge-chavez-lima 1910, sport-jose-galvez-lima 1907, association-fbc-lima 1897.
- Portugal: club-internacional-de-foot-ball-lisbon 1902 (pt page).
- Russian Empire (8): sport-saint-petersburg 1897 (page inconsistent: 1888/1896/1897), unitas-saint-petersburg 1904 (as Udelnaya), merkur-saint-petersburg 1904, kolomyagi-saint-petersburg 1904, znamya-truda-orekhovo-zuevo 1909 (= 'KS Orekhovo' of the Moscow table), british-ks-moscow 1907, zamoskvoretsky-ks-moscow 1910, novogireevo-sports-society 1909.
- Istanbul (2): moda-fc-istanbul 1903, cadi-keuy-fc-istanbul 1902 (tr pages).

## Placeholders (name as printed, no founding, no town)
instituto-nacional-santiago (no link on the es table), carcavelos-sc (pt page prints it unlinked, no page), nevsky-saint-petersburg (ru red link), hms-imogene-fc (a ship's team).

## Open / not tied
- `badminton-valparaiso` is NOT `badminton-santiago` and not tied to `club-deportivo-ferrobadminton` (the Ferrobadminton page gives no origin town for its Badminton); `valparaiso-fc` vs the 1889 group: the es page treats 1889 as the club's origin (staged founded 1889, the page's official date is 10 April 1892).
- Sport Alianza = alianza-lima rests on es link targets; the 'Association F.B.C.' record is the es 'Association Football Club' page.
- Mexico: the 1907-08 runner-up 'Mexico F.C.' (red link, debut 1907) and 'Mexico Country/Cricket Club' (1905-06 runner-up, 1827 per page) have no record; 'Club Mexico' (1910) is not tied to either (league page says so). British-Popo (Copa Tower 1910-11) is linked to both parents; the league page says merged 1910, the British Club page says it declined and ended in 1912, so the history is unresolved. L'Amicale Francaise (Copa Tower 1913-14 runner-up) no record.
- Udelnaya-A (1911 spring cup winner, own ru article not read) is tied to Unitas only through the Unitas page ('founded 1904 as Udelnaya'); the St Petersburg runners-up and third places (Viktoria, Nadezhda, Neva, Natsionaly, Okkervil, Narva, Petrovsky, Udelnaya as a separate article) and Moscow runners-up not given records (Sokolniki KS/KF, Union, Zamoskvoretsky as 1911 runner-up is linked).
- Istanbul runners-up Strugglers, Rumblers, Uskudar Anadolu and the 1904-05 league's other clubs; Portugal third places (Lisbon Cricket, Imperio); Peru Atletico Peruano, Sport Inca, Union Miraflores, Atletico Grau No 1; Chile Thunder, National Star, 'English': no pages read, left out (the correction rows name only ids that exist).
- 1905 Chile Valparaiso runner-up 'Valparaiso' linked to valparaiso-fc by name only; Gold Cross' 1913 runner-up rests on the event (the club page prints 1912 only).

## Next
1. Records for the runners-up and third places above (ru/pt/tr pages) and the Moscow/St Petersburg lists of clubs.
2. Mexico 1902-05 Liga champions (Orizaba AC, Mexico Cricket Club) and the Copa Tower 1902-07.
3. Clubs of the 1912 all-Russia semifinal (Kharkov, Kiev) once a page names them.

## Fold (R-556, 2026-12-04)
- `incoming/R-556/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 102 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
