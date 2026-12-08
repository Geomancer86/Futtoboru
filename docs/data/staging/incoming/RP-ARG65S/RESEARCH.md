# RP-ARG65S: Argentina Primera A 1965 squads (men printed in the 1965 match line-ups)

Producer D82 Q-6 (toward 60% real men). Date 2026-12-08.

## Source and method
One source carried the whole league: the AFA chronicle "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1965"
(historical-lineups.com PDF, https://www.historical-lineups.com/wp-content/uploads/2019/11/1965.pdf, fetched once; the tool saved the PDF
and its text was read with pdftotext). It prints, for every match of the 1965 Primera A (18 clubs, 34 matchdays), both starting XIs with
substitutes in the form "Name (67m. Name)", and an "A.S.:" name after each XI (the page does not expand "A.S."; read as printed,
it is a further man of that club, every one a name given for that club's side). Names are as printed (first name(s) + surname).
Parsing by column from the PDF text; per club 31-34 of 34 line-ups were recovered (the rest were lost to the two-column page layout),
so each squad is a partial list of the men who played, not a full squad.

Rules kept: no Wikidata, no curl. No birth date is printed on that source, and it links no player articles, so **every man has no birth date**
and is staged as a placeholder (id `first-last-1865-a65`, `born` 1865-01-01 per the staging precedent, confidence placeholder).
**No man is linked to an existing person id** (no name matching): the RP-09b/09c/R-177 stars already in the 1965 squads
reappear here under new ids; the PM decides any merge from a page that prints the identity.
Where one man was printed in different forms in the same club's line-ups (e.g. "Hugo Gatti" / "Hugo Orlando Gatti" in the A.S. field,
"Degl' Innocenti" / "Degl'Innocenti"), the forms with the same first and last word are one entry (most frequent form kept, others listed in `other_printed_forms`);
surname-only repeats of a full name in the same club were folded; single-name entries with no full-name match are NOT staged (listed below).
Not fixed: surname splitting of compound surnames is by particle (de/del/da/di/la/los), e.g. "Ramos Delgado" becomes first "Jose Ramos", last "Delgado".
Dropped as parse glue (two men fused by a line break): "Angel Silva Bernardo Acosta" (Lanus), "Jaime Marti Juan J. Rodriguez" (Racing), "Di Meglio" fragment (Huracan; Francisco Angel Di Meglio stays via his full form).

## Per club
| Club | Men staged | With birth date | Line-ups read | Single-name entries not staged |
|---|---|---|---|---|
| argentinos-juniors | 23 | 0 | 33/34 | - |
| san-lorenzo-de-almagro | 27 | 0 | 32/34 | - |
| boca-juniors | 25 | 0 | 33/34 | Orlando, Oscar |
| velez-sarsfield | 23 | 0 | 31/34 | - |
| estudiantes-la-plata | 22 | 0 | 33/34 | - |
| rosario-central | 23 | 0 | 33/34 | - |
| ferro-carril-oeste | 23 | 0 | 32/34 | - |
| river-plate-buenos-aires | 19 | 0 | 32/34 | Delem |
| club-atletico-huracan | 25 | 0 | 33/34 | - |
| club-atletico-atlanta | 24 | 0 | 32/34 | Antonio |
| club-atletico-lanus | 24 | 0 | 32/34 | Oscar |
| gimnasia-y-esgrima-la-plata | 26 | 0 | 33/34 | - |
| banfield-athletic-club | 22 | 0 | 33/34 | - |
| platense | 22 | 0 | 33/34 | - |
| club-atletico-independiente | 29 | 0 | 34/34 | - |
| racing-club-avellaneda | 29 | 0 | 32/34 | - |
| chacarita-juniors | 23 | 0 | 33/34 | - |
| newells-old-boys | 27 | 0 | 32/34 | Zucca |

Total: 436 men in 18 clubs, 0 with a birth date.

## Searched (per club)
All 18 clubs: the AFA chronicle PDF above (only source that loaded). Also tried:
- es.wikipedia "Temporada 1965 del Club Atletico Boca Juniors": 404 (dead, not retried); no es.wikipedia 1965 season page was found for any other club by search (searched Racing, Independiente, San Lorenzo; none listed).
- es.wikipedia "Campeonato de Primera Division 1965 (Argentina)": loaded, prints only a top-scorers table (Carone, E. Zarate, Alfredo Rojas, Mas, Flores, Lallana, Angel Clemente Rojas); no squads. Not used (names already in the line-ups; no birth dates).
- Search (WebSearch) only for Boca 1965 plantel: results were the AFA PDF, en/es Wikipedia league pages, El Grafico articles (not fetched; El Grafico answered 403 in earlier batches).
Not searched: club history sites, bdfa, en.wikipedia player articles for birth dates (no squad list links to them, so no identity page exists for these men).
Birth dates therefore need a follow-up that starts from linked player articles (RP-DATES style), never from these names.
