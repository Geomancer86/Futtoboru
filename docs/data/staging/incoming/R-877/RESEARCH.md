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

(Part B notes follow.)
