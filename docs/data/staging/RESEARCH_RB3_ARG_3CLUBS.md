# RB3-ARG-3CLUBS research

Finding: all three ids already exist as club records on develop (staged `clubs.json` and core `season-1965/clubs.json`, from
RB3-ARG67F, with name, fullName, founded, town in notes). The premise "no club record" is stale; the `-HOLD` squad folders
were not on origin/develop in this tree. `clubs.json` here carries the three ids with `replaces: true`, adding only what two
reads gave (day disputes, nicknames, ground and colours in notes). No alias needed. The club shape has no colours or ground field;
grounds are not staged because no page printed an opening date (Cipolletti, Patria) or only one source did (Uruguay, 1915).

| Club | Field | Value | Reads | Confidence |
|---|---|---|---|---|
| cipolletti | name / town | Club Cipolletti, Cipolletti, Rio Negro | es wiki, en wiki | verified |
| | founded | 15 Oct 1926 (es History section: 26 Oct) | es, en, Once Patagonico | year verified, day disputed |
| | ground | La Visera de Cemento, Mengelle 210; no opening date; capacity 11-15k by page | es, en, Once Patagonico | unverified (undated) |
| | colours | black and white vertical stripes | es, Once Patagonico | verified |
| sportivo-patria-formosa | name / town | Club Sportivo Patria (en infobox: Club Patria), Formosa, Formosa | es, en | verified |
| | founded | 14 Oct 1911 (es) vs 24 Oct 1911 (en) | es, en | year verified, day unverified |
| | ground | Estadio Antonio Romero, Av. Gutnisky 2800, Liga Formosena owns; no date; 23k es / 33k en | es, en | unverified (undated) |
| | colours | red and white stripes ("bastones rojos y blancos") | es only (en: images) | unverified |
| atletico-uruguay-concepcion-del-uruguay | name / town | Club Atletico Uruguay, Concepcion del Uruguay, Entre Rios | es, en, Desde La Ventana | verified |
| | founded | 1 Sep 1904 | es, en, Desde La Ventana | verified |
| | ground | Estadio Simon Luciano Plazaola, Urquiza y Los Tulipanes, 8,000, opened 1915 | es (year), Desde La Ventana copy | unverified (year one source) |
| | colours | dark blue and white vertical stripes, white shorts | es; DLV copies it | unverified (one independent text) |

## Sources read
es.wikipedia Club_Cipolletti, Club_Sportivo_Patria, Club_Atletico_Uruguay; en.wikipedia Club_Cipolletti, Sportivo_Patria,
Atletico_Uruguay; oncepatagonico.com.ar/club-cipolletti; desdelaventana.com.ar (Atletico Uruguay, a copy of es Wikipedia text).
interiorfutbolero.com.ar pages returned only a title (nothing read). No Wikidata. No RSSSF page fetched this lane (the earlier
lane's RSSSF links are kept as sources).

## Gaps and next
- Ground opening dates for La Visera de Cemento and Antonio Romero; the two missing independent colour reads (Patria, Uruguay).
- WS PM: alias `atletico-uruguay-c-del-uruguay` to `atletico-uruguay-concepcion-del-uruguay` (RB3-ARG85CL resolution), after
  checking the squads do not collide; `san-martin-cipolletti` and `union-deportivo-catriel-cipolletti` are other Cipolletti clubs, not this one.
- Fold the held squads against the existing ids; the clubs are already there, so no `club_resolutions` row is needed.

## Fold (RB3-ARG-3CLUBS, 2026-12-09)
- `incoming/RB3-ARG-3CLUBS/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 171 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1973/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1975/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1976/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1977/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1979/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1980/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1984/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1985/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): on research the three clubs had no record (develop has them from a later WS lane), so clubs.json folded as 3 new staging records with `replaces` dropped (core on research has none; the develop integration merges them by id). The 8 held squads of these clubs (cipolletti 1973/75/77/79/80/85, sportivo-patria-formosa 1976, atletico-uruguay-concepcion-del-uruguay 1984; 171 men, 0 id clashes, no staged squad for those club-seasons) moved out of the RB3-ARG73SQR/75SQR/76SQ/77SQR/79SQ/80SQ/84SQ/85SQ -HOLD folders and folded here under the identity rule. Alias atletico-uruguay-c-del-uruguay not written (PM decision).
