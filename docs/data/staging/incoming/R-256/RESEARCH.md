# R-256: Europe's other leagues 2002-03 to 2005-06 + cup finals (lane, 2026-12-02)

`python tools/data/staging.py validate --incoming R-256`: 0 errors. Sonnet. Fetch tool only (no curl); no bot check or refusal met. English Wikipedia season pages read through the fetch tool's small summariser, so every figure is `unverified`. No people, clubs or squads were added.

(Interim file; the final counts, gaps and club list are written at the end of the lane.)

## Counts so far
- `era/events.json`: one `press` news-only event per final table, each note carrying the table as printed and the code check (W+D+L = P, pts = 3W+D, points in order, wins = losses, GF = GA). Flags are written as printed; deductions are only noted where the page text prints them.
- Leagues staged 2002-03 to 2005-06: Turkey, Russia (calendar years 2002-2005), Ukraine, Switzerland, Austria, Denmark, Sweden (2002-2005), Norway (2002-2005), Poland, Czech Republic, Croatia (championship + relegation group in one event), Romania, Serbia and Montenegro (`serbia`).
