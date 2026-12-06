# RP-14in: club strength inputs 1962-65 (England, Scotland, Argentina, European and South American cups)

Producer D75 priority 1; RESEARCH_PLAN_1965 section 4 steps 2-3 (division gap from promoted/relegated clubs; cross-country anchor from cup ties). Wikipedia season pages, one request at a time through the fetch tool; no Wikidata. RSSSF was not fetched in this batch, so each table has one fetched source (every table balances and GF = GA per division, which is the cross-check).

## Part (a): England 1962-63, 1963-64, 1964-65 (Divisions 1-4) and Scotland (Divisions One, Two)
12 English tables (22/22/24/24 clubs) and 6 Scottish tables (18 and 19 clubs) in `league_table_<season>_<first|second|third|fourth|scottish-first|scottish-second>.csv` (387 rows: 3 seasons x (22+22+24+24+18+19)). Sources: en Wikipedia `<season>_Football_League` and `<season>_in_Scottish_football`. Every row has W+D+L=P and 2W+D=Pts; goals for equal goals against in every table. `table_exceptions_RP-14in.json` is `[]`.
- No new club ids: every club resolved to an existing staged or core id (the same continuous-club convention as the 1965-66 tables: `newton-heath` Manchester United, `royal-arsenal`, `ardwick` Manchester City, `small-heath` Birmingham City, `stoke`, `new-brompton` Gillingham, `southport-central`, `clapton-orient`, `leicester-fosse`, `millwall-athletic`, `afc-bournemouth`, `burslem-port-vale`).
- "E. S. Clydebank" (Scottish Division Two 1964-65) is `east-stirlingshire`: the en Wikipedia club page says East Stirlingshire merged with Clydebank Juniors in 1964 and used that name for one season, 1964-65, then reverted.
- Scottish Division One 1964-65: Kilmarnock and Hearts both 50 points; the printed order (Kilmarnock first, champions on goal average) is kept.
- Editions added to `seasons/1962-63`, `1963-64`, `1964-65` (existing content kept): `football-league*` and `scottish-league*` editions with participants in table order; no results.

## Part (b): Argentina Primera 1962, 1963, 1964
Already staged in `docs/data` (`league_table_196x_argentina.csv`, `results_196x_argentina.csv`, editions `argentine-primera-division-196x` in `seasons/1962..1964`); all three tables balance. Nothing added.

## Part (c) and (d)
See the sections below if present; anything not listed was not reached in the time box.
