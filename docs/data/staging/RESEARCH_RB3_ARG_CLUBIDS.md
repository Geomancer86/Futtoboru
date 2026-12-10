# RB3-ARG-CLUBIDS: Argentine club ids that differ between batches

Evidence list for the WS research PM. Nothing here is folded; no core/staging file was touched. Scope: all RB3-ARG* incoming folders and folded top-level staging files named *RB3-ARG* on origin/research (develop copies were compared; they hold no extra RB3-ARG ids), staging clubs.json on research (5786 records) and develop (5817), core clubs on both (630 / 671 incl. season packs). Staging `aliases.json` does not exist on either branch (aliases moved to inputs, docs/data/renames/2026-12-08-aliases-moved-to-inputs.tsv); core aliases.json holds one club alias.

Counts: 877 distinct club ids used; 605 have no record anywhere (604 are `-ar-unresolved` placeholders, 1 is a real id: `circulo-deportivo-nicanor-otamendi`). 293 cases: 11 known (K01-K11), 89 placeholder-vs-record (A001-A089), 193 name-subset pairs (B001-B193).

Verdicts: 11 known cases all settle as SAME for the main pair (K04 and K10 each keep one unsure sub-pair; K01, K07, K10 each list a namesake that is DIFFERENT); 89 A cases are same by id construction (suffix only, record exists; not source-checked one by one); 193 B cases are unsure (not researched: a town-less id vs a town-qualified id may be a namesake).

| Case | Ids (rows) | Verdict | Canonical | Alias rows |
|---|---|---|---|---|
| K01 Quilmes: quilmes-club vs quilmes-cricket-club (and namesakes) | `quilmes-club` (245), `quilmes-cricket-club` (3007), `argentino-de-quilmes` (2260), `quilmes-mar-del-plata` (2), `quilmes-mar-del-plata-ar-unresolved` (17), `quilmes-tres-arroyos-ar-unresolved` (12) | same (quilmes-club = quilmes-cricket-club for the 1965+ rows only); the others are different (high) | `quilmes-cricket-club` | quilmes-club -> quilmes-cricket-club; quilmes-mar-del-plata-ar-unresolved -> quilmes-mar-del-plata |
| K02 Altos Hornos Zapla | `altos-hornos-zapla` (48), `altos-hornos-zapla-palpala` (84), `altos-hornos-zapla-jujuy-ar-unresolved` (102) | same (high) | `altos-hornos-zapla` | altos-hornos-zapla-palpala -> altos-hornos-zapla; altos-hornos-zapla-jujuy-ar-unresolved -> altos-hornos-zapla |
| K03 Círculo Deportivo (Nicanor Otamendi) | `circulo-deportivo-nicanor-otamendi` (2), `circulo-deportivo-mar-del-plata` (26), `circulo-deportivo-mar-del-plata-ar-unresolved` (27) | same (high) | `circulo-deportivo-nicanor-otamendi` | circulo-deportivo-mar-del-plata -> circulo-deportivo-nicanor-otamendi; circulo-deportivo-mar-del-plata-ar-unresolved -> circulo-deportivo-nicanor-otamendi |
| K04 Américo Tesorieri | `americo-tesorieri-catamarca` (8), `tesorieri-la-rioja` (10), `americo-tesorieri-catamarca-ar-unresolved` (13), `americo-tesorieri-la-rioja-ar-unresolved` (2), `tesorieri-la-rioja-ar-unresolved` (6) | same for the La Rioja club (rows 1967-76); the 13 RB3-ARG81R rows are unsure (medium) | `americo-tesorieri-catamarca` | tesorieri-la-rioja -> americo-tesorieri-catamarca; americo-tesorieri-la-rioja-ar-unresolved -> americo-tesorieri-catamarca; tesorieri-la-rioja-ar-unresolved -> americo-tesorieri-catamarca; americo-tesorieri-catamarca-ar-unresolved -> americo-tesorieri-catamarca |
| K05 Don Orione (Barranqueras) | `don-orione-barranqueras` (17), `don-orione-resistencia` (2), `don-orione-chaco` (4), `don-orione-chaco-ar-unresolved` (20), `don-orione-resistencia-ar-unresolved` (14) | same (high) | `don-orione-barranqueras` | don-orione-resistencia -> don-orione-barranqueras; don-orione-chaco -> don-orione-barranqueras; don-orione-chaco-ar-unresolved -> don-orione-barranqueras; don-orione-resistencia-ar-unresolved -> don-orione-barranqueras |
| K06 Atlético Uruguay | `atletico-uruguay-concepcion-del-uruguay` (71), `atletico-uruguay-c-del-uruguay-ar-unresolved` (10), `atletico-uruguay-concepcion-del-uruguay-ar-unresolved` (3), `atletico-uruguay-entre-rios-ar-unresolved` (3) | same (high) | `atletico-uruguay-concepcion-del-uruguay` | atletico-uruguay-c-del-uruguay-ar-unresolved -> atletico-uruguay-concepcion-del-uruguay; atletico-uruguay-concepcion-del-uruguay-ar-unresolved -> atletico-uruguay-concepcion-del-uruguay; atletico-uruguay-entre-rios-ar-unresolved -> atletico-uruguay-concepcion-del-uruguay |
| K07 Pacífico (Neuquén) | `pacifico-neuquen` (5), `pacifico-neuquen-ar-unresolved` (15), `pacifico-general-alvear-ar-unresolved` (30) | same (pacifico-neuquen pair); General Alvear one is different (high) | `pacifico-neuquen` | pacifico-neuquen-ar-unresolved -> pacifico-neuquen |
| K08 Huracán (Corrientes) | `huracan-corrientes` (221), `huracan-corrientes-ar-unresolved` (2) | same (high) | `huracan-corrientes` | huracan-corrientes-ar-unresolved -> huracan-corrientes |
| K09 Atlético de la Juventud Alianza (San Juan) | `atletico-de-la-juventud-alianza-san-juan` (90), `atletico-de-la-juventud-alianza-san-juan-ar-unresolved` (83), `atletico-de-la-juventud-ar-unresolved` (15) | same (high) | `atletico-de-la-juventud-alianza-san-juan` | atletico-de-la-juventud-alianza-san-juan-ar-unresolved -> atletico-de-la-juventud-alianza-san-juan; atletico-de-la-juventud-ar-unresolved -> atletico-de-la-juventud-alianza-san-juan |
| K10 Atlético Concepción (Banda del Río Salí) | `atletico-concepcion-tucuman` (74), `atletico-concepcion-tucuman-ar-unresolved` (63), `concepcion-futbol-club-tucuman` (3), `concepcion-tucuman-ar-unresolved` (31) | same (first two); Concepción F.C. is a different club (medium) | `atletico-concepcion-tucuman` | atletico-concepcion-tucuman-ar-unresolved -> atletico-concepcion-tucuman |
| K11 Deportivo Roca (General Roca) | `deportivo-roca-general-roca` (8), `deportivo-roca-rio-negro-ar-unresolved` (118) | same (high) | `deportivo-roca-general-roca` | deportivo-roca-rio-negro-ar-unresolved -> deportivo-roca-general-roca |

## Sources used
- es Wikipedia: Quilmes Atlético Club, Américo Tesorieri, Don Orione Atletic Club, Club Atlético Uruguay, Club Atlético Concepción, Deportivo Roca (read through the fetch tool; quotes in the JSON are the tool summary of the page). Pages for Altos Hornos Zapla, Círculo Deportivo Otamendi and Pacífico (Neuquén) returned 404 at the guessed URL (not retried): Zapla rests on the two staged notes citing the club article; Otamendi and Pacífico rest on web-search summaries (Copa Argentina, Diario Jornada, es Wikipedia Torneo Regional 1969), page text not read. No Wikidata.
- Staged notes and the RESEARCH.md of RB3-ARG-COACH2/3, MATCHDAY, TREG/TREG2, 71SQ2, 77SQ, REG67C/D (quoted in the JSON).

## Findings for the PM
- Systemic: 604 ids ending `-ar-unresolved` sit in folded RB3-ARG*R / *B / *CD files with no record; 89 of them have a recorded id with the identical stem (cases A*), so one alias each closes them. `club_resolutions_RB3-ARG67F.json` already maps 53 of them.
- Quilmes: only the 36 COACH/COACH2 rows use `quilmes-club`; remap in those batches, never alias the 1892 core record.
- Core `americo-tesorieri-catamarca` has the wrong town (La Rioja): file a core correction. `altos-hornos-zapla` core is thin; staged `-palpala` holds the data (fold, then alias).
- Check the 81R rows for Tesorieri (La Rioja or the 1933 Catamarca namesake) and the 2 `deportivo-roca-rio-negro` rows before Sept 1974.
- Row-count definition: occurrences in club-id fields; a match row counts once per side.

## Files
- `club_id_variants.json` (cases with ids, batches, files, records, printed names, evidence, canonical, alias rows), `missing_club_records.csv` (605 ids with no record; columns include stem_has_record and nearest_recorded_ids).

## Fold (RB3-ARG-CLUBIDS, 2026-12-09)
- `incoming/RB3-ARG-CLUBIDS/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/club_id_variants_RB3-ARG-CLUBIDS.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): evidence for the PM, folded as proposed/club_id_variants_RB3-ARG-CLUBIDS.json; no alias, canonical or core correction applied (probable/same rulings stay under the promotion gate).
