# R-399: club gap before 1960, part 4 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check met. Pages read through the fetch tool's small summariser, so every figure is a page summary (one summary carried an embedded formatting instruction in the page text; ignored as data). Page titles taken from links on the event's source page (checked per club: Dulwich 1929 Charity Shield, Kearny Scots / New York Americans ASL page, Tilleur and Berchem 1948-49 Belgian First Division, Berliner SV 1953-54 German championship (de), Samarios 1951 Colombian championship (es), Radium 1952 Paulista (pt), União Lapa 1916 Paulista LPF (pt), Stade Français 1949-50 French Division 1, Skovshoved list of Danish champions, Victoria Hamburg 1906-07, Schlesien Breslau 1905-06 and 1906-07, Askania Forst 1910-11, Fortuna Leipzig 1925/26 (de), Genova 1893 1936-37 Coppa Italia, Malinois fr 1966-67 Belgian Cup). Checked before writing: `remaining_clubs.py --check`, staged and core clubs, `proposed/dedupe.json`, R-398's incoming clubs (no overlap).

## Written (15 clubs, 6 grounds, 2 nameHistory corrections)
dulwich-hamlet, kearny-scots (distinct from staged kearny-rangers), new-york-americans, uniao-lapa-fc, tilleur-fc (the 1995 merger partner of staged rfc-liege), berchem-sport, berliner-sv-1892, stade-francais, skovshoved-if, radium-fc, deportivo-samarios, askania-forst, sc-victoria-hamburg, sv-blitz-breslau (the label "Schlesien Breslau" links to this article; the split-off SC Schlesien is described in the notes, not a second record), fortuna-leipzig (de page; the English title is a red link on the 1926 page).
Grounds (capacity printed): ludo-coeckstadion-berchem, stadion-wilmersdorf-berlin, skovshoved-idraetspark, estadio-olimpico-de-sao-sebastiao-mococa, estadio-eduardo-santos-santa-marta, fortuna-sportpark-leipzig. Grounds with no printed capacity (Lant Avenue, Harvey Field, Haras Lupin, Askania-Platz, Campo da Rua Doze de Outubro) stay in club notes; Champion Hill is already staged (`champion-hill`), Hoheluft is staged (`victoria-sportplatz-hamburg-hoheluft`).

## Name = staged club (proposed/staging_corrections.json, checked by hand)
- Royal FC Malinois = `kv-mechelen` (the fr 1966-67 Belgian Cup page links R. FC Malinois to KV Malines): five nameHistory rows from the printed years 1904, 1929, 1952, 1970, 2003.
- Genova 1893 = `genoa-cfc` (the 1936-37 Coppa Italia page links it to Genoa C.F.C.): four rows (1893, 1899, 1928, 1945).
- Roter Stern Belgrad = `red-star-belgrade` (German form of Crvena zvezda; no earlier name, no row). AGF Aarhus = `aarhus-gymnastikforening` (staged, name AGF). No new records.
- FC Lüttich (Austria v Belgium 1951 page prints "FC Lüttich" with Carré, Anoul, Moes; the Anoul page prints RFC Liège 1942-57): probably `rfc-liege`, but no page links the label, so not asserted.
- EDOSz Budapest (the 1950 Austria v Hungary page prints "EDOSz SE Budapest" for Henni and Kocsis; no page of the club read, no link): no record.

## Not reached / dead ends
- Llandrindod Wells: the 1907-10 Home Championship pages do not link the club and the Welsh archive page has no link; the English article title would be a guess, so no record (one page was read earlier by a guessed title; not used).
- Eik Tønsberg: londonhearts prints "Eik IF Tonsberg" with no link or details; no Norwegian league page of the era read, so no verified title; no record (a page read by a guessed title is not used).
- EDOSz Budapest, FC Lüttich (above).

## Next
1. Eik Tønsberg and Llandrindod Wells: find a Norwegian Main League 1957-60 page and a Welsh league page that link them.
2. A Hungarian NB I page of 1950-51 for EDOSz.

## Fold (R-399, 2026-12-03)
- `incoming/R-399/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
