# RB3-ARG69BIRTH: births for RB3-ARG69SQR men, 1969 (proposals only)

Input: the 835 RB3-ARG69SQR 1969 person records (staging people.json + the -HOLD file; ids ending `-1969`), ordered by printed starts (most first).
No person id of this range is in births_RB3-ARG67BIRTH*.json (those are 1967/1968 ids), so none was skipped; nothing skipped on a name.
Reached: the first 344 records by starts (starts 43 down to about 4); the remaining 456 of the top 800 and the last 35 were NOT reached (Wikipedia API 429 throttling cut the pace to about 10 men per minute).

Result: 60 records sourced (60 distinct men, one record each), status `sourced`, `differs` 0 (one page per man).

## Method
Plain GETs, es.wikipedia API (search for "<full name> futbolista", wikitext of the top 3 hits in one request), 2.5-3 s apart, no Wikidata, no name matching of ids.
A candidate needs (1) a footballer article whose title carries the surname, (2) a full birth date (day, month, year) in the lead or infobox, (3) a line that names the
record's club with years that include 1969. A first automatic pass found 80; I read every quote by hand and dropped 20: no 1969 tie (Albrecht, Ovide, Rulli, Madero, Brindisi,
J. H. Fernandez), a different man's lead on the page (Tebez/Sarnari, Colman 1972), wrong date parse (A. M. Gonzalez, Ainsa, Wehbe year only), and others with the club tie not clear. Miranda's date is printed as `{{fecha|25|3|1946}}` and entered as 1946-03-25.
Weaker accepted ties (sentence, not a table row): Bargas (1966 Chacarita then "campeon 1969"), Carnevali, Ginarte, Rojas, Zibecchi (page prints "Luis Carlos Zibecchi", record says Carlos Luis: word order swap, same club and season).
Avallay's quote is the infobox line; his lead also prints 14 de diciembre de 1945.

## Sources by kind
- es.wikipedia player articles: 60 records (60 pages).
- en.wikipedia, club history pages: 0 (not reached).

## Club-id doubts
`quilmes-cricket-club` matched to Quilmes Atletico Club lines (Della Savia); `club-atletico-independiente` = Independiente (Avellaneda).

## Not done
Records not reached (about 490), and every reached record where no es page tied the man to the club and 1969 (about 264 of 344, mostly men with no article).

## Fold (RB3-ARG69BIRTH, 2026-12-09)
- `incoming/RB3-ARG69BIRTH/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/births_RB3-ARG69BIRTH.json`: 60 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): births stay a proposal (proposed/births_RB3-ARG69BIRTH.json); not applied to people.
