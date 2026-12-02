# Match presentation options: audio and graphics

_Lane DSN-match-presentation, WORKSTATION, 2026-12-02. Design only, nothing built. Public-safe._

What the player can hear and tune while a match is on screen, and where those options sit in Settings.
Read with `docs/design/MATCH_VIEWER_PLAN.md` (the viewer and its knobs), `docs/design/MATCH_DAY.md` (the three ways
to follow a match), `docs/design/FRONTEND_MENUS.md` §3.5 (the Settings window) and `docs/design/SETTINGS_V2.md`
(the Settings redesign; not on `develop` when this was written, so the tab layout in section 4 is this lane's
recommendation and SETTINGS_V2 has the last word on rows it also covers).

**Two producer decisions this design has to respect, and one it asks to change:**

- **SND-00 (2026-11-28, branch `b3/SND-00-sound-design`, `docs/design/SOUND_DESIGN.html`, never merged, parked).**
  The producer heard a pure code-synthesis demo and rejected it ("worse than a NES game"). Decision: **real recorded
  samples, SNES quality or better**; copy-port DarkBlade's audio core; diegetic band only. Then the CC0 reference set
  also failed the listen (only the ball kicks passed; the crowd was the worst) and sound was parked with the sample
  source undecided. Its engine-side design (cue tap, buses, crowd zones) still holds and this page builds on it.
- **`docs/design/SEASON_DEC_2026.md`, OUT list: "Sound. Not gameplay."** Sound is out of the December season today.
- So the December audio slice in section 5 **needs a producer answer** (question Q-A1 there) before a lane starts.
  The graphics half needs none: it only exposes switches that exist.

**D46 does not apply here.** Words + stars rate things the game judges (men, clubs, grounds). A volume or a quality
level is a setting the player owns, not a judgement, so these rows get no word and no stars: a plain control and a
help line.

---

## 1. Current state (read from `origin/develop`, 2026-12-02)

### 1.1 Audio: none
| Thing | State |
|---|---|
| Sound playback | **No audio code at all.** Nothing in `futtoboru-core` or `futtoboru-desktop` touches `Gdx.audio`, `Sound` or `Music`. |
| `darkblade/screens/tables/SoundSettingsTable` | A leftover panel: a master slider whose save call is commented out, and three bare labels (music, effects, UI). Hidden since U-08; no screen builds it. |
| `PreferencesManager` | `settings.master_sound_level` is read and written (default 100). **Nothing reads the value.** |
| Language keys | `sound_settings`, `master_sound`, `music_sound`, `effects_sound`, `ui_sound` exist in the four bundles, unused. |
| UI sounds | `FRONTEND_MENUS.md` plans synthesised UI sounds (`UiSounds`, U-20a). The class is not in `ui/shell/`. |
| Settings tab | The tab is already called **"Look & sound"** and holds no sound row. |
| Desktop launcher | No `setAudioConfig` call (libGDX default: 16 simultaneous sources). |

### 1.2 Graphics: the knobs exist, the player cannot reach them
| Thing | State |
|---|---|
| `ui/gfx/GraphicsQuality` + `gfx/quality.json` | Four levels (`low`, `medium`, `high`, `ultra`), file default `high`, 11 modules. Live switching works (`select`). |
| `ui/gfx/VfxSwitches` | One switch per module, a master switch, `reset()`. **Nothing in the game calls `setModule` or `setMaster`.** |
| Who picks the level | `MatchWatchView` does `new ViewFrame(GraphicsQuality.load())` and never calls `select`. A played match always runs at `high` unless `-Dfuttoboru.gfx.quality=<level>` is given. Only `ViewerDebugApp` switches levels. |
| Software-renderer fallback | `GraphicsQuality.adoptRenderer(String)` exists and is tested, but **no caller**: a machine drawing with the CPU (llvmpipe, "Microsoft Basic Render") still gets `high`. Finding G-1, section 3.4. |
| Declared but unread modules | `particles`, `light` and `camera_fx` are in `quality.json`; no draw pass reads them yet (their passes are not built). `camera_fx.shake` is declared, but `GoalMoment` kicks `CameraShake` without asking it. |
| Camera | `ViewCamera`: 10 px/m (D29), a wide 5 px/m view (`setWide`), whole-pixel magnification picked from the window (`magnificationFor`). Wide and manual magnification are reachable only in `ViewerDebugApp`. |
| Labels | `LabelPass.Mode` BALL / ALL / OFF, key `L` in the watch screen, saved as `game.label_mode`. The one viewer option a player can change today. |
| Speed | 1x / 2x / 4x (keys 1, 2, 4), Space pauses, R replays. Not saved. |
| Frame pacing | `DesktopLauncher`: VSync on, foreground FPS = the monitor's refresh rate. No setting. |
| Kill flag | `-Dfuttoboru.gfx.off=true` turns every module off (plain pitch, actors, ball). |

---

## 2. Match audio

### 2.1 Rules
1. **Diegetic only.** The player hears what a man at the ground heard: the crowd, the ball, the men, the whistle,
   the town. No commentary voice, no public address, no score music during play (VISION "era truth"; radio
   commentary starts in 1927). The reporter's "voice" stays text (`match/watch/Commentary`).
2. **Sound reads, never writes.** Audio lives on the view side like a draw pass. The simulation never sees it, variant
   picks use the viewer's cosmetic random, and the state hash is the same with sound on, off or absent.
3. **Silent machines work.** With `Gdx.audio == null` (headless tests, Jenkins under xvfb) every call is a no-op;
   a `SoundLog` records what would have played so tests need no device.
4. **Every sound is data** (`resources/audio/sounds.json`: cue id → files, gain, pitch range, max voices, bus, first
   and last season). An unknown cue id fails a test, like the viewer's VFX rule.
5. **Licence-clean, with a source per file** (section 2.6).

### 2.2 The soundscape of 1888-89
| Element | What is heard | Driven by (exists today) | Era note |
|---|---|---|---|
| Crowd bed | A low murmur of standing men; louder and denser with the gate | `ViewFrame.crowdSize()` (the gate), `CrowdSystem` sections (density, home share, mood) | No chants, songs, drums or horns. Shouts and applause only. Rattles off unless sourced for the season. |
| Crowd swell | The murmur rises as the ball nears a goal | ball x against `CameraDirector.GOAL_ZONE_M` (30 m) | |
| Goal roar | A roar from the scorer's supporters, a groan from the others, applause after | `GoalMoment` (`CHEER_S` 4 s, `CHEER_REACH_M` 45 m), `MatchEvent` GOAL / DISPUTED_GOAL | No net until 1891: no swish. |
| Near miss | A short "ooh" | `MatchEvent` SHOT / SAVE, frame contacts | |
| Whistle | One blast at kick-off and for an upheld appeal, a long one at half-time, three at full time | `MatchEvent` KICK_OFF, FOUL, OFFSIDE_APPEAL, HALF_TIME, FULL_TIME | The referee stands off the pitch until 1891; pan it to his spot. Whistle type: to source. Umpires raise a flag: silent. |
| Ball | Kick, header, bounce, keeper's catch | `ActionRecord` KICKED / HEADED / CAUGHT / BOUNCED, foot speed, `ViewFrame.wetness()` | Laced leather: a dull thud, lower when wet. |
| Goal frame | A wooden knock | frame contacts | Wood, never a metal clang. |
| Charges | A thud; a man going down | `ContactRecord` | Shoulder charges are fair play: frequent. |
| Half-time | The long whistle, the crowd settles to talk | `MatchEvent` HALF_TIME, the half-time pause in the watch screen | A band on big days is post-1.0. |
| Weather and town | Rain hiss, wind, a far train or mill hooter | `ViewWeather.Kind`, the ground's skyline | Low level; post-1.0. |

Season layers: a cue carries `from` / `until` seasons, so the 1891-92 pack adds the net and the referee's whistle on the
pitch without code.

### 2.3 Loudness from the gate and the ground
- **Gate:** crowd gain = `clamp(sqrt(gate / 10000), 0.15, 1.0)`. 10,000 is the reference full ground; 3,000 gives
  0.55 and 500 gives 0.22. The square root keeps a small gate audible and a big one from clipping. `placeholder`.
- **Ground:** one factor per ground, 0.8 (open field, ropes) to 1.2 (stands on both sides), from the ground's
  enclosure in the grounds data when that field exists (`GROUNDS_DATA_PROPOSAL.md`); 1.0 until then. `placeholder`.
- **Mood:** the bed crossfades between murmur, excitement and jeer by the sections' mood; home and away shares decide
  who roars at a goal. December uses one global bed (average mood, home share); zones come later (section 5).
- **Weather:** rain thins and dulls the crowd (gain x 0.85) and adds the hiss.

### 2.4 Buses, volume and mute
Four sliders the player sees, one more bus inside. Stored 0-100, gain = `(value / 100)^2` (so 50 sounds like half).

| Bus | Carries | Preference key | Default |
|---|---|---|---|
| Master | everything | `settings.master_sound_level` (exists) | 100 |
| Crowd | crowd bed, roars, groans, applause; weather and town ambience; the band, when it comes | `settings.bus_sound_level.crowd` | 80 |
| Effects | ball, frame, charges, whistle | `settings.bus_sound_level.effects` | 100 |
| Interface | button, toggle, error, letter arriving (the `UiSounds` of `FRONTEND_MENUS.md`) | `settings.bus_sound_level.ui` | 60 |
| Mute | one switch over all buses; keeps the slider values | `settings.sound_mute` | off |
| Mute in background | silent while the window has no focus | `settings.sound_mute_unfocused` | on |

The key scheme is the one SND-00 took from DarkBlade (`settings.bus_sound_level.<bus>`). A goal ducks effects by 6 dB
for 1.5 s under the roar. Volume changes apply at once while the slider moves (a preview blip on release), unlike
display changes, and still count as pending until Apply so Back can drop them.

### 2.5 Audio by match mode
| How the match is followed (`MATCH_DAY.md` §2.1) | Match audio |
|---|---|
| **Result only** (instant result) | **None.** No pitch, no crowd: nothing to hear. Interface sounds only. |
| **Minute by minute** (the newsprint ticker on the instant result) | **None in December.** Post-1.0 option, off by default: a crowd bed and a roar or groan as each goal is revealed. It must never play a sound the instant result did not produce (it knows goals only). |
| **Watch** (ECS viewer) | The full soundscape, tied to `MatchWatchView`. |

In the watch screen:

| State | Rule |
|---|---|
| Pre-match card, walk-out, toss | Crowd bed fades in over 2 s; no effects until the kick-off whistle. |
| 1x | Everything. |
| 2x | Everything except soft touches; no pitch shift (samples are not sped up). |
| 4x | Crowd bed, whistles, shots, goals. |
| Pause (Space, half-time talk, stats) | One-shots stop; the bed drops to 20 %. |
| Skip to result | The bed fades out in 0.5 s; one full-time whistle; then silence. |
| Replay | Cues replay from a ring kept beside `ReplayBuffer` (same tick index), so a replay sounds like the live play; the live bed sits under it at 30 %. |
| Leaving the screen | Every match voice stops in `dispose()`. |

### 2.6 Synthesised in code or sample files
| | Code-synthesised | Recorded samples |
|---|---|---|
| Licence | Cleanest: ours, GPL-3.0 with the code | Needs a source and a licence per file |
| Size, modding | A few kB; not moddable by ear | Megabytes; a modder swaps a file |
| Quality | **Rejected for match sounds by the producer (SND-00)** | The bar: "SNES quality or better" |
| Good for | Interface blips (DarkBlade's synthesised UI sounds, planned in `FRONTEND_MENUS.md`); a test tone | Ball, crowd, frame, whistle |

**Recommendation: a hybrid, as already decided.** Interface sounds are synthesised in code (no files). Match sounds
are samples. A synthesised pea whistle may be offered to the producer's ear as a stopgap, nothing else.

**Asset rules (the audio analog of the D26 art rule: ours or clean, never an imitation):**
1. Only **CC0 / public domain** recordings or **recordings made for this repo** go into the public repo. CC-BY needs
   a producer decision and a credits list (SND-00 Q1, still open).
2. `audio/sources.json` lists every file: author, source URL, licence, date fetched, what was cut from it. A file
   without an entry fails a test; a tool check refuses NC, ND, SA and unknown licences.
3. **No commercial library files** (they forbid loose redistribution) and **no DarkBlade assets** in this repo
   (`MATCH_VIEWER_PLAN.md` §6). A private pack, if ever wanted, lives in the private repo under `PRIVACY.md`, and the
   public build must run complete without it.
4. No broadcast, film or game rips; no recordings of a modern stadium with chants or a tannoy (also wrong for 1888).
5. No machine-generated audio of unknown training origin (as D26 says "no GPT art").
6. The crowd is the open problem: no CC0 recording of a large, chant-free outdoor crowd passed the producer's
   listen. Honest options: record one (a local match, a phone), layer several small-group CC0 takes, or wait.

---

## 3. Graphics and viewer options

### 3.1 Every lever, and where it lives
| Lever | Exists as | Read by | Player can set it today | Proposal |
|---|---|---|---|---|
| Quality preset | `GraphicsQuality` levels low / medium / high / ultra | every pass | No (`-D` only) | **Expose**: Auto / Low / Medium / High. Ultra stays a `-D` level until a measurement shows a visible gain. |
| Crowd on/off | module `crowd` | `CrowdPass` (far and near) | No | **Expose** (toggle) |
| Crowd animation share | knob `crowd.animated` 0.25 / 0.5 / 1 / 1, `ticks` 2 / 1 / 1 / 1 | `CrowdPass` | No | Follows the preset |
| Crowd density (figures drawn) | none: the figure count follows the gate, up to `CrowdPass.CAPACITY` 16,000 | — | No | **New** knob `crowd.drawn` (share of figures drawn: 0.35 / 0.6 / 1 / 1). The gate number and the sound never change with it. |
| Touchline people and props | module `touchline` | `TouchlinePass` | No | **Expose** inside "Ground detail" |
| Skyline | module `skyline` | `SkylinePass` | No | **Expose** inside "Ground detail" |
| Chimney smoke | module `smoke` (`chimneys`, `density`) | `SkylinePass` | No | Inside "Ground detail"; amount follows the preset |
| Shadows | module `shadows` | `ShadowPass` | No | **Expose** (toggle). The **ball's shadow stays on** when off: it is how the ball's height is read (needs a small code change: today the switch drops all shadows). |
| Rain and snow | module `weather` (`cap`, `density`, `ticks`); off at Low | `WeatherPass` | No | **Expose** "Weather effects" (toggle). The weather tint stays, so a wet day still looks wet. |
| Fog banks | module `fog`; banks off at Low | `FogPass` | No | Under the same "Weather effects" toggle. Fog stays cosmetic (viewer plan, producer answer 6). |
| Pitch wear and marks | module `marks` (`cap` 0 / 128 / 256 / 512, `ticks`) | `MarksPass` | No | **Expose** "Pitch wear" (toggle) |
| Particles (mud, dust) | module `particles`, declared | no pass yet | — | Reserved; joins "Pitch wear" when built |
| Dusk light, lamps | module `light`, declared | no pass yet | — | Reserved; follows the preset |
| Camera shake | `CameraShake`, kicked by `GoalMoment`; knob `camera_fx.shake` declared, unread | `CameraPass` | No | **Expose** "Camera shake" (toggle), and **Reduce motion** (Look & sound, exists) forces it off. Wire the knob. |
| Camera distance | `ViewCamera.setWide` (10 or 5 px/m) | camera | No (debug app only) | **Expose** "Camera": Close / Wide |
| Zoom (pixel size) | `ViewCamera.setMagnification`, `autoMagnification`; `CameraZoom` keeps whole pixels | camera, `SpriteScale` | No | **Expose** "Pixel size": Auto / 1x / 2x / 3x, capped to what fits the window |
| Player sprite scale | `SpriteScale` picks the 1x or 2x sheet from px/m and magnification | actors | No | **Not a setting.** It follows Camera and Pixel size; a free scale would break pixel alignment. |
| Camera follow, goal zoom | `CameraDirector` (lead 7 m, goal lens 1.07) | `CameraPass` | No | Not a setting. Reduce motion turns the goal zoom off. |
| Name labels | `LabelPass.Mode`, `game.label_mode`, key `L` | `LabelPass` | **Yes** (key only) | Add the row to Settings |
| Feed level | `game.feed_level` KEY / EXTENDED / FULL | ticker text | Stored, no row | Add the row (belongs to `MATCH_DAY.md` §2.1) |
| Match speed | 1x / 2x / 4x, not saved | `ViewerClock` | In the watch screen | Save the last speed (`game.watch_speed`) |
| Interpolation | `InterpolationPass`, always on | every pass | No | **Not a setting.** Off would show 30 Hz steps; it costs almost nothing. |
| Simulation tick rate | 30 Hz, ball 60 Hz substeps | sim | No | **Never a setting.** It is part of the seeded result (producer answer 9). |
| Sim time budget | `ViewerClock`: 8 ms a frame, 16 steps, 60 backlog | viewer | No | Not a setting. A slow machine slows the match, not the frame rate. |
| Effect update rate | knob `ticks` per module, through `TickGate` (1/60 s view ticks) | passes | No | Follows the preset |
| VSync | `DesktopLauncher.useVsync(true)` | launcher | No | **New** row, Display tab |
| Frame limit | `setForegroundFPS(refresh rate)` | launcher | No | **New** row, Display tab |
| Resolution, window mode, interface size | Display tab | whole game | **Yes** | Unchanged |
| All effects off | `-Dfuttoboru.gfx.off`, `VfxSwitches.setMaster` | all | `-D` only | Stays a command-line safe mode; "Restore this tab" calls `VfxSwitches.reset()` |

### 3.2 How presets and toggles combine
- The **preset** picks the column of `quality.json`. **Auto** (the default) is the file's default (`high`), or Low
  on a software renderer.
- A **toggle** is a `VfxSwitches` module switch. `GraphicsQuality.on` already answers "the player's switch **and**
  the file's `on` knob", so a toggle can only take away; no pass changes.
- Toggles are remembered per module (`settings.gfx.<module>`), independent of the preset, so "High without rain"
  survives a preset change. No "Custom" preset is needed.
- Settings are read once when `MatchWatchView` builds its `ViewFrame` (`select` + `setModule`). Changing them
  during a match is post-1.0 (a small options panel in the watch screen); the mechanism is already live-safe.
- Nothing here touches the simulation: the state hash is equal with every switch on or off (existing test rule).

### 3.3 Performance against fidelity
What costs, in the order to give it up on a weak machine:

| Step | Give up | Why it is cheap to lose | Keeps |
|---|---|---|---|
| 1 | Preset High → Medium | Halves weather particles, marks and chimneys; nothing disappears | The whole picture |
| 2 | Weather effects off | Up to 1,200 particles a frame at High, plus fog banks | The wet tint and the mud on the pitch |
| 3 | Crowd density down (new knob), then crowd off | The crowd is the largest sprite count (thousands of figures) | The stands and ropes still say where the ground ends |
| 4 | Pitch wear off | Up to 256 decals and a wear grid | A clean pitch |
| 5 | Ground detail off | Skyline, smoke, touchline people | Pitch, players, ball |
| 6 | Pixel size 1x, Camera Wide | Fewer screen pixels filled per sprite (helps a CPU renderer most) | The whole pitch in view |
| 7 | Frame limit 30 | Halves the draw work; interpolation keeps motion even | Everything |
| Last | `-Dfuttoboru.gfx.off=true` | The safe profile | Pitch, actors, ball |

**Low is designed, not broken** (viewer plan rule 8): at Low the crowd animates a quarter of its figures at 30 Hz,
rain and fog banks are off (the tint remains), marks are capped at 0. Never dropped at any level: the ball, its
shadow, the players, the pitch lines, the scoreboard strip, name labels.

Audio costs little: about 20 voices at once, a few megabytes of decoded samples, no per-frame allocation. The crowd
bed is two or three looping voices in December. Muted buses skip the play call instead of playing at volume 0.

### 3.4 Finding G-1: the software-renderer fallback is not connected
`GraphicsQuality.adoptRenderer` is documented as "told once when the viewer starts with GL" and no code calls it, so
the machines that most need Low get High. Fix with the first code slice of this design (MP-01, section 5): the watch
screen passes `Gdx.gl.glGetString(GL20.GL_RENDERER)` after loading the knobs, when the preset is Auto. One line and
one unit test (the method is already covered).

---

## 4. Settings: the rows

### 4.1 Tab layout (recommendation)
Add **one tab, "Match"**, between Gameplay and Language:

`Display` · `Look & sound` · `Gameplay` · **`Match`** · `Language` · (`Developer`)

- **Display** keeps the window: mode, resolution, interface size, and gains VSync and frame limit (both already
  listed for this tab in `FRONTEND_MENUS.md` §3.5).
- **Look & sound** keeps theme and reduce motion and gains the sound rows. The tab already has the name; the volumes
  cover the interface too, so they do not belong to a match-only tab.
- **Match** holds what only the watched match uses: picture quality, effects, camera, labels, feed level. One place
  to send a player whose match stutters. A note under the tab title says so:
  "These apply to the watched match. They never change a result."
- **Gameplay** stays for rules of play (match engine, show figures, stop rules). The line between the two tabs:
  Gameplay changes what happens or what the game tells you; Match changes how the pitch looks and sounds.
- Not chosen: sound in the Match tab (interface sounds are not match sounds); a separate Sound tab (five rows do not
  earn a tab); graphics rows in Display (Display changes the window and gets the 15 s keep/revert prompt; match rows
  must not).

Rows follow the existing pattern (`SettingsScreen.row`: changed dot · label · control · help line; pending until
Apply; Restore this tab). Every help line ends the way the existing ones do: "Nothing in play changes."

### 4.2 Display tab (new rows)
| Row | Control | Default | Preference | Help |
|---|---|---|---|---|
| VSync | switch | On | `settings.vsync` | Draws in step with the monitor: no tearing. Off can feel quicker on a slow machine. Nothing in play changes. |
| Frame limit | choice: Monitor / 30 / 60 / 120 | Monitor | `settings.frame_limit` | The most pictures drawn each second. 30 saves battery and heat; the match still moves evenly. Nothing in play changes. |

### 4.3 Look & sound tab (new rows)
| Row | Control | Default | Preference | Help |
|---|---|---|---|---|
| Mute all sound | switch | Off | `settings.sound_mute` | Silences everything and keeps your levels. |
| Master volume | slider 0-100 | 100 | `settings.master_sound_level` | Over every sound in the game. |
| Crowd volume | slider 0-100 | 80 | `settings.bus_sound_level.crowd` | The crowd at a watched match, the weather and the town around the ground. A bigger gate is louder at the same level. |
| Effects volume | slider 0-100 | 100 | `settings.bus_sound_level.effects` | The ball, the goal frame, the men and the referee's whistle. |
| Interface volume | slider 0-100 | 60 | `settings.bus_sound_level.ui` | Buttons, switches and a letter arriving. |
| Quiet in the background | switch | On | `settings.sound_mute_unfocused` | No sound while another window is in front. |

A row ships only with the code behind it (`FRONTEND_MENUS.md` §3.5): the crowd and effects sliders appear with the
first match sounds, not before. A note under the sliders, shown once match sounds exist: "A match is heard only when
you watch it. Result only and Minute by minute are silent."

### 4.4 Match tab (new)
| Row | Control | Default | Preference | Help |
|---|---|---|---|---|
| Picture quality | choice: Auto / Low / Medium / High | Auto | `settings.match_quality` | How much detail the watched match draws. Auto picks High, or Low on a machine without a graphics card. Lower it first if the match stutters. Nothing in play changes. |
| Crowd | switch | On | `settings.gfx.crowd` | Draws the spectators. Off: empty banks and ropes; the gate is the same. |
| Weather effects | switch | On | `settings.gfx.weather` (also sets `fog`) | Falling rain, snow and fog banks. Off: the day still looks wet or grey and the pitch plays the same. |
| Shadows | switch | On | `settings.gfx.shadows` | Shadows under the men. The ball always keeps its shadow: it shows how high the ball is. |
| Pitch wear | switch | On | `settings.gfx.marks` | Mud, skids and worn goalmouths drawn as the match goes on. The pitch plays the same either way. |
| Ground detail | switch | On | `settings.gfx.ground` (sets `touchline`, `skyline`, `smoke`) | The town behind the ground, chimney smoke and the people on the touchline. |
| Camera | choice: Close / Wide | Close | `settings.match_camera` | Close follows the ball. Wide shows more of the pitch with smaller men. |
| Pixel size | choice: Auto / 1x / 2x / 3x | Auto | `settings.match_pixel_size` | How big each drawn pixel is. Auto fits the window. |
| Camera shake | switch | On | `settings.match_shake` | A short jolt at a goal or a shot against the frame. Reduce motion (Look & sound) also turns it off. |
| Names on the pitch | choice: Man on the ball / Every man / None | Man on the ball | `game.label_mode` (exists) | Surnames over the men. Key L changes it during a match. |
| Match feed | choice: Key events / Extended / Full | Extended | `game.feed_level` (exists) | How much the reporter's column prints. |

Eleven rows fit one tab at 1280x720 without scrolling at 100 % interface size (the Gameplay tab already carries
more). If SETTINGS_V2 groups rows under headings, the groups are: **Picture** (first six), **Camera** (next three),
**On the pitch** (last two).

Deliberately not rows: sprite scale, interpolation, tick rate, sim budget, effect update rates, particle caps (all
follow the preset, section 3.1). No modern broadcast camera, no commentary, no crowd chants: an anachronism would
need its own labelled, off-by-default row under VISION "Never", and none is proposed.

### 4.5 Language-bundle keys (four bundles: `en_uk`, `en_us`, `sp_la`, `sp_sp`; listed, not added)
Naming follows the existing rows: `<name>` for the label, `<name>_help` for the help line, `<name>_<value>` for a
choice.

```
settings_tab_match
settings_match_note
vsync                     vsync_help
frame_limit               frame_limit_help          frame_limit_monitor
sound_mute                sound_mute_help
master_volume             master_volume_help
crowd_volume              crowd_volume_help
effects_volume            effects_volume_help
ui_volume                 ui_volume_help
sound_mute_unfocused      sound_mute_unfocused_help
sound_watch_only_note
match_quality             match_quality_help
match_quality_auto        match_quality_low         match_quality_medium      match_quality_high
match_crowd               match_crowd_help
match_weather_fx          match_weather_fx_help
match_shadows             match_shadows_help
match_pitch_wear          match_pitch_wear_help
match_ground_detail       match_ground_detail_help
match_camera              match_camera_help         match_camera_close        match_camera_wide
match_pixel_size          match_pixel_size_help     match_pixel_size_auto
match_shake               match_shake_help
match_labels              match_labels_help
match_labels_ball         match_labels_all          match_labels_off
match_feed                match_feed_help
match_feed_key            match_feed_extended       match_feed_full
```

The watch screen's label button may already hold texts for the three label modes: reuse those keys rather than add
`match_labels_*`. The five old keys (`sound_settings`, `master_sound`, `music_sound`, `effects_sound`, `ui_sound`)
and `SoundSettingsTable` are deleted by the lane that adds the sliders. `1x`, `2x`, `3x`, `30`, `60`, `120` are not
translated.

---

## 5. Phased plan

### 5.1 December season: expose the graphics switches; basic sound if the producer says so
| Card | Content | Paths | Size | Tests (own, small) | Needs |
|---|---|---|---|---|---|
| **MP-01** Match tab, graphics | `settings_tab_match`; rows Picture quality, Crowd, Weather effects, Shadows, Pitch wear, Ground detail, Names on the pitch, Match feed; preferences; `MatchWatchView` applies them to its `GraphicsQuality` and `VfxSwitches`; **G-1** (`adoptRenderer` on Auto); ball shadow kept when Shadows is off | `SettingsScreen`, `PendingSettings`, `PreferencesManager`, `MatchWatchView`, `ShadowPass`, four bundles | M (90 min) | model rows and defaults; a saved Low reaches `quality()`; a saved switch reaches `VfxSwitches.module`; ball shadow survives | nothing (no engine change: view side only) |
| **MP-02** Camera and pacing | rows Camera, Pixel size, Camera shake (and `camera_fx.shake` + Reduce motion wired into `GoalMoment`'s kick); Display rows VSync and Frame limit; last speed saved | `MatchWatchView`, `CameraPass`/`GoalMoment`, `Futtoboru` (`Gdx.graphics.setVSync`, `setForegroundFPS`), `SettingsScreen` | S-M | shake off = no kick; pixel size capped to the window; frame limit parse | MP-01 |
| **MP-03** Audio core + sound rows | `futtoboru/audio`: buses, mute, gain curve, no-op without a device, `SoundLog`; `audio/sounds.json` + `audio/sources.json` and their checks; Look & sound rows Mute, Master, Interface; synthesised interface sounds (`UiSounds`, already planned in U-20a) | `futtoboru/audio/**`, `ui/shell`, `SettingsScreen`, desktop launcher (`setAudioConfig`, 32 sources) | M | bus gain math; mute keeps levels; unknown cue fails; a source without a licence fails | **Q-A1** |
| **MP-04** Basic match sound | In the watch screen only: one crowd bed scaled by the gate (section 2.3), the goal roar from `GoalMoment`, whistles from `MatchEvent` (kick-off, half-time, full time, upheld appeal); speed, pause, skip and dispose rules of section 2.5; rows Crowd volume, Effects volume | `match/watch/MatchWatchView`, a view-side `MatchSounds` beside `GoalMoment`, bundles | M | `SoundLog`: a GOAL event logs one roar; gate 3,000 against 10,000 gain; skip stops every voice; state hash equal with sound on and off | MP-03, **Q-A1, Q-A2** |

MP-01 and MP-02 are safe for December whatever is decided about sound. They touch `match/ecs/view/**` lightly
(`ShadowPass`, `GoalMoment`/`CameraPass`): the lane takes that lock for its slice.

**Questions for the producer** (a lane does not start MP-03/MP-04 without them):
- **Q-A1.** Sound is on the December OUT list and SND-00 is parked. Lift it for a basic slice (interface sounds, one
  crowd bed, roar, whistle)? Recommended: **yes for MP-03** (silent plumbing plus interface sounds risks nothing and
  unblocks the sliders), **MP-04 only if Q-A2 passes**.
- **Q-A2.** MP-04 needs three kinds of sample that pass the listen: a crowd murmur loop, a roar, a whistle. The CC0
  crowd was rejected. Recommended: the producer auditions a short list (layered small-group CC0 takes; a synthesised
  pea whistle against a recorded one) from a **local page outside this repo**, as in SND-00. If none passes, MP-04
  ships the ball kicks that did pass plus the whistle, and the crowd waits. A weak crowd loop is worse than silence.

### 5.2 After 1.0: the richer soundscape
In the order of SND-00's slices, which stay the reference for the engine side:
1. **Cue tap + ring** (`SoundCueTap`, `SoundCueRing` beside `ReplayBuffer`): kicks, headers, bounces by surface and
   wetness, wooden frame knocks, charges and falls; replays sound like the live play.
2. **Crowd in zones** (the 100 `CrowdSystem` sections grouped into 8): home and away ends react apart; anticipation
   swell; near-miss "ooh"; jeers after a foul; pan and distance from the camera.
3. **Ground and day:** the per-ground enclosure factor from data; rain, wind, the mill town; fog muffling the far side.
4. **Diegetic band** before kick-off and at half-time on big days, sourced per club; its own slider only then.
5. **Season layers:** 1891-92 nets and the referee on the pitch; rattles only if sourced.
6. **Ticker sound** (off by default) and menu ambience.
7. **In-match options panel** (quality, switches and volumes changed while watching), **Ultra** as a visible preset
   and a **startup benchmark** for Auto (viewer plan: "benchmark later").
8. **Graphics modules as they are built:** `particles`, `light` (dusk grade, lamps), the `crowd.drawn` density knob;
   each joins an existing row or the preset, never a new tab.

---

## 6. Risks
| Risk | Answer |
|---|---|
| A thin or looping crowd sounds worse than silence | Q-A2: nothing ships without the producer's listen; mute and the crowd slider exist from the first sound. |
| A licence slips in with a sample | `audio/sources.json` + the checks run with the lane's tests; no file without an entry. |
| Settings that do nothing | A row ships only with its code. Reserved modules (`particles`, `light`) get no row. |
| Switching effects off changes a result | It cannot: draw passes and audio are view side; the hash test with switches on and off stays, and gains an audio twin. |
| The Match tab and SETTINGS_V2 disagree | SETTINGS_V2 decides tab names and grouping; this page supplies the rows, defaults, help lines and keys. |
| No audio device on Jenkins | No-op without `Gdx.audio`; tests read `SoundLog`. |
