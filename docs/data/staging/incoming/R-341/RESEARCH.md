# R-341: full 2025-26 first-team squads, big five + Portugal/Netherlands (work in progress)

Model: Sonnet 5.5. Sources through the fetch tool only (a small model summarised each page, so names are unverified):
the clubs' own "2025-26 <club> season" pages on en.wikipedia.org (the first-team squad table, dated on the page; men who
left before the table date may be missing) and the Wikidata SPARQL endpoint (exact English label, footballer, full club
statements `p:P54/ps:P54`, citizenship P27, batches under 2000 characters).

Rules used: a man is reused by name when exactly one staged/core man of the name sits in that club's squad rows since 2015
(or the one same-name man of the right era moved there); a new man gets a Wikidata birth only when his club list holds the
club (and the label matches one footballer there), else a `<name>-<club>-1865` placeholder with the nation of the club.
Country = single P27, or with several the nation of the club. Clubs under early names reused (`ardwick`, `newton-heath`,
`royal-arsenal`). Squad entries list only men not already in the club-season row.

Counts and clubs done are at the end of this file (updated at each push).
