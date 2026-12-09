# Packs roadmap: more seasons, more start points (PK-10, draft 2026-12-03)

Producer ask (3 Dec): after the first season, grow the database into packs with newer rules, countries, clubs, people,
divisions and tournaments, more seasons to start in, and packs that come into play during a career. Builds on
[SEASON_PACKS.md](SEASON_PACKS.md) (rules / start state / reference, LOAD-02, D-2 A), WORLD_DIVERGENCE §6, D17, D30,
D42-D44, D52. Decisions marked **Q-n** are the producer's.

## 1. Where we are (3 Dec)
| Piece | State |
|---|---|
| Pack format | `pack.json` (+ `startSeasons`, LOAD-02 done), `season.json` editions + calendar + cup `format`, `history.json`, squad `moves`, era `baseline.json` + dated `events.json` (EraRules). Frozen at 1.0 (MOD-01b note). |
| Dynamic in a career | already designed and partly built: later packs give rules on their dates, newcomer men (`from`) to the pools, clubs on their `founded` date; the save's own votes decide members (SEASON_PACKS §1, §5). |
| 1.0 content | start 1888-89; packs 1889-90..1892-93 promote on 16 Dec (B3, GAP-1.0c §3); 1.0 waits for E-06 (D52 Q-5 B). After May 1893 the career goes "beyond the packs". |
| Staging | 273 season folders, ~70k records, every region 1888-Dec 2026, but only **4 seasons have the playable shape** (`season.json` + `history.json`). Most later material is news events, tables and partial squads (World Cup squads by club). Near-complete start states: 1892-93 (87% sourced, generator fills), **2025-26** (140 clubs, 3,898 men, 84% sourced; big five + 18 more leagues' top clubs). |
| Not built | per-pack pipeline after 1893; any start season but 1888-89; calendar-year seasons (Argentina, D43); rules after 1891 in code (penalty area, offside 1925, substitutes, points, transfer fees and windows, etc.). The pack folder loader is built (MOD-01b, 3 Dec: `<game>/mods/data/<pack>/`, DATA_MODEL "Mod packs"). |

## 2. What one pack costs (from GAP-1.0c lane sizes)
| Pack kind | Needs | Lanes (45 min) |
|---|---|---|
| **Follow-on season** (same country, same rules), e.g. 1893-94 | `season.json` (editions, calendar, cup format), `history.json` (AGM, votes), newcomer men with `from`, new clubs in core, `--pack-ready` 0 blockers, promote, a `GameData` load test | research 2-3 + build 2 |
| **Rule epoch** (a law or format change) | the above + an era event + the code that reads it (EraRules param) + tests + CAL if result-changing | + 2-4 build, + CAL |
| **Start season** (career can start there) | the pack + full start state (every participant ≥ 11 men or filler rule, balances, contracts, history screens for earlier seasons) + START card (New Game path, determinism test, save fixture) + a playtest sitting | + 2 build + 1 sitting |
| **New country** (1.1 Argentina 1893) | the above + calendar-year season code (once) + its authority, league, cup, places, people | + 4-6 build once |
| **Modern start** (2025-26) | data mostly there; the game lacks modern systems (substitutes, 3 points, transfer fees/windows, agents, TV money, continental cups, squad numbers, VAR?) | a release track, not a pack |

## 3. Proposed order (recommendation; Q-1..Q-4 below)
1. **1.0** as planned (16-23 Dec, E-06).
2. **1.0.x "England 1890s"**: follow-on packs 1893-94 → 1898-99 (automatic promotion, test matches end) as a career runs past May 1893, plus **start season 1892-93** (cheapest second start: two divisions, data nearly ready).
3. **1.1 Argentina 1893** (D43) with calendar-year seasons; its league appears as background news in an English career from 1893 (world events), playable as its own start.
4. **1.2+ era packs** by rule epoch, each with one start season: 1900s (Edwardian), 1920s (1925 offside), 1950s-60s (substitutes 1965), then Uruguay/Brazil (D43) and the national side (D44).
5. **"Today" start (2025-26)** as its own track: the data exists now; the work is the modern rule set.

## 4. Research retarget (D42 lanes)
The bulk sweep is done; lanes now fill **pack gaps** in order: per season `season.json` inputs (editions, calendar, cup format), `history.json` (AGM, votes, elections), squads ≥ 11 for start seasons, newcomer `from`, era events with sources for each rule epoch. One `--pack-ready <season>` report per season drives the queue.

## 5. Producer answers (3 Dec)
- **Direction:** seasons come in chronological order with no history gaps; every new season brings something new (law, format, competition, country, club, gameplay or a news channel), never a copied database. Countries join when football is played there, before any official league: unofficial matches and tours you can watch, reported by the period's media (letters, telegraph, newspaper, then telephone, wireless).
- **Q-2 A:** follow-on packs per season, shipped in batches. **Q-3 B:** pack folders from 1.0.x (MOD-01b first). **Q-4 C:** modern era later, no date.
- Roadmap page (local, producer review): `G:\git\futtoboru-private\seasons-roadmap\index.html` — packs A (1893-98), B (1898-1905), C (1905-15), D (1915-25), E (1925-39), horizon.

## 6. Producer questions still open (recommended first)
- **Q-1 Second start season.** A (rec): 1892-93 (two divisions, 1.0.x) · B: 1898-99 · C: 2025-26 "today" · D: Argentina 1893 first.
- **Q-2 How later seasons arrive.** A (rec): follow-on packs per season up to the next rule epoch, shipped in batches (1893-98) · B: one pack per epoch only · C: "beyond the packs" generated seasons only, packs later.
- **Q-3 Distribution.** A (rec): packs grow core (one download) until 1.1; MOD-01b pack folders after (optional packs, new countries) · B: separate pack folders from 1.0.x.
- **Q-4 Modern era.** A (rec): own release track after 1.2, scoped by a design doc of the missing systems · B: start it now beside the 1890s packs · C: later, no date.
- **Q-5 Research lanes now.** A (rec): retarget to pack gaps (1893-99 England + Argentina 1893) · B: keep bulk research · C: pause until the plan is picked.
