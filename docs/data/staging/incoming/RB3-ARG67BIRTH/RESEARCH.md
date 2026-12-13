# RB3-ARG67BIRTH: births for RB3-ARG67SQR men (proposals only)

Input: RB3-ARG67SQR people.json (1,793 records, all born 1865 placeholder), taken in order of printed starts (most first).
Records checked: 200 (the 200 records with most starts; one record per man per club and season).
Births proposed: 81 records (70 distinct pages), status `sourced`. `differs`: 0 (one page per man; no second page disagreed).
Dropped after review: 2 (club tie only in a category line, not a career line).

## Method
es.wikipedia only (no Wikidata, no SPARQL). For each record: es.wikipedia search for "<full name> futbolista", then the page
wikitext of the top hits. Accepted only if (1) the page names the man's surname and is a footballer article, (2) a full
birth date (day, month, year) is printed in the infobox or lead, (3) a career line/table/text names the club of the record with
years that include the record's season (1967 or 1968). Quotes are the printed wikitext lines. The same man may appear in two
records (one per season/club); each record carries its own club tie.
Caveat: the SQR club id `quilmes-cricket-club` is matched to the page's Quilmes (Quilmes Atletico Club) lines; review that id.

## Sources by kind
- es.wikipedia player articles: 81 records (70 pages).
- en.wikipedia, club history pages, RSSSF: 0 (not reached in this pass).

Unchecked: the remaining 1593 records (fewest starts) and every record where no es.wikipedia page tied the man to the club and season.
