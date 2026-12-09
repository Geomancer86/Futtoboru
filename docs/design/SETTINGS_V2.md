# Settings & World Setup v2 (SET-DESIGN)

Design only — no code. The umbrella for the options the game offers, how they are grouped, their defaults, and how
each one maps to a backing system. It ties together four companion design docs:

- [WORLD_DIVERGENCE.md](WORLD_DIVERGENCE.md) — how closely the world follows real history (faithful ↔ free ↔ random).
- [ERA_ECONOMY_MONEY.md](ERA_ECONOMY_MONEY.md) — £sd money, inflation modes, commodity standards.
- [FOUNDER_INSTITUTION_CLUBS.md](FOUNDER_INSTITUTION_CLUBS.md) — company/works/church/school-founded clubs and their backing.
- [MATCH_AUDIO_GRAPHICS.md](MATCH_AUDIO_GRAPHICS.md) — match sound and the viewer's graphics options.

Checked against the Settings screen on develop (U-20d: tabs Display / Look & sound / Gameplay / Language / Developer)
and the New Career wizard (U-20f: Season / Manager / World / Your start). Nothing was run.

## 1. Principles (from [VISION.md](../VISION.md))

1. **Era truth is the default; realism/modern options are opt-in and labelled.** VISION "Never: no anachronisms by
   default — a modern option may exist only in Settings, labelled as an anachronism, off at New Game." Every option
   below carries one of three era labels: **Period** (true to the season, always on), **Realism** (a deeper historical
   model the player can turn down for pace/clarity, on or off per taste), **Anachronism** (not of the era; off at New
   Game, labelled).
2. **History starts the world, it never scripts it** (pillar 2). So the *default* world is: real sourced start state,
   then pure simulation. Anything that steers the world toward real later events is a labelled departure (see
   WORLD_DIVERGENCE), never the default.
3. **Words first, stars and figures on request** (D46). The game judges with words + 1-5 stars; raw figures are shown
   only when "Show figures" is on. Settings choose the *form* of what is shown, never fabricate precision.
4. **A screen reads a pure data class; an option flips one field.** No option changes a seeded result silently.
5. **Two lifetimes.** A **World option** is chosen at New Game and then fixed for that save (it shaped the world).
   A **Preference** can change any time (it only changes presentation or input). The screen must make which is which
   obvious, and show World options read-only in-game with "set when the career began".

## 2. Where options live

| Surface | Holds | Lifetime |
|---|---|---|
| **New Career › World setup** (expands U-20f step 3) | season, divergence, generation, economy/inflation, institution realism, a Realism preset | **World** — fixed after kick-off |
| **Settings** (front-end and in-game, U-20d) | display, match audio, graphics, language, accessibility, "show figures", developer; a read-only mirror of the World options | **Preference** — any time (World rows read-only in-game) |

Rationale: the economy model, the divergence mode and whether clubs are sourced or generated *define the world* — they
cannot flip mid-career without breaking determinism and saves (rule 4, save `saveVersion` discipline). Presentation
(sound, graphics, language, words/figures) is free to change.

## 3. New Career › World setup (the expanded step 3)

A single **Realism preset** dial sets the group; "Custom" opens the rows. Presets:

| Preset | Divergence | Economy / inflation | Institution backing | Generation | For |
|---|---|---|---|---|---|
| **Historical** (default) | Faithful start, free world | Period £sd, inflation On (historical) | Realism: light backing | Sourced packs | the intended game |
| **Balanced** | Faithful start, free world | Period £sd, inflation Reduced | off | Sourced packs | smoother pace |
| **Sandbox** | Fully random | £sd, inflation Off | off | Generated world | a fictional league |
| **Custom** | — any row — | — | — | — | tinkerers |

Rows (each: control · default · era label · backing doc):

- **Start season** — select (1888-89 … available packs) · 1888-89 · Period · data packs.
- **World divergence** — segmented: Faithful start / Guided (plausible history) / Fully random · *Faithful* · Guided =
  **Anachronism-style departure, labelled** · WORLD_DIVERGENCE.
- **World source** — segmented: Sourced clubs & players / Generated · *Sourced* · Realism/Period · WORLD_DIVERGENCE.
- **Money & inflation** — segmented: Off / Reduced / Historical · *Historical* · Period(£sd)+Realism(drift) · ERA_ECONOMY_MONEY.
- **Commodity & macro economy** — toggle (post-1.0, hidden until a pack supports it) · off · Realism · ERA_ECONOMY_MONEY.
- **Institution backing** — segmented: Off / Light / Full (a club's fortunes track its founding works/church/company) ·
  *Light* · Realism · FOUNDER_INSTITUTION_CLUBS.
- **Seed** — number (optional, for reproducible worlds) · random · — · RandomSource.

A one-paragraph "What this world will be" summary updates live (reuses the wizard's summary panel). Every non-default
or Anachronism choice is badged on the New Career summary and written to the save header so a "why" line can cite it.

## 4. Settings tabs (v2)

Keeps U-20d's shell and tab mechanics; adds a **Match** tab and an **Accessibility** tab, and a **World** read-only
mirror.

### Display (Preference)
window mode · resolution · interface size (UI scale) — unchanged (U-20d). Add: **frame-rate cap** (Period n/a; perf).

### Look & sound (Preference)
theme (Pavilion/Broadsheet/Ledger/Classic) · reduce motion · UI sounds on/off · screen fades — unchanged (U-20d).
Add **master volume** here; match-specific audio lives under Match.

### Match (Preference) — NEW, from MATCH_AUDIO_GRAPHICS
- **Match audio**: master/crowd/effects sliders, mute; whistle, crowd by attendance, goal roar. Era: **Period** (no
  anachronistic commentary). Default on, low volume.
- **Graphics quality**: preset Low/Medium/High + custom: crowd density, shadows, weather/fog VFX, pitch wear, player
  sprite scale, interpolation/tick, camera mode/zoom. Maps to existing `GraphicsQuality`/`VfxSwitches` where present.
- **Match engine**: Instant result / New (ECS, beta) — moved here from Gameplay (it is about the match). Default Instant
  until E-06.

### Gameplay (Preference)
- **Show figures** (words ↔ words+stars ↔ figures) — the D46 display dial. Default *words+stars*. Period-neutral.
- **Autosave** (Off/Monthly/Weekly) · **Pause on important mail** · **Stop rules** (which events stop Continue; PT1-06).
- **Date & money format** (1 April 1888 / 01-04-1888; £ s d / decimal) — money format is Period by default (£sd).

### World (read-only in-game mirror) — NEW
Shows the World options this save was created with (season, divergence, economy, institution backing, source, seed),
each with "set when the career began, {date}". No controls. Gives the player (and the "why" lines) one place to see the
rules their world runs under.

### Language (Preference)
language · date format · language mods — unchanged (U-20d).

### Accessibility (Preference) — NEW (promote from the U-20 proposal)
reduce motion (mirror) · text size · high-contrast · colour-blind-safe ratings (blue→orange not red→green) — aligns with
D46 star colours.

### Developer (Preference, dev flag only)
debug logging · table outlines · match engine debug screen — unchanged (U-20d).

## 5. D46 (words + stars) in Settings

The rating *surfaces* (player quality, committee mood, finances, form) live on the game screens, not in Settings. The
only Settings touch-point is the **Show figures** dial (§4 Gameplay): *words* / *words + 1-5 stars* / *figures*. Star
spread follows the observer (`PerceptionStars`) wherever a rating is shown; Settings never changes the spread, only
whether stars and/or figures accompany the words. Colour-blind-safe star colours are an Accessibility toggle.

## 6. Save, keys, guards

- **Save:** World options go in the save header (new optional fields; `saveVersion` stays 3 where possible, else bump
  with a migration — decided in each backing doc's slice). Preferences stay in `PreferencesManager`, never in the save.
- **Language:** every label/help/era-label string in all four bundles (en_us, en_uk, sp_sp, sp_la). Keys to add are
  listed in each backing doc; this doc owns the tab/preset/world-row keys (`settings_tab_match`, `settings_tab_world`,
  `settings_tab_accessibility`, `newgame_preset_*`, `world_divergence_*`, `world_source_*`, `settings_show_figures_*`,
  `world_row_set_when_*`). Dates/money via `GameFormat`; colours/sizes from the theme (guards: `LanguageBundleKeysTest`,
  `UiThemeTest`, `GameFormatGuardTest`).
- **Each screen reads a pure data class; one engine/pref call per action** (CLAUDE.md "No UI code changes the game").

## 7. Phasing (feasible before 15 / 23 Dec vs post-1.0)

**Dec season candidates (small, option-plumbing + the cheap wins):**
- The **Match tab** + expose existing graphics switches; basic match audio (whistle/crowd/goal) if the audio base lands.
- **Show figures** dial wired to D46 surfaces.
- **Money format** correct £sd + a simple **inflation Off/Reduced/Historical** toggle (if ERA_ECONOMY's small slice lands).
- **World read-only mirror** + badging World choices on the New Career summary (cheap, high clarity, serves "why").
- **Accessibility tab** (text size, high-contrast, colour-blind ratings) — supports the Fri 4 Dec playtest.

**Post-1.0 / later packs:** world divergence Guided & Fully-random modes, generated world, commodity/macro economy,
full institution-trajectory backing. These are big and are staged behind sourced packs and the engine work (D45).

## 8. Open questions for the producer

**Resolved (producer, 2026-12-02, ROADMAP D48):**
1. Default **Realism preset = Historical**.
2. **Guided (plausible history) is allowed** — as a labelled option, off at New Game, that only leans AI off-pitch
   choices and never touches a played match; **post-1.0** (see WORLD_DIVERGENCE DIV-D2).
3. **Match engine** row lives **under Match** (shipped, CRAM-MATCH-UI).

**Still open:**
4. How far to take the **commodity/macro economy** — flavour only, or a real driver of club finance? (Scope/phase.)
