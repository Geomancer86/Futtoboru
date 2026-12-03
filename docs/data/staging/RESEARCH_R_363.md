# R-363: UEFA 2025-26 league-phase match results

Sonnet lane, fetch tool only. Sources: the three English Wikipedia league phase pages (`index.php?title=2025–26_UEFA_Champions_League_league_phase`, `..._Europa_League_league_phase`, `..._Conference_League_league_phase`, `action=raw`, read in 100,000-character slices; no bot check or refusal met). The fetch tool returns a small-model summary of each slice, so every figure is `unverified`; text on the pages was treated as data. Events only (`incoming/R-363/era/events.json`, 22 `press` news events, effects empty, scope = the countries of the R-332 table event of the same competition); no people, clubs or squads. Scratch files (`.scratch/`, untracked).

## Staged
| Competition | Matchdays | Matches |
|---|---|---|
| Champions League | 8 | 144 |
| Europa League | 8 | 144 |
| Conference League | 6 | 108 |

One event per matchday, dated on the last match day of that matchday. Each match: date, venue, attendance, score, goals as printed. Knockout ties and finals were already staged (R-331/R-332) and not touched.

## Table check (staged R-332 table vs the table recomputed in code from these results; P, W, D, L, GF, GA, Pts per club)
- Champions League: 144 matches, 36 clubs, 0 mismatches.
- Europa League: 144 matches, 36 clubs, 0 mismatches. The only difference is a name: the R-332 table says "Malmö FF", the match boxes say "Malmö"; the figures are identical (8 P, 0-1-7, 4-15, 1 pt).
- Conference League: 108 matches, 36 clubs, 0 mismatches.
Neither side was changed.

## Gaps and notes
- Some scorer lists are incomplete or empty where the template prints none (goalless draws, or a side's goals not listed); they are written as printed, nothing filled. Champions League matchday 3: Galatasaray 3-1 Bodø/Glimt, only Osimhen 33 and Akgün 60 came through for the three Galatasaray goals. Conference League matchday 3: Crystal Palace 3-1 AZ, the read showed Lacroix 22 and Sarr 45+4 plus a stray minute 57 not attributed.
- Europa League matchdays 4-8 (and Champions League matchdays 6-8, Conference League matchdays 3-6) came with one date per matchday from the summary; the match dates inside a matchday were not individually verified for those slices.
- Venue names are as the summary printed them (for example "Bernabéu (stadium), Madrid" in Champions League matchday 1); some later boxes print the stadium without the city.
- Own goals are credited to the scoring side, as the page does.

## Clubs with no staged id (checked with `remaining_clubs.py --check`; staged ids reused: madrid-fc, athletic-club-de-madrid, athletic-club (Bilbao), fc-barcelona, fc-bayern-muenchen, internazionale-milano, ardwick, royal-arsenal, futebol-clube-do-porto, sporting-clube-de-portugal, steaua-bucuresti (FCSB), go-ahead-deventer, legia-warszawa, ferencvarosi-tc, lille-osc, malmo-ff, olympique-de-marseille, omonia-nicosia, sk-rapid-wien, rc-celta-de-vigo, hamrun-spartans-fc and the rest by name)
- Lincoln Red Imps (Gibraltar), Conference League: no staged id.
The alias checker also lists several same-name stems (Arsenal, Rangers, Celtic, Juventus, Liverpool); the intended clubs are the English/Scottish/Italian ones.

## Next
1. Qualifying and play-off rounds of the three UEFA competitions 2025-26 (not staged).
2. Scottish, Welsh, Irish and Northern Irish clubs' qualifying ties (R-331 not reached).

## Fold (R-363, 2026-12-03)
- `incoming/R-363/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 22 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
