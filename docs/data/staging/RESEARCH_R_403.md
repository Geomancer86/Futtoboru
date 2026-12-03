# R-403: club gap before 1960, part 5 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. Pages read through the fetch tool's small summariser, so every figure is a page summary. No new matches or people. Page titles were taken from links on the event's source page or a league/competition page (the link was asked of the fetch tool for each label); one guessed-title fetch (Eik-Tønsberg) was refused by the permission classifier and its result is not used (the title was then read from the Norwegian Main League page links). Checked before writing: `remaining_clubs.py --check`, staged and core clubs, `proposed/dedupe.json` (no hits), R-401's incoming clubs (no overlap; no `origin/ws/R-R-402` branch existed).

## Written (10 clubs, 4 grounds, 2 nameHistory correction sets)
- llandrindod-wells-fc: the Mid Wales Football League page links the label to Llandrindod Wells F.C. (1900-01 champion). The Welsh Cup page has no season articles of the era (red links) and no link to the club.
- eik-tonsberg (+ ground tonsberg-gressbane): the 1957-58 Norwegian Main League page links the Group B row Eik to the article Eik-Tønsberg.
- hunts-county-fc, southwick-fc (+ old-barn-way-southwick), kilnhurst-fc, brierley-hill-alliance-fc: the 1890-91 and 1891-92 FA Cup qualifying-rounds pages link the labels.
- wacker-halle (+ sportanlage-felsen-halle): the 1928 German championship page links Wacker Halle to the article of today's Turbine Halle (the club's own claim of continuity kept as printed).
- koninklijke-hfc (+ spanjaardslaan-haarlem): the List of Dutch football champions links the labels to Koninklijke HFC, a different club from staged `hfc-haarlem` (the page says not to be confused).
- leopards-douala: the Cameroonian Cup page links the label to Léopards Douala.
- wuppertaler-sv (+ stadion-am-zoo-wuppertal): the Oberliga West page links the label.

## Name = staged club (proposed/staging_corrections.json, `applied: false`; checked by hand)
- EDOSz SE Budapest = `ferencvarosi-tc`: the 1949-50 NB I page links the table label ÉDOSZ (second place) to the Ferencvárosi TC article; the club page prints ÉDOSZ SE 1950-1951, Kinizsi 1951-1956, Ferencvárosi Torna Club from 1956 (three rows; the NB I page already shows ÉDOSZ in its 1949-50 table).
- Lokomotive Stendal = `1-fc-lok-stendal` (adds BSG Lokomotive Stendal 1950 to the four staged rows).
- Evergreen United = staged `cork-celtic` (the 1951-52 League of Ireland page links it to the Cork Celtic article; the notes already hold the early name), Dock Sud = `sportivo-dock-sud`, São Christóvão = `sao-cristovao-rio` (1916 Carioca page links São Cristóvão de Futebol e Regatas; the page prints the 1909 football club São Christóvão Athletic Club), Gimnástico = `gimnastico-futbol-club-valencia`, Frem = `boldklubben-frem`, Nantwich = `nantwich-town`, Whitby = `whitby-town`, Tennis Borussia = `tennis-borussia-berlin`, Breslau 08 = `breslauer-sc-08`, Persibaya = `persebaya-surabaya`, VIJ Batavia = `persija-jakarta`, CDNA Sofia = `cska-sofia` (the 1956-57 European Cup page links the label to PFC CSKA Sofia; no year of the name read, no row).
- FC Lüttich: no page links the label, not mapped to `rfc-liege`.

## Names left (no record) and why
- Folkestone: the FA Cup 1890-91 page links Folkestone F.C., but that article dates its first club from 1894 and covers two clubs; the 1890 entry does not fit, so no record.
- Velocitas (red link CVV Velocitas on the 1900-01 Dutch page), Uruguay Onward (red link on the es 1920 Uruguayan page), Titania Stettin (red), Lusitano (plain text on the 1916 LPF table), Wad Madani (a city, not a club), Hillsborough (a ground), Hespanha (see R-391; Jabaquara link not asserted), Amílcar, London Welsh, Old Malvernians, Old Foresters, 1st Highland Light Infantry, Royal Irish Rifles (the Home Championship pages carry no link to them), Santarém (a referee's association), Cholín (404), Lahore, Cameronians, 1938 South Wales Borderers (regiments), LMDT (a league).
- Not reached: Gorton Villa and the Notts Forest / Preston NE short forms (aliases of staged clubs), Hunts-style one-event names below rank 100, Wacker Halle's sibling names.

## Next
1. Clubs of the Oberliga Süd / Oberliga West / Oberliga Nord 1950s season pages (links first) and the Dutch Eerste Klasse 1900s pages for the red-link names.
2. A second pass on Folkestone via a Kent League page of 1890.

## Fold (R-403, 2026-12-03)
- `incoming/R-403/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
