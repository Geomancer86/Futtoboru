# RB3-ARG-TREG: Torneo Regional 1967-72

Scope checked first: develop staging already holds Regional ties 1969-72 (`results_<y>_argentina-regional_RB3-ARG69R.csv` from RSSSF), the qualifiers and champions of REG67/REG67B/REG67C (origin/research and branch b3/R-RB3-ARG-REG67C), and 1973+ Regional results. **Missing, now added:** every 1967 and 1968 Regional tie (no results file existed) and a format/entrants/qualifiers record per year. No Wikidata.

## Files
- `results_torneo_regional_1967-72.csv`: 68 rows, 1967 (33) and 1968 (35), staged results shape (`stage` regional-first/second/final-stage, `round` group-x-legN, venue empty because neither page prints venues, tie winner in `note`; confidence as `conf=` at the start of `note`). 1969-72 ties are not repeated (already staged, see the JSON `tiesStagedIn`).
- `torneo_regional_1967-72.json`: per year format, entrants (ids for 1967-68, printed names for 1969-72), Nacional and Promocional qualifiers with route.
- `proposed/new_clubs.json`: 3 `-ar-unresolved` clubs (Lafinur San Luis, Sportivo Urquiza Parana, Tiro y Gimnasia Centenario; the last two are the same ids REG67C proposes).

## Confidence
Rows: sourced 63, differs 4, unverified 1. Two reads each: RSSSF argint67/argint68 and the Ascenso del Interior "Torneo Regional" pages (13398, 13508). Pages were read through the fetch tool (small-model summaries).
Differs / flags:
- 1967 A final, 2nd leg: RSSSF 0-0 aet (its header 2-3 and penalty detail 0-2 are inconsistent), AdI 1-1 aet, penalties 2-0; winner Central Cordoba on both.
- 1967 B first round: both pages give Policial (Catamarca) the coin toss, but Tesorieri plays the second round vs Alianza (a reader says Tesorieri won). Winner unclear; both rows flagged.
- 1968 A second round Sarmiento (Catamarca) v San Martin (Tucuman): RSSSF 0-3 / 0-0, AdI 0-0 / 0-0 with no tie-break printed (a reader says 3-0). RSSSF values kept.
- 1968 Chubut preliminary Comferpet 6-1 Guillermo Brown: AdI only, no date, return leg "2-?": `unverified`, first leg only.
- RSSSF prints "Tesorieri (La Rioja)", while a staged `americo-tesorieri-catamarca` exists: `tesorieri-la-rioja` used, unsure pair.
- 1969-72 entrant lists and formats are one read (AdI) each; the ties and qualifiers match the staged RSSSF files (REG67C already lifted the qualifiers to sourced).

## Formats in one line
1967-68: 4 zones (A-D), 21 clubs, three knock-out rounds, two legs, zone winner to the Nacional, runner-up to the Promocional. 1969: 23 clubs in 4 zones, winners plus a Repechaje of the runners-up (5 places), no Promocional. 1970: 22 clubs, Cordoba and Mendoza zones plus 18 in four stages, two plazas directas (6 places). 1971: 7 groups, 4 plazas directas (11 places). 1972: 3 groups of 8 with winners/losers rounds plus a Repechaje, 4 direct entries (8 places).
Nacional places by year: 1967 4 (+4 Promocional), 1968 4 (+4), 1969 5, 1970 6, 1971 11, 1972 8.

## Gaps and next
- Venues are printed on neither 1967-68 page; the first-named club is treated as host.
- Entrants' league-champion link (the "regional league champion that qualified it") is only in REG67B/C for the leagues read; Santa Fe, Santiago, Salta 1968-69-71, Neuquen/Alto Valle still open.
- Next: es Wikipedia "Campeonato Nacional 1967/1968" as a third read of the qualifiers; the 1969-72 per-group entrant lists matched to club ids.

## Fold (RB3-ARG-TREG, 2026-12-09)
- `incoming/RB3-ARG-TREG/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/new_clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/torneo_regional_1967_72_RB3-ARG-TREG.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
