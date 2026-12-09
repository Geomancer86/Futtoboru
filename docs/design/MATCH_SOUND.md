# Match sound (SND)

_Lane SND-01, WORKSTATION, 2026-12-06. Design only, nothing built. Public-safe. Decision: ROADMAP **D77** (the 1965
release gets ECS match sound: dynamic simulated crowd, ball and kicks, goalposts, referee whistle, match ambience;
overrides D57's "no sound until after 15 Dec")._

Builds on [MATCH_AUDIO_GRAPHICS.md](MATCH_AUDIO_GRAPHICS.md) §2 (rules, era soundscape, buses, mode rules, asset rules).
That page stays the reference for those; this page adds the event mapping, the crowd model, the mixer and the cards,
and **replaces its §5 sound cards (MP-03, MP-04, §5.2 slices 1-2)**. Its Q-A1 is answered by D77 (yes). Its Q-A2
(the listen) stays, as Q3 below.

## 0. Rules (unchanged from MATCH_AUDIO_GRAPHICS §2.1, restated as checks)
1. **Output only.** Sound reads the sim, never writes it. No class under `match/ecs/**` outside `match/ecs/view` may
   import `futtoboru.audio`; the state hash is the same with the real backend, the fake backend or none (a guard test).
2. **No sim randomness.** Variant and pitch picks are SplitMix mixes of the view seed (`ViewFrame.vfxSeed()`), the tick
   and the cue ordinal, like `VfxEvents.seedOf`. Never `RandomSource`, never `java.util.Random` (JdkRandomnessGuardTest).
3. **Silent machines work.** `Gdx.audio == null` (tests, Jenkins) gives `NullAudioBackend`; tests use `FakeAudioBackend`.
4. **Diegetic only.** Crowd, ball, men, whistle, ground. No commentary voice, no music during play, no tannoy.
5. **Every sound is data** (`audio/sounds.json`) and **every file has a source and a licence** (`audio/sources.json`).

## 1. Audio events from the ECS (the cue tap)
A new view pass `match/ecs/view/SoundCuePass` (an `EntitySystem implements DrawPass`, the shape of `VfxEventPass`)
runs once per new sim tick, reads the tick's records and the event log, and pushes `SoundCue`s into a fixed ring
`SoundCues` (64 slots, no allocation, oldest dropped). It skips while `view.replaying()` (the replay ring plays then).

| Cue | Read from (exists today) | Strength 0..1 (placeholder, D30) | Bus |
|---|---|---|---|
| `kick` (soft / firm / hard layer by strength) | `ActionSystem` record `KICKED`, intent not SHOT/PASS/CROSS | `footSpeed / 30` | effects |
| `pass` (lighter kick) | `KICKED` with intent PASS or CROSS (the `PASS` event logs only when settled: too late for sound) | `footSpeed / 25` | effects |
| `shot` (the hard kick) | `KICKED` with intent SHOT | `footSpeed / 32` | effects |
| `header` | record `HEADED` | `max(incomingSpeed, out speed) / 25` | effects |
| `touch` / `block` | `TOUCHED`, `BLOCKED`, `TACKLED` | `incomingSpeed / 25`, low gain | effects |
| `keeper_catch` / `keeper_parry` / `keeper_punch` | `CAUGHT`, `PARRIED`, `PUNCHED` with `handled` | `incomingSpeed / 25` | effects |
| `bounce` | `BallComponent.groundContacts` delta, speed >= 3 m/s | `speed / 20`; wet ground: pitch -8 %, duller layer | effects |
| `woodwork` (post / bar) | `BallSystem.frameContacts()` delta (same tick as the hit; `WOODWORK` event names post or bar) | `0.5 + speed / 25` | effects |
| `net` (1891 on) | `GOAL` event when the season has nets (`RulesProfile`) | 1 | effects |
| `charge` / `fall` | `ContactSystem` record with a charger; `DOWN` outcome | `0.3 + closingSpeed / 8` | effects |
| `whistle_short` | `KICK_OFF`, `FREE_KICK`, `CORNER`, `FOUL` given, `OFFSIDE_APPEAL` given, `PENALTY_AWARDED` (the award tick, PEN-WHISTLE), `SUBSTITUTION` (1965) | 1 | whistle |
| `whistle_goal` | `GOAL` (one firm blast, delayed 0.6 s) | 1 | whistle |
| `whistle_half` | `HALF_TIME` (one long) | 1 | whistle |
| `whistle_full` | `FULL_TIME` (era pattern: three blasts) | 1 | whistle |

Crowd triggers ride the same pass (section 2): `GOAL`, `DISPUTED_GOAL`, `SAVE` (+`BIG_SAVE`), `NEAR_MISS`, `WOODWORK`,
`FOUL`/`CHARGE_FORBIDDEN`, refused appeals, `INJURY`, `SUBSTITUTION`, `SENDING_OFF`, `HALF_TIME`, `FULL_TIME`.

- **Who blows.** 1888-90: the referee stands off the pitch and the umpires flag; the pan comes from the referee's spot
  and the era profile decides whether a whistle sounds at all for an appeal (MATCH_AUDIO_GRAPHICS §2.2, "to source").
  1891 on: referee on the pitch. 1965: one referee on the pitch, two linesmen (flags, silent).
- **Pan and distance.** Pan = (event x - camera centre x) / half the view width, clamped -0.8..0.8. Far events (> 60 m
  from the camera centre) lose 4 dB. No 3D/HRTF.
- **Thinning by speed** (MATCH_AUDIO_GRAPHICS §2.5): 2x drops `touch` and `bounce`; 4x keeps only whistles, shots,
  woodwork, goals and the crowd. No pitch change with speed.
- **Replay.** `SoundCueRing` stores each cue with its tick beside `ReplayBuffer`; a replay plays the ring at the
  replay tick, live crowd bed under it at 30 %.
- **`MatchCommand`** (manager orders: SHAPE, STYLE, TALK, SUBSTITUTE...) is input to the sim; sound never reads or
  issues one. A `SUBSTITUTE` makes noise only through the `SUBSTITUTION` event it causes.

## 2. The dynamic crowd
A pure model `futtoboru/audio/crowd/CrowdSoundModel` (no Gdx, a clock passed in) turns match state into **layer
gains** and **one-shot requests**; the mixer plays them. State is updated per view frame from `ViewFrame` (gate,
capacity, neutral flag, `crowdMood()`, `setMatchState` progress/period/score), the ball position and the cue ring.

### 2.1 Inputs and state
| Name | Meaning | Source |
|---|---|---|
| `g` gate gain | `clamp(sqrt(gate / ref), 0.15, 1.0)`; `ref` per era (1888: 10,000; 1965: 40,000) | `ViewFrame.crowdSize()`, era profile |
| `fill` | gate / capacity: a full small ground is dense, not loud | `crowdCapacity()` |
| `H` home share | 0.5 on a neutral ground; else the era's away share (1888: 0.95 home; 1965: 0.85-0.9) | `crowdNeutral()`, era profile |
| `M` mood | weighted mean of `CrowdComponent.mood` (-1 angry .. 1 cheering) | `crowdMood()` |
| `D` danger | 0..1: ball inside 30 m of a goal, by attacking side, rising with ball speed toward goal | ball x, `CameraDirector.GOAL_ZONE_M` |
| `T` tension | the match's state: `abs(goal diff) <= 1` and minute > 70 raises it; a cup tie +0.2 | `setMatchState`, competition |
| `E` excitement | envelope: target from `D`, `T`, recent events; attack 0.4 s, release 2.5 s | model |

### 2.2 Layers (loops, crossfaded; all scaled by `g`)
| Layer | Gain rule (placeholder) | Era |
|---|---|---|
| `bed_murmur` | `g x (0.55 + 0.15 fill)`, drops to 50 % for 4 s after an `INJURY` (hush) | all |
| `bed_excite` | `g x E`, home attack weighted by `H`, away attack by `1 - H` | all |
| `bed_jeer` | `g x max(0, -M) x 0.7`; booing or whistling, never words | jeer whistles 1965 on |
| `chant` (wordless: rhythmic clapping, humming terrace swell) | idle stretches and after a home goal; `g x H x (0.3 + max(0, M))` | 1960s on only |
| `weather` | rain hiss / wind from `ViewWeather`; rain thins the crowd (x 0.85) | all, post-slice |

### 2.3 One-shots (crowd bus, delayed 150-400 ms by the view seed: a crowd reacts, it does not predict)
| Trigger | Sound | Size |
|---|---|---|
| `NEAR_MISS`, `WOODWORK`, `BIG_SAVE` | `ooh` from the attacking side's supporters | `g x share x (0.6 + 0.4 D)` |
| `GOAL` for home | `roar` then `applause`; `E` held high 6 s | `g x H x swing` |
| `GOAL` for away | `groan` (home share) + `away_cheer` (away share, small, from the away end) | groan `g x H`, cheer `g x (1-H) x swing` |
| `DISPUTED_GOAL` | rising murmur, then roar or jeer by the outcome | as goal |
| `FOUL` / `CHARGE_FORBIDDEN` against a home man; appeal refused for home | `boo` | `g x H x 0.8` |
| big home save, home `SUBSTITUTION` on, a man carried off | `applause` | `g x 0.6` |
| `SENDING_OFF` | roar if away man, boo if home man | `g` |
| `HALF_TIME` | applause if home leads, flat murmur level, scattered boos if home trails by 2+ | `g x 0.7` |
| `FULL_TIME` | cheer + applause (home win), applause (draw), boos + groan (home loss); the bed fades over 6 s | `g` |

**Score swing** `swing = 1.0`, x1.3 when the goal changes the outcome (loss to draw, draw to win), x1.2 after minute
80, x1.2 in a cup tie, capped at 1.6. Placeholder (D30). Neutral grounds split every reaction 50/50.

### 2.4 Era profiles (data, `audio/crowd_eras.json`)
One row per era band: `ref` gate, away share, which layers exist, whistle pattern, frame material (`wood` for both
1888 and 1965; metal later), net from 1891. 1888 row: murmur, shouts, applause, no chants, no rattles (MATCH_ERA_
ATMOSPHERE: rattles only from 1900). 1965 row: the chant layer, rattles allowed, jeer whistles, larger `ref`. A pack can
add a row without code.

## 3. Mixer and libGDX plan
Package `futtoboru/audio` (outside `match/ecs`; pure Java except `GdxAudioBackend`).

- **`AudioBackend`** interface: `load(path)`, `play(handle, vol, pitch, pan) -> voice id`, `loop(...)`, `setVolume(id)`,
  `setPan(id)`, `stop(id)`, `stopAll()`, plus `openStream(path)` for beds. Implementations: `GdxAudioBackend`
  (`Gdx.audio.newSound` for one-shots, `newMusic` for bed/chant loops of 20-40 s, crossfaded as two instances),
  `NullAudioBackend`, `FakeAudioBackend` (test source: records every call with the clock time).
- **`Mixer`**: buses, gain curve, voices, ducking, mute; ticks with an injected clock; no Gdx types in its API.
- **`MatchSounds`** (in `match/watch`): drains `SoundCues`, asks `CrowdSoundModel`, resolves cue ids through
  `sounds.json`, calls the mixer. Built in `MatchWatchView`, stopped in `dispose()`.

| Bus | Carries | Pref (MATCH_AUDIO_GRAPHICS §2.4 keys) | Default |
|---|---|---|---|
| Master | all | `settings.master_sound_level` (exists) | 100 |
| Crowd | layers + crowd one-shots + weather | `settings.bus_sound_level.crowd` | 80 |
| Effects | ball, frame, charges | `settings.bus_sound_level.effects` | 100 |
| Whistle | the referee (inside Effects slider; never ducked) | — | — |
| Interface | UI blips | `settings.bus_sound_level.ui` | 60 |

- **Gain** = `(slider / 100)^2` per bus, times master. **Mute** keeps slider values (`settings.sound_mute`);
  **mute when unfocused** on by default (`settings.sound_mute_unfocused`, LWJGL3 window focus callback).
- **Voices:** desktop launcher `setAudioConfig(32, 512, 9)` (32 sources). Budget: crowd loops 4, crowd one-shots 4,
  effects 16, whistle 2, interface 2, 4 spare. Per cue `maxVoices` and `cooldownMs` in `sounds.json` (kick 3 voices,
  60 ms). Over budget: steal the lowest priority, then the oldest; whistle and goal roar are never stolen.
- **Ducking:** goal roar ducks Effects -6 dB for 1.5 s; a whistle ducks the crowd bed -3 dB for 0.3 s so it cuts
  through; pause drops beds to 20 % and stops one-shots; skip-to-result fades beds in 0.5 s, one full-time whistle.
- **Loading:** `AssetManager` queue when the watch screen opens; a missing file makes its cue silent and logs once.
- **Formats:** OGG Vorbis 44.1 kHz; one-shots mono, beds stereo; beds -18 LUFS, one-shots peak -1 dBFS; whole set
  under 15 MB.
- **Sound test panel** (`SoundTestPanel`, D41 cram) moves onto the mixer and the `sounds.json` cue list, so the
  producer auditions exactly what the match plays.

## 4. SFX sourcing
History: SND-00 (Nov) rejected pure code synthesis for match sounds ("worse than a NES game") and the first CC0 crowd
failed the listen; only the kicks passed. D77 asks for a crowd that is **simulated and dynamic**: that is section 2's
model driving good recordings, not synthesis of the raw sound.

1. **Allowed in the public repo:** CC0 / public-domain recordings; recordings made for this repo (producer or lanes,
   released CC0); files **baked offline by a script in this repo** (`tools/audio/`, numpy, seeded) from those. No
   CC-BY, NC, ND, SA or unknown licence without a producer answer (Q1). No commercial libraries, no broadcast/film/game
   rips, no DarkBlade assets, no AI-generated audio of unknown training origin (MATCH_AUDIO_GRAPHICS §2.6).
2. **Procedural where it is good:** the pea whistle (FM tone + pea trill noise, baked to OGG), thud and knock tails
   layered under recorded kicks. The crowd is built from **many small CC0 group takes layered** (granular beds with
   seeded gain/pitch per grain), never from a single synthesised noise.
3. **Manifest** `audio/sources.json`, one entry per file: `file`, `sha256`, `author`, `url`, `licence`
   (`CC0-1.0` | `PD` | `own-recording` | `generated`), `fetched`, `edits` (what was cut, layered, baked; script path for
   generated). `audio/sounds.json`: cue id → files, bus, gain, pitch range, `maxVoices`, `cooldownMs`, priority,
   `from`/`until` season. A test fails on a file without an entry, a licence outside the allow list, a cue the tap
   emits that `sounds.json` lacks, or a sha256 mismatch.
4. **Listen gate:** each asset batch is auditioned by the producer from a local HTML page in `futtoboru-private`
   before it merges (Q3). A weak crowd loop is worse than silence: the crowd bus can ship muted by default if it fails.

## 5. Instant-result ambience
`MinuteTicker` (CMP-01) knows only goal minutes, the half and the end: it may never play a sound the instant result
did not produce. A pure `TickerSounds` maps ticker progress to cues for the same mixer:

| Ticker moment | Sound |
|---|---|
| start | short kick-off whistle; `bed_murmur` fades in over 1 s at `g` from the result's gate (era `ref`) |
| a goal revealed | roar for the player's club / groan against it (neutral fixture: roar from the home side); `bed_excite` 2 s |
| `holdAt` (the change of ends) | long whistle; bed drops to 40 % |
| the end / `skip()` | full-time whistle pattern; result reaction (section 2.3 FULL_TIME); bed fades over 2 s |
| "Result only" (no ticker) | nothing by default; optional 2 s crowd swell + full-time whistle (Q5) |

Same buses and prefs; leaving the screen stops every voice.

## 6. Cards
D77's names map onto these: D77 SND-02 (events + mixer) = SND-02..05; SND-03 (crowd) = SND-06..07; SND-04 (SFX +
volume UI) = SND-08..10; SND-05 (instant result) = SND-11. Every card: own unit tests + the nine guards; no audio
device in any test. Placeholder numbers stay `placeholder` (D30). New keys in `mods/language/fragments/en_uk/SND-xx.properties`.

| Card | Content | Owner | Done (player / test) | Needs |
|---|---|---|---|---|
| **SND-02** Audio core | `futtoboru/audio`: `AudioBackend` + Gdx/Null/Fake, `Mixer` (buses, gain curve, mute, unfocused mute, voice budget, stealing, ducking, cooldown), launcher `setAudioConfig` | Sonnet | `MixerTests` on `FakeAudioBackend`: gain math, mute keeps levels, 33rd voice steals lowest priority, roar ducks effects 6 dB for 1.5 s, cooldown drops a second kick at 30 ms | — |
| **SND-03** Manifest + checks | `audio/sounds.json`, `audio/sources.json`, `audio/crowd_eras.json` schemas and loaders; `AudioManifestTest`; `tools/audio/check_sources.py` | Sonnet | test fails on missing entry, bad licence, unknown cue, sha mismatch; candidate files in `audio/candidates` get entries | — |
| **SND-04a** Cue tap: ball | `SoundCuePass` + `SoundCues` ring: kick/pass/shot/header/touch/keeper/bounce/woodwork/charge with strength, pan, view-seed variants; speed thinning | **Opus** (engine side) | `SoundCuePassTests` on a scripted world: a 30 m/s shot = one `shot` cue at ~1.0; post hit = `woodwork` same tick; `AudioOutputOnlyGuardTest` (no audio import in sim) + state-hash twin (fake vs none) | SND-02 |
| **SND-04b** Cue tap: events + replay | whistles from `MatchEventLog` with era patterns; crowd triggers; `SoundCueRing` beside `ReplayBuffer`; skip while replaying | **Opus** | `GOAL` gives `whistle_goal` 0.6 s later; `FULL_TIME` = era pattern; replay of tick N re-emits ring cues of N only | SND-04a |
| **SND-05** Match wiring | `MatchSounds` in `MatchWatchView`: drain, resolve, play; pause/speed/skip/dispose rules; first audible match with kicks + whistles (candidate files) | Sonnet | headless watch flow test with fake backend: kick-off whistle logged, pause stops one-shots, skip = one full-time whistle, dispose = `stopAll` | SND-03, SND-04b |
| **SND-06** Crowd model | `CrowdSoundModel` pure: inputs, envelope, layer gains, one-shot table, swing, era rows, neutral split, reaction delay | Sonnet | `CrowdSoundModelTests`: gate 40k vs 4k gain; home goal = roar, away goal = groan + small away cheer; late equaliser swing 1.56; foul vs home = boo; neutral 50/50; no chant row in 1888 | SND-03 |
| **SND-07** Crowd playback | layers as crossfaded loops, one-shots with pan from the home/away end (`CrowdLayout`), injury hush, half/full-time reactions | Sonnet | fake-backend test: danger ramp raises `bed_excite` within 0.5 s and decays over ~2.5 s; full time home loss = boo + groan + fade | SND-05, SND-06 |
| **SND-08** SFX set 1: ball + whistle | source/record/bake kicks (3 layers), header, catch/parry/punch, bounce dry/wet, wood knock, charge, net; baked pea whistle (short/long/goal/full); entries; sound test on the mixer | Sonnet | every file in `sources.json`; `AudioManifestTest` green; producer listen page in `futtoboru-private` | SND-03, Q1-Q3 |
| **SND-09** SFX set 2: crowd | layered CC0 crowd beds (murmur, excite, jeer), roar, groan, away cheer, ooh, boo, applause, 1965 wordless chant/clapping; `tools/audio/bake_crowd.py` (seeded) | Sonnet | as SND-08; loops seamless (bake script test: end/start sample delta under a threshold) | SND-08, Q2-Q4 |
| **SND-10** Volume UI | Settings Look & sound rows: Mute, Master, Crowd, Effects, Interface, Mute when unfocused; live preview, Apply/Back pending rules | Sonnet | `SoundSettingsLayoutTest` headless (rows present, no overlap, keys exist); prefs round-trip; mixer reads the saved levels | SND-02 |
| **SND-11** Instant-result ambience | `TickerSounds` pure mapping on `MinuteTicker`; `MatchResultScreenTable` plays it; optional result-only sting per Q5 | Sonnet | `TickerSoundsTests`: whistle at 0, roar on the player's goal, long whistle at `holdAt`, full-time on `skip()`; never a cue without a stored goal | SND-02, SND-06 |

Order: SND-02, SND-03 and SND-10 in parallel; SND-04a, 04b, 05; SND-06, 07; SND-08 and 09 as soon as Q1-Q3 are
answered (they can source while code lands); SND-11 last. Nothing blocks a gameplay lane.

## 7. Questions for the producer (pick a letter; recommended marked *)

**Answered by the producer, 7 Dec 2026 (D77):** Q1 A, Q2 A, **Q3 B** (no listen gate: assets ship to develop, heard at the playtest), Q4 A, Q5 A, Q6 A (on, master 70: SND-02 default), Q7 A, Q8 A. Section 4 step "before it merges (Q3)" is void: no listen page blocks a merge.
- **Q1. Licences allowed in the public repo.** A* CC0 / public domain / own recordings / in-repo generated only.
  B also CC-BY with a credits screen. C also a royalty-free commercial pack kept in the private repo (the public build
  stays complete without it).
- **Q2. How "simulated" the crowd is.** A* recorded CC0 small-group takes layered and driven by the model (section 2).
  B add runtime granular synthesis (more variety, more CPU, more risk). C pure code synthesis (SND-00 rejected it).
- **Q3. Listen gate.** A* you audition each asset batch on a local page before it merges. B ship to develop, listen at
  the next playtest. C a lane judges by loudness/spectrum checks alone.
- **Q4. 1965 terrace sound.** A* wordless only: clapping rhythms, humming swell, jeer whistles, rattles. B also generic
  shouted club names (recorded for us). C no chant layer at all.
- **Q5. Instant result.** A* ticker only (section 5). B also a 2 s swell + whistle on "Result only". C silent.
- **Q6. First launch.** A* sound on, master 70. B sound off until the player turns it on. C on, crowd muted until
  SND-09 passes the listen.
- **Q7. Era coverage in the first slice.** A* 1965 and 1888 rows both (data only). B 1965 only, 1888 later.
- **Q8. Whistle before 1891** (referee off the pitch). A* one whistle for given appeals and the period whistles,
  panned from the touchline. B no whistle at all before 1891, period whistles only. C wait for research.
