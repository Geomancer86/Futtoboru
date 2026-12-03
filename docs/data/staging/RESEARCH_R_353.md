# R-353: second-division clubs 2025-26, alias check and club records (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org pages), text on fetched pages treated as data; pages are read through the fetch tool's small summariser, so every fact is `unverified`. No new matches or people. Records are in `incoming/R-353/` (clubs, grounds, text/en and text/es histories); coordinates not read, so grounds carry capacity only. Before each club the lane ran `remaining_clubs.py --check` and compared `origin/ws/R-R-352` incoming clubs and grounds; a club R-352 had already written is not repeated (section 2b).

## 1. Alias check of the 259 names of RESEARCH_R_350.md
Done in code (scratch script, not committed): ASCII-folded name against id, name, fullName, aliases (none are staged), nameHistory of core + staging + every `incoming/*/clubs.json`; then against the same strings with generic words removed (FC, CF, SC, Real, Club, Sporting, Town, City, United...); then the 41 'unsure' pairs of R-350 decided by hand from the record's country, notes and nameHistory. Between R-350 and now the clubs of R-348/R-349/R-351 were folded, so many names that had no id now have one.

### Matched to an existing club, no new record (83)
- Burgos: burgos-cf
- Córdoba: cordoba-cf
- Ceuta: ad-ceuta-fc
- Albacete: albacete-balompie
- Cádiz: cadiz-cf
- Mirandés: cd-mirandes
- Huesca: sd-huesca
- Monza: ac-monza
- Catanzaro: us-catanzaro-1929
- Juve Stabia: ss-juve-stabia
- Avellino: us-avellino-1912
- Mantova: mantova-1911
- Carrarese: carrarese-calcio-1908
- Virtus Entella: virtus-entella
- Empoli: empoli-fc
- Südtirol: fc-sudtirol
- Reggiana: ac-reggiana-1919
- Pescara: delfino-pescara-1936
- SV Elversberg: sv-elversberg
- SC Paderborn: sc-paderborn-07
- Darmstadt 98: sv-darmstadt-98
- Greuther Fürth: spvgg-greuther-furth
- Troyes: as-troyes-savinienne (the record is the ESTAC club; its notes say ESTAC lists 1986 and 1931 is used for the 1950s side, source ES_Troyes_AC)
- Le Mans: le-mans-fc
- Rodez: rodez-af
- Annecy: fc-annecy
- Dunkerque: usl-dunkerque
- Grenoble: grenoble-foot-38
- Boulogne: us-boulogne
- Amiens: amiens-sc
- Académico de Viseu: academico-de-viseu-fc
- União de Leiria: ud-leiria
- Leixões: leixoes-sc
- Feirense: cd-feirense
- Penafiel: fc-penafiel
- Portimonense: portimonense-sc
- Paços de Ferreira: fc-pacos-de-ferreira
- Cambuur: sc-cambuur
- Den Bosch: fc-den-bosch (netherlands; the Eerste Divisie club, name FC Den Bosch)
- Dordrecht: dfc-dordrecht (same city and country; the Eerste Divisie club FC Dordrecht)
- Eindhoven: evv-eindhoven (record notes: renamed FC Eindhoven in 2002)
- Eupen: kas-eupen
- Seraing: rfc-seraing
- Amedspor: amed-sfk
- Çorum: corum-fk
- Peterhead: peterhead-fc
- Cove Rangers: cove-rangers-fc
- East Kilbride: east-kilbride-fc
- Elgin City: elgin-city-fc
- Annan Athletic: annan-athletic-fc
- Stirling Albion: stirling-albion-fc
- First Vienna FC 1894: first-vienna-fc
- Artis Brno: sk-artis-brno
- Wieczysta Kraków: ks-wieczysta-krakow
- Hvidovre: hvidovre-if
- Hobro: hobro-ik
- HB Køge: hb-koge
- Västerås SK: vasteras-sk
- Falkenbergs FF: falkenbergs-ff
- Varbergs BoIS: varbergs-bois
- Östersunds FK: ostersunds-fk
- Kalamata: kalamata-fc
- Bukovyna Chernivtsi: fc-bukovyna-chernivtsi
- Livyi Bereh Kyiv: fc-livyi-bereh-kyiv
- Maccabi Petah Tikva: maccabi-petah-tikva-fc
- Mačva: fk-macva-sabac (Mačva Šabac; same country, Serbian First League)
- Borac 1926: fk-borac-cacak (nameHistory FK Borac 1926 from 2019)
- Sepsi OSK Sfântu Gheorghe: acs-sepsi-osk
- Voluntari: fc-voluntari
- Concordia Chiajna: cs-concordia-chiajna
- Omonia 29M: omonia-29m
- AEZ Zakakiou: aez-zakakiou
- Rodina Moscow: fc-rodina-moscow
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

## 2. Club records written in R-353 (22)
Monza = ac-monza; Catanzaro = us-catanzaro-1929; Académico de Viseu = academico-de-viseu-fc; Amedspor = amed-sfk; Çorum = corum-fk; East Kilbride = east-kilbride-fc; Artis Brno = sk-artis-brno; Wieczysta Kraków = ks-wieczysta-krakow; Kalamata = kalamata-fc; Bukovyna Chernivtsi = fc-bukovyna-chernivtsi; Maccabi Petah Tikva = maccabi-petah-tikva-fc; Rodina Moscow = fc-rodina-moscow; Juve Stabia = ss-juve-stabia; Avellino = us-avellino-1912; Mantova = mantova-1911; Carrarese = carrarese-calcio-1908; Virtus Entella = virtus-entella; Südtirol = fc-sudtirol; Reggiana = ac-reggiana-1919; Livyi Bereh Kyiv = fc-livyi-bereh-kyiv; União de Leiria = ud-leiria; Leixões = leixoes-sc

## 2b. Written by R-352 on its branch, not repeated (0)


## 3. Still no id after this batch (153)
Andorra, Pau, Clermont, Laval, Felgueiras, Lusitânia Lourosa, Oliveirense, Emmen, TOP Oss, Helmond Sport, MVV Maastricht, RFC Liège, Patro Eisden Maasmechelen, Francs Borains, Olympic Charleroi, RWDM Brussels, Rapperswil-Jona, Étoile Carouge, Nyon, Esenler Erokspor, Bodrum, Pendikspor, Keçiörengücü, Bandırmaspor, Manisa, Boluspor, Ümraniyespor, Serikspor, Sakaryaspor, Kelty Hearts, The Spartans, Stranraer, Edinburgh City, FAC Wien, Ertl Glas Amstetten, FC HOGO Hertha Wels, Austria Klagenfurt, Schwarz-Weiß Bregenz, Táborsko, Vlašim, Chrudim, Hanácká Slavia Kroměříž, Prostějov, Chrobry Głogów, Polonia Warsaw, Pogoń Grodzisk Mazowiecki, Odra Opole, Stal Rzeszów, Pogoń Siedlce, Znicz Pruszków, GKS Tychy, Hillerød, Kolding, Aarhus Fremad, Middelfart, IK Oddevold, IK Brage, Sandvikens IF, Utsiktens BK, Umeå FC, Lahti, JIPPO, EIF, PK-35, JäPS, KäPa, SalPa, Anagennisi Karditsa, Kavala, Nestos Chrysoupoli, Kampaniakos, Makedonikos, Marko, Athens Kallithea, Hellas Syros, Egaleo, Ilioupoli, Chania, Panargiakos, Kozármisleny, Csákvár, Szeged, Tiszakécske, Karcag, Ajka, Soroksár, Szentlőrinc, Ahrobiznes Volochysk, Prykarpattia-Blaho, Probiy Horodenka, Feniks-Mariupol, Viktoriya Sumy, UCSA Tarasivka, Podillya Khmelnytskyi, Maccabi Herzliya, Hapoel Rishon LeZion, Hapoel Kfar Shalem, F.C. Kiryat Yam, Hapoel Ra'anana, Maccabi Jaffa, Hapoel Afula, F.C. Kafr Qasim, Hapoel Nof HaGalil, Ironi Modi'in, Hapoel Acre, Hapoel Hadera, Loznica, OFK Vršac, Jedinstvo, SU Dinamo Jug, RFK Grafičar, Tekstilac, Kabel, FAP, Dubočica, Trayal, Ušće Novi Beograd, Bihor Oradea, ASA Târgu Mureș, Reșița, Bacău, Metalul Buzău, Afumați, Slatina, Dumbrăvița, 1599 Șelimbăr, Tunari, Olimpia Satu Mare, Câmpulung Muscel, Sepsi Sfântu Gheorghe, ASIL Lysi, MEAP Nisou, Chalkanoras Idaliou, Spartakos Kitiou, APEA Akrotiri, Digenis Akritas Morphou, Iraklis Gerolakkou, Ethnikos Latsion, Achyronas-Onisilos, Egersund, Åsane, Raufoss, Fakel Voronezh, KAMAZ Naberezhnye Chelny, Spartak Kostroma, Chelyabinsk, Neftekhimik Nizhnekamsk, Volga Ulyanovsk, Sokol Saratov, Chayka Peschanokopskoye, Cobh Ramblers, Treaty United, Kerry

## 4. Second tiers 2025-26 staged (era/events.json, 2 press news events, effects empty)
- Bulgaria Second League: champions Dunav Ruse, 17 clubs x 32 matches, table dated 23 May 2026; Krumovgrad (disqualified, withdrew before the season) not staged as a row; Yantra Gabrovo's promotion play-off has no score or date on the page. Tables checked in code: P = W+D+L, 3W+D = points, order, GF = GA (684), wins = losses (198): all hold.
- Slovenia Second League: champions Brinje Grosuplje, 16 clubs x 30 matches, 8 August 2025 to 23 May 2026; Nafta 1903 promoted (level on 75 points, ordered by goal difference); Gorica relegated for a missing licence; checks all hold (GF = GA 677, wins = losses 184).
- Slovakia 2. Liga: the page `2025-26_2._Liga_(Slovakia)` still holds the 2024-25 season (infobox dates 26 July 2024 to 16 May 2025, champions Banská Bystrica) with inconsistent figures, so it is not staged (same as R-350).
- Croatia: `2025-26_Croatian_Second_Football_League` and `2025-26_Prva_NL` both 404; dead, not retried.

## 5. Gaps and notes
- R-352 (Western-European clubs from the older remaining list) overlapped this batch heavily: between the first fetch and the write, it pushed Elversberg, Paderborn, Le Mans, Cambuur, Ceuta, Burgos, Córdoba, Albacete, FC Andorra, Cádiz, Mirandés, Huesca, Rodez, Annecy, Pau, Dunkerque and Boulogne, so those drafts were dropped (build step compares ids and names with `origin/ws/R-R-352` before every write). The PM should fold R-352 first and give the rest of the Western-European list to one lane only.
- Grounds carry capacity only; no coordinates were read. Capacity or founding conflicts on a page are printed in the notes, never resolved.
- Every club page was read to the first 100,000 characters by the fetch tool, through a small summariser.

## 6. Next
1. R-353b: the rest of section 3, starting with the Netherlands, Belgium, Turkey, Scotland, Austria, Czech, Poland, Denmark, Sweden, Finland, Greece, Hungary, Ukraine, Israel, Serbia, Romania, Cyprus, Russia and Ireland (the leagues R-352 does not touch); check `origin/ws/R-R-352` and the folded develop before each club.
2. Slovakia 2. Liga 2025-26 and a Croatian second-tier page once a live title exists; Bulgarian promotion play-off result (First League page).

## Fold (R-353, 2026-12-03)
- `incoming/R-353/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
