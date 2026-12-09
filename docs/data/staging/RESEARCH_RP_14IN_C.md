# RP-14in-c: Copa Libertadores 1962, 1963, 1964 (club-strength anchor, last part)

Sources, one request at a time: RSSSF `sacups/copa62.html`, `copa63.html`, `copa64.html` (the `copalib<year>.html` names are 404; the 1965 file used `copa65.html`) and en Wikipedia `<year>_Copa_Libertadores` (the 1962 and 1964 pages read to character 100,000 of about 123,000; the match tables were complete). No Wikidata. Page text read through the fetch tool's summary. One RSSSF re-read (1964) to check the Barcelona v Deportivo Italia line: it prints 0-1 as Wikipedia does.

| Year | File | Matches | New clubs | Blanks / conflicts |
|---|---|---|---|---|
| 1962 | `copalibertadores_1962.csv` | 26 | 0 | final attendances (both legs) blank: RSSSF 55,000 / 30,000 v Wikipedia 48,105 / 18,000 |
| 1963 | `copalibertadores_1963.csv` | 20 | 0 | Botafogo v Millonarios (31 Jul) not played, row with blank goals; final first-leg attendance blank (RSSSF 55,000 v Wikipedia 100,000) |
| 1964 | `copalibertadores_1964.csv` | 26 | 0 | Millonarios v Independiente (8 Jul) not played, row with blank goals |

- Dates: both sources print the date of each match; they agree everywhere. Attendances of group and semi-final matches 1962 are Wikipedia's only (RSSSF prints none).
- Clubs: Penarol = `curcc`; Botafogo = `botafogo-football-club` (1904 football club, merged 1942 into Botafogo de Futebol e Regatas, taken as continuous); Everest = `everest-guayaquil`; Bahia = `esporte-clube-bahia`; Deportivo Municipal La Paz = `municipal-la-paz`; Racing = `racing-club-avellaneda`. No new club records, so no `clubs.json` in this folder.
- Editions `copa-libertadores-1962/-1963/-1964` added to incoming `seasons/<year>/season.json` (all existing content kept). Competition `copa-libertadores` already exists.
- Next: a second RSSSF/Wikipedia read for 1960 and 1961 (first two editions) if the anchor wants them.

## Fold (RP-14in-c, 2026-12-06)
- `incoming/RP-14in-c/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
