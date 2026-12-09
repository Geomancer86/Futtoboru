# RES-GOVBODY-PTS

Part 1: Argentine governing bodies by date. Part 2: season each league moved to 3 points for a win.
Sources: es/en Wikipedia only. Two reads per date (second request with a different prompt on the same page). No Wikidata, no curl, no retries.

## Existing rows found (not redone)

- `futtoboru-core/src/main/resources/gamedata/core/era/bodies.json` id `aafl` ("Argentine Association Football League", from 1893-02-21, country argentina, amateur until 1931 per authorities.json): `nameHistory` 1893-02-21 Argentine Association Football League; 1903 Argentine Football Association; 1912 Asociacion Argentina de Football; 1927 Asociacion Amateur Argentina de Football; 1931 Asociacion de Football Amateur y Profesionales; 1934-11-03 Asociacion del Futbol Argentino. Single body: no FAF, AAmF or LAF as separate bodies, no end dates. Confidence placeholder.
- `docs/data/staging/seasons/{1912,1913,1914,1919,1921..1925,1931,1932}/season.json`, `competitions.json`, `era/events.json`: mention the parallel competitions; grep for the body names above (Federacion, Amateurs, Liga Argentina) in these files found no matches.
- Points rule: no gamedata row for points per win (grep of `gamedata/core` and staging JSON found none). Staging RESEARCH notes only mention it per table: R_208 (JSL 1980 page says 3 points a win from that season but table fits 2), R_212 (League of Ireland 1982-83 fits 3W+D), R_237 (AFCON 1996 3 points a win), R_241 (Argentina 1999-2001 tables 3W+D), R_243, R_135 (Peru 1941-42 3-2-1 points), RP_24B (Greece prints 3 points a win).

## Part 1 result

See `proposed/arg_governing_bodies_RES-GOVBODY-PTS.json` (6 bodies: AAF main line, FAF, AAmF, AAmAF, LAF, AFA).
Pages read: es AFA (twice), en AFA (once; chars 100000+ unread), es Asociacion Amateurs de Football (twice), es Liga Argentina de Football (twice).

| body | founded | ended | names | ran | status |
|---|---|---|---|---|---|
| AAF line | 21 Feb 1893 (both) | 3 Nov 1934 merged | AAFL 1893; AFA 11 Feb 1903; AAF 1 Feb 1912; AFAP 20 Jun 1931; AAF 24 Nov 1933 | 1893 champ. Lomas Athletic; parallel years 1912-14, 1919-26 | amateur by name; not printed |
| FAF | 14 Jun 1912 (es table) | 22 Feb 1915 (es) / "until 1914" (en) | FAF; AFAF 23 Dec 1914 | parallel tournaments 1912-1914 | not printed |
| AAmF | 1919 (day not printed; 22 Sep es table; 31 Aug conflict) | 28 Nov 1926 (es table) / 19 Nov 1926 award (AAmF page) | AAmF | 1919-1926 parallel | dissident, "amateurismo marron" |
| AAmAF | 28 Nov 1926 (en: 1927 season) | 18 May 1931 split | Amateurs (es) / Amateur (en) Argentina | not printed | not printed |
| LAF | 19 May 1931 (LAF page, twice); es AFA 10/18 May | 3 Nov 1934 | Liga Argentina de Football | professional 1931-34, first round 31 May 1931, 18 teams | professional |
| AFA | 3 Nov 1934 | - | Football Argentino; Futbol from 10 Oct 1939 (es table) or 1946 (text, en, LAF page) | first tournament 1935 | professional |

Disagreements kept in the JSON: AAmF merger 28 vs 19 Nov 1926; AAmF start 22 Sep vs 31 Aug 1919; LAF founding 19 May vs 10/18 May 1931; Spanish name 1939 vs 1946; "Amateurs" vs "Amateur"; en treats the 1931 body as switching name, es as a separate LAF.

## Part 2 result

See `proposed/three_points_RES-GOVBODY-PTS.json`. List years on the en "Three points for a win" page are season-start years.

- England 1981-82 (list x2, 1981-82 page).
- Scotland 1994-95 (list x2, 1994-95 Premier Division page).
- Argentina: UNRESOLVED. List says 1995; the 1995-96 league page says "The 1994 Apertura was the first season in which the league implemented a system awarding 3 points per match won"; the 1994-95 page prints no rule. Brief belief 1995-96 not confirmed.
- Uruguay 1995, Brazil 1995 (Serie A; 1988 shootout scheme differs), Chile 1995, Spain 1995, Germany 1995, Netherlands 1995, Italy 1994 (Serie A/B; C1/C2 1993), France 1994, Ireland 1993 (R_212 staging found 1982-83 tables fitting 3W+D: kept), Northern Ireland 1986, Wales not listed.
- Only the one list page and three season pages were read; the other countries have one source (the list, read twice).

## Fold (RES-GOVBODY-PTS, 2026-12-09)
- `incoming/RES-GOVBODY-PTS/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_governing_bodies_RES-GOVBODY-PTS.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/three_points_RES-GOVBODY-PTS.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
