# RP-ARG67B: second-source cross-read of RP-ARG67 formats (1967-72)

Source 2 = en Wikipedia season articles via WebFetch (small-model extraction; quotes are as returned). No Wikidata, no curl.

## Task 1: 1967 Metropolitano -> Nacional places
Answer: places 1-6 of each group of 11 (12 clubs) + 4 Regional winners = 16. RP-ARG67 "places 1-6" AGREES; its "3-6" label is the same
thing (1-2 also go to the semifinal and the Nacional).
Quotes (en.wikipedia 1967_Argentine_Primera_División): "The top two teams in each group would advance to the semifinals and qualify for
the Campeonato Nacional"; "the next four teams would qualify to the Campeonato Nacional"; "twelve qualified from the Metropolitano, and
four qualified from the Regional Tournament." Promocional = places 7-8 ("the next two teams") + "the four runners-up of Torneo Regional";
Reclasificatorio = places 9-11 ("the bottom three teams") + top 4 of Primera B, 10 clubs; 6 stay/promoted, 4 remain/relegated;
Unión (SF) and Deportivo Español relegated. Tie-break: not printed.

## Task 2/3: cross-read 1968-72 (en Wikipedia season articles; es Wikipedia/press not fetched)
Per-item statuses in proposed/arg_formats_crossread_RP-ARG67B.json. Counts (agrees/differs/adds/not_printed):
1967 5/0/0/1; 1968 3/2/0/2; 1969 4/1/0/1; 1970 4/0/1/1; 1971 1/0/2/1; 1972 4/0/0/2.
Differs (keep both): 1968 Promocional end date 1 Dec (RSSSF) vs 30 Nov (en wiki); 1968 promoted clubs (RP: Union SF + Moron from B; en wiki
infobox: Los Andes + Tigre promoted, Tigre also relegated: page inconsistent); 1969 Moron (en wiki intro "promoted" vs its own sections and
RSSSF "relegated": en wiki inconsistent, RSSSF stands).
Adds: 1970 Independiente over River on "goals for difference (43-42)"; 1971 relegations "reduced to two" from four planned, semifinal
Independiente 2-2 San Lorenzo decided on penalties 9-8.
Not printed by en wiki (no confirmation): how the interior clubs and the Metropolitano places qualified for the Nacional in 1968-72.
Tie-breaks: only goals-for/goal-difference notes (1969 semifinal 35-34, 1970 43-42); no general rule printed.

## Fold (RP-ARG67B, 2026-12-08)
- `incoming/RP-ARG67B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_formats_crossread_RP-ARG67B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
