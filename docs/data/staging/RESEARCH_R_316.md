# R-316: nationality pass 3 (Wikidata P27), the men R-313 did not reach

Validated: `python tools/data/staging.py validate --incoming R-316`. Corrections only, no new records.

## Method (R-313 method, two deviations)
List rebuilt from the current staging: men with a real staged birth date (born 1970 or later, id may end in 1865 where the birth was filled later), whose `country` equals the country of a club of a squad row they are in, and whose notes say the country came from the club or first staging; the men R-313 and R-312 corrected drop out because their country now differs from the club's. The 12 clubs R-313 worked first (Liverpool, Chelsea, Arsenal, Man United, Bayern, Sevilla, Dundee United, Real Madrid, Barcelona, Man City) were not queried again except the men R-313 listed unresolved. Order: Boca Juniors, Hibernian, Celtic, Rangers, Tottenham, Marseille, Porto, Ajax, Dortmund, then clubs by size. 28 SPARQL batches of 48 names (URL under 1,950 characters), `rdfs:label|skos:altLabel` in a VALUES list, footballer (P106 Q937857), birth P569, citizenships P27 by English label; read through the fetch tool (the small model copied the rows; every row was written to a scratch file and matched in a script by exact label + staged birth date; odd rows were re-checked by item id, e.g. Albert Riera Q215435 is listed as Slovenia while the staged man is Spanish: left unresolved).
Deviations: (1) the batches carry no club clause (`p:P54/ps:P54`): the exact staged birth date plus the exact label is the identity test, stricter than label + club; (2) article-title retry for unresolved men through the en Wikipedia sitelink (`schema:name`) of the guessed title.
A correction needs ONE Wikidata item matching label and staged birth date, ONE citizenship, mapping to an accepted slug (`Kingdom of the Netherlands` -> netherlands, `Kingdom of Denmark` -> denmark). `United Kingdom` alone stays unchanged (England/Scotland/Wales not decidable by P27).

## Counts
- Men in the list: 1,333 with a staged real birth date, plus R-313's 20 unresolved retried = 1,353
- Corrected (`proposed/staging_corrections.json`): 265
- Already right (one citizenship equal to the staged country): 576
- United Kingdom only, kept: 366
- Dual or multiple citizenships (listed, not changed): 125
- Ambiguous (two items with one label and birth): 1 (Kylian Mbappe: Q21621995 France; Q123410299 France|Cameroon; staged france = right either way, unchanged)
- Unmapped single citizenship: 0
- Unresolved: 19
- Not reached: about 1,340 men whose staged birth is still the 1865 placeholder (no date to match, labels alone are not an identity; they need R-01 style births first) and the leftover men of the 12 clubs R-313 had worked.

## Flags
- Lucas Melano (Q3560220, staged argentina -> paraguay): Wikidata alone says Paraguay; check before relying on it.
- Yann Sommer (Q667596, 1988-12-17): Wikidata gives only Italy (two queries), staged switzerland: not applied, Wikidata looks wrong (Swiss international); left unchanged.
- Munir El Haddadi -> morocco (single Wikidata citizenship; played for Spain at youth level).
- Luis Diaz (Colombian, 1997-01-13): the guessed article title is another man (Israel); not applied.
- Kepa Arrizabalaga: staged born 1984-01-13, Wikipedia/Wikidata 1994-10-03; the staged birth looks wrong (placeholder id); not touched here.
- Pepe (Q485697): Wikidata birth 1984-02-26 against staged 1983-02-26; Alireza Beiranvand: 1992-09-22 against staged 09-21; Jose Cardozo: 03-19 against 03-14; Israel Jimenez: 08-13 against 06-13: birth mismatch, no correction.

## Dual or multiple citizenships (not changed)
- Gabriel Paletta (gabriel-paletta-1865, Q342342): Italy, Argentina
- Lucas Viatri (lucas-viatri-1865, Q2732700): Italy, Argentina
- Facundo Roncaglia (facundo-roncaglia-1865, Q430802): Italy, Argentina
- Julio Buffarini (julio-buffarini-1988, Q6309137): Italy, Argentina
- Matías Caruzzo (matias-caruzzo-1984, Q2396927): Italy, Argentina
- Sebastián Villa (sebastian-villa-1996, Q47494583): Argentina, Colombia
- Bobo Baldé (bobo-balde-1975, Q529376): France, Guinea
- Shota Arveladze (shota-arveladze-1973, Q314365): Georgia, Soviet Union
- Madjid Bougherra (madjid-bougherra-1982, Q350377): France, Algeria
- Maurice Edu (maurice-edu-1986, Q322360): United States, Nigeria
- Serhii Rebrov (serhii-rebrov-1974, Q296992): Ukraine, Soviet Union
- Pierre-Emile Højbjerg (pierre-emile-hojbjerg-1995, Q11059683): France, Kingdom of Denmark
- Tanguy Ndombele (tanguy-ndombele-1996, Q27671184): France, Democratic Republic of the Congo
- Cyril Domoraud (cyril-domoraud-1971, Q533472): France, Ivory Coast
- Titi Camara (titi-camara-1972, Q939126): France, Guinea
- Abdoulaye Méïté (abdoulaye-meite-1980, Q120156): France, Ivory Coast
- Brahim Hemdani (brahim-hemdani-1978, Q663784): France, Algeria
- Camel Meriem (camel-meriem-1979, Q704406): France, Algeria
- Didier Drogba (didier-drogba-1978, Q48892): France, Ivory Coast
- Steve Mandanda (steve-mandanda-1985, Q1924): France, Democratic Republic of the Congo
- Deco (deco-1977, Q659634): Portugal, Brazil
- Derlei (derlei-1975, Q703983): Portugal, Brazil
- Fernando Belluschi (fernando-belluschi-1983, Q441224): Italy, Argentina
- James Rodríguez (james-rodriguez-1991, Q368441): Spain, Colombia
- Jan Koller (jan-koller-1973, Q152340): Czech Republic, Czechoslovakia
- Otto Addo (otto-addo-1975, Q472293): Ghana, Germany
- Marcel Schmelzer (marcel-schmelzer-1988, Q153416): Germany, East Germany
- Nuri Şahin (nuri-sahin-1988, Q75857): Turkey, Germany
- Denis Prychynenko (denis-prychynenko-1992, Q719267): Germany, Ukraine
- Marius Žaliūkas (marius-zaliukas-1983, Q167225): Lithuania, Soviet Union
- Bruno Zuculini (bruno-zuculini-1993, Q3645977): Italy, Argentina
- Lucas Leiva (lucas-leiva-1865, Q220593): Italy, Brazil
- Marcelo Grohe (marcelo-grohe-1987, Q1408157): Brazil, Germany
- Andreas Pereira (andreas-pereira-1996, Q17619350): Belgium, Brazil
- Diego Alves (diego-alves-1985, Q313082): Italy, Brazil
- Rhodolfo (rhodolfo-1986, Q3934132): Italy, Brazil
- Christian Gyan (christian-gyan-1978, Q1080076): Ghana, Kingdom of the Netherlands
- Bonaventure Kalou (bonaventure-kalou-1978, Q343965): Ivory Coast, Kingdom of the Netherlands
- Orkun Kökçü (orkun-kokcu-2000, Q56788302): Turkey, Kingdom of the Netherlands
- Luis Aguiar (luis-aguiar-1985, Q2560073): Italy, Uruguay
- Vikash Dhorasoo (vikash-dhorasoo-1973, Q298338): France, Mauritius
- Mario Balotelli (mario-balotelli-1990, Q129700): Italy, Ghana
- James McCarthy (james-mccarthy-1990, Q529013): Ireland, United Kingdom
- Emerson Sheik (emerson-sheik-1978, Q59870): Brazil, Qatar
- Diego Braghieri (diego-braghieri-1987, Q3707140): Italy, Argentina
- Iván Marcone (ivan-marcone-1990, Q5408414): Italy, Argentina
- Fernando Monetti (fernando-monetti-1989, Q5859939): Italy, Argentina
- Muzzy Izzet (muzzy-izzet-1974, Q740385): United Kingdom, Turkey
- Hamza Choudhury (hamza-choudhury-1997, Q23771218): United Kingdom, Bangladesh
- Nampalys Mendy (nampalys-mendy-1992, Q3335491): France, Senegal
- Enzo Kalinski (enzo-kalinski-1987, Q3612338): Poland, Argentina
- Héctor Villalba (hector-villalba-1994, Q5906098): Argentina, Paraguay
- Leandro Romagnoli (leandro-romagnoli-1981, Q372755): Portugal, Argentina
- Martín Cauteruccio (martin-cauteruccio-1987, Q955465): Uruguay, Argentina
- Mauro Cetto (mauro-cetto-1982, Q1337572): Italy, Argentina
- Walter Kannemann (walter-kannemann-1991, Q3612361): Germany, Argentina
- Hernán Barcos (hernan-barcos-1865, Q934259): Argentina, Peru
- Philippe Coutinho (philippe-coutinho-1992, Q311872): Spain, Portugal, Brazil
- Kaká (kaka-1982, Q531814): Italy, Brazil
- Rafael Tolói (rafael-toloi-1990, Q3928977): Italy, Brazil
- Sofiane Boufal (sofiane-boufal-1993, Q18637185): France, Morocco
- Mouez Hassen (mouez-hassen-1995, Q15087461): France, Tunisia
- Jonathan Urretaviscaya (jonathan-urretaviscaya-1990, Q717580): Spain, Uruguay
- Rodrigo (rodrigo-1991, Q376394): Spain, Brazil
- Steven Vitória (steven-vitoria-1987, Q3718823): Canada, Portugal
- João Mário (joao-mario-1993, Q6298271): Portugal, Angola
- Mohamed Sissoko (mohamed-sissoko-1985, Q216557): France, Mali
- Deividas Šemberas (deividas-semberas-1978, Q380028): Lithuania, Soviet Union
- Miloš Krasić (milos-krasic-1984, Q201910): Serbia, Serbia and Montenegro, Federal Republic of Yugoslavia, Socialist Federal Republic of Yugoslavia
- Rolan Gusev (rolan-gusev-1977, Q561553): Russia, Turkmenistan
- Ignacio Don (ignacio-don-1982, Q9007790): Argentina, Paraguay
- Thiago Silva (thiago-silva-1984, Q210453): France, Brazil
- Zavon Hines (zavon-hines-1988, Q1061973): United Kingdom, Jamaica
- Paul McShane (paul-mcshane-1986, Q316935): Ireland, Iceland
- Sone Aluko (sone-aluko-1989, Q572260): United Kingdom, Nigeria
- Yannick Sagbo (yannick-sagbo-1988, Q44888): France, Ivory Coast
- Paul Konchesky (paul-konchesky-1981, Q313090): Poland, United Kingdom
- Liédson (liedson-1977, Q213676): Portugal, Brazil
- Roudolphe Douala (roudolphe-douala-1978, Q614199): France, Cameroon
- William Carvalho (william-carvalho-1992, Q304416): Portugal, Angola
- Mauro Camoranesi (mauro-camoranesi-1976, Q189716): Italy, Argentina
- Dado Pršo (dado-prso-1974, Q296467): France, Croatia
- Hassan El Fakiri (hassan-el-fakiri-1977, Q1349797): Norway, Morocco
- Patrice Evra (patrice-evra-1981, Q1916): France, Senegal
- Jádson (jadson-1983, Q359160): Italy, Brazil
- Juninho (juninho-1982, Q485991): Poland, Brazil
- Jürgen Damm (jurgen-damm-1992, Q5957357): Mexico, Germany
- Marley Watkins (marley-watkins-1990, Q6771806): France, United Kingdom
- Tim Cahill (tim-cahill-1979, Q187238): Australia, Samoa
- Rudy Gestede (rudy-gestede-1988, Q520909): France, Benin
- Clemens Fritz (clemens-fritz-1980, Q160808): Germany, East Germany
- Mesut Özil (mesut-ozil-1988, Q83488): Turkey, Germany
- Sebastian Boenisch (sebastian-boenisch-1987, Q155816): Poland, Germany
- Stephan El Shaarawy (stephan-el-shaarawy-1992, Q12984): Italy, Egypt, Venezuela
- Josimar Mosquera (josimar-mosquera-1865, Q3268943): Argentina, Colombia
- Narcisse Ekanga (narcisse-ekanga-1865, Q2480144): Equatorial Guinea, Cameroon
- Fernando Amorebieta (fernando-amorebieta-1985, Q314250): Spain, Venezuela
- Sebastián Coates (sebastian-coates-1990, Q311941): Spain, Uruguay
- Brian Atkinson (brian-atkinson-1971, Q4963004): Canada, United Kingdom
- Ignacio Scocco (ignacio-scocco-1985, Q1709911): Italy, Argentina
- Wilfried Zaha (wilfried-zaha-1992, Q713711): United Kingdom, Ivory Coast
- Bakary Sako (bakary-sako-1988, Q401771): France, Mali
- Loukas Vyntra (loukas-vyntra-1981, Q318553): Greece, Czechoslovakia
- Layvin Kurzawa (layvin-kurzawa-1992, Q1809423): Poland, France
- Abdou Diallo (abdou-diallo-1996, Q18685713): France, Senegal
- Colin Dagba (colin-dagba-1998, Q55977534): France, Benin
- Mauro Icardi (mauro-icardi-1993, Q136986): Italy, Argentina
- Abdoulaye Doucouré (abdoulaye-doucoure-1993, Q13427925): France, Mali
- Yıldıray Baştürk (yildiray-basturk-1978, Q76322): Turkey, Germany
- Bülent Akın (bulent-akin-1978, Q2705560): Belgium, Turkey
- Artur Moraes (artur-moraes-1981, Q179069): Italy, Brazil
- Memphis Depay (memphis-depay-1994, Q1894): Ghana, Kingdom of the Netherlands
- Ariel Ibagaza (ariel-ibagaza-1976, Q314445): Spain, Argentina
- Veljko Paunović (veljko-paunovic-1977, Q612930): Spain, Serbia
- Niko Kranjčar (niko-kranjcar-1984, Q84272): Austria, Croatia
- Andrés Guardado (andres-guardado-1986, Q19364): Spain, Mexico
- DeAndre Yedlin (deandre-yedlin-1993, Q6381120): United States, Latvia
- Héctor Moreno (hector-moreno-1988, Q313158): Spain, Mexico
- Djibril Cissé (djibril-cisse-1981, Q1936): France, Ivory Coast
- Lukas Podolski (lukas-podolski-1985, Q134976): Poland, Germany
- Blerim Džemaili (blerim-dzemaili-1986, Q253348): Switzerland, North Macedonia
- Sami Khedira (sami-khedira-1987, Q54094): Germany, Tunisia
- Bojan (bojan-1990, Q179172): Spain, Serbia
- Vladimir Smicer (vladimir-smicer-1973, Q311342): Czech Republic, Czechoslovakia
- Mauricio Pochettino (mauricio-pochettino-1865, Q313000): Spain, Argentina

## Unresolved (no matching row by label, article title or birth date)
- cesar-sanchez-1865: staged born 1971-09-02; no Wikidata row by label or article title (or no P27)
- xavi-1980: staged born 1980-01-25; no Wikidata row by label or article title (or no P27)
- sadio-mane-1992: staged born 1992-04-10; no Wikidata row by label or article title (or no P27)
- luis-diaz-1997: staged born 1997-01-13; no Wikidata row by label or article title (or no P27)
- adriano-1865: staged born 1984-10-26; no Wikidata row by label or article title (or no P27)
- kepa-1865: staged born 1984-01-13; Wikipedia article gives 1994-10-03
- pepe-1983: staged born 1983-02-26; no Wikidata row by label or article title (or no P27)
- alex-1982: staged born 1982-06-17; no Wikidata row by label or article title (or no P27)
- egidio-arevalo-rios-1982: staged born 1982-01-01; no Wikidata row by label or article title (or no P27)
- rodrigo-barrera-1865: staged born 1970-03-30; no Wikidata row by label or article title (or no P27)
- marcelo-moreno-1987: staged born 1987-06-18; no Wikidata row by label or article title (or no P27)
- israel-jimenez-1989: staged born 1989-06-13; no Wikidata row by label or article title (or no P27)
- pedrinho-2002: staged born 2002-07-11; no Wikidata row by label or article title (or no P27)
- peter-sweeney-1984: staged born 1984; no Wikidata row by label or article title (or no P27)
- albert-riera-1982: staged born 1982-04-15; no Wikidata row by label or article title (or no P27)
- eduardo-1982: staged born 1982-09-19; no Wikidata row by label or article title (or no P27)
- alireza-beiranvand-1992: staged born 1992-09-21; no Wikidata row by label or article title (or no P27)
- yann-sommer-1988: staged born 1988-12-17; no Wikidata row by label or article title (or no P27)
- jose-cardozo-1865: staged born 1971-03-14; no Wikidata row by label or article title (or no P27)

## Next
1. Placeholder-birth men (1865 in the id, no date): Wikidata match by label + club list needed, or R-01 births first.
2. England/Scotland/Wales men whose only Wikidata citizenship is the United Kingdom need the national team (P1532).
- Albert Riera (1982-04-15): Wikidata Q215435 lists Slovenia only (looks wrong), not applied.

## Fold (R-316, 2026-12-03)
- `incoming/R-316/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/held_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 264 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
