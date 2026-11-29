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
| none | **placeholder** | no evidence beyond a squad place (1-2 apps): in a League squad he is generated in the **tier 2-3 band** of his own line (RAT-02, below); in a cup-only squad he keeps the 3d6 attributes (mean about 10.5) |

   Caps count **by the end of 1888-89** (April 1889), not the career total. RAT-02 checked every tier 4-5 man against
   the England line-ups (England Football Online match pages 32-37 give the cap count after each match; Wikipedia for
   Wales caps, Trainer and B. Roberts). Tier 5 held: Dewhurst 9, P. Walters 11, Lindley 10, Forrest 10, Bambridge 18
   (Hunter on his Cup record). Five were one step high and went to 3: Brodie (2 caps by April 1889; the third later),
   Mason (2; the third in 1890), Clare (1: debut 2 Mar 1889; the other three 1892-94), Holmes (1: Apr 1888 only),
   B. Roberts WBA (2; the third in 1890). Unchanged on caps: Howarth 3, A. Walters 7, Moon 4, J. Goodall 4, H. Allen 4,
   Haworth 4, Hodgetts 3, Lofthouse 7, Arthur 7, Beverley 3 (1884), Cursham 8, Trainer 3, Bob Roberts (Bolton) 3+,
   Bassett 3, Watson 3, Bell 5; Southworth, A. Allen, Ross and Green stay 4 on goals (15+), not caps. Not re-verified
   by year (humans, RSSSF): Peden (Ireland), Forbes (Scotland), Bell and Watson (bios only).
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

## Placeholders in League squads (RAT-02)
A man with no `ratings` entry in one of the twelve League squads gets tier 2 or 3 (a seeded coin from his own fork
`player:<id>` then `placeholder`), no roles, key attributes of his line as in the table above (tier 2: 10-14, tier 3:
12-16, mean about 13). Reason: the generated mean (about 10.5) is far below a rated tier 3 (about 14), so a club with
gaps in the sources was dragged down for lack of evidence, not lack of ability. It is a documented default, not a
claim about the man (`RatingProfile.applyPlaceholder`, `DatabaseLoader`; `-Dfuttoboru.ratings=off` disables it too).
Cup-only squads are unchanged. A sourced `dribbling` value still wins.

RAT-02 newly rated (3): Frank Sugg (Everton, tier 1: 9 apps, no goal), Joe Davies (Everton, tier 3: first Wales cap 15 Apr
1889), Haydn Morley (Notts County copy, tier 2, same as his Derby entry). The rest are men with 1-2 apps and no source
beyond the season page (Derby 7, Notts 10, Stoke 10, Villa's Bob Thomas: 1 app on 2 Mar 1889): they stay placeholders.
FA Cup clubs: no season page gives apps for their men, so nothing more was rated.

## Counts (rated = sourced entry; placeholder = none)
| Club | Rated | Placeholder | Tiers 1 / 2 / 3 / 4 / 5 |
|---|---|---|---|
| Preston North End | 18 | 0 | 5 / 1 / 7 / 4 / 1 |
| Aston Villa | 18 | 1 | 6 / 1 / 7 / 3 / 1 |
| Wolverhampton Wanderers | 19 | 0 | 7 / 3 / 8 / 1 / 0 |
| Blackburn Rovers | 23 | 0 | 9 / 5 / 4 / 4 / 1 |
| Bolton Wanderers | 24 | 0 | 14 / 4 / 5 / 1 / 0 |
| West Bromwich Albion | 20 | 0 | 6 / 5 / 8 / 1 / 0 |
| Accrington | 22 | 0 | 11 / 4 / 5 / 2 / 0 |
| Everton | 35 | 0 | 24 / 5 / 5 / 1 / 0 |
| Burnley | 19 | 0 | 6 / 8 / 5 / 0 / 0 |
| Derby County | 20 | 7 | 7 / 10 / 3 / 0 / 0 |
| Notts County | 25 | 10 | 8 / 11 / 5 / 1 / 0 |
| Stoke | 22 | 10 | 10 / 6 / 6 / 0 / 0 |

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

The RAT-01 ranking above is one seed; the test uses a random seed per run, so places move by one or two. RAT-02 (tier
corrections plus the placeholder band), two runs: Preston 16.3 / 16.8 (1st), Villa 15.9 / 16.1 (2nd), Blackburn 15.9 / 15.9
(3rd), then WBA, Wolves, Notts County, Stoke and Accrington at 14.4-15.4 in changing order, Everton 13.9 / 14.1, Burnley
13.7-14.0, Derby 13.6-13.9, Bolton 13.0-13.5 (last in both runs: its eleven is mostly tier 1 on 14 reserves). Stoke is
4th-7th, **not** the lower half: individual tiers cannot see what made Stoke concede 97 (no defensive system, no
partnership data), so `SquadRatingsTests` no longer asserts Stoke in the lower half (RAT-02: it would be tuning to the real
table, D17). It still asserts Preston in the top three. Further movement needs new evidence per man (period match
reports read by a human), not a club factor.
