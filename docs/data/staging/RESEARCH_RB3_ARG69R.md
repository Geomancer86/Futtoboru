# RB3-ARG69R: Metropolitano and Nacional 1969-1972 (Argentina, first level) + the Regional qualifiers

## Sources
- https://www.rsssf.org/tablesa/arg69.html (Argentina First Level 1969, O. J. Gorgazzi / RSSSF, updated 7 Feb 2007)
- https://www.rsssf.org/tablesa/arg70.html, arg71.html, arg72.html (same author; arg72 updated 21 Dec 2006)
- https://www.rsssf.org/tablesa/argint69.html, argint70.html, argint71.html, argint72.html (Torneo Regional, Pablo Ciullini / RSSSF,
  updated 2013 / 2020; source printed: La Nacion)
All eight pages answered HTTP 200 to a plain GET (no bot check, no header tricks). The raw HTML was parsed with scripts (tags
stripped, entities decoded), not summaries; the scratch parsers live in `.scratch/` (untracked). Every score, date and venue
below is what the page prints. Confidence: high for the numbers (every table re-summed, see Verification); medium as a whole
because it is a single source per year (es Wikipedia / El Grafico not read).

## Files (this folder, naming and CSV shapes of RB3-ARG67R)
Results: `date,home_id,away_id,home_goals,away_goals,attendance,source,venue,stage,round,note` (venue = printed `[at X]`,
"at " dropped; attendance empty, RSSSF prints none for these rounds). Tables: `season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source`
(note = RSSSF status word + label; printed values, never overwritten by the re-sum).

| Year | Files (rows) |
|---|---|
| 1969 | metropolitano group A/B tables (11+11); results_metropolitano 242 (A 110, B 110, intergroup 22); _playoff 3 (2 semifinal legs/matches + final); petit table 4 / results 3; reclasificatorio step1 table 9 + step2 table 4 / results 78 (72 + 6); nacional table 18 / results 153; nacional_playoff 2 (2nd-place playoff, two legs); regional results 46 |
| 1970 | metropolitano table 21 / results 210; petit 4 / 6; reclasificatorio 7 / 42; reclasificatorio-primera 4 / 6; nacional-a/-b tables 10+10 / results 200 (A 90, B 90, intergroup 20); nacional_playoff 3 (2 semifinals + final); interior ("Mejor equipo del Interior") table 2 / results 2; regional results 36 |
| 1971 | metropolitano table 19 / results 342; nacional-a/-b tables 14+14 / results 196 (A 91, B 91 incl. the Boca walkover, intergroup 14); nacional_playoff 3; prelibertadores results 1; regional results 51 + 7 group tables (3,3,3,4,3,3,4) |
| 1972 | metropolitano table 18 / results 306; nacional-a/-b tables 13+13 / results 169 (A 78, B 78, intergroup 13); nacional_playoff 2 (semifinal + final); reclasificatorio table 6 / results 15; regional results 96 |

Regional results: `stage` = `regional-<page stage>` (first-stage, second-stage, third-stage, final-stage, group-winners,
winners-vs-losers, final-winners, ...), `round` = zone/group + leg (`group-2-leg1`, `zone-cordoba-leg2`), `venue` where printed.
`[3]1-0[2]` on the page is a shoot-out: stored as the 90/120-minute score plus note `penalties 3-2`. 1969/1970 qualifier ties
decided by toss of coin carry `*` and the note.

## Verification
Every Metropolitano/Nacional/Petit/Reclasificatorio/Interior table (20 tables) was re-summed from its result rows in Python
(P W D L GF GA Pts, 2 points a win, intergroup matches counted into both groups, awards applied as the page's `wp-lp` /
`lp-wp` says). 19 equal the printed table (the 3 with a page-explained deduction equal once it is applied); one differs, kept as printed with a row note:
- Printed deductions explained by the page: Platense 2 pts (1970 Nacional group A), Huracan (Bahia Blanca) 2 pts (1971 Nacional B),
  Banfield 21 pts (1972 Metropolitano; "36 would apply, 15 forgiven as it only won 21"). The re-sum matches once the deduction is applied.
- **Unexplained:** 1969 Nacional, Union (SF): printed 10 pts, results re-sum to 12 (W/D/L, GF, GA agree). No note on the page.
- 1971 Regional group tables (7): group 1 prints G=3 for three clubs that played 2 (W+D+L=2, only 3 matches printed); group 7 prints
  Estrella (Berisso) GA 8 but its six results give 9 (the page table does not balance: GF 37, GA 36). All else equal.
- The 1969, 1970 and 1972 Regional pages print no tables (knock-out ties), so there is nothing to re-sum there; match counts follow the page.

## Results in one line
- Metropolitano 1969: Chacarita Juniors champion, final 4-1 River (6 Jul, at Racing; River beat Boca on goals scored 35-34 after 0-0
  aet in the semifinal, Chacarita 1-0 Racing). Group tops Boca/Chacarita (A), Racing/River (B). Petit: Union (SF) to the Nacional.
- Nacional 1969: Boca Juniors 29 pts (18 clubs, one round); River and San Lorenzo tied on 27, 2nd place playoff River 1-0, 3-2.
- Reclasificatorio A 1969: step 1 (9 clubs; Banfield and Deportivo Moron tied 13 to the 2nd step), step 2 Banfield stays, Deportivo
  Moron relegated, Ferro Carril Oeste and San Telmo "2nd level".
- 1970: Independiente Metropolitano champion on goals scored (27 pts, tied with River; final-round win over Racing, ticket 34,503);
  Nacional Boca Juniors (final 2-1 Rosario Central aet, 23 Dec at River); Interior: Gimnasia y Esgrima (Mendoza) over Kimberley 1-1, 4-1.
  Reclasificatorio: Union (SF) and Lanus relegated; Reclasificatorio de Primera: Ferro promoted, Quilmes relegated.
- 1971: Independiente Metropolitano champion (50 pts; Los Andes and Platense relegated); Nacional Rosario Central (final 2-1 San Lorenzo,
  22 Dec; semifinal Independiente 2-2 San Lorenzo aet, penalties 6-7); Pre-Libertadores Independiente 1-0 San Lorenzo (29 Dec).
- 1972: San Lorenzo Metropolitano champion (49 pts) and Nacional champion (final 1-0 River aet, 17 Dec); Banfield and Lanus relegated
  via the Qualification Tournament (the page's combined-points table is not staged; it is a sum of two staged tables).

## Notes and special cases
- Abandoned matches are not rows; the replay or award is (as RB3-ARG67R): 1969 Union v Colon (awarded `wp-lp` to Union, pitch score 0-0 at
  abandonment) and Gimnasia v Estudiantes (continued 2-0); 1970 San Martin (T) v Chacarita (awarded `lp-wp` to Chacarita, pitch 0-1),
  Banfield v Kimberley (continued); 1972 Newell's v Huracan (awarded `lp-wp`, pitch 1-2), Banfield v Chacarita (replay), Gimnasia v
  Estudiantes reclasificatorio (continued 2-2). Awarded rows store the pitch goals and say so in `note`.
- 1971 Nacional group B, Boca Juniors v Huracan (BB): printed only as a note line "Boca Juniors won by walk over (1-0)". Stored as a
  1-0 row with empty date/round and Boca as home; the table re-sums with it.
- Printed typos read through: "Gimansia", "Gimnasia y Egrima M" (Mendoza), "abandonded", "San Lorenzo (Mar del Palta)"; "San Martin (GSM)" in the
  1969 Nacional results is San Martin (Mendoza) (the table says "(M)" and the re-sum only closes that way).
- Independiente (T) in the 1972 Nacional is Independiente (Trelew): the Regional page lists it as a qualifier, and it is `independiente-trelew-ar-unresolved`.
- 1971 arg71.html also prints Primera B, C and D tables; not staged (second level and below, out of this batch).
- Club ids: develop CSV ids for Metropolitano clubs (as ARG67R); staged `clubs.json` ids for Interior clubs (Talleres Cordoba, San Martin
  Mendoza/San Juan/Tucuman, Sportivo Desamparados `club-sportivo-desamparados`, Gimnasia de Mendoza/Jujuy, Kimberley, Central Cordoba SdE,
  Central Norte Salta, Chaco For Ever, Godoy Cruz, Estudiantes de Rio Cuarto, Belgrano, Mitre SdE, Patronato, Olimpo, San Lorenzo MdP
  `san-lorenzo-mar-del-plata-1965`). **Unresolved (no staged club), ids end `-ar-unresolved`** (51 distinct, 407 id uses; only 1971-72 Nacional rows and the Regional files carry them), the
  Regional-only clubs plus Huracan (Bahia Blanca), Huracan (Comodoro Rivadavia), Juventud Antoniana (Salta), Don Orione (Chaco),
  Guarani Antonio Franco (Misiones), Bartolome Mitre (Posadas), Independiente (Trelew), All Boys (La Pampa) (not the Buenos Aires
  `all-boys`), Cipolletti, Villa Congreso, J. M. Estrada, Rosario Puerto Belgrano... A pair fix (e.g. `unresolved` to a new staged club) is a PM job.
- `Talleres (Santa Cruz)` (1971 table) and `Talleres de Canadon Seco (Santa Cruz)` (results) are treated as one club (their group table re-sums);
  `Juventud Unida (San Luis)` (1969) and `Juventud Unida Universitario (San Luis)` (1972) are kept as two ids (not shown to be one club).

## Gaps
- Scorers, penalty-kick takers and the final line-ups, referees and ticket counts printed on the pages (finals, last-round deciders) are not in
  these files (tickets: 1969 final 64,441; 1969 Nacional decider 33,052; 1970 34,503; 1972 final 53,000).
- Venue is empty for league rounds where RSSSF prints no `[at]`. No attendances. Second source (es Wikipedia, El Grafico) not read.
- 1969 and 1970 Regional second-stage groups with no printed date show an empty date (`[unknown]` on the page).
- 1971 pages print the Top scorers; not staged (no table shape).

## Next ideas
1. Scorers, line-ups, referees and tickets of the finals and last-round deciders (arg69-arg72 and argint pages), plus the Top scorers lists.
2. Resolve the `-ar-unresolved` Regional clubs (Huracan BB/CR, Juventud Antoniana, Guarani A. Franco, Don Orione, Bartolome Mitre, Independiente
   Trelew, All Boys LP) against es Wikipedia / the Federacion regional pages, and stage them with grounds and places.
3. Reclasificatorio sources for the Primera B 1969-72 tables (the 2nd-level pages sitting next to these) as the feeder to the 1965 pack.

## Fold (RB3-ARG69R, 2026-12-09)
- `incoming/RB3-ARG69R/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
