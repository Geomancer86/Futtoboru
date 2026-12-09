# RB3-ARG67SQ2: the three clubs RB3-ARG67SQ left out (San Martin Mendoza 1967, Huracan Corrientes and Huracan Ingeniero White 1968)

## Sources
- **Line-ups:** historical-lineups.com PDFs "Futbol Argentino: Cronicas y Estadisticas - A.F.A. 1a Division" 1967 and 1968
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1967.pdf and .../1968.pdf, plain download, no bot check; text with pdftotext -layout,
  page columns split by the blank gutter). Line-ups found and parsed to exactly 11 men: San Martin (Mendoza) 1967 **15** (Nacional), Huracan (Ingeniero White)
  1968 **15**, Huracan (Corrientes) 1968 **14** (Promocional; the PDF's own table gives PJ 14). The 30 "no team header" line-ups RB3-ARG67SQ left out were
  these clubs' (header printed with a city in brackets). Squad = men printed in a line-up of the club that year, plus the bench goalkeeper (A.S.),
  suplentes (SUP.) and men printed as substitutes; starts per man are in each squad note.
- **Club roster pages of the same PDFs** (1967 p.164 San Martin; 1968 p.168 Huracan IW, p.172 Huracan Corrientes: "JUGADOR / PJ" lists) were used to settle
  spellings (Osvaldo LAMELZA = Osvaldo Jose Lamelza, Juan Peralta = Juan Humberto Peralta, Marcial A. Acosta = Marcial Acosta, Omar/Oscar Melis, "Oscar Noberto Correa", Giustini)
  and to check completeness: every roster man is staged (San Martin 23, Corrientes 24, IW 20 plus the two suplentes N. Miconi and A. Pericana with 0 PJ).
- **Births:** Wikidata SPARQL (query.wikidata.org through the fetch tool, full statements `p:P54/ps:P54`) for the club items Q603223 (San Martin de Mendoza) and
  Q5946339 (Huracan Corrientes); no 429. 47 rows, only one man in the 1967/68 window: Francisco Sa (Q677135, born 1945-10-25, Huracan (C) 1968, 12 apps on en Wikipedia
  `Francisco_Sa`, full name Francisco Pedro Manuel Sa, born Las Lomitas). He is the staged `francisco-sa-1945` (R-193), reused. Huracan (Ingeniero White) has no Wikidata item
  (wbsearchentities empty). All other men stay `placeholder` 1865.

## Files (incoming/RB3-ARG67SQ2)
- people.json: 63 new men, all placeholder 1865 (country argentina).
- seasons/1967/squads.json: `club-atletico-san-martin-mendoza` 23 men. seasons/1968/squads.json: `huracan-corrientes` 24, `club-huracan-ingeniero-white` 21.
- Club ids: `club-atletico-san-martin-mendoza` and `club-huracan-ingeniero-white` are staged on develop (ER66-06c); `huracan-corrientes` is staged on origin/research
  `incoming/RB3-ARG67F/clubs.json` (not yet on develop). The season-1965 pack squads of the two first clubs are generated fillers, never reused.
- Reused ids (5): `francisco-sa-1945` (Wikidata/en Wikipedia tie), and four men identical in printed full name AND region to an RB3-ARG67SQ man of a neighbouring club:
  `miguel-angel-guzman-1865`, `osvaldo-jose-lamelza-1865`, `mario-carmelo-herrera-1865` (all Independiente Rivadavia, Mendoza, 1968; San Martin Mendoza 1967) and
  `ausberto-gonzalez-1865` (Chaco For Ever 1967; Huracan Corrientes 1968). Those four ids live in origin/research `incoming/RB3-ARG67SQ`: fold RB3-ARG67SQ before this batch.
- No new ids collide with develop, research or incoming people, `ids.json` retired, or dedupe drop/keep ids (checked by script).

## Primera B 1967 / 1968
historical-lineups.com has **no** Primera B / Ascenso volume: its Argentina menu lists only the First Division season pages 1931-1989 (Campeonato Metropolitano and Nacional PDFs; the
1967 and 1968 season pages link no further PDFs), and the site notes Argentina is "on hold due to legal reasons". Step 2 therefore stops here, nothing staged for Primera B.

## Gaps
- Mid-season moves not dated (no `moves` rows). Positions, coaches (DT) and referees not staged. 1968 Huracan Corrientes roster PJ differ by one from line-up counts for Aparicio and Marcial Acosta.
- `A. Pericana` and `N. Miconi` are printed as unused suplentes with an initial only.

## Unsure id pairs (same normalised name, different id, no printed link; the PM decides `replaces`)
benito-emilio-valencia-1865-2 ~ benito-emilio-valencia-1865 (Atlanta 1968); hugo-alberto-rosales-1865-2 ~ hugo-alberto-rosales-1865 (Rosario Central 1967 annex);
antonio-aguirre-1865-2 ~ antonio-aguirre-1865 (staged elsewhere, club unknown); sergio-romero-1865 ~ sergio-romero-1987 (a different, later man);
bernabe-ferreyra-1865 ~ bernabe-ferreyra-1909 (a different, earlier man).

## Next ideas
1. Primera B 1967/68 squads from es.wikipedia annexes or RSSSF (no line-up PDFs exist on historical-lineups.com).
2. Births for the 1865 placeholders of these three clubs by exact name via es Wikipedia pages (most are not on Wikidata).
3. Dedupe pass of the 1967/68 Argentine placeholders across clubs for men who moved inside a year (San Martin Mendoza to Independiente Rivadavia, interior clubs).
