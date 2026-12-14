# ARG67-INT: real men for the interior clubs of a 1967 Argentina start

Staging only. CSV: `arg67_interior_squads_ARG67-INT.csv` (columns: club_id, year, name_as_printed, initials, surname, position,
birth_year, age, printed_in, source, evidence, staged_ref, confidence, note). No person ids are minted, no links file is written (D108).
Confirmed first: the 1967 filler of Talleres, Belgrano, Instituto etc. is generated (people notes "Generated filler ... not a real man").

## What the sources give
- AFA 1967 and 1968 (historical-lineups.com PDFs) print only clubs that played the Primera tournaments. Already staged (RB3-ARG67SQR),
  1967: Racing Cordoba, Sportivo Guzman, San Martin Mendoza, Chaco For Ever, Central Cordoba SdE, San Lorenzo MdP. 1968: Belgrano, San Martin
  Tucuman, Independiente Rivadavia, Huracan Ingeniero White, Central Cordoba SdE, San Martin San Juan. Those clubs need no new research.
- RSSSF Torneo Amistad 1967 (rsssf.org/tablesa/amistad67.html): line-ups of Instituto, AC San Martin (Mendoza), Estudiantes (San Luis).
- RSSSF Mendoza 1967 (rsssf.org/tablesa/arg-mendoza67.html): the Nov 1967 title playoff line-ups, Independiente Rivadavia v San Martin.
- RSSSF argint67/argint68 print scorers only. es.wikipedia coach lists give Talleres 1967 coaches (Belucci, Boero), no players.
  BDFA, La Voz, La Gaceta, Los Andes: nothing found for 1967 squads (BDFA squad pages are not reachable by season; no archive text found).

## Real men found (CSV rows, positions only from the printed line-up slot: GK, 2 backs, 3 halves, 5 forwards; no ages printed)
- Instituto (Cba) 1967: 24 men, all `low` (one read). Balverdi, Moyano, Pereyra in goal; Zapata, Arata, Crovella, Moreno, R. and O. Alvarez, Barrera...
- AC San Martin (Mendoza) 1967: 31 men; 16 `sourced` (RSSSF plus the AFA 1967 print agree on surname and first initial, staged_ref = the
  RB3-ARG67SQR id, e.g. E. Reggi, R. Troyano, L. Vizzo, R. Ambroggi), 15 `low`.
- Independiente Rivadavia 1967: 12 men `low` (Filizzola, Merlos, Vergara, Cortez, Villarroel, R. Lopez, Funes, Duarte...). Its 30 AFA-1968 men
  are staged already; 1968 rows here are `low` for 1967.
- Estudiantes (San Luis) 1967: 21 men `low` (Pereyra, Jardel, Fernandez, Quevedo, Lucero, Sosa, Bruno, Munoz...).
- 1968 rows (year 1968, `low` for a 1967 start, staged_ref = existing id): Belgrano 22, San Martin Tucuman 28, Independiente Rivadavia 30,
  Huracan I. White 21, Central Cordoba SdE 30, San Martin San Juan 20. Not new men: pointers for a carry-back.
- Spelling variants stay separate rows (Pereira/Pereyra, Lumbia, Bruna/Bruno, Dilewsky/Dileski, Roca/Rocca, Troiano/Troyano): expect a later
  sourced merge. A bare surname is merged into an initialled one only inside one club, one source, same slot.
- Confidence spread in the CSV: sourced 16, low 223 (1967 rows 16 / 72, 1968 rows 0 / 151).

## Clubs left generated (the honest-mark list)
Talleres, Atletico Tucuman, Sportivo Guzman's wider squad beyond the AFA men, General Paz Juniors, Sporting Bahia Blanca, Argentinos del Norte (Salta),
Penarol (San Juan), Huracan Las Heras, Andes Talleres, Atletico Argentino, Lujan Sport, Boca Juniors and Gutierrez (Mendoza), and every other 1965-entrant
interior club with 20 filler men. Belgrano and San Martin Tucuman 1967 stay generated too: only 1968 men are printed. Talleres and Belgrano still hold
0 of 20 real men for 1967.

## What a code lane should do
1. For Instituto, San Martin Mendoza, Independiente Rivadavia, Estudiantes San Luis: replace the 20 filler men by the CSV men (new people, ids
   `<name>-<club>-1967`, birth year placeholder as RB3-ARG67SQR did); keep unfilled slots as generated up to 16 and mark the squad note "part real".
2. For the 1968-printed clubs (Belgrano, SM Tucuman, CC SdE, Huracan IW, SM San Juan): either the same 1968 men with a visible "1968 print" mark, or stay generated.
3. Every generated filler man gets a visible "generated" flag in the squad screen (people note already says so). Do not call a squad real unless its CSV rows exist.
4. Open for research (a Cordoba or Tucuman local archive, La Voz, La Gaceta): Talleres, Belgrano, Atletico Tucuman, Racing Cordoba beyond AFA.
