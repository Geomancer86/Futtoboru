# R-374: rest-of-world club gap fill 2 (117 clubs of the 131 names of RESEARCH_R_371.md)

Model: Sonnet 5.5. Every page read through the fetch tool (en.wikipedia article pages; page titles taken from the link on a league page or a CAF Champions League 2026-27 / 2025-26 page via `prop=links`, never guessed; a small model summarised each page, so everything is `unverified`; items a reading did not print are marked "not printed"). No new matches or people. `python tools/data/staging.py validate --incoming R-374` -> 0 errors.

## Counts (incoming/R-374)
- `clubs.json` 117 new clubs, `grounds.json` 110 new grounds (capacity and opening year only where printed; coordinates only where printed, in the ground notes), `text/en/history.json` and `text/es/history.json` 117 entries each (hook + 2 short paragraphs). Every club has `nameHistory` only where a `from` year was printed; other names are in the notes.
- Order worked: Johor Darul Ta'zim, Iran (8), Uzbekistan (6), Qatar (2), UAE (2), Tunisia (9), Algeria (9), Thailand (8), India (6), Nigeria (13), Iraq (13), Vietnam (8), small CAF Champions League clubs (21), Indonesia (3).

## Alias decisions
- Bukhara = `fk-buxoro` (already staged; no new record). Kanchanaburi = Kanchanaburi Power = `kanchanaburi-power` (one record; names Singha Golden Bells Muangkan 2017, Singha Golden Bells Kanchanaburi 2020, Dragon Pathumwan Kanchanaburi 2022, Kanchanaburi Power 2024).
- `thanh-hoa-fc` is the page "Dong A Thanh Hoa" (Đông Á Thanh Hóa 2020-26, Thanh Hóa from 2026); `cong-an-nhan-dan-fc` is "PVF-CAND"; `cong-an-ho-chi-minh-city-fc` is the former Saigon Port / Hồ Chí Minh City club; `sc-delhi` is the former Hyderabad FC (founded 2019); `odisha-fc` is the former Delhi Dynamos; `becamex-ho-chi-minh-city-fc` is the former Becamex Bình Dương. No staged id existed for any of these (`remaining_clubs.py --check`).
- Al-Naft (Iraq) stays separate from `sanat-naft-abadan`; Al-Qasim (Iraq) separate from `fc-kafr-qasim`; Medina United not staged (see gaps).
- Every country has a game slug (Libya `lybia`, Eswatini `eswatini`); no club skipped for lack of one.

## Page conflicts and oddities kept in the notes
Persis (1933 v 1935 name year), Medeama (founded 2002 v 2008), Mash'al (1984 v 1982), Xorazm (1972 v 1989), Bukhara (1960 v 1989; not written, existing record), Al Shahaniya (1996 v 1998), Khor Fakkan (Division One 1978-79 before the 1981 foundation), Hong Linh Ha Tinh (19 v 12 January 2019), JS Saoura (2008 v 1968 predecessor; ground 15,000 v 20,000), Vipers (15,000 v 25,000), Nouadhibou (seven v 14 titles), APR (22 v 23 v 24 league titles; Super Cup list repeats the Cup list), Young Africans (27 v 26 v 31 titles), Mighty Wanderers (Chibuku Cup 8 v 7 years), Paradou AC (three home grounds), Bayelsa United (two grounds), Sidama Coffee (two grounds), Al-Najaf (two grounds), El Merriekh Bentiu (page city Juba). Kanchanaburi Power, Odisha, Punjab FC, NorthEast United, Inter Kashi, Chennaiyin, SC Delhi, Persis and others were read only to the first 100,000 characters. The Karbala SC page also records a 2013 assault on its coach; left out of the history text (only the death date is in the notes).

## Gaps: 12 of the 131 names have no record (page absent or no linked page title)
- Page returns 404 for the title linked from the CAF Champions League 2026-27 page (red links): La Cure Waves, 15 de Agosto, KVZ FC, Aiglons FC, Medina United, Sobemap FC.
- No linked title found on the league page read: CFFA (the Malagasy Pro League links "CFFA", fetch gives 404), Star Sport Academy (no link on the Malagasy Pro League page).
- Canada: CS Saint-Laurent, Calgary Blizzard SC, Woodbridge Strikers, Langley United: the Canadian Soccer League page title is missing on the wiki, so no linked titles were found.

## Next
1. R-374B: the 12 gap names via another league or cup page that links them (Canadian Soccer League successor page, Malagasy cup pages).
2. Coordinates for the grounds (only a few pages printed them).

## Fold (R-374, 2026-12-03)
- `incoming/R-374/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 117 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 110 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 117 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 117 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
