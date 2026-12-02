# R-252: European club gap fill 2 + Sweden cup finals (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-252`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. English Wikipedia club pages read through the fetch tool's small summariser (first 100,000 characters of long pages), so every figure is a page summary; a 404 = no record. No new matches or people.

## Counts
- `clubs.json` 90 new (country by where the club is based: Ukraine `ukraine`, Belgrade clubs `serbia`, Czech clubs `czech-republic`; Tavriya Simferopol staged `ukraine`), `grounds.json` 86 new, `text/en/history.json` and `text/es/history.json` 90 each (short, facts as printed; ground capacities where printed, openings where printed; no coordinates).
- `era/events.json` 3: Sweden's Svenska Cupen finals 1998-99 (AIK over IFK Goteborg), 1999-2000 (Orgryte over AIK) and 2001-02 (Djurgarden over AIK), news-only, year-certainty placeholder date 30 June. Source: the club tables of the Svenska Cupen page; the page prints no date, score, venue or line-ups and has no season pages for these years.
- Order: the R-250 finalists/champions first (Norway, Ukraine, Hungary, Czech, Serbia, Poland, Bulgaria, Croatia, Romania, Denmark, Sweden, Belgium, Greece, Russia), then R-246 table clubs by seasons in the tables (8 down to 4 seasons, some with fewer).

## Name check (1)
Re-run over staged `clubs.json` + core `clubs.json` (accent-insensitive name, fullName, id; the R-250 variants). 526 distinct table strings, 363 without a match before this batch, 280 after. Name strings that map to an existing id (no new record made): Xamax -> `neuchatel-xamax`; Grasshopper, Grasshopper Club -> `grasshopper-club-zurich`; LASK Linz -> `lask`; AB Copenhagen -> `akademisk-boldklub`; Odd Grenland -> `odds-ballklubb`; Kispest Honved -> `budapest-honved`; Zenit St. Petersburg -> `fc-zenit-saint-petersburg`; Legia Warsaw -> `legia-warszawa`; Polonia Warsaw -> `polonia-warszawa`; Ferencvaros -> `ferencvarosi-tc`; MTK Hungaria -> `mtk-budapest`; Gyor -> `gyori-eto-fc`; OFK Beograd -> `ofk-belgrade`; Lovech -> `pfc-litex-lovech`; Dukla (Czech) -> `dukla-prague`; Croatia Zagreb -> `dinamo-zagreb`; Germinal Beerschot -> `germinal-ekeren`; Admira Wacker Modling -> `fc-admira-wacker`; III. Kerulet -> `iii-keruleti-tue`; Boldklubben 1893 -> `boldklubben-af-1893`; Apollon Athens -> `apollon-smyrnis` (not read); Sartid -> `fk-smederevo` (new); CSKA Kyiv -> `fc-arsenal-kyiv` (new); Rostselmash -> `fc-rostov` (new); Neftochimic Burgas -> `pfc-naftex-burgas` (new); Skoda Xanthi -> `xanthi-fc` (new); Alania Vladikavkaz -> `fc-spartak-vladikavkaz` (R-250); Dnipro -> `fc-dnipro`. Table-internal duplicates (Lyngby FC/Lyngby BK = `lyngby-boldklub`; Groningen/FC Groningen; Den Bosch/FC Den Bosch, `bvv-den-bosch` is another club; Lokeren/Sporting Lokeren; Beroe/Olimpik-Beroe; Zirka/Zirka-NIBAS; Goztepe/Goztepe A.S.; Oostende; Hajduk Beograd, Radnicki Beograd) are one id each when written.
- Not the same club though the name looks alike: Gaziantepspor (1969-2020) is not `Gaziantep F.K.` (founded 1988 as Sankospor), so Gaziantepspor was not staged; Zeleznik (Belgrade) is not Zeleznicar Beograd; Pogon Szczecin is not staged `pogon-lwow`; Stal Alchevsk / Stal Stalowa Wola are not `stal-mielec`.

## Unsure and doubts
- `fcv-farul-constanta`: the page also covers the 2016 bankruptcy and the 2021 merger with Viitorul and credits the 2016-17 title to Viitorul; the record keeps only the printed 1920 founding and the old names.
- `pfc-naftex-burgas`: the page "Neftochimic Burgas" redirects to Naftex Burgas (folded 2009); a separate PFC Neftochimic claims to be the successor; infobox founded 1986, text 1962.
- `fc-karpaty-lviv`, `fc-arsenal-kyiv`, `fc-dnipro`: capacities differ between infobox and text; both are in the notes. Tavriya: the page lists several grounds, only the Simferopol one with a capacity is staged.
- Pages whose first 100,000 characters only were read are marked in each note; honours sections of `pfc-krylia-sovetov-samara` were cut off and not staged.
- `ks-amica-wronki` page prints no former names beyond the merger roots.

## Gaps (404 or unresolved)
- 404 or no club page found, so no record: Oțelul Galați (two titles tried), FC Salgueiros, K. Beveren, NK Varaždin (1931) (the NK Varteks page is a disambiguation page, so Varteks is not staged), FC Zemun's first title (found as FK Zemun). Lommel's ground is not printed.
- Sweden: finals 1998-99, 1999-2000, 2001-02 staged from the club tables only (no score, venue or date).

## Remaining (not staged)
About 250 clubs remain (280 name strings of R-246's tables without an id, minus roughly 30 variants of ids above). Biggest groups left by seasons: Aarhus Fremad, Esbjerg, Midtjylland, Vejle done; Greece (Apollon read-not, Paniliakos, Panachaiki, Athinaikos, Kavala, Kalamata, Ethnikos Piraeus, Ethnikos Asteras, Edessaikos, Veria, Proodeftiki); Russia (Lokomotiv, Zhemchuzhina, KAMAZ, Uralmash, Baltika, Shinnik, Fakel, Uralan, Saturn, Tekstilshchik, Lada, Tyumen); Ukraine (Prykarpattya, Kremin, SC Mykolaiv, Zirka, Volyn, Zorya, Temp, Veres, Stal Alchevsk, Illichivets, Zakarpattia, Polihraftekhnika); Poland (Hutnik, Petrochemia, Slask, Groclin, Ruch Radzionkow, Rakow, Odra done, Miliarder, Olimpia/Lechia Gdansk, Siarka, Sokol Tychy, KSZO); Czech (Boby Brno, Bohemians Prague, Blsany, Kaucuk Opava/Opava, Brno, Union Cheb, Svit Zlin, Karvina, Dukla Pribram, Marila Pribram, Synot, Svarc Benesov, Uherske Hradiste); Croatia (Marsonia, Istra, Slaven Belupo, Inker, Segesta, Zadar, Cakovec, Primorac, Neretva, Belisce, Mladost 127, Orijent, Vukovar 91, Pomorac, Kamen Ingrad, TSK Topolovac); Romania (Bacau, Astra, Inter Sibiu, Politehnica Timisoara, Jiul, Chindia, Resita, Foresta Suceava, Onesti, Rocar, U Craiova, Electroputere, Maramures, Iasi, Satu Mare, Extensiv, Gaz Metan, UM Timisoara); Serbia (Zeleznik, Mladost Lucani, Radnicki Nis, Radnicki Kragujevac, Becej, Borac Cacak, Milicionar, Sutjeska, Mogren, Spartak Subotica, Zeta, Sloboda Uzice, Pristina, Rudar Pljevlja, Zvezdara, Mladost Apatin); Hungary (Bekescsaba, Stadler, Siofok, Pecs, Diosgyor, Nyiregyhaza, Gazszer, Parmalat, Sopron, Fehervar, Tiszakecske, Dunaferr, Nagykanizsa); Bulgaria (Etar, Shumen, Levski Kyustendil, Montana, Spartak Plovdiv, Rakovski, Spartak Pleven, Metalurg Pernik, Velbazhd, Chernomorets Burgas, Beroe, Maritsa, Septemvri, Belasitsa, Hebar, Cherno More, Lokomotiv Oryahovitsa); Turkey (Erzurumspor, Adanaspor, Denizlispor, Altay, Yimpas, Rizespor, Sakaryaspor, Dardanelspor, Karabukspor, Goztepe, Siirtspor, Diyarbakirspor, Malatyaspor); Netherlands (MVV, Cambuur, Den Bosch, Groningen, RBC); Belgium (Harelbeke, Lokeren, La Louviere, Oostende, Geel, Molenbeek, Beveren); Portugal (Alverca done; Uniao de Leiria, Estrela da Amadora, Gil Vicente, Rio Ave, Pacos de Ferreira, Santa Clara, Chaves, Varzim, Aves, Salgueiros); Austria (Vorwarts Steyr, Austria Lustenau, Bregenz, FC Linz, VfB Modling, Karnten); Denmark (Naestved, Aarhus Fremad, Esbjerg, Midtjylland, Hvidovre, Sonderjylland); Sweden (Sundsvall, Umea, Oddevold, Vasteras, Ljungskile, Kalmar); Norway (Haugesund, Ham-Kam, Vif, Hodd, Strindheim).

## Next
1. Continue the groups above, a country at a time (champions' countries first), by seasons in the tables.
2. Re-read the 100,000-character cut-offs where an honours list matters (Krylia Sovetov, Karpaty).
3. Coordinates and openings for the 86 grounds.

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`), en.wikipedia `Svenska_Cupen` for the three finals.

## Fold (R-252, 2026-12-02)
- `incoming/R-252/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 86 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 90 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
