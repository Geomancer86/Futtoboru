# RES-NAT-ARG2: Argentina national team in the AFA "Cronicas y Estadisticas" 1965-72

Answer: **the yearbooks do not carry a national-team chapter. All five fields are "not printed" for every year 1965-72**, with one exception (1970 p.3, below).

Method: each PDF saved once by WebFetch (historical-lineups.com/wp-content/uploads/2019/11/<year>.pdf, all 8 fetched, none refused), read with PyMuPDF. Two extraction passes (`get_text("text")` and `get_text("blocks")`; same engine, so this checks layout order only): identical for the one quoted passage. Whole text searched for: selec, mundial, sudamericano, eliminatoria, lipton, newton, chevallier, roca, copa america, convocad, concentraci, preparador, compromisos, internacionales, fecha suspendida, premio, cesi, exterior, europa, suplente/sustituc. Pages: 1965 69, 1966 84, 1967 172, 1968 178, 1969 168, 1970 163, 1971 179, 1972 179.

Each yearbook covers only the AFA Primera championships (tables, match cards, scorers, squads' appearances). Zero hits for "selec" in all eight years; the word "Lipton" appears only as a ground name (Cancha Lipton, Corrientes, 1968 pp.105/107); "Mundial" appears only once (1970 p.3).

## Per year, per field
Fields: (1) coach appointment/powers/staff/pay; (2) club release, camp days, rounds suspended; (3) match fees/premios; (4) eligibility/exiles; (5) matchday squad size and substitutes per international competition (Sudamericano 1967, WC qualifiers 1965/1969, Lipton/Newton/Roca/Chevallier Boutell).

| Year | (1) | (2) | (3) | (4) | (5) |
|---|---|---|---|---|---|
| 1965 | not printed | not printed | not printed | not printed | not printed |
| 1966 | not printed | not printed | not printed | not printed | not printed |
| 1967 | not printed | not printed | not printed | not printed | not printed |
| 1968 | not printed | not printed | not printed | not printed | not printed |
| 1969 | not printed | not printed | not printed | not printed | not printed |
| 1970 | not printed | see below (format only) | not printed | not printed | not printed |
| 1971 | not printed | not printed | not printed | not printed | not printed |
| 1972 | not printed | not printed | not printed | not printed | not printed |

### 1970 p.3, field (2), verbatim
"La realización del campeonato Mundial de México 1970 condicionó la forma de disputa de los campeonatos organizados por AFA. El Metropolitano se jugó por el sistema de todos contra todos, a una sola rueda, mientras que los clubes que jugaron el Nacional fueron agrupados en dos zonas."
Prints no release obligation, no camp days, no suspended round; it only links the World Cup to the league format. Not read further.

## Not national-team, noted so nobody reuses them
- 1966 p.38: "DT: Adolfo Alfredo Pedernera (interino), Néstor Rossi estaba en Europa con el equipo titular" (a club side's tour, not the Selección).
- 1968 p.105 substitution note is the league rule, not an international one (see RES-ARG-SUB68).

## Conflicts
The conflicts in RESEARCH_RES_NAT_ARG.md (Zubeldia pair vs trio, Lipton/Newton 1968) were left as they are: that file is not in the research branch this batch started from (only `internationals_1965-66.json` exists), so nothing was read from it or changed.

## Not reached
Other sources for the national side (AFA memorias, press, RSSSF, the es-wiki Selección pages) were out of scope. Squad size and substitutes per international competition, match fees, and the coach's powers need such a source.

## Priority question (WS PM): did the league stop for the 1965/1966/1969 windows?
(a) Printed statement: NOT PRINTED. No "se suspendio", "receso", "postergada por la Seleccion" text; the only suspension/postponement hits are single matches (1966 p.2 River "un partido postergado"; 1966 p.47 rain; 1969 p.32 ball not bouncing). Prose pp.2-3 of 1965, 1966, 1969 do not mention the World Cup or qualifiers.
(b) Printed round headers (Primera only; Primera B is not in these yearbooks), "N FECHA (date)":
- 1965 (p.2 prose: Libertadores Feb-Apr "no interfirio"): 15 = 4 jul (p.24), 16 = 11 jul (p.25), 17 = 18 jul (p.26), **18 = 12 sep (p.27)**, 19 = 19 sep (p.28). No round header dated August 1965.
- 1966: 16 = 19 jun (p.25), 17 = 26 jun (p.27), 18 = 3 jul (p.28), **19 = 17 jul (p.30)**, 20 = 24 jul (p.31), 21 = 31 jul (p.33). No round header dated 10 July; rounds are printed on 17 and 24 July (Argentina's World Cup days 13, 16, 19 July and QF 23 July are not mentioned in the book).
- 1969 Metropolitano: 21 = 22 jun (p.44), 22 = 29 jun (p.46). Nacional (p.55): 1 = 7 sep ("Se jugo el 5 de septiembre"), 2 = 14 sep. Between them, the Reclasificatorio (p.95) starts 10 aug (1 = 10 aug, 2 = 17 aug, 3 = 23 aug, 4 = 30 aug). No Metropolitano/Nacional round header dated July or August 1969.
Gaps are listed as printed, no conclusion drawn. (1966 p.19/20-31 round pages were not read for postponed July matches beyond header dates.)

## Fold (RES-NAT-ARG2, 2026-12-09)
- `incoming/RES-NAT-ARG2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/nat_arg_cronicas_1965_72_RES-NAT-ARG2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
