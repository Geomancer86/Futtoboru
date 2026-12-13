# RB3-ARG-REGALL: Torneo Regional entrants and interior Nacional places 1967-72 (outside Mendoza, Córdoba, Tucumán)

File: `regional_entrants_1967-72_RB3-ARG-REGALL.csv` (139 rows: Regional 119, Nacional 20). Mendoza, Córdoba and Tucumán clubs are left out (other lanes).
Sources read raw: RSSSF `argint67`..`argint72` (Ciullini; every tie and score) and es Wikipedia `Torneo_Regional_1967`..`1972` wikitext (participant tables with league and city; qualifier lists).
Two agreeing reads = `sourced`: RSSSF + es Wikipedia agree on every entrant list and every qualifier. The `ascensodelinterior` second read (REG67C) agrees on all qualifiers.

## Entrants per year (Regional / Nacional rows in the CSV)
1967 17/3 (four groups, knockout, losing finalists to the Promocional); 1968 18/1 (same, 4 groups); 1969 19/2 (3 stages, 4 groups plus a fifth-place round);
1970 18/3 (no groups: four knockout stages, 2 winners); 1971 22/7 (7 round-robin groups of 3-4, winner only); 1972 25/4 (3 groups of 8, repechage brackets, a 4th-place stage).

## Disagreements with the game (`season-1965/qualification.json`, `argentine-torneo-regional`)
| Year | Game | Source says | Fix |
|---|---|---|---|
| 1967 | GB has Policial, not Tesorieri | Both printed; RSSSF says Policial won a coin toss, but its 2nd stage shows Tesorieri (La Rioja) v Alianza (es wiki lists both) | add `americo-tesorieri-la-rioja` to GB, keep Policial (`low`) |
| 1968 | GB lacks Urquiza (Paraná); GC lacks Lafinur (San Luis) and Tiro y Gimnasia (Centenario, Neuquén) | all three played (Lafinur lost to Unión LR 2-3 agg; Tiro entered the 2nd stage) | add 3 clubs (Urquiza has no id) |
| 1969 | GC lacks Pacífico (Neuquén) and Juventud Unida (San Luis) | both played the 2nd stage; Pacífico lost the 3rd stage to Desamparados 3-4, 1-4 | add 2 clubs (Pacífico no id; use `juventud-unida-universitario-san-luis`) |
| 1969 | Olimpo sits in GD like the rest | printed only from the final stage (direct entry, route unprinted, `low`); Liga del Sur champion 1968 per staging, untested | mark Olimpo a direct entry to the final stage |
| 1970 | 2 edges (Gimnasia Jujuy, San Martín SJ) in groups GA/GB | no groups: 8 clubs in a 1st stage, +8 in the 2nd, +San Martín (SJ) and Rosario Puerto Belgrano in the 3rd, 4 clubs in the final stage | rebuild as a 4-stage bracket; 16 clubs missing (list in the CSV) |
| 1970 | Nacional FIXED has Talleres (Córdoba) and Kimberley | Talleres beat Belgrano 2-0, 1-0 (zone Córdoba tie), Kimberley fixed (RSSSF: "regional leagues performance") | Talleres is a PLAYOFF, not FIXED (Córdoba lane) |
| 1971 | GB lacks Unión (Santa Fe); GC lacks Petroleros de Huincul | both in the group tables (Unión 4 pts, Petroleros 0 pts) | add 2 clubs (Petroleros has no id) |
| 1972 | GB has 7 clubs | 8: Unión (Santa Fe) played the group and the 4th-place stage | add `club-atletico-union-santa-fe` |
| 1972 | no 4th-place stage | winners of the 3 groups go direct; the 4th Nacional place: Gimnasia (Mendoza, "more than 65% points in Nacional 1971") v All Boys, Unión (SF) v Central Norte (Salta), then the final Gimnasia 3-0 Unión (lost 2-4 away) | add a repechage final (code lane) |

No wrong group letters among the clubs the game does list (1967-69, 1971-72). No game-only clubs. Game clubs checked and correct: all other entries, including 1971 groups A-G and the 1972 groups.

## Routes, as printed
- Regional winner -> Nacional: 1967 Central Córdoba (SdE) (pens 3-2 v Guzmán), Chaco For Ever, San Lorenzo (MdP); 1968 Huracán (Ing. White); 1969 San Lorenzo (MdP), Desamparados (fifth place: coin toss v Olimpo, then Chaco 0-0, 3-2);
  1970 Gimnasia (Jujuy), San Martín (SJ) (pens v All Boys); 1971 seven group winners (Guaraní, Don Orione, Central Córdoba SdE, Juventud Antoniana on goal difference over Gimnasia Jujuy, Huracán CR, Huracán Ing. White); 1972 Desamparados, Mitre (Posadas), Independiente (Trelew) (pens 4-2 v All Boys).
- Fixed place (RSSSF "classified due to regional leagues performance"): Kimberley 1970-71, San Lorenzo (MdP) 1972 (`medium`: es wiki says plazas directas "a los equipos campeones" of the four leagues; the printed champions list is one read).
- Promocional 1967-68 (losing finalists): Alianza (SJ), Olimpo, Racing (Cba); 1968 Central Córdoba, Huracán Corrientes, San Lorenzo, San Martín (SJ).

## Gaps
- No page prints how a league picked its Regional entrant (champion, runner-up, a cup): every entrant route is "league representative, selection not printed". Not Mendoza-style Torneo de los 4 data found for Salta, Jujuy, Santiago, Chaco, Corrientes, Misiones, Santa Fe, Paraná, San Juan, San Luis, La Rioja, Catamarca, Bahía Blanca, MdP, Neuquén (league pages list champions only).
- Ties settled by tiebreaks not printed (1972 several second legs, e.g. Independiente v Huracán CR 4-4 agg, Central Norte v Unión); scores single-read (RSSSF).
- es wiki 1971 gives All Boys' league as "Liga Chaqueña" (slip); es wiki 1969 calls San Luis' club only "Juventud Unida".
- RSSSF 1967 contradiction (Policial/Tesorieri) and Tiro y Gimnasia's 1968 entry stage (2nd stage) rest on one read each.

## What a code lane should do
1. Add the 25 missing entries above (4 clubs have no id: Urquiza, Pacífico, Petroleros de Huincul, and Sol de Mayo/Lafinur/Tiro/Tesorieri exist only in staging).
2. Rebuild 1970 as a staged bracket and add the 1972 4th-place stage; mark Olimpo 1969 and Kimberley/San Lorenzo (MdP) fixed places as unproven in the notes.
