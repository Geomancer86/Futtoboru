# R-802: Argentina 1893 start pack, squads and grounds

Goal: every 1893 participant with a ground and >= 14 sourced men (>= 11 minimum). Result: grounds for all five; men fall short
because no 1893 line-up exists on any reachable free page. Nothing was inferred; no person was merged on a name.

## Men per club (staged 1893 squads incl. this batch)
| Club | Men | New | Reused | Note |
|---|---|---|---|---|
| lomas-athletic | 12 | 0 | 0 added (12 already staged) | es Wikipedia list (T. Bridge ... L. Nobili); short of 14 |
| flores-athletic | 19 | 0 | 0 | already above 14 (R-27) |
| quilmes-club | 11 | 0 | 0 | The Standard 30 Apr 1893 XI only; at the minimum |
| buenos-aires-english-high-school | 1 | 0 | 1 (`juan-mckechnie-1865`) | Alumni en Wikipedia: goalkeeper 1891-94; below 11 |
| buenos-aires-and-rosario-railway | 0 | 0 | 0 | no player named anywhere; entry holds ground only |

## Grounds
- `buenos-aires-railway-belgrano-ground` (NEW, unverified): Fulbopedia 1893 page, "Campo de juego principal en Belgrano R"; en Wikipedia B&AR page: rented land at Virrey del Pino and Superi (home games apart from Campana), taken over by Belgrano Athletic in 1896, no start year. Fulbopedia is a user wiki, so no verified 1893 print.
- English High School: existing `english-high-school-ground` (RSSSF prints Lomas 11-0 EHS, 29 Jun 1893, at the school's ground).
- Lomas: existing `lomas-athletic-field` (Fulbopedia: Av. Meeks between Italia and Loria, home matches 1893). en Wikipedia says "a field two blocks from the railway station" 1892-1897; the two descriptions are not reconciled (no new row made).
- Quilmes Club: existing `quilmes-old-ground` (Fulbopedia matches 7 May and 18 Jun 1893). CIHF bulletin 41 (The Standard / El Campo y el Sport 7 Oct 1893): a new field by the railway station from Oct 1893, not named, not staged.
- Flores: `flores-old-ground` already on the squad.
The squads.json entries for Lomas/Quilmes carry only `ground` (players empty) and merge into the staged entries on fold.

## Sources read
RSSSF arg1893 (no line-ups; match at EHS ground), en and es Wikipedia 1893 season pages (no names/venues), en/es/it Lomas Athletic pages
(es 12 names already staged; en founders Dodds, Gibson, Cowes; field 1892-97), en/es Alumni (McKechnie; no ground), en/es B&AR club pages (no players;
president G. Hunt 1891; F. L. Wooley), josecarluccio historiayfutbol 1893 (results only), Fulbopedia 1893 (grounds), CIHF bulletin 41 (PDF read locally; 1893 notes), la-pelota-no-dobla, launion.com.ar, eldiariosur.com (none name players).
Dead: cihf.com.ar boletin64.pdf (404).

## Gaps and leads (not staged: not players as printed)
- Officials of the 1893 AAFL (River Plate Sport and Pastime, 1 Mar 1893, via CIHF bulletin 41 note 26): F. F. Web (treasurer) and F. Singleton (vocal) of B&AR; R. W. Rudd (vocal) and A. Watson Hutton (president) of EHS; C. W. Reynolds and P. L. Bridger of Lomas (initials for the staged Reynolds and Bridger, no tie proven); B. Guy and B. B. Syer for Flores (staged); A. Lamont and E. Morgan of Quilmes. They are club delegates, not printed as players, so none was added to a squad.
- Quilmes line-ups of 7 May and 20 Aug 1893 (The Standard) are quoted as "(...)" in the bulletin: the full text would add men.
- 1891 B&AR line-ups are staged (R-20) but are not an 1893 tie.
- Needs a paid or archive source (The Standard / Buenos Aires Herald April-August 1893) to reach 14 men for EHS and Railway; previous lanes (R-20, R-24, R-27) found none either.

## Fold (R-802, 2026-12-05)
- `incoming/R-802/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1893/squads.json`: 1 new, 0 identical, 2 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1893/squads.json: `lomas-athletic` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1893/squads.json: `quilmes-club` differs from the top-level record (top-level kept, sources/notes merged)
