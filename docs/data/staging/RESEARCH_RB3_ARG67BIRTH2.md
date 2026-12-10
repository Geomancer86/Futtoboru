# RB3-ARG67BIRTH2: births for RB3-ARG67SQR men, records 201-960 (proposals only)

Input: RB3-ARG67SQR people.json (1,793 records, all 1865 placeholders), ordered by printed starts (most first, file order on ties).
RB3-ARG67BIRTH took ranks 1-200 (81 births). This lane: ranks 201-960 (760 records, starts 31 down to 8), skipping every
person id already in births_RB3-ARG67BIRTH.json (none fell in this range).

Result: 120 records sourced (101 distinct men), `differs` 0 (one page per man; no second page disagreed), status `sourced`.

## Method
Plain GETs only (search API for the hit list, then `action=raw` wikitext), about 2.6 s between requests, no retries of dead URLs,
no Wikidata. es.wikipedia first, en.wikipedia when es gave no accepted page. A record is kept only if (1) the page is a footballer
article naming the surname, (2) a full birth date (day, month, year) is printed in the infobox or lead, (3) a career line, table row,
infobox years pair, section heading with years, or a text sentence names the record's club with years that include the record's
season. A first automatic pass proposed 155; I read every quote and dropped 35 (captions, photo labels, honours that do not name
the man, club-name collisions such as "Almagro" inside "San Lorenzo de Almagro", Huracan de Corrientes vs Huracan, ties with no year).
The same man can appear in two records (one per season/club); each record carries its own tie.
Caveat: `quilmes-cricket-club` is matched to Quilmes Atletico Club lines; `san-lorenzo-mar-del-plata-1965` to San Lorenzo de Mar del Plata.
Weaker accepted ties (text sentence, not a table row): Rendo, Onega, Solorzano, Rezza, Sanfilippo, Larrosa (caption sentence), Maschio 1968 (retirement club).

## Sources by kind
- es.wikipedia player articles: 107 records.
- en.wikipedia player articles: 13 records.
- club history pages, RSSSF: 0 (not reached).

## Not done
Records 961-1793 (7 starts or fewer) unchecked, and every checked record where no es/en page tied the man to club and season
(about 640 of 760, mostly men with no article).

## Fold (RB3-ARG67BIRTH2, 2026-12-09)
- `incoming/RB3-ARG67BIRTH2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/births_RB3-ARG67BIRTH2.json`: 120 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): births stay a proposal (proposed/births_RB3-ARG67BIRTH2.json); not applied to people.
