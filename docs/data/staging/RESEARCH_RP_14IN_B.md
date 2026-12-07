# RP-14in-b: European cup ties 1962-64 (cross-country anchor for club strength)

Branch `ws/R-RP-14in-b`, based on `origin/ws/R-RP-14in` (RP-14in part (a) is not yet on `research`). The season.json files here are the RP-14in ones plus the new editions; on fold they supersede RP-14in's 1962-63 / 1963-64 files (all earlier content kept).

| File | Rows | Clubs | Sources |
|---|---|---|---|
| `europeancup_1962-63.csv` | 59 | 30 | RSSSF `ec196263.html` + en Wikipedia (dates, attendance, venues) |
| `cupwinnerscup_1963-64.csv` | 62 | 29 | RSSSF `ec196364.html` only |
| `fairscup_1963-64.csv` | 65 | 32 | RSSSF `ec196364.html` only |
| `cupwinnerscup_1962-63.csv` | 48 | 24 | RSSSF `ec196263.html` only |
| `fairscup_1962-63.csv` | 66 | 32 | RSSSF `ec196263.html` only |

- RSSSF prints leg scores team1-team2 for both legs; the first-named team is leg-1 home unless a footnote names the venue. Dates are printed only for finals, so the four RSSSF-only files carry dates for finals only; attendances and venues only where printed.
- Conflicts left blank (European Cup 1962-63): final attendance (RSSSF 45,000, Wikipedia 45,715); venue of Galatasaray v Polonia Bytom (RSSSF note says Chorzow, Wikipedia says Istanbul). Home/away of play-offs and the final follow Wikipedia's order; scores agree everywhere.
- Reused ids with judgement calls: `us-luxembourg-1965` (US Luxembourg), `fc-vorwaerts-frankfurt` (ASK Vorwaerts Berlin), `fsv-zwickau` (Motor Zwickau), `fc-zbrojovka-brno` (Spartak Brno), `fc-brasov-1936` (Steagul Rosu Brasov), `rfc-liege`, `ssc-napoli`, `athletic-club-de-madrid`, `b1913-1965`, `tasmania-berlin-1965`; to be checked at review.
- 16 new clubs in `clubs.json` (-1962/-1963 suffix; city selections such as Basle XI, Leipzig XI, Utrecht XI, Copenhagen XI and Odense XI are marked as selections, not clubs).
- Not reached: Copa Libertadores 1964, 1963, 1962; Wikipedia second source for the four RSSSF-only cups.

## Fold (RP-14in-b, 2026-12-06)
- `incoming/RP-14in-b/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
