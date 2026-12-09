# R-377: full 2025-26 first-team squads, other European top divisions (partial: 23 clubs)

Model: Sonnet 5.5. Method as in RESEARCH_R_344.md / RESEARCH_R_347.md: each club's "2025-26 <club> season" page on en.wikipedia.org,
the squad / appearances table as wikitext (`action=raw&section=N`, section found with `action=parse&prop=sections`), read through the
fetch tool (a small model summarised each page, so every name is unverified). Table dates range from 12 Sep 2025 to 17 May 2026;
Basel, Rapid, Copenhagen, Midtjylland, Shakhtar, Dynamo Kyiv, Slavia, Union SG print no date. Beşiktaş (12 Sep 2025), Genk (9 Aug 2025)
and Club Brugge (24 Jan 2026) tables are early or mid-season, so men who joined later are missing. Slavia B rows were left out.
Births: Wikidata SPARQL through the fetch tool, one query per club: the man's English Wikipedia link target as sitelink (or the exact
English label), day precision (11), full club statements `p:P54/ps:P54` holding the club token; country from his single P1532, else
single P27 (United Kingdom read as england), else the nation of the club; birth outside 1986-2012 rejected as a namesake (Craig Gordon
1982 confirmed by hand as the Hearts goalkeeper); two different births for one key = placeholder. No row = `<name>-<club>-1865`.
Reuse: staged man of the same id (name + year), a placeholder carrying the club id, or the single dated namesake (born 1986-2012) of a
two-word name, preferring the one in the club's 2021-26 squad rows. `staging.py validate --incoming R-377`: 0 errors; own age check of
incoming dated men (2025 minus birth year 15..41, Gordon excepted): 0 implausible; `squad_age_check.py` 0.

## Counts
`people.json` 582 new men; `seasons/2025-26/squads.json` 23 club rows (merged into the existing row for Celtic, Union SG, Anderlecht,
PAOK, Dynamo Kyiv: only men not already in it).

## Clubs done (23)
Celtic, Rangers, Hearts (`heart-of-midlothian`), Aberdeen; Galatasaray, Fenerbahce, Besiktas; Club Brugge, Union SG, Anderlecht, Genk;
Olympiacos, PAOK, AEK Athens, Panathinaikos; Red Bull Salzburg, Rapid Wien; Basel; Copenhagen (`fc-kobenhavn`), Midtjylland;
Shakhtar Donetsk, Dynamo Kyiv; Slavia Prague.
Wikidata births were run for 13 clubs (Celtic, Rangers, Hearts, Aberdeen with part 2 of 2 not run, Galatasaray and Fenerbahce part 1 only,
Besiktas, Brugge, Union SG, Anderlecht, Genk). Olympiacos, PAOK, AEK, Panathinaikos, Salzburg, Rapid, Basel, Copenhagen, Midtjylland,
Shakhtar, Dynamo Kyiv, Slavia are placeholders only (queries not run: time ran out); their members already staged were reused.

## Dead sources
Trabzonspor (page prints sections Competitions/League table/Cup only, no squad), Sturm Graz (page: transfers, results, scorers only),
Young Boys (en page does not exist), Sparta Prague (en page does not exist).

## Clubs left
Trabzonspor, Sturm Graz, Young Boys, Sparta Prague (other-language wikis not tried), plus the 12 birth passes above.

## Next
1. Wikidata births (same query shape) for the 12 clubs above; then `staging.py dedupe` after the fold.
2. Trabzonspor/Sturm/YB/Sparta from tr/de/cs wikis.

## Fold (R-377, 2026-12-03)
- `incoming/R-377/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 580 new, 0 identical, 2 differing, 0 squads unioned
- `seasons/2025-26/squads.json`: 18 new, 0 identical, 5 differing, 5 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `dorgeles-nene-2002` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `victor-osimhen-1998` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `celtic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `dynamo-kyiv` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `paok-thessaloniki` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `rsc-anderlecht` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `union-saint-gilloise` differs from the top-level record (top-level kept, sources/notes merged)
