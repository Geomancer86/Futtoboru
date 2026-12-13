# RB3-ARG-PLAZAS: how each liga chose its Torneo Regional plaza, 1967-72

Builds on TREG2/REG67. Pages read with the fetch/search tool (small-model summaries, not raw pages): confidence is capped at `medium`. No AFA regulation (Resolucion, Reglamento del Nacional) was found online.
File: `regional_plazas_1967-72_RB3-ARG-PLAZAS.csv`, 33 rows after PLAZAS2: 0 sourced, 16 medium, 17 unsure. Rule counts: 0 sourced / 11 medium rules / the rest patterns-not-rules or unknown.

## Found: Liga Mendocina (best-documented; RSSSF "Clubs in National and International Competitions", bracket notes)
- 1967: San Martin = "[winner of Liga Mendocina 1966]". Solves a TREG2 oddity: the 1967 plaza went to the PREVIOUS year's champion (Independiente Rivadavia won the 1967 title in a playoff v San Martin).
- 1968-72: a match between the previous year's Liga champion and the winner of that year's "Torneo de los 4" (1971 had two: 1st and 2nd; the 1971 one also a "Torneo de los 6"). 1968 Independiente Rivadavia, 1969 San Martin (beat 1968 champion Godoy Cruz on pens), 1970 Gimnasia (beat San Martin 0-0, 1-0, to the Nacional), 1971 San Martin, 1972 San Martin (to the Nacional).
- 1971 and 1972 Gimnasia: places earned in the Nacional (best interior team of 1970; over 65% of points in 1971), not through the Liga. TREG2 listed the 1971 one as a "direct place for Liga Mendocina": read as a performance place.

## Found: Liga Cordobesa (es Wikipedia Belgrano)
- 1968: the Liga ran its own "Torneo Clasificacion de la LCF"; Belgrano won it unbeaten, then won the Regional. It is separate from the Oficial (Sportivo Belgrano won "Seleccion y Oficial 1968").
- 1970-71: direct places "a los equipos campeones de la provincia de Cordoba" (es Wikipedia Regional 1971; RSSSF 1970 header "classified due to their respective regional leagues performance"). From 1972 "una plaza directa al campeon de la LCF".

## Partly known: fixed places 1970-71 (Kimberley/MdP, San Martin/Tucuman, Talleres/Belgrano)
RSSSF and es Wikipedia say the places go to the liga by its "performance" / its champion, never how the club was picked. That each was the previous champion is pattern, not rule.

## PLAZAS2 (second read; same fetch-and-summary limits, still no AFA regulation found)
- Mendoza second read: Los Andes (Godoy Cruz piece) says the annual champion Godoy Cruz "tuvo que jugar un Torneo de los Cuatro (lo gano la Lepra) para clasificar", so the champion-v-Torneo-de-los-4 structure agrees with RSSSF. The champion's year differs (Los Andes: 1968 champion; RSSSF: 1967 champion for the 1968 place, 1968 champion Godoy Cruz in the 1969 match). Held at medium until a primary read settles the year.
- Cordoba second read: es Wikipedia Racing says the 1967 Cordoba plaza was won by Racing 1-0 over Instituto "en la final por la plaza"; RSSSF dates that 1-0 on 30.07.1967 as a Regional Group B match, so both clubs were in the Regional. Why Cordoba had two places in 1967 is open. No second read of the 1968 Torneo Clasificacion or of the 1970-72 champion places beyond es Wikipedia/RSSSF.
- 1967 Salta, Tucuman, San Juan: unanswered. Guzman may have come through the Federacion Tucumana (1965 Anual winner, a body apart from the Liga Tucumana of San Martin): possible, unread. Alianza and Central Norte: no text.
- Other ligas: no rule text for any. Patterns only (champion lists v entrants): Jujuy (1968 Gimnasia, 1969 Independiente, 1970 Gimnasia = previous-year champion) and Del Sur (Huracan IW 1968, Olimpo 1969) fit "previous-year champion"; Tucuman fits 1968, breaks 1969; Entre Rios and Corrientes do not fit cleanly. Santa Fe and Rosario sent no entrant in 1968-69. Chubut: Racing (Trelew) "represented the Liga del Valle" in 1969.
- Not reached: Santiago del Estero (no champion list), Chaco, Mar del Plata beyond entrants, Rosario and Santa Fe rule text (ascensodelinterior.com.ar league pages not fetched).

## Unknown (still)
Catamarca, La Rioja, San Luis, Misiones, Formosa, Rio Negro, Neuquen, La Pampa, Buenos Aires interior; AFA "Cronicas y Estadisticas"; La Gaceta, El Tribuno, La Voz del Interior, El Litoral archives; whether Mendoza's 1967 previous-champion rule was national.

## Candidate LEAGUE_PLACE edges (league, place, season read)
Only where the rule is sourced as a data rule, medium until a second read:
- liga-mendocina-de-futbol: playoff "previous champion v Torneo de los 4 winner" -> Regional place, read in seasons 1968, 1969, 1971; -> Nacional place, 1970, 1972.
- liga-mendocina-de-futbol 1967: previous-year champion.
- liga-cordobesa-de-futbol: 1968 qualifying tournament (Torneo Clasificacion); 1970-71 champion place; 1972 direct place for the champion.
Not edges yet: Marplatense, Tucumana, Jujena, Del Sur (previous-year champion is only a pattern), everything unknown. Caveat: the Mendoza champion year disagrees between RSSSF and Los Andes.

## Next
Primary read for Mendoza (Los Andes 1968-69 match reports: which champion played the Torneo de los 4); La Voz del Interior for Cordoba 1967-68; La Gaceta / El Tribuno for Tucuman and Salta 1967; ascensodelinterior.com.ar league pages for Jujuy, Santiago, Chaco, Corrientes, Del Sur.
