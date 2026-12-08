# RP-H06C: 1965-66 chairmen, third pass (FUT-05 H-06)

**Partial: 2 clubs with a chairman row (Division 1: Aston Villa; Division 2: Birmingham City as small-heath; Scottish Division 1: 0).**
Output: `proposed/chairmen_1965_66_RP-H06C.json` (person null, no birth dates). Rows carry no term: "term not printed; named in the 1965-66 season article".

## Found
| Club | Name as printed | Source | Quote |
|---|---|---|---|
| Aston Villa | Norman Smith | en 1965-66 Aston Villa season, infobox | "Norman Smith" (tool returned the field only) |
| Birmingham City (small-heath) | Clifford Coombs | en 1965-66 Birmingham City season, infobox | "Clifford Coombs" (tool returned the field only) |

## Leads, not staged (do not cover 1965-66)
- Wolves: wolves.co.uk "Old Gold" article: John Ireland replaced Jim Marshall as chairman on 29 July (1964), chairman at Cullis's sacking Sep 1964; no end printed. Start year with no end: not staged.
- Kilmarnock: killiefc.com photo caption (search summary, not fetched) names "Chairman Jim Mann" for the 1964-65 title side; no term.
- Plymouth: grecianarchive.exeter.ac.uk/items/show/22309: Ron Blindell "former chairman of Plymouth Argyle" in 1966, gained control 1952; no term, "former", so not staged.

## Skipped (nothing usable)
- Hamilton (search; memory-bank club-history page, first 100k chars, no chairmen), Blackpool (search), Hearts (search; official club-history page first 100k chars, 1913-14 only; season page has no Chairman field), Hibernian (season page has no Chairman field), Southampton (search), Derby Aug-Dec 1965 (search; 1965-66 season page is the seasons list, no chairman; not found), Plymouth, Wolves, Kilmarnock (above).
- Dead 404, not retried: en 1965-66 season pages of Greenock Morton, Clyde, Sheffield United, Sheffield Wednesday, Wolves, Coventry, Stirling Albion, Hamilton. 403: expressandstar.com (Wolves).
- Not attempted (already dead or skipped in H06/H06B, no new kind of source tried): Dundee, Dunfermline, Falkirk, Motherwell, Partick, St Johnstone, St Mirren, Bristol City, Rotherham, Bolton, Portsmouth, Carlisle, Preston, Bury, Middlesbrough, Clapton Orient, Leicester, Blackburn, West Brom.

## Method note
Web searches rarely return a chairmen list for these clubs; the season-article infobox is cheap (one fetch) but exists for only some clubs. One request per step. No Wikidata, no curl.

## Fold (RP-H06C, 2026-12-08)
- `incoming/RP-H06C/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/chairmen_1965_66_RP-H06C.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
