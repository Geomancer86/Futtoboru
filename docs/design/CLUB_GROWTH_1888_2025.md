# Club growth, 1888 to 2025: how far can a club rise, and how the game bounds it (DSN-club-growth)

Status: **analysis and design proposal only** (WORKSTATION, 2026-12-02). No code, no gameplay data, no validator
change. Serves VISION pillar 1 (era truth: laws, **money** and standing of the season), pillar 2 (history is the
start, never the script, D17), pillar 3 (one living world, AI clubs get every system, D31); D14 (source + confidence),
D30 (placeholders never block), D46 (words + stars). This page answers one producer question: as the years run from
1888 towards 2025, **how does a club grow** - bigger grounds, bigger budgets, more backing, buildings, sponsors, even
clubs bought abroad as feeders - and **how far could it realistically go?** It extends, and does not duplicate:
[ERA_ECONOMY_MONEY.md](ERA_ECONOMY_MONEY.md) (money, inflation, rule money, era events),
[FOUNDER_INSTITUTION_CLUBS.md](FOUNDER_INSTITUTION_CLUBS.md) (institution/patron backing, limited companies),
[WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md) (Historical vs Guided, D48), [GROUNDS_DATA_PROPOSAL.md](GROUNDS_DATA_PROPOSAL.md)
and [PARITY_GAPS_PLAN.md](PARITY_GAPS_PLAN.md) (the GATE-/GRD- ground cards). Read with [../VISION.md](../VISION.md).

**How to read the sources.** Figures marked *repo* are already sourced in this repository. Figures marked *web* were
checked with a search in this lane (section 10). Everything else is written from the standard record without a fresh
fetch: its confidence is one grade lower and a data lane opens the source before any number enters a pack (D14). None
of the gameplay numbers here are specified; those are `placeholder` by D30 and live in data when built, not in this page.

## 0. Findings first (the short answer)

1. **A single club's own ground tops out near 90,000, not 250,000.** The largest crowds ever were standing: the
   Maracanã held about 200,000 (official 173,850-199,854) for the 1950 World Cup final (*web*). Terraces, not design,
   made those numbers, and three waves of disaster and law - Ibrox (1902, 1971), Bradford fire (1985), Hillsborough
   (1989) - ended them. After the **Taylor Report (1990)** England's top two divisions went all-seater by 1994-95, and
   all-seater capacity is far smaller: the Maracanã today holds about 73,000-79,000 (*web*). A modern club ground of
   the first rank is **60,000-75,000** (Old Trafford about 74,000); the largest all-seater football grounds reach
   roughly **90,000-100,000** (Wembley 90,000 is a national stadium). **A 250,000-seat stadium is not historically
   plausible in any era** and the game's hard ceiling on a club's own ground should say so.
2. **A budget "in the billions" needs an owner event, and is enterprise value or cumulative spend, not an annual
   football budget.** The richest clubs' annual revenue is in the high hundreds of millions, not billions. Billions
   appear as a sovereign-wealth or billionaire owner's **cumulative investment** and as a club's sale price - and that
   is a discrete ownership event from the 2000s on (Chelsea 2003, Manchester City 2008, Newcastle 2021), bounded by
   **the owner's own wealth**, not by the club's organic growth.
3. **Growth is era-gated.** What a club can become is capped by the laws and money of the season being played, and the
   caps move on real dates: the maximum wage (1901-1961), freedom of contract (Eastham 1963, **Bosman 1995**, *web*),
   the Premier League and TV money (1992), shirt sponsors (Kettering 1976, Liverpool/Hitachi 1979, *web*), Financial
   Fair Play (2010), and multi-club ownership rules. The game models this as the **era rules engine already proposed**
   in ERA_ECONOMY_MONEY and ERA_EVENTS, extended with growth parameters - not a new system.
4. **Buying clubs abroad as feeders is a 21st-century thing.** Informal feeders existed, but the multi-club group is
   modern: **City Football Group from 2013** (*web*), Red Bull, Pozzo, 777. UEFA bars two commonly-owned clubs from
   the same European competition (Article 5; *web*). This is possible in-game only once the era allows it, and bounded
   by those rules; it is firmly post-1.0.
5. **The engine already has the organs, not the growth.** Capacity, value, ownership and rent are data; the gate,
   wages, expenses, the committee, supporters' mood and patrons all exist. What is missing is the **arc**: a club
   cannot build a stand, cannot grow its stature, and nothing drifts the ceilings over the decades. This page proposes
   that arc as data-driven levers under the existing managers.

### The era ceiling, in brief (all `placeholder` bands until a calibration pass; AI clubs share every cap, D31)

| Era | Ground ceiling (own) | Club budget / revenue band | Backing / ownership form | Commercial |
|---|---|---|---|---|
| 1888-1915 | banked terraces, cover a few thousand; record crowds to ~30k | gate is ~85% of income; tens to low thousands of £/yr | committee, guarantors, patron, landlord; limited companies spread from 1888 | none (gate and members) |
| 1920s-1950s | huge open terraces; peaks 60-100k+ (Hampden ~150k, 1937) | gate + Cup; max wage caps the squad | director-owned PLC-to-be; 5% dividend cap | programme, local ads |
| 1961-1991 | terraces, floodlights; crowds fall then safety cuts them | wages freed 1961; TV appears; still modest | local businessman owners; first PLC flotations (1980s) | shirt sponsor from 1976-79; kit deals |
| 1992-2009 | all-seater 20-75k; a few ~60-75k | Premier League TV money; revenue to hundreds of £m | PLC, then foreign/billionaire (2003, 2008) | global shirt + kit + naming rights |
| 2010-2025 | all-seater, ceiling ~90-100k for the very top | revenue high hundreds of £m; FFP/squad-cost rules bite | sovereign wealth; **multi-club groups from 2013** | worldwide commercial; naming rights |

## 1. What the game already models (cite file:line)

**Finances and economy** (`engine/finances/`): `Money` (format), `BudgetManager` and `finances/Budget` (overdraft,
patrons' loans; `data/Club.java:149`), `Guarantors`, `GateBook`/`GatePrice`/`AiGatePrices` (admission and takings),
`ExpenseCalculator`, `PrizeIncome`, `FriendlyGuarantee`, `FinancialSnapshots`, `ClubBooks`, `ClubEconomies`. A club's
balance and season/month income and expenditure are on `Club` (`data/Club.java:106,141-146`), with a
`List<FinancialSnapshot> financialHistory` (`:113`). `ERA_ECONOMY_MONEY.md` owns £sd, inflation (three modes),
and rule money (caps set by era events, §3.2, §5.4): **growth builds on that, it does not restate it.**

**Stadium / ground** (`data/Stadium.java`): `capacity`, `value`, `builtYear`, `landValue`, `isOwned`, `annualRent`,
`getTotalAssetValue()`. Its own header lists the unbuilt wants ("renovation years (future)", standing vs seating,
zones with different prices). `ExpenseCalculator` charges upkeep as **5% of stadium value a year** and pitch 2%
(`ExpenseCalculator.java:39,206-212`), with groundsmen by capacity (`:49-51`). PARITY_GAPS_PLAN §10 states it plainly:
"Nothing can be set or built" (`PARITY_GAPS_PLAN.md:248`), and already carries the ground cards **GRD-01** (build a
stand/banking/fencing in the close season), **GRD-02** (turnstiles), **GRD-03** (landlord/company/a move of ground),
and **GATE-01/02** (set admission) (`PARITY_GAPS_PLAN.md:252-257`). Those are the organic-growth cards; this page is
their long-horizon frame.

**Club stature / fanbase.** There is a **fanbase** system - `data/SupportersMood` (`Club.java:85`), moved weekly by
`engine/fans/Supporters.java` (FAN-01: results, derbies, gates, League place; placeholders, D30), and a player-level
`data/FanStanding` (FanMeter, `engine/fans/`). There is **no explicit club reputation / stature / prestige field** on
`Club` today (checked `data/Club.java`); standing is read indirectly from League place, balance and `ClubRecords`
(`Club.java:86`). Section 4 proposes stature as the spine of growth, because almost every ceiling (what crowd turns
up, what wages a man accepts, what sponsor calls) keys off it.

**Backing and ownership over time.** `FOUNDER_INSTITUTION_CLUBS.md` already designs institutions, patrons, landlords
and the move from committee to **limited company** (its §2.4, §3.5, §7 ownership setting), and `ERA_ECONOMY_MONEY.md`
§2.4 the guarantors and overdraft. This page does **not** redesign ownership; it adds the later rungs (PLC flotation,
foreign/billionaire owner, sovereign wealth, multi-club group) as the top of that same ladder.

**World fidelity.** `WORLD_DIVERGENCE.md` (D48): the career-level choice **Real start, free world** (default,
Historical) vs **Guided by the record** (labelled, off at New Game, post-1.0). Growth obeys the same rule: the
**ceilings are era inputs** (class I - laws and money of the season, always applied), a club's **actual size is an
outcome** (class O - never read from history after the start). So a Guided world may lean *who* grows; no world scripts
*that* a club grows, and no ceiling is ever waived.

**Era rules.** `era/baseline.json` already carries `maxWagePerWeek: 0` and `transferFeeCap: 0` as rule money toggled
by dated era events (ERA_ECONOMY_MONEY §5.4; offside 3-player 1866-1925, 1891 penalties/nets per CLAUDE.md). The
growth ceilings are **more of these parameters on the same machinery**, not a parallel system.

## 2. The historical arc (the era ceilings the game must respect)

### 2.1 Stadium capacity
| Period | What happened | Ceiling for a club's own ground | Conf. |
|---|---|---|---|
| 1888-1910s | banked earth terraces, a wooden grandstand; cover for a few thousand; record crowds to ~30k at the biggest | low tens of thousands, mostly standing | medium |
| 1920s-1930s | Archibald Leitch double-deckers; Hampden ~150,000 (1937), Maracanã ~200,000 (opened 1950) | 60k-100k+, overwhelmingly terrace | medium / *web* for the Maracanã |
| 1902-1989 | **disasters drive law:** Ibrox 1902 (25 dead) and 1971 (66), Bradford fire 1985 (56), Hillsborough 1989 (97) | capacity cut by safety certification (post-1975 Safety of Sports Grounds Act) | medium |
| 1990 on | **Taylor Report (1990)** -> top two English divisions all-seater by 1994-95 | all-seater, far smaller: Maracanã fell to ~73-79k (*web*) | high / *web* |
| 2000-2025 | new builds; the biggest club grounds 60-75k (Old Trafford ~74k); national stadiums ~90-100k (Wembley 90k) | **a club's own ground realistically ~60-75k, the very top ~90-100k** | medium |

**The honest ceiling: ~90,000 for a club's own ground; ~100,000 only as a national/showcase edge case; 250,000 never,
in any era.** The game's stadium build system must cap there, with the cap itself an era parameter (a terrace era
allows a higher raw number at a lower safety factor than an all-seater era - which is exactly how the real crowds fell).

### 2.2 Wages and budget
| Marker | Fact | Conf. |
|---|---|---|
| 1885 | professionalism legal (FA) | high (*repo* ERA_ECONOMY) |
| 1901 | **maximum wage** introduced (£4/week), tightening the squad's cost | high |
| 1961 | **maximum wage abolished** (18 Jan 1961; the League conceded at the June AGM) | high / *web* |
| 1963 | **Eastham** judgment dents retain-and-transfer (restraint of trade) | high / *web* |
| 1992 | **Premier League** founded; TV money transforms top-flight revenue | high / *web* |
| 1995 | **Bosman**: freedom of contract at contract end; wages jump as clubs retain men | high / *web* |
| 1990s on | Champions League money widens the gap between the big and the rest | high |
| 2010 on | **Financial Fair Play / squad-cost rules** (UEFA), later PSR; league salary caps in lower tiers and MLS | high |

**Budget ceiling:** organic revenue climbs with stature, league, crowd, TV era and commercial era, to a realistic top
of **high hundreds of £m a year** for the very biggest by 2025. A true **billion-a-year budget is not plausible**; the
word "billions" belongs to **cumulative owner investment and sale price**, which is an ownership event (2.3), not growth.

### 2.3 Investment and ownership
| Rung | When | Fact | Conf. |
|---|---|---|---|
| committee + guarantors | 1888- | members' club, overdraft signed by officials | high (*repo*) |
| limited company | 1888- | Small Heath 1888 first; most League clubs by 1900; FA 5% dividend cap (1896) | high (*repo* ERA_ECONOMY/FOUNDER) |
| local director-owners | 1900s-1980s | tradesmen, then a local businessman chairman | medium |
| PLC flotation | 1983 (Tottenham first), 1990s | shares on the market; one-off cash, a board | medium |
| foreign / billionaire owner | 2003- | Abramovich/Chelsea 2003; ADUG/Manchester City 2008 | medium |
| sovereign wealth | 2008, 2021 | Abu Dhabi (City), PIF/Newcastle 2021 | medium |

The ceiling on investment is **the owner's wealth**, which is why "billions" needs an owner event: no gate, no TV deal
pays it. The game represents the owner as the top rung of the FOUNDER backing ladder, with a `means` rating (the D46
scale ERA_ECONOMY §5.5 already proposes) that caps what they can inject.

### 2.4 Commercial
Shirt sponsors: **Kettering Town Jan 1976** (non-league, pressed to remove it), **Liverpool/Hitachi 1979** first
top-flight deal (*web*); kit manufacturer deals; **stadium naming rights** (1990s on); global commercial revenue
(tours, sponsors) is a large slice for the biggest by the 2000s. Each stream **unlocks by era**, scaled by stature
and league.

### 2.5 Multi-club ownership / feeders abroad (the "filial" question)
Informal feeders are old; the **multi-club group is modern**: **City Football Group from 2013** (*web*), Red Bull
(RB Leipzig/Salzburg), Pozzo (Udinese/Watford), 777. The hard bound is competition law: **UEFA Article 5** bars two
clubs under common control or decisive influence from the same European competition; a triggered case forces a stake
reduction, a blind trust, or only the higher-placed club entering (*web*). **Design consequence:** buying a club
abroad as a feeder becomes possible only in a modern-era pack (not before the 2000s), is an **owner/ownership-group
action** (not a secretary action), and is bounded by the era's multi-club rules as a dated rule parameter. **Firmly
post-1.0**, listed here so the growth ladder reaches it.

## 3. The Preston thought experiment (honest answer)

Preston North End are the 1888-89 "Invincibles": first League champions and FA Cup winners without conceding
(*repo* `docs/data/history/clubs/preston-north-end.md`). Deepdale today holds about **23,400** all-seater and Preston
have spent recent seasons in the **Championship** (second tier) (*web*). With **perfect decisions but historical
plausibility**, how far could they get by 2025?

- **Ground:** from a 1888 terrace to a modern all-seater; a top-rank club could plausibly reach **60,000-75,000**, the
  very summit ~**90,000**. **Not 250,000, ever.** The ceiling is the era's safety-and-seating law, not ambition.
- **Budget:** a sustained top-flight, European club could reach **revenue in the high hundreds of £m/yr** by 2025.
  **Not billions a year.** Billions only as an owner's cumulative investment or the club's sale value - which requires
  an **owner event** the secretary does not control and which only exists from the 2000s.
- **Trophies:** with perfect play, a drawer full - multiple League titles, Cups, and European trophies once those
  competitions exist in later packs. This is an **outcome**, fully allowed (pillar 2): history does not stop Preston
  winning, it only sets the stage they play on.
- **Multi-club empire:** **only from the 2010s**, only via an ownership group, bounded by UEFA's rules. A pre-2000s
  save cannot build one because the era does not permit it.

**How the game shows this without railroading:** the ceilings are the era's, applied to every club alike; the player
is never told "you cannot grow", only "the law of this season allows a ground of up to N" or "no owner of this wealth
has approached the club". A career that reaches 2025 as a European giant with a 90,000 ground is a triumph the engine
permits; a 250,000 ground or a £2bn annual budget is a thing the engine says plainly is beyond any era, with a "why"
line, not a silent block.

## 4. The design: growth levers on the existing managers

Growth is **stature rising, which unlocks and scales every other lever, inside era caps.** All numbers are
`placeholder` (D30), in data (`rules.json` per area), never in code; AI clubs run the same levers (D31).

| Lever | What it is | Exists today? | Proposed | VISION pillar / "why" line |
|---|---|---|---|---|
| **Stature** | a club's standing, 1-5 words + stars (Parish / Local / Established / Leading / Great), moved by results, honours, crowds, finances over seasons | **no stature field** (read indirectly) | add `Club.stature` runtime state, moved at the rollover by `engine/club/ClubStature` from the season's results, honours (`ClubRecords`), crowds and books; the spine the other levers read | 3 (living world); "Promotion and a full ground have raised the club's name" |
| **Fanbase** | the crowd base that turns up and pays | **yes** (`SupportersMood`, `Supporters`, `FanStanding`) | fanbase **grows** with stature and success and caps the realistic gate; feeds the ground-size decision | 3; "The crowd has grown; the ground is too small on big days" |
| **Revenue streams** | gate, members, then (by era) programme, shirt sponsor, kit, naming rights, TV, commercial | gate + members + prize (`PrizeIncome`) | each stream a dated unlock in `economy`/era data, scaled by stature and league; built on ERA_ECONOMY's rule-money machinery | 1 (era truth); "A sponsor's name may now go on the shirts (from 1979)" |
| **Stadium expansion** | build stands, add cover, add seats, raise/cut capacity under the era's safety law; own vs rent; move ground | capacity/value/owned/rent are **data**, unbuildable | **GRD-01/02/03** (already carded) as the near slice; this page adds the era capacity cap and the all-seater conversion as a dated rule | 1; "A new stand will hold 4,000 more under cover" |
| **Buildings** | academy/youth, training ground, medical, offices - each an investment that improves a system by era | **no** | post-1.0 building projects (ties to TRAINING, VICES_AND_HEALTH, RECRUITMENT designs) | 1; "A training ground would bring the young men on" |
| **Sponsorship tiers** | the commercial ladder of 2.4 | **no** | dated unlocks, stature-scaled, as revenue streams above | 1; a dated "why" line per unlock |
| **Investment / owner events** | guarantor -> patron -> company -> PLC -> foreign/billionaire -> sovereign wealth | committee/patron/guarantor/company designed in FOUNDER | add the later rungs as the top of the FOUNDER ladder, each dated and capped by owner `means` | 1, 3; "A benefactor has offered to clear the debt and fund a stand" |
| **Multi-club ownership** | buy/partner a club abroad as a feeder | **no** | modern-era only, ownership-group action, bounded by dated multi-club rules (2.5) | 1; post-1.0 |

### The era rules engine (reuse, do not reinvent)
Every ceiling above is a **dated parameter** on the machinery `ERA_ECONOMY_MONEY.md` §5.4 and `ERA_EVENTS_PROPOSAL.md`
already specify: `era/baseline.json` holds the value at the start season (0 = no rule), era events switch it on at its
real date with a letter and a "why" line. New growth parameters (names illustrative, values `placeholder`):
`growth.groundCapacityCap` (by seating regime), `growth.allSeaterFrom` (1994-95 England), `growth.maxWagePerWeek`
(exists), `growth.shirtSponsorFrom` (1979), `growth.namingRightsFrom`, `growth.tvRevenueTier`,
`growth.ffpSquadCostRatio` (2010 on), `growth.multiClubFrom` (2013) and `growth.multiClubRule`. Tied to the
**divergence model** (WORLD_DIVERGENCE): in **Historical** the dates and caps are real; **Guided** may lean *which*
clubs grow, never the caps; an invented/world D run uses the same caps from era data. No world ever lifts a ceiling -
that is how growth stays "as historical as possible".

### What exists vs what is proposed (explicit)
- **Exists:** finances, gate, expenses, budget/overdraft, patrons' loans, supporters' mood, player-fan standing,
  stadium data fields, `ClubRecords`, prize income, the era-event machinery, the limited-company/patron design.
- **Carded already:** GRD-01/02/03 (build/own/move a ground), GATE-01/02 (admission), the FOUNDER December slice
  (named guarantor, subscription modifier, works-job inducement).
- **Proposed new here:** `Club.stature` + `ClubStature` rollover; fanbase **growth** (not just mood); the **era
  capacity cap** and all-seater conversion; dated **revenue-stream unlocks** (sponsor, kit, naming, TV, commercial);
  **buildings**; the later **ownership rungs** (PLC, foreign/billionaire, sovereign wealth) and **multi-club**.

## 5. Data-model proposals (to BOOK3PRO; shapes follow DATA_MODEL and the staging pack)

New fields optional so old packs/saves stay valid. All growth `rules.json` values `{id, value, confidence:
placeholder, sources, notes}`, listed in the placeholder register (PH-01). Staged first under `docs/data/staging/`
(D42); promoted after the 15 Dec freeze.

- `era/baseline.json` + `era/events.json`: the `growth.*` parameters and their dated switch-on events (section 4),
  using the existing `kind: economy`/new `kind: growth` and authorities (`fa`, `football-league`, `uefa`,
  `premier-league`, `parliament`).
- `data/Club` runtime state (save step, additive; old saves default to Parish/Established by their start band):
  `stature` (1-5 + points), fanbase size, per-stream revenue flags, ownership form.
- `grounds.json` (extends GROUNDS_DATA_PROPOSAL): `stands` with `seats`/`built`, `capacityNote`, `seatingRegime`
  (`terrace`/`mixed`/`all-seater`) by date; a build project is runtime state, not a record.
- Ownership: extend FOUNDER's `club_links`/`institutions` with the later rungs (`plc`, `benefactor`, `sovereign`,
  `group`); a `means` rating (ERA_ECONOMY §5.5) caps injection.
- Multi-club (post-1.0): an ownership-group record linking clubs, with the dated UEFA rule; reference-data guarded
  (D17) like `results.json`.

## 6. Settings (rows for `SETTINGS_V2.md`; not implemented here)
| Name | Control | Options (default first) | Help | Era label |
|---|---|---|---|---|
| Ground works | choice | Period / Off | "Build stands and change the ground, within the era's safety law." | none (period) |
| Modern ownership | choice | As history / Off | "PLC flotation, foreign and sovereign owners arrive in the years they really did." | Off marked **Not historical** |
| Multi-club ownership (post-1.0) | choice | As history / Off | "Owners may hold clubs abroad, from the years and under the rules it was really allowed." | Off marked **Not historical** |
| Growth pace (tuning) | choice | Period / Slow / Brisk | "How fast a club's standing and crowd can grow. Never lifts an era ceiling." | Tuning |

All chosen at New Game, saved with the career, read-only afterwards (they touch the seed stream). "Show figures"
(exists, R-FUT-D19) reveals capacities, revenue bands and `means` behind the words + stars.

## 7. Phased plan
**December season (safe, no new behaviour beyond the carded slices):** this page is the frame; the only December code
is what PARITY_GAPS_PLAN and FOUNDER already card (GATE-01, FOUNDER slice). No stature code in December (it would move
goldens); no ground-build code beyond the carded GRD cards.

**P1 (to 1.0):** `Club.stature` + `ClubStature` rollover (words + stars on the club screen; AI clubs too); the **era
capacity cap** parameter and the all-seater regime in era data; GRD-01/02 wired to the cap; fanbase **growth** feeding
the realistic gate. Each with unit tests and a headless screen test (D46-2).

**Post-1.0, in order:** (a) dated revenue-stream unlocks (programme, shirt sponsor 1979, kit, naming rights, TV era,
commercial), stature-scaled; (b) buildings (academy, training, medical) tying into TRAINING / VICES_AND_HEALTH /
RECRUITMENT; (c) the later ownership rungs (PLC, benefactor, sovereign) on the FOUNDER ladder with owner `means`;
(d) FFP/squad-cost rules as dated parameters; (e) multi-club ownership and feeders abroad, bounded by the dated UEFA
rule; (f) the Guided-world lean on *which* clubs grow (never the caps), after DIV-D2.

## 8. Decisions to answer (default A; recommended)

> **Resolved (producer, 2026-12-02, ROADMAP D50): all seven answered A.** The ground cap is era-gated (~90k top,
> never 250k); "billions" only as an owner event capped by `means`; `Club.stature` is added as the growth spine in P1
> (post-December); growth ceilings are dated parameters on the existing era-event machinery; feeders abroad are post-1.0
> and modern-era only under the dated UEFA rule; Guided never lifts a ceiling; December is frame-only. Data-model
> proposals (§5) stage after the 15 Dec freeze (D42).
| # | Question | A (recommended) | B |
|---|---|---|---|
| CG-D1 | Hard ceiling on a club's own ground capacity | era-gated cap, ~90,000 top for the very best, ~100,000 only as a national/showcase edge; **never 250,000** | a single fixed cap for all eras |
| CG-D2 | "Billions" budgets | only as cumulative owner investment / sale value via an owner event (2000s+), capped by owner `means`; **no billion-a-year football budget** | allow organic billions |
| CG-D3 | Add `Club.stature` as the growth spine | yes, runtime state, words + stars, moved at the rollover (post-December, P1) | reuse League place + balance only |
| CG-D4 | Growth ceilings as era parameters on the existing event machinery | yes (reuse ERA_ECONOMY/ERA_EVENTS) | a separate growth system |
| CG-D5 | Buying clubs abroad as feeders | post-1.0, modern-era only, ownership-group action, bounded by the dated UEFA rule | out of scope entirely |
| CG-D6 | Ceilings in the Guided world (D48) | always applied (class I); Guided may lean *which* clubs grow, never the caps | let Guided follow real sizes |
| CG-D7 | December scope | frame only; code stays within the carded GATE-/GRD-/FOUNDER slices | start stature in December |

## 9. Gaps to research (before any number enters a pack)
Per-season realistic gate/revenue bands by league and era; the exact capacity caps by seating regime and date; TV-money
tiers by era; shirt-sponsor and naming-rights value bands; owner `means` bands for the modern rungs; the precise dated
form of FFP/PSR and UEFA multi-club rules; the all-seater conversion dates by country.

## 10. Sources checked in this lane (web)
- Maracanã peak (~173,850-199,854 official, ~210,000 est.) and today (~73-79k); all-seater after safety law:
  https://en.wikipedia.org/wiki/Maracan%C3%A3_Stadium ; https://guinnessworldrecords.com/world-records/64257-largest-attendance-at-a-stadium
- Maximum wage abolished 18 Jan 1961; Eastham 1963; Bosman 1995:
  https://en.wikipedia.org/wiki/Retain_and_transfer_system ; https://www.pastemagazine.com/soccer/football/throwback-thursday-english-football-abolishes-the
- Multi-club ownership, UEFA Article 5, City Football Group / Girona, Red Bull:
  https://www.fourfourtwo.com/features/a-guide-to-multi-club-ownership-how-does-it-work ; https://www.uefa.com/news-media/news/028f-1b4ba6fcea09-078845f25cbf-1000/
- Shirt sponsors: Kettering 1976, Liverpool/Hitachi 1979:
  https://www.vice.com/en/article/the-unlikely-pioneers-of-shirt-sponsorship-in-english-football ; https://the1888letter.com/the-first-shirt-sponsors-in-the-football-league/
- Preston North End / Deepdale (~23,400; recent Championship) and the Invincibles:
  https://en.wikipedia.org/wiki/Preston_North_End_F.C. ; https://stadiumdb.com/stadiums/eng/deepdale_stadium

Figures from the 2000s ownership events (Chelsea 2003, Manchester City 2008, Newcastle 2021), Premier League 1992,
FFP 2010, Taylor Report 1990 and the disasters are well-established but were not re-fetched in this lane: treat as
medium until a data lane cites each.
