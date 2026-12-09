# R-352: European club gap fill 8 (after R-348) - Bulgaria, Cyprus, Finland, France, Germany, Netherlands, Portugal, Romania, Serbia, Spain, Andorra, Switzerland, Ukraine, Kazakhstan (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages read through the fetch tool's small summariser, so every figure is a page summary; nothing was filled from memory. Long pages were read to the first 100,000 characters (the record note says so). A 404 = no record. No new matches or people. Country = where the club is based. Scratch scripts in `.scratch/` (not committed). Records follow R-348's shape; grounds have no coordinates (not read).

## (1) Clubs written (55 clubs, 54 grounds, en + es histories; `python tools/data/staging.py validate --incoming R-352`)
- From the remaining list: Bulgaria 4 (Sliven, Vidima-Rakovski, Akademik Sofia, Svetkavitsa), Cyprus 2 (AEZ Zakakiou, Omonia 29M), Finland 3 (Gnistan, Jaro, KTP), France 3 (Amiens, Clermont, Gazélec Ajaccio), Germany 4 (Darmstadt, Ingolstadt, Paderborn, Greuther Fürth), Netherlands 2 (Cambuur, Emmen), Portugal 5 (Paços de Ferreira, Portimonense, Feirense, Penafiel, União da Madeira), Romania 4 (Gloria Buzău, Săgeata Năvodari, Turnu Severin, Victoria Brănești = CS Brănești; no Astra id, see below), Serbia 4 (Dinamo Vranje, Tekstilac Odžaci, Zlatibor Čajetina, Mladost GAT; Javor-Matis = staged `fk-javor-ivanjica`), Spain 2 (Cádiz, Huesca), Switzerland 1 (Biel-Bienne), Ukraine 3 (Kudrivka, Epitsentr, Stal Kamianske), Kazakhstan 3 (Yelimay, Zhenis, Ulytau).
- From the R-350 second-division tables (clubs with no id; overlaps R-353's list, fold will drop identical ids): France 6 (Le Mans, Rodez, Annecy, Pau, Dunkerque, Boulogne), Spain 6 (Burgos, Córdoba, Ceuta, Albacete, Andorra = `andorra`, Mirandés), Germany 1 (Elversberg), Netherlands 2 (Dordrecht, FC Eindhoven).
- Not written because already staged under another spelling: Metalurh Zaporizhya = `fc-metalurh-zaporizhzhia`, Laval = `stade-lavallois`, Dnipro Dnipropetrovsk = `fc-dnipro`, Illichivets Mariupol = `fc-mariupol`, Dainava = `fk-dainava-alytus`, Džiugas = `fk-dziugas-telsiai`, Šiauliai = `fa-siauliai`, Karmiotissa = `karmiotissa-fc`, Ashdod = `fc-ashdod`, Javor-Matis = `fk-javor-ivanjica`, Stal Dniprodzerzhynsk = Stal Kamianske (one id, `fc-stal-kamianske`).

## (2) `proposed/staging_corrections.json`: 1 nameHistory row (`applied: false`)
- `astra-giurgiu`: the Astra Giurgiu page prints the whole lineage with years (Astra Română Câmpina 1934, Astra Română Ploiești 1937, Colombia Ploiești 1938, back 1945, Rafinorul Ploiești 1959, CS Astra Ploiești 1990, AS Danubiana Ploiești 1996, SC FC Astra Ploiești 1998, CSM Ploiești 2005, FC Ploiești 2007, FC Astra Ploiești 2009, FC Astra Giurgiu 2012): "Astra Ploiești" of the tables is this club, so no new id. `old` is null; the staged record had no nameHistory.
- Javor-Matis: the page gives it as a sponsorship name with no years, so no nameHistory row.

## Unsure and doubts
- Pages describe 2025-26 and 2026 events (Le Mans promoted to Ligue 1 on 10 May 2026, Elversberg promoted to the Bundesliga, Akademik Sofia restored August 2026, Cádiz/Huesca/Mirandés relegations): as printed, not checked against a second source.
- Conflicting figures kept as printed in notes: Sliven capacity (10,000 v 15,000), Vidima-Rakovski founding (1922 v 1997), Gazélec founding (1910 v 1960), Clermont (1984 v 1990 merger), Cádiz capacity (20,724 v 25,033), Huesca (1960 v 1910), Svetkavitsa refounding (2013 v 2014), Săgeata (2013-14 v 2015), Pau and Boulogne capacities, Cambuur ground opening not printed, Amiens current league (Ligue 3 v Ligue 2), Zhenis ground (K. Munaitpasov 12,350 v Astana Arena 23,000), Burgos founding (1985, first match 1994).
- FC Andorra: country `andorra` (where it is based) although it plays in the Spanish league system.
- KTP: the page prints Ykkösliiga champions 2026 and no former names; as printed.
- Eindhoven: the honours list says Eredivisie winner 1954 while the text calls them the last champions before professionalism; kept as the text.

## Dead or not written (no record)
- Voința Sibiu (ro `FC_Voința_Sibiu`, `FCM_Voința_Sibiu`, `CSM_Voința_Sibiu` all 404), Eschen/Mauren (`FC_Eschen/Mauren`, `FC_Eschen-Mauren` 404), Gloria Buzău disambiguation page (the club page `FC_Gloria_Buzău` was used), Juventus București (disambiguation page between Petrolul Ploiești's old name and the 1992 club; the 1998-era club page title not found), Târgu Mureș (ASA, disambiguation per R-348), Corona Brașov (contained in `fc-brasov-1936` hint, not checked), KTP first title `KTP_(football_club)` 404 (found as Kotkan Työväen Palloilijat).
- Czech list string was only "MFK" (junk); Troyes (`as-troyes-savinienne`) and Grenoble (`grenoble-foot-38`) are probably staged already under their old names, not checked further.

## After this lane
`python tools/data/remaining_clubs.py` reports TOTAL 108 strings left (144 before; incoming/R-352 counted), of which about 30 are junk, short forms or ids staged under another spelling.

## Next
1. R-352b: the rest of the R-350 second-division names in France (Troyes, Grenoble alias check), Portugal (Académico de Viseu, União de Leiria, Leixões, Felgueiras, Lusitânia Lourosa, Oliveirense), Netherlands (TOP Oss, Helmond, MVV, Den Bosch), Czech/Poland/Hungary/Israel/Cyprus lists (R-353 has the alias check).
2. Coordinates and openings for the new grounds.

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`).

## Fold (R-352, 2026-12-03)
- `incoming/R-352/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 54 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 55 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
