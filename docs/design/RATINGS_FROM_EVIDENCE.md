# Ratings from evidence (RATINGS-D, D61 foundation track F2, design only)

Status: proposal for the producer. No code or data changes. Question answered: how is a real man's rating for one
season **built from sourced evidence instead of invented**, for every pack, not by hand per man as 1888-89 was (RAT-01).

## 1. What the game has today

| Piece | Where | Notes |
|---|---|---|
| 3-23 attributes, about 35 | `data/Player.java` | physical (acceleration, dexterity, endurance, jumping, stamina, strength, speed); mental (concentration, courage, determination, leadership, perception, positioning, teamwork); technical (passing, kicking, longShots, trickShots, heading, oneTwos, freeKicks, cornerKicks, penaltyKicks, throwIns, marking, tackling); keeper (shotStopping, areaControl, punching, handToHand, rushingOut, areaPositioning) |
| Derived, not trainable | `PlayerAttributeGenerator.deriveDribbling`, `deriveFootballIq` | dribbling = dexterity 35 / trickShots 25 / acceleration 25 / speed 15; footballIq = perception 35 / positioning 25 / teamwork 20 / concentration 20. A squad entry may carry a sourced value (`dribbling`, `footballIq`, with `confidence`) which wins. |
| Generator (invented) | `PlayerAttributeGenerator` | 3d6 per attribute (mean 10.5) plus a small age step (-2 under 18 ... +2 at 26-28 ... -2 over 38), nationality, region. Seeded per man, so a man is stable across a game. |
| Sourced rating (RAT-01, D39) | squad entry `ratings` in `gamedata/core/seasons/1888-89/squads.json`; `system/generators/RatingProfile`; method in `docs/data/history/RATINGS_1888-89.md` | `{tier 1-5, roles[], source}` per man. Key attributes of his line drawn inside the tier range (1: 8-12, 2: 10-14, 3: 12-16, 4: 14-18, 5: 16-20), others 3 to 4 lower, roles add +2..+4. The draw is seeded from the man's own fork, the range is data (D17). |
| Placeholder (RAT-02) | `RatingProfile.applyPlaceholder` | League man with no entry: tier 2 or 3 by seeded coin. Cup-only men: plain 3d6. |
| Position | squad entry `positions` (E-01) | per season, with source. |

What is good: tier plus role plus a seeded draw is honest (the range is data, the number is not scripted). What does
not scale: the tier is judged by a human reading a bio. 40k people are staged and only 545 are in core. This design keeps
the **tier ladder and the draw** and replaces "a human reads the bio" with "a script reads the evidence rows".

## 2. The evidence shape

Research (row R-702, branch `research`, file `proposed/evidence_R-702.json`) writes, per man per season:
`{person, season, club, leagueApps, leagueGoals, cupApps, caps, honours, notes, source}`; rule "never estimate a count".
Positions come from R-701 (`proposed/positions_R-701.json`, with `confidence`). Both are folded into the season's
`squads.json` by the promotion pipeline (F1). Context the script also needs, all already in the data:

| Input | Source | Use |
|---|---|---|
| leagueApps, cupApps | R-702 | availability: share of the club's matches (clubGames from `results.json`, never typed) |
| leagueGoals | R-702 | output (forwards, wing halves) |
| caps (to date, per country) | R-702 | quality signal; **count to the end of that season**, as RAT-02 did |
| honours (list, dated) | R-702 | Cup winner/finalist, championship, international trial |
| captaincy | R-702 notes (needs a boolean `captain` column: see questions) | leadership role and small lift |
| position | R-701 | which pool he is ranked in, which attributes are key |
| club level | squad-wide, computed (section 3.4) | prior for thin evidence |
| club finish | `results.json` (reference only, D17) | **only** as a tie-break flag for review, never an input to the number |
| birth date | `people` | age curve |

Rule inherited from D39: nothing from fame, legacy, fan love or later career. Club finish is not an input, otherwise a
champion's reserves would be rated up by the table.

## 3. The mapping

### 3.1 Evidence to one score
For each man-season compute four sub-scores, each 0-1, **as percentile within his season and his position group**
(keeper, back, half, forward; wing and centre are not separate pools, they are role notes):

| Sub-score | Definition | Weight (forward / half / back / keeper) |
|---|---|---|
| Availability A | leagueApps + 0.5 cupApps over the club's League matches, then percentile in the pool | .20 / .25 / .30 / .35 |
| Output O | leagueGoals per game played; forwards and halves only (backs and keepers: weight moved to A and C) | .35 / .15 / 0 / 0 |
| Caps C | caps to date, percentile in the pool **of that season across all clubs**; 0 caps = 0 | .30 / .35 / .45 / .45 |
| Honours H | 0.5 Cup winner, 0.3 Cup finalist, 0.2 champion club or trial, cap 1.0 (only things in the season or before it) | .15 / .25 / .25 / .20 |

Captaincy adds +0.05 to the raw score before the final percentile (and gives role `captain-leader`).
Raw score S = weighted sum. Final **P** = percentile of S among all men of the same position in the same season
(League plus the cup clubs that have rows). Percentile, not absolute, so a thin year (few caps) does not collapse
everyone: the pool always spans 0 to 1.

### 3.2 Confidence and shrinkage
Confidence c in 0-1 says how many of the facts are present and how much play they cover:
`c = min(1, (leagueApps + cupApps) / 10) * (0.5 + 0.5 * share of the evidence fields that are sourced and not null)`.
A man with 12 apps and every field filled has c = 1; a man with 2 apps and no caps field has c about 0.1.
Rating percentile used by the game: **R = c * P + (1 - c) * prior**, where the prior is the **reserve level of his own
club and position**: `prior = clubMean(position) - 0.15`, floor 0.15. The shrinkage runs toward his club, not the whole
League, and below the club mean, because a man with 2 apps was not in the first eleven. He is moved, not invented:
a thin man's tier is the club-and-position level, and the record shows `confidence: placeholder`.

### 3.3 Percentile to attributes
Keep the RAT-01 shape, make it continuous: **key attribute centre = 9 + 10 * R** (R=0 gives 9, R=1 gives 19, that is
tier 1 at the bottom and above tier 5 at the very top, as the top tier range was 16-20), other attributes centre =
key centre - 3.5. The seeded draw is +-2 around the centre for each attribute (own fork `player:<id>` then
`rating`), clamped 3-23. Roles stay as RAT-01 (+2..+4), but roles are now chosen by **rules on evidence**, not by a human:
`prolific-scorer` if goals per game is in the top 10% of the pool and 8+ goals; `captain-leader` if captain;
`safe-goalkeeper` if keeper with 15+ apps and C above 0.6; `tireless-runner` if apps share above 0.95 in a half or
forward; roles needing a printed description (`fast-winger`, `skilful-dribbler`, `tall-goalkeeper`, `long-kicker`,
`tough-tackler`) stay hand-set from the note text in `notes` (a keyword list in the script, e.g. "hard-tackling").
The tier shown to the player is derived back from R: tier = 1 + floor(4.999 * R) (so existing screens and the
stars rating, D46, still read a 1-5 value).

### 3.4 Club level
`clubMean(position)` is the mean P of the club's men in that position, **before** shrinkage, over men with c >= 0.5. It
only feeds the prior of thin men. It is not applied to anyone with c = 1, so no club-level factor exists on a man
with evidence (D39 kept). If fewer than three men of the position have c >= 0.5 the prior is 0.35 for everyone.

### 3.5 Age curve
Percentile is a statement about the season's pool, so age enters only to split **physical from mental** attributes
after the key centre is set, using the existing step ladder as the base:

| Age | Physical key attributes (speed, acceleration, stamina, endurance, jumping) | Mental key attributes (positioning, perception, teamwork, concentration, leadership) |
|---|---|---|
| under 19 | -1.5 | -1.5 |
| 19-21 | -0.5 | -1.0 |
| 22-28 | 0 | 0 |
| 29-31 | -1.0 | +0.5 |
| 32-34 | -2.0 | +1.0 |
| 35 and over | -3.0 | +1.0 |

Technical attributes take no age step. The shift is on top of the centre, so a 34-year-old with R = 0.8 is still a
strong man, just slower. Birth year placeholders (1865) get no age step (age flag `unknown`) until R-705 gives births.
Potential is not used in 1888-1899 (no training record; TrainingDrift runs from the start of a career).

## 4. Where the generator fills gaps (D61 G2 levels)

| Level | What a man gets | Rule |
|---|---|---|
| L1 follow-on (a career can enter) | position from R-701 or the line of the club's printed XI; **club-level generated** attributes: the RAT-02 placeholder, tier 2 or 3, key 10-16, no roles | evidence not needed; every man has a source-listed position or is marked unplaced |
| L2 start (New Game) | every man **with an R-702 row** gets section 3; men without a row get the section 3.2 prior (club-and-position reserve level, c = 0) | no man is a 3d6; coverage >= 80% of the club's first eleven with c >= 0.5 (G2 gate number, to review after the pilot) |
| L3 deep | the top 30 men of the season (section 5) are hand-reviewed and may carry a hand tier and roles with a cited source, which win over the script | hand entry keeps the RAT-01 form (`tier`, `roles`, `source`) |

Generated men still use their own fork, so a second game with another seed gives another man inside the same
band, as today. The generator is never allowed to move a man with c >= 0.5.

## 5. Top-30-per-season review list (L3)

A script (`tools/data/rating_review.py`) writes `docs/data/history/RATING_REVIEW_<season>.md`: the 30 men with the
highest R across the season (one row each: P, c, tier, evidence line, position, club), plus **flags** for a human:

1. men in the top 30 with c < 0.8 (strong but thinly sourced);
2. men with caps >= 3 but R below 0.6 (the formula may be wrong);
3. a club with none or three or more in the top 30 compared with its finish (the finish is shown, not used);
4. keepers (the pool is small, the percentile is coarse);
5. men whose caps count does not match the international line-ups (the RAT-02 check).

A reviewer sets or confirms a tier and roles; the 30 are a small share of a season and take one 45-minute lane per
season. Hand entries live as `ratings` in `squads.json` with `source` (unchanged), and the script prints the diff
between hand and script for the producer.

## 6. Check on paper: five 1888-89 men

Method run by hand with the evidence in the existing `source` strings (League 22 games, club prior as stated). Percentiles
are estimates read from the known 1888-89 numbers, not a full pool run, so this checks the **shape**, not decimals.
"Existing" is the core `ratings` entry; key attribute centre is the middle of the tier range.

| Man (club, position) | Evidence used | A / O / C / H | P | c | R | New key centre (9 + 10R) | Existing (tier, centre) |
|---|---|---|---|---|---|---|---|
| Fred Dewhurst (Preston, inside-right) | 22 games, 12 League goals, 9 caps by April 1889, captain in Final, Cup finalist | .85 / .92 / .97 / .50 | .95 | 1.0 | .95 | 18.5 | tier 5, 18 |
| James Trainer (Preston, keeper) | 20 League games, 3 caps by 1889, Cup finalist | .85 / n.a. / .80 / .30 | .78 | 1.0 | .78 | 16.8 | tier 4, 16 |
| Jimmy Ross (Preston, forward) | 19 League goals in 22 games, 0 caps, Cup finalist | .90 / .98 / 0 / .30 | .85 | 1.0 | .85 | 17.5 | tier 4, 16 |
| George Drummond (Preston, left wing and half) | 12 League and 4 Cup apps, no goal figure, no caps | .55 / .15 / 0 / .30 | .40 | 1.0 | .40 | 13.0 | tier 2, 12 |
| Archie Goodall (Preston to Villa, half) | 2 League apps, 1 goal, left on 1 Oct 1888, no caps by then | .10 / .5 / 0 / 0 | .35 | .2 | .2*.35 + .8*.35 = .35 | 12.5 | tier 1, 10 |

Reading: Dewhurst and Trainer agree with the hand tiers within one point. Ross comes out about 1.5 above his hand tier:
19 goals in 22 games is the best output in the League in a goals-only reading, and the script has no way to know the
hand reviewer held back because he had no cap. Whether R should favour output over caps for forwards is open question 2.
Drummond agrees (tier 2). Goodall: the old tier 1 (8-12) was set by "bit-part"; the new rule puts a 2-app man at his
club-and-position reserve level (12.5), which is also what RAT-02 does for placeholders, so this removes the odd gap
between "tier 1 sourced" and "tier 2-3 unsourced" that RATINGS_1888-89.md noted. His later fame (Villa, England) is
correctly not used.
Verdict: the shape holds; the existing tier ladder is reproduced to within one tier for four of five men and the fifth
(Ross) moves up half a tier on a rule the producer can change (weights, section 3.1).

## 7. Cards to build it

Sizes are 45-minute lanes (S = 1, M = 2, L = 3). Data-side only until the 15 Dec freeze (D61 Q-4); cards 1-3 are
data and Python, 4-5 touch core loading.

| Card | Work | Size | Needs |
|---|---|---|---|
| RAT-E1 | `tools/data/ratings_from_evidence.py`: reads squads + R-702 rows + results, writes proposed `ratings` (R, c, tier, roles) per man with the numbers in `evidence` for audit; `--check` against the 1888-89 hand tiers prints the diff | L | R-701, R-702 file shape fixed |
| RAT-E2 | pytest for the script (percentiles, shrinkage, thin man, missing field), plus validator rules in `validate_staging.py`: `leagueApps` <= club games, caps monotonic by season, never null replaced by 0 | M | RAT-E1 |
| RAT-E3 | Run on the 1888-89 core squads (evidence extracted from the existing `source` strings once, by hand-assisted parse); produce the diff table of section 6 for every rated man and the review list; tune weights with the producer | M | RAT-E1 |
| RAT-E4 | `RatingProfile`: accept a continuous `R` (and `confidence`) in place of `tier` (back-compatible, tier kept for hand entries), centre 9 + 10R, physical/mental age step; unit tests with fixed seeds | M | RAT-E1, producer choice Q1 |
| RAT-E5 | Gap filler for L2: men without a row get the c = 0 prior (club-and-position reserve) in `DatabaseLoader`; replaces RAT-02 coin for packs with evidence, flag `-Dfuttoboru.ratings=off` kept | S | RAT-E4 |
| RAT-E6 | `tools/data/rating_review.py`: top-30 list and five flags per season, one md per season | S | RAT-E1 |
| RAT-E7 | Pilot: 1892-93 and 1893-94 end to end (evidence rows from R-702, script, review list, hand pass of 30 men each) | L | R-702 delivered, RAT-E1..E6 |
| RAT-E8 | Screen: man's detail page shows "rated from: 14 League apps, 2 goals, 1 cap" and the confidence stars (the "why" line, D46) | S | RAT-E4 |

Total: about 14 lane-units; critical path RAT-E1 then E3 then E4.

## 8. Questions for the producer (answered 2026-12-04, ROADMAP D62: all as recommended)

Answers: 1 five tiers shown, R underneath · 2 weights kept · 3 review after the 1892-93 pilot · 4 `captain` column added to R-702 · 5 amateur and professional priors by sourced club status · 6 hand review 30 per start season, 15 per follow-on · 7 club finish never an input.


1. **Continuous or tiered?** Is the player-visible rating still five tiers (a number 1-5), with R only underneath
   (my default), or do we show a finer rating (1-100 or half stars)? This sets RAT-E4 and E8.
2. **Output versus caps for forwards.** A 19-goal man with no caps (Ross) came out above the hand tier. Keep the
   weights (O .35, C .30) or give caps more (as D39 did)?
3. **Weights and thresholds** (the sub-score table, the 10-apps full-confidence mark, the -0.15 reserve step) are my
   starting numbers (D61 Q-7: review after the pilot). Agree to review after 1892-93, not before?
4. **Captaincy needs a boolean `captain` column** in R-702; it is currently only in `notes`. Add it now (cheap) or parse the notes?
5. **Cup-only clubs and the regional pool** (no season page gives apps): they get c = 0 and the reserve prior of the club's
   level, which needs a club level without evidence. Acceptable to give every cup-only club a flat prior of 0.35, or do we
   want an amateur and a professional prior (Old Etonians against Gainsborough)?
6. **Hand review size**: 30 per season, or 30 for the start seasons only (1888-89, 1892-93, 1893-94, 1898-99, 1905-06,
   1919-20, 1925-26) and 15 for follow-on seasons?
7. **Club finish** is shown in the review list as a flag only. Confirm it must never be an input (D17 and D39 say so; this
   restates it).

## 9. Open after the 1898-99 hand review (PM, 2026-12-05; for the post-pilot review, D62 Q3, weights unchanged now)
- **A. Apps gap:** a man with honours or a captaincy but no season apps row falls to confidence 0 (Needham, Foulke,
  Bennett, Morren before R-795). A sampling gap: fixed with data (career-statistics tables), not with weights.
- **B. Division level:** tiers are relative to the sampled clubs (six in 1898-99) with no First/Second Division weighting,
  so Second Division regulars rank level with First Division men (Small Heath's Robertson R 0.90 above Meredith 0.85).
  Question: division level as an input, or a pool split per division (1898-99 review)? Club finish stays a flag only (§8.7).
  **RAT-E9 built both behind `--division-mode {off,input,pool}`** (`ratings_from_evidence.py`, `rating_review.py --division-mode X
  [--compare]`); `off` is the default and today's output byte for byte. Level comes from the per-division league tables
  (`league_table_<season>_<first|second|third>.csv`: which division a club played in, never where it finished, §8.7).
  - `input`: S and the thin-man prior each lose a step per division below the top (`DIV_S_STEP`, `DIV_PRIOR_STEP`, both 0.10,
    **placeholder, D30**). One pool, so a Second Division man needs about 0.10 of S more to equal a First Division man.
  - `pool`: every percentile (sub-scores and P) is taken inside (position pool, division), so each division has its own top
    tier. No weight to tune, but it throws away the cross-division difference entirely.
  - 1892-93 (two divisions, 168 men), men in the top 30 who played Second Division: off 18, input 14, pool 18; tier-5 men
    (First/Second): off 9/16, input 13/6, pool 11/16. How the pilot review should choose: read the §5 list and the
    `--compare` section for 1892-93 and 1898-99 and ask (1) is a Second Division regular ever above a First Division
    regular of the same evidence (`input` removes that, `pool` does not)? (2) does each division still show a believable
    best man (`pool` guarantees it, `input` can leave a whole division at tier 3-4)? Choose `input` if the answer to (1)
    matters most, `pool` if the game rates men against their own division's peers (a Second Division star is a star), and
    tune the 0.10 steps only on sourced evidence of the level gap. A club with no known division counts as top.
