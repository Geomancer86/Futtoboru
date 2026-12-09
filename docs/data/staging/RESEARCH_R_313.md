# R-313: nationality pass 2 (Wikidata P27), staged men born 1970 or later whose country came from their club

Validated: `python tools/data/staging.py validate --incoming R-313`. Method as R-312 part (b): per club, Wikidata SPARQL (query.wikidata.org through the fetch tool, URLs under 2000 characters), exact English label or alias (`rdfs:label|skos:altLabel`) in a VALUES list, the man's full `p:P54/ps:P54` list holding the club item (club QIDs found from the club's en Wikipedia sitelink and checked by label: Liverpool Q1130849, Chelsea Q9616, Arsenal Q9617, Manchester United Q18656, Bayern Q15789, Hibernian Q192597, Sevilla Q10329, Dundee United Q192873, Real Madrid Q8682, Tottenham Q18741, Rangers Q19597, Celtic Q19593, Barcelona Q7156), birth P569 equal to the staged date, citizenships P27 by English label. A batch lists several clubs of the same lane; the club check is "any club of the batch", the birth date and label carry the identity. The fetch tool returns a small-model copy of the rows, so a copied row can be wrong (one Luis Diaz row read "Israel" and was dropped; Mancienne checked again by a direct query: Wikidata gives Seychelles only).

## Step 1: the list (script)
Staged men born 1970 or later, not among the 154 men R-312 checked or corrected, whose `country` equals the country of a club of a squad row they are in, and whose notes say the country came from the club (or no source line / note mentions a national team): **2386 men** in 265 clubs. Order: club size (most such men first; each man is assigned to his largest club): Liverpool 78, Chelsea 77, Arsenal (`royal-arsenal`) 71, Boca Juniors 66, Manchester United (`newton-heath`) 65, Bayern 59, Hibernian 56, Sevilla 53, Dundee United 50, Tottenham 50, Real Madrid (`madrid-fc`) 48, Rangers 46, Barcelona 46, Manchester City (`ardwick`) 46, Celtic 45 (counts include men also in a smaller club).

## Step 2 and 3: counts
- Checked (a Wikidata row matched by label + birth date, or no matching row): 725 of 2386
- Corrected (`proposed/staging_corrections.json`): 236
- Already right (one citizenship equal to the staged country, or only "United Kingdom" for a man staged england/scotland/wales: not decidable between the four nations, left as is): 412 (of which UK-only 299)
- Dual or multiple citizenships (listed, not changed): 57
- Unmapped single citizenship: 0
- Ambiguous (several items with that label and birth): 0
- Unresolved (no row for the label + club in the batch, e.g. a different Wikidata label, or the copied result dropped it): 20
- Not reached (clubs after the first ones in the order, no query run): 1661

## Dual or multiple citizenships (not changed)
- Keylor Navas (keylor-navas-1986, Q969423): Costa Rica, Spain
- Eduardo Camavinga (eduardo-camavinga-2002, Q62960177): Angola, Democratic Republic of the Congo, France
- Rodrygo (rodrygo-2001, Q42728914): Brazil, Spain
- Vinícius Júnior (vinicius-junior-2000, Q28973866): Brazil, Spain
- Serhii Rebrov (serhii-rebrov-1974, Q296992): Soviet Union, Ukraine
- Pierre-Emile Højbjerg (pierre-emile-hojbjerg-1995, Q11059683): France, Kingdom of Denmark
- Tanguy Ndombele (tanguy-ndombele-1996, Q27671184): Democratic Republic of the Congo, France
- Shota Arveladze (shota-arveladze-1973, Q314365): Georgia, Soviet Union
- Madjid Bougherra (madjid-bougherra-1982, Q350377): Algeria, France
- Maurice Edu (maurice-edu-1986, Q322360): Nigeria, United States
- Bobo Baldé (bobo-balde-1975, Q529376): France, Guinea
- Rivaldo (rivaldo-1972, Q483577): Brazil, Spain
- Thiago Motta (thiago-motta-1982, Q191885): Brazil, Italy
- Deco (deco-fc-barcelona-1865, Q659634): Brazil, Portugal
- Ronaldinho (ronaldinho-fc-barcelona-1865, Q39444): Brazil, Spain
- Bojan Krkić (bojan-krkic-1990, Q179172): Serbia, Spain
- Maxwell (maxwell-1981, Q215040): Brazil, Kingdom of the Netherlands
- Thiago Alcântara (thiago-alcantara-1991, Q17493): Brazil, Spain
- Jonathan dos Santos (jonathan-dos-santos-1990, Q17492): Mexico, Spain
- Radamel Falcao (radamel-falcao-1986, Q138172): Colombia, Venezuela
- Cristian Rodríguez (cristian-rodriguez-1985, Q314376): Italy, Uruguay
- Leroy Sané (leroy-sane-1996, Q16499882): Germany, Senegal
- Ederson (ederson-1993, Q17074511): Brazil, Portugal
- Aymeric Laporte (aymeric-laporte-1994, Q3855340): France, Spain
- Arijanet Muric (arijanet-muric-1998, Q55956044): Kosovo, Montenegro, Switzerland
- Emre Can (emre-can-1994, Q27694): Germany, Turkey
- N'Golo Kanté (n-golo-kante-1991, Q16665941): France, Mali
- Christian Pulisic (christian-pulisic-1998, Q22279773): Croatia, United States
- Emerson Palmieri (emerson-palmieri-1994, Q5370912): Brazil, Italy
- Jorginho (jorginho-1991, Q3810078): Brazil, Italy
- Édouard Mendy (edouard-mendy-1992, Q27736107): France, Senegal
- Christopher Wreh (christopher-wreh-1975, Q583258): France, Liberia
- Justin Hoyte (justin-hoyte-1984, Q319164): Trinidad and Tobago, United Kingdom
- Samir Nasri (samir-nasri-1987, Q1920): Algeria, France
- Alex Song (alex-song-1987, Q189012): Cameroon, France
- Marouane Chamakh (marouane-chamakh-1984, Q42010): France, Morocco
- Pierre-Emerick Aubameyang (pierre-emerick-aubameyang-1989, Q44977): France, Gabon, Spain
- Aaron Wan-Bissaka (aaron-wan-bissaka-1997, Q50137347): Democratic Republic of the Congo, United Kingdom
- Claudio Pizarro (claudio-pizarro-1865, Q109397): Germany, Italy, Peru
- Giovane Élber (giovane-elber-1865, Q44815): Brazil, Germany
- Pablo Thiam (pablo-thiam-1865, Q704880): Germany, Guinea
- Miroslav Klose (miroslav-klose-1978, Q80471): Germany, Poland
- Martín Demichelis (martin-demichelis-1980, Q150947): Argentina, Italy
- Serge Gnabry (serge-gnabry-1995, Q59490): Germany, Ivory Coast
- Alphonso Davies (alphonso-davies-2000, Q23540953): Canada, Liberia
- Axel Tuanzebe (axel-tuanzebe-1997, Q27019988): Democratic Republic of the Congo, United Kingdom
- Frédéric Kanouté (frederic-kanoute-1977, Q218394): France, Mali
- Javier Saviola (javier-saviola-1981, Q186071): Argentina, Spain
- Renato (renato-1865, Q29097): Brazil, Italy
- Ivan Rakitić (ivan-rakitic-1988, Q115453): Croatia, Switzerland
- Adil Rami (adil-rami-1985, Q1909): France, Morocco
- Sávio (savio-1865, Q372451): Brazil, France
- Tony Warner (tony-warner-1974, Q1085237): Trinidad and Tobago, United Kingdom
- Patrik Berger (patrik-berger-1973, Q155924): Czech Republic, Czechoslovakia
- Djimi Traoré (djimi-traore-1980, Q250978): France, Mali
- Milan Baroš (milan-baros-1981, Q180581): Czech Republic, Czechoslovakia
- Victor Moses (victor-moses-1990, Q295637): Nigeria, United Kingdom

## Unmapped single citizenship (not changed)

## Ambiguous names (not changed)

## Unresolved (label not found with the club in the batch)
Cesar Sanchez (cesar-sanchez-1865), Sergio Ramos (sergio-ramos-1986), Xavi (xavi-1980), Oleguer (oleguer-1865), Bojan (bojan-1990), Pedro (pedro-1987), Sandro (sandro-1995), Sadio Mané (sadio-mane-1992), Luis Díaz (luis-diaz-1997), Jesper Gronkjaer (jesper-gronkjaer-1977), Park Ji-sung (park-ji-sung-1865), Harry Maguire (harry-maguire-1993), Adriano (adriano-1865), Kepa (kepa-1865), Munir (munir-1995), Gregory Vignal (gregory-vignal-1981), Igor Biscan (igor-biscan-1978), Sami Hyypia (sami-hyypia-1973), Stephane Henchoz (stephane-henchoz-1974), Vladimir Smicer (vladimir-smicer-1973)

## Next
1. R-313b: the men not reached (the clubs after the first ones in the order printed by the script; Boca, Hibernian, Manchester City remainder, Celtic remainder, Porto, Marseille, Ajax...), same method.
2. Re-try the unresolved with the Wikipedia article titles.
3. England-staged men whose only Wikidata citizenship is the United Kingdom: Scottish, Welsh and Northern Irish men need the national team (P1532) or the birth place, not P27.

## Fold (R-313, 2026-12-03)
- `incoming/R-313/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 236 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
