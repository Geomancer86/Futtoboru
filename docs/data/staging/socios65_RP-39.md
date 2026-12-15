# RP-39 socios and dues, Argentina 1965 (research, staging only)
Result: THIN. One count at 1965 (River), nothing else dated 1964-66; dues not found anywhere. CSV: `socios65_RP-39.csv`.

## Where the game holds socios
- `gamedata/season-1965/seasons/1965/squads.json`: per-club `socios` (m$n money too), all `placeholder` (D30), banded generated values (pack.json note ARG65-03). Same in season-1967 squads.
- `gamedata/core/finances/member_clubs.json` `member-clubs-argentina-1965`: baseSocios 30000 at stature 50, duesTop 25 m$n a month, `placeholder` (ARG65-08, NAC67-12 calibration from Racing 1967).
- River 60000 is the only pack value that matches a source.

## Found (as-of dated)
| club | as_of | socios | confidence | game |
|---|---|---|---|---|
| River | Oct 1965 | 60,000 | low (one source, Panorama via fan page; read twice by two lanes) | 60,000 |
| Boca | ~1961 | ~45,000 | low (Infobae 2021, year not printed) | 58,200 |
| Estudiantes LP | 1971 | 75,326 record | unverified (es.wikipedia) | 65,100 |
| Rosario Central | 31 Jan 1965 | 7,913 voters | low, voters not socios | 54,900 |
Boca "200,000 by 1967" is an Armando aim, not a count. Everything else in the pack (14 Primera clubs) has no source.

## Dues
No cuota social 1965-67 (activo, cadete, vitalicio) found; the game's duesTop 25 m$n stays a calibration number. No AFA printed vote-by-socios table found.

## How they map
`socios` (club field) = River 60,000 sourced; Boca could be lowered toward 45-50k only with a second read; the others stay placeholders. Dues feed `duesTop`; leave 25 until a figure appears.

## Gaps and where to look next
El Gráfico (403 on every page), Clarín/La Nación/Primera Plana hemeroteca, Frydenberg "Historia social del fútbol" (Siglo XXI 2011, book, not online), club memorias y balances (Independiente, Racing, San Lorenzo), AFA assembly minutes, Rosario papers (La Capital). Searches for all 18 clubs returned only 2020s AFA counts (River 352k, Boca 283k in 2025), useless for 1965. A forum claim (San Lorenzo 3rd by socios until the late 1960s) is unsourced and not used.
