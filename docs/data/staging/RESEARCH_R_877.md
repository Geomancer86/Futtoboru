# R-877: Hespanha identity (A) and Rio + Sao Paulo 1956-1960 (B)

## A. Is the Paulista "Hespanha" of 1935-1940 the Santos club (Jabaquara)?

Finding: yes, by two pt Wikipedia pages that link the Paulista "Hespanha" to the Jabaquara article, one of them also naming the city. RSSSF Brasil does not say (it prints "Hespanha" with no city and never mentions Jabaquara). No source seen says it is a different club.

- pt Wikipedia, Campeonato Paulista de Futebol de 1939 (https://pt.wikipedia.org/wiki/Campeonato_Paulista_de_Futebol_de_1939): participants list reads "Hespanha (Santos)", and the Hespanha link (and the 8th-place line in the final table) points to "Jabaquara Atlético Clube" (https://pt.wikipedia.org/wiki/Jabaquara_Atlético_Clube).
- pt Wikipedia, Campeonato Paulista de Futebol de 1935 (LPF) (https://pt.wikipedia.org/wiki/Campeonato_Paulista_de_Futebol_de_1935_(LPF)): the participant "Hespanha" links to "Jabaquara_Atlético_Clube"; no city printed.
- pt Wikipedia, Jabaquara Atlético Clube: "anteriormente chamada Hespanha FBC"; "Estreou em competições profissionais no ano de 1927 no Campeonato Paulista" (LAF); runner-up 1934 (source labelled "Hespanha"); "Torneio Início Citadino de Santos: 1933 (como Hespanha)"; "Foi um dos clubes fundadores da FPF, em 1941"; name changed to Jabaquara "por conta de pressão política" (the page says 1942; the staged club record says 1943).
- RSSSF Brasil sp1935 and sp1939 (http://www.rsssfbrasil.com/tablessz/sp1935.htm, .../sp1939.htm): "4. Hespanha 11 12 4 3 5 19 28 -9" (1935), "8. Hespanha 14 20 5 4 11 28 46 -18" (1939); results print "Espanha"; no city, no Jabaquara. The 1936-1938 and 1940 pages and the 1936/1937/1938/1940 pt Wikipedia pages were not read (1937 pt page: 404 on the guessed title; 1936 is a disambiguation page).

Files to remap (`hespanha-sao-paulo` -> `jabaquara-atletico-clube-santos`), for the PM:
- Paulista LPF 1935-1940: `docs/data/league_table_{1935..1940}_sao-paulo-lpf.csv`, `docs/data/results_{1935..1940}_sao-paulo-lpf.csv`, `docs/data/staging/seasons/{1935..1940}/season.json` (participants).
- Supported by the club page alone (a single source: "Estreou ... em 1927 no Campeonato Paulista"; LAF, same club as the 1934 runner-up), so remap only if the PM accepts one page: `docs/data/league_table_{1927,1928,1929}_sao-paulo-laf.csv`, `docs/data/results_{1927,1928,1929}_sao-paulo-laf.csv`, `docs/data/staging/seasons/{1927,1928,1929}/season.json`.
- Then retire the record `hespanha-sao-paulo` in `docs/data/staging/clubs.json` (aliases/retired per the id rules) and fold its sources/notes into the Jabaquara record; mentions in `RESEARCH_R_867.md` and `RESEARCH_R_870.md` are prose only.
- Note: the pt 1939 page prints "Hespanha (Santos)", while the staged id is `hespanha-sao-paulo` with fullName "Hespanha (Sao Paulo)", which is the wrong city in any case.

## B. Rio de Janeiro and Sao Paulo 1956-1960

Sources: RSSSF Brasil state pages (rj1956..rj1960, sp1956..sp1958) for every row and table; pt Wikipedia season pages as cross-check (tables, champion, organiser, play-offs, participants with cities). Same competitions as 1955 (`campeonato-carioca-lfrj`, `campeonato-paulista-lpf-pro`); no page names another organiser (pt Wikipedia 1957 and 1958 name the Federacao Paulista de Futebol). `seasons/1956..1960/season.json` are in incoming, brazil only (1959 and 1960 list only the Rio edition; add the Sao Paulo edition when its files land).

**Left over (time limit): Sao Paulo 1959 and 1960.** RSSSF sp1959 was read (20 clubs; Palmeiras champions after a three-match play-off v Santos on 5, 7 and 10 Jan 1960 counted in their printed 41 games; Comercial (RP) vs Comercial (SP) both print; ids comercial-futebol-clube-ribeirao-preto and comercial-fc-sao-paulo) but not staged; sp1960 not read.

Rio (12 clubs, 132 rows each, two rounds, all club ids existing, no new clubs):
- 1956: Vasco champions; rows equal the printed table for all 12 clubs; pt Wikipedia table identical (its Flamengo GA 15 is a slip, GD 35 needs 25). Title match Vasco 2-1 Bangu 15 Dec is a normal row.
- 1957: Botafogo champions; rows equal the table for all 12. pt Wikipedia differs only on Canto do Rio GA (39; RSSSF table and rows 38), not adopted.
- 1958: Vasco, Flamengo and Botafogo level on 32; three-way play-off (20 Dec, 27 Dec, 3 Jan 1959: Vasco 2-0 Flamengo, Flamengo 2-1 Botafogo, Botafogo 1-0 Vasco) and a second round (10, 14, 17 Jan 1959: Vasco 2-1 Botafogo, Botafogo 2-2 Flamengo, Flamengo 1-1 Vasco), all six in `results_1958_rio-lfrj_playoff.csv` (not in the 22-game table; the table notes carry the play-off points RSSSF prints); Vasco champions. Rows equal the table for all 12. pt Wikipedia's play-off standings equal my six rows; it prints Fluminense GF 40 and Olaria GA 71 (RSSSF table and rows 41 and 72), not adopted.
- 1959: Fluminense champions; rows equal the table for all 12. Madureira 2-2 Sao Cristovao (20 Dec) was interrupted by rain and concluded 22 Dec (row dated 20 Dec, note). Botafogo v Bangu tie for 2nd place in the playoff file (23/26 Dec 4-1 after a rain suspension, 30 Dec 2-0). The 12 Dec Fluminense 2-0 Madureira "title match" the fetch listed is an ordinary row. pt Wikipedia table identical; it lists no play-off.
- 1960: America champions; rows equal the table for all 12; pt Wikipedia table identical.

Sao Paulo:
- 1956 (18 clubs, 300 rows): Torneio de Classificacao (153), Serie Azul (90 + the 3 Jan 1957 Santos 4-2 Sao Paulo play-off, which the printed 36 games count, so it is in the results file), Serie Branca (56). One printed table of 18 clubs. Table check: 13 of 18 equal; the other 5 are in the exceptions file (Portuguesa/Taubate from a 21 Nov row that the page prints as Taubate 2-2 Corinthians; Sao Paulo GA 46 v 49; Juventus GF 55 v 56; Sao Bento (SCS) GF 57 v 59). The printed Serie Azul table equals the rows for 8 of 10 clubs (Santos and Sao Paulo differ only by the play-off). pt Wikipedia (no table): champion, play-off 4-2 on 3 Jan 1957 counted, FPF organiser agree. Ferroviaria is read as `associacao-ferroviaria-de-esportes` (Araraquara) from its club record, not from the RSSSF page.
- 1957 (20 clubs, 371 rows): classification phase (190), a Botafogo-SP 4-1 Noroeste tie-break on 6 Oct that the printed final tables count (Botafogo 38, Noroeste 38 games), Serie Azul (90), Serie Branca (90). The league table is the printed final Azul and Branca tables, cumulative over both phases, in printed order (Sao Paulo champions although Corinthians has more cumulative points; the series ranking decides). Rows equal the table for all 20. pt Wikipedia gives series-only tables (Sao Paulo 30 pts in the series) and confirms the format, the play-off, the champion and cities (Botafogo = Ribeirao Preto, Ferroviaria = Araraquara). Existing ids `botafogo-futebol-clube-ribeirao-preto`, `club-athletico-ypiranga-sao-paulo`.
- 1958 (20 clubs, 380 rows): rows equal the table for all 20; Santos champions; Ypiranga relegated. pt Wikipedia prints a few different goal figures (Portuguesa GA 71 v 69, Noroeste GF 67 v 66, Botafogo-SP GA 55 v 53, Nacional GF 66 v 65, XV de Jau 43-74 v 42-76, Jabaquara GA 85 v 84); RSSSF's table equals its rows, so those are not adopted. Existing ids used from the pt Wikipedia participants links: Comercial = `comercial-futebol-clube-ribeirao-preto` (not `comercial-fc-sao-paulo`, the 1939-40 club), America-SP = `america-fc-sao-jose-do-rio-preto`.

No new clubs. Dates: RSSSF prints day and month; the year is the season year, or the next year for January-February rows (play-offs and series that end after New Year).

## Fold (R-877, 2026-12-06)
- `incoming/R-877/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
