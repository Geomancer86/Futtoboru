# RB3-NAT-ARG4: Argentina national side 1981-89 (83 matches, D88)

Files: `internationals/argentina_lineups_1981-89.json` (83 matches, same record shape as RB3-NAT-ARG3: date, opponent, competition as printed, score Argentina first, coach, XI, substitutes with `replaces` and minute, `reads`, `status`/`subsStatus`), `people.json` (58 new men). No Wikidata. Match ids `nat-arg-<date>-<opponent slug>` (full slug, as ARG3).

## Sources and fetching
- **Main read (all 83):** albicelestes.com year index /1981/ to /1989/ (date, home/away, opponent, score, competition) plus one match page per game; plain GETs with `curl` (one client throughout), 3 s apart, all 200 (the pages redirect without a trailing slash: the slash form was used from the start, no URL was guessed). Each page prints the XI, substitutions with minute (in brackets after the man replaced), the coach, venue, goals, sometimes "Cards" and "Trivia", and a table with each man's club for that match. Footer cites El Gráfico, "South American Football International Line-Ups & Statistics 1902-2013", National Football Teams, Wikipedia. No referee, attendance or shirt numbers; opponent XI printed only on some pages and not staged.
- **Second read (12 matches):** en.wikipedia.org (same curl client, 3 s apart; page names taken from the links of the 1982 and 1986 World Cup articles): 1982 Group 3 (Belgium, Hungary, El Salvador), 1982 Group C (Italy, Brazil), 1986 Group A (South Korea, Italy, Bulgaria), 1986 knockout stage (Uruguay, England, Belgium) and 1986 final (West Germany).
- **No second read found:** the 1985 and 1989 qualifier stage (1985 only, see below), Copa América 1983/1987/1989, Nehru Cup, Bicentennial Gold Cup, all friendlies. RSSSF and es/en Copa América pages were not reached (no URL printed on a page read, none guessed).
- No site gave a 403 or a challenge. No Wikidata.

## Matches by year
1981: 4 · 1982: 10 · 1983: 8 · 1984: 14 · 1985: 12 · 1986: 10 · 1987: 7 · 1988: 7 · 1989: 11 (total 83). Coaches printed: Menotti (1981 and 1982 to the 1982 World Cup), Carlos Bilardo (from 1983).
- 1982 World Cup (5, first group stage Belgium/Hungary/El Salvador, second group Italy/Brazil); 1986 World Cup (7 through the final v West Germany 3:2).
- 1985 World Cup qualifiers (6, Group 1: Venezuela, Colombia, Peru, home and away). **There are no 1989 qualifier matches on the site: Argentina played none for 1990 (holders).** The 1985 list is as printed.
- Copa América: 1983 (4 group games v Ecuador and Brazil), 1987 (4 matches: Peru, Ecuador, Uruguay, Colombia,), 1989 (7: group stage, final round).
- Friendlies and tours (29 "Friendly"), plus: Gold Cup (Mundialito) Jan 1981 (2), Copa Dittborn 1983 (2), Copa Félix Bogado 1983 (2), Nehru Cup 1984 (5), Copa Newton and Copa Lipton 1984, Rosa Chevallier 1985 (2), Four Nations 1988 (2), Bicentennial Gold Cup 1988 (4). 1984-01-12 v Romania carries a Trivia line "RSSSF lists the opponent as Romania U-21" (kept in `triviaPrinted`).
- `competition` = page dateline after the date (e.g. "Copa América, Final Round"); `competitionIndexPrinted` = index word.

## Status (field `status` = XI; `subsStatus` = substitutions)
| status | XI matches | substitutions |
|---|---|---|
| sourced (two reads agree) | 12 | 12 |
| unverified (albicelestes only) | 71 | 71 |
| differs | 0 | 0 |

- XI compared by surname; the 12 World Cup matches agree on all 11 and on the set of substitutes who came on. Minute differences of one in three (1982-06-23 Díaz 66' vs 67'; 1982-07-02 Santamaría 65' vs 64'; 1986-06-05 Enrique 75' vs 74'), in `note`. The Wikipedia XI marks (cards or substitutions off) were not parsed to sub minutes; kept in `xiMinuteMarksPrinted`.
- 83 matches carry 913 XI places and 166 substitute appearances (1079). 4 matches print no substitution; 24 print "Cards", 14 "Trivia" (both stored as printed).

## Identity and linking (the ARG3 rule)
- 1079 appearances, 97 distinct printed men.
- **Linked: 660 appearances** (126 staged ids), only where the page prints the man's club for that match AND the club's squad for that period holds one man by that name (full name equal, else first and last word equal). Squads read: top-level `seasons/1981..1989/squads.json` and `seasons/1980-81..1989-90/squads.json` plus the HOLD batches RB3-ARG82/84/85SQ on research; a match in Jan-Jun looks at calendar year Y and season (Y-1)-Y, Jul-Dec at Y and Y-(Y+1). Basis in `linkBasis`. Where two staged ids with the same first and last name sit in a squad and exactly one ends `-<club>-<year>`, linked to it with the other in `alsoStagedAs` (3 appearances; fold merges the pair). Three or more candidates stay new.
- **New: 419 appearances** on 58 records `<name>-argentina-<year>` (year of first new appearance; one record per albicelestes player page, `born` 1865-01-01 placeholder, country argentina, source = player page). Reason per row in `newReason`: no staged squad for the club that year (all Napoli, Verona, Fiorentina 1981-86, Nantes, Flamengo, Real Madrid, Betis, Zaragoza, River/Newell's/Boca in years with no squad file, 1987-89 largely), club mapped to no staged club (Lecce, Murcia, Deportivo Mandiyú, Brest, Paris Saint-Germain, Sion, Elche, Banfield, Lazio...), or the club-season squad lacks him / holds several candidates (River Plate, Independiente, Argentinos, Vélez 1980s). Maradona (32 appearances, Argentinos Juniors/Boca/Barcelona/Napoli) is one new record `diego-maradona-argentina-1981` for this reason; the fold should link him to his own staged id.
- Name-only matching outside a printed club-season squad was not used. Spellings as printed.

## Gaps
- 71 matches one read. Priority second reads: Copa América 1983/1987/1989 and the 1985 qualifiers, Nehru and Bicentennial Gold Cup.
- Positions, shirt numbers, referee, attendance not printed; opponent sides not staged; venue as stadium and city; `homeAway` None = neutral or tournament.
- Squad coverage for 1987-89 on research is thin, so many 1987-89 men are new records.

## Fold (RB3-NAT-ARG4, 2026-12-09)
- `incoming/RB3-NAT-ARG4/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 58 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/nat_arg_lineups_1981_89_RB3-NAT-ARG4.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): line-ups stay a proposal (proposed/nat_arg_lineups_1981_89_RB3-NAT-ARG4.json); 58 new men into people.json (0 id clashes).
