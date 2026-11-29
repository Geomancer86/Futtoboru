# Ratings 1888-89: a sourced tier and role notes per man (RAT-01, BOOK3PRO, 2026-11-29)

D39: squads are re-rated by hand, man by man, from sources; no club-level factor and nothing taken from the real table
(D17). Data: `ratings` on a squad entry in `gamedata/core/seasons/1888-89/squads.json`; code:
`system/generators/RatingProfile`, applied in `DatabaseLoader.loadSquads`. Evidence is the cited bios in
[`PLAYERS_1888-89.md`](PLAYERS_1888-89.md) (Wikipedia season and player pages, Everton Results; licences in
[`PLAYER_SOURCES.md`](PLAYER_SOURCES.md)); each rating's `source` names that file, the page and the facts used.

## Method
1. **Evidence per man**: international caps, FA Cup wins and Finals, 1888-89 League apps and goals (season pages),
   captaincy, and cited praise (nicknames and quotes only where a source gives them). The fan-love tiers and "Legacy"
   column of PLAYERS_1888-89.md are **not** used: they measure popularity or the future, not 1888 ability.
2. **Rating tier** (skill in August 1888, not fame):

| Tier | Meaning | Rule used |
|---|---|---|
| 5 | international star | 8+ caps by 1889 (Dewhurst, Lindley, Bambridge, P. Walters), or a cited all-time Cup record plus captaincy (Hunter), or the first professional international with three Cups by 1886 (Forrest) |
| 4 | regular international or club star | 3+ caps (first cap by 1889) and a first-teamer; or 15+ goals; or the star of a Cup Final with caps |
| 3 | solid first-teamer | 1-2 caps; or Cup winner or finalist; or ever-present, captain or first-choice keeper; or 10+ goals |
| 2 | squad player | regular starter (about 10+ apps), nothing more |
| 1 | reserve | bit-part player (a handful of apps), sourced only by the season page |
| none | **placeholder** | no evidence beyond a squad place: keeps the generated attributes (mean about 10.5, like a tier 1) |

   Caps are the career totals the bios cite with the first-cap year; the per-year count (RSSSF, with credit) was not
   re-checked for each man: that is the follow-up (RAT-02) and the reason a tier 4/5 on caps may be one step high.
3. **Role notes** only where a source says it ("hard-tackling", "6 ft 4 in", "quick, tricky", "prolific", a nickname
   such as Greyhound or Prince of Dribblers). The positions come from `positions` (E-01), not from the roles.
4. **Tier and role to attributes** (`RatingProfile`, scale 3-23): the **key** attributes of his line (the ones
   `TeamRatings.line` reads: keeper six, back tackling/marking/heading/strength/positioning/kicking, half back
   passing/tackling/teamwork/endurance/stamina/positioning, forward kicking/speed/acceleration/trick shots/one-twos/
   dexterity) are drawn inside the tier's key range, every other attribute inside the lower range; each role then adds
   +2 to +4 to its attributes (cap 23); dribbling is derived afterwards as before (a sourced squad value still wins).
   Every draw comes from the man's own fork (`player:<id>` then `rating`): the range is data, the number is not
   scripted (D17), and a new game with another seed gives another man inside the same range.

| Tier | Key attributes | Other attributes |
|---|---|---|
| 1 | 8-12 | 8-12 |
| 2 | 10-14 | 9-13 |
| 3 | 12-16 | 10-14 |
| 4 | 14-18 | 11-15 |
| 5 | 16-20 | 12-16 |

| Role | Lifts |
|---|---|
| fast-winger | speed, acceleration, dexterity |
| skilful-dribbler | dexterity, trick shots, one-twos, acceleration |
| prolific-scorer | kicking, long shots, heading, trick shots, positioning |
| clever-passer | passing, one-twos, perception, teamwork |
| tough-tackler | tackling, marking, strength, courage |
| tireless-runner | endurance, stamina, determination |
| commanding-centre-half | heading, positioning, leadership, jumping |
| long-kicker | kicking, strength, jumping |
| safe-goalkeeper | shot stopping, hand to hand, area control, area positioning |
| tall-goalkeeper | jumping, area control, punching, rushing out |
| captain-leader | leadership, concentration, determination, teamwork |

The tables are in `RatingProfile` (`TIERS`, `ROLES`); `tools/data/validate.py` keeps the same role ids (a pytest compares
them). A man without a `ratings` entry is unchanged (fallback: the 3d6 generation). `-Dfuttoboru.ratings=off` ignores
all ratings (to compare).

## Counts (rated = sourced entry; placeholder = none)
| Club | Rated | Placeholder | Tiers 1 / 2 / 3 / 4 / 5 |
|---|---|---|---|
| Preston North End | 18 | 0 | 5 / 1 / 6 / 5 / 1 |
| Aston Villa | 18 | 1 | 6 / 1 / 7 / 3 / 1 |
| Wolverhampton Wanderers | 19 | 0 | 7 / 3 / 6 / 3 / 0 |
| Blackburn Rovers | 23 | 0 | 9 / 5 / 4 / 4 / 1 |
| Bolton Wanderers | 24 | 0 | 14 / 4 / 5 / 1 / 0 |
| West Bromwich Albion | 20 | 0 | 6 / 5 / 7 / 2 / 0 |
| Accrington | 22 | 0 | 11 / 4 / 5 / 2 / 0 |
| Everton | 33 | 2 | 23 / 5 / 4 / 1 / 0 |
| Burnley | 19 | 0 | 6 / 8 / 5 / 0 / 0 |
| Derby County | 20 | 7 | 7 / 10 / 3 / 0 / 0 |
| Notts County | 24 | 11 | 8 / 10 / 5 / 1 / 0 |
| Stoke | 22 | 10 | 10 / 6 / 5 / 1 / 0 |

FA Cup clubs: only the notable men of PLAYERS_1888-89.md are rated (Old Carthusians 3: Wreford-Brown, P. and A. Walters;
Old Westminsters 1: Moon; Swifts: Bambridge; Nottingham Forest: Lindley; Linfield: Peden; Bootle: Watson; Crewe: Bell;
Sheffield Wednesday 2: Betts, Brayshaw; Walsall 2: Aldridge, A. Jones; Notts Rangers: Geary; Small Heath: Jenkyns). Every
other cup-club man is a placeholder; Pearson (Crewe), Charsley (Small Heath), Mumford (Wednesday) and
Allan (Sunderland Albion) have only post-1889 evidence and stay placeholders.

## Check (test `SquadRatingsTests`, fast tier)
Mean strength = `TeamStrength.overall` of each League club's best eleven (the formula `InstantMatchEngine` uses), one seed.
The real table is not an input; the test only compares the outcome with it.

| Rank | Generated squads (before) | | Sourced ratings (after) | |
|---|---|---|---|---|
| 1 | Notts County | 11.07 | Preston North End | 16.08 |
| 2 | Stoke | 10.84 | Blackburn Rovers | 15.97 |
| 3 | Bolton Wanderers | 10.69 | Aston Villa | 15.82 |
| 4 | Aston Villa | 10.61 | West Bromwich Albion | 15.35 |
| 5 | West Bromwich Albion | 10.60 | Wolverhampton Wanderers | 15.15 |
| 6 | Blackburn Rovers | 10.56 | Accrington | 14.61 |
| 7 | Wolverhampton Wanderers | 10.56 | Stoke | 14.16 |
| 8 | Burnley | 10.53 | Notts County | 13.81 |
| 9 | Derby County | 10.51 | Burnley | 13.74 |
| 10 | Everton | 10.46 | Everton | 13.48 |
| 11 | Accrington | 10.45 | Bolton Wanderers | 13.35 |
| 12 | Preston North End | 10.39 | Derby County | 12.75 |

Preston goes from 12th to 1st. Stoke goes from 2nd to 7th, **not** the bottom four: the sources rate Stoke's regulars
(Clare, Rowley, Shutt, Sayer, Underwood, McSkimming) like other clubs' regulars, and individual tiers cannot see what made
Stoke concede 97 (no defensive system, no partnership data). The test therefore asserts "lower half"; moving Stoke further
needs new evidence per man (RAT-02: RSSSF caps by year, period match reports via the British Newspaper Archive read by a
human), not a club factor. Rated men now average well above placeholders (a tier 3 key attribute averages 14 against 10.5),
so a club with many placeholders in its eleven (Derby, Notts County) is held down: the second pass should rate its
regulars first.
