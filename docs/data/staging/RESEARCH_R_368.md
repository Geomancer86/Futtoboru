# R-368: UEFA 2026-27 qualifying rounds, play-offs and league phase so far (read 3 December 2026)

Sonnet lane, fetch tool only. Sources: English Wikipedia `2026–27_UEFA_{Champions,Europa,Conference}_League_qualifying` (Conference League also its two match subpages, `action=raw`), the three `..._league_phase` pages (`action=raw` for the match boxes, the rendered page for the table, because the raw page holds the table as a template), and club pages for the club records. The fetch tool returns a small-model summary of each slice, so every figure is `unverified`. No bot check or refusal met. Scratch files in `.scratch/` (untracked): ties and matches typed one leg per line and checked in code.

## Staged (`era/events.json`, 29 `press` news events, effects empty)
| Competition | Q1 | Q2 | Q3 | Play-off | Ties | League-phase matchdays played | Table event |
|---|---|---|---|---|---|---|---|
| Champions League | 14 | 14 | 10 | 7 | 45 | 5 of 8 (90 matches) | 25 Nov 2026, unfinished |
| Europa League | 6 | 9 | 13 | 12 | 40 | 5 of 8 (90 matches) | 26 Nov 2026, unfinished |
| Conference League | 26 | 49 (+2 byes) | 30 | 24 | 129 | 4 of 6 (72 matches) | 26 Nov 2026, unfinished |
214 ties with both legs; 252 league-phase matches. One event per round per competition (date = last leg of the round) and per matchday (date = last day of the matchday). Matchday 6 (Champions League 8-9 Dec, Europa League 10 Dec) and Conference League matchdays 5-6 (10 and 17 Dec) have no scores yet and are not staged. The Champions League has no preliminary round in 2026-27; the UEFA events of July-Dec 2026 were not staged before (grep of era/events.json).

## Code checks
- Ties (214): printed aggregate equals the sum of the legs (as a pair of scores); advancer is the aggregate winner or the shoot-out winner (leg 2 marked extra time); leg 1 hosted by the first-named club; legs in date order; scorer lists equal the goals on every leg. Two gaps are printed as such, nothing filled: Europa League 2Q Sheriff Tiraspol v Maccabi Tel Aviv leg 1 (5 goals, 4 scorers listed) and Conference League 3Q Brann v Apollon Limassol leg 2 (Brann 4 goals, 3 scorers listed). One typed aggregate (Kairat v Sutjeska) was a typing slip and corrected to the printed 4-1.
- League phase: every matchday has 18 matches and 36 distinct clubs; scorer lists equal the goals for all 252 matches. The printed current table of each competition (marked on the page as updated to the matches of 25 or 26 November) was recomputed from the staged results: 36 clubs, P W D L GF GA all equal, 0 mismatches, GF sum = GA sum (Champions League 338, Europa League 270, Conference League 204). The table events carry the table as printed and say UNFINISHED.

## Oddities (as printed)
- Venues of some Conference League legs are in other countries (Hungary, Poland, Bulgaria, Azerbaijan, Romania, Slovakia, Georgia) as the boxes print them; attendances 0 or very small where played behind closed doors.
- Champions League matchdays 2, 4 and 5 print Shakhtar Donetsk's home matches at "Stamford Bridge, London" (stated "as printed" in the event); not cross-checked.
- Dates as printed: Europa League matchday 2 (all 15 Oct) and Conference League matchday 1 (all 15 Oct) carry one date each; the Conference League page gives the matchday dates 15 Oct, 22 Oct, 5 Nov, 26 Nov, 10 Dec, 17 Dec.
- Club spellings vary between boxes ("NK Celje"/"Celje", "Hoffenheim"/"TSG Hoffenheim", "Sint-Truidense"/"Sint-Truiden", "Freiburg"/"SC Freiburg"); normalised to one form. Conference League 2Q and Europa League 2Q shoot-out scores are printed in leg-2 home order; the events state the winner first.
- The Conference League 2Q page prints "Tre Fiori" and "Inter Club d'Escaldes" with a bye (no matches); noted in the event text.

## Clubs
Reused (alias check `remaining_clubs.py --check` plus a name/nameHistory match against core + staging): madrid-fc (Real Madrid), athletic-club-de-madrid, fc-barcelona, fc-bayern-muenchen, internazionale-milano, ac-milan, steaua-bucuresti (FCSB), ferencvarosi-tc, gyori-eto-fc, sk-rapid-wien, fk-austria-wien, omonia-nicosia, riga-fc, fk-zalgiris-vilnius, rc-celta-de-vigo, afc-bournemouth, neftchi-baku, olympique-de-marseille, futebol-clube-do-porto, sporting-clube-de-portugal, lille-osc, msk-zilina, hjk-helsinki, fc-flora-tallinn, hamrun-spartans-fc, kf-vllaznia-shkoder, newton-heath, ardwick, royal-arsenal, and every other club by name. The checker's only hint for Dinamo City (`fc-zhenis`) is wrong: Dinamo City is the staged `sk-dinamo-tirana` (renamed 25 August 2023); name history proposed in `proposed/staging_corrections.json`.
New club records (9, with grounds and en + es histories): `atletic-club-d-escaldes`, `fc-santa-coloma`, `inter-club-d-escaldes` (Andorra, no ground printed), `fc-ballkani`, `kf-malisheva`, `fc-prishtina` (Kosovo), `fc-spaeri` (Georgia), `bfc-daugavpils` (Latvia), `us-mondorf-les-bains` (Luxembourg). 6 grounds: Fadil Vokrri Stadium (13,980), Theranda City Stadium (3,000 vs 1,500 printed, none staged), Liman Gegaj Stadium (1,800), Spaeri Stadium (2,500, opened 2018), Esplanādes stadions (700 vs 575, none staged), Stade John Grün (3,600). Kosovo, Andorra, Georgia, Albania, Latvia and Luxembourg slugs exist in core. No coordinates or opening years printed except Spaeri (2018). `nameHistory` only for Ballkani (Rinia from 1947); Prishtina's middle names have no printed years (notes only). Gibraltar (Lincoln Red Imps, Europa, St Joseph's) and Faroe clubs (KÍ, NSÍ, HB, Víkingur Gøta) have no slug: named in text only.
The page for "Daugavpils" needed two tries: `FK_Daugavpils` and `FC_Daugavpils` are 404, `Dinaburg_FC` and `FK_Daugava_Daugavpils` are dissolved clubs of the same city (not used), the club is `BFC_Daugavpils`. Mondorf: `FC_Mondorf-les-Bains` 404, page is `US_Mondorf-les-Bains`. Prishtina page read to character 100,000 of 198,847.

## Gaps and next
1. Matchday 6 and later (Champions/Europa League from 8-10 Dec; Conference League from 10 Dec) once played; the final league-phase tables and the January knockout play-offs.
2. Squads, grounds and coordinates of the Andorran, Kosovan and Georgian clubs (no ground printed for the Andorran three); Gibraltar and Faroe clubs need game country slugs before they can be staged.
3. Club records for 2026-27 qualifiers that are staged only under other-season data (check `kf-dukagjini`, `fc-drita`, `fc-hegelmann`, `fc-una-strassen` for seasons).

## Fold (R-368, 2026-12-03)
- `incoming/R-368/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
