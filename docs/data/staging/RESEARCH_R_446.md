# R-446 research: thin Scottish clubs + Irish League 1890-93 (lane, 2026-12-03)

## Result (staged men per club-season, before -> after)
- St Mirren 1890-91 12 -> 23, 1891-92 10 -> 22, 1892-93 11 -> 19: Cairter's Corner season pages (cairterscorner.com/2022/04/26/1890-91/, /1891-92/, /1892-93/ [sic, the 1892-93 page is "1892-92"]) print appearance tables "SURNAME, Forename"; men with only a "?" or an initial left out (Adams, Alexander, Jones, Prentice, Sloan, Tomlinson, Baird, Bell, Campbell, Christie, Fraser, Harrison, Logan, Roberts, Dunsmore, Shearer, Gillespie, Strachan, McMillan, Simpson, T. Harper, G. Dunlop, A. Wallace, W. Dunsmore). "Pinkie Thomson" (nickname only) left out.
  Reused ids: only men a page puts at St Mirren (staged placement). Skipped as already staged under a variant: Andy Brown = andrew-campbell-brown-1865, Archie Brash = archibald-taylor-brash-1865, Sandy Wylie = alex-wylie-1865, John Mirk (page table) vs James Mirk (stats table, staged james-mirk-1865), Johnny Mullen vs matthew-mullen-1865 (unsure pair, not merged).
- Abercorn 1890-91 12 -> 24: 12 men from the photo caption of the first Abercorn Scottish League side, 1890 (cairterscorner.com Abercorn history); caption does not say who played the first League match.
- Celtic 1890-91 13 -> 14 and St Mirren 1890-91 (loan): Tom Dunbar, Wikipedia (Celtic 1890-91, 4 apps; loan to St Mirren 1890); move celtic -> st-mirren declared.
- Linfield 1890-91 8 -> 9, 1891-92 7 -> 8, 1892-93 0 -> 8; Cliftonville 1892-93 0 -> 5; Clarence 1892-93 0 -> 1; Distillery 1892-93 0 -> 1; Glentoran 1892-93 0 -> 1: Ireland XIs of 25 Mar and 8 Apr 1893 (clubs as printed, already in `proposed/international_caps_1888-93.json`, R-432) and Wikipedia/Wikidata P54 full statements (Robert Milne Linfield 1890-1910, George Forbes Glentoran 1892-94). Jimmy Small appears at Clarence (25 Mar) and Cliftonville (8 Apr): move declared.
- New people: 23 (all placeholder 1865, club-suffixed ids); no Wikidata births (none of the names matched a full P54 statement at these clubs).

## Tom Dunbar (task 3)
Wikipedia "Tom Dunbar (footballer)": Celtic 1888-90, 1890-91, 1892-98 and "part of the squad which won the title in 1892-93"; Rangers only Nov 1891 - Jul 1892. So `tom-dunbar-1865` in Celtic 1892-93 is right: **no correction row**.

## Sources tried
- stmirrenprogrammes.co.uk: certificate mismatch (fetch error), dead. fchd.info/ABERCORN.HTM: league results only, no players. valeofleven.org.uk: no football player pages. Wikipedia category pages (Linfield/Cliftonville/Glentoran players): names without years; Distillery category 404.
- Wikidata P54 sweep of Linfield, Glentoran, Cliftonville, Distillery, Ulster, Oldpark, Belfast Celtic: only Gaffikin, Peden, Torrans, Reynolds, Hill, Milne, Forbes, Morrison (b. 1874, too young) fit 1890-93; Bob Hill left out of Linfield 1892-93 (Sheffield United 1892-93 staged).

## Gaps / next
1. Cowlairs 1890-91 (10), Vale of Leven 1891-92 (11), Renton, Clyde, Cambuslang, St Bernard's 1890-91: no free page with names found (Cairter's Corner has no pages for them).
2. Irish clubs 1890-93 (Oldpark, Milford, Lancashire Fusiliers, Ulster 1891-93, Glentoran 1890-92, Distillery 1892-93 beyond Stanfield): no free squad source; the NI Statistics blog club-season posts not tried here.
3. St Mirren: Cairter's Corner page also gives goals per man; "Pinkie Thomson" and the "?" surnames could be named from a St Mirren history.

## Fold (R-446, 2026-12-03)
- `incoming/R-446/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 0 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/1891-92/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1892-93/squads.json`: 5 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1890-91/squads.json: `abercorn` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1890-91/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `linfield` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1891-92/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `st-mirren` differs from the top-level record (top-level kept, sources/notes merged)
