# R-350: Europe 2025-26 second divisions (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org; no bot check or refusal met); text on fetched pages treated as data. Pages came through the fetch tool's small summariser (windows of 100,000 characters via `offset`), so every figure is `unverified`. Events only (`incoming/R-350/era/events.json`, 27 `press` news events, effects empty); no people, clubs or squads. Tables typed into scratch files (`.scratch/`, untracked) and checked in code: P = W+D+L, 3W+D less printed deductions = points, points in order, GF sum = GA sum and wins = losses on full-league tables; round tables of split leagues: the first three checks only; Greece Super League 2 round tables as halved (rounded-up) regular-phase points plus points won; Romania round tables as regular-season points plus points won. All checked tables came out equal except: Challenger Pro League (GF 765 v GA 768, and RWDM Brussels printed below Olympic Charleroi with more points) and Hungary NB II (GF 602 v GA 601), left as printed; Cyprus round tables carry points from the unread regular-season table (points not checked).

## Staged (one event each, champions + full final table + play-offs as printed)
Spain Segunda Division, Italy Serie B, Germany 2. Bundesliga, France Ligue 2, Portugal Liga Portugal 2, Netherlands Eerste Divisie, Belgium Challenger Pro League, Switzerland Challenge League, Turkey TFF First League, Greece Super League 2 (North and South: regular, play-off and play-out tables), Scotland League One and League Two, Austria 2. Liga, Czech National Football League, Poland I liga, Denmark 1st Division (post-split groups), Sweden Superettan 2025, Finland Ykkosliiga 2025, Hungary NB II, Ukraine First League, Israel Liga Leumit, Serbia First League (Championship and Relegation rounds), Romania Liga II (regular, promotion and two play-out tables), Cyprus Second Division (final-round tables), Norway OBOS-ligaen 2025, Russia First League, Ireland First Division 2025.

## Defects and gaps (left as printed)
- Serie B: second leg of the promotion play-off final: the two reads disagreed on whether its score and date are printed; the first read gave 29 May, the second only the scorers and 2-2 on aggregate, no extra time or penalties mentioned. Staged with the aggregate and the page's statement that Monza went up as the higher-placed side.
- 2. Bundesliga: the Paderborn promotion play-off (3rd place v Bundesliga 16th) is not printed on the page, only the O, P marks.
- Turkey First League: play-off bracket printed as flattened text, pairings and final score not clear; only Corum as promoted is staged. Table read from characters 50,000 to 143,002.
- Scotland League One: the play-off final winner Hamilton Academical (O) is not stated in the page to have been promoted or to have kept its place.
- Segunda Division, Challenger Pro League, Eerste Divisie, Liga Portugal 2: pages cut at 100,000 of 120,000 to 175,000 characters; Challenger top scorer figure is from November 2025; Challenger Pro League v Pro League 16th-placed club result not printed.
- Austria 2. Liga: SV Stripfing (row of zeros, 13 matches annulled) not staged as a table row. Czech: season dates printed inconsistently, event dated by the 15 June 2026 note. Denmark: 22-match regular-season table not staged. Serbia: season end date not printed, event date is a month-level placeholder; Israel: play-off score grids not mapped to opponents, not staged; Ukraine: post-season play-offs not in the text read; Superettan: Allsvenskan play-off not printed; Ykkosliiga: TPS v Veikkausliiga play-off not read.
- Dead names (404): `2025-26_2._Liga_(Austria)`, `2025_OBOS-ligaen`, `2025_First_Division_(Norway)`, `2025-26_Prva_NL`. Not staged: Bulgaria Second League (page table stops at 32 of 34 rounds, season in progress), Slovakia 2. Liga (page still holds the 2024-25 season, 26 July 2024 to 16 May 2025). Norway: the relegation play-off winner is not clearly stated (shoot-out listed 2-4); Ireland: relegation not printed.

## NOT reached
Bulgaria Second League (final), Croatia Prva NL, Slovakia 2. Liga 2025-26, Slovenia, Wales/Northern Ireland second tiers, Greece Football League, Iceland and Faroe second tiers, Czech and Austrian cups already covered by R-334; Cyprus regular season, Hungary and Ukraine play-offs.

## Next
1. R-350b: Bulgaria, Croatia, Slovakia, Slovenia and the remaining second tiers; the Allsvenskan and Veikkausliiga play-off results.
2. Club records for the unmatched champions and play-off winners (alias check first).

## Club names (alias check: name, fullName, aliases, nameHistory, staged + core, `tools/data/remaining_clubs.py`)
438 distinct names in the tables; 179 matched exactly one staged or core id (not listed). No club records this batch.

Unsure (not tied):
- Córdoba: central-cordoba-rosario, club-atletico-central-cordoba-santiago-del-estero, instituto-atletico-central-cordoba (name contains / is contained, not confirmed)
- Real Sociedad B: real-sociedad (name contains / is contained, not confirmed)
- Virtus Entella: ac-virtus (name contains / is contained, not confirmed)
- Troyes: as-troyes-savinienne (name contains / is contained, not confirmed)
- Grenoble: grenoble-foot-38 (name contains / is contained, not confirmed)
- Marítimo: club-sport-maritimo, club-sport-maritimo-de-venezuela (two clubs, country not confirmed)
- Benfica B: sport-lisboa-e-benfica (name contains / is contained, not confirmed)
- Sporting CP B: sporting-clube-de-portugal (name contains / is contained, not confirmed)
- Den Bosch: bvv-den-bosch, fc-den-bosch (name contains / is contained, not confirmed)
- Dordrecht: dfc-dordrecht (name contains / is contained, not confirmed)
- Eindhoven: evv-eindhoven, psv-eindhoven (name contains / is contained, not confirmed)
- Jong FC Utrecht: fc-utrecht (name contains / is contained, not confirmed)
- Jong Ajax: ajax-amsterdam (name contains / is contained, not confirmed)
- Jong KAA Gent: kaa-gent (name contains / is contained, not confirmed)
- Jong Genk: krc-genk (name contains / is contained, not confirmed)
- Olympic Charleroi: royal-charleroi-sc (name contains / is contained, not confirmed)
- Cove Rangers: rangers, rangers-talca (name contains / is contained, not confirmed)
- Stirling Albion: albion-uruguay (name contains / is contained, not confirmed)
- First Vienna FC 1894: first-vienna-fc (name contains / is contained, not confirmed)
- FC HOGO Hertha Wels: hertha-bsc (name contains / is contained, not confirmed)
- SK Rapid II: sk-rapid-wien (name contains / is contained, not confirmed)
- Austria Klagenfurt: fc-karnten (name contains / is contained, not confirmed)
- SK Sturm Graz II: sk-sturm-graz (name contains / is contained, not confirmed)
- Baník Ostrava B: fc-banik-ostrava (name contains / is contained, not confirmed)
- Slavia Prague B: slavia-prague (name contains / is contained, not confirmed)
- Sparta Prague B: sparta-prague, sparta-rotterdam (name contains / is contained, not confirmed)
- Stal Rzeszów: fc-dnipro (name contains / is contained, not confirmed)
- Asteras Tripolis B: asteras-tripolis-fc (name contains / is contained, not confirmed)
- PAOK B: paok-thessaloniki (name contains / is contained, not confirmed)
- Makedonikos: iraklis-thessaloniki (name contains / is contained, not confirmed)
- Olympiacos B: olympiacos-fc (name contains / is contained, not confirmed)
- Feniks-Mariupol: fc-mariupol (name contains / is contained, not confirmed)
- Mačva: fk-macva-sabac (name contains / is contained, not confirmed)
- Jedinstvo: fk-jedinstvo-bijelo-polje, fk-smederevo (name contains / is contained, not confirmed)
- Borac 1926: fk-borac-cacak (name contains / is contained, not confirmed)
- Sepsi OSK Sfântu Gheorghe: acs-sepsi-osk (name contains / is contained, not confirmed)
- Voluntari: fc-voluntari (name contains / is contained, not confirmed)
- Concordia Chiajna: concordia-rotterdam (name contains / is contained, not confirmed)
- Olimpia Satu Mare: cd-olimpia (name contains / is contained, not confirmed)
- Iraklis Gerolakkou: iraklis-thessaloniki (name contains / is contained, not confirmed)
- Spartak Kostroma: fc-avangard-kursk (name contains / is contained, not confirmed)
- Dundalk: dundalk-gnr (name contains / is contained, not confirmed)

No staged id (259): Burgos, Córdoba, Ceuta, Albacete, Andorra, Real Sociedad B, Cádiz, Mirandés, Huesca, Monza, Catanzaro, Juve Stabia, Avellino, Mantova, Carrarese, Virtus Entella, Empoli, Südtirol, Reggiana, Pescara, SV Elversberg, SC Paderborn, Darmstadt 98, Greuther Fürth, Troyes, Le Mans, Rodez, Annecy, Pau, Dunkerque, Grenoble, Clermont, Boulogne, Laval, Amiens, Académico de Viseu, Porto B, União de Leiria, Leixões, Feirense, Benfica B, Felgueiras, Lusitânia Lourosa, Sporting CP B, Penafiel, Portimonense, Paços de Ferreira, Oliveirense, Cambuur, Jong PSV, Den Bosch, Dordrecht, Eindhoven, Jong FC Utrecht, Emmen, TOP Oss, Jong AZ, Helmond Sport, MVV Maastricht, Jong Ajax, RFC Liège, Patro Eisden Maasmechelen, Eupen, Jong KAA Gent, Seraing, Francs Borains, RSCA Futures, Jong Genk, Club NXT, Olympic Charleroi, RWDM Brussels, Rapperswil-Jona, Étoile Carouge, Nyon, Amedspor, Esenler Erokspor, Çorum, Bodrum, Pendikspor, Keçiörengücü, Bandırmaspor, Manisa, Boluspor, Ümraniyespor, Serikspor, Sakaryaspor, Peterhead, Cove Rangers, Kelty Hearts, East Kilbride, The Spartans, Stranraer, Elgin City, Annan Athletic, Stirling Albion, Edinburgh City, FAC Wien, FC Liefering, Ertl Glas Amstetten, First Vienna FC 1894, Austria Wien II, FC HOGO Hertha Wels, SK Rapid II, Austria Klagenfurt, SK Sturm Graz II, Schwarz-Weiß Bregenz, Táborsko, Artis Brno, Baník Ostrava B, Vlašim, Slavia Prague B, Chrudim, Hanácká Slavia Kroměříž, Prostějov, Sparta Prague B, Wieczysta Kraków, Chrobry Głogów, Polonia Warsaw, Pogoń Grodzisk Mazowiecki, Odra Opole, Stal Rzeszów, Pogoń Siedlce, Znicz Pruszków, GKS Tychy, Hillerød, Hvidovre, Kolding, Aarhus Fremad, Hobro, HB Køge, Middelfart, Västerås SK, IK Oddevold, Falkenbergs FF, Varbergs BoIS, IK Brage, Sandvikens IF, Östersunds FK, Utsiktens BK, Umeå FC, Lahti, JIPPO, EIF, PK-35, Klubi 04, JäPS, SJK Akatemia, KäPa, SalPa, Anagennisi Karditsa, Asteras Tripolis B, PAOK B, Kavala, Nestos Chrysoupoli, Kampaniakos, Makedonikos, Kalamata, Marko, Olympiacos B, Athens Kallithea, Hellas Syros, Egaleo, Ilioupoli, Chania, Panargiakos, Kozármisleny, Csákvár, Szeged, Tiszakécske, Karcag, Ajka, Soroksár, Szentlőrinc, Bukovyna Chernivtsi, Livyi Bereh Kyiv, Ahrobiznes Volochysk, Prykarpattia-Blaho, Probiy Horodenka, Feniks-Mariupol, Viktoriya Sumy, UCSA Tarasivka, Podillya Khmelnytskyi, Maccabi Petah Tikva, Maccabi Herzliya, Hapoel Rishon LeZion, Hapoel Kfar Shalem, F.C. Kiryat Yam, Hapoel Ra'anana, Maccabi Jaffa, Hapoel Afula, F.C. Kafr Qasim, Hapoel Nof HaGalil, Ironi Modi'in, Hapoel Acre, Hapoel Hadera, Mačva, Loznica, OFK Vršac, Jedinstvo, SU Dinamo Jug, Borac 1926, RFK Grafičar, Tekstilac, Kabel, FAP, Dubočica, Trayal, Ušće Novi Beograd, Sepsi OSK Sfântu Gheorghe, Bihor Oradea, Voluntari, ASA Târgu Mureș, Reșița, Bacău, Metalul Buzău, Afumați, Concordia Chiajna, Slatina, Dumbrăvița, 1599 Șelimbăr, Tunari, Olimpia Satu Mare, Câmpulung Muscel, Sepsi Sfântu Gheorghe, Omonia 29M, ASIL Lysi, MEAP Nisou, Chalkanoras Idaliou, Spartakos Kitiou, APEA Akrotiri, Digenis Akritas Morphou, Iraklis Gerolakkou, Ethnikos Latsion, AEZ Zakakiou, Achyronas-Onisilos, Egersund, Åsane, Raufoss, Rodina Moscow, Fakel Voronezh, KAMAZ Naberezhnye Chelny, Yenisey Krasnoyarsk, Spartak Kostroma, Chelyabinsk, Neftekhimik Nizhnekamsk, SKA-Khabarovsk, Volga Ulyanovsk, Ufa, Sokol Saratov, Chayka Peschanokopskoye, Dundalk, Cobh Ramblers, Bray Wanderers, UCD, Treaty United, Longford Town, Wexford, Finn Harps, Kerry.
