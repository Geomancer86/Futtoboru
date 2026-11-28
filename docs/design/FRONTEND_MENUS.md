# Front-end menus rework (U-20)

Status: **proposal, waiting for the producer** (theme pick + lifting D12 "skin unchanged").
Scope: everything outside a running career: splash, main menu, new career, load, settings, credits.
In-game screens come later and reuse the same toolkit (U-20g).

## 1. What is wrong today (develop d5d2acea)

| Screen | Problems |
|---|---|
| `MenuScreen` | Five default tixel buttons (~110 px wide) in the middle of a black screen. No title or logo, nothing to look at. Continue is missing, so a returning player has to go Load → pick → Load. Six orange social links stacked bottom right. The build line reads "Match Engine v0.1.0 · Build #0 · Commit: unknown" (screenshot tour build) and names the engine, not the game. |
| `SplashScreen` | Not used (commented out in `Futtoboru.changeScreen`); `bg.splash` is pure red. |
| New game (4 screens) | Season → (New manager, a separate screen) → Countries → Overview. Every step is a centred column of label/select pairs. No progress indicator, no summary, `Back` and `Start Game` drift to opposite corners. The start date shows a clock ("04:00:00 AM"). The club select box is empty until you pick a role. Start-game logic (≈350 lines) sits inside a click listener in `NewGameOverviewScreen`. |
| `SettingsScreen` | Three tables side by side: Graphics, Mods (= language) and **Debug logging (18 checkboxes) shown to players**. It still carries DarkBlade RPG switches: day/night tint, damage counters, debug physics/pathfinding/sight, shadows. No Apply/Revert: a resolution change applies at once with no way back. |
| `LoadGameDialog` | Plain rows with Load/Delete buttons on each line; a damaged save gets the same row with the error as text. No selection, no details, no newest-first order. |
| All | One flat black colour, VisUI 13 px bitmap font scaled by `fontScale` (blurry at 150 %+), no hover feedback beyond the tixel tint, no screen transitions, no sounds, no keyboard navigation on the menu. |

## 2. What DarkBlade does (pattern to port, D23/D24)

DarkBlade keeps tixel as the base skin and restyles every widget at runtime with code-drawn drawables:

- **Code-drawn skin**: shapes (`rect`, `rounded`, `circle`, `stroke`, `union`, `minus`) rasterised into a `Pixmap` with supersampled anti-aliasing and optional vertical gradients, wrapped as `NinePatchDrawable`s. No image files.
- **Tokens per theme** in `ui/themes/<id>.json`: `background`, `backgroundEdge`, `glow`, `panel`+alpha, `border`+alpha, `text`, `textDim`, `accent`, `focus`, `danger`, `success`, fonts + sizes, `radius`, `shadow`, `scrim`, motion times. Frame style per theme: `FLAT` (hairline + accent), `IRON` (bevelled frame), `STOCK` (plain VisUI).
- **One walker** `shell(root)` restyles a finished widget tree (buttons, check boxes → switches, sliders, select boxes, scroll panes, fields, labels) and attaches the UI-sound listener. Screens keep building ordinary `VisTextButton`/`VisLabel`; extra pieces: `primary()`, `quiet()`, `panel()`, `card`, `heading(text)` (accent label + rule fading right).
- **Backdrop**: 256² radial gradient `background → backgroundEdge` with two soft glows and fine grain, stretched full screen behind the stage.
- **FreeType fonts** (Inter body, Cinzel headings, both SIL OFL) generated at `size × uiScale` and drawn at `1/scale`, so text is sharp at every UI scale; fallback to the bitmap font.
- **Motion**: 0.12–0.18 s smoothstep fades/pops, screen cross-fade with an input blocker, all off with "reduce motion".
- **Synthesised UI sounds** (hover, confirm, back, toggle, error), no sample files.
- **Settings**: tabs, label | control rows, segmented controls, changed-from-default dot, help line for the focused row, pending changes + Apply, 15 s "keep this display mode?" revert, full keyboard/pad navigation.
- **Reference counted skin per (theme, scale)**: screens `acquire()`/`release()`; changing theme rebuilds the current screen.

## 3. Proposed design (mockups: private canvas, link in the producer thread)

### 3.1 Themes (pick one default; all ship, switchable in Settings)

| Theme | Feel | Ground / text / accent |
|---|---|---|
| **Pavilion** (recommended default) | Dusk at a Victorian ground: deep pitch green, cream text, brass accent | `#14251b`→`#020403` / `#ece5d3` / `#c8a85a` |
| **Broadsheet** | Light theme, an 1888 sporting paper: newsprint ground, ink text, red accent (re-uses the ticker's newsprint tokens) | `#efe7d2`→`#c9b993` / `#2b2620` / `#8b1a1a` |
| **Ledger** | Club secretary's account book: ink-navy ground, cream text, gilt accent | `#15203a`→`#020306` / `#e8e2d4` / `#d9b56b` |
| **Classic** | Stock VisUI/tixel, the safety net | today's look |

Option for in-game screens: accent taken from the player's club kit colours (data from H-03).
Fonts: Cinzel (titles, headings) + Inter (everything else); both OFL, licence files go next to them and into Credits.

### 3.2 Main menu
- Left: **FUTTOBORU** wordmark (Cinzel 64) with "The Football League · 1888" under an accent rule; one 300 px button column grouped by spacing: **Continue** (primary, shows the latest save: slot + game date; hidden when there is none) · New career · Load game | Settings · Credits | Quit to desktop. Dev mode adds "Match engine debug" in its own group.
- Right: **Last career** card (club crest/initials, manager, date, competitions, ground) and a **From the archive** line drawn from history data (H-01), changing each launch.
- Background: a code-generated ground at dusk (mill chimneys, pavilion, pitch in perspective, crossbar goals without nets, 1888-correct), from the H-02 ground-art generator, behind a vignette that keeps the left column readable.
- Footer: build line from `BuildInfo` (fix the "Build #0 / unknown" values), key hints, three quiet links (Patreon, GitHub, site) instead of six orange lines.
- Keyboard: ↑/↓ move focus, Enter opens, Esc asks to quit.

### 3.3 New career (one screen, four steps)
Replaces `NewGameSeasonScreen`, `NewManagerScreen`, `NewGameSetupScreen` and `NewGameOverviewScreen` with **one** wizard screen:
1. **Season**: one card per season pack (title, one-paragraph description, start date without a clock, sources); future seasons shown locked.
2. **Manager**: saved managers on the left, create form inline on the right (name, date of birth, country + town). No separate screen.
3. **World**: country cards with what each adds (competitions, clubs); countries without data shown disabled.
4. **Your start**: background as chips (the seven `playerSelectable` professions, each with a one-line meaning; "Manager" notes the 1888 title was secretary), starting club as a crest grid filtered by role and country, "start unattached and apply for posts" option (J-01 job board).
- A **summary panel** on the right fills in as you go (season, start, manager, world, competitions, clubs · players, background, club).
- Stepper at the top (click any finished step), footer: Main menu (quiet) · Back · Next / **Start career** (primary). Esc = Back, Enter = Next.
- Start-game logic moves out of the click listener into `NewCareerBuilder` (core, tested headless) so the UI only gathers choices.

### 3.4 Load game
Modal over the menu (scrim): save list newest first on the left (badges AUTO, DAMAGED), details of the selected save on the right (club, manager, game date, season, saved on, game/save version), one Load (primary) and one Delete… (confirm) instead of buttons on every row. A damaged save shows an explanation and disables Load. ↑/↓, Enter, Del.

### 3.5 Settings
One window, tabs: **Display** (window mode, resolution, interface size, VSync, frame limit) · **Look & sound** (theme with live preview, club-colour accent, UI sounds, screen fades) · **Gameplay** (match result: instant / engine beta, autosave, pause on important mail, money format) · **Language** (language, date format, language mods) · **Accessibility** (reduce motion, text size, high contrast, colour-blind-safe ratings) · **Developer** (only with `-Dfuttoboru.dev=true`: debug logging, table outlines, match engine debug).
Rows: changed-from-default dot · label · control · help line on hover/focus. Footer: Restore this tab · "N unsaved changes" · Back · Apply. Display changes get the 15 s keep/revert prompt. **Removed**: day/night tint, damage counters, debug physics/pathfinding/sight, shadows.
Settings that do not exist yet in the game (VSync, frame limit, money format, pause on mail, accessibility options) are proposals; each one ships only with the code behind it.

### 3.6 Splash and credits
Splash: 1.5 s fade of the wordmark on the theme ground, skippable, preloads fonts/skin. Credits: team, sources, and the licences (Inter, Cinzel, tixel, libGDX, VisUI, FreeType).

## 4. Implementation slices (each = one `ws/` branch, each extends the UI playthrough)

| Slice | Content | Notes |
|---|---|---|
| U-20a | Toolkit: `gdx-freetype` dependency, `ui/shell/` package (`ShellSkin` rasteriser + walker, `UiFonts`, `Motion`/`PopAction`, `ScreenFade`, `UiSounds`), `ui/themes/*.json`; current `UiTheme` tokens stay and gain the shell tokens | ported from DarkBlade with origin lines (D24); unit tests for theme parsing; Classic = no change |
| U-20b | Main menu + splash + credits + Continue | needs `SaveSlots` "latest" query |
| U-20c | Load game window | `SaveSummary` already has most fields |
| U-20d | Settings window + `PendingChanges` + display revert; RPG switches and their prefs removed | debug logging moves to Developer |
| U-20e | `NewCareerBuilder` extracted (core, headless test) | touches start-game code: coordinate with BOOK3PRO on the board first |
| U-20f | New career wizard on top of U-20e | old 4 screens deleted |
| U-20g | In-game screens dressed by `shell()` (top bar, tables, dialogs) | after the producer approves the front end |

Done = 1280×720 and 2560×1440, keyboard-only path through every front-end screen, the jar walked by the PM (not just tests).

## 5. Decisions needed
1. Default theme: Pavilion / Broadsheet / Ledger (all ship either way).
2. Lift D12 "skin unchanged" for the front end now and in-game later (U-20g).
3. Merge the four new-game screens into one wizard (U-20f), and ship Continue on the main menu.
