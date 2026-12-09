# RB3-ARG09CL: the 5 open `-ar-unresolved` ids of RB3-ARG09R, 09B, 12R, 12B, 16R, 16B, 20R, 20B, plus the RSSSF town codes

## Result
- The eight batches (read from `origin/research`: folded ones as top-level `*_RB3-ARG<id>.csv`, 16B and 20B from their incoming folders) use 30 distinct `-ar-unresolved` ids; 25 were already resolved by RB3-ARG73CL / 77CL / 81CL / 85CL / 91CL. **5 are resolved here** (`proposed/club_resolutions_RB3-ARG09CL.json`, shape of RB3-ARG91CL): 3 folds (`probable`) and 2 new records (`unverified`).
  - `atletico-parana-ar-unresolved` (114 uses, 12B/16B) -> `atletico-parana` (RB3-ARG67F incoming: fold it first). es lead: Primera B Nacional 2015, 2016, 2016/17.
  - `mercedes-buenos-aires-ar-unresolved` (57, 20B) -> `club-mercedes-mercedes` (RB3-ARG91CL incoming: fold it first). es lead: invited to the AFA in April 2022, Primera D.
  - `uai-urquiza-ar-unresolved` (563, 09B/12B/16B/20B) -> `ferrocarril-urquiza` (RB3-ARG85CL stub, Villa Lynch): es article, founded 1950 as Ferrocarril Urquiza, merged with Club Deportivo UAI in Aug 2009. The PM adds a nameHistory "UAI Urquiza" from 2009.
  - `real-pilar-ar-unresolved` (213, 16B/20B) -> new `real-pilar` (founded 17 Feb 2017).
  - `union-mar-del-plata-ar-unresolved` (45, 12B) -> new `union-mar-del-plata` (founded 1 Dec 1926; B Nacional 2015, relegated).
- **`amd-personal-de-crucero-del-norte`** (used directly as a club id in 12B, not an unresolved id) gets its record in `clubs.json`: Crucero del Norte, Garupá (Misiones), founded 28 Jun 2003, Primera B Nacional 2012-14, Primera División 2015 (es "Club Mutual Crucero del Norte"). The expansion of "AMd" is not printed by any page read; `fullName` is the es title.
- RB3-ARG16B was on a `b3/R-RB3-ARG16B` branch when the lane started and on `origin/research` after a later fetch; it is included (its only open ids are among the 5 above).

## Town codes (item 2)
- **No RSSSF page prints a legend of the codes.** `argall.html` (clubs and divisional movements) and `arg-names.html` (name changes) carry none; `argclub.html` ("List of Argentinian clubs and divisional movements, professional era 1931-2022") lists every club with complete name, founding date, home town, regional league and its seasons per level. A code is settled here only where exactly one club's printed span of seasons equals the printed promotion/relegation years. The letters themselves stay unexpanded unless said.
- 7 codes: **OYO** = Huracán (Tres Arroyos): III 1999/2000-2000/01, II 2001/02-03/04 and 05/06-06/07, I 2004/05 (fold of 91CL kept, `confirm`; "OYO" reads as the end of "arrOYOs", my reading). **SMa** = San Martín (San Martín, Mendoza): III 1995/96-96/97, II 1997/98-2005/06, III 2006/07 (91CL fold kept). **MCo** = San Martín (Monte Comán, Mendoza): III 1997/98-98/99, Argentino A 1996/97 final stage (kept; the stub now has province Mendoza and founding 15 Apr 1921). **UAQ** = Independiente Villa Obrera (Chimbas, San Juan): III 2002/03 only. **AFA** = Huracán (San Rafael): III 1995/96-2001/02. **SSJ** = Talleres (Perico, Jujuy): III 2002/03-08/09. **Raf** = Unión (Sunchales): III 2003/04-11/12 (Sunchales is in the Liga Rafaelina; "Raf" = the league is my reading).
- Re-resolutions with action `replace` (6, all `probable`): `ferrocarril-ar-unresolved` -> `ferrocarril-concordia` (the one bare "FERROCARRIL", Concordia, III 1995/96-97/98); `general-san-martin-ar-unresolved` -> `sportivo-general-san-martin-formosa` (III 1995/96-96/97, same founding date as the staged id); `huracan-afa-ar-unresolved` -> `huracan-san-rafael`; `independiente-uaq-ar-unresolved` -> `independiente-villa-obrera`; `talleres-ssj-ar-unresolved` -> `talleres-perico`; `union-raf-ar-unresolved` -> new `union-sunchales`. Action `enrich` (4 stubs kept, more data from argclub in `clubs.json`): `central-rio-segundo` (founded 11 Jun 1943), `san-martin-el-banado` (Catamarca, 3 Apr 1942), `san-lorenzo-formosa` (30 Apr 1960), `san-martin-monte-coman`. `clubs.json` holds 8 records (4 new + the 4 enriched stubs; the fold keeps top-level and lists the differences).

## Sources
- es Wikipedia through the public MediaWiki API (plain GET, descriptive User-Agent, serial, ~2.2 s apart, 429s waited out by Retry-After): searches and the lead/full text of `Club Atlético Paraná`, `Club Atlético Unión (Mar del Plata)`, `Club Mercedes`, `Real Pilar Fútbol Club`, `Club Deportivo UAI Urquiza`, `Club Mutual Crucero del Norte`, `Club Atlético Unión (Sunchales)`.
- RSSSF (plain GET, a few pages, 3 s apart): `tablesa/argclub.html`, `argall.html`, `arg-names.html`, `arg3-93.html`; the printed CSV sources of the batches.

## Unsure pairs (`proposed/unsure_pairs_RB3-ARG09CL.json`, 10)
UAI Urquiza / Ferrocarril Urquiza (one id or split at the 2009 merger); Real Pilar / `pilar-1965`; Mercedes / `atletico-mercedes`; Atlético Paraná / the San Nicolás and Zárate namesakes; and the five code folds settled by span only (UAQ, SSJ, AFA, Raf, bare Ferrocarril, bare General San Martín).

## Gaps
- Grounds, places and colours are not staged. "AMd" and the code letters (AFA, UAQ, SSJ, Raf, OYO, SMa) are not expanded by RSSSF.
- `clubs.json` founding years come from article leads or argclub; Crucero's stadium and capacity were not taken.
- Next: 1 - a nameHistory field pass for renamed clubs (UAI Urquiza, Barracas Bolívar); 2 - RSSSF club pages of the Torneo Argentino B era for the remaining placeholder stubs of 85CL.

## Fold (RB3-ARG09CL, 2026-12-09)
- `incoming/RB3-ARG09CL/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 4 differing, 0 squads unioned
- `proposed/club_resolutions_RB3-ARG09CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/unsure_pairs_RB3-ARG09CL.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `san-martin-monte-coman` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `san-martin-el-banado` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `central-rio-segundo` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `san-lorenzo-formosa` differs from the top-level record (top-level kept, sources/notes merged)
