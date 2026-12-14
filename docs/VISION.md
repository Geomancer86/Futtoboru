# Vision (D36-7)

Futtoboru is an open-source football manager that starts where league football starts: the 1888-89 Football League.
You are the club secretary. A committee sits over you, the laws are those of the season, and every result comes from
a simulation you can watch. One page; if a plan contradicts it, the plan changes (or this page does, by a producer decision).

## Who it is for
A pure open-source project: players, modders and contributors who like football history and simulation. No product
plan, no sales target. Marketing and business notes stay in the private repository (D2, `PRIVACY.md`).

## Four pillars
1. **Era truth.** The laws, money, contracts, registration and calendar of the season being played (D7, D19-11,
   `era/` data), with a source and a confidence on every record (D14).
2. **History is the start, never the script.** Real tables, squads and fixtures begin the world and calibrate the
   engine; they never decide, script or nudge a match you play (D17).
3. **One living world.** AI clubs use the same systems as you (D31), and every result comes from a simulation you
   can watch (D5, D20, D30), not from an author's dice.
4. **Tactics are the manager's craft.** A side plays a way that is chosen, learned and remembered. The secretary sets a
   shape and a manner of play in the words of the day; the captain carries it out and follows the agreed book when the
   game turns. The men grow into a system and into each other: a settled side plays truer, a chopped-and-changed side is
   a lottery. Every option is sourced to its era or labelled an anachronism, states what it does and what beats it, and
   works on every match engine. The AI plays by the same rules. Tactics are saved, carried from season to season and
   judged by their record (D59, `docs/design/TACTICS.md`).

## What 1.0 is
**The 1965 game on ECS** (producer, D104, 2026-12-14): England and Scotland 1965-66, Argentina 1965 and 1967
(the Metropolitano and the Nacional), each a start a person can play through a full season and want to continue.
The 1888-89 to 1892-93 seasons (the 1891 laws, the 1892 annual meeting and the two-division season, D-1 A',
docs/design/LEAGUE_1892.md) stay a featured start and become a later milestone. The four pillars and the Never list
below are unchanged. Later seasons ship as packs after 1.0 (Phase 5, "seasons as releases"). 1.0 is not a feature
list; it is a game a person can start, play through a season and want to continue.

## Pace targets (measured, not decreed: LP-01 and `docs/PLAYTEST.md`)
- First kick-off within **15 minutes** of starting a new career.
- A game week takes **2-5 minutes** and holds **3-6 real decisions** (not 3-6 letters).
- A season takes about **four sittings of 30 minutes**.

## Playable and done (for 1.0)
**Playable** means a person who is not the author, on the released jar, with a fresh seed at 1280x720:
1. starts a New Game from the menu and reaches the first kick-off inside the pace target;
2. plays every season to its end (League table final, re-election vote, rollover) without a crash, a stuck screen
   or a button that does nothing (no dead end, INV-01);
3. can always see why a result, a refusal or the committee's mood happened (a "why" line);
4. can save, quit, load and continue, and a save from an earlier tag still loads.

**Done** for an item means: merged, the daily verdict green (D36-1), and played by hand with the play report saved in
`docs/playtest/`. A bot season is not played (PlayerBot calls the engine; it cannot see a dead button).
**Done for 1.0** means: the 1.0 starts (D104) are packs with a source per record and the placeholder register
(PH-01) printed; the hand-played script covers each season; the engine on screen is the engine that calibrated;
the producer answers "would you start the next season?" with yes after each sitting set.

## Goals beyond 1.0
- **A generator that stays fresh and remembers (regens, D75).** A career that runs for decades keeps meeting new men
  who take after the footballers the game already knows: the record in every installed pack, the men who retired in
  this career, and old databases or other careers brought in as archives. They are invented and labelled, with
  names of their own country and decade; the scouts and papers tout them as "the next X" or "better than Y", and are
  often wrong. Design: `docs/design/REGENS.md`.

## Never
- **No anachronisms by default.** A modern option (roles, substitutes, cards...) may exist only as an option in
  Settings, labelled as an anachronism, off at New Game.
- **No scripted history.** Stories come from the simulation (D17).
- **No pay-to-win, no microtransactions.**
- **No imitation of real licences:** no modern badges, kits or licensed look. Club art is code-generated or
  hand-authored in this repo (D26).

## How to use this page
A feature has to serve a pillar and give the secretary a visible choice, or it waits. Designs stay free (D36-6) but
are re-read against the play reports before they are sliced into code lanes.
