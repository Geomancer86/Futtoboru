# R-396: club gap before 1960, part 3 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. English/Spanish/Portuguese/German Wikipedia pages read through the fetch tool's small summariser, so every figure is a page summary. No new matches or people. Page titles were taken from the link tables of the event's source page or a league/competition page of that country and era (each page's link list was asked of the fetch tool), never guessed. Checked before writing: `remaining_clubs.py --check`, staged + core clubs, `proposed/dedupe.json`, and R-394's incoming clubs (no overlap).

## Written (34 clubs, 19 grounds, 4 nameHistory corrections)
Part 1, link-known pages: notts-olympic, attercliffe-fc, schorne-college-fc, great-bridge-unity, norwich-ceyms.
Part 2, link found on a league page: fc-locarno (1949-50 Nationalliga A), salgotarjani-btc (1955 NB I; the 1955 events print Salgótarjáni Bányász, the page prints that name from 1951), lfls-kaunas (A Lyga), vfl-benrath and chemnitzer-psv (1932 German championship), real-fortuna-vigo (es Campeonato Regional de Galicia).
Part 3, ranked list: sv-hindenburg-allenstein, sv-prussia-samland-koenigsberg, beuthener-susv-09, vorwaerts-rasensport-gleiwitz, viktoria-stolp, vfb-fichte-bielefeld (VfB Bielefeld), bfc-alemannia-90, viktoria-forst, sc-wacker-leipzig, club-atletico-liberal-argentino, sociedad-sportiva-argentina, sport-club-brasil-rio, club-deportivo-patria-aragon, real-vigo-sporting-club, ifk-eskilstuna, motala-aif, brigittenauer-ac, de-spartaan, sk-kladno, ca-spora-luxembourg, el-sekka-el-hadid-sc, larvik-turn-if, altinordu-idman-yurdu.

## Name = staged club (nameHistory rows in `proposed/staging_corrections.json`, checked by hand)
- Červená Hviezda Bratislava = `fk-inter-bratislava` (the 1959-60 European Cup page links the label to FK Inter Bratislava; the page prints TJ Červená Hviezda from 1952). Eight rows from the page's name list.
- SV Amateure / Amateure = `fk-austria-wien` (the List of Austrian football champions page links SV Amateure to FK Austria Wien; Wiener Amateur-SV from December 1910, Austria Wien 1926).
- Cantonal Neuchâtel = `neuchatel-xamax` (the 1949-50 Nationalliga page links FC Cantonal Neuchâtel to Neuchâtel Xamax FCS; FC Cantonal founded 1906).
- Meidericher SpV = `msv-duisburg` (the 1931 page's Meidericher SpV link redirects to MSV Duisburg; founded 1902 as Meidericher Spielverein, MSV Duisburg from 1967).
- Dorogi Bányász = `dorogi-fc` (the 1955 NB I page links Dorogi Bányász to the Dorogi FC family; names already in the staged record). Simmering = `simmeringer-sc` (staged; not on the Austrian champions page). GEBA = `gimnasia-y-esgrima-buenos-aires` (the 1912 Primera page links GEBA to Gimnasia y Esgrima de Buenos Aires). Waldhof 07 = `sv-waldhof-mannheim` (1934 page link target SV Waldhof Mannheim). Sülz 07: the page SpVgg Sülz 07 is a redirect to 1. FC Köln (merger 1948 of Kölner BC and Sülz 07), so no separate record; staged `1-fc-koeln`.
- Chemie Leipzig: the 1950-51 Oberliga page links to BSG Chemie Leipzig (1950); relation to staged `fc-sachsen-leipzig` not read, not asserted.

## Dead ends (no record)
- FC Wien: red link on the 1933-34 championship page and plain text on the Austrian champions page.
- Santarém: in the Portuguese events it is the referee's association town (Referee Santos Palma (Santarém)), not a club; no record.
- Cholín: the Copa del Rey 1928 source page returned 404 earlier (R-393); not retried.
- Preußen Krefeld (red link on the 1928 page), Plauener SuBC (red), VfB Liegnitz (red), Titania Stettin (red), LONGA (red), AFK Kolín, SK Plzeň (red); Wuppertaler SV, Paissandu (not on the 1925 Carioca page, only on the 1908/1911 pt pages, not read), SC Nicholson and SK Slovan Wien (not on the Austrian champions page), Beogradski SK (not on the first 100,000 characters of the Mitropa Cup page), Argentino del Sud (no link on the 1924 page, plain text).
- Altınordu: the 1951 and 1959-60 Turkish events may name Altınordu of İzmir; only the Istanbul club (Istanbul Football League page) is written.

## Not reached (ranked list, 2-3 events each)
Dulwich Hamlet, Llandrindod Wells, Roter Stern Belgrad, LMDT (a league, not a club), Kearny Scots, New York Americans, União Lapa, Estudantes, Royal Tilleur, Berchem Sport, Royal FC Malinois, FC Lüttich, Stade Français (Paris), Genova 1893 (= staged `genoa-cfc`, not asserted), Skovshoved, Eik Tønsberg, Radium, Deportivo Samarios, Berliner SV, EDOSz Budapest, AGF Aarhus (probably staged under another id), Askania Forst, Victoria Hamburg, Schlesien Breslau, Fortuna Leipzig, Monchín (a man, not a club), Waldhof/Alemannia Aachen aliases above, Lahore, Cameronians, 1938 South Wales Borderers (regiments).

## Next
1. Resolve the remaining 2-event names with the Mitropa Cup, Belgian, Danish, Norwegian and Swiss league pages of their era (link tables first).
2. Athletic pages for Rio (Paissandu from the 1908 pt page), Argentine Argentino de Quilmes.

## Fold (R-396, 2026-12-03)
- `incoming/R-396/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 18 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 34 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - grounds.json: `tunavallen-eskilstuna` differs from the top-level record (top-level kept, sources/notes merged)
