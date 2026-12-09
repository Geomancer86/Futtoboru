# R-366: UEFA 2025-26 qualifying phase and play-off round (July-August 2025)

Sonnet lane, fetch tool only. Sources (English Wikipedia, `action=raw`, no bot check or refusal met; text treated as data): `2025–26_UEFA_Champions_League_qualifying`, `2025–26_UEFA_Europa_League_qualifying`, `2025–26_UEFA_Conference_League_qualifying` plus its two transcluded match pages `..._(first_and_second_round_matches)` and `..._(third_and_play-off_round_matches)`. The fetch tool returns a small-model summary of each slice, so every figure is `unverified`. Events only (`incoming/R-366/era/events.json`, 12 `press` news events, effects empty, scope = the game-slug countries of the clubs in the round; Northern Ireland uses `ireland` as in core); no clubs, people or squads. Scratch files in `.scratch/` (untracked): ties typed one leg per line and checked in code.

## Staged (ties with both legs, every one)
| Competition | 1st qualifying | 2nd qualifying | 3rd qualifying | Play-off | Total |
|---|---|---|---|---|---|
| Champions League | 14 | 15 | 10 | 7 | 46 |
| Europa League | 8 | 8 | 13 | 12 | 41 |
| Conference League | 24 | 50 (+2 byes) | 30 | 24 | 128 |
No preliminary round exists in 2025-26 (the Champions League page starts at the first qualifying round). The champions and league paths sit in one event per round (path named in each tie). Event date = last leg date of the round. Each tie: both leg dates, venues, scores, extra time, shoot-out, scorers, attendance, referee, aggregate, advancing club.

British and Irish clubs in: Scotland (Rangers, Celtic, Aberdeen, Hibernian, Dundee United), Wales (The New Saints, Haverfordwest County, Penybont), Republic of Ireland (Shelbourne, Shamrock Rovers, St Patrick's Athletic), Northern Ireland (Linfield, Larne, Cliftonville, Dungannon Swifts), and Crystal Palace (UECL play-off v Fredrikstad, not in R-331).

## Code checks (all 215 ties)
- Each printed aggregate equals the sum of the two legs' scores: 0 mismatches.
- Advancing club is the aggregate winner, or the shoot-out winner when level (and the second leg is marked extra time): 0 inconsistencies.
- Both legs name the tie's two clubs, legs are in date order, leg 1 is hosted by the club listed first: 0 defects.
- Scorer minutes printed per leg equal the leg's goals: 0 mismatches (own goals counted as printed).

## Defects and oddities (as printed, nothing repaired)
- The reader omitted the Basel v Copenhagen play-off details at first; fetched with a second call.
- Summary tables of the Conference League third-qualifying/play-off page and the Champions League page list leg scores in tie-team order, not home order (Lugano v Celje summary "4-2, 0-5" against match boxes Lugano 0-5 Celje, Celje 2-4 Lugano). The match boxes were used; aggregates agree.
- Scorers not split by side in the read: Champions League 2Q Noah 1-2 Ferencváros (leg 1); Europa League 3Q Lincoln Red Imps 1-1 Noah (leg 1), Rijeka 1-2 Shelbourne (leg 1); Europa League play-off Lincoln Red Imps 0-4 Braga (leg 1). Stated in the event text.
- Own goals are listed under the side the page places them (the beneficiary) in some boxes; the text says "printed under".
- Behind-closed-doors and relocated legs have attendance 0 or a venue in another country (Hungary, Poland, Slovakia, Serbia, Romania, Portugal, Moldova); kept as printed. Moved to a neutral venue: Dinamo Minsk, Sutjeska, Torpedo-BelAZ, Urartu v Neman, Hapoel Be'er Sheva, Dynamo Kyiv, Shakhtar, Maccabi Tel Aviv and others.
- Odd leg dates as printed: Hamrun Spartans v Maccabi Tel Aviv leg 1 on 5 August while the other Europa League 3Q first legs are 6-7 August; Viking v Başakşehir leg 2 on 13 August; Larne v Auda leg 2 on 16 July. Kick-off times not staged.
- Shoot-out kicker lists are staged only where the read printed them (Celtic v Kairat, Rapid Wien v Dundee United, Neman Grodno v KÍ, Panathinaikos v Shakhtar, Anderlecht v Häcken, Levski v Hapoel, Arda v HJK, Lincoln v Noah, Wolfsberger v Omonia); Žalgiris v Hamrun, Kairat v Slovan Bratislava, AEK Larnaca v Partizan, Larne v Auda, Larne v Prishtina give the shoot-out score only.
- Spelling as printed: "Žalgiris" (Vilnius) against "Kauno Žalgiris"; "Paide" and "Paide Linnameeskond"; "Riga" is Riga FC (`riga-fc`); "Rabotnicki"/"Rabotnički".

## Clubs: staged ids reused / no staged id
Reused (alias check `remaining_clubs.py --check`): madrid-fc and the early-name clubs do not occur in these rounds; `steaua-bucuresti` (FCSB), `legia-warszawa`, `ferencvarosi-tc`, `sk-rapid-wien`, `fk-austria-wien`, `sparta-prague`, `fc-kobenhavn`, `red-star-belgrade`, `partizan-belgrade`, `dynamo-kyiv`, `fc-shakhtar-donetsk`, `omonia-nicosia`, `hamrun-spartans-fc`, `pfc-arda-1924-kardzhali`, `nk-olimpija-ljubljana`, `fk-partizani-tirana`, `fc-petrocub-hincesti`, `kf-vllaznia-shkoder`, `msk-zilina`, `hjk-helsinki`, `fc-flora-tallinn`, `fk-buducnost-podgorica`, `paide-linnameeskond`, `riga-fc`, `ogc-nice`, `fc-basel`, `1-fsv-mainz-05` and every other club by name.
No staged id: Atlètic Club d'Escaldes, Ballkani, Daugavpils (FK Daugavpils), Dinamo City, FC Santa Coloma, HB (Tórshavn; only `hb-koge` is staged, a different club), Inter Club d'Escaldes, KÍ (Klaksvík), Lincoln Red Imps (Gibraltar), Magpies (Gibraltar), Malisheva, NSÍ (Runavík), Prishtina, Spaeri, St Joseph's (Gibraltar), Víkingur Gøta.
Unsure (not tied): Košice (`fc-vss-kosice` is VSS Košice, not confirmed as the 2025-26 club); Dinamo City (the checker's only hint `fc-zhenis` is wrong).
Gibraltar and the Faroe Islands have no game country slug: their clubs are named in text only (the Gibraltar/Faroe ties are in the event notes, scope omits them). Andorra has a slug.

## Next
1. Qualifying-round club records for the unmatched clubs above (plus Gibraltar, Faroese, Andorran sides).
2. UEFA 2025-26 qualifying phases of the women's competitions are not read.
3. Domestic cup qualifiers into these rounds (Scottish, Welsh and Irish cup winners' routes) for the same clubs.

## Fold (R-366, 2026-12-03)
- `incoming/R-366/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
