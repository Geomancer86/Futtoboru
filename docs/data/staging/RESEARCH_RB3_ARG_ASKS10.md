# RB3-ARG-ASKS10: three WS asks (10 Dec lines)

## Answers
1. **ARGREV-18: YES, Menotti is in Boca's 1965 squad and the staged squad is right.** AFA 1965 prints him in 6 Boca line-ups (1 goal). No membership correction; one optional position fix (staged `forward`, printed in the midfield pair) in `proposed/squad_corrections_boca_1965.json`.
2. **Liga Santafesina:** member lists found for **1969-72 only** (14, 14, 14, 15 clubs, es Wikipedia season annexes; 1970 second-read by El Litoral). **1965-68: no club list exists in any source reached** (es Wikipedia has annexes only from 1969). 66 CSV rows; 7 clubs resolve to existing ids, 13 new `-ar-unresolved` clubs proposed.
3. **Linesmen:** England neutral linesmen **1898-99 (important games only), two reads, `sourced`**; Scotland **5 May 1920 (Scottish Cup ties only), one read, `unverified`**; Argentina **no date found, `unverified`**. The REV65-06 placeholder of 1950-07-01 matches none of these.

## 1. Menotti, Boca 1965
- Game data: `season-1965/seasons/1965/squads.json` holds `cesar-luis-menotti-1938` in `boca-juniors` (position forward, source en Wikipedia). RB3-ARG66SQ also stages him for 1966 (12 starts).
- AFA "Crónicas y Estadísticas" 1965 (https://www.historical-lineups.com/wp-content/uploads/2019/11/1965.pdf, 69 pages, text extracted locally):
  - Preview: "había reforzado su equipo con las incorporaciones del Tanque Rojas, procedente de Gimnasia de La Plata y de Sacchi y Menotti, con actuación reciente en Racing Club."
  - Six Boca line-ups print him, e.g. "Antonio Roma; Carmelo Simeone, José Silvero, Federico Sacchi y Silvio Marzolini; Antonio Rattín y Angel Rojas; Oscar Pianetti, Alfredo Rojas, César Menotti y Alberto González" and "Silvio Marzolini; Antonio Rattín y César Menotti; Angel Rojas, Alfredo Rojas, Alberto González y Oscar Pianetti". Goal: "3 m. 0-1 MENOTTI al ejecutar un tiro libre desde el sector izquierdo del área."
  - Year stats table (columns interleaved in the extract): "MENOTTI, César Luis 6 1 0" under procedencia "Racing Club", i.e. 6 matches, 1 goal.
- en Wikipedia career table: "1960–1963 Rosario Central", "1964 Racing Club", "1965–1966 Boca Juniors 18 (6)", "1967–1968 New York Generals", "1968 Santos", "1969–1970 Juventus-SP". Agrees.
- Note: the 1965 Boca XIs print him with Rattín as the pair behind four forwards; the staged position `forward` is questionable (optional fix).
- If WS saw a different Menotti problem in play (e.g. missing from the 1965 XI), it is not a data fact: he is in the squad; check the builder or the team sheet.

## 2. Liga Santafesina members
- Sources read: es Wikipedia "Liga Santafesina de Fútbol" (champions table only; links annexes for 1969-72 only); annexes `Anexo:Liga Santafesina de Fútbol (Temporada 1969..1972)` ("Tuvo como participantes a 14 equipos", 1972: 15); El Litoral (Colón San Justo first title, 1970): "Además de Colón, Unión y Gimnasia, la Liga Santafesina estaba conformada durante aquellos años... históricos clubes como Atenas de Santo Tomé, Ciclón Racing, Sportivo Guadalupe, Ferrocarril Santa Fe... Sunchales y Chacarita".
- CSV `regional_members_liga-santafesina_1965-72.csv`: one row per club per season from the annexes (`unverified`: one read), `sourced` where El Litoral also names the club in 1970. Zones A/B are in the quote for 1969-70. Chacarita (Santa Fe) is named by El Litoral but is in no annex table; not added.
- Existing ids used: `club-atletico-union-santa-fe`, `colon-santa-fe`, `colon-san-justo`, `gimnasia-y-esgrima-santa-fe`, `nacional-santa-fe`, `pucara-santa-fe`, `atenas-santo-tome` (annex 1969-70 print Santo Tomé; 1971-72 print Santa Fe; the staged `atenas-santa-fe` is an RB3-ARG77CL stub of the same name, probably the same club, not merged).
- Unresolved (`-ar-unresolved`, 13, in `proposed/new_clubs.json`): Central San Javier, Ciclón Racing, Nueva Chicago, San Lorenzo, Deportivo Español, Ferrocarril Santa Fe, Newell's Old Boys, Sportivo Guadalupe, Sunchales, Sportivo Belgrano, Boca (Nelson), General Belgrano (Coronda), Sanjustino. Several share a name with an AFA club (Newell's, Nueva Chicago, San Lorenzo, Deportivo Español, Boca): they are local Santa Fe clubs, not those clubs. Not matched to the existing `nueva-chicago`, `club-atletico-ciclon`, `deportivo-espanol-buenos-aires`.
- Reserve sides: champions 1965-69 are printed "Unión (Reserva)", "Unión II", "Colón II"; the participant annex tables print the senior names (1969 champion "Colón II" while the table lists "Colón"). So ARG67-18 reserves would sit inside the senior clubs' entries, not as extra members; no separate reserve club list is printed.
- Gap: 1965-68 membership. The 1969 list may be close to 1965-68, but copying it would be inference (not staged). Next: El Litoral archive 1965-68, Colón/Unión club histories (Colón was promoted to AFA first division 1965, Unión 1966, so both reserve sides are in the league from then), a Liga Santafesina history book.

## 3. Linesmen
See `linesmen_neutral_dates.json`.
- 1891: umpires replaced by linesmen (Leicestershire Football Archive PDF; FA Council minute 27 May 1892 in Portsmouth PDF "it is desirable that the positions of umpires should be abolished and that lines-men should be appointed").
- England: "Neutral linesmen were first used on a regular basis in 1898-99, but only for 'important' games." (Leicestershire archive) and "Neutral linesmen for important games were not introduced until the 1898-99 season." (Spartacus Educational): `sourced`, but scope is important games only. One search snippet (Sport in History 2023, HTTP 500 on fetch) says 1899/1900 for neutral linesmen "finally": listed as unverified alternative, not a read. Date when every league match got neutral linesmen: not found.
- Scotland: SFA AGM 5 May 1920, Aberdeen's motion on neutral linesmen for Scottish Cup ties carried (thebeautifuldribblinggame.com transcription of a 1920 newspaper): one read, Cup only.
- Argentina: only "hasta bien entrado el siglo XX" and a 1922 interior chronicle with club linesmen (saltonline.com.ar). No AFA date. Dead/blocked: kenaston.org (HTTP 500), es Wikipedia "Árbitro asistente" has no history.
- Consequence for REV65-06: for England, 1950-07-01 is 50 years too late; for 1965 sides (all three countries) neutral linesmen are a safe default; Argentina's date stays a placeholder.

## Dead or empty sources
Wikipedia "Assistant referee" (no history), medium.com viejocasale (403), tandfonline (500), Leicestershire PDF/Portsmouth PDF/historical-lineups PDF read via local text extraction.

## Next ideas
1. Liga Santafesina 1965-68 from El Litoral / the league's own history; 2. AFA reglamento on "jueces de línea" 1930-60 (AFA memorias, El Gráfico); 3. SFA/Scottish League rules on linesmen 1890-1950.

## Fold (RB3-ARG-ASKS10, 2026-12-09)
- `incoming/RB3-ARG-ASKS10/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/linesmen_neutral_dates_RB3-ARG-ASKS10.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/new_clubs.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/squad_corrections_boca_1965_RB3-ARG-ASKS10.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/linesmen_neutral_dates_RB3-ARG-ASKS10.json: an incoming record has no id (appended unchanged)
  - proposed/linesmen_neutral_dates_RB3-ARG-ASKS10.json: an incoming record has no id (appended unchanged)
  - proposed/linesmen_neutral_dates_RB3-ARG-ASKS10.json: an incoming record has no id (appended unchanged)
  - proposed/linesmen_neutral_dates_RB3-ARG-ASKS10.json: an incoming record has no id (appended unchanged)
- Fold note (B3 research PM, RB3-FOLD-1210): proposed/squad_corrections_boca_1965_RB3-ARG-ASKS10.json restored verbatim (with its verdict) after the fold tool unwrapped it; position fix stays optional, not applied.
