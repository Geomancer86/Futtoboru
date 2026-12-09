# R-257 research: squad age review and R-253 placeholder births (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-257`: 0 errors. `python tools/data/squad_age_check.py`: implausible 0 (placeholders are skipped by that tool). Sources through the fetch tool only: londonhearts.com match pages (Motherwell 1889-90, Clyde 1892-93), en.wikipedia.org (1896-97 Newcastle United, 1903-04 Bradford City, William Wilson disambiguation and defender page, 1956 South American Championship squads, 2006 UEFA Cup final, 2005 League Cup final, Francisco Las Heras), the staged events of each final, and the Wikidata SPARQL endpoint (exact label, footballer, birth, club list as GROUP_CONCAT; URLs under 2000 characters). No curl, no dead site.

## The 16 pulled squad entries
| Season, club | Pulled id | Decision |
|---|---|---|
| 1889-90 Motherwell | james-murray-1865 | Case (c). The Hearts match page prints James Murray; the id's only squad is this one; the 1884 birth (Jimmy Murray, Sheffield Wednesday/Distillery) made him 5. Correction restores born 1865 + placeholder; id back in the squad. |
| 1892-93 Clyde | bobby-templeton-1865-2 | The page prints **Robert** Templeton, not Bobby; Bobby (b. 1880) is a different man in other squads. New placeholder `robert-templeton-1865-2` (the old `robert-templeton-1865` was merged into Bobby, so a -2 id avoids the dedupe redirect). |
| 1896-97 Newcastle | george-adams-1865 | Case (c). Only squad of the id; Wikidata Q23071388 gives 1850-01-01 (Newcastle, Kilmarnock), a bare year start that makes him 46: not trusted. Restored to 1865 placeholder. |
| 1903-04 and 1904-05 Bradford City | willie-wilson-1865 | Page prints Willie Wilson (33 apps), Wikipedia "William Wilson (defender)" (South Shields, Newcastle, Bradford City 1903-05) states no birth. The 1894 man stays with Hearts. New placeholder `willie-wilson-1865-2`; 1904-05 rests on the page's 1903-05 span (flag). |
| 1956 Corinthians | luizinho-1865 | New `luizinho-1930` (1930-03-07: squads page printed, Wikidata Q2736176 with Corinthians agrees). |
| 1963 Bahia | russo-1915 | New placeholder `russo-bahia-1865`: Wikidata has no Russo with Bahia. |
| 1965 Independiente | vicente-de-la-mata-1918 | New `vicente-de-la-mata-1944` (Wikidata Q7925218, Independiente in club list). |
| 1965 Vasco | luisinho-1911 | New placeholder `luisinho-vasco-1865`: no Wikidata Luisinho with Vasco (the 1998 Vasco `luisinho-1865` is another man). |
| 1975 Union Espanola | francisco-las-heras-1914 | New `francisco-las-heras-1949` (1949-08-21, Wikipedia Francisco Las Heras: Union Espanola 1972-75, scored in the 1975 final second leg). No exact-label Wikidata row. |
| 1994-95 Airdrie | willie-mcculloch-1948 | New `willie-mcculloch-1973` (Wikidata Q8021674, Airdrieonians; 1948 man is the 1975 final man). |
| 2000 and 2002 Real Madrid | cesar-sanchez-1935 | (a) the staged `cesar-sanchez-1865` (spain; 2002 Champions League final) goes back in; born 1971-09-02 by Wikidata Q315043 with Real Madrid. Events: 2000 Intercontinental Cup and Super Cup, 2002 CL final and Super Cup. |
| 2002 Olimpia | pedro-benitez-1901 | New `pedro-benitez-1981` (Wikidata Q527737, Club Olimpia; Intercontinental Cup 2002). |
| 2003-04 and 2004-05 Porto | carlos-alberto-1865 | New `carlos-alberto-1984` (Wikidata Q723936, FC Porto; CL final 2004 scorer, Super Cup 2004 XI). The 1865 id is Carlos Alberto Torres of Santos and stays. |

## R-253 placeholders (born correction rows in `proposed/staging_corrections.json`)
Hleb 1981-05-01 (label Aliaksandr Hleb), Dani Alves 1983-05-06 (label Daniel Alves), Cristiano Ronaldo 1985-02-05 (the default truthy club list held only Al-Nassr; the full statement list `p:P54/ps:P54` holds Manchester United: this is why R-253 found no club), Park Ji-sung 1981-02-25 (label Park Ji-Sung), Matt Lawrence 1974-06-19 (label Matthew Lawrence, Millwall), Matthew Oakley 1977-08-17 (label Matt Oakley, Southampton), Oleguer 1980-02-02 (label Oleguer Presas, Barcelona), Kepa 1984-01-13 (the 2006 UEFA Cup final page links Kepa Blanco), Renato 1979-05-15 (link Renato, born 1979 = Renato Dirnei Florencio, Sevilla), Adriano 1984-10-26 (link Adriano, born 1984 = Adriano Correia Claro, Sevilla), Tiago 1981-05-02 (2005 League Cup final page links Tiago Mendes, Chelsea). Where the printed name is a short form, the identification is by the page's own link target, plus a club check in Wikidata.
Left as placeholders: Enzo Maresca (Wikidata Q317282 holds two conflicting births, 1980-02-10 and 1981-02-10); Eric Djemba-Djemba (no Wikidata row with the exact label and a Manchester United entry in two query forms).

## Notes
- Correction rows give `old` as the staged value; `confidence` rows follow. `corrections` applies them when the PM folds.
- Unsure: `luisinho-vasco-1865` and `russo-bahia-1865` stay placeholders; possible Wikidata labels with "Luis"/"Lemos" were not tried (no page names them).

## Next batch ideas
1. Copa Libertadores / Taca Brasil 1960s placeholders with Wikidata single-name lookups through pt.wikipedia article links.
2. Remaining 1865 placeholders named on pages that link a Wikipedia article (read the link target, then Wikidata with the club check).

## Fold (R-257, 2026-12-02)
- `incoming/R-257/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 28 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1889-90/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1892-93/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1896-97/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1903-04/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1904-05/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1956/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1963/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1965/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/1975/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/1994-95/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2000/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2002/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/2003-04/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2004-05/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1889-90/squads.json: `motherwell` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1892-93/squads.json: `clyde` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1896-97/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1903-04/squads.json: `bradford-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1904-05/squads.json: `bradford-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1956/squads.json: `sport-club-corinthians-paulista` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1963/squads.json: `esporte-clube-bahia` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `club-atletico-independiente` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1965/squads.json: `vasco-da-gama` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1975/squads.json: `union-espanola` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1994-95/squads.json: `airdrieonians` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2000/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2002/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2002/squads.json: `olimpia-asuncion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2003-04/squads.json: `futebol-clube-do-porto` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2004-05/squads.json: `futebol-clube-do-porto` differs from the top-level record (top-level kept, sources/notes merged)
