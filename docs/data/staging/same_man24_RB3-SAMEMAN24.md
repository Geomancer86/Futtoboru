# RB3-SAMEMAN24 (D108): the 24 cross-season "would link" pairs of dedupe_same_man.py

Source: `python tools/data/dedupe_same_man.py --dry-run` on develop b3180f384 (rule 2 lists 24; the four examples in the brief, Basile, Mircoli, Cardenas, Bautista, are near-misses "other record has a club", not in the 24).
Each pair: a 1965 Argentina squad man (or his stub) and a `...-1967` AFA-print record at the SAME club, no id of the pair in the other's 1967 squad.

Verdicts: same 23, different 0, unsure 1.
Proposed rows (promote_same_man input format, `{version, rule, links:[...]}`): `docs/data/staging/same_man_links_RB3-SAMEMAN24.json`, 23 rows,
`basis two-reads`: read 1 = the man's article (full name, full birth, club span covering 1967; Ferropedia for Collado), read 2 = the AFA 1967 line-up print of
the full name at the club. Birth in the 1967 record (RB3-ARG67-BIRTHS) equals the kept record's sourced birth in every row. Schema-checked with validate_staging.

Already-linked men (join, do not add a row): the file holds the extended rows with the same id, so a code lane REPLACES the existing row
- eduardo-flores-1944: existing row [eduardo-flores-1944, eduardo-flores-estudiantes-la-plata-1966]; add eduardo-raul-flores-estudiantes-la-plata-1967 (article: Eduardo Raul Flores, Estudiantes 1962-72, b. 1944-04-23).
- marcos-conigliaro-1942: existing row with ...-estudiantes-la-plata-1966; add marcos-norberto-conigliaro-estudiantes-la-plata-1967 (article: Estudiantes 1965-70, b. 1942-12-09).

## Low-confidence "same" (kept, flagged in the row)
- nestor-ruben-togneri-1942 / nestor-togneri-platense-1967: article span is prose only (Platense 1957-1967); the article also lists the M-1967 title under Estudiantes, yet AFA 1967 prints him with 34 starts at Platense.
- jorge-jose-castiglia-1946 / ...-san-lorenzo-de-almagro-1967: short article, debut San Lorenzo 1964, no end year.

## Special row
- raul-savoy: the dry run pairs the 1865 stub (Intercontinental Cup 1964 XI) with the 1967 record; the 1965 squad man is raul-savoy-1940 (placeholder birth). The row keeps raul-savoy-1940 and joins both the stub and the 1967 id (article: b. 1940-11-11, Independiente 1963-68). Set the kept birth on promotion.

## Unsure (1, not in the file)
- mario-pardo-1943 / mario-pardo-gimnasia-y-esgrima-la-plata-1967: no article found (es/en searches empty). A's birth 1943-06-01 is from national-football-teams.com only; the 1967 record's birth comes from the 1965 AFA PDF (not independent, no 1967 read of a span). Needs a Gimnasia history page or BDFA.

## Different: none (no name twins at another club among the 24).
