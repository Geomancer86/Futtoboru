# RB3-ARG77SQ: Primera Division 1977 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG71SQ (same method, same source family, same id scheme).

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1977"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1977.pdf; plain GET, no bot check; text with `pdftotext -enc UTF-8`).
  Every Metropolitano (23 clubs, 46 rounds, playoffs) and Nacional (32 clubs) match prints both XIs with full first names + surnames,
  substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- 1493 line-up blocks parsed with a club heading; 1491 have exactly 11 starters and are staged, 2 (Independiente, Ferro Carril Oeste) are garbled and skipped.
  Every man in `seasons/1977/squads.json` is a starter or a substitute who came on, with starts and sub appearances in the squad note.
- Clubs: 35 (the 23 Metropolitano clubs + 12 interior Nacional clubs). Ids from RB3-ARG77R / RB3-ARG77CL (all exist in clubs.json on research):
  `atletico-ledesma-libertador-general-san-martin`, `circulo-deportivo-mar-del-plata` (printed "CIRC. DEP. (Nicanor Otamendi)"; the 77R/77CL resolution is kept, the town may need a check),
  `los-andes-san-juan`, `sarmiento-resistencia`, `estudiantes-buenos-aires`, `club-sportivo-independiente-rivadavia`, `quilmes-cricket-club` (as in 77R), etc.
- BDFA (bdfa.com.ar): answers a plain GET (robots.txt Crawl-delay 10); club "historico" pages list names and matches only, birth dates sit on one page per player (10 s each): not mined.
- Wikidata SPARQL (per-club P54 query): answered once, then HTTP 429 with Retry-After 1000 s (honoured, not worked around); only All Boys was fetched.

## Counts
35 squads, 1070 entries (1070 distinct men: no man in two clubs). **765 new men** (all on the 1865 placeholder), **305 reused ids**
(63 exact name at the same club, 55 exact-prefix at the same club, 185 probable: same two-or-more first names + surname at another staged club, born 1865 placeholder or 1925-1962 in a South American country).
Reused ids come from the 1965-72 batches only (RB3-ARG73SQ had not landed).

## Method of identity (one man = one id)
As RB3-ARG71SQ: index of every staged person on develop and research (staging + all incoming folders, core, season packs), generated fillers, retired and dedupe-dropped ids excluded;
match on squashed surname + first-name tokens, same club first, then same full first names at another club (`probable`). One existing id never serves two 1977 clubs: the weaker match becomes a new man
(12 cases, kind `same-id-at-two-clubs` in the unsure file). A man printed twice at one club with prefix-compatible first names is one man. Initial-only first names are not matched.
All non-exact pairs: `proposed/unsure_pairs_RB3-ARG77SQ.json` (254 rows).

## Gaps
- **Births:** only 2 sourced (`proposed/staging_corrections.json`, Wikidata via All Boys query, applied false); 763 new men stay on the 1865 placeholder (country = argentina, nationality not printed).
- **Positions:** not staged (squad records hold club, players, notes only); the printed order (GK, back four, midfield, forwards) is in the PDF.
- Mixed-case printed names split as "first names + last token": Daniel Baglioni (Banfield), "Jair de Jesus Pereira" (Rosario Central, first name "JAIR de Jesus"). Mononym "RIVADENEIRA" (San Martin Tucuman) not staged.
- 2 garbled blocks skipped; bench men who never came on and coaches (DT) not staged. A match replayed after suspension counts its starts twice ("as printed").
- Circulo Deportivo (Otamendi) is staged under the 77R id `circulo-deportivo-mar-del-plata`.

## Unknown-person ids
234 reused ids exist only in origin/research incoming folders (RB3-ARG71SQ 109, ARG67SQ 55, ARG69SQ 55, ARG65SC 25, ARG67F 9, ARG66SQ 4, ARG67SQ2 2): list in `proposed/ids_not_on_develop_RB3-ARG77SQ.json`. "Unknown person" validator errors for them are expected until those fold.

## Next ideas
1. Births: Wikidata SPARQL per club once the 429 window passes (queries are in the lane scratch: club es-Wikipedia title -> P54 players, day precision), or BDFA player pages at 10 s each for the top-start men.
2. Same PDF method for 1975, 1976 and 1978-80 volumes (same upload folder), then fold with RB3-ARG73SQ for shared ids.
3. Club roster pages at the end of the PDF (full name, matches, previous club) for transfers and men missing from garbled blocks.
