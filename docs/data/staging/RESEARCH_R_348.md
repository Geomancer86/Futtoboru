# R-348: European club gap fill 7 (after R-345) - Sweden, Wales, Ireland, Belgium, Croatia, Denmark, Italy, Russia, Scotland, and the dead-title retries (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages (and the local-language pages named below for the retries) read through the fetch tool's small summariser, so every figure is a page summary; nothing was filled from memory. Long pages were read to the first 100,000 characters (the record note says so). A 404 = no record. No new matches or people. Country = where the club is based. Scratch scripts in `.scratch/` (not committed). Records follow R-345's shape.

## (1) Clubs written (see `python tools/data/staging.py validate --incoming R-348`)
- Sweden 11 (IK Sirius, IF Brommapojkarna, Östersunds FK, Falkenbergs FF, Åtvidabergs FF, Varbergs BoIS, IFK Värnamo, Syrianska FC, Jönköpings Södra IF, Dalkurd FF, Västerås SK); "IFK Goeteborg" and "Ostersunds FK" are spelling variants (`ifk-goteborg` staged; Östersunds written once).
- Wales 13 (Cardiff Met, Carmarthen Town, Caernarfon Town, Haverfordwest County, Port Talbot Town, Flint Town United, Llandudno, Afan Lido, Briton Ferry Llansawel, Colwyn Bay, Neath, Pontypridd United, Cambrian United).
- Ireland 14 (Carrick Rangers, Bray Wanderers, UCD, Warrenpoint Town, Galway United, Finn Harps, Waterford, Limerick, Newry City, Donegal Celtic, Longford Town, Loughgall, Sporting Fingal, Wexford).
- Belgium 3 (Waasland-Beveren, Eupen, Seraing), Croatia 4 (Rudeš, Karlovac 1919, Lučko, Vukovar 1991), Denmark 5 (Hobro, Helsingør, Hvidovre, Vendsyssel, HB Køge), Italy 7 (Chievo, Empoli, Benevento, Brescia, Carpi, Pescara, Salernitana), Russia 9 (Ufa, Orenburg, Sochi, Baltika Kaliningrad, Mordovia Saransk, Tambov, SKA-Khabarovsk, Tom Tomsk, Yenisey Krasnoyarsk), Scotland 6 and England 1 (Stirling Albion, Airdrie United, Annan Athletic, Berwick Rangers, Cove Rangers, Elgin City, Peterhead; Berwick Rangers is `england` as the town is in England).
- Retries on the local edition (found): Tikveš (mk.wikipedia), Racing Union (lb), Tre Penne (it), Concordia Chiajna (ro), Imishli (az). Dead again (dropped): Dinamo City (sq `KF_Dinamo_City`), Daugavpils (lv `Daugavpils_(futbola_klubs)`), Harju (et `JK_Harju_Laagri`), Brera (mk `ФК_Брера_Струмица`), Hostert (lb `FC_Hostert`), Käerjeng (lb `FC_Käerjéng_97`), Mondorf-les-Bains (lb `FC_Mondorf-les-Bains`), Cailungo (it `S.S._Cailungo`), Faetano (it `S.S._Faetano`), Fiorentino (it `S.S._Fiorentino`); ASA Târgu Mureș (ro) is only a disambiguation page, no club record.
- Grounds reused from staging (the generator skipped them): Fisht Olympic Stadium (Sochi), Kaliningrad Stadium (Baltika), Mordovia Arena (Mordovia, Tambov), Stadio Fonte dell'Ovo (Tre Penne).

## (2) `proposed/staging_corrections.json`: 5 nameHistory rows (`applied: false`)
- `bangor` = Bangor City (page: 1876 as Bangor FC, Welsh Cup 1888-89; dissolved 5 January 2025; rename year not printed).
- `barry` = Barry AFC (1912), Barry Town United (2013) (the page lists the Welsh-section title 1920-21 of the staged record).
- `llanelli` = Llanelli AFC, Llanelli Town (2013, phoenix treated by the FAW as the same club).
- `distillery` = Lisburn Distillery from 1999 (already had the Distillery 1880-1999 row).
- `newry-town` = Newry City (year not printed). The 2013 Newry City AFC is a phoenix with no legal link, so a separate id (`newry-city-afc`).
- Checked by eye: `fcv-dender-eh` is the Dender EH of the tables (Verbroedering Dender Eendracht Hekelgem, Denderleeuw, founded 1935, merged 2004-05, first top flight 2007-08); no record. Mouscron-Péruwelz = `royal-excel-mouscron`, Terek Grozny = `fc-akhmat-grozny`, Pari Nizhny Novgorod = `fc-nizhny-novgorod`, OB = `odense-boldklub`, Llanelli Town = `llanelli`, Pontypridd United is a different club from staged `pontypridd` (page prints a 1992 founding and no link), Waasland-Beveren is a different club from `ksk-beveren` (page says so).

## Unsure and doubts
- Pages describe 2025-26 and 2026 events (titles, relegations, a Brescia dissolution on 28 July 2026, Sirius champions 2026): as printed, not checked against a second source.
- Conflicting figures kept as printed in notes: Syrianska capacity (6,100 v 6,700), Finn Harps (4,458 v about 6,000), Afan Lido seats (701 v 601), Seraing founding (1922 v early 20th century), Carrick Rangers Irish Cup (1976 v 1975-76), Bray (1922 v 1942), Imishli cup final (2006/07 v 2008), Peterhead attendance (4,855 v 4,885), Carpi foundings (1909/2000/2021/2022), Berwick Rangers founding (1881 v 1884), Sochi founding (6 June v 4 July 2018), Hobro title photo caption (2017-18 v 2016-17).
- Kerry (Ireland): the `Kerry_F.C.` title is a disambiguation page (Tralee 2022 and a Powys club of 1876), so no record; one title tried.
- Short forms and variants not written: "Flint" and "6 Flint Town United" (= Flint Town United), "4 April Coleraine" and "5 Oct Shamrock Rovers" (junk strings), "Ostersunds FK", "IFK Goeteborg", "Admira Wacker Modling".

## Next
1. R-348b: the other open strings of `python tools/data/remaining_clubs.py` (Bulgaria, Cyprus, Czech, Finland, France, Germany, Netherlands, Portugal, Romania, Serbia, Spain, Switzerland, Ukraine, Kazakhstan, Liechtenstein, Lithuania, Israel).
2. Coordinates and openings for the new grounds.

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`); mk, lb, it, ro, az wikipedia pages for the five retries.

## Fold (R-348, 2026-12-03)
- `incoming/R-348/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 73 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 78 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
