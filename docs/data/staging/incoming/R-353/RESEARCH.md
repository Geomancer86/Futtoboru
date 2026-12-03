# R-353: second-division clubs 2025-26, alias check and club records (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org pages), text on fetched pages treated as data; pages are read through the fetch tool's small summariser, so every fact is `unverified`. No new matches or people. Records are in `incoming/R-353/` (clubs, grounds, text/en and text/es histories); coordinates not read, so grounds carry capacity only. Before each club the lane ran `remaining_clubs.py --check` and compared `origin/ws/R-R-352` incoming clubs and grounds; a club R-352 had already written is not repeated (section 2b).

## 1. Alias check of the 259 names of RESEARCH_R_350.md
Done in code (scratch script, not committed): ASCII-folded name against id, name, fullName, aliases (none are staged), nameHistory of core + staging + every `incoming/*/clubs.json`; then against the same strings with generic words removed (FC, CF, SC, Real, Club, Sporting, Town, City, United...); then the 41 'unsure' pairs of R-350 decided by hand from the record's country, notes and nameHistory. Between R-350 and now the clubs of R-348/R-349/R-351 were folded, so many names that had no id now have one.

### Matched to an existing club, no new record (37)
- Empoli: empoli-fc
- Pescara: delfino-pescara-1936
- Troyes: as-troyes-savinienne (the record is the ESTAC club; its notes say ESTAC lists 1986 and 1931 is used for the 1950s side, source ES_Troyes_AC)
- Grenoble: grenoble-foot-38
- Den Bosch: fc-den-bosch (netherlands; the Eerste Divisie club, name FC Den Bosch)
- Dordrecht: dfc-dordrecht (same city and country; the Eerste Divisie club FC Dordrecht)
- Eindhoven: evv-eindhoven (record notes: renamed FC Eindhoven in 2002)
- Eupen: kas-eupen
- Seraing: rfc-seraing
- Peterhead: peterhead-fc
- Cove Rangers: cove-rangers-fc
- Elgin City: elgin-city-fc
- Annan Athletic: annan-athletic-fc
- Stirling Albion: stirling-albion-fc
- First Vienna FC 1894: first-vienna-fc
- Hvidovre: hvidovre-if
- Hobro: hobro-ik
- HB Køge: hb-koge
- Västerås SK: vasteras-sk
- Falkenbergs FF: falkenbergs-ff
- Varbergs BoIS: varbergs-bois
- Östersunds FK: ostersunds-fk
- Mačva: fk-macva-sabac (Mačva Šabac; same country, Serbian First League)
- Borac 1926: fk-borac-cacak (nameHistory FK Borac 1926 from 2019)
- Sepsi OSK Sfântu Gheorghe: acs-sepsi-osk
- Voluntari: fc-voluntari
- Concordia Chiajna: cs-concordia-chiajna
- Yenisey Krasnoyarsk: fc-yenisey-krasnoyarsk
- SKA-Khabarovsk: fc-ska-khabarovsk
- Ufa: fc-ufa
- Dundalk: dundalk-gnr (renamed Dundalk A.F.C. in 1930 per the record notes)
- Bray Wanderers: bray-wanderers-fc
- UCD: ucd-afc
- Longford Town: longford-town-fc
- Wexford: wexford-fc
- Finn Harps: finn-harps-fc

### Reserve, B, U23 and farm sides = the parent club, no record (24)
- Real Sociedad B: real-sociedad
- Porto B: futebol-clube-do-porto
- Benfica B: sport-lisboa-e-benfica
- Sporting CP B: sporting-clube-de-portugal
- Jong PSV: psv-eindhoven
- Jong FC Utrecht: fc-utrecht
- Jong AZ: az-alkmaar
- Jong Ajax: ajax-amsterdam
- Jong KAA Gent: kaa-gent
- RSCA Futures: rsc-anderlecht
- Jong Genk: krc-genk
- Club NXT: club-brugge
- FC Liefering: fc-red-bull-salzburg
- Austria Wien II: fk-austria-wien
- SK Rapid II: sk-rapid-wien
- SK Sturm Graz II: sk-sturm-graz
- Baník Ostrava B: fc-banik-ostrava
- Slavia Prague B: slavia-prague
- Sparta Prague B: sparta-prague
- Klubi 04: hjk-helsinki
- SJK Akatemia: seinajoen-jalkapallokerho
- Asteras Tripolis B: asteras-tripolis-fc
- PAOK B: paok-thessaloniki
- Olympiacos B: olympiacos-fc
- FC Liefering is a separate legal club of the Red Bull Salzburg system; treated as the Salzburg farm side, no record.

### Decided as a different club from the R-350 'unsure' candidate (needs its own record)
- Córdoba (Spain; the candidates are Argentine clubs), Virtus Entella (Italy; ac-virtus is San Marino), Olympic Charleroi (a club of its own, not royal-charleroi-sc; confirmed at the record if written), Stal Rzeszów (Poland; fc-dnipro was named Stal in Ukraine), Makedonikos (not Iraklis: 'Makedonikos Gymnastikos Syllogos' is only Iraklis's name of 1908-10), Austria Klagenfurt (not FC Kärnten; confirmed at the record if written), FC HOGO Hertha Wels (Austria; not hertha-bsc), Feniks-Mariupol (not fc-mariupol), Jedinstvo (Serbian First League; the candidates are Montenegrin Bijelo Polje and a former name of Smederevo), Olimpia Satu Mare (Romania; cd-olimpia is Honduras), Iraklis Gerolakkou (Cyprus; iraklis-thessaloniki is Greek), Spartak Kostroma (not Avangard Kursk, whose former name Spartak was in Kursk), Rangers-ids are other clubs.
- Left unsure: Sepsi Sfântu Gheorghe (Liga II: a second name beside Sepsi OSK Sfântu Gheorghe, relation not confirmed from a page).

## 2. Club records written in R-353 (20)
Monza = ac-monza; Catanzaro = us-catanzaro-1929; SV Elversberg = sv-elversberg; Le Mans = le-mans-fc; Académico de Viseu = academico-de-viseu-fc; Amedspor = amed-sfk; Çorum = corum-fk; East Kilbride = east-kilbride-fc; Artis Brno = sk-artis-brno; Wieczysta Kraków = ks-wieczysta-krakow; Kalamata = kalamata-fc; Bukovyna Chernivtsi = fc-bukovyna-chernivtsi; Maccabi Petah Tikva = maccabi-petah-tikva-fc; Rodina Moscow = fc-rodina-moscow; Ceuta = ad-ceuta-fc; Burgos = burgos-cf; Córdoba = cordoba-cf; Albacete = albacete-balompie; Andorra = fc-andorra; Mirandés = cd-mirandes

## 2b. Written by R-352 on its branch, not repeated (13)
Cádiz = cadiz-cf; Huesca = sd-huesca; SC Paderborn = sc-paderborn-07; Darmstadt 98 = sv-darmstadt-98; Greuther Fürth = spvgg-greuther-furth; Amiens = amiens-sc; Feirense = cd-feirense; Penafiel = fc-penafiel; Portimonense = portimonense-sc; Paços de Ferreira = fc-pacos-de-ferreira; Cambuur = sc-cambuur; Omonia 29M = omonia-29m; AEZ Zakakiou = aez-zakakiou

## 3. Still no id after this batch (166)
Juve Stabia, Avellino, Mantova, Carrarese, Virtus Entella, Südtirol, Reggiana, Rodez, Annecy, Pau, Dunkerque, Clermont, Boulogne, Laval, União de Leiria, Leixões, Felgueiras, Lusitânia Lourosa, Oliveirense, Emmen, TOP Oss, Helmond Sport, MVV Maastricht, RFC Liège, Patro Eisden Maasmechelen, Francs Borains, Olympic Charleroi, RWDM Brussels, Rapperswil-Jona, Étoile Carouge, Nyon, Esenler Erokspor, Bodrum, Pendikspor, Keçiörengücü, Bandırmaspor, Manisa, Boluspor, Ümraniyespor, Serikspor, Sakaryaspor, Kelty Hearts, The Spartans, Stranraer, Edinburgh City, FAC Wien, Ertl Glas Amstetten, FC HOGO Hertha Wels, Austria Klagenfurt, Schwarz-Weiß Bregenz, Táborsko, Vlašim, Chrudim, Hanácká Slavia Kroměříž, Prostějov, Chrobry Głogów, Polonia Warsaw, Pogoń Grodzisk Mazowiecki, Odra Opole, Stal Rzeszów, Pogoń Siedlce, Znicz Pruszków, GKS Tychy, Hillerød, Kolding, Aarhus Fremad, Middelfart, IK Oddevold, IK Brage, Sandvikens IF, Utsiktens BK, Umeå FC, Lahti, JIPPO, EIF, PK-35, JäPS, KäPa, SalPa, Anagennisi Karditsa, Kavala, Nestos Chrysoupoli, Kampaniakos, Makedonikos, Marko, Athens Kallithea, Hellas Syros, Egaleo, Ilioupoli, Chania, Panargiakos, Kozármisleny, Csákvár, Szeged, Tiszakécske, Karcag, Ajka, Soroksár, Szentlőrinc, Livyi Bereh Kyiv, Ahrobiznes Volochysk, Prykarpattia-Blaho, Probiy Horodenka, Feniks-Mariupol, Viktoriya Sumy, UCSA Tarasivka, Podillya Khmelnytskyi, Maccabi Herzliya, Hapoel Rishon LeZion, Hapoel Kfar Shalem, F.C. Kiryat Yam, Hapoel Ra'anana, Maccabi Jaffa, Hapoel Afula, F.C. Kafr Qasim, Hapoel Nof HaGalil, Ironi Modi'in, Hapoel Acre, Hapoel Hadera, Loznica, OFK Vršac, Jedinstvo, SU Dinamo Jug, RFK Grafičar, Tekstilac, Kabel, FAP, Dubočica, Trayal, Ušće Novi Beograd, Bihor Oradea, ASA Târgu Mureș, Reșița, Bacău, Metalul Buzău, Afumați, Slatina, Dumbrăvița, 1599 Șelimbăr, Tunari, Olimpia Satu Mare, Câmpulung Muscel, Sepsi Sfântu Gheorghe, ASIL Lysi, MEAP Nisou, Chalkanoras Idaliou, Spartakos Kitiou, APEA Akrotiri, Digenis Akritas Morphou, Iraklis Gerolakkou, Ethnikos Latsion, Achyronas-Onisilos, Egersund, Åsane, Raufoss, Fakel Voronezh, KAMAZ Naberezhnye Chelny, Spartak Kostroma, Chelyabinsk, Neftekhimik Nizhnekamsk, Volga Ulyanovsk, Sokol Saratov, Chayka Peschanokopskoye, Cobh Ramblers, Treaty United, Kerry

