# RB3-ARG-TUC: Liga/Federacion Tucumana 1965-72

File: `tucuman_liga_1965-72_RB3-ARG-TUC.csv` (rows per year; champions, cup winners, Regional/Nacional route). Sources read raw: es + en Wikipedia Liga Tucumana, RSSSF `argint67`..`73`, La Gaceta (Todo es historia on Sportivo Guzman; Dec 1966 playoff piece).

## What is sourced
- **Champions (Anual):** 1965 Sportivo Guzman, 1966 none ("Desierto", lack of dates), 1967 San Martin, 1968 Sportivo Guzman, 1969-71 San Martin, 1972 Atletico Tucuman. es + en agree: `sourced`. La Gaceta confirms 1965 (first title, 1-0 over Atletico, ending Atletico's 8 straight) and 1968 (coach Manuel Castillo).
- **Cups of the Federacion** (es palmares): Copa de Honor San Martin 1965; Argentinos del Norte 1966; Competencia Central Norte 1970 and 1972; Clausura Central Norte 1967; Clasificacion Atletico 1967, Central Norte 1970, Argentinos del Norte 1969, San Martin 1971-72; Seleccion Atletico 1968; Absoluto San Martin 1969-71, Atletico 1972. The Competencia was explicitly the route for national-tournament places.
- **Route:** 1967 Regional (Group A): Sportivo Guzman beat Central Norte (SALTA) 0-2, 4-0 aet, then lost to Central Cordoba SdE 1-1, 0-0 aet and pens: to the Promocional. 1968: San Martin (1967 champion) won Regional Group A (Sarmiento Catamarca, then Central Cordoba 0-0, 3-0): Nacional 1968. 1969: San Martin v Juventud Antoniana 1-2, 1-0, pens 3-2: Nacional 1969. 1970, 71, 72: San Martin on a direct plaza "due to regional league performance" (1969, 70, 71 champion). 1973: Atletico Tucuman direct (1972 champion); San Martin played the 1973 Regional and got in on appeal.
- **Format:** no source prints a league table, round count or club list for any year; runners-up are printed nowhere.

## Identities settled
- **Sportivo Guzman** = `sportivo-guzman-1965`, a Tucuman first-division club of the Federacion in 1965-68 (2 titles); no relegation date found. It is "missing from the 1965 world" only because no club list is printed; champion 1965 means it was top flight that year.
- **Sportivo Belgrano** (Cordoba's 1969 playoff side): RSSSF 1969 labels it "Sportivo Belgrano (San Francisco)"; La Voz de San Justo calls it the 1968 Liga Cordobesa champion. It is the San Francisco club (`sportivo-belgrano-san-francisco`), a Liga Cordobesa member, `sourced` (two reads).

## Gaps
- No first-division list: members above are only cup winners and 1966 playoff names (Atletico, San Martin, "Tucuman Central"); Concepcion FC and others not found. All `low` or cup-evidence.
- "Central Norte (Tucuman)" has no staging club id (the staging `club-atletico-central-norte-salta` is the Salta club that played Guzman in 1967). A code lane needs a new id; also unsettled whether La Gaceta's "Tucuman Central" 1966 is the same.
- Entry rule 1967-69: not stated.

## Disagreements with the game's current rows
- The game pack has `federacion-tucumana-primera-1965..67` as "names only" with Atletico and San Martin; Guzman (1965 and 1968 champion) is not in the edition lists: add it for 1965-68.
- The staging REG67B row lists 1966 as San Martin; the es palmares and en page say none: keep "no champion".
- 1967: Guzman, not the champion San Martin, plays the Regional. 1969: San Martin plays though Guzman was 1968 champion: the champion rule fails twice. Hypothesis (`estimate`): the Absoluto winner (San Martin 1969+) or the Clasificacion cup winner took the place; untested.
- La Gaceta calls Guzman's Promocional "1968"; RSSSF dates it Aug 1967. RSSSF kept.

## What a code lane could build
- Edge data: 1967 Guzman -> Regional Group A (Promocional on loss); 1968 and 1969 San Martin -> Regional then Nacional; 1970-72 San Martin direct; 1973 Atletico direct. Champion-in-year-N-1 holds for 1968, 1970-73 only.
- AI clubs: league with members Atletico, San Martin, Guzman, Argentinos del Norte, Central Norte plus placeholder members; table placeholder (D30).
