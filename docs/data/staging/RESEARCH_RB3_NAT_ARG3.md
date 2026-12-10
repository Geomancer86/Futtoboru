# RB3-NAT-ARG3: Argentina national side 1973-80 (94 matches, D88)

Files: `internationals/argentina_lineups_1973-80.json` (94 matches: date, opponent, venue, competition as printed, score, coach, XI and substitutes per match), `people.json` (23 new men). No Wikidata used. No match list for 1973-80 was staged on develop or research (only `nat_arg_matches_1965_72_RES-NAT-ARG6572.json`), so the list here comes from the albicelestes.com year index pages /1973/ to /1980/ and the ids are minted in the NAT-ARG2 style.

## Sources
- **Main read (all 94):** albicelestes.com, year index (date, home/away, opponent, score, competition) plus one match page per game (plain GET with the default curl user agent, 3 s apart; one first attempt with Python's urllib got a 403 and was dropped, no retry with it). Each page prints the Argentina XI as links to player pages, substitutions with minute, the coach, venue, referee and attendance (some), and a table giving each man's club for that match. The page footer cites El Gráfico, "South American Football International Line-Ups & Statistics 1902-2013" and RSSSF. Shirt numbers and positions are not printed.
- **Second read (12 matches):** en.wikipedia.org tournament pages (line-ups with shirt numbers and substitution minutes): 1974 World Cup Group 4 (Poland, Italy, Haiti) and Group A (Netherlands, Brazil, East Germany); 1978 World Cup Group 1 (Hungary, Italy), Group B (Poland, Brazil, Peru) and the final page (Netherlands). Page URLs came from the links of the 1974 and 1978 World Cup articles.
- **No second read found:** 1978-06-06 v France (the Wikipedia block did not parse to 11 men and was not guessed). RSSSF match-detail pages for the Dittborn Cup, Copa América 1975 and 1979, Atlantic Cup and the friendlies were not reached (no URL printed on any page read, none guessed); es/en Wikipedia Copa América pages carried no line-ups in NAT-ARG2 and were not retried.
- Dead: the first Python urllib attempt on albicelestes (403, not retried with that client).

## Matches by year and what was printed
1973: 12 · 1974: 13 · 1975: 9 · 1976: 13 · 1977: 11 · 1978: 14 · 1979: 12 · 1980: 10 (total 94). Competitions as printed: friendlies, Copa Lipton, Copa Newton, Copa Carlos Dittborn, Copa Ramón Castilla, 1974 World Cup qualifiers (1973), the 1974 and 1978 World Cups (first and second group stage, final), Copa Hispanidad, Copa Cornelio Saavedra, Copa América 1975 and 1979 (group stage), Copa de México 1975, Copa del Atlántico 1976, 75th Anniversary of Real Madrid (22 Mar 1977, Iran, penalties), Copa Félix Bogado 1977, UNICEF Charity, "WC Anniversary" (22 May 1979 v Netherlands, 0-0, penalties 8-7), World XI (25 Jun 1979). `score_arg_first` is the index score, Argentina first (penalties as printed); `titlePrinted` is the page title (home side first, with extra time where printed).
- Coaches printed: Enrique Omar Sivori (10 matches, Feb-Oct 1973 incl. the qualifiers), Miguel Ignomiriello (Copa Lipton and Copa Newton, May 1973), Vladislao Cap (10, Apr-Jul 1974, World Cup 1974), Cesar Luis Menotti (72, from 12 Oct 1974 to Dec 1980).
- Match ids: `nat-arg-<date>-<opponent slug>` with the full opponent slug (west-germany, east-germany, united-states, ussr as printed, rest-of-the-world). The NAT-ARG2 ids keep only the first word of the opponent ("west", "soviet"); these do not.

## Status (field `status` = XI; `subsStatus` = substitutions)
| status | XI matches | substitutions |
|---|---|---|
| sourced (two reads agree) | 12 | 11 |
| unverified (albicelestes only) | 82 | 82 |
| differs | 0 | 1 |

- XI: Wikipedia and albicelestes agree on all 11 in the 12 World Cup matches with a second read (compared by surname).
- Substitutions: names agree in 11; in five of them the minute differs by one or two (1974-06-30 Brazil: Houseman 46' vs 72'; 1978-06-10 Italy Houseman 73' vs 72'; 1978-06-18 Brazil Villa 46' vs 48'; 1978-06-21 Peru Oviedo 86' vs 85' and Houseman 65' vs 64'), written in `note`.
- **differs:** 1978 final (nat-arg-1978-06-25-netherlands): albicelestes has Larrosa on for Ardiles 66' and Houseman for Ortiz 75'; the Wikipedia final page lists the whole bench (Baley, Alonso, Galván, Houseman 75', Larrosa) and its minute marks could not be read to a clean pair, so both reads are kept and not resolved.
- 82 matches rest on one read. The substitutes of a sourced XI are one read where the second read prints none.

## Identity and linking
- 1224 appearances (1034 in the XI, 190 as substitutes); 137 distinct men (one albicelestes player page = one man).
- **Linked: 1100 appearances** to 235 staged ids, only where the page prints the man's club for that match AND that club's squad for that calendar year holds one man of that name (full name equal, or first and last word equal). Squads read: `seasons/1973..1980/squads.json` on research (top-level staging) plus the RB3-ARG73..80SQ/SQR incoming batches (HOLD ones included). Printed club to club id map is in the script of this lane; Atlético Madrid → `athletic-club-de-madrid`, Racing Club → `racing-club-avellaneda`, Huracán → `club-atletico-huracan`, etc. Basis on each row (`linkBasis`).
- **Duplicate ids in one squad (important for the fold):** in many club-seasons (Chacarita 1973, River Plate 1973-78, Huracán, San Lorenzo...) the staged squad holds the same man twice: an older id (`enrique-wolff-1949`, `daniel-alberto-carnevali-1865`) and the club-season id (`enrique-ernesto-wolff-river-plate-buenos-aires-1973`). Rule used: exactly two candidates of the same first and last name and exactly one of them ending `-<club-id>-<year>` → link to the club-season id and list the other in `alsoStagedAs` (the fold should merge the pair). Three or more candidates, or two with no club-season id, stay unlinked and new.
- **New: 124 appearances** to 23 new records `<name>-argentina-<year>` (`people.json`, born 1865-01-01 placeholder, country argentina, source = his albicelestes player page). Reasons are in `newReason` per row: the club has no staged squad for the year (Atlético Madrid 1973, Nantes 1973, Racing Córdoba 1975, Atlético Ledesma 1975, Instituto 1975, Sevilla 1979), the printed club is mapped to no staged club (AFA as club, Las Palmas, Málaga, Sporting CP, Tottenham, Valencia where no squad), or the club squad of that year lacks him (Talleres 1973-74, San Lorenzo, Independiente, Banfield, Belgrano).
- Name-only matching was not used outside a printed club-season squad. A man linked in one year and new in another has two ids (one record per club-season is the staging convention).
- First/last split of new men: last word with particles (La Volpe, De ...); "Oscar Quiroga II" kept as last name "Quiroga II".
- Spellings are as printed (accents from the page); some printed names omit middle names, hence the first/last rule.

## Gaps
- 82 matches one read. Priority second reads: Copa América 1975 and 1979, the Dittborn and Atlantic cups, the 1977 and 1978 friendlies, the 1978-06-06 France match, the 1978 final subs.
- Positions and shirt numbers not printed (World Cup shirt numbers exist on the Wikipedia pages, not copied).
- 1977-03-22 Iran match is a Real Madrid 75th anniversary game printed as "(4)1:1(1)": whether it counts as a full international stays with the match-list lane.
- Opponent sides not staged. Venue is only printed as stadium and city (no country); home/away flag from the index (`homeAway`: None = neutral/tournament).

## Next
- Second reads for Copa América 1975/1979 and the Dittborn/Atlantic cups from RSSSF (URLs from a page read, not guessed).
- Births for the 23 new men from non-Wikidata pages (placeholders now); fold step to merge the `alsoStagedAs` pairs.

## Fold (RB3-NAT-ARG3, 2026-12-09)
- `incoming/RB3-NAT-ARG3/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 23 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/nat_arg_lineups_1973_80_RB3-NAT-ARG3.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): line-ups stay a proposal (proposed/nat_arg_lineups_1973_80_RB3-NAT-ARG3.json); 23 new men into people.json (0 id clashes); the alsoStagedAs pairs are NOT merged (identity rule: no join without a printed link).
