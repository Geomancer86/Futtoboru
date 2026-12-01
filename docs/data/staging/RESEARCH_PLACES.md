# PLACES-01 research (lane D, 2026-12-01)

`places.json` now has 69 places (24 from the 1890-91 fold + 45 new): the town of every core 1888-89 club and ground not yet
covered (London, Kennington, Brighton, Slough, Godalming, Chatham, Blackpool/South Shore, Northwich, Witton, Halliwell,
Heeley, Hendon, Lenton, Wrexham, Belfast) and the birthplaces named in core and staged people notes (Scotland, Wales, England,
Ireland; 83 core men have a "born" note, only ~12 name a town). Hamlets (Lugar, Langley Green, Kings Norton...) skipped.
- Every place has one Wikipedia page as source, `confidence: unverified`. No lat/lon (not sourced).
- Population: only where a fetched page gave it: London 3,814,600 and Brighton 107,500 (1881, Wikipedia "List of towns and
  cities in England by historical population", rounded, top-30 table only). Everything else has none: Vision of Britain refused
  earlier (see RESEARCH_1890-91), no 1891 figures anywhere, Wikipedia pages for Wrexham/Belfast did not show a census figure in
  the part read (Wrexham: "10,978" about thirty years after 1851, year not stated, not used). Gap: 1881/1891 census for the ~60
  places without one (Vision of Britain / GENUKI).
- `district` kinds (Kennington, Heeley, Hendon, Lenton, Halliwell, Witton, South Shore, Govan, Calton, Pollokshields, Lochee)
  have no `within` field yet (open question in PLACES_DATA_PROPOSAL).
- Not done: `club.town` / `ground.place` / `person.birthplace` links (fields not in core yet); the mapping club -> place is in
  each place's note.
- Areas: core `areas.json` already has Scotland (3), Wales (5) and Ireland (4) areas with main towns, so nothing was drafted
  and `validate_staging.py` has no `areas.json` support (LIST_FILES). Gaps in those area `places` strings vs staged places:
  Edinburgh/Glasgow/Dundee etc. match by name; staged villages are not in any area string (proposal warning, not implemented).
  England-only places Barrow, London are in core strings; Barrow has no staged place.
