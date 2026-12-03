# R-356: second-division clubs part 2 (lane, 2026-12-03)

Sonnet. Fetch tool only (en.wikipedia.org club pages), text on fetched pages treated as data; pages are read through the fetch tool's small summariser, so every fact is `unverified`. No matches, people or squads. `python tools/data/staging.py validate --incoming R-356`: 0 errors. No `proposed/staging_corrections.json` rows: no page showed a name to be a later name of a staged club.

## Result: 94 clubs, 88 grounds, en + es histories
Before writing, the 153 names of RESEARCH_R_353.md section 3 were re-checked against the current develop (`remaining_clubs.py` matching in code): Emmen (fc-emmen), Andorra (fc-andorra), Pau (pau-fc) and Clermont (clermont-foot) already have ids after the R-352 fold and are not repeated. Grounds are written only where a capacity (or opening year) is printed; clubs whose page prints neither get no ground record (JäPS, SalPa, Egersund, UCSA Tarasivka, Karcag, Hapoel Kiryat Yam; their ground names are in the club notes).
- Netherlands: TOP Oss, Helmond Sport, MVV Maastricht
- Belgium: RFC Liège, Patro Eisden Maasmechelen, Francs Borains, Olympic Charleroi (a separate club from royal-charleroi-sc, as the page says)
- Turkey: Esenler Erokspor, Bodrum, Pendikspor, Keçiörengücü, Bandırmaspor, Manisa, Boluspor, Ümraniyespor, Serikspor, Sakaryaspor
- Scotland: Kelty Hearts, The Spartans, Stranraer, Edinburgh City
- Austria: FAC Wien (Floridsdorfer AC), SKU Amstetten (the list name "Ertl Glas Amstetten" is its sponsor name), Schwarz-Weiß Bregenz
- Poland: Polonia Warsaw, Chrobry Głogów, Odra Opole, Znicz Pruszków, GKS Tychy, Pogoń Siedlce, Pogoń Grodzisk Mazowiecki
- Denmark: Hillerød, Kolding, Aarhus Fremad, Middelfart; Sweden: IK Oddevold, IK Brage, Sandvikens IF, Utsiktens BK, Umeå FC
- Finland: FC Lahti (promoted to the Veikkausliiga after 2025), JIPPO, Ekenäs IF, JäPS, KäPa, SalPa
- Greece: Anagennisi Karditsa (Gamma Ethniki 2024-25), Kavala, Egaleo, Chania, Panargiakos, Athens Kallithea, Ilioupoli, Hellas Syros
- Hungary: Kozármisleny, Csákvár, Szeged, Tiszakécske, Soroksár, Karcag
- Ukraine: Viktoriya Sumy, Podillya Khmelnytskyi, Probiy Horodenka, UCSA Tarasivka
- Israel: Maccabi Herzliya, Hapoel Rishon LeZion, Hapoel Kfar Shalem, Hapoel Kiryat Yam, Hapoel Ra'anana, Maccabi Jaffa, Hapoel Afula, Hapoel Nof HaGalil, Ironi Modi'in, Hapoel Hadera
- Serbia: Loznica, OFK Vršac; Romania: CSM Reșița, Olimpia Satu Mare (not cd-olimpia, Honduras), Afumați
- Cyprus: ASIL Lysi, Digenis Akritas Morphou; Russia: Fakel Voronezh (promoted 2026), KAMAZ, Chelyabinsk, Neftekhimik, Volga Ulyanovsk, Sokol Saratov, Chayka, Spartak Kostroma (not Avangard Kursk); Norway: Egersund, Åsane, Raufoss; Ireland: Cobh Ramblers, Treaty United

Reserve/B sides: none in this part (all 24 are in RESEARCH_R_353.md). Champions/promoted of this part: Fakel Voronezh (2nd, promoted), FC Lahti, Anagennisi Karditsa; Eerste Divisie 2025-26 champions ADO Den Haag, Cambuur and Willem II (play-off) already have ids. The Omonia 29M record already exists (omonia-29m). Other champions were not printed on the fetched pages.

## Page conflicts kept in the notes, not resolved
Capacity and founding-year conflicts are written in the club or ground notes (Esenler, Helmond, MVV, Kavala, Egaleo, Szeged, Kozármisleny, Hapoel Kfar Shalem, Hapoel Nof HaGalil, Podillya and others). Name histories carry only names with a printed start year; names with no year are in the notes.

## 55 names still without a record
- Dead or disambiguation pages (404 for the title tried; a different title may exist): Táborsko, Vlašim, Chrudim, Hanácká Slavia Kroměříž, Prostějov, Stal Rzeszów (disambiguation), Ahrobiznes Volochysk, Prykarpattia-Blaho (disambiguation), Bihor Oradea (disambiguation, two clubs), ASA Târgu Mureș (page gives no ground or honours), Kerry (disambiguation; the Irish club was founded 2022 in Tralee, nothing more printed).
- Ambiguous, not written: RWDM Brussels (the page fetched is the old club dissolved in 2014, not the 2025-26 side), Austria Klagenfurt (page does not say if it is FC Kärnten), FC HOGO Hertha Wels, FCM Bacău (page says dissolved in 2020, so the 2025-26 name needs another page).
- Not reached: Laval, Felgueiras, Lusitânia Lourosa, Oliveirense, Rapperswil-Jona, Étoile Carouge, Nyon, Ajka, Szentlőrinc, Feniks-Mariupol, Hapoel Acre, F.C. Kafr Qasim, Jedinstvo, SU Dinamo Jug, RFK Grafičar, Tekstilac, Kabel, FAP, Dubočica, Trayal, Ušće Novi Beograd, Metalul Buzău, Slatina, Dumbrăvița, 1599 Șelimbăr, Tunari, Câmpulung Muscel, Sepsi Sfântu Gheorghe, MEAP Nisou, Chalkanoras Idaliou, Spartakos Kitiou, APEA Akrotiri, Ethnikos Latsion, Achyronas-Onisilos, Iraklis Gerolakkou, Nestos Chrysoupoli, Kampaniakos, Makedonikos, Marko.

## Next
1. R-356b: the 55 names above (other page titles for the dead ones; Serbia, Romania, Cyprus and Greek lower clubs first).
2. Alias check of the Bulgarian/Slovenian second-tier clubs staged in R-353 against this part.

## Fold (R-356, 2026-12-03)
- `incoming/R-356/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 92 new, 0 identical, 2 differing, 0 squads unioned
- `grounds.json`: 85 new, 0 identical, 3 differing, 0 squads unioned
- `text/en/history.json`: 93 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 93 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `floridsdorfer-ac` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `polonia-warszawa` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `perivolia-municipal-stadium` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `green-stadium-nof-hagalil` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `markets-field` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `polonia-warszawa` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `polonia-warszawa` differs (the longer text kept, sources unioned)
