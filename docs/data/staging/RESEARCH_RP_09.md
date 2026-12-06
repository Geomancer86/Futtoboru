# RP-09: Argentina Primera 1966 squads (batch 1: Boca Juniors only)

Sources tried:
- StatsCrew (`stats/t-BOCJU/y-1965` and `y-1966`, `roster/t-BOCJU/y-1966`): the pages exist but have no rows (empty tables, "looking for more information"). Dead for Argentina.
- es Wikipedia "Campeonato de Primera División 1966 (Argentina)": table, scorers, no squads, no club-season pages. No `Club ... en 1966` pages.
- Historia de Boca (historiadeboca.com.ar): per-season "Plantel" table (Partidos, Goles, Suplencias per man) plus one player page per man with full birth date, birthplace and position. Used for Boca.
- Pasión Granate (pasiongranate.com.ar/campeonato-de-primera-a-1966/): Lanús 1966 PJ and goals for 25 men, but no birth dates and no per-man pages seen, so not staged (a man cannot be matched or created without a printed full birth date).

## Clubs done
- boca-juniors (1966): 22 men / 22 evidence rows / 18 positions / 13 new people (births printed) / 9 reused ids.
  The Plantel table lists 35 men; the 13 with 1 to 4 league apps were not staged (one player page fetch each; time). Evidence is the Plantel table's Partidos and Goles; the page does not say whether Partidos include substitute appearances (Suplencias is a separate column), cup apps null.

## Matching
- Reused on exact name (or nickname/short form, same surname) AND the same full birth date: Antonio Roma, Carmelo Simeone, Silvio Marzolini, Alcides (Vicente) Silveira, Alfredo (Hugo) Rojas, Alberto (Mario) González `alberto-gonzalez-1941` (not the 1922 man), Antonio (Ubaldo) Rattín, Norberto Menéndez, César Luis Menotti. Short-form reuses (printed full name has a middle name): Silveira, Rojas, González, Rattín.
- Not reused: `ruben-magdalena-1865` and `angel-clemente-rojas-1865` carry the same birth dates as the Historia de Boca pages but are 1865 placeholder ids; new `ruben-alfredo-magdalena-1942` and `angel-clemente-rojas-1944` made; run `placeholder_born_dupes.py` at fold, both are certain pairs.
- `federico-sacchi-1936` (born 1936-08-09) vs Historia de Boca Federico Jorge Sacchi 1936-09-04 (same year, day/month look swapped): not merged on a differing date; new `federico-jorge-sacchi-1936`. Probably one man; a correction decides.
- Two Rojas at Boca (Alfredo Hugo, Angel Clemente) differ in first names, both staged.

## Positions
Printed in Spanish on the player page: Arquero goalkeeper, Marcador defender, Volante/Mediocampista midfielder, Delantero/Puntero/Centrodelantero forward. Men with two roles ("Marcador Central y Volante", "Puntero Izquierdo y volante", "Volante y Marcador Central", "Volante Derecho y Central") are not written (4). Confidence low; it is a career position.

## Clubs left
All other 19 Primera 1966 clubs and all 20 (18) of 1965. Lanús has PJ/goals (Pasión Granate) but needs births per man (e.g. a club history site or es Wikipedia articles). Other clubs likely have the same campaign pages as Pasión Granate (Lanús) or Historia de Boca; the missing piece everywhere is the birth date.

## Fold (RP-09, 2026-12-06)
- `incoming/RP-09/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/evidence_RP-09.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/positions_RP-09.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1966/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1966/squads.json: `boca-juniors` differs from the top-level record (top-level kept, sources/notes merged)
