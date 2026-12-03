# Match crowd + viewer polish (CROWD)

Implementation spec for the engine session (BOOK3PRO + the WS engine session). Requested by the producer at the
4 Dec playtest. Builds on the ECS viewer plan ([MATCH_ENGINE_ECS.md](MATCH_ENGINE_ECS.md) E-18, E-21f) and the
viewer translation plan ([MATCH_VIEWER_PLAN.md](MATCH_VIEWER_PLAN.md) item 20). Grounds facts: era stands and
capacities come from [GROUNDS_DATA_PROPOSAL.md](GROUNDS_DATA_PROPOSAL.md) (H-02).

**The one hard rule (CLAUDE.md, D17):** everything here is **view-only**. The crowd is drawn from state the match
already produced; it never feeds back into a result. `StateHash` / `EcsDeterminismGuardTest` goldens must not change
when any crowd or polish feature is added or toggled. The confidence/noise effect on players lives inside the sim
(E-18 `CrowdSystem`, a sim entity) and is out of scope here; this doc is only the **drawn** crowd and viewer polish.

---

## 1. Crowd placement (era-correct, 1888-89, view-only)

Spectators ring the pitch on all four sides, but only where the ground actually had standing room. Source of the
layout: the `ground` descriptor (H-02 `stands` list + `pitch` + the code-generated ground art).

- **Both goal ends:** terraces/embankments/banks behind each goal. Deeper fill than touchlines (ends packed most).
- **Both touchlines:** rows along the **ropes** (no barriers in 1888-89); where a side has a `stand`/`grandstand`/
  `pavilion`/`shelter` in its descriptor, draw that structure and seat/stand its share there instead of open rope rows.
- **No all-seater, no stands a club did not have.** A ground with only open banks gets open banks on every side; a
  ground with one grandstand (e.g. Oakfield Road) gets that one structure plus ropes elsewhere. Missing stands data =
  open rope rows on that side (safe fallback, matches the art fallback in H-02 item 4).
- **Three-quarter ordering** (MATCH_VIEWER_PLAN 2.2): far-touchline crowd draws before ACTORS (behind the play), near
  touchline after (in front, partly occluding); ends draw at their depth. `CrowdPass` sits at `CROWD_FRONT 1400` for
  the near side and a far-side band just behind PITCH.
- Era colour: flat caps, dark coats, a scattering of hats; no replica kits, no banners, no seats of colour.

**Done** (E-21-CROWD eaf44323, CROWD-D 80e9f4fb): ends, touchlines and stands from the ground.
STANDS-01: per-ground stands from the view-side `gfx/ground_stands.json` (`GroundStands`, `StandsPass`): covered
stand, grandstand, pavilion, banks and ropes per side with a capacity share; the crowd seats each share (covered first
when wet); no entry = the generic look.

_VISION pillar — "a living period world":_ the ground looks like 1888, not a modern stadium shell.
_Secretary "why it matters":_ a full bank behind the goal is the gate you took at the turnstile made visible.

## 2. Crowd size / density from the gate actually used

The drawn headcount is driven by the attendance **the match already computed** — never recomputed in the viewer.
`Match.getAttendance()` (set by `MatchSimulator` via `fork("gate:" + key)`, see CODE_GUIDE "Match path") is the single
input. The viewer reads it once at scene start and distributes it over the sections.

**Mapping (attendance → drawn fill).** Let `A` = attendance, `C` = ground capacity (`Ground.getCapacity()`), `fill =
clamp(A / C, 0, 1)` (if `C` unknown, treat `fill` from `A` against a `placeholder` nominal of 8000).

| Quantity | Rule | Status |
|---|---|---|
| Section count | fixed ~50-150 sections from ground layout (E-18), ends weighted ~1.6x touchlines | `placeholder` |
| Rows drawn per section | `rows = round(maxRows * fill)`, `maxRows` per side kind: end bank 14, open touchline 6, terrace 10, grandstand 8 | `placeholder` |
| Sprites per row | density across the row = `fill` (gaps appear as fill drops); min 1 sprite if `fill > 0.03` | `placeholder` |
| Distribution bias | ends and the covered/best side fill first as `A` rises (people seek cover and the goal view) | `placeholder` |
| Home share | `homeShare` from E-18 partisanship (home ~0.8 league, nearer 0.5 for big neutral cup ties) colours sprites | `placeholder` |

**Era capacity caps.** Never draw more than the ground held. Capacity from the `ground` record (H-02). Where a record
has no `capacity`, cap at the `placeholder` nominal 8000 and log once. Record crowds of 1888-89 topped out ~10,000-27,000
(wellington-road), ordinary league gates 2,000-8,000 — the mapping must look right across that whole range, sparse at
1,500 and packed at 10,000. All non-sourced numbers above are `placeholder` (D30) and listed for later tuning.

**Done** (eaf44323, 80e9f4fb): density from the gate and capacity, ends first (`SpriteViewerTest` crowd tests).

_VISION pillar — "every number is honest":_ what you see on the terrace equals the gate on the balance sheet.
_Secretary "why it matters":_ a thin crowd on a wet Tuesday vs a packed cup tie is the money you must plan around.

## 3. Crowd behaviour cues (strictly view-only)

All cues are driven by the **view-side event queue** (MATCH_VIEWER_PLAN item 9: `MatchEvent`s copied into a view queue
per tick) and by section mood that the viewer keeps **locally** — a cosmetic value, never read back by the sim.

| Cue | Trigger (view event) | Draw effect |
|---|---|---|
| Roar | GOAL, SHOT on target, POST/BAR, near-miss, big SAVE | noise meter spikes; sprites stand, arms/caps up near the ball's end; decays over ~3-5 s |
| Murmur | rest state (no key event recently) | gentle sway, idle animation, low ambient |
| Home vs away split | any event, by `homeShare` of each section | home sections react to home chances, away pocket to away chances; muted "ohh" for the other side |
| Celebration | GOAL for the side a section backs | sustained cheer, hats, caps, sticks and umbrellas tossed (AMBIENT particle "hat toss"; no paper, anachronistic, FUT-03 E-01), surge toward the ropes |
| Dejection | GOAL against, final whistle when behind | sprites slump, drift away; thinning at full time if losing |
| Encroachment (cosmetic) | big moment at an end (CROWD_INTERFERENCE / cup climax) | front rows lean past the ropes visually only — the **sim** owns the real encroachment (E-18); viewer only mirrors it |

- Audio, if present, follows the same cues (the in-game sound-test panel scope, D41 cram); no match-wide audio bus.
- **Determinism:** cue randomness (which sprite throws a hat, flicker phase) comes only from the viewer's cosmetic
  `Random` (MATCH_VIEWER_PLAN 2.1), never the match fork. A test asserts the final `StateHash` is identical with the
  crowd pass on and off (MATCH_VIEWER_PLAN rule 1; the "crowd on vs off" check).
- **Done:** the home/away split and the muted groan at a goal against (`CrowdLayout.reaction`); the `StateHash`
  on/off check is `SpriteViewerTest.drawingRealSpritesIntoABatchLeavesTheStateHashAlone`.

_VISION pillar — "drama you can feel":_ the ground tells you the score before the ticker does.
_Secretary "why it matters":_ the roar is the crowd you sold tickets to reacting to the team you picked.

## 4. Viewer polish from the playtest

Reference what is **already done** so the engine session does not redo it:

- **E-21-FACE — DONE @ 34a4e654.** Players face their run direction (velocity), standing men face the ball, with
  hysteresis; the pre-match scene facing is locked. **Open follow-up:** "verify in next viewing" — confirm facing
  reads correctly in live play (especially slow walks and keeper turns) before closing; no rework unless it regresses.
- **E-21-PUSH — DONE @ 3c459501 (merged).** Fielders/standing men must not shove or walk through downed
  (injured) players; leave a gap / step around. Owned by the BOOK3PRO lane.
- **TOP-3 bug — DONE @ 7c367b24 (merged; `GoalFrameGeometryTest`).** Skewed goal perspective on the top bar. The far (top) goal frame renders with a wrong perspective /
  scale so the crossbar looks skewed. Fix target: the goal-frame sprites are depth-sorted props (MATCH_VIEWER_PLAN
  item 10 / pitch bake) — the top goal must use the same three-quarter foreshortening and whole-pixel scale as the
  bottom goal, mirrored in depth, not a flat copy. **General perspective-scale sanity:** both goals, both penalty-area
  arcs (none pre-1891, so goal lines only), and actor scale-by-depth must share one projection constant; add a
  layout/flow test that renders the empty pitch at a fixed seed and checks the two goal frames are mirror-equal in
  width and the crossbar y-skew is within tolerance.

_VISION pillar — "a world that reads clearly":_ the pitch must look true before atmosphere is layered on.
_Secretary "why it matters":_ you judge your team's play by what you see; a skewed goal makes you misread a chance.

## 5. Build order (fits the ECS slices)

1. Crowd placement + density from `getAttendance()` over E-21f sections (section 1 + 2). Extends slice **E-21f**.
2. Behaviour cues off the existing view event queue (section 3). Rides **E-21d** (events) + **E-21f**.
3. Goal-perspective fix + perspective-scale sanity test (section 4). Small, can land first (part of **E-21b/c**).
4. E-21-FACE verification pass; E-21-PUSH stays with B3.

Tests (per CLAUDE.md D46): headless layout/flow test per touched scene (empty-pitch goal mirror test; crowd fill at
low/high attendance renders the expected row counts) plus the `StateHash` on/off invariant. No calibration numbers here.

## 6. Decisions to answer (recommended defaults)

1. **Density mapping constants** (rows per side kind, end weighting) — *default:* the `placeholder` table in section 2,
   tuned by eye at the next viewing; no research blocks the lane (D30).
2. **Capacity fallback** when a ground has no `capacity` — *default:* `placeholder` nominal 8000, log once, cap fill.
3. **Away-support share** for league vs neutral cup ties — *default:* reuse E-18 `homeShare` (league ~0.8, big cup tie
   ~0.5); no separate viewer number.
4. **Thinning at full time when losing** — *default:* on, subtle (lose ~15% of the losing side's sprites over the last
   minutes); view-only, cosmetic.
5. **Hat, cap, stick and umbrella toss on goals** (no paper, FUT-03 E-01) — *default:* on at medium+ quality, off at low (one AMBIENT emitter, capped).
6. **Encroachment visual lean** — *default:* mirror the sim's E-18 encroachment only; no independent viewer encroachment.
7. **Goal-skew tolerance** for the sanity test — *default:* crossbar y-skew within 1 pixel at the reference zoom; both
   frames mirror-equal in width to the pixel.
