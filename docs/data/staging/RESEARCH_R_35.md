# R-35 research: more capped-men clubs (lane, 2026-12-01)

Validated with `python tools/data/validate_staging.py --incoming R-35`: 0 errors (warnings only, as for every staged pack).

## Counts
- clubs 8 new: partick-thistle, east-stirlingshire, chester (the 1885 club), kilbirnie, montrose, hurlford, builth, kettering (en + es history each). Kilbirnie, Hurlford, Builth are name-only (no founding date or ground found).
- grounds 7 new: merchiston-park, links-park-1887, faulkner-street, queens-club, crystal-palace-ground, fenners, parkers-piece. The Christ Church ground (Oxford): Wikipedia URL 404, nothing staged. No ground found for Partick Thistle 1888-92, Kettering (Green Lane undated), Kilbirnie, Hurlford, Builth.
- places 5 new: partick, chester, kilbirnie, montrose (1891 census 12,883), kettering; coordinates from Wikipedia. Hurlford, Builth Wells, Falkirk already staged. No 1891 figure on the Wikipedia pages for Partick, Chester, Kilbirnie, Kettering.
- squads: 1888-89 four clubs, 1889-90 five, 1890-91 seven, 1891-92 one (Montrose), capped men only, cap season from the R-11 event dates; Roddy McLeod added to Partick Thistle 1889-91 from his own page note (not capped).

## Notes and gaps
- Kettering: no capped man 1888-92 exists in the R-11 XIs; staged because asked (Albert Peters, Harry Dixon of R-33 not added: no ids, not capped).
- robert-davies-1869 (Chester and Wrexham, Wales 1892) not put in a Chester squad: no source dates the Chester spell.
- Other XI clubs still without a club record (single caps): Falkirk (Drummond 1892), Arbroath (Doig 1889), Ayr (Logan), Alloa Athletic (Hepburn), Dumbarton Athletic (Latta), Newmilns (H. Wilson), Wynnstay, Rhostyllen, Rhosllanerchrugog, Llanberis, Limavady United, Linthouse, Royal Albert, Moffat, Dykebar, Lancing Old Boys, Dublin University, Magherafelt, St Columb's Court, Wellington Park, Wellingborough G.S., Walsall Town Swifts (check id). Name variants of existing clubs (Linfield Belfast, Cliftonville Belfast, Lisburn Distillery, Shrewsbury T) need no record.
- Queen's Club and Crystal Palace: Wikipedia shows Corinthians at Queen's Club only as "main ground until 1922"; for 1888-92 itself nothing is shown. Crystal Palace dated by its first Cup final (1895). Fenner's and Parker's Piece: no football use in 1888-92 shown (Cambridge left Parker's Piece in 1882). All stated in ground notes.
- Chester: staged as the 1885 club with a 'merger' origin.

## Sources
Wikipedia (plain fetch tool): the club pages, Queen's Club, Crystal Palace National Sports Centre, Fenner's, Parker's Piece, Partick, Chester, Kilbirnie, Montrose, Kettering, Falkirk, Builth Wells, Shrewsbury Town F.C.; cap clubs from R-11 event notes.

## Next
1. Single-cap clubs above (Falkirk, Arbroath, Ayr, Alloa, Newmilns...) and the Welsh village clubs via Welsh Soccer Archive.
2. Christ Church ground and Oxford/Cambridge grounds from university or Historic England sources; Corinthian tour venues.

## Fold (R-35, 2026-12-01)
- `incoming/R-35/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1888-89/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1890-91/squads.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891-92/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
