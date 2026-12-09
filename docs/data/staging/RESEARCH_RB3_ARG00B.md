# RB3-ARG00B: Argentine lower levels 2000-01 to 2002-03, and divisional movements

Follows RB3-ARG97B and RB3-ARG97B2 (on `origin/research`): same file names, keys, CSV shapes, stage names.

## Sources
- RSSSF (plain GET, HTTP 200, page encoding Latin-1, decoded as such, footer emails not staged):
  Primera B Nacional `arg2-01`, `arg2-02`, `arg2-03`; Primera B Metropolitana `arg3-01`, `arg3-02`, `arg3-03`;
  Primera C `arg4-01`, `arg4-02`, `arg4-03`; Primera D `arg5-01`, `arg5-02`, `arg5-03` (https://www.rsssf.org/tablesa/<page>.html);
  divisional movements `argall` (https://www.rsssf.org/tablesa/argall.html).
- Raw pages parsed by script; every table re-summed from the printed results (3 points a win). Confidence: medium (one source per page, internal checks only; the pages carry many printed faults, kept as printed).

## Files (76 CSV + this file)
| Kind | Files | Rows |
|---|---|---|
| results_<season>_argentina-<level> (league, printed date, score, no venue) | 12 | 4212 |
| results_..._playoff (second promotion, Reducido, promotion/relegation, championship playoffs) | 12 | 180 |
| league_table_... (zones, Apertura/Clausura, groups, aggregate) | 32 | 553 |
| relegation_table_... (promedios, `pts_` columns by season) | 17 | 298 |
| movements_2000-01_2002-03_argentina-b | 1 | 80 |
Levels: `bnacional` (zona-metropolitana/zona-interior 2000-01; Apertura, Clausura groups A-C and general 2001-02; Apertura, Clausura, general 2002-03), `bmetro` (one table 2000-01 and 2001-02; Apertura, Clausura groups A-C and percentual general 2002-03), `c` (Apertura, Clausura, aggregate), `d` (Apertura, Clausura, aggregate; 2002-03 is two groups, Northern and Southern, with inter-group games, no aggregate).

## Conventions
- Season key = argall row label; a row of year Y is the moves played from Y+1 (as RB3-ARG97B2). `from_level`/`to_level` filled from this batch's tables (and RB3-ARG00R for first level); 2002-03 destinations are blank (no 2003-04 tables).
- Printed faults kept as printed. The `note` gives the re-sum when it differs (105 of 553 table rows), and applies a printed `[*] 3 points deducted` to the re-sum. An abandoned match stores the printed abandoned score, the award goes in the note; an abandoned match replayed later is not counted twice in the re-sum. "Awarded to both teams" and "abandoned before beginning" rows store no score.
- Second legs print the qualifier in capitals: noted per row. Scorers are in the `note` ("scorers as printed"), brackets left unclosed in the source are marked so.
- July dates: round 1-6 of the first tournament are staged in the start year, playoffs and Clausura in the end year. Round windows `[Mar 18-19]` stage the first day and say so.
- Stage names: `zona-metropolitana`, `zona-interior`, `torneo-apertura`, `torneo-clausura[-group-a]`, `league`, `northern-group`, `southern-group`, `inter-group`; playoffs `first-promotion-playoff`, `second-promotion-playoff`, `promotion-playoff`, `championship-playoff`, `third-fourth-promotion-relegation-playoff`, `promotion-relegation-playoff` (the second block headed "Promotion Playoff" in the C, D and B Metro 2002-03 pages, a playoff against another level), `relegation-playoff`.

## Printed faults worth knowing
- Promedios header printed one year stale on `arg3-01` and `arg5-01` ("97/98 98/99 99/00" for 2000-01): columns staged as the three seasons ending 2000-01 (the third column equals the season table points); each row says so.
- `arg2-03` Apertura "Round 14" is printed empty (10 games missing in the results; table played 19 games each); `arg4-01` clausura row 18 prints goals without a hyphen ("13 58"), kept with a note.
- Goal totals GF != GA in printed tables (e.g. B Nacional 2001-02 general 1237/1257; D 2000-01 clausura 409/404): listed by the build, printed table kept; the re-sum notes show where the printed results disagree.
- Re-sum played counts off by one for a few clubs (D 2002-03 Ferrocarril Urquiza and Deportivo Paraguayo; B Nacional 2002-03 San Martín (San Juan)): probably an abandoned or "awarded to both" match without a stored result (not verified).
- B Nacional 2002-03 Deportivo Español (movements): printed "(*) Social Español replaced Deportivo Español in the league" (third-level list); `from_level` BN is taken from the table, the row itself is as printed.

## Club ids
All reused from clubs.json, staging and the precedent batches; no id was left unresolved. Notes:
- `almirante-brown-arrecifes-ar-unresolved` for Almirante Brown (Arrecifes); RB3-ARG97B used `almirante-brown-ar-unresolved` for the same club (two staged ids, one club: PM to merge). B Metro Almirante Brown is `club-almirante-brown`.
- `Sportivo Italiano` (renamed from Deportivo Italiano per the page note) = `deportivo-italiano-buenos-aires`; `sportivo-italiano-ar-unresolved` of RB3-ARG97B2 is probably the same club.
- Atlético Campana = `villa-dalmine`; `San Martín` in Primera C = `san-martin-de-burzaco-ar-unresolved`; `Atlas` = `atlas-ar-unresolved` (maybe `atlas-buenos-aires-1965`); Argentino (Rosario) = `argentino-de-rosario-ar-unresolved`; Gimnasia (ER) = `gimnasia-y-esgrima-concepcion-del-uruguay`; Talleres (R.E.) = `talleres-remedios-de-escalada` (a second staged id, `club-atletico-talleres-remedios-de-escalada`, also exists).
- New `-ar-unresolved` ids, movements file only (not identified, no inference): `9-de-julio-ar-unresolved`, `guillermo-brown-ar-unresolved`, `independiente-uaq-ar-unresolved`, `juventud-unida-universitario-ar-unresolved` (possibly `juventud-unida-san-luis`), `la-florida-ar-unresolved`, `social-espanol-ar-unresolved`, `talleres-ssj-ar-unresolved`, `union-raf-ar-unresolved`. Reused: `atletico-alianza-ar-unresolved`, `general-belgrano-ar-unresolved`, `huracan-afa-ar-unresolved`, `huracan-oyo-ar-unresolved`, `tiro-federal-ar-unresolved`, `barraca-ar-unresolved`, `liniers-bahia-blanca-ar-unresolved`, `cultural-argentino-ar-unresolved`.

## Gaps
- No venues, attendances or line-ups (RSSSF prints none); top-scorer lists on `arg2-03` not staged.
- `arg2-03` round 14 (Apertura) results; Primera D 2002-03 has no aggregate table (none printed).
- Interior levels below B Nacional (Torneo Argentino) are out of this batch; the mixed argall lists keep levels blank for those clubs.
- Not read: es Wikipedia season articles (RSSSF covered every level and season of the batch).

## Fold (RB3-ARG00B, 2026-12-09)
- `incoming/RB3-ARG00B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
