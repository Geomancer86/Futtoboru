# RP-ARG67: Argentina 1965-72 formats, 1967 Nacional, tables, rosters, club tracks

Method: WebFetch extractions (small model summarises the page; verbatim quoting is refused), so every table was read from the
extraction; checks are arithmetic, not a second human read. No Wikidata, no curl, no dead URL retried.

## Sources fetched (all rsssf.org, all loaded)
arg65, arg66, arg67, arg68, arg69, arg70 (first level + lower levels on arg65), argint67..argint70 (Torneo Regional),
arg2-66..arg2-70 (second level), arg3hist (third level 1966-69). One WebSearch (snippet only) to find the argint URLs.
Dead/unused: none refused so far. Not found: any page printing Atlético Tucumán, Estudiantes (Río Cuarto) in 1965-70.

## Verification
- 1967 Nacional: the 120 matches (match list read in one extraction, table in the same page) were re-summed in Python: all 16 rows
  P W D L GF GA Pts equal the printed table. Verified.
- Reclasificatorio 1967 table appears on arg67 and arg2-67: identical. 1968 on arg68/arg2-68: identical. Primera A reclassification 1969
  (arg69/arg2-69) and 1970 (arg70/arg2-70): identical.
- Not re-readable / kept as printed: RSSSF prints no rule text for the Nacional; places per zone are table labels ("derived from labels").

## Findings that change the brief's assumptions (history decides)
1. 1967 Nacional (16 clubs) = 12 Metropolitano (places 1-6 of each of two groups of 11) + 4 Regional winners: San Martín (Mendoza),
   Central Córdoba (Santiago del Estero), Chaco For Ever, San Lorenzo (Mar del Plata). Newell's, Colón, Unión (SF) were NOT in the 1967
   Nacional (Newell's 9th in Group A, Colón 8th -> Promocional, Unión 9th in B -> relegated). Rosario Central WAS (3rd Group B, 4th in Nacional).
2. Talleres and Belgrano (Córdoba) did not play the 1967 Nacional or Regional as listed; Instituto played the 1967 Regional first stage
   (lost to Racing (Córdoba)). Belgrano: Nacional 1968 (via Regional). Talleres: Nacional 1969 and 1970 (Regional / regional league).
3. 1968 interior: San Martín (Tucumán), Belgrano (Córdoba), Independiente Rivadavia (Mendoza), Huracán (Bahía Blanca). 1969: 5 (list
   in formats). 1970: 6, four by "regional leagues performance" (Gimnasia Mendoza, Kimberley, San Martín T, Talleres), two by the Regional
   (Gimnasia Jujuy, San Martín San Juan).
4. Primera A sizes: 1965 18; 1966 20; 1967-69 22 (Metropolitano A+B); 1970 21.

## 1971-72 (added)
arg71, arg72 (first level) and argint71, argint72 (Regional qualifiers) fetched. 1971: 28-club Nacional (17 Metropolitano + 11 interior:
7 Regional group winners + 4 by regional league performance). 1972: 26 clubs (18 Metropolitano + 8 interior: 4 league performance,
4 Torneo Regional; Gimnasia y Esgrima (Mendoza) via a 4th-place final stage because it earned over 65% of the points in the 1971 Nacional).
RSSSF prints no rule text for Metropolitano places into the Nacional in 1971-72: "all Metropolitano clubs" is derived from the group lists.
1970 interior qualifiers were chosen "due to regional leagues performance" (4) and "Regional tournament" (2) per argint70.

## Not done (open)
Match lists of Metropolitano and of Nacional 1968-72 (tables only), Primera B 1972, Primera C 1970-72 (1971 order only), es Wikipedia
cross-check of rule text, the interior regional leagues (lane RP-ARG65REG). Club tracks do not yet list the Regional entries of
Gimnasia y Esgrima (Jujuy) 1967-69/Racing (Córdoba)/Instituto beyond 1967 and 1968-70 non-qualifying rounds (only qualifiers are tracked).
Atlético Tucumán, Estudiantes (Río Cuarto), Instituto (after 1967) are printed nowhere in the pages read.

## Files
proposed/arg_1967_formats_RP-ARG67.json (1967-72), results_1967_nacional_RP-ARG67.json, results_tables_1968_72_RP-ARG67.json,
arg_rosters_1965_72_RP-ARG67.json, arg_club_tracks_1965_72_RP-ARG67.json

## Fold (RP-ARG67, 2026-12-08)
- `incoming/RP-ARG67/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_1967_formats_RP-ARG67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/arg_club_tracks_1965_72_RP-ARG67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/arg_rosters_1965_72_RP-ARG67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/results_1967_nacional_RP-ARG67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/results_tables_1968_72_RP-ARG67.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
