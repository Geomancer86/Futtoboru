# RB3-NAT-CSUR: Copa America 1975-89 format details; Chile, Peru, Paraguay internationals 1965-72 and managers (D88)

Files (columns and confidence words as RB3-NAT-BRURU: `sourced` = two reads agree, `low` = one read or a conflict):
- `copa_america_1975-89_details_RB3-NAT-CSUR.csv` (46 rows: edition, item, detail, date, venue, city, confidence, sources, notes).
- `intl_matches_chi_per_par_1965-72_RB3-NAT-CSUR.csv` (195 rows, same columns as the BRURU match CSV; `coach` left empty).
- `intl_managers_chi_per_par_RB3-NAT-CSUR.csv` (67 rows, year granularity, BRURU columns).

## Sources
en and es Wikipedia edition pages 1975, 1979, 1983, 1987, 1989; RSSSF tables/75sa, 79sa, 83sa, 87safull. Matches: RSSSF chil-intres, peru-intres, para-intres; en Wikipedia Chile and Paraguay results (1960-1979); the BRURU Brazil and Uruguay CSVs and national-football-teams.com (Peru 1969-70) as second reads. Managers: en and es Wikipedia lists (Chile, Peru both; Paraguay es only, the en page does not exist).

## Copa America findings
- Holder bye: 1975 Uruguay, 1979 Peru, 1983 Paraguay, 1987 Uruguay (all sourced); 1989 none (no holder bye, Brazil host, two groups of 5, top two of each into a round-robin of four at the Maracana 12/14/16 July, no final).
- Groups: 1983 A Brazil/Argentina/Ecuador, B Peru/Colombia/Bolivia, C Uruguay/Chile/Venezuela, Paraguay bye; 1987 A Argentina/Peru/Ecuador, B Chile/Brazil/Venezuela, C Colombia/Bolivia/Paraguay, Uruguay bye (all sourced).
- Semi-final pairs: no read states a rule (no draw, no seeding). Pairs are a fixed bracket per edition (rows `semi-final-pairing`, low): 1975 Colombia-Uruguay, Brazil-Peru; 1979 Chile-Peru, Paraguay-Brazil; 1983 Uruguay-Peru, Brazil-Paraguay; 1987 Chile-Colombia, Uruguay-Argentina. Ties on points and goal difference went to a drawing of lots (1975 Brazil-Peru, 1983 Brazil-Paraguay per en and es).
- Final play-offs: 1975 Peru 1-0 Colombia, Caracas, 28 Oct (sourced); 1979 Paraguay 0-0 Chile aet, Buenos Aires, 11 Dec (en) or 12 Dec (RSSSF), Amalfitani per es (low); 1983 none (Uruguay won 3-1 on points over two legs).
- 1987 was hosted by Argentina (semi-finals Cordoba 8 July and Buenos Aires 9 July, final Monumental 12 July, sourced).

## Gaps and conflicts
- 1975 final leg 1: en 16 Oct, RSSSF 10 Oct. 1979 play-off 11 v 12 Dec. 1983 Brazil-Paraguay tie: lots (en, es) v away goals (RSSSF).
- Semi-final dates are en only (low); 1979 stadium names and the 1975 stadium of the play-off pair were not read.
- Peru: the en Wikipedia 1927-1979 page is cut off server side before 1965, so Peru rows are sourced only where the opponent's list agrees (30 of 68); the 38 low rows are RSSSF only (mostly friendlies). No venues beyond city for those. Peru 1965-06-06 v Uruguay: Peru list says Lima, BRURU marks the Uruguay row neutral.
- Chile: 13 Dec 1967 v Hungary is en only; 28 v 27 Aug 1968 v Mexico. Paraguay: 1966 v Mexico 0-7 (en, 11v11) v 0-4 (RSSSF); 14 Mar 1965 Guatemala 3-0 v 0-3; four date conflicts, see notes.
- Coach per match not found for any of the three; stadium missing in most Paraguay and some Chile rows.
- Managers: Paraguay all low (one read). Peru 1967 Calderon (en 1967, es 1966-67) and Cruzado 1986 low. Chile and Peru remaining rows sourced at year level only; day dates not found.

## For a code lane
- NAT-FMT-COPA: replace the placeholders of 1975/1979/1983 with the holder bye and the two-legged semi-finals and final with a play-off in 1975 and 1979 only; 1983 has no play-off; 1987 single host with a third-place match; 1989 final round of four, no final.
- Semi-final pairs: encode as a per-edition list, not a rule; mark `placeholder` as the rule is unsourced.
- Chile, Peru, Paraguay selection manager rows: use the manager CSV spells (Chile 1965-89, Peru 1965-89 caretakers flagged, Paraguay low); day dates inside years stay placeholders.
- Windows: Copa del Pacifico (Chile v Peru, Apr 1965, Aug 1968, Aug 1971), Copa Juan Pinto Duran, Copa Carlos Dittborn (Chile-Argentina), Copa Artigas, Taca Oswaldo Cruz 1968, Copa Chevallier Boutell 1971, Brazil Independence Cup Jun 1972 (Peru, Paraguay, Chile pools). Competition ids are proposals; opponents are lower-case English words.
