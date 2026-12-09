# R-398: club-gap scan 1960-2009, part 3 (lane, 2026-12-03)

Sonnet. Fetch tool only; no bot check or refusal met. en/es/pt Wikipedia pages read through the fetch tool's small summariser (first 100,000 characters of long pages), so every figure is a page summary. Page titles were taken from links on the events' source pages (league, cup, Libertadores and Fairs Cup season pages), never guessed. No new matches or people.

## Decisions (task 1), from link targets
- Rio Branco-ES = new record `rio-branco-atletico-clube`: on the 1987 Brasileiro page both "Rio Branco" and "Rio Branco-ES" link to `Rio_Branco_Atlético_Clube` (Vitória/Cariacica, founded 1913). The Americana club stays `rio-branco-esporte-clube-americana`. The 1984 and 1987 Série A participations are not printed on the club page (it says 13 editions, unlisted).
- Mount Wellington = staged `mount-wellington-afc` (no new record). On the Chatham Cup page every winner row (1973-1990 "Mount Wellington", 2001 and 2003 "University-Mount Wellington") links to `Uni-Mount_Bohemian_Celtic`; `University-Mount_Wellington` redirects to the page `Uni-Mount Bohemian AFC`. One club. No nameHistory years printed.
- Waitakere City = new record `waitakere-city-fc`: the two targets `Waitakere_City_FC` and `Waitakere_City_F.C.` are one page (the second redirects). `waitakere-united` is a different club.
- Feriköy = new record `ferikoy-sk`: `Feriköy_SK` redirects to `Feriköy_S.K.` (one page).
- Čelik (serbia events, 1974-80 Yugoslav First League) = staged `nk-celik-zenica` (page link `NK_Čelik_Zenica`, location Zenica, SR Bosnia and Herzegovina); alias only.

## Hand aliases (no new record)
Čelik = `nk-celik-zenica`; Mt Wellington = `mount-wellington-afc`; Jena / SC Motor Jena = `carl-zeiss-jena` (nameHistory proposed); Toronto Blizzard = `toronto-metros-croatia` (page `Toronto_Blizzard_(1971–1984)`; nameHistory proposed; the 1986-93 Toronto Blizzard is another club); Kuusysi Lahti = `fc-kuusysi`; Salgótarján = staged `salgotarjani-btc` and Chievo = `ac-chievoverona`, Chornomorets = `fc-chornomorets-odesa` (existing ids by name; not re-read); PSG (not checked: no id found by name, left).

## Records written (23 clubs, 16 grounds, en + es, pt for the 2 Brazilian)
Brazil: Rio Branco Atlético Clube (ES), Mesquita. New Zealand: Waitakere City. Turkey: Feriköy, Türk Telekom GSK (= Türk Telekomspor, PTT). Venezuela: Unión Deportiva Canarias. Finland: Mikkelin Pallo-Kissat (MiPK), KPT Kuopio (Koparit). Mexico: Unión de Curtidores. Argentina: Deportivo Mandiyú. Indonesia: Madura United (= Pelita Jaya, 10 nameHistory entries with years). Bolivia: Iberoamericana. Belgium: RAEC Mons (1910-2015). Haiti: FICA. South Africa: Durban City (1959), Highlands Park (1959; 6 nameHistory entries). Norway: Frigg Oslo. Ireland: Thurles Town. Chile: San Marcos de Arica (= Deportes Arica, per the es page). Egypt: El Qanah, El Sekka El Hadid. USA: San Pedro Yugoslavs. Romania: Chimia Râmnicu Vâlcea.
Reused staged grounds (no record): Estadio Hernando Siles (La Paz), Estadio Carlos Dittborn, Mikkelin Urheilupuisto, Bill McKinlay Park. New grounds carry capacities as printed and `opened` only where the page prints a year.
`proposed/staging_corrections.json` (2, `applied: false`, checked by hand against the pages): nameHistory for `carl-zeiss-jena` (names with years as the page prints them) and `toronto-metros-croatia`.

## Unsure / doubts
- Madura United / Pelita Jaya: the page titled Madura United is reached from the link `Pelita_Jaya`, but its hatnote sends "the Indonesian football club" sense of Pelita Jaya to Bandung Raya. One record under the link target; the Bandung Raya line has no record.
- Deportes Arica = San Marcos de Arica: the es page treats it as one club but calls 2005 a refounding; Norte-Arica 1978 and Club de Deportes Arica kept as nameHistory, the 2005 name is the current name. The staged ground `estadio-carlos-dittborn-arica` (17,786) and `estadio-carlos-dittborn` (9,746) are two ids for one stadium.
- Deportivo Mandiyú: the 1989-90 table links `Textil_Mandiyú`, the scorers table `Deportivo_Mandiyú`; the page says Textil Mandiyú (1998-2016) is another club, so the 1974 and 1988-95 rows are the original club.
- Deportivo Canarias: the 1969 Libertadores pages print "Deportivo Canarias" in match rows and link the teams table to "Unión Deportiva Canarias"; no ground record (two grounds, capacities 15,000 and 30,000 conflict with the staged Olímpico UCV ids).
- Tampico (Mexico, 25 events 1959-): the 1960-61 season page links the teams table to `Tampico_Madero_F.C.` (redirects to Club Jaiba Brava, founded 1982), which cannot be the club of 1960; no record. Needs the page of the 1945-era Tampico club from a league page that links it.
- Iberoamericana: es page marked as needing references; founding year not printed.
- El Qanah: founding year 1946 v 1935 on the page; left out. Suez Canal Stadium (22,000) may be the staged `suez-canal-authority-stadium`; not matched.
- Frigg: the 1963 Norway-Scotland XIs name "Frigg" without a link; the Fairs Cup 1966-67 link `Frigg_Oslo_FK` is the record.

## Names left (ranked list of RESEARCH_R_392.md, no record yet)
Malaya (national team / referee nationality, not a club), United Team of Germany (national team), PSG, Salgótarján (alias unchecked), Jednota Trenčín, IFK Sundsvall, Wiener Sportclub, Pécs, Audaz Octubrino, Diamant Yaoundé, Ballyclare Comrades, Ciclón, Union Luxembourg, Rhayader Town, Araçatuba, Matonense, Chievo, Boston United, Pasching, Granjeros, Cienfuegos, Inter de Luanda, US Douala, Cape Town City, Tampico, Kuusysi Lahti (variant), and every name from rank 82 (América-SP) on.

## Next
1. Ranks 56-120 of the R-392 list with the link titles from their season pages (Toronto Blizzard (NASL) target, Salgótarján, Jednota Trenčín, IFK Sundsvall, Wiener Sportclub, Pécs, Cuban and Brazilian interior clubs).
2. Tampico (1950s-70s club) and Bandung Raya from league pages that link them.
3. Coordinates for the 16 new grounds.

## Fold (R-398, 2026-12-03)
- `incoming/R-398/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 22 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 15 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 22 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 22 new, 0 identical, 1 differing, 0 squads unioned
- `text/pt/history.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `el-sekka-el-hadid-sc` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `el-sekka-el-hadid-stadium-cairo` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `el-sekka-el-hadid-sc` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `el-sekka-el-hadid-sc` differs (the longer text kept, sources unioned)
