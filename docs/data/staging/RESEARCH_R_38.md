# R-38 research: single-cap clubs 1888-92 (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-38`: 0 errors (warnings as for every pack).

## Counts
- clubs 16 new (en + es history each): falkirk, arbroath, ayr, dumbarton-athletic, newmilns, wynnstay, llanberis, limavady-united, linthouse, royal-albert, moffat, dykebar, lancing-old-boys, dublin-university, magherafelt, st-columbs-court, wellington-park, wellingborough-grammar-school (18 in all, counted: 18).
- Not re-created (already staged): `alloa-athletic`, `rhos` (Rhosllanerchrugog), `rhostyllen-victoria` (Rhostyllen): enriched through 3 `proposed/staging_corrections.json` club-notes rows. The other pre-staged clubs of the brief (dundee, raith-rovers, greenock-morton, motherwell, east-stirlingshire, stenhousemuir) are not on this batch's list and were left alone.
- grounds 9 new: brockville-park (1884), somerset-park (1888), st-jamess-park-dumbarton, raploch-park, thistle-park-paisley, langlands-park, well-village-cricket-field, scroggy-field, lone-moor-road. No capacities or rents found.
- places 12 new with Wikipedia coordinates (arbroath, ayr, larkhall, moffat, newmilns, llanberis, limavady, magherafelt, derry, dublin, wellingborough, lancing). Falkirk, Paisley, Govan, Ruabon, Rhos, Rhostyllen already staged. No 1891 population on any of the pages, so none staged (the 1891 figures need a Vision of Britain pass).
- squads (capped men only, cap season from the R-11 event dates; 19 entries): 1888-89 8 clubs, 1889-90 4, 1890-91 7, 1891-92 2.

## Notes and gaps
- Linthouse, Royal Albert, Dykebar, Dumbarton Athletic, Falkirk, Arbroath, Ayr, Moffat, Dublin University, Wellington Park, St Columb's Court, Llanberis have sourced foundings; Newmilns, Wynnstay, Lancing Old Boys, Magherafelt, Wellingborough G.S. are name-only (no club page exists or it names only modern clubs).
- `limavady-united`: the cap source says "Limavady United"; the 1891 club of the town was Limavady FC (1884-c.1902), whose page counts George Forbes among its capped men. Staged under the cap-source name with the identity stated as probable.
- `wellington-park`: its page says the club ended in 1887, but John Gibb is "Wellington Park" in the 9 Mar 1889 cap sources. Conflict kept in the notes. The 1888-89 squad follows the cap source.
- `wynnstay`: William P. Jones is "Wynnstay" in March 1890 but Druids otherwise; Wynnstay is Druids' estate. Probably a name for the Druids side; unproved.
- `ayr`: the cap source says "Ayr"; Ayr FC (1879, pre-Ayr United) staged. Ayr Parkhouse (1886) not considered.
- Squads: the Lancing/Hammond entry sits beside his 1888-89 Corinthians and Oxford University entries. Jock Drummond is in a Rangers 1891-92 squad staged earlier (conflict already noted on his person record); this batch puts him in Falkirk 1891-92 per the cap source.
- Alloa: james-hepburn-1865 (capped 1891) vs the R-34 placeholder james-hepburn-1865-2 (Alloa 1889-90): probably one man, unchecked; not merged.
- Walsall Town Swifts (Albert Aldridge) was named in R-35's list but is not on this row; left.
- Rhos squad 1890-91 already holds bob-roberts-1864; Rhostyllen got Allen Pugh 1888-89 (was in no squad).

## Sources
Wikipedia pages (plain fetch tool): Falkirk F.C., Arbroath F.C., Ayr F.C., Dumbarton Athletic F.C., Linthouse F.C., Royal Albert F.C., Moffat F.C., Dykebar F.C., Limavady F.C., St Columb's Court F.C., Wellington Park F.C. (Northern Ireland), Dublin University A.F.C., Llanberis F.C., Wellingborough School, Lancing College, the town pages above; cap clubs from the R-11 event notes and staged people. A web search was used for pointers only (St Columb's Court is a Derry club; Hugh Wilson born Mauchline, capped from Newmilns). No Wikipedia pages exist (404) for Newmilns AFC, Magherafelt FC, Wynnstay FC, Dykebar-like pages beyond those listed.

## Next
1. Vision of Britain 1891 populations for Arbroath, Ayr, Larkhall, Moffat, Derry, Dublin, Wellingborough, Lancing, Llanberis.
2. Welsh Soccer Archive / Scottish football history group pages for Newmilns, Wynnstay and the Irish village clubs.

## Fold (R-38, 2026-12-01)
- `incoming/R-38/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 18 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
