# RB3-ARG89SRC: sources for printed line-ups, Argentine Primera 1989-90 onward

Survey only. **1989-90 was NOT staged**: no source found prints per-match XIs for 1989-90 (or later). No people.json / squads.json written.
Method: plain fetches via the fetch tool, one per source, no retries of dead or guessed URLs (one guessed es-wiki title returned 404 and was not retried; the real title came from a search).

## Survey table
| Source | Seasons relevant | Per-match XIs + subs? | Reachability | Terms / robots |
|---|---|---|---|---|
| historical-lineups.com (AFA "Cronicas y Estadisticas" PDFs + HTML season pages) | Argentina index lists 1931-1984 and 1985-86..1988-89; nothing after 1988-89 (decade page seasons-1980-to-1989 stops at 1988-89; sitemap has one sub-sitemap, pages only) | Yes for 1988-89 and earlier (the PDFs); none for 1989-90+ (1989-90.pdf and 1990-91.pdf 404, told by caller) | Home, index, robots.txt, sitemap: 200. 1989-90/1990-91 PDFs: 404 | robots.txt: only /wp-admin/ disallowed; no site terms seen |
| BDFA (bdfa.com.ar) | Season/champion pages incl. 1989-90 (River squad page, 200); lower divisions too | No. Squad lists per champion/club page with birth date and place, height, weight; no appearances, no matches. Home page mentions no per-match line-ups | Home 200; champion page 200 | No terms or robots text on the home page; says its information is free, non-commercial. robots.txt not read |
| RSSSF arg89 / arg90 (rsssf.org/tablesa) | 1988-89, 1989-90 | No. Tables, all results, scorers in playoffs and top-scorer lists. arg89 has exactly one printed XI (Deportivo Armenio v Independiente, round 37) | 200 | RSSSF copyright note not read; not a squad source |
| es.wikipedia season page 1989-90 ("Campeonato de Primera Division 1989-90 (Argentina)") | 1989-90 | No. Tables, round results with venue, scorers; no squads | 200 | CC BY-SA |
| historiayfutbol blog (josecarluccio.blogspot.com, 1989/90 post) | 1989-90 | No. Every result with scorers and venue; no XIs, no squads | 200 | Blog, no terms seen |
| bdfutbol.com ("Plantilla ... 1989-90 Primera Argentina" pages) | 1989-90 (seen in search: Argentinos Jrs, Ferro) | Squad lists with starts per man per search snippet; a per-match tab exists on the Ferro page ("tab=partits"), content NOT verified | **403** on the fetch tool: dead source for us (not retried, no workaround) | n/a |
| Fan club blogs (imperioriver, historiadeindependiente, Ser de River) | scattered matches (e.g. River v Boca, Liguilla 1989) | Individual matches only, one club, not systematic | 200 in search; not fetched in depth | Blogs |
| Clarin / El Grafico archives | 1989-90 would be print only | Newspapers print XIs, but no web archive page surfaced in two searches | Not found | Not assessed |

## Finding
- The AFA chronicle PDFs on historical-lineups.com are the only systematic per-match XI source found, and they end at 1988-89. The staged chain 1965-66..1988-89 is the full extent of that source.
- For 1989-90 onward every reachable web source prints results and scorers (RSSSF, es-wiki, historiayfutbol) or squad rosters (BDFA, bdfutbol), not XIs.

## Recommendation
1. Keep historical-lineups.com for 1965-66..1988-89 (done through RB3-ARG88SQ).
2. 1989-90+: results/tables from RSSSF arg90+ and es-wiki (already staged by RB3-ARG88R/88B); per-match scorers from the historiayfutbol blog posts (one per season) if goal events are wanted.
3. 1989-90+ squads (not XIs): BDFA per-club season pages (full name, birth date and place, positions) are the best next lead for rosters and births, but only the champion page was read; the all-clubs URL pattern is unverified. Under the identity rule each man would be a new `<name>-<club id>-1989-90` record with the BDFA page as source; a roster is not proof of appearance, so mark it roster, not line-up. Read BDFA robots.txt first.
4. bdfutbol.com looks richer (starts per man) but the fetch tool gets 403: treat as dead.
5. Per-match XIs for 1989-90+ need the newspaper archives (Clarin, El Grafico hemeroteca); none surfaced in search. Park until a reachable archive is named.

## Fold (RB3-ARG89SRC, 2026-12-09)
- `incoming/RB3-ARG89SRC/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): survey, no data: kept as a record only.
