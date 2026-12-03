# R-280: placeholder births, Scotland (lane, 2026-12-02)

Model: Sonnet. Fetch tool only (query.wikidata.org SPARQL; no bot check met). Births only, no new records.

## Scope
- Script listing: staged people with `born` == "1865" or `confidence: placeholder` who sit in a squad of a club with country `scotland`: **2294 men** (387 with a 1888-89 to 1892-93 squad; most at Hearts 233, St Bernard's 179, Clyde 138, St Mirren 131, Leith Athletic 113, Third Lanark 112, Rangers 107, Queen's Park 105, Hibernian 104, Kilmarnock 102).
- (Men whose `born` merely starts with 1865 but carry a real date, e.g. 1865-04-24, are not placeholders and were skipped.)

## Method
- Batches under 2000 characters (URL limit of the fetch tool): `VALUES ?l {"First Last"@en ...}`, label or `skos:altLabel`, instance of human, occupation association football player, P569, club statements `p:P54/ps:P54` (full statements) with the club's English label, GROUP_CONCAT of clubs, English Wikipedia sitelink.
- Early set (1888-93 squads): 363 distinct names, birth window 1840-1885, all clubs. Late set: names in order of first season, window 1855-1935, rows kept only when the club list names a Scottish club; **146 of 1487 names** reached before the budget ended (batches 0-146 of the late list).
- Accepted only when: one Wikidata man for the name fits a club of the staged squads, age 15-45 in the staged seasons, and the Wikipedia title year (if it carries one) equals the Wikidata year.

## Result: 3 births applied (6 correction rows)
| id | born | Wikidata | Wikipedia | club match |
|---|---|---|---|---|
| john-wright-1865 | 1873-02-04 | Q6207610 | Jocky Wright | Clyde 1894-95 |
| david-richmond-gardner-1865 | 1873-03-31 | Q16029908 | Dave Gardner | Third Lanark 1896-99 |
| william-urquhart-baird-1865-3 | 1874-10-01 | Q4019930 | William Baird (footballer) | Dundee 1899-1901 |

Checked: 509 names (363 + 146), births found 3, placeholders left: 2291 of 2294. Low yield: Wikidata holds few Scots of the 1880s-90s who played for these clubs, and R-97 already took the matches found by club item.

## Not guessed (same-name pairs, multiple matches, conflicts)
- Same name, several staged ids, only one fits a club: `william-urquhart-baird-1865` and `-2` (St Bernard's) stay placeholders; `john-wright-1865-2` (St Mirren 1905) stays.
- `john-cameron-1865-3` (Queen's Park 1894-95, St Mirren 1903-04): Q10386815 (1872-04-13, Queen's Park, Tottenham, Everton) and Q10468938 Jock Cameron (1879-02-16, St Mirren, Chelsea) both fit one club each; not guessed. `john-cameron-1865-2` (Raith) and `-4` (Hearts) no match.
- `john-gillespie-1865-2` (Queen's Park 1891-1900): Wikidata Q19885293 born 1872-01-19 but the article title says born 1870; conflict, left.
- `james-stevenson-1865-2` (Dumbarton 1895-96): Q19663426 born 1875-01-01 but the article title says 1872; conflict, left.
- Two birth dates inside Wikidata: James Kelly Q3161198 (1865-10-05 and 1865-08-15; staged `james-kelly-1865` is already 1865-dated), John Robertson Q1078039 (1877-02-25 and 1877-01-25), Tom Miller Q3437225 (1890-06-29 and 1890-06-30).
- Round-year defaults (1850-01-01, 1860-01-01) not taken: Celtic John Kelly Q62007501, Hibernian David Reid Q744051 (also age 48+ at his staged seasons), Robert Brown Q16211700 / Q16211711 (Dumbarton; two men, staged ids are Cambuslang/Kilmarnock/Rangers), William McLeod Q19974918.
- Name matches whose Wikidata club list holds no staged club (not accepted): Bob Smellie (staged Queen's Park, Wikidata Hamilton), George Hogg (Hearts vs staged St Bernard's), John Forbes, Archibald McKenzie, William Thomson, James McAulay, Alex Hall, David Black, James McGinn, John Henderson, Tom Robertson, John Hunter, Robert Hamilton and others.
- Dedupe note for the PM: `john-murray-1865` and `john-winning-murray-1865` both equal Wikidata Q16031804 (born 1865-04-24, already dated in staging).

## Next batch ideas
1. Late-list names 146-1487 of the Scottish placeholder list (script `.scratch` order by first season): same query, window 1855-1935.
2. Scottish placeholders via club-history pages the fetch tool can read (londonhearts.com player pages, Hibs/Queen's Park history sites) rather than Wikidata.

## Fold (R-280, 2026-12-02)
- `incoming/R-280/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/staging_corrections.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
