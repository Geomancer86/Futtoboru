# R-299: World Cup squad clubs 2006-2018 (alias check, club records, squad rows)

Validated: `python tools/data/staging.py validate --incoming R-299` -> 0 errors. No new matches or people.

## Method
- List: the club printed in the R-239/R-253/R-271/R-289/R-297 notes of `people.json` ("YYYY FIFA World Cup squad of X (shirt N, POS; club C (CODE) as printed ...") for the 2006, 2010, 2014 and 2018 squads, for every man with no `seasons/<year>/squads.json` row for that year (556 man-years, 265 distinct club strings). Men only in the squads wikitext and without such a note were not re-listed.
- Matching: accent-insensitive normalised names against `name`, `fullName`, id and `nameHistory` of staged and core clubs, then a same-country token check, then by hand against the staged club notes. 31 strings matched automatically; of these, 6 were homonyms in another country and were corrected by hand (Al Ahli KSA is `al-ahli-saudi-fc`, not the Dubai club; Corinthians (BRA) is `sport-club-corinthians-paulista`, not the English amateur club; America MEX `club-america-mexico-city`, not the Rio club; Colon ARG `colon-santa-fe`, not the Montevideo club; Olimpia (PAR) `olimpia-asuncion`, not the Honduran club; Platense (HON) `platense-puerto-cortes`, not the Argentine club) and Internacional (ROU) was dropped (id `molde-fk` was wrong).
- Club pages: English Wikipedia through the fetch tool (a small model summarises each page, so every record is a page summary; founding place, opening years, colours and coordinates only where printed). Where a page prints two values (founding year, capacity), both are in the note and the infobox one is staged.

## Decisions: strings matched to an existing id (no new record)
- 1860 Munich -> `tsv-1860-muenchen`
- APOEL -> `apoel-nicosia`
- Al Ahli -> `al-ahli-saudi-fc`
- Al Ain -> `al-ain-fc`
- Al Shabab -> `al-shabab-riyadh`
- Al-Ahli -> `al-ahli-saudi-fc`
- Al-Arabi (QAT) -> `al-arabi-qatar`
- Al-Kuwait -> `kuwait-sc`
- Al-Rayyan -> `al-rayyan-sc`
- Al-Sharjah -> `sharjah-fc`
- Alania Vladikavkaz -> `fc-spartak-vladikavkaz`
- América -> `club-america-mexico-city`
- April 25 -> `april-25-sc`
- Beijing Sinobo Guoan -> `beijing-guoan`
- Chiapas -> `jaguares-de-chiapas`
- Colón -> `colon-santa-fe`
- Corinthians -> `sport-club-corinthians-paulista`
- Cotonsport Garoua -> `coton-sport-garoua`
- Defensor Sporting -> `defensor-montevideo`
- Djoliba -> `djoliba-ac`
- ES Sétif -> `entente-de-setif`
- Gwangju Sangmu -> `gimcheon-sangmu`
- Gwangju Sangmu Phoenix -> `gimcheon-sangmu`
- Jaguares -> `jaguares-de-chiapas`
- Kayseri Erciyesspor -> `kayseri-erciyesspor`
- Krylya Sovetov Samara -> `pfc-krylia-sovetov-samara`
- Legia Warsaw -> `legia-warszawa`
- Marathón -> `cd-marathon`
- Maribor -> `nk-maribor`
- Metalist Kharkiv -> `fc-metalist-kharkiv`
- Moroka Swallows -> `moroka-swallows`
- Motagua -> `fc-motagua`
- Omonia -> `omonia-nicosia`
- Petro Atlético -> `petro-de-luanda`
- Port Vale -> `burslem-port-vale`
- Porto -> `futebol-clube-do-porto`
- Primeiro Agosto -> `primeiro-de-agosto`
- Randers -> `randers-fc`
- Real España -> `real-cd-espana`
- Red Bull Salzburg -> `fc-red-bull-salzburg`
- Saipa -> `saipa-fc`
- Sangju Sangmu -> `gimcheon-sangmu`
- Saturn Moscow Oblast -> `fc-saturn-ramenskoye`
- Saturn Ramenskoye -> `fc-saturn-ramenskoye`
- Seongnam Ilhwa Chunma -> `seongnam-fc`
- Sepahan -> `sepahan-sc`
- Slovan Bratislava -> `slovan-bratislava`
- Sporting CP -> `sporting-clube-de-portugal`
- Swansea City -> `swansea-town`
- Terek Grozny -> `fc-akhmat-grozny`
- Tijuana -> `xolos-de-tijuana`
- Veracruz -> `cd-veracruz`
- Wisła Kraków -> `wisla-krakow`
- Wisła Płock -> `wisla-plock`
- Olimpia (HON) -> `cd-olimpia`
- Olimpia (PAR) -> `olimpia-asuncion`
- Platense (HON) -> `platense-puerto-cortes`

Not matched on purpose (a different club): Toulouse (FRA) is not `toulouse-fc-1937` (dissolved 1967; the present club is a different legal club, new `toulouse-fc`); Troyes (the staged `as-troyes-savinienne` is the 1931 club, ESTAC dates from 1986 on its page); Ankaraspor is not `mke-ankaragucu`; Dalian Yifang is not `dalian-shide`; Hebei China Fortune is not Cangzhou Mighty Lions; Gaziantepspor is not Gaziantep F.K. (its page says a distinct entity); Ostersund (SWE) is not `osters-if`; Seongnam/Sangju/Gwangju Sangmu are the same club as `gimcheon-sangmu` (staged R-240 page: Gwangju 2002-2010, Sangju 2011-2020).

## New club records (en + es histories, grounds; no pt: none Portuguese-language except `cd-nacional-madeira`, whose es text is staged and no pt text was written)
82 clubs: `1-fsv-mainz-05`, `ac-ajaccio`, `ac-siena`, `adelaide-united`, `al-fateh-sc`, `al-jazira-club`, `al-raed-fc`, `al-taawoun-fc`, `brisbane-roar`, `catania-fc`, `caykur-rizespor`, `cd-nacional-madeira`, `central-coast-mariners`, `changchun-yatai`, `chivas-usa`, `colorado-rapids`, `dalian-professional-fc`, `dijon-fco`, `ea-guingamp`, `eintracht-braunschweig`, `fc-arsenal-tula`, `fc-augsburg`, `fc-crotone`, `fc-groningen`, `fc-krasnodar`, `fc-kuban-krasnodar`, `fc-lorient`, `fc-tokyo`, `foolad-khuzestan`, `getafe-cf`, `girona-fc`, `gold-coast-united`, `granada-cf`, `grenoble-foot-38`, `guangzhou-city-fc`, `guangzhou-fc`, `hebei-fc`, `houston-dynamo`, `istanbul-basaksehir`, `jeonbuk-hyundai-motors`, `kasimpasa-sk`, `kawasaki-frontale`, `konyaspor`, `la-galaxy`, `lobos-buap`, `los-angeles-fc`, `malaga-cf`, `melbourne-city-fc`, `melbourne-victory`, `minnesota-united-fc`, `new-england-revolution`, `new-york-city-fc`, `newcastle-jets`, `orlando-city-sc`, `palermo-fc`, `pfc-ludogorets-razgrad`, `portland-timbers-mls`, `rb-leipzig`, `real-salt-lake`, `reggina-1914`, `saba-qom`, `san-jose-earthquakes`, `sd-eibar`, `seattle-sounders-fc`, `sm-caen`, `spal-ferrara`, `stade-brestois-29`, `sydney-fc`, `tianjin-jinmen-tiger`, `tianjin-tianhai-fc`, `toronto-fc`, `toulouse-fc`, `tractor-sc`, `tsg-hoffenheim`, `ud-almeria`, `ud-las-palmas`, `us-sassuolo-calcio`, `vancouver-whitecaps-fc`, `villarreal-cf`, `wellington-phoenix`, `western-sydney-wanderers`, `zhejiang-professional-fc`

Strings matched to these new ids: 1899 Hoffenheim (GER) -> `tsg-hoffenheim`; Adelaide United (AUS) -> `adelaide-united`; Ajaccio (FRA) -> `ac-ajaccio`; Al Fateh (KSA) -> `al-fateh-sc`; Al Jazira (UAE) -> `al-jazira-club`; Al Raed (KSA) -> `al-raed-fc`; Al Taawoun (KSA) -> `al-taawoun-fc`; Almería (ESP) -> `ud-almeria`; Arsenal Tula (RUS) -> `fc-arsenal-tula`; Brest (FRA) -> `stade-brestois-29`; Brisbane Roar (AUS) -> `brisbane-roar`; Caen (FRA) -> `sm-caen`; Catania (ITA) -> `catania-fc`; Central Coast Mariners (AUS) -> `central-coast-mariners`; Changchun Yatai (CHN) -> `changchun-yatai`; Chivas USA (USA) -> `chivas-usa`; Colorado Rapids (USA) -> `colorado-rapids`; Crotone (ITA) -> `fc-crotone`; Dalian Yifang (CHN) -> `dalian-professional-fc`; Dijon (FRA) -> `dijon-fco`; Eibar (ESP) -> `sd-eibar`; Eintracht Braunschweig (GER) -> `eintracht-braunschweig`; FC Augsburg (GER) -> `fc-augsburg`; FC Tokyo (JPN) -> `fc-tokyo`; Foolad (IRN) -> `foolad-khuzestan`; Getafe (ESP) -> `getafe-cf`; Girona (ESP) -> `girona-fc`; Gold Coast United (AUS) -> `gold-coast-united`; Granada (ESP) -> `granada-cf`; Grenoble (FRA) -> `grenoble-foot-38`; Groningen (NED) -> `fc-groningen`; Guangzhou Evergrande (CHN) -> `guangzhou-fc`; Guangzhou R&F (CHN) -> `guangzhou-city-fc`; Guingamp (FRA) -> `ea-guingamp`; Hangzhou Greentown (CHN) -> `zhejiang-professional-fc`; Hebei China Fortune (CHN) -> `hebei-fc`; Houston Dynamo (USA) -> `houston-dynamo`; Jeonbuk Hyundai Motors (KOR) -> `jeonbuk-hyundai-motors`; Kasımpaşa (TUR) -> `kasimpasa-sk`; Kawasaki Frontale (JPN) -> `kawasaki-frontale`; Konyaspor (TUR) -> `konyaspor`; Krasnodar (RUS) -> `fc-krasnodar`; Kuban Krasnodar (RUS) -> `fc-kuban-krasnodar`; LA Galaxy (USA) -> `la-galaxy`; Las Palmas (ESP) -> `ud-las-palmas`; Lobos BUAP (MEX) -> `lobos-buap`; Lorient (FRA) -> `fc-lorient`; Los Angeles FC (USA) -> `los-angeles-fc`; Ludogorets Razgrad (BUL) -> `pfc-ludogorets-razgrad`; Mainz 05 (GER) -> `1-fsv-mainz-05`; Melbourne City (AUS) -> `melbourne-city-fc`; Melbourne Victory (AUS) -> `melbourne-victory`; Minnesota United FC (USA) -> `minnesota-united-fc`; Málaga (ESP) -> `malaga-cf`; Nacional (POR) -> `cd-nacional-madeira`; New England Revolution (USA) -> `new-england-revolution`; New York City FC (USA) -> `new-york-city-fc`; Newcastle Jets (AUS) -> `newcastle-jets`; Orlando City (USA) -> `orlando-city-sc`; Palermo (ITA) -> `palermo-fc`; Portland Timbers (USA) -> `portland-timbers-mls`; RB Leipzig (GER) -> `rb-leipzig`; Real Salt Lake (USA) -> `real-salt-lake`; Reggina (ITA) -> `reggina-1914`; SPAL (ITA) -> `spal-ferrara`; Saba Battery (IRN) -> `saba-qom`; San Jose Earthquakes (USA) -> `san-jose-earthquakes`; Sassuolo (ITA) -> `us-sassuolo-calcio`; Seattle Sounders FC (USA) -> `seattle-sounders-fc`; Siena (ITA) -> `ac-siena`; Sydney FC (AUS) -> `sydney-fc`; TSG Hoffenheim (GER) -> `tsg-hoffenheim`; Tianjin Quanjian (CHN) -> `tianjin-tianhai-fc`; Tianjin TEDA (CHN) -> `tianjin-jinmen-tiger`; Toronto FC (CAN) -> `toronto-fc`; Toulouse (FRA) -> `toulouse-fc`; Tractor Sazi (IRN) -> `tractor-sc`; Vancouver Whitecaps FC (CAN) -> `vancouver-whitecaps-fc`; Villarreal (ESP) -> `villarreal-cf`; Wellington Phoenix (AUS) -> `wellington-phoenix`; Western Sydney Wanderers (AUS) -> `western-sydney-wanderers`; Çaykur Rizespor (TUR) -> `caykur-rizespor`; İstanbul Başakşehir (TUR) -> `istanbul-basaksehir`

## Counts (incoming/R-299)
- `seasons/2006/squads.json`: 46 rows, 73 men (rows for existing clubs are unioned by the fold); 46 man-years remain without a row
- `seasons/2010/squads.json`: 53 rows, 98 men (rows for existing clubs are unioned by the fold); 45 man-years remain without a row
- `seasons/2014/squads.json`: 47 rows, 78 men (rows for existing clubs are unioned by the fold); 23 man-years remain without a row
- `seasons/2018/squads.json`: 57 rows, 113 men (rows for existing clubs are unioned by the fold); 35 man-years remain without a row
- clubs 82 new, grounds see file, en + es histories for each new club.

## Unsure
- `defensor-montevideo`: the page of the staged club is Defensor (1913); the 2006-2018 string is Defensor Sporting, the same club under its later name.
- `fc-akhmat-grozny`: the 2006-2008 men list Terek Grozny; the staged nameHistory has Terek and Akhmat (renamed 2017).
- `ac-siena`, `spal-ferrara`, `reggina-1914`, `catania-fc`, `palermo-fc`: the pages treat refounded clubs as one club; the men listed played for the pre-refounding entity. Same for `zhejiang-professional-fc` (Hangzhou Greentown), `dalian-professional-fc`, `guangzhou-city-fc` (page gives both 2011 and 1986 for the founding), `tianjin-tianhai-fc` (dissolution 2019 or 2020 on the page).
- `chivas-usa` and `la-galaxy` print a Carson ground of 27,000 under two names (StubHub Center, Dignity Health Sports Park); neither page says they are one stadium, so two ground ids exist.
- `vancouver-whitecaps-fc`: no founding year staged (page: 2009 in the lead, 1974 in the infobox).

## Gaps: clubs with no record yet (125 clubs, 149 man-years); by count
Amrokgang (PRK) x5, Pyongyang City (PRK) x3, San Juan Jabloteh (TRI) x3, Unattached (-) x3, ASA (ANG) x2, Ankaraspor (TUR) x2, Ashdod (ISR) x2, Beveren (BEL) x2, Gaziantepspor (TUR) x2, Golden Arrows (RSA) x2, Interclube (ANG) x2, Messina (ITA) x2, Municipal (GUA) x2, Rimyongsu (PRK) x2, Sobaeksu (PRK) x2, Team Wellington (NZL) x2, Varzim (POR) x2, Waasland-Beveren (BEL) x2, AEL (GRE) x1, ASO Chlef (ALG) x1, Abu Moslem (IRN) x1, Aduana Stars (GHA) x1, Ajax Cape Town (RSA) x1, Al Batin (KSA) x1, Al-Salmiya (KUW) x1, Al-Siliyah (QAT) x1, Alanyaspor (TUR) x1, Albirex Niigata (JPN) x1, Amiens (FRA) x1, Arles-Avignon (FRA) x1, Asan Mugunghwa (KOR) x1, Ashanti Gold (GHA) x1, Atromitos (GRE) x1, Auckland City (NZL) x1, Bechem Chelsea (GHA) x1, Benevento (ITA) x1, Brescia (ITA) x1, Brujas (CRC) x1, CD Real Sociedad (HON) x1, CS Constantine (ALG) x1, Canterbury United (NZL) x1, Chievo (ITA) x1, Chippa United (RSA) x1, Chorrillo (PAN) x1, Ciudad de Murcia (ESP) x1, Clermont (FRA) x1, Comunicaciones (GUA) x1, Daegu FC (KOR) x1, Deportivo Fabril (ESP) x1, Elazığspor (TUR) x1, Elche (ESP) x1, Energie Cottbus (GER) x1, Enyimba (NGA) x1, Eupen (BEL) x1, Evian (FRA) x1, FC Moscow (RUS) x1, FC Tampa Bay (USA) x1, FCSB (ROM) x1, Fethiyespor (TUR) x1, Gil Vicente (POR) x1, Gombe United (NGA) x1, Guizhou Renhe (CHN) x1, Göztepe (TUR) x1, Heart of Lions (GHA) x1, IR Tanger (MAR) x1, Incheon United (KOR) x1, Internațional (ROU) x1, Istres (FRA) x1, Kardemir Karabükspor (TUR) x1, Kavala (GRE) x1, Kharkiv (UKR) x1, King Faisal Babes (GHA) x1, KuPS (FIN) x1, Kyonggongop (PRK) x1, Le Mans (FRA) x1, Lechia Gdańsk (POL) x1, Lekhwiya (QAT) x1, Levadiakos (GRE) x1, Liberty Professionals (GHA) x1, Lokomotiva (CRO) x1, Louhans-Cuiseaux (FRA) x1, Mantova (ITA) x1, Maritzburg United (RSA) x1, Monastir (TUN) x1, Mons (BEL) x1, Moulins (FRA) x1, Naft Tehran (IRN) x1, Numancia (ESP) x1, Oita Trinita (JPN) x1, Omiya Ardija (JPN) x1, Oostende (BEL) x1, Padideh (IRN) x1, Paços de Ferreira (POR) x1, Platanias (GRE) x1, Plaza Amador (PAN) x1, Poiré (FRA) x1, Portimonense (POR) x1, Puntarenas (CRC) x1, Qingdao Jonoon (CHN) x1, RS Berkane (MAR) x1, Roskilde (DEN) x1, SV Sandhausen (GER) x1, Sagan Tosu (JPN) x1, San Francisco (PAN) x1, Sporting Covilhã (POR) x1, Sunshine Stars (NGA) x1, Séwé Sport (CIV) x1, Tapachula (MEX) x1, Timișoara (ROU) x1, Tom Tomsk (RUS) x1, Troyes (FRA) x1, TuS Koblenz (GER) x1, UTC (PER) x1, Umm Salal (QAT) x1, União de Leiria (POR) x1, Vaslui (ROU) x1, VfR Aalen (GER) x1, W Connection (TRI) x1, Warri Wolves (NGA) x1, Xerez (ESP) x1, YF Juventus (SUI) x1, Yeni Malatyaspor (TUR) x1, Águilas Doradas (COL) x1, Étoile Filante (TOG) x1, Östersund (SWE) x1

Not tried (no page or ambiguous): North Korean clubs (Amrokgang, Pyongyang City, Sobaeksu, Rimyongsu, Kyonggongop), `Unattached`, Kharkiv (UKR), Timisoara (ROU: Politehnica or ACS Poli), Internațional (ROU), Gaziantepspor (own page not read), Troyes.

## Next
1. The remaining clubs above as minimal club records (MLS-era and Gulf clubs done; Turkish, Italian and French second-tier clubs, Ghanaian, Nigerian, Angolan, Trinidadian, Iranian smaller clubs left).
2. The men of the squads wikitext without a note in `people.json` (reused ids): re-read the four squads pages for their printed clubs.
3. Coordinates and opening years for the new grounds.

## Fold (R-299, 2026-12-03)
- `incoming/R-299/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 77 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2006/squads.json`: 46 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010/squads.json`: 53 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2014/squads.json`: 47 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2018/squads.json`: 57 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
