# R-550 (PACK C, D56): club records for the Welsh Cup 1905-15 ids without one

Branch `ws/R-R-550`. The list is by script: ids in `docs/data/welshcup_1905-06.csv .. 1914-15` with no staged or core club = 85 (R-547). Result: 3 ids linked to an existing club (CSV rows edited, source column notes the change, welshcup files only), 82 new records in `clubs.json`, 5 correction rows in `proposed/staging_corrections.json` (`old` copied by script).

Sources used: English Wikipedia club pages (fetch tool, summarised), a MediaWiki page-exists query to find which titles exist, fchd.info Troedyrhiw page. Welsh Soccer Archive (welshsoccerarchive.co.uk) fetched: its Welsh Cup notes page has nothing on club names or identities for 1905-15 and no club pages; not a source for any id. Most of these clubs have no Wikipedia page (villages have place pages, not used: a place page does not state a club).

## Linked (CSV ids changed, no record created)
- `connahs-quay-and-shotton` -> `connahs-quay-shotton` (25 rows): same printed name; the staged record holds the 1907-08 and 1910-11 finals. Name match only; notes correction added.
- `holywell-united` -> `holywell` (1 row, 1913-14): Wikipedia Holywell Town F.C.: the Holywell club (1880) was renamed Holywell United in the mid-1900s (no year), won the North Wales Coast League 1913-14 as Holywell United.
- `llanberis-united` -> `llanberis` (4 rows 1911-13): Wikipedia Llanberis F.C.: 'known as Llanberis United from the early 1900s until 1920'. No nameHistory (no printed year).

## Oswestry Town
Kept as `oswestry-united` (R-547 reading). Wikipedia Oswestry United: formed Sept 1893, Welsh Cup winners 1906-07, dissolved March 1915; Oswestry Town: founded 1920 as the replacement, so no Oswestry Town existed in 1912-13. Era-only reading; neither page says the names are one club: unsure. Correction rows add `founded` 1893 and the note to `oswestry-united`.

## Found (record from a club page; tie by name, town and era, not stated as the Welsh Cup club)
`barmouth`, `brymbo-victoria`, `cardiff-corinthians`, `coedpoeth`, `llandudno-junction`, `llanfyllin`, `montgomery`, `northern-nomads`, `pwllheli`, `rhymney`, `troedyrhiw-stars`.
Each note quotes the page and says what is not printed. Weak ties (page prints nothing for the season): `pwllheli`, `montgomery`, `troedyrhiw-stars` (page does not print 'Stars'). Founding years only where a page prints one without conflict: `northern-nomads` 1902, `barmouth` 1863; `cardiff-corinthians` (1897 v 1898) and `llanfyllin` (prior to 1885 v 1885) left unset.

## Placeholder (name as printed, no page): 71
`7th-royal-welsh-fusiliers-newtown`, `aberdare-town`, `abergavenny`, `all-saints-ym-newport`, `aston-hall`, `bagillt`, `bagillt-united`, `bala-press`, `bargoed-town`, `barry-dock-albion`, `beaumaris`, `brynteg-white-stars`, `buckley-engineers`, `buckley-rangers`, `burntwood-united`, `caerau`, `cardiff-albions`, `cardiff-riverside`, `carnarvon-united`, `conway`, `cross-keys-town`, `cwm-parc`, `cwm-parc-and-treorchy-united`, `denbigh-town`, `dolgarrog`, `eclusham-white-star`, `frith`, `gilfach`, `green-united`, `greenfield`, `gwersyllt`, `hadley-castle-cw`, `high-cross-stars`, `holyhead-swifts`, `ironbridge-united`, `johnstown`, `johnstown-amateurs`, `llanbradach`, `llandudno-amateurs`, `llandudno-junction-temperance`, `llanidloes-united`, `llanrwst`, `lysaghts-excelsior`, `mardy-corinthians`, `merthyr-vale`, `milford-haven-united`, `milford-town`, `mond-nickel-works`, `morriston`, `newport-barbarians`, `newtown-north-end`, `oak-alyn-rovers`, `pant-united`, `pembroke-dock-athletic`, `pontlottyn`, `port-talbot`, `port-talbot-town`, `rhiwderin`, `rhos-church`, `rhos-rangers`, `risca-district`, `shrewsbury-wanderers`, `southsea-united`, `summerhill`, `summerhill-victoria`, `swansea-united`, `tanyfron-united`, `tredegar`, `wrexham-nomads`, `ynysddu`, `ystradmynach`.
Town only where the name states it (noted on each). `pontlottyn` and `denbigh-town`: the Wikipedia page was read and does not tie the printed name (Pontlottyn Town 1909-10 only; Denbigh Town names from 1921), so no link, no founded year.
Pages read that do not tie the printed name, so records kept apart: `port-talbot` and `port-talbot-town` v staged `port-talbot-town-fc` (page: name from 2001, roots 'tenuous'), `llandudno-amateurs` v `llandudno-fc` (Llandudno Amateurs formed 1966), `abergavenny` (Abergavenny Thursdays page: 1927 club 'unconnected' to the Rangers side of the 1890s), `all-saints-ym-newport` (Newport YMCA: 1973 merger), `holyhead-swifts` (Holyhead Hotspur 1990), `caerau` (Caerau Ely 1955), `llanrwst` (Llanrwst United 1983), `morriston` (1940s), `conway` (Conwy Borough from 1977), `beaumaris` (page has nothing before 1924), `greenfield` (2005). Also not tied (R-547): `johnstown` v `johnstown-amateurs`, `mardy-corinthians` v `mardy`, `summerhill-victoria` v `summerhill`.

## Gaps and next
1. Welsh newspapers (dead source here) would be needed for the placeholders; the WFDA year pages are not reachable from the fetch tool's page list.
2. fchd.info club pages for the South Wales clubs (Llanbradach, Ynysddu, Ystradmynach) if URLs can be found.
3. Whether `rhos-church` / `rhos-rangers` are the staged `rhos` / `rhosllanerchrugog`: no page.

## Fold (R-550, 2026-12-04)
- `incoming/R-550/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 82 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
