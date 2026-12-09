# RP-ARG67: Argentina 1965-72 formats, 1967 Nacional, rosters, club tracks (partial, pushed mid-way)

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

## Not done yet (next push)
1971, 1972 formats and tables (RSSSF arg71, arg72), Metropolitano group matches, 1968-70 Nacional match lists (tables only here),
Primera C 1970 (arg3hist has no 1970), interior regional leagues (other lane), es Wikipedia cross-check of the qualification texts.

## Files
proposed/arg_1967_formats_RP-ARG67.json, results_1967_nacional_RP-ARG67.json, arg_rosters_1965_70_RP-ARG67.json,
arg_club_tracks_1965_70_RP-ARG67.json
