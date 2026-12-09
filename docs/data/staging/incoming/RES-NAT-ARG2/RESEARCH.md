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
