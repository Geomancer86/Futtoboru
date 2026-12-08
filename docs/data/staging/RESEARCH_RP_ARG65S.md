# RP-ARG65S: Argentina Primera A 1965, men printed in the match line-ups (research record only)

Producer D82 Q-6. Reworked 2026-12-08 after PM review. Output is ONLY `proposed/squads_1965_RP-ARG65S.json`: no people.json, no squads.json, no person ids (the 1865 placeholder would put 1965 players in at 100 years old, and these men overlap stars already staged).

## Source and method
AFA chronicle "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1965" (PDF, https://www.historical-lineups.com/wp-content/uploads/2019/11/1965.pdf, fetched once, read with pdftotext). Per match: both starting XIs, substitutes as "Name (67m. Name)", then "A.S.: Name" and "DT: Name". No birth date is printed and no player article is linked, so no man has a birth date. Names as printed. 31-34 of 34 line-ups per club were recovered (two-column layout losses), so lists are partial.

## A.S. (moved out of players)
The PDF has no legend for "A.S.". In its text one A.S. man is called "arquero suplente de Ferro" (a match report line: "Expulsado Piazza, arquero suplente de Ferro", while Ferro's line-up prints "A.S. Piazza"); the referee is printed separately as ARBITRO. So it is NOT the referee; meaning otherwise unprinted. Men printed only in the A.S. field (32 names) are held in `as_field_only` per club, outside `players`; a man who is also in a starting XI stays a player (`also_named_in_AS_field` counts it).

## Per club
| Club | Players (XI or marked substitute) | A.S.-only names (held out) | With birth date | Line-ups read | Single-name entries not listed |
|---|---|---|---|---|---|
| argentinos-juniors | 22 | 1 | 0 | 33/34 | - |
| san-lorenzo-de-almagro | 25 | 2 | 0 | 32/34 | - |
| boca-juniors | 24 | 1 | 0 | 33/34 | Orlando, Oscar |
| velez-sarsfield | 21 | 2 | 0 | 31/34 | - |
| estudiantes-la-plata | 21 | 1 | 0 | 33/34 | - |
| rosario-central | 21 | 2 | 0 | 33/34 | - |
| ferro-carril-oeste | 21 | 2 | 0 | 32/34 | - |
| river-plate-buenos-aires | 16 | 3 | 0 | 32/34 | Delem |
| club-atletico-huracan | 24 | 1 | 0 | 33/34 | - |
| club-atletico-atlanta | 21 | 3 | 0 | 32/34 | Antonio |
| club-atletico-lanus | 21 | 3 | 0 | 32/34 | Oscar |
| gimnasia-y-esgrima-la-plata | 24 | 2 | 0 | 33/34 | - |
| banfield-athletic-club | 20 | 2 | 0 | 33/34 | - |
| platense | 22 | 0 | 0 | 33/34 | - |
| club-atletico-independiente | 28 | 1 | 0 | 34/34 | - |
| racing-club-avellaneda | 26 | 3 | 0 | 32/34 | - |
| chacarita-juniors | 21 | 2 | 0 | 33/34 | - |
| newells-old-boys | 26 | 1 | 0 | 32/34 | Zucca |

Total: 404 players, 32 A.S.-only names, 0 birth dates.

## Forms and artefacts
Same first and last word within a club = one entry (most frequent form kept, others in `other_printed_forms`); surname-only repeats folded; single-name entries with no full-name match not listed. Fused names dropped: "Angel Silva Bernardo Acosta" (Lanus), "Jaime Marti Juan J. Rodriguez" (Racing), "Di Meglio" fragment (Huracan). `printed` is the whole printed string; `first`/`last` only for plain two-word names (compound surnames are not split).

## overlaps (37)
`overlaps` lists each man whose printed name equals exactly (accents included) the name of a person already in a 1965 squad of the SAME club (staged seasons/1965 or core season-1965), with that person's id, born, confidence and sources. Not linked: a data card needs identity evidence. Includes generated fillers' names as well as sourced stars (see `existing_confidence`).

## Searched
All 18 clubs: the AFA PDF. Also: es.wikipedia "Temporada 1965 del Club Atletico Boca Juniors" 404 (dead, not retried); es.wikipedia 1965 Primera page (top-scorers table only, not used); WebSearch for Boca, Racing, Independiente, San Lorenzo 1965 plantel found no season page. Not searched: club history sites, bdfa, el Grafico (403 earlier), birth dates (need linked player articles).

## Fold (RP-ARG65S, 2026-12-08)
- `incoming/RP-ARG65S/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/squads_1965_RP-ARG65S.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
