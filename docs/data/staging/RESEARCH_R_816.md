# R-816: LATAM first competition seasons (Chile, Venezuela, Colombia, Ecuador)

Sources: es Wikipedia season pages (Challenge Cup 1896, 1897, 1898; Campeonato de Primera Division 1921 (Venezuela); Campeonato colombiano 1948; Campeonato Amateur de Guayaquil; Primera Division de la Asociacion de Football de Santiago 1903), read through the fetch tool (a small model summarises each page), so lines were quoted back and the Colombian rows cross-checked against the printed table. RSSSF chilhist (404), the es pages for "Campeonato Venezolano de Futbol 1921" and the Valparaiso league page (404) do not exist; asifuch.cl and RSSSF are cited by the pages but were not read.

## Per country
- **Chile 1896** (`1896`, Argentina season file extended: `countries` + `chile`, one edition added, the Argentine edition kept): Challenge Cup, knockout, 8 clubs named (the page's infobox says 6), 14 May to 15 August 1896, Valparaiso champion. 8 rows: 6 scored, 2 first-round walkovers with no date or score (winner not named in the row). Table: none. 7 new clubs.
- **Chile 1898** (`1898`, Argentina season file extended): the first Chilean competition played as a league and the first with a printed table (1897 was knockout, no table; the 1900 edition prints none). Six clubs, standings only: P/W/D/L/GF/GA/points. No results printed, results CSV header only. Printed goals do not balance (GF 35, GA 24; the page says so); kept as printed, exception kind conflict. The Santiago league (AFS, 1903) is a knockout with one printed match and no table, so not staged.
- **Venezuela 1921** (`1921`, new): first amateur-era tournament, Caracas; at least two clubs (Las Americas champion, Centro Atletico runner-up). No matches, no table; results CSV header only, table CSV holds the two placings with no numbers.
- **Colombia 1948** (`1948`, new): first national (professional) league, ten clubs, 90 rows (round dates as printed; one match dated 17 Oct), table reproduced from the rows for all ten clubs (P, W-D-L, GF-GA, points). No exception needed. Colombian "Medellin" is `independiente-medellin`; "Deportes Caldas" is a new 1948 record, not `once-caldas`.
- **Ecuador 1922** (`1922`, new): Campeonato Amateur de Guayaquil, first edition; champion Racing Club, runner-up Oriente, third and fourth "Sin datos". No matches or table. The professional national league (1957) was not staged.

## Gaps
Chile 1896 walkover winners and scores of two ties; all Chilean 1898 matches; Venezuela 1921 and Ecuador 1922 participant lists, formats, matches and tables; club founding data for the 15 new clubs; calendar `opens`/`closes` are `placeholder` except Colombia (printed dates, `unverified`). Existing `seasons/1896` and `seasons/1898` top-level files (Argentina) are replaced by the incoming files of the same path (all existing editions kept), so the PM must overwrite the top-level file when folding (the fold keeps the top-level one on a difference).

## Next
Chile 1899 and 1900 (cup/league, 1900 prints no table); Santiago AFS 1904 onward; Venezuela 1922-23; Ecuador 1957 national; Colombia pre-1948 regional championships.

## Fold (R-816, 2026-12-05)
- `incoming/R-816/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 15 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
