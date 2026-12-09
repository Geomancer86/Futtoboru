# RB3-ARG85R: the 1985 Nacional and the first European-calendar Primera seasons 1985-86, 1986-87, 1987-88 (Argentina, first level) + the Regional / Interior qualifiers

## Sources
- https://www.rsssf.org/tablesa/arg85.html (Campeonato Nacional 1985; Gorgazzi / Roimiser, updated 2 Oct 2005), arg86.html (Primera 1985/86; Pablo Ciullini, 1 Jan 2005),
  arg87.html (1986/87; Roimiser / Ciullini, updated 7 Oct 2026), arg88.html (1987/88; updated 26 Feb 2026).
- https://www.rsssf.org/tablesa/argint85.html (Torneo Regional 1984/85, updated 8 Jan 2026), argint86.html (Torneo del Interior 1986, 8 Jan 2026), argint87.html (Interior 1986/87, 11 Jul 2013),
  argint88.html (Interior 1988, 11 Feb 2011). Only the first-level part and the interior tournaments are staged (the pages go on with second-level text elsewhere).
All eight pages answered HTTP 200 to a plain GET (no bot check, nothing circumvented). The raw HTML was decoded (windows-1252 / iso-8859-1), tags stripped and parsed with scripts, not summaries
(scratch parsers in `.scratch/`, untracked). Every score, date and venue is what the page prints. Page-footer contact details (emails) are not staged.
Confidence: high for the numbers (printed tables re-summed, see below), medium as a whole: one source per season; es Wikipedia / El Grafico not read.

## Season keys (naming)
Earlier batches used one calendar year per file (1981..1984). From 1985-86 the Primera runs July to June, so files are named **as RSSSF titles the page**: `1985` = Campeonato Nacional 1985 (Feb-Sep 1985, arg85),
`1985-86`, `1986-87`, `1987-88` = Primera (arg86, arg87, arg88). Regional/Interior files follow their own page title: `1984-85` = Torneo Regional 1984/85 (qualifying for the 1985 Nacional, Oct 1984 - Jan 1985),
`1986` = Torneo del Interior 1986 (Apr-Jun 1986; its winners went to the new Nacional B 1986/87), `1986-87` = Interior 1986/87, `1988` = Interior 1988. A qualifiers file is named by the season the clubs entered
(`qualifiers_1985_argentina-nacional`, `qualifiers_1986-87_argentina-nacional-b`, `..._1987-88_..`, `..._1988-89_..`). The `season` column inside every table/qualifier row is the same key.
Competition slugs: `argentina-nacional` (1985), `argentina-primera` (+ `-octogonal`, `-liguilla-pre-libertadores`, `-liguilla-clasificacion`, `_playoff` for the relegation match), `argentina-regional` (1984-85), `argentina-interior` (1986, 1986-87, 1988).

## Files (shapes of RB3-ARG81R)
Results `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note`; tables `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`;
`qualifiers_*` = `season,club_id,printed_name,route,source`; `relegation_table_*` = the 81R shape (`season,pos,club_id,pts_<y1>,pts_<y2>,pts_<y3>,pts_total,seasons_played,average,status,source`) plus, for the
two seasons where the page prints only the averages of the clubs in danger, the printed sums (`printed_points`, `printed_matches`, `average_computed`). New file: `club_names_1984-1988_argentina-interior.csv` (`club_id,printed_names,pages`:
every printed spelling folded into each Regional/Interior club id, so the identity decisions can be checked).
98 files: 15 results files (2,929 result rows), 75 table files (413 table rows), 3 relegation tables (25 rows), 4 qualifier files (29 rows), 1 club-names file (258 clubs).

| Season | Results | Tables |
|---|---|---|
| Nacional 1985 | 160: eight 4-club groups (12 matches each, rounds `1.1.1`..`1.2.3`), group-winners knockout (24), group-losers knockout (38), final (Argentinos Juniors 1-1 Velez, 3-4 pens, 28 Aug) and grand final (Velez 1-2 Argentinos Juniors, 4 Sep) | 8 group tables, **computed** (the page prints none) |
| Primera 1985-86 | 342 (19 clubs x 36; the page prints the table twice, equal) + Octogonal 15 + Liguilla pre-Libertadores 22 | printed table 19 + printed relegation averages 19 |
| Primera 1986-87 | 380 + relegation match 1 (Platense 2-0 Temperley, 6 May 1987) + Liguilla pre-Libertadores 14 | printed table 20 + 3 printed averages |
| Primera 1987-88 | 380 + relegation match 1 (Union (SF) 1-1 Racing (Cba.), 4-5 pens, 8 Jun 1988) + Liguilla pre-Libertadores 14 + Liguilla Clasificacion 19 | printed table 20 + 3 printed averages |
| Regional 1984-85 | 377 (24 zone groups/finals) | 18 printed tables, 89 rows |
| Interior 1986 | 253 (13 provinces; Mendoza prints only a table + the Reducido/final, Cordoba and Misiones only the qualification note) | 4 printed tables, 40 rows |
| Interior 1986-87 | 654 (first stage provinces, second stage zonal regions, final stage Zonal Noroeste/Sureste) | 21 printed tables, 109 rows |
| Interior 1988 | 298 (first, second and final stage of the two zonales) | 21 printed tables, 84 rows |

Stage names: league `league`; Nacional 1985 `group-a..h`, `group-winners`, `group-losers`, `final`, `grand-final` (rounds as printed: `1.1.1`.. `2.1`, `2.2`, `3`.., `5.1`, `5.2`, `9`, `10`);
knockouts `round-of-16` (the pages' "1/8 finals"), `quarterfinal`, `semifinal`, `final` with round `leg1`/`leg2`/`playoff`; Regional/Interior: `regional-first-stage`, `regional-zone-final` (the page's "Group N - Final"), `interior-provincial`
(1986), `interior-first-stage`, `interior-second-stage`, `interior-final-stage`; **round** there is a path `zonal/region-or-province/group/phase/roundN-or-legN` (e.g. `noroeste/litoral/group-a/round3`, `sureste/quarterfinals/leg2`, `buenos-aires/semifinals/leg2`),
for the Regional 1984-85 `group-1-a/round3` as in 81R. Penalty shoot-outs: score after 90/120 plus note `penalties h-a (home-away as printed)`; extra time `aet`.
Dates: the pages print `[Jul 6]` / `[Jan 19, 1986]` / `[Oct 14, Sun 1984]` (Nacional 1985: the round header `17 Feb`, with `(30 Mar)` for a match played on another day). The year is chosen by the printed weekday where there is one
(0 mismatches in arg86-88 and argint86-88; **one in argint85**: `[Dec 5, Sun]` printed on line 523, Dec 5 1984 was a Wednesday: kept as printed, the rows carry a note), otherwise by the season; Spanish month names (`Abr`, `Ago`) in arg85 are read as April and August.

## Verification
- Every printed table was re-summed from its result rows (2 points a win). **Primera 1985-86, 1986-87 and 1987-88: all 59 table rows equal the printed ones** (after the cases below), the 1985-86 relegation averages re-add exactly (sum, seasons, average,
  and the 1985-86 column equals the table). Nacional 1985: top two of each computed group = the 16 clubs of the group-winners round, the other 16 are the group-losers round (checked in the script, 0 exceptions).
- Rows that needed a decision, all kept as printed with the words in the row note: Primera 1986-87 River Plate 3-1 Temperley "Centurion (RP) Doping Awd 0-1" (stored as the awarded 0-1, played score in the note; the table agrees);
  Estudiantes (LP) v Boca "Abandoned at 39'" (Dec 1986) and its "Remaining 51'" played 5 Mar 1987 (0-3) are **one match** stored once under the replay date; Union (SF) v Talleres (Cba.) 1-1 "Abandoned at 77'. Continued on Apr 29" likewise;
  1987-88 Union (SF) v Newell's "Suspended in 37; continued on Apr 7" (0-0 then 0-2) once under 7 Apr, Union (SF) v Independiente "Suspended in 87; not continued" and Newell's v River Plate "Suspended in 85; not continued" keep the printed score;
  **Instituto v San Lorenzo (round 35, 8 May 1988)** is printed `abd`, "Abandoned before beginning because of incidents. Later awarded 0-1." and stored as 0-1; Instituto's printed 33 points are the 35 of the results minus the printed
  "Instituto: 2 points deducted" (note on the row). Round 12 of 1987-88 is printed "Round 12 (Postponed)" after round 13 (all 10 matches 11 Nov 1987): round kept as `12`, note says so.
  Primera 1985-86 Round 1 has Estudiantes (LP) etc. on a bye each round (19 clubs): bye lines are not rows. Printed tied positions (no number on the row) are written with the position of the row above and a note.
- Regional 1984-85: all 18 printed tables equal their results. Interior pages: **printed tables that disagree with their own results** (kept as printed, the row note gives results vs printed; no correction by inference):
  1986-87 Buenos Aires zona B (Villarino Gf 29/28) and C (Ferro Carril Oeste (Trenque Lauquen) Gf 18/19), Santa Fe zona B (El Expreso, Argentino (San Carlos Centro), Renato Cesarini: W/D/L and points), Noroeste Andina (San Martin (Mendoza) Gf/Ga),
  Noroeste Litoral (Alem (Obera) Ga, Huracan (Goya) Gf); 1988 Noroeste Litoral groups A and C (Sarmiento (Resistencia), Argentino (Firmat), Union (Ceres)), Noroeste Oeste second stage (Atletico Guemes (SdE), Tiro Federal (Belen)), Andina group B
  (Estudiantes (San Luis)). Interior 1986 Mendoza prints a table only ("see details Torneo Clasificatorio"): no result rows, rows noted "cannot re-sum".
  Suspended/continued: Interior 1986-87 Atl. Juventud Alianza (SJ) v San Martin (Mendoza) (printed twice, "Suspended; continued at Feb 25") is one match; `Suspended in N'; not continued` rows keep the printed score; Interior 1988 Juventud Antoniana v Atletico Ledesma "2-2 [Suspended in 85'; awarded 2-3]" is stored 2-3 with the played score in the note (the printed table agrees).
- `wp-lp` (Interior 1986 Salta, San Martin v Central Norte, no score printed) and `np-np` (Interior 1986-87 Ferrocarril Oeste (T. Lauquen) v Estudiantes (Olavarria)): goals empty, the token in the note. The Salta table re-sums only if `wp-lp` is
  a home win by points (2 points, no goals) and an away loss: that supports the reading "won points / lost points", home first (still not stated by the page).

## Results in one line
- Nacional 1985: **Argentinos Juniors** (group winners -> grand final v Velez Sarsfield, who had won the group-losers path; Argentinos won 1-2 in the grand final after losing the first final on penalties).
- 1985-86: **River Plate** (56 pts; champion in round 33 v Velez 3-0, line-ups, Ref. Vigliano; Francescoli 25 goals); Liguilla pre-Libertadores: **Boca Juniors** (won 4-1 at home after losing 0-2: goal difference 4-3 on aggregate); Libertadores 1986: River Plate and Argentinos Juniors (holder);
  Liguilla qualifiers include six interior clubs and Velez as Nacional 1985 runner-up. Octogonal (7 Apertura B clubs + Huracan): **Deportivo Italiano** promoted (final 1-0, 1-2, then 2-2 and 4-2 on penalties v Huracan, which is relegated). Chacarita Juniors relegated (19th, worst average 27.50).
- 1986-87: **Rosario Central** (49 pts; title in round 38 v Temperley 1-1, Palma pen 62'); relegated by averages: **Deportivo Italiano and Temperley** (Platense won the relegation match 2-0). Liguilla: **Independiente** (v Boca, 2-2 and 2-1). Libertadores 1987: Rosario Central and Independiente.
- 1987-88: **Newell's Old Boys** (55 pts; title in round 36 v Independiente 6-1); relegated: **Banfield and Union (SF)** (Racing (Cba.) won the relegation match on penalties). Liguilla pre-Libertadores: **San Lorenzo** (v Racing Club 2-0, 0-1, goal difference 2-1); Liguilla Clasificacion: **Platense** (beat Boca 2-1 in a playoff, 10 Jul 1988) -> next Liguilla.
- Nacional B arrives in 1986-87: the Interior 1986 winners of the 13 provinces (Deportivo Maipu, Atletico Concepcion, Central Norte, Mandiyu, Cipolletti, Ferro (General Pico), Douglas Haig, Central Cordoba (SdE), Belgrano (Cba.), Gimnasia (Jujuy), Chaco For Ever, Guarani A. Franco, Union (Villa Krause)) entered it;
  Interior 1986/87 promoted Atletico Tucuman (Zonal Noroeste) and Almirante Brown (Zonal Sureste), plus Quilmes (1B Metropolitana champion); Interior 1988: San Martin (Tucuman), Estacion Quequen (Necochea) and Talleres (Remedios de Escalada).

## Notes and identity decisions
- Club ids: staged ids first (e.g. `club-atletico-independiente`, `racing-club-avellaneda`, `gimnasia-y-esgrima-la-plata`, `deportivo-espanol-buenos-aires`, `deportivo-italiano-buenos-aires`, `banfield-athletic-club`, `club-atletico-tigre`, `altos-hornos-zapla` (81R used
  `altos-hornos-zapla-jujuy-ar-unresolved`: the staged id is the same club by name and province, a pair for the PM), `club-atletico-guemes` for Guemes of Santiago del Estero), then ids used by 81R/81CD (`racing-cordoba-1965`, `cipolletti`, `racing-trelew`, `independiente-neuquen`, `estudiantes-san-luis`, `kimberley-mar-del-plata`...), then `<printed name + town>-ar-unresolved` (slug as in ARG77R/81R).
  **283 distinct club ids** appear, of which **216 are `-ar-unresolved`**: 54 reuse ids from 81R/81CD and **162 are new to this batch**. Clubs of the Nacional/Liguilla pages with no staged club: Deportivo Armenio, Alianza Cutral Co, Circulo Deportivo (Mar del Plata), Huracan Las Heras (Mendoza), Concepcion FC (Tucuman), Ramon Santamarina (Tandil), Juventud Alianza (San Juan), Argentino (Firmat).
- Identity decisions (assumptions): abbreviations folded to the printed full form by letter-subsequence of the town (`SN` = San Nicolas, `Mza` = Mendoza, `SdE` = Santiago del Estero, `T.Lauquen` = Trenque Lauquen...), then eyeballed (`club_names_...csv` lists every spelling);
  "Atl. Juventud Alianza" / "Atletico de la Juventud Alianza" (San Juan) = one club; "Atletico Mitre" = "Mitre" (Santiago del Estero); "Atletico Ledesma (Jujuy / LGSM)" = one club (the 81R decision); "Estudiantes (Rio IV)" = Estudiantes (Rio Cuarto) (81R decision);
  "Argentinos del Sud / del Sur (Trelew)" = one club (a staged `argentino-del-sud` exists and may be the same: not merged); "Argentino (Marco/Marcos Juarez)"; "Ferro (General Pico)" = Ferro Carril Oeste (General Pico) (81R id);
  "Argentino (F)" in the Nacional 1985 = Argentino (Firmat) (the page's Regional lists Argentino (Firmat) as a qualifier); Estudiantes (RC) = Estudiantes (Rio Cuarto); "Atletico Cipolletti" = Cipolletti.
  **Concepcion Futbol Club (Tucuman)** (Liguilla 1986, `concepcion-futbol-club-tucuman-ar-unresolved`) and **Atletico Concepcion (Tucuman)** (Interior 1986, ARG77R/81R id) may be the same club: not merged (a pair for the PM).
  Bare names in the Interior 1986 page take the province section as the town (e.g. `Mitre` in Salta = `mitre-salta-ar-unresolved`, not the Santiago del Estero Mitre); in the other pages a bare name takes the one explicit town printed for it on the same page, otherwise
  it stays without a town (`almirante-brown-ar-unresolved` = the Zonal Sureste club, `atletico-mercedes-ar-unresolved`: the Region Bonaerense club of 1988, not the Corrientes one).
  Typos read through: "Atheltic", "Higgings", "Gimanasia", "Marco Juarez", "Alte.Brown".
- Liguilla and Octogonal pages print goal scorers (1985-86) and the line-ups/referee/tickets of the title deciders; not staged (no column).
- Primera B (second level) is not on these pages; the Octogonal clubs come from the Apertura B tournament (page arg86 only prints the knockout).

## Gaps
- Scorers of the Liguilla 1985-86 (printed in two columns that cannot be assigned to a side when only one team scored), top-scorer lists, line-ups/referees/tickets of the deciders (Nacional 1985 final has none printed; 1985-86 River-Velez, 1986-87 Rosario Central-Temperley, 1987-88 Newell's-Independiente), venues where RSSSF prints none, attendances.
- Nacional 1985 has no printed tables (computed, tie-breaks not printed; no deduction is printed); the Regional 1984/85 leagues behind the six "regional league performance" qualifiers (Zapla, Estudiantes (Rio Cuarto), Juventud Antoniana, Circulo Deportivo, San Martin (Tucuman), Huracan Las Heras) are not on these pages.
- Interior 1986: Mendoza (Torneo Clasificatorio) detail, Cordoba and Misiones leagues are only a qualification note; the 1986 and 1986-87 provincial leagues behind the zonal tournaments are only partly on the pages (the Regional/provincial leagues of Cordoba, Tucuman, Mendoza as leagues are not staged).
- Printed-table versus result discrepancies (lists above) are page inconsistencies; no second source to settle them. Second source (es Wikipedia, El Grafico, Solo Futbol) not read.
- The 1986-87 and 1987-88 pages print the promedios only for the clubs in danger (three lines), not the full table.

## Next ideas
1. Resolve the 162 new `-ar-unresolved` clubs (es Wikipedia / provincial federation pages) and the pairs above (Concepcion FC / Atletico Concepcion, Argentinos del Sud / argentino-del-sud, Altos Hornos Zapla ids); start with the Nacional 1985 guests (Circulo Deportivo, Huracan Las Heras, Ramon Santamarina, Juventud Alianza, Argentino (Firmat), Estudiantes (RC)) and the Nacional B entrants of 1986.
2. Primera 1988-89 and 1989-90 (arg89, arg90, argint89..) and the Nacional B / Primera B 1986-87 to 1987-88 second-level pages (arg87 "1986/87 second level" and "1987/88 (2nd level)" are linked from these pages), to complete the promotion/relegation links staged here.
3. Scorers, line-ups, referees and tickets of the deciders and the Liguilla 1985-86 goals from the same pages, and the Interior discrepancy rows against es Wikipedia / El Grafico.

## Fold (RB3-ARG85R, 2026-12-09)
- `incoming/RB3-ARG85R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
