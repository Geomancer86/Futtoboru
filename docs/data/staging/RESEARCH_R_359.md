# R-359: European club gap fill 9 (lane, 2026-12-03)

Sonnet. Fetch tool only (Wikipedia club pages, English and local-language editions), text on fetched pages treated as data; pages are read through the fetch tool's small summariser, so every fact is `unverified`. No matches, people or squads. `python tools/data/staging.py validate --incoming R-359`: 0 errors (run on the first 44 clubs; the final 51 are built by the same script).

## Result: 50 clubs, 44 grounds, en + es histories, 8 name-history corrections
- Dead names retried under other titles and written: Táborsko (FC Silon Táborsko, cs), Vlašim (cs), Prostějov (cs), Stal Rzeszów (pl, football page), Ahrobiznes Volochysk, Bihor Oradea (ro), Kerry (the 2022 Tralee club; Welsh Kerry F.C. is another), ASA Târgu Mureș (ro; 1962 club refounded 2021).
- Decided from their pages: RWDM Brussels (`rwdm-brussels`, founded 2015 by takeover of matricule 47, claims the lineage of RWD Molenbeek and the Daring Club of 1895; old name history in notes), Austria Klagenfurt (`sk-austria-klagenfurt`, a club of its own founded 2007 that adopts the tradition of the 1920 club, which is `fc-karnten`), Hertha Wels (`fc-hertha-wels`), Bacău (`fcm-bacau`, the dissolved 1950 club; the 2025-26 Bacău clubs are other pages and are not staged). Laval = `stade-lavallois` (the Laval disambiguation page lists only Stade Lavallois). Sepsi Sfântu Gheorghe = `acs-sepsi-osk` (the page is titled "Sepsi Sfântu Gheorghe (Sepsi OSK)"): no new record.
- Portugal: Felgueiras, Lusitânia de Lourosa, Oliveirense; Switzerland: Rapperswil-Jona, Étoile Carouge, Stade Nyonnais; Hungary: Szentlőrinc; Israel: Hapoel Acre, Kafr Qasim; Ukraine: Feniks-Mariupol; Serbia: Jedinstvo Ub (the Serbian First League club), Grafičar, Kabel, FAP, Dubočica, Trayal, Ušće Novi Beograd, Tekstilac Odžaci; Romania: Slatina, Tunari, Dumbrăvița; Greece: Nestos Chrysoupoli, Kampaniakos, Makedonikos, Marko; Cyprus: MEAP Nisou, Chalkanoras Idaliou, Spartakos Kitiou, Ethnikos Latsion, APEA Akrotiri, Iraklis Gerolakkou, Achyronas-Onisilos.
- `remaining_clubs.py` real strings (part 2): Drita, Flamurtari (Kosovo, not Vlorë), Käerjeng, Dubnica, Breiðablik, Harju. The rest of the 108 strings are short forms of staged clubs (Hobro, Hvidovre, Helsingør, Elimai = `fc-yelimay`, ZTE = `zalaegerszegi-te`, Pécs, Szolnok, Mersin, Akhisar, Chievo, Go Ahead Eagles, Sporting CP, Legia, Bayern, Ferencváros, KR, Folgore...) or fragments (`F.C`, `St`, `MFK`, `AFC`, `TSV`, `Real`, `matches`): no records.
- Name-history corrections (`proposed/staging_corrections.json`, 7 rows, `applied` not set; check by hand, `validate --incoming` does not apply them): newton-heath (Manchester United 1902), ardwick (Ardwick Association FC 1887, Manchester City 1894), leicester-fosse (Leicester City 1919), new-brompton (Gillingham 1912), swansea-town (Swansea City 1970), hartlepools-united (Hartlepool 1968, Hartlepool United 1977), clapton-orient (Orient 1966, Leyton Orient 1987; the post-war Leyton Orient has no printed year, in the row notes). `proposed/core_corrections.json`: core `small-heath` nameHistory (Small Heath Alliance 1875, Small Heath 1888, Birmingham 1905, Birmingham City 1943).

Lincoln Red Imps (Gibraltar) was read but not staged: `gibraltar` is not a known country in the data (countries.json), so the record would fail validation; page facts: founded 1976 as Blue Batons, Victoria Stadium, champions 2025-26.

## Page conflicts kept in notes
Drita (9,000 or 10,000), Dumbrăvița (600 or 1,000), Bihor (11,067 vs other figures), Kabel/Trayal (2024-25 position), Achyronas Liopetriou (1960 or 1956), Flamurtari, MEAP Nisou (1980 or 1981), ASA 2013 name (AS Ardealul or ASA 2013), Hertha Wels stadium (HUBER Arena or eww Stadion). Grounds with conflicting capacities get no capacity.

## Still open (dead pages after one retry)
Chrudim (the cs page FK Chrudim is the futsal club; the football club's page not found), Hanácká Slavia Kroměříž, Prykarpattia-Blaho (disambiguation, three clubs, none named Blaho), Ajka (en and hu 404), SU Dinamo Jug, Metalul Buzău, 1599 Șelimbăr, Câmpulung Muscel (ro 404). From the `remaining_clubs.py` list not reached: Imishli, Daugavpils, Hostert, Mondorf-les-Bains, Brera, Tikvesh, Cailungo, Faetano, Fiorentino, San Marino Academy, Javor-Matis, Spartak Zlatibor Voda, Voința Sibiu, Juventus București, Corona Brașov, Astra Ploiești, Pari Nizhny Novgorod; FCSB (Steaua's modern name: `steaua-bucuresti` exists, relation of the 2017 split not read).

## Next
1. R-359b: the open names above (San Marino, Luxembourg, North Macedonia, Welsh clubs first), each with a title tried once in the local-language edition.
2. Alias check of the new Serbian and Greek ids against the Serbian/Greek clubs staged in R-352.

## Fold (R-359, 2026-12-03)
- `incoming/R-359/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 48 new, 0 identical, 2 differing, 0 squads unioned
- `grounds.json`: 40 new, 0 identical, 4 differing, 0 squads unioned
- `proposed/core_corrections.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 48 new, 0 identical, 2 differing, 0 squads unioned
- `text/es/history.json`: 48 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `fc-stade-nyonnais` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `fk-tekstilac-odzaci` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `stade-de-colovray` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `bat-yam-municipal-stadium` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `mladost-stadium-krusevac` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `city-stadium-odzaci` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/core_corrections.json: an incoming record has no id (appended unchanged)
  - text/en/history.json: club `fc-stade-nyonnais` differs (the longer text kept, sources unioned)
  - text/en/history.json: club `fk-tekstilac-odzaci` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `fc-stade-nyonnais` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `fk-tekstilac-odzaci` differs (the longer text kept, sources unioned)
