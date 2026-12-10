# RB3-ARG71SQ2: Primera 1971 and 1972 squads of the seven interior Nacional clubs left out of RB3-ARG71SQR (Argentina)

Same method as RB3-ARG71SQR (origin/research): every man printed in a line-up, per season and club, is a NEW sourced record, id `<name>-<club id>-<year>`, birth placeholder 1865-01-01
(confidence `placeholder`), country = the club's country, source the AFA "Futbol Argentino: Cronicas y Estadisticas, 1a Division" PDF with `#page=N` (historical-lineups.com 1971.pdf / 1972.pdf,
text read with PyMuPDF; PDF page = printed page). No name matching across clubs, seasons or records, no Wikidata, no births. Men taken: starters, substitutes who came on, the SUP. bench
(one 1971 line-up prints "A.S." for it). Coaches, referees and goals are not staged.

## Club ids (no new club needed, `proposed/new_clubs.json` not written)
All seven ids already exist in `docs/data/staging/clubs.json` on develop (ARG67-NAC-DATA / ER66-06c records); they were only missing in RB3-ARG69R, which used `-ar-unresolved` ids.
| Season | Printed heading | Club id | Resolution |
|---|---|---|---|
| 1971 | Huracan (Comodoro Rivadavia) | `huracan-comodoro-rivadavia` | staged club (Nacional 1971 record); RB3-ARG67F proposes the same id |
| 1971 | Huracan (Ingeniero White) | `club-huracan-ingeniero-white` | staged club; RES-ARG-CLUBRES confirms `huracan-bahia-blanca-ar-unresolved` = this id |
| 1971 | Juventud Antoniana (Salta) | `juventud-antoniana-salta` | staged club; RB3-ARG67F same id |
| 1971 | Guarani A. Franco (Posadas) | `guarani-antonio-franco-posadas` | staged club; RB3-ARG67F same id (Misiones) |
| 1971 | Don Orione (Barranqueras, Chaco) | `don-orione-barranqueras` | staged club (Nacional 1971 record, city Barranqueras). Note: three ids exist for this club: `don-orione-barranqueras` (develop staging), `don-orione-resistencia` (RB3-ARG81CL, notes say Barranqueras) and `don-orione-chaco` (RB3-ARG67F proposal); the PM should pick one at fold |
| 1972 | Bartolome Mitre (Posadas) | `bartolome-mitre-posadas` | staged club; RES-ARG-CLUBRES confirms; RB3-ARG67F same id |
| 1972 | Independiente (Trelew) | `independiente-trelew` | staged club; RB3-ARG67F same id |

## Counts
- 1971: 5 clubs, 129 men from 69 of 70 printed line-ups (per club: Huracan CR 14 line-ups/25 men, Juventud Antoniana 14/21, Don Orione 14/26, Guarani A. Franco 14/23, Huracan IW 13/34).
- 1972: 2 clubs, 46 men (Bartolome Mitre 13 line-ups/24 men, Independiente Trelew 13/22).
- 175 new person records, 0 reused ids (all new ids checked against develop gamedata, develop staging and origin/research staging: none taken). 64 within-club merges (list below): 27 shortened/initial, 37 accent/case/spacing folds.

## Merge rule
Only inside one club and one season: accents, case, spacing ("Carlos AlbertoTorres" is printed so in the PDF text layer), first-name prefix or initial of ONE longer form of the same surname that never
appears in the same line-up (also a bare surname -> a form with a single initial). Several longer forms = not merged (Gonzalez at Don Orione stays four men). The longest form is kept; merged forms are in the person note.

## Gaps
- 1971 Huracan (Ingeniero White) vs Boca Juniors, p.129: walkover (Huracan did not appear), no line-up printed (13 of 14 line-ups).
- Printed spelling variants that are not a prefix/initial of each other stay separate records: "De Urribarri"/"De Uribarri", "Norberto Diaz Gago"/"Norberto Dias Gago" (Huracan CR 1971); surname/forename split of particles and compound surnames is a guess, the id is the same either way.
- No positions, coaches, goal minutes, no mid-season `moves`; the Regional qualifiers' line-ups are not in the PDFs.

## Merge log
- 1971 huracan-comodoro-rivadavia: Eduardo Ripari -> Eduardo Oscar Ripari (shortened/initial)
- 1971 huracan-comodoro-rivadavia: Jacobo PICHINTINIZ -> Jacobo Eduardo PICHINTINIZ (shortened/initial)
- 1971 huracan-comodoro-rivadavia: Marcelino BRITAPAJA -> Marcelino Eduardo BRITAPAJA (shortened/initial)
- 1971 huracan-comodoro-rivadavia: Arcelio Hernández -> Arcelio HERNANDEZ (case/accent/spacing)
- 1971 huracan-comodoro-rivadavia: Ismael José Varela -> Ismael José VARELA (case/accent/spacing)
- 1971 huracan-comodoro-rivadavia: Eduardo Oscar RIPARI -> Eduardo Oscar Ripari (case/accent/spacing)
- 1971 huracan-comodoro-rivadavia: Juan Carlos Saavedra -> Juan Carlos SAAVEDRA (case/accent/spacing)
- 1971 huracan-comodoro-rivadavia: Oscar Mario Hernández -> Oscar Mario HERNANDEZ (case/accent/spacing)
- 1971 juventud-antoniana-salta: Juan LAGUNA -> Juan de Dios LAGUNA (shortened/initial)
- 1971 juventud-antoniana-salta: José LUÑIZ -> José Artemio LUÑIZ (shortened/initial)
- 1971 juventud-antoniana-salta: Raúl MENENDEZ -> Raúl Alberto MENENDEZ (shortened/initial)
- 1971 juventud-antoniana-salta: Marcelo JIMENEZ -> Marcelo A. JIMENEZ (shortened/initial)
- 1971 juventud-antoniana-salta: Abelardo Iñiguez -> Abelardo IÑIGUEZ (case/accent/spacing)
- 1971 juventud-antoniana-salta: Oscar José Ochoaizpur -> Oscar José OCHOAIZPUR (case/accent/spacing)
- 1971 juventud-antoniana-salta: Norberto Crespo -> Norberto CRESPO (case/accent/spacing)
- 1971 juventud-antoniana-salta: Antonio CARUSO -> Antonio Caruso (case/accent/spacing)
- 1971 juventud-antoniana-salta: Carlos AlbertoTorres -> Carlos Alberto Torres (case/accent/spacing)
- 1971 don-orione-barranqueras: Jorge MOLINA -> Jorge Francisco MOLINA (shortened/initial)
- 1971 don-orione-barranqueras: Carlos SANDOVAL -> Carlos Alberto SANDOVAL (shortened/initial)
- 1971 don-orione-barranqueras: Miguel VARGAS -> Miguel Angel VARGAS (shortened/initial)
- 1971 don-orione-barranqueras: Pedro Alvarez -> Pedro T. Alvarez (shortened/initial)
- 1971 don-orione-barranqueras: Eugenio ALEGRE -> Eugenio Vidal ALEGRE (shortened/initial)
- 1971 don-orione-barranqueras: Guillermo GONZALEZ -> Guillermo Amadeo GONZALEZ (shortened/initial)
- 1971 don-orione-barranqueras: Ricardo ROMERO -> Ricardo Roberto ROMERO (shortened/initial)
- 1971 don-orione-barranqueras: Marcelo Bressán -> Marcelo BRESSAN (case/accent/spacing)
- 1971 don-orione-barranqueras: Estanislao GONZALEZ -> Estanislao González (case/accent/spacing)
- 1971 don-orione-barranqueras: Pedro T. ALVAREZ -> Pedro T. Alvarez (case/accent/spacing)
- 1971 don-orione-barranqueras: Eugenio Alegre -> Eugenio ALEGRE (case/accent/spacing)
- 1971 guarani-antonio-franco-posadas: Corazón LEZCANO -> Corazón Bienvenido LEZCANO (shortened/initial)
- 1971 guarani-antonio-franco-posadas: Pedro BENITEZ -> Pedro O. Benítez (shortened/initial)
- 1971 guarani-antonio-franco-posadas: Héctor Cozzani -> Héctor Horacio Cozzani (shortened/initial)
- 1971 guarani-antonio-franco-posadas: Santiago Duarte -> Santiago DUARTE (case/accent/spacing)
- 1971 guarani-antonio-franco-posadas: Pablo Olivera -> Pablo OLIVERA (case/accent/spacing)
- 1971 guarani-antonio-franco-posadas: Héctor Horacio COZZANI -> Héctor Horacio Cozzani (case/accent/spacing)
- 1971 club-huracan-ingeniero-white: Osvaldo SANTOS -> Osvaldo Norberto SANTOS (shortened/initial)
- 1971 club-huracan-ingeniero-white: Rubén BECCHIO -> Rubén Santiago BECCHIO (shortened/initial)
- 1971 club-huracan-ingeniero-white: Ricardo FERLICH -> Ricardo Ovidio FERLICH (shortened/initial)
- 1971 club-huracan-ingeniero-white: Jorge RODRIGUEZ -> Jorge Luis Rodríguez (shortened/initial)
- 1971 club-huracan-ingeniero-white: Miconi -> N. Miconi (shortened/initial)
- 1971 club-huracan-ingeniero-white: Enrique MAGAGNA -> Enrique Antonio MAGAGNA (shortened/initial)
- 1971 club-huracan-ingeniero-white: Osvaldo Norberto Santos -> Osvaldo Norberto SANTOS (case/accent/spacing)
- 1971 club-huracan-ingeniero-white: Néstor Aníbal Barú -> Néstor Aníbal BARU (case/accent/spacing)
- 1971 club-huracan-ingeniero-white: Jorge Orlando SANTOS -> Jorge Orlando Santos (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Agustín VILLAR DUARTE -> Agustín Guillermo VILLAR DUARTE (shortened/initial)
- 1972 bartolome-mitre-posadas: Luis Omar Chichizola -> Luis Omar CHICHIZOLA (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Hortencio Leiva -> Hortencio LEIVA (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Juan Leopoldo Benítez -> Juan Leopoldo BENITEZ (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Fabián Ricardo Benítez -> Fabián Ricardo BENITEZ (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Jorge Rolando BAUGER -> Jorge Rolando Bauger (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Abel Ricardo RECALDE -> Abel Ricardo Recalde (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Juan Carlos RAMIREZ CANDIA -> Juan Carlos Ramírez Candia (case/accent/spacing)
- 1972 bartolome-mitre-posadas: Rolando González -> Rolando GONZALEZ (case/accent/spacing)
- 1972 independiente-trelew: Ricardo SALOMON -> Ricardo Lorenzo SALOMON (shortened/initial)
- 1972 independiente-trelew: Emilio FERNANDEZ -> Emilio Celestino FERNANDEZ (shortened/initial)
- 1972 independiente-trelew: Roberto FIGUEROA -> Roberto Oscar FIGUEROA (shortened/initial)
- 1972 independiente-trelew: Francisco Fiandino -> Francisco FIANDINO (case/accent/spacing)
- 1972 independiente-trelew: Andrés Ricardo Paz -> Andrés Ricardo PAZ (case/accent/spacing)
- 1972 independiente-trelew: Leoncio Soto -> Leoncio SOTO (case/accent/spacing)
- 1972 independiente-trelew: Roberto Oscar Figueroa -> Roberto Oscar FIGUEROA (case/accent/spacing)
- 1972 independiente-trelew: Juan Ovidio Noce -> Juan Ovidio NOCE (case/accent/spacing)
- 1972 independiente-trelew: Carlos Alberto OCA -> Carlos Alberto Oca (case/accent/spacing)
- 1972 independiente-trelew: Raúl TAMARGO -> Raúl Tamargo (case/accent/spacing)
- 1972 independiente-trelew: Raúl Orlando LUQUE -> Raúl Orlando Luque (case/accent/spacing)
- 1972 independiente-trelew: Rubén Lorenzi -> Rubén LORENZI (case/accent/spacing)

## Fold (RB3-ARG71SQ2, 2026-12-09)
- `incoming/RB3-ARG71SQ2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 175 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1971/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1972/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
