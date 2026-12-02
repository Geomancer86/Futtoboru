# R-87: Spain 3 (Copa del Rey 1915-1920, 1920 Olympic silver squad, regional champions 1914-15 to 1919-20, births)

Validated: `python tools/data/staging.py validate --incoming R-87` -> 0 errors.
Counts: people 78 new (23 with births, rest 1865 placeholders or year-only), events 43 new (7 Copa events: 6 finals + the 1917 replay, 6 Olympic, 6 Catalonia, 6 Centro, 6 Norte, 6 Sur/Andalusia, 6 Galicia), squads in `seasons/1915` ... `1920` (12 club squads; 1920 also carries the Olympic squad men per club), `proposed/staging_corrections.json` 48 (17 births + confidence flips, 13 first names), `proposed/dedupe.json` 1 (certain).

## Sources (normal fetch only; no bot check or refusal met)
es.wikipedia "Copa del Rey de Fútbol 1915-1920" (XI tables; the page does not label blocks by team, matched by scorers; link targets read to find which men have articles: most are red links), es.wikipedia player pages (Zubizarreta, Gómez-Acedo, Bilbao, Laca, Hurtado, Etxebarria, Bru, Massana, de Pomés, Armet, Gibert, Suárez de Begoña, Peña, Torralba, Sancho, Blanco, Landazabal, Samitier, Aranguren x2, R. Petit, Bernabéu, Vallana, Sesúmaga, Pagaza, Legarreta, Machimbarrena, Eizaguirre, Artola, Arrillaga, Irízar, Amechazurra, Peris, Johnson, Gómez-Acedo Aquilino), es "Racing Club de Irún" (roster full names), ca "Futbol Club Espanya" (jugadors destacats), es "Fútbol en los Juegos Olímpicos de Amberes 1920" and en "Football at the 1920 Summer Olympics" + "Men's team squads" (Spain's 22, clubs, births; no match line-ups on either page), es Campeonato Regional Centro / Norte / Sur / de Galicia, ca/es Campionat de Catalunya.
Not read: athletic-club.eus, RSSSF and eu.wikipedia (URLs not tried: the es pages gave the births that exist; the others are red links or 404 on es).

## Copa XIs
Both XIs of every final (1917 also the replay) are in the staged event notes and in calendar-year club squads. 1915 Athletic 5-0 Español; 1916 Athletic 4-0 Madrid; 1917 Madrid 0-0 Arenas, replay 2-1; 1918 Real Unión 2-0 Madrid; 1919 Arenas 5-2 Barcelona (aet); 1920 Barcelona 2-0 Athletic. Notes:
- 1915 Español's "Sampere" = existing `emilio-sempere-1865` (spelling differs, taken as one man); "Lemmel" = `pablo-lemmel-1865`.
- Erice appears as "José Antonio" (1916) and "Juan Antonio" (1917): one id. José Múgica is in Madrid 1917 and Real Unión 1918 under one id. René Petit played for Madrid 1916-17 and Real Unión 1918 (his es page, birth 8 Oct 1899, infobox alt 8 Aug). `jose-irureta-1865` (Chefo, Madrid 1916) might be the Vasconia Irureta of 1907 (not merged).
- Madrid 1916 Barcelona tie: replay of 13/14 April with Barcelona leaving the pitch.
- `1920` squad of Athletic/Barcelona/etc. adds the Olympic men (clubs as printed on the en squads page); Pagazaurtúa (Racing de Santander) and Vázquez (Racing de Ferrol) are people only (clubs not staged).
- es Wikipedia 1918 prints "AmAntegui" / "Amantégui": one man, id spelled Amantegui.

## Olympic 1920 (news-only events)
Spain: 1-0 Denmark (28 Aug, Arabolaza), 1-3 Belgium (29 Aug, Arrate pen.), then repechage 2-1 Sweden (1 Sep, Belauste, Acedo), 2-0 Italy (2 Sep, Sesúmaga x2), 3-1 Netherlands (5 Sep, Sesúmaga x2, Pichichi) = silver; coach Francisco Bru (= `paco-bru-1865`). Plus the final (Belgium 2-0 Czechoslovakia, walk-off). No earlier Olympic 1920 events were staged by R-73 (it stopped at 1912). Conflicts: es page says Sweden match at Olympic Stadium, en at Stadion Broodstraat; es "Patricio" = Patricio Arabolaza; births Artola 28/29 Nov, Sancho 18 Jul (es) vs 3 Sep (en), Pagaza 1895/1894, Vallana 21/29 Nov. No match line-ups available (only the 22-man squad). The es page's table was truncated after position 13.

## Regional championships 1914-15 to 1919-20 (events dated 31 Dec of the end year, dateCertainty year)
- Catalonia: Español 1915, Barcelona 1916, España 1917, Español 1918, Barcelona 1919, Barcelona 1920 (runners-up from the ca page; tables on es).
- Centro: Racing Club 1915, Madrid 1916-18, Racing Club 1919, Madrid 1920 (no scores on the page).
- Norte: Athletic 1915-16, Arenas 1917 (results annulled except the Arenas/Athletic/Real Unión games), Real Unión 1918, Arenas 1919, Athletic 1920. The Vizcaya page starts 1922, no Guipúzcoa separate champions found.
- Sur (Andalusia): Español F.C. 1915 (unofficial Copa del Centenario) and 1916, Sevilla 1917, Recreativo 1918, Sevilla 1919-20 with the finals' scores. The page calls the club "Español F.C." (Cádiz in the page's club list) while R-84's 1914 event says Sevilla: unresolved.
- Galicia: Fortuna 1915, none in 1916 (Fortuna self-declared, Vigo won a Campeonato de Honor), Vigo 1917, Fortuna 1918 (annulled 1919), Vigo 1919, Vigo 1920.

## First names and births
- Births added to 17 existing ids (staging_corrections, ids keep their 1865 suffix); 13 first names (FC Espanya men from ca, Racing Irún men from es). Ids of the surname-only men stay as they are.
- Still surname-only or nickname-only (no source gave more): Lemmel, Salvo I/II (ca lists Cristòfol and Pantaleó Salvó, order unknown), Passani (Mario or Roberto), Coletas, Berdié, Oller, Estévez, Castejón, Bori, Cortadi, Pinillos, Pola, Roca, Montoto, Espinosa, Guzmán, Heredia, Morales, Rodríguez and others from RESEARCH_R_84, plus the new surname-only men of 1915-20 (Juanico, Janer, López, Usabiaga, Hormaechea, Zubiaga, Muñoz, Cordero, Ibaibarriaga). Basque births not found (red links on es): Belaunde, Garnica, Iza, Veitch, Retegui, Hurtado found, Echebarría found (year 1896), Apón.
- Dedupe (certain): Enric Peris = Enrique Peris (Barcelona, one es page). Probable but not merged: manuel-arocena-1865 (Ciclista 1909) with arocena-racing-1865 (Racing 1913, full name Manuel Anastasio Bernardo); Domingo vs Monacho Careaga.

## Next
1. Copa del Rey 1921-1928 finals + semi-final XIs (es Wikipedia pages work) and the 1924 and 1928 Olympic squads.
2. Catalan and Centro championship line-ups 1915-20 (ca "Campionat de Catalunya 1915-16" pages, es "Anexo" lists), and Barcelona/Español season squads for surname-only men.
3. Basque births via a source other than red es pages (eu.wikipedia, athletic-club.eus, RSSSF) for Cabieces, Mestraitua, Eguiluz, Pacho Belauste, Sena, Ibaibarriaga, Zubiaga.

## Fold (R-87, 2026-12-02)
- `incoming/R-87/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 43 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/dedupe.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 48 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1915/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
