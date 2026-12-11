# RB3-ARG-PLAZAS: how each liga chose its Torneo Regional plaza, 1967-72

Builds on TREG2/REG67. Pages read with the fetch/search tool (small-model summaries, not raw pages): confidence is capped at `medium`. No AFA regulation (Resolucion, Reglamento del Nacional) was found online.
File: `regional_plazas_1967-72_RB3-ARG-PLAZAS.csv`, 20 rows: 0 sourced, 14 medium, 6 unsure (3 of those are open 1967 cases). Rule counts: 0 sourced / 10 medium rules / 4 patterns-not-rules.

## Found: Liga Mendocina (best-documented; RSSSF "Clubs in National and International Competitions", bracket notes)
- 1967: San Martin = "[winner of Liga Mendocina 1966]". Solves a TREG2 oddity: the 1967 plaza went to the PREVIOUS year's champion (Independiente Rivadavia won the 1967 title in a playoff v San Martin).
- 1968-72: a match between the previous year's Liga champion and the winner of that year's "Torneo de los 4" (1971 had two: 1st and 2nd; the 1971 one also a "Torneo de los 6"). 1968 Independiente Rivadavia, 1969 San Martin (beat 1968 champion Godoy Cruz on pens), 1970 Gimnasia (beat San Martin 0-0, 1-0, to the Nacional), 1971 San Martin, 1972 San Martin (to the Nacional).
- 1971 and 1972 Gimnasia: places earned in the Nacional (best interior team of 1970; over 65% of points in 1971), not through the Liga. TREG2 listed the 1971 one as a "direct place for Liga Mendocina": read as a performance place.

## Found: Liga Cordobesa (es Wikipedia Belgrano)
- 1968: the Liga ran its own "Torneo Clasificacion de la LCF"; Belgrano won it unbeaten, then won the Regional. It is separate from the Oficial (Sportivo Belgrano won "Seleccion y Oficial 1968").
- 1970-71: direct places "a los equipos campeones de la provincia de Cordoba" (es Wikipedia Regional 1971; RSSSF 1970 header "classified due to their respective regional leagues performance"). From 1972 "una plaza directa al campeon de la LCF".

## Partly known: fixed places 1970-71 (Kimberley/MdP, San Martin/Tucuman, Talleres/Belgrano)
RSSSF and es Wikipedia say the places go to the liga by its "performance" / its champion, never how the club was picked. That each was the previous champion is pattern, not rule.

## Unknown (searches returned nothing usable)
- 1967 for Salta (Central Norte v champion Juventud Antoniana), Tucuman (Guzman v champion San Martin), San Juan (Alianza v champion San Martin), Cordoba's two entrants (Racing 1967 champion, Instituto 1966 champion: previous-year pattern as in Mendoza, not a rule).
- Every other liga: Santiago del Estero, Jujuy, Catamarca, La Rioja, San Luis, Corrientes, Chaco, Misiones, Formosa, Santa Fe, Rosario, Entre Rios, Chubut, Rio Negro, Neuquen, La Pampa, Del Sur, Buenos Aires interior. Not reached: Los Andes, La Gaceta, La Voz del Interior, El Litoral archives; AFA "Cronicas y Estadisticas"; ascensodelinterior.com.ar league pages.
- Whether the 1967 Mendoza rule (previous-year champion) was national: the 8 of 21 same-year champions in 1967 are consistent with it but that is pattern, not rule.

## Candidate LEAGUE_PLACE edges (league, place, season read)
Only where the rule is sourced as a data rule, medium until a second read:
- liga-mendocina-de-futbol: playoff "previous champion v Torneo de los 4 winner" -> Regional place, read in seasons 1968, 1969, 1971; -> Nacional place, 1970, 1972.
- liga-mendocina-de-futbol 1967: previous-year champion.
- liga-cordobesa-de-futbol: 1968 qualifying tournament (Torneo Clasificacion); 1970-71 champion place; 1972 direct place for the champion.
Not edges yet: Marplatense, Tucumana (champion implied, not stated), everything in "Unknown".

## Next
Second read of Cordoba 1967/1969 (Torneo Clasificacion years) from La Voz del Interior; Tucuman and Salta 1967 from La Gaceta / El Tribuno; the Mendoza "Torneo de los 4" rules from Los Andes (a primary read to lift Mendoza to sourced).
