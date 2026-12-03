# R-338: European club gap fill 4 (after R-336) - script-rebuilt remaining list, first club records of the Cyprus/Bulgaria/Romania/Serbia/Slovakia/Czech/Belarus/Kazakhstan/Finland/Ukraine tables (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages read through the fetch tool's small summariser (first 100,000 characters of long pages; the record note says so), so every figure is a page summary; nothing was filled from memory. A 404 = no record. No new matches or people. Country = where the club is based. Scratch scripts in `.scratch/` (not committed).

## (1) Remaining list rebuilt by script
Script: every club string printed in the staged `era/events.json` rows dated 2010-07-01 to 2026-07-31 whose scope is a European country or whose id names a UEFA club competition (table rows "N Club [P] W-D-L GF-GA Pts" and the "A n-n B" pairs of cup-final events; national-team events dropped; rank/flag/footnote junk stripped), matched accent-insensitively (ASCII folding of o-slash, l-stroke, d-stroke, sharp s and so on) against staged + core + this batch's `clubs.json` by id, name, fullName, aliases, nameHistory (no club has aliases or early-name fields). 1,507 distinct strings; 552 without an exact match; 71 more matched loosely (club-type prefix dropped, listed by the script, all map to existing ids). Before writing, every new id and name was checked again against the current top-level `clubs.json` and core (one club = one id): `afc-astra-giurgiu` was dropped (already `astra-giurgiu`), `sk-dynamo-ceske-budejovice` was dropped (already staged; "České Budějovice" is a short name of it).
Of the 552, 177 are short forms or old/variant names of an existing id (token containment, checked by eye: e.g. Marila Příbram and Příbram = `fk-pribram` (new), Sloboda Point Sevojno = `gfk-sloboda-uzice`, Mozyr-ZLiN, Astra Ploiești = `astra-giurgiu`, Wacker, Pasching = `fc-juniors-oo`, Omonia = `omonia-nicosia`, the Bulgarian "[a]" footnote variants); a handful of those map wrongly by containment alone (e.g. "Union SG" -> `burnley-union-star`, "Young", "Red", "Manchester", "Metalac" -> `fk-smederevo`, "Jedinstvo", "Turan") and are left in the open list by hand below. The strings of this batch's 110 clubs are now matched.

## Name decisions of this batch (no second id)
- Marila Příbram, 1. FK Příbram, Viagem Příbram, Příbram: one club, `fk-pribram` (page: 1996 merger of Dukla Prague and FC Příbram; names with years on the record).
- Sloboda Užice and Sloboda Point Sevojno (2010-11): `gfk-sloboda-uzice`. Etar Veliko Tarnovo: the page's club is the 2013 foundation; the 2010-13 table rows of "Etar" may be Etar 1924 (dissolved after 2012-13), no link printed, unsure pair left open.
- Hebar Pazardzhik (2012 ceased, 2015 refounded Hebar 1918): one id. Alki Larnaca (dissolved 2014, refounded 2024 as Alki 1948): one id as the page presents one club. FC U Craiova 1948 vs `universitatea-craiova`: two ids (page: separate clubs; courts gave the 1948-91 record to CS Universitatea). Polissya Zhytomyr (2016 club, older Polissya line defunct after 2004-05): the page's own club; the older line is not staged. Cefn/Druids etc. unchanged from R-329.
- No `proposed/staging_corrections.json` row: no page shown a later name of a staged club beyond the existing ids above.

## (2) Counts
`python tools/data/staging.py validate --incoming R-338`: 0 errors.
- `clubs.json` 110 new, `grounds.json` 99 new (capacities as printed, both figures where the page prints two; openings only where printed; no coordinates), `text/en/history.json` and `text/es/history.json` 110 each (hook + two sentences). `nameHistory` only where the page prints names with years (no end year invented).
- By country: cyprus 16, serbia 15, bulgaria 14, romania 13, belarus 13, ukraine 11, kazakhstan 9, slovakia 8, finland 7, czech-republic 4.
- Order followed: most seasons in the tables first (Cyprus 20-26 table appearances, Bulgaria, Romania, Serbia, Slovakia, Czech), then Belarus, Kazakhstan, Finland, Ukraine.

## Unsure and doubts
- Conflicting figures kept as printed in notes: Enosis Neon Paralimni (infobox 1936 v text 1944), Haskovo (infobox 2009 v history 1947; founded left empty), Ordabasy (1949 v 2000), Polissya Zhytomyr and FC U Craiova 1948 (several founding dates), BATE Borisov (lead v list for cups), many capacities (infobox v text).
- The pages describe 2025-26 and 2026 events (relegations, a withdrawal on 25 July 2026 by Inđija, a 12 September 2026 first match at Heinäpää): as printed, not checked against a second source.
- IMT: the page names the Lagator Stadium in Loznica as ground while the club is in New Belgrade; kept as printed.
- Etar vs Etar 1924, Hoverla/Zakarpattia lineage, Rukh Lviv (2003 club, no link to earlier Lviv sides): no id reuse decided.

## Gaps (404 or not written)
- 404: `FC_Concordia_Chiajna`, `ACS_Concordia_Chiajna`, `ASA_Târgu_Mureș_(2010)`, `FK_Podbrezová` (read under `FK_Železiarne_Podbrezová`), so Concordia Chiajna and ASA Târgu Mureș are still open.
- Not read for time: all clubs of Israel, the Baltics, Bosnia, Montenegro, Moldova, North Macedonia, Malta, Luxembourg, San Marino, Albania, Armenia, Azerbaijan, Georgia, Iceland, Slovenia, and the rest of the lists below (the retry of Dender EH, Zira, Dinamo City, Kazincbarcika, La Fiorita and Tre Fiori was not reached).
- Gibraltar and the Faroe Islands have no game country slug (Lincoln Red Imps and others not staged).

## Remaining (not staged): 375 strings after dropping the 177 probable variants (count includes some script junk such as "matches", "St", "F.C", "MFK", "The", "Printed as LASK")
Grouped by the country of the event (script output; "?" = only seen in UEFA events); the number in brackets is the number of table/final appearances.

? 3: Drita(1); Hamrun Spartans(1); Lincoln Red Imps(1)
?,armenia 1: Noah(2)
?,england,scotland 1: Manchester City(25)
?,germany,scotland 1: Bayern Munich(11)
?,hungary 1: Ferencváros(17)
?,iceland 1: Breiðablik(3)
?,italy 1: Inter Milan(2)
?,netherlands 1: Go Ahead Eagles(5)
?,north-macedonia 1: Shkëndija(3)
?,poland 1: Legia Warsaw(27)
?,portugal 1: Sporting CP(10)
?,romania 1: FCSB(21)
?,spain 1: Atlético Madrid(11)
albania 6: Dinamo City(3); Elbasani(2); Bylis(1); Flamurtari(1); Teuta(1); Vora(1)
armenia 7: Alashkert(1); BKMA(1); Gandzasar Kapan(1); Pyunik(1); Shirak(1); Urartu(1); Van(1)
austria 8: Admira Wacker Mödling(14); Wiener Neustadt(5); Grödig(3); Wolfsberg(3); Kapfenberger SV(2); Admira Wacker Modling(1); Printed as LASK(1); TSV(1)
austria,switzerland 1: St(2)
azerbaijan 9: Zira(2); Araz-Naxçıvan(1); Gabala(1); Imishli(1); Kapaz(1); Karvan(1); Shamakhi(1); Sumgayit(1); Turan Tovuz(1)
belgium 5: Waasland-Beveren(7); Eupen(6); Dender EH(2); Mouscron-Péruwelz(2); Seraing(1)
bosnia-and-herzegovina 5: Posušje(1); Radnik Bijeljina(1); Rudar Prijedor(1); Sloga Doboj(1); Široki Brijeg(1)
bulgaria 5: Vidima-Rakovski(2); matches(2); Akademik Sofia(1); Sliven(1); Svetkavitsa(1)
croatia 4: Rudeš(3); Karlovac(2); Lučko(1); Vukovar 1991(1)
cyprus 3: AEZ Zakakiou(3); Karmiotissa Pano Polemidion(2); Omonia 29M(2)
czech-republic 1: MFK(1)
denmark 7: OB(18); Hobro(8); Helsingør(2); Hvidovre(2); Vendsyssel(2); F.C(1); HB Køge(1)
england 7: Manchester United(18); Birmingham City(16); Gillingham(16); Leicester City(16); Swansea City(16); Leyton Orient(14); Hartlepool United(9)
estonia 8: FCI Levadia(1); Harju(1); Kuressaare(1); Narva Trans(1); Nõmme Kalju(1); Paide Linnameeskond(1); Tammeka(1); Vaprus(1)
finland 3: Gnistan(1); Jaro(1); KTP(1)
france 3: Amiens(3); Clermont(1); Gazélec Ajaccio(1)
georgia 7: Dila Gori(1); Dinamo Batumi(1); Gagra(1); Gareji(1); Kolkheti-1913(1); Samgurali Tskaltubo(1); Telavi(1)
germany 4: Darmstadt(2); FC Ingolstadt(2); SC Paderborn(2); Greuther Fürth(1)
greece 11: PAS Giannina(9); Lamia(7); Platanias(4); Kerkyra(3); Veria(3); AEL Kalloni(2); Kifisia(2); Panserraikos(2); Panthrakikos(2); Ergotelis(1); Niki Volos(1)
hungary 13: Győr(8); Pápa(5); Pécs(4); Siófok(3); Budafok(2); Gyirmót(2); ZTE(2); Balmazújváros(1); Békéscsaba(1); Dunaújváros(1); Eger(1); Kazincbarcika(1); Szolnok(1)
hungary,scotland 1: Ferencvaros(3)
iceland 8: Afturelding(2); FH(2); KA(2); KR(2); Stjarnan(2); Vestri(2); ÍA(2); ÍBV(2)
ireland 18: Carrick Rangers(11); Bray Wanderers(9); UCD(8); Warrenpoint Town(8); Galway United(7); Finn Harps(6); Waterford(6); Limerick(5); Newry City(4); Donegal Celtic(3); Lisburn Distillery(3); Longford Town(3); Loughgall(2); 4 April Coleraine(1); 5 Oct Shamrock Rovers(1); Kerry(1); Sporting Fingal(1); Wexford Youths(1)
israel 6: Ashdod(2); Bnei Sakhnin(2); Hapoel Jerusalem(2); Ironi Tiberias(2); Maccabi Bnei Reineh(2); Ironi Ashdod(1)
italy 8: Chievo(5); Empoli(5); Benevento(2); Frosinone(2); Brescia(1); Carpi(1); Pescara(1); Salernitana(1)
kazakhstan 3: Elimai(1); Jenis(1); Ulytau(1)
latvia 9: Auda(1); Daugavpils(1); Grobiņa(1); Jelgava(1); Liepāja(1); Metta(1); RFS(1); Super Nova(1); Tukums 2000(1)
liechtenstein 1: Eschen/Mauren(1)
lithuania 8: Banga(1); Dainava(1); Džiugas(1); Hegelmann(1); Panevėžys(1); Riteriai(1); Sūduva(1); Šiauliai(1)
luxembourg 12: F91 Dudelange(1); Hostert(1); Jeunesse Canach(1); Käerjeng(1); Mamer(1); Mondorf-les-Bains(1); Progrès Niederkorn(1); Racing Union(1); Rodange(1); Swift Hesperange(1); UNA Strassen(1); Union Titus Pétange(1)
malta 7: Birkirkara(1); Hibernians(1); Marsaxlokk(1); Mosta(1); Naxxar Lions(1); Tarxien Rainbows(1); Ħamrun Spartans(1)
moldova 6: Sheriff Tiraspol(3); Bălți(2); Dacia Buiucani(2); Milsami Orhei(2); Politehnica UTM(1); Spartanii Sportul(1)
montenegro 7: Mornar(2); Arsenal Tivat(1); Bokelj(1); Jezero(1); Mladost Donja Gorica(1); Petrovac(1); Sutjeska(1)
netherlands 4: VVV-Venlo(4); Cambuur(3); Emmen(2); FC Emmen(1)
netherlands,sweden 1: AFC(2)
north-macedonia 9: Arsimi(1); Bashkimi(1); Brera(1); Makedonija G.P(1); Pelister(1); Rabotnički(1); Shkupi(1); Struga(1); Tikvesh(1)
norway 9: Kristiansund(7); HamKam(3); Hønefoss(3); Odd Grenland(3); Sandnes Ulf(3); Ranheim(2); Bodoe/Glimt(1); Jerv(1); KFUM(1)
poland 7: Podbeskidzie Bielsko-Biała(8); Miedź Legnica(3); Polonia Warsaw(3); Puszcza Niepołomice(2); Sandecja Nowy Sącz(2); Zagłębie Sosnowiec(2); Polonia Bytom(1)
portugal 7: Paços de Ferreira(7); Portimonense(5); Chaves(3); Feirense(3); Penafiel(1); União da Madeira(1); Vizela(1)
romania 10: Concordia Chiajna(12); Târgu Mureș(7); Astra Ploiești(2); Gloria Buzău(2); Juventus București(2); Corona Brașov(1); Săgeata Năvodari(1); Turnu Severin(1); Victoria Brănești(1); Voința Sibiu(1)
russia 13: Ufa(8); Orenburg(4); Sochi(4); Terek Grozny(3); Baltika Kaliningrad(2); Mordovia Saransk(2); Tambov(2); Akron Tolyatti(1); Dynamo Makhachkala(1); Pari Nizhny Novgorod(1); SKA-Khabarovsk(1); Tom Tomsk(1); Yenisey Krasnoyarsk(1)
san-marino 15: Cailungo(1); Domagnano(1); Faetano(1); Fiorentino(1); Folgore(1); Juvenes/Dogana(1); La Fiorita(1); Libertas(1); Murata(1); Pennarossa(1); San Giovanni(1); San Marino Academy U22(1); Tre Fiori(1); Tre Penne(1); Virtus(1)
scotland 7: Stirling Albion(2); Airdrie United(1); Annan Athletic(1); Berwick Rangers(1); Cove Rangers(1); Elgin City(1); Peterhead(1)
serbia 6: Javor-Matis(8); Spartak Zlatibor Voda(3); Dinamo Vranje(2); Mladost GAT(2); Tekstilac Odžaci(2); Zlatibor(1)
slovakia 1: Dubnica(1)
slovenia 3: Bravo(1); Primorje(1); Radomlje(1)
spain 3: Real(4); Cádiz(2); Huesca(2)
sweden 13: IK Sirius(8); IF Brommapojkarna(6); Östersunds FK(6); Falkenbergs FF(5); Åtvidabergs FF(5); Varbergs BoIS(4); IFK Värnamo(3); Syrianska FC(3); Jönköpings Södra IF(2); Dalkurd FF(1); IFK Goeteborg(1); Ostersunds FK(1); Västerås SK(1)
switzerland 2: FC Biel-Bienne(1); FC St(1)
turkey 14: Yeni Malatyaspor(5); Akhisar Belediyespor(3); Gaziantepspor(3); Kardemir Karabükspor(3); Osmanlıspor(3); BB Erzurumspor(2); Hatayspor(2); Adana Demirspor(1); Adanaspor(1); Altay(1); Balıkesirspor(1); Giresunspor(1); Mersin İdman Yurdu(1); Mersin İdmanyurdu(1)
ukraine 7: Dnipro Dnipropetrovsk(2); Metalurh Zaporizhya(2); Stal Kamianske(2); Epitsentr Kamianets-Podilskyi(1); Illichivets Mariupol(1); Kudrivka(1); Stal Dniprodzerzhynsk(1)
wales 18: Cardiff Metropolitan University(11); Carmarthen Town(10); Caernarfon Town(9); Bangor City(8); Barry Town United(8); Haverfordwest County(8); Port Talbot Town(6); Flint Town United(5); Llandudno(4); Afan Lido(3); Briton Ferry Llansawel(2); Colwyn Bay(2); Llanelli Town(2); Neath(2); Pontypridd United(2); 6 Flint Town United(1); Cambrian United(1); Flint(1)

## Next
1. R-338b: the Israel, Baltic, Bosnia, Montenegro, Moldova, North Macedonia, Malta, Luxembourg and San Marino tables above (the 404 titles first with the right titles), then Greece, Hungary, Turkey, Poland, Sweden, Norway, Iceland, Wales, Ireland.
2. Coordinates and openings for the 99 new grounds.
3. Re-run `.scratch/remaining.py` logic after the next fold (script is not committed; the method is the paragraph above).

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`).

## Fold (R-338, 2026-12-03)
- `incoming/R-338/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 99 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
