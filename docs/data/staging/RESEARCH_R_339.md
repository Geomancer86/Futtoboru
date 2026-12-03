# R-339: people for the 2025-26 XIs

Model: Sonnet 5.5. The XIs come from the staged era events (notes of R-318/R-319/R-327/R-332/R-333/R-334/R-337, dated 2025-07 to 2026-07): the 2025 Libertadores and Sudamericana finals, MLS Cup 2025, Norwegian Cup, Super Cup 2025, the national cup finals of Spain, Netherlands, Italy, Belgium, France, Germany, Portugal, Turkey, Greece, Ukraine, Russia, Kosovo, Club World Cup 2025 (R16, QFs, final), Intercontinental Cup final, Recopa 2026, Copa do Brasil 2025, Supercopa do Brasil 2026, CAF Champions League and Confederation Cup 2026 finals, AFC Champions League Elite 2026 final, CONCACAF Champions Cup 2026 final, A-League Grand Final, Leagues Cup 2025 final. British Isles events (R-331) and the 2026 World Cup (squads exist) skipped. Other cup finals (Austria, Switzerland, Czech, Poland, Denmark, Serbia, Croatia ...) print no XIs, so nothing to add.

Method: a script (`.scratch`, untracked) cut each XI / substitutes / printed-bench list out of the event notes and matched each printed name, in order: (1) exact name or known-as among the men of that club's squad rows since 2015 (staged and core), (2) token subset among those men (a surname printed alone is matched only to a man of that club), (3) a unique dated man born 1970 or later with the same folded name and a plausible age; two candidates = left unmatched. Luis Suárez (Inter Miami, b. 1987) and Al-Dawsari (Al Hilal, Salem, b. 1991) were set by hand. Everything else got a Wikidata birth (query.wikidata.org through the fetch tool, exact English label, footballer, full club statements `p:P54/ps:P54`, 9 batches; each result was copied by a small model, so it is `unverified`) only when his club list holds the club the event places him at, with country from the single P27 (several citizenships or only "United Kingdom": the nation of the club). Rows with two birth dates for one label (Rob Schoofs, Nasser Mansi) were dropped.

## Counts (`incoming/R-339/`)
- `people.json` 448: 112 with a Wikidata birth, 336 placeholders (`<name>-<club>-1865`, born 1865-01-01, country of the club). 44 of the placeholders are Brazilian-style single names (Matheuzinho, Raniele, Taison, ...) kept as printed with an empty first name, as R-320 did.
- Men reused from staged/core without a new record: about 440 name matches (350 by club squad, 17 by token subset, 51 by unique dated name, 2 by hand).
- `seasons/2025/squads.json` 12 entries (Palmeiras, Flamengo, Lanús, Atlético Mineiro, Inter Miami, Vancouver, Lillestrøm, Sarpsborg 08, Corinthians, Vasco, Fluminense, Seattle), `seasons/2026/squads.json` 6 (Lanús, Flamengo, Machida, Toluca, Tigres, Corinthians), `seasons/2025-26/squads.json` 32 (Super Cup, domestic cup finals, CAF, AFC, A-League clubs), `seasons/2024-25/squads.json` 5 (Chelsea, PSG, Real Madrid, Juventus, Al Hilal: the July 2025 Club World Cup). 693 squad entries in all: only men not already in that club-season row.
- Season rule: split-year clubs 2025-26 by match date, except the July 2025 Club World Cup (2024-25 squads); calendar year for Brazil, Argentina, Mexico, MLS, Japan, Norway; A-League 2025-26.
- Validator: `python tools/data/staging.py validate --incoming R-339` 0 errors; implausible ages in the new entries 0.

## Men left out (printed surname only, nothing in the club's squads to match; never filled by inference)
PAOK: Tsiftsis, Kenny, Michailidis, Kędziora, Meïté, Ozdoyev, Konstantelias, Mythou. OFI: Christogeorgos, Shengelia, Krizmanić, Poungouras, Kostoulas, Athanasiou, Karachalios, Androutsos, Fountas, Nuss, Salcedo. Real Madrid (Club World Cup R16): Huijsen, Alexander-Arnold. Juventus: Kalulu, Rugani, Kelly, Locatelli. Al Hilal: Cancelo, Milinković-Savić, Hamdallah. Lillestrøm: "Felix Va" (the note is cut). Al-Ahli: "Matee". The Juventus XI is only partly printed and Chelsea's CWC quarter-final list is cut off ("the rest not printed").

## Gaps and unsure
- 336 placeholders: most Wikidata rows exist but the club list lacks the club of the event (Wikidata club lists are often incomplete), so no birth was taken. Retry through Wikipedia player pages.
- Some placeholders may be the same man as a staged dated man under another spelling (diacritics, nickname); run `placeholder_born_dupes.py` after the fold.
- The XIs were cut from notes written by earlier lanes; a few pages carry misassigned team headings (said in each event), so a man may sit in the wrong club where the earlier lane was unsure.
- Mononym matches inside a club (Everton, Pedro, Danilo ...) use the club's recent squad rows; a same-name second man at the club is not excluded.

## Next
1. Wikipedia player-page births for the 336 placeholders, batches by club.
2. Surname-only men of the Greek, Club World Cup and Saudi lists through a page that prints the full names.
3. XIs of the 2025-26 cup finals that print none (Austria, Switzerland, Czech, Poland, Denmark ...) from the national federation pages.

## Fold (R-339, 2026-12-03)
- `incoming/R-339/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 448 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2024-25/squads.json`: 2 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/2025-26/squads.json`: 31 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2025/squads.json`: 6 new, 0 identical, 6 differing, 6 squads unioned
- `seasons/2026/squads.json`: 2 new, 0 identical, 4 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2024-25/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2024-25/squads.json: `paris-saint-germain-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2024-25/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `palestra-italia-sao-paulo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `clube-de-regatas-do-flamengo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `club-atletico-lanus` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `atletico-mineiro` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `inter-miami-cf` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025/squads.json: `vancouver-whitecaps-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2025-26/squads.json: `paris-saint-germain-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `club-atletico-lanus` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `clube-de-regatas-do-flamengo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `deportivo-toluca` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `tigres-uanl` differs from the top-level record (top-level kept, sources/notes merged)
