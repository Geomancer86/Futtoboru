# RB3-ARG69BIRTH2: births for RB3-ARG69SQR men, 1969, part 2 (proposals only)

Input: the 835 RB3-ARG69SQR 1969 records (ids ending `-1969`; staging people.json 763 + -HOLD file 72), ordered by printed starts (most first), ties by id.
The BIRTH lane's own order could not be rebuilt (its 60 sourced men reach rank 425 in this order), so ranks here are this lane's order. The 60 ids already in births_RB3-ARG69BIRTH.json are skipped by id only.

Searched: es.wikipedia ranks 345-800 (443 men, all done); en.wikipedia ranks 1-182 (146 men; the rest of the 1-344 pass was NOT reached: stopped at 90 minutes).
Result: 62 records, 62 distinct men (29 from es pages, 33 from en pages), status `sourced`, one page each, none already in BIRTH.

## Method
One GET per man, 1 request per 4 s or slower; on a 429, wait 60 s and retry. API search for "<full name> futbolista" (es) or "<full name> footballer" (en), wikitext of the top 3 hits in one request. No Wikidata, no name matching of ids.
Candidate: article title carries the surname, a full birth date (day, month, year) in the lead or infobox, and a line with the record's club and years covering 1969 (infobox years/clubs pair or prose). Every quote read by hand.
Dropped by hand (examples): different man on the page (Tebez/Sarnari, Salinas/Yostin, H. E. Ortega), lead date differs from infobox (J. J. Benitez 3 vs 5 June), no 1969 in the club line (Cocco, Dominichi, Sainz, Sosa, Cibeyra x2, D'Alessandro, Scotta, Solari), club ties only through a youth-club row (Onega, Piazza), club line truncated and not re-fetched (Squeo, Buglione, Chaldu).
Weaker accepted ties (debut or "began in 1969" sentence, not a table row): Correa, Garello, Moreno, Landucci, Fogel, Zavagno, Carlovich, Biasutto, Gramajo, Poy ("about to leave the club in 1969"), Mas (photo caption "in 1969 on River Plate"), Larrosa ("for the 1969 season").
Name word-order differences, same club and season: Merlo (page "Reinaldo Carlos", record Carlos Reinaldo), Mori (page "Miguel Mori", record Miguel Angel).

## Sources by kind
- es.wikipedia player articles: 29 records. en.wikipedia player articles: 33 records. Non-Wikipedia pages: 0.

## Mojibake
Zero names with U+FFFD in staging people.json and in the -HOLD people.json (checked by code point; the "?" seen in a Windows console is display only). Nothing to repair.

## Not done
en pass ranks 183-344 (about 150 men); men with no article or no 1969 line; the three truncated-line men above.

## Fold (RB3-ARG69BIRTH2, 2026-12-09)
- `incoming/RB3-ARG69BIRTH2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/births_RB3-ARG69BIRTH2.json`: 62 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): births stay a proposal (proposed/births_RB3-ARG69BIRTH2.json); not applied to people.
