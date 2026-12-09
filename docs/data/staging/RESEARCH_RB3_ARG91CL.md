# RB3-ARG91CL: the 56 open `-ar-unresolved` club ids of RB3-ARG91B, 94B, 97B, 97B2, 00R, 00B, 03B and 06B

## Result
- The eight batches use 84 distinct `-ar-unresolved` ids in their CSVs (91B 1991-94, 94B 1994-97, 97B/97B2 1997-2000, 00R/00B 2000-03, 03B 2003-06, 06B 2006-09; folded batches read from the top-level staging files `*_RB3-ARG<id>.csv`, 06B from its incoming folder); 28 were already resolved by RB3-ARG73CL / 77CL / 81CL / 85CL; **56 are resolved here** (`proposed/club_resolutions_RB3-ARG91CL.json`, shape of RB3-ARG85CL).
- **26 folds to an existing id**: 23 `probable`, 3 `unverified` (`andino`, `atletico-alianza`, `social-espanol`). Targets include ids still only in incoming folders (`puerto-nuevo-campana`, `grupo-universitario-tandil`, `general-belgrano-tapiales` of RB3-ARG85CL; `huracan-comodoro-rivadavia`, `juventud-unida-universitario-san-luis`, `atletico-de-la-juventud-alianza-san-juan` of RB3-ARG67F): fold those batches first.
- **20 new records with an es Wikipedia club article** (`unverified`; 17 with a founding date printed in the lead) and **10 stubs** (`placeholder`): `clubs.json` holds 30 records.
- Method of decision: the bare RSSSF forms (`Atlas`, `Rivadavia`, `Racing (OVR)`, `Huracán (OYO)`...) carry no town. They were settled only where a page I read ties the printed form to one club by name, league or the promotion/relegation year: es Wikipedia season pages (Torneo del Interior 1991-95, Torneo Argentino A 1996-2006, Torneo Argentino B 1995-2006, Primera D 1991-95/2003-04) and the club article. Where only the years fit and the code is not decoded (`Huracán (OYO)`, `San Martín (SMa)`) the fold says so and is listed as an unsure pair.
- **Pairs the brief named:** `almirante-brown-arrecifes` new record (not `almirante-brown`); `barracas-bolivar` folded to `sportivo-barracas` (RSSSF note plus es article: renamed Barracas Bolívar in 2003); `centro-espanol` folded to `centro-espanol-villa-sarmiento-1965`; `atlas` folded to `atlas-buenos-aires-1965`; `germinal` folded to `germinal-rawson` (85CL had already folded Germinal (Trelew) there); `huracan-oyo` folded to `huracan-tres-arroyos` by the two promotion years; `barraca` folded to `barraca-paso-de-los-libres` (es Argentino B 1997-98 prints "Barraca (PdlL)" champion).

## Sources
- es Wikipedia through the public MediaWiki API (plain GET, descriptive User-Agent, serial, one request every ~2.2 s, every 429 waited out by its Retry-After; nothing circumvented). Searches for ~20 clubs, wikitext of the season pages above, and the lead / full text of about 45 club articles. An article is taken only when its lead names the same town or league as the printed form.
- Printed forms and use counts: the CSVs of the eight batches; per-id sources are the RSSSF URLs printed in the rows (`SRC:` column) plus the es Wikipedia pages cited in the notes.
- Existing ids were checked by id and name against core, top-level staging and the clubs of RB3-ARG67F, 73CL, 77CL, 81CL and 85CL.

## Unsure pairs (file `proposed/unsure_pairs_RB3-ARG91CL.json`, 24)
Almirante Brown (Arrecifes) vs the bare Zonal Sureste one (and 97B's `almirante-brown-ar-unresolved` uses, which are probably Arrecifes); Barracas Bolívar/Sportivo Barracas; Centro Español; Atlas; Germinal; Huracán (OYO); Barraca; General Belgrano (La Pampa vs Tapiales); Lugano/General Belgrano (Tapiales); Puerto Nuevo/Puerto Nuevo (Campana); Social Español/Deportivo Español; Sportivo Italiano/Deportivo Italiano; Andino (La Rioja, plus the 1993-94 C to B Metro row); Atlético Alianza; Huracán (CRD); San Martín (SMa); Independiente (UAQ); Huracán (AFA); Liniers (BB) vs `liniers-1965`; Luján de Cuyo vs its predecessor clubs; Juventud Unida Universitario vs `juventud-unida-san-luis`; Club Mercedes; Deportivo Patagones; General San Martín.

## For the PM
- RB3-ARG97B used `almirante-brown-ar-unresolved` for Almirante Brown (Arrecifes) (RB3-ARG00B note); RB3-ARG85CL resolved that id to the placeholder `almirante-brown`: re-point the 97B/94B uses to `almirante-brown-arrecifes` when folding.
- RB3-ARG91B's `andino` movements row 1993-94 (C to BM) is probably a metropolitan Andino, not La Rioja.

## Gaps
- 10 stubs: `ferrocarril`, `general-san-martin`, `huracan-afa`, `independiente-uaq`, `talleres-ssj`, `union-raf` (bare forms with undecoded RSSSF codes) plus `central-rio-segundo`, `san-martin-el-banado`, `san-martin-monte-coman` (town from the Interior/Argentino pages, no article) and `san-lorenzo-formosa`. Next: the es Torneo Argentino B pages 1995-96 to 2001-02 list town per club; a table of the RSSSF codes (OYO, UAQ, AFA, SSJ, SMa, MCo, Raf) from the RSSSF legend page would settle most of them.
- Grounds, places and colours are not staged (only founding dates printed in leads, in the notes).
- The 1991-92/92-93 Interior pages (Torneo Zonal playoffs) were used only to read the town of six ids; their results are not re-checked.

## Fold (RB3-ARG91CL, 2026-12-09)
- `incoming/RB3-ARG91CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 29 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG91CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG91CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `rosario-puerto-belgrano` differs from the top-level record (top-level kept, sources/notes merged)
