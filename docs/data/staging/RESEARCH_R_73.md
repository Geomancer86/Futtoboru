# R-73 research: international tournaments 1900-1914 (lane, 2026-12-01)

Validated: `validate_staging.py --incoming R-73` -> 0 errors.

## Counts
- era/events 20 (all news-only authority/press): Olympic football 1900, 1904, 1906 (Intercalated), 1908 (tournament + final), 1912 (tournament + final); Sir Thomas Lipton Trophy 1909 and 1911; FIFA congresses 1905, 1906, 1907, 1908 (extraordinary, Brussels), 1908 (Vienna), 1909-1914. XIs with clubs are in the event notes (shape of R-61).
- people 71: Upton Park 1900 XI (11), Galt FC 1904 squad (14), GB and Denmark finalists 1908 and 1912 (new men; Woodward reused), 10 West Auckland 1911 men (placeholders, 1865), Frederick Wall (born 1858-04-14). All Olympic men have Wikipedia squads-page births.
- clubs 2: upton-park-fc, west-auckland (galt-fc already staged). officials 1: Wall, FA secretary 1895-1934.

## Sources (English Wikipedia and RSSSF, normal fetch)
Football at the 1900/1904/1906/1908/1912 Olympics and their "Men's team squads" pages; Sir Thomas Lipton Trophy; West Auckland F.C.; FIFA Congress; History of FIFA; Frederick Wall; rsssf.org/tablesl/lipton.html (checks the 1909 scores; the page is mostly the Argentine/Uruguayan Copa Lipton).

## Conflicts / unsure
- FIFA congress places: the Wikipedia table (Bern 1906, Amsterdam 1907, Brussels extraordinary 1908, Vienna 1908, Budapest 1909, Milan 1910, Dresden 1911, Stockholm 1912, Copenhagen 1913, Oslo 1914) differs from the batch brief (London 1908, Brussels 1910, Dublin 1911). Only one source, no days: year dates. Decisions not on any page read.
- 1900: the squads page labels the French-named XI of the second match as Universite de Bruxelles (read as a page error); only the Upton Park men were staged as people.
- Arthur Berry: Liverpool (1908 page) v Everton (1912 page); Brebner: Chelsea (1908 page) v Leicester Fosse (1912 page). Both kept in notes.
- `william-gosling-1869` (Upton Park) vs staged `r-gosling-1868`; `henry-haslam-1879` vs `frank-haslam-1865`: different births, treated as different men, unsure.
- Nationality of the GB men assumed England (Great Britain teams, not stated per man).
- Lipton 1911 semi-final dates (9 or 16 Apr); 1909 West Auckland XI not found; the 1911 page prints 13 names incl. T. Riley, John Warick, J. Robinson (no first names, not staged).

## Gaps
- Tom Charnley: the Wikipedia page 404s, the Football League and Lockett pages do not name him; not staged (no source).
- Copa Lipton/Newton/Roca cross-check not done (staged by R-36/R-42; the RSSSF page read gave only two Argentina v Uruguay matches, 1909 and 1911).
- 1900 and 1906 line-ups beyond the Upton Park XI; 1908 and 1912 earlier-round XIs; 1906 final scorers; FIFA congress decisions and days; West Auckland ground 1909-11.

## Next
1. FIFA congress decisions 1905-14 (federation pages, FA history) and IFAB/amateur-status rulings.
2. Olympic earlier-round XIs and 1920 Antwerp; West Auckland 1909 XI (Miners' Triumph sources).
3. Tom Charnley and the Football League secretaries 1902-14 from a reachable page.

## Fold (R-73, 2026-12-01)
- `incoming/R-73/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 20 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 71 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/officials.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
