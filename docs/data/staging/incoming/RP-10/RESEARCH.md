# RP-10: Argentina Primera B 1965 + 1966

Source: es Wikipedia "Campeonato de Primera División B 1965 (Argentina)" / "... 1966 (Argentina)" (page titles found via
"Primera B (Argentina)"). RSSSF second-level pages were not read (time). Competition: new `argentine-primera-b` (level 2,
country argentina; no earlier second-tier record existed). **pack_ready.py LATAM_LEAGUES has no mapping for it**: it would
need `"argentine-primera-b": "_argentina-b"` (tools not edited). Files: `league_table_<Y>_argentina-b.csv`,
`results_<Y>_argentina-b.csv`.

Fold note: `seasons/1965/season.json` and `seasons/1966/season.json` here are the full existing files plus one new edition
(`argentine-primera-b-<Y>`); the fold keeps the top-level file when one exists, so the editions must be applied by hand.

## Promotion pool (W65-09): Primera B participants
**1965 (23)**: all-boys, club-almagro, argentino-de-quilmes, arsenal-de-sarandi, central-cordoba-rosario, colon-santa-fe,
club-atletico-defensores-de-belgrano, deportivo-espanol-buenos-aires (new), club-deportivo-moron, sportivo-dock-sud,
club-el-porvenir, excursionistas-buenos-aires, deportivo-italiano-buenos-aires (new; printed "Italiano"),
club-atletico-los-andes, nueva-chicago, quilmes-cricket-club (Quilmes AC, the id the Primera 1966 rows use),
club-atletico-san-telmo, club-atletico-sarmiento-junin, talleres-remedios-de-escalada, club-atletico-temperley,
club-atletico-tigre, club-atletico-union-santa-fe, villa-dalmine (new). Promoted: Colon (champions), Quilmes. No relegation.

Id notes: `talleres-remedios-de-escalada` and `club-atletico-talleres-remedios-de-escalada` are two staging records of the
same club (both founded 1 Jun 1906); the first is the one the Primera tables 1926-1936 use, so it is used here (dedupe
candidate for the PM). Deportivo Italiano and Deportivo Espanol: no earlier Argentine record, created.

Exceptions (1965): Deportivo Italiano (table 12W 9D, rows 11W 10D) and Central Cordoba Rosario (table 13/8/23, GF 68, 24 pts
after a 10-point deduction; rows 13/9/22, GF 62). All other 21 clubs reproduce. Dates: the page prints a date only for the
first match of a block (Saturday) and for the last (Sunday/Monday); the other rows are left undated, nothing inferred.
Results are read through a page-summarising fetch tool, not verbatim text; 506 rows, 11 per fecha throughout.
