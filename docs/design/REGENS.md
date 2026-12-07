# Regens: new men drawn from the record (design, analysis only)

Status: **decided (D75); built with the 1965 start (producer, 2026-12-06, §11)** (producer, 2026-12-06: "analysis and design for the random player
generator, to allow the usage of past databases, to create what they would be called regens on FM/CM; the option to
have players touted the next X / believed to be better than Y; keep fresh the generator, and allow to reuse old
databases/data; analysis for now, but needs to be part of the vision and goal"). Vision goal: VISION.md "Goals beyond
1.0"; decision row D75 in ROADMAP. Code read from `origin/develop` ce6331421.

## 1. What we want, in one paragraph

A career that runs for decades needs new men forever. Today they come out of a plain generator: English names for
every country, 3d6 attributes, no ceiling, no story. A **regen** is a generated man whose *profile* (position, style,
shape of his attributes, physique, temperament, birthplace, height of his peak) is drawn from a man the game already
knows: a sourced man from any installed pack, a man who retired in this career, or a man from an imported archive.
He gets a new name and a new life; the press and the scouts notice the likeness and say so ("spoken of as the next
Holt", "thought a better back than Howarth ever was"). Most of those claims will be wrong. That is the game.

## 2. What exists today (code map, 6 Dec)

| Piece | Where | State | Matters because |
|---|---|---|---|
| One seeded random root, named forks | `engine/random/RandomSource` | yes | regens get their own forks; same seed = same regens |
| Candidate pools: real men first, then generated, per region, yearly + monthly | `engine/recruitment/CandidatePools` `:149-435` | yes | **the main entry door for regens** |
| Squad fill "local man" (18-29, plain) | `ContractManager` `:1505-1532`, `CareerCarryOver` `:505` | yes | second door; today bland |
| AI-only squads, rating `0.45 + 0.12·gauss` | `engine/foreign/AiSquads` `:127-152` | yes (W65-10) | third door (1965 AI leagues, national sides) |
| Offline gap fill (D65) | `tools/data/gen_fill.py`, `fill_squad.py` | yes | packs stay sourced; regens never written to `gamedata/` |
| Name pools | `gamedata/core/names.json` | **England only**; Scotland and Argentina draw English names; `fill_squad.py` aliases argentina→england | first freshness gap |
| Attributes 3-23, 3d6 + age + nationality/region modifiers | `PlayerAttributeGenerator` | yes | regen = this plus a template shape |
| Ratings from evidence (tier, continuous R) | `RatingProfile` | yes | **R is the natural measure of a template's peak** |
| Potential / ceiling | none | **missing** | growth today is age-only (`Ageing.yearlyChange`) |
| Player reputation | `Person.reputation` flat 50 | **missing in practice** | "better than Y" needs a Y people have heard of |
| Perception (true value + bias + z·sigma per observer) | `engine/recruitment/Perception`, `ClubJudges` | yes | **hype is a perception, so it rides this** |
| Words + stars (D46) | `PerceptionStars`, `STARS.md` | yes | how hype is shown |
| Weekly paper prints only stored facts | `engine/messages/WeeklyPaper` | yes | hype must be stored as a fact before the paper prints it |
| Ageing + retirement at 1 May | `engine/season/Ageing` | yes | retired men are the career's own template archive |
| Career line per man rebuilt from stored matches | `PlayerDetailData.career()` | yes | enough to extract a retired man's profile and fame |
| Mod folders | `GameData.readMods` (MOD-01b) | yes | **the door for imported archives** |
| World options: Newcomers = real / real names re-drawn / invented | `WORLD_DIVERGENCE.md` §7 option 3 | design only | regens become a fourth source there |
| Rule: a generated man never takes a real player's name | `RESEARCH_PLAN_1965.md` §6 | decided (D72 Q3) | regens keep it: the *profile* is reused, the name is not |
| Youth intake / schoolboys | schoolboys "noted" only, signings 17+ (D28 Q9) | none | regens enter at 17 now; youth later |

Nothing named regen, newgen, potential or hype exists in code or language bundles.

## 3. The three sources ("past databases")

| Source | What it is | Available | Default |
|---|---|---|---|
| **A. The record** | every sourced man in every installed pack, any season up to the current one: `people.json` + squads + ratings (tier/R, roles, position, birthplace) | now: ~all 1888-1965 packs | on |
| **B. This career** | men who retired in this save: real or invented, with their career line (apps, goals, caps, honours, peak attributes) | after P2 | on |
| **C. Archives** | an exported file of profiles from another save, an older Futtoboru database, or a modder's set, dropped in a mod folder | after P4 | off; opt-in per career |

An archive is a list of **profiles**, never of people to place in the world. A profile is:
`{id, label, era, country, birthArea, position, roles[], shape{attr→relative}, peakR, peakAge, arc, height/build,
temperament, constitution, fame, source}`. `label` is the display name used only in comparisons ("the next {label}").
Source A profiles are built at load from pack data (nothing new to research). Source B profiles are written into the
save at retirement. Source C is `archive.json` in a mod folder (schema in `DATA_MODEL.md` when built).

## 4. How a regen is made

1. **Slot.** A door asks for a man: a pool region for a season (`CandidatePools`), a short squad (`ContractManager`),
   an AI squad or national side (`AiSquads`). The door decides how many; regens do not add men, they replace part of
   the plain generated share (see the share dial, §7).
2. **Template.** Pick a profile from the enabled sources, weighted by: same country/region (strong), same position
   need, era distance (closer is likelier; cross-era only in Sandbox), fame (famous men are likelier, so the press
   has something to say), and a **cooldown** (a template spawns at most one regen per 10 seasons per career, and
   never while the original is still playing). Fork: `regen:<season>:<door>:<n>` → `template`, `body`, `name`.
3. **Body.** Attributes = era norm (the existing generator) blended with the template's shape:
   `attr = norm + w·(shape − norm) + noise`, with `w` drawn around 0.6. The man is young (17-19 at the door), so his
   *current* attributes are low; what he inherits is the **shape** and a **ceiling**.
4. **Ceiling (new hidden field).** `ceiling` on the 0-1 R scale = template peak R pulled toward the era mean:
   `ceiling = mean + k·(peakR − mean) + gauss·σ`, `k≈0.5`, `σ≈0.12`. So "the next Goodall" usually becomes a decent
   player, sometimes better than Goodall, often a disappointment. Growth in `Ageing` uses the distance to the ceiling
   instead of age alone (the age curve stays as the shape; a man near his ceiling stops rising). This is the one
   engine change regens cannot do without (plain generated men get a ceiling too, from the era's spread).
5. **Name and life.** Name from the **country-and-era pool** (§6). The template's own name is never used; a drawn full
   name equal to any sourced person's full name is re-drawn (keeps RESEARCH_PLAN Q3). Birthplace from the template's
   area with spread. Hidden traits (temperament, constitution) lean toward the template's. Height/build too.
6. **Label.** `Person.origin = invented`, plus `regenOf: <profile id>` and the source letter. His page reads "Invented
   for this career." and, once the likeness is public (§5), "Spoken of as the next {label}." The template link is
   **never** shown as a fact before that: the player is not told who the hidden template was unless the press or a
   scout says so (and a scout can be wrong about it).
7. **Saved in full.** Like every invented record (WORLD_DIVERGENCE rule 6): never regenerated from the seed on load.

## 5. Hype: "touted as the next X", "believed better than Y"

Hype is **talk**, not truth. It rides the existing perception system and is stored before anyone prints it.

- **Hype record** (new, in the save): `{subject, kind, comparedTo, by, date, confidence, settled}` where `kind` is
  `next` (the next X), `better` (better than Y), `style` (plays like X), `bust` (later: "never the new X after all");
  `by` is a scout, a club, a paper or the town's talk.
- **Who says it.** Each Monday (WeeklyPaper) and in scout reports, an observer whose *perceived* ceiling of a young
  man is high, and who finds a famous profile close to his perceived shape (distance below a threshold), may raise a
  `next` claim. The observer compares what he **sees**, so he may name a different man than the hidden template, or
  name one for a plain generated man who merely looks the part. `better than Y` compares a perceived ceiling with a
  living, famous man at the same position (needs player fame, §8 P1).
- **Frequency caps.** At most ~1 claim per club per season about its own men, ~3 per paper per season; a man carries
  at most two live claims.
- **Shown as.** Words + stars (D46): "The Athletic News thinks him a coming man: the next Nick Ross (★★★★)". A claim
  also nudges the man's fame, AI clubs' interest (ClubJudges weight), and his wage demands, so hype costs money.
- **Settled.** At 24 or on his peak, the claim is settled: the paper may print "lived up to it" or the `bust` line.
  The career log keeps the record: a game-long story generator with no script (pillar 2).
- **Built (RG-8, `engine/regen/Hype`, `data/HypeClaim`, `SaveGame.hypeClaims`, no bump).** Mondays (day step
  `regen.hype`). The size is the voice's perceived *ceiling* read like a Perception attribute (`9 + 10 R`, sigma from
  skill and minutes x1.5, a fixed z per voice and man, a lean: own staff +0.5, paper +1, town's talk +1.5), shown with
  PerceptionStars. Voices: own staff, rival staff (men they have seen), one paper per country, the town's talk. Grow
  +0.1 a week he plays, fade -0.05 when not (double when the voice stops rating him), gone at 0; settled at 24 or at
  his ceiling, `livedUp` against the compared man's peak. Caps: own 1 / rival 1 / talk 1 per club, paper 3, per season.
  Clubs read a claim through their own judges (`Hype.reading`, D31). Only `next` is raised yet; numbers placeholder.
- **Built (RG-10, `engine/regen/HypeEffects`, no bump).** Each Monday after the re-read: a live *public* claim (paper,
  town) lifts `Person.reputation` by `10 x strength x confidence` (strength = (size - 0.5) / 0.5), at most 12 a man, the
  lift booked on the claim (`fameLift`); and his wage ask by `0.20 x strength x confidence`, at most +25 % inside his band
  (`Player.hypeAsk`, read by `ContractTerms.askingWage`). A club adds `0.08 x strength(its own reading) x confidence` (max
  0.10, ability scale) for every live claim it hears (`Hype.reading` through its judges, D31) when AI signings and
  approaches rank men. Lived up: the fame stays, +3 once (`fameKept`); bust, faded or hype Off: the fame is taken back,
  the ask eases, interest drops. Staff talk moves no fame and no ask. The lines are RG-9's. Numbers placeholder.
- **Real names in hype.** Comparing an invented youngster to a real past footballer is press talk about the record,
  not a claim about the real man; living real people (1965 packs) are only compared *to*, never described.

## 6. Keeping the generator fresh

1. **Name pools per country and era, built from the record.** First and last name *frequencies* from each pack's
   `people.json` by country and decade (Scotland, Argentina, the 1965 countries), recombined; a full name equal to a
   sourced person's is re-drawn. Fixes today's "every Argentine is English" at once and costs no research. Tool:
   `tools/data/build_name_pools.py` → `gamedata/core/names/<country>.json` with decade weights; heritage blends
   (Anglo-Argentine, Scots in England) through the existing `parentsOrigin`.
2. **Archetypes.** Profiles cluster into era archetypes (the 1888 rushing centre, the 1925 W-formation half, the 1965
   overlapping full back). Plain generated men draw an archetype shape too, so even non-regens are not flat 3d6.
3. **Anti-repetition.** A per-career used-name register lowers the weight of repeated surnames in one club and
   region; templates have cooldowns; the regen share per door is capped.
4. **Era drift.** Pools, archetypes and height/build means are per decade, so a 1920 regen of an 1890 man is a 1920
   man with an 1890 man's gifts.

## 7. Options and modes

New Game, World step (WORLD_DIVERGENCE option 3 grows two controls; saved in `SaveGame.world`):

| Control | Values, **default** | Help |
|---|---|---|
| Newcomers (existing design) | **Real men where recorded** · Real names, talent re-drawn · Invented only | unchanged |
| **Regens** | Off · **From the record and this career** · Also from archives (pick files) | "New men may take after footballers of the past. They are invented; the papers will say who they remind them of." |
| **Regen share** | Few · **Some** · Most | share of generated newcomers that are regens (~15 / 35 / 70%) |
| **Press hype** | Off · **On** | "Scouts and papers tout young men as the next somebody. They are often wrong." |

Per world setting (D61/D63):
- **Historical:** regens only where the generator already works (gaps, pools after the real men, past the record);
  templates from the same country and at most 40 years back. Real men of a later pack still arrive as themselves.
- **Living History:** same plus wider era window.
- **Sandbox:** cross-era and cross-country templates, archives from any era.

Per league detail (D73 LEAGUE_DETAIL): Full/Quick = everything above; Squads = regens with ceiling, no hype unless the
man moves to a playable level; Scores/Names = no regens (no men are simulated).

## 8. Phases (each a short Sonnet lane unless marked)

| Phase | Cards | Value on its own |
|---|---|---|
| **P1 foundations** | RG-1 name pools per country/era from packs (tool + loader, Scotland/Argentina first) · RG-2 player fame (derived from apps, goals, caps, honours; feeds `Person.reputation`) · RG-3 ceiling field + `Ageing` growth toward ceiling (**Opus**, engine; old saves get a ceiling from current ability + age) | right names now; a reason to scout youth |
| **P2 regen core** | RG-4 profile extraction (source A at load, source B at retirement) · RG-5 template pick + body + label in `CandidatePools` · RG-6 same in `ContractManager` fill and `AiSquads` · RG-7 man page provenance line + New Game controls | regens appear |
| **P3 hype** | RG-8 hype record + observer rule on Perception · RG-9 WeeklyPaper and scout report lines, stars · RG-10 fame/wage/AI interest effects, settle + bust lines | "the next X" |
| **P4 archives** | RG-11 `archive.json` schema + loader via mod folders · RG-12 "Export this world's archive" from a save (retired men + fame) · RG-13 `tools/data/export_archive.py` from packs and from old databases | reuse past databases and other careers |
| **P5 youth (era-gated)** | schoolboy notes become tracked boys who reach the pools at 17; youth sides / intake day only where sourced; academy post-1.0 (CLUB_GROWTH). Design and cards RG-14..19 in §12 | a regen can be found before 17 |

Tests: each lane its own unit tests + headless screen test where it touches a screen (D46/D40). One determinism test
(same seed, same regens) and one distribution check (share of "next X" claims that reach the template's peak sits in
a band, advisory, not a gate: no-early-calibration).

RG-6 as built: `ContractManager`'s local man (rollover fill, the player's proposal, founding/joining clubs, keep-eleven)
and `AiSquads`' generated men roll through the same `Regens.Door`; the local man's band is 18-29, so a regen there is
18-19 (§4.3's 17 is the pools' youngest). "Same position need" (§4.2) weights templates of the line a club lacks or the
AI slot's position ×3 (placeholder); an AI squad's regen keeps his slot, stores `regenOf` + ceiling on the squad man, and
takes the template's shape only when his club is raised to live records. `CareerCarryOver`'s local men stay plain (a
fresh career has no B pool yet; their position is the lost man's).

RG-11 as built (`engine/regen/RegenArchives`, no save bump): `mods/data/<id>/archive.json` (schema in DATA_MODEL
"Regen archives"); New Game lists installed archives as opt-in boxes under the regen rows (greyed while regens are off),
the ids go to world option `regenArchives`, and the chosen profiles join the pool at career start as source C, then
every door (pools, squad fill, AI squads, D31) draws them under the record's rules. An archive profile carrying a
`dataId` the world already holds is drawn through that man's own profile. Settings shows the chosen ids.

RG-12 as built (`engine/regen/RegenArchiveExport`, no save bump, nothing in the save changes): Settings, World tab,
"Export this world's archive" writes the career's source B profiles (retired men of every club, D31) with their fame
to `mods/data/world-<club>-<season>-<seed>/archive.json` in the RG-11 schema; a sourced man keeps `dataId`. A and C stay
out; a profile the loader would refuse is left out, a peak age outside 15-45 dropped, traits/fame clamped. Exporting
the same world again replaces the file. Off (with the reason) while nobody has retired.

RG-13 as built (`tools/data/export_archive.py`, no game code, no save change): `packs [SOURCE]` reads a data tree (this
repo's gamedata, an older release's jar/zip, a pack or a mod folder of packs) and writes one profile per rated sourced man
at his best season (highest R, earliest on a tie; generated men never; the tree's person aliases followed; `dataId` kept),
shape = his rating's attributes without the dice (RatingProfile), fame = PlayerFame with the League band base; `csv FILE`
reads another database's table (name, era/season, country, peakR/tier/ability, optional attribute columns rescaled from
`--attr-range`). Profiles go through the loader's checks (refused ones listed on stderr) into
`mods/data/<id>/archive.json`; same input, byte-identical file. `ExportArchiveToolTests` loads the tool's committed sample.

## 9. Decided (producer, 2026-12-06, D75)

Q1-Q7 as recommended; **Q8: design only for now** (no cards on the board; RG-1 waits with the rest).

| Q | Decision |
|---|---|
| Q1 Names | generated name from the country and decade, never the template's (D72 Q3 kept) |
| Q2 Ceiling | add a hidden ceiling; growth works toward it |
| Q3 Sources | the record + this career by default; archives opt-in per career |
| Q4 Hype accuracy | about one "next X" in four or five reaches the template's level |
| Q5 Entry age | 17 through the pools; youth in P5 |
| Q6 Historical | regens only where the generator already fills |
| Q7 Cross-era | Sandbox only |
| Q8 Order | first "design only"; **amended same day: built with the 1965 work, then one lane keeps going through the phases (§11)** |

### The questions as asked (recommended first)

1. **Names.** A regen gets a generated name and never his template's (keeps D72 Q3) · *or* FM-style: a regen may
   carry a real past player's name.
2. **Ceiling.** Add a hidden ceiling and grow toward it (needed for "next X" to mean anything) · *or* keep age-only
   growth and make hype cosmetic.
3. **Default sources.** Record + this career on, archives opt-in · all on · record only.
4. **Hype accuracy.** Roughly one "next X" in four or five reaches the template's level · more often · less often.
5. **Entry age.** 17 through the pools now, youth later (P5) · build schoolboy tracking with P2.
6. **Historical mode.** Regens only where the generator already fills (recommended) · off in Historical.
7. **Cross-era templates.** Sandbox only · also Living History.
8. **Order.** P1 name pools go to the board now (they fix a live bug class: wrong-country names) and the rest waits
   for the current season work · all phases after the season work · design only for now.

## 10. Risks

- **Ceiling changes balance.** Every generated man gets one; AI squads drift if the spread is wrong. Measured in a
  later season soak, tuned only when playtesters complain (no-early-calibration).
- **Hype spam.** Caps in §5; the paper's existing talking-point budget decides.
- **Real-name sensitivity (1965, living men).** Only compared to, never described; a mod can switch hype names to
  invented-only.
- **Save size.** A is captured at career start and saved with B (not rebuilt at load): a rebuilt A would drift with
  career changes and break save/reload determinism. Hype records are saved too.

## 11. Built with the 1965 start (producer, 2026-12-06, amends Q8)

Producer: "Can we incorporate regens to the current 1965 work, when done keep a lane with work as planned."
The 1965 A track (England/Scotland 1965-66 start at L1, Argentina 1965 riding on it) fills most squads with generated
men (RP-15 banded fill, `AiSquads` for T2/T3). Those men are the first to benefit, so the foundations go in **with A**,
and the rest follows on **one standing regen lane** once A's cards are merged.

**With A (before RP-15 banded fill and the 1965 dry run):**

| Card | What | Model | Needs |
|---|---|---|---|
| RG-1a | `tools/data/build_name_pools.py` + tests: first/last name frequencies per country and decade from every pack's `people.json` → `gamedata/core/names/<country>.json`; a full name equal to a sourced person's is barred | Sonnet | none |
| RG-1b | `NameGenerator` reads country + decade pools (fallback England); `CandidatePools`, `ContractManager` fill, `AiSquads`, `gen_fill.py`, `fill_squad.py` pass country + season; drop `POOL_ALIAS argentina→england` | Sonnet | RG-1a; **before RP-15** |
| RG-3a | hidden `ceiling` (0-1 R scale) on `Player`, optional in the save (old saves derive it from ability + age); every generator assigns it (era spread; sourced men from tier/R and age) | Opus | none |
| RG-3b | `Ageing` grows toward the ceiling (age curve kept as the shape; youth coach multiplier kept); re-pin Ageing tests | Opus | RG-3a; before the 1965 dry run |
| RG-2 | player fame derived from apps, goals, caps, honours, sourced evidence (1965 stars start famous) → `Person.reputation` | Sonnet | none |

**After A: the standing regen lane** (one lane slot, cards in order, each under ~45 min; it never idles while cards remain):
RG-4 profiles (record at load, retirees at retirement) → RG-5 regens in `CandidatePools` (the 1966 rollover of a 1965
career is the first, 1888 careers too) → RG-6 regens in squad fill and `AiSquads` → RG-7 man page provenance line + New
Game World controls (layout test) → RG-8 hype claims on Perception → RG-9 paper + scout lines with stars → RG-10 fame/
wage/interest effects, settle and bust → RG-11..13 archives → P5 youth (era-gated).

**1965 specifics.**
- The Historical window (same country, 40 years back) covers 1925-65; installed English/Scottish record: 1919-20, 1925-26,
  1965-66 packs. 1965 men still playing are not templates until they retire (cooldown rule).
- Argentina's record is 1891, 1893 and 1965 only: when the window holds fewer than ~50 profiles for a country, Historical
  widens to the country's whole record (same country, still never cross-country).
- RP-15 offline fill stays labelled `generated` (D65) but takes RG-1 names and an era archetype shape; runtime regens
  start at the first rollover. Packs never hold regens (rule §4.7).

## 12. P5 youth (design, 7 Dec; cards RG-14..19, no code yet)

Today a regen first exists the day he reaches a door at 17-19 (§4.3). P5 lets the secretary meet him earlier: as a
schoolboy or local lad he is **noted** at 14-16 (D28 Q9: signings 17+, schoolboys only "noted"), followed for a year or
two, and walks into the same pool at 17. Nobody is signed younger than 17 in this phase.

**What the player sees and decides.** A "Boys worth watching" list (a tab on the existing scouting/candidates screen,
not a new screen): name, age, home town, school or works side, words + stars (D46), and a hype line if RG-8 gave him one.
Decisions: keep an eye on him (costs a visit day, nothing else), write to his schoolmaster or father to say the club is
interested (raises his chance to choose us at 17, small), or leave him. At 17 he appears in `CandidatePools` as an
ordinary candidate with a "followed since {year}" line. A man we followed is easier to judge (his sigma is smaller, see
Perception) and may accept a lower first wage. Ignoring a boy costs nothing; he may go to a rival.

**Era gating (dates are sourced where the research has them, else `placeholder` and listed in PLACEHOLDERS).**

| Era | What exists | Source state |
|---|---|---|
| 1888-1890s | schoolboys and local lads are noted (RECRUITMENT_AND_TRIALS `schoolboy` row: Sheffield from 1889, London 1892, wider from 1904); tracked to 17, then the pools. No club youth side | sourced (D28) for the city dates; the rest placeholder |
| 1900s-1950s | works, church and boys' club sides in the home region; reserve sides where a pack's club record shows one; an **intake day** (trial day for boys) only for a club/year with a source | per club and country, else off; any generic date is `placeholder` and marked |
| 1960s (1965 start) | youth sides and an apprentice intake at the sourced clubs; the rest as above | off until a source is found; placeholder otherwise |
| after 1.0 | academies (club-run, cost, coaches, scouting network) | CLUB_GROWTH; **not built in P5** |

Where a club has no sourced youth side or intake day, it simply has the lads-and-schoolboys rule above. Nothing is
invented as history: a placeholder date changes only when the boy can be spotted, never what a club "had".

**Feeds the existing doors, no second generator.** A boy is made by `Regens.Door` exactly as today (profile, template,
ceiling, name pool), only at age 14-16 with his *current* attributes scaled to his age, and stored on the world's
`boys` list. At 17 the stored man (same id, same body) is handed to `CandidatePools` instead of a fresh draw: the pool
takes boys first and fills the rest as now. The share dial (§7) counts boys as regens; turning regens off turns the
list off. Boys' ceilings use RG-3a's field; growth to 17 uses `Ageing` as is.

**AI parity (D31).** AI clubs get the same boys: each AI club in a Full/Quick league notes its own local boys by the same
rule, and a boy we ignore may be taken at 17 by the club nearest his home (seeded, one line in the paper if he was
hyped). Squads/Scores/Names leagues keep §7 (no boys).

**Saved.** The `boys` list (id, regen fields, age, home area, followed-by club ids, our status: noted / written to /
none, year noted) is saved in full like every invented record, optional in the save (old saves start with an empty list
and fill from the next 1 May). No packs change.

**Shown (D46).** Boys carry words + stars from the observer's judgment (`PerceptionStars`, spread follows the
observer), never numbers by default; "believed better than Y" lines reuse RG-9 wording.

| Card | What | Model | Done (player / test) |
|---|---|---|---|
| RG-14 | `Boy` record + `boys` list in the save (optional field); `Regens.Door` can make a 14-16 boy, scaled current attributes, same fork scheme | Sonnet | test: same seed same boys; save/load round trip; old save loads empty |
| RG-15 | yearly intake of boys per region on 1 May (era table gate; `placeholder` dates in one data file, listed in PLACEHOLDERS) incl. AI clubs' own lists | Sonnet | test: no boys before the 1889 Sheffield date, boys after; every Full/Quick AI club has a list |
| RG-16 | "Boys worth watching" tab: list, words + stars, keep-an-eye / write-to-schoolmaster / leave actions (visit-day cost) | Sonnet | player: sees a boy and acts on him; headless layout test of the tab |
| RG-17 | at 17 the boy becomes a `CandidatePools` candidate (same man, "followed since" line, smaller sigma, interest bonus); an ignored boy may go to the nearest AI club | Sonnet | player: the boy we followed is in the pool; test: followed sigma < unfollowed, id continuity, AI take |
| RG-18 | paper and man-page lines for a hyped boy ("a schoolmaster's letter names him the next {label}") reusing RG-8/9 | Sonnet | player: reads the line with stars; test: line printed only from a stored hype fact |
| RG-19 | era gate for youth/reserve sides and intake day: data file per club/year `sourced` or `placeholder`; New Game World row "Youth: sourced only / with placeholder dates" | Sonnet | player: New Game shows the switch; test: sourced-only mode never spots a boy at a club without a source |

Order: RG-14, 15, 16, 17 (playable), then 18, 19. Needs RG-3a, RG-5, RG-6; RG-18 needs RG-8/9. Academies stay out.

**Open questions (producer decides; default first).**
- **Q-P5-1 Age of noting.** 14-16 (schoolboy range, D28) · 12-16 · 15-16 only. Default: 14-16.
- **Q-P5-2 Boys before the sourced dates.** None before Sheffield 1889 / London 1892, other regions use the placeholder
  1904 date · none before 1904 anywhere · same from 1888. Default: first.
- **Q-P5-3 Writing to a schoolmaster.** Small seeded bonus to choose us at 17, no money · costs a small fee · not in P5.
  Default: bonus, no money.
- **Q-P5-4 Share of boys among regens.** All regens come as boys where the era allows · only a third (the rest still
  arrive at 17 by the old path) · all. Default: a third at first (placeholder), so nothing breaks if the tab is ignored.
- **Q-P5-5 Intake day / youth sides before sourced.** Placeholder dates marked, off in "sourced only" · off until
  sourced. Default: off until sourced; the switch in RG-19 exists so the producer can turn placeholders on.
- **Q-P5-6 Younger signings for 1965.** Keep 17 · allow apprentice 16 from 1965 where sourced. Default: keep 17.
