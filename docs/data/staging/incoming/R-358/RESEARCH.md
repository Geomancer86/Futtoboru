# R-358: births for recent placeholders part 4 (in progress)

Model: Sonnet 5.5. Files: `proposed/staging_corrections.json` (born, confidence, country rows; confidence goes to `unverified`) and `proposed/dedupe.json`. Method as in RESEARCH_R_355.md / RESEARCH_R_349.md.

## Method
1. Club main-article wikitext (`action=raw`, fetch tool): the squad table (including loan list) of the page, read by a small model that printed `Name => link target` for the placeholder names only. The pages are dated Sep-Nov 2026 in their update template (2026-27 squads); every man used here is already in the staged 2025/2026/2025-26 row of that club, so the page serves only to give the link target, never to place a man at a club.
2. Link titles looked up on query.wikidata.org by English Wikipedia sitelink (`schema:name`), URL under 2000 characters. Only day precision (11); two different day-precision dates (Mama Baldé, Charlie Cresswell, Nicolás Capaldo, Andrias Edmundsson, Simone Perilli) = held. Country = single P1532, else single P27 (only when P1532 is empty); two values, "United Kingdom", Kingdom of Denmark/Netherlands or a country not in `countries.json` (Guadeloupe, Northern Ireland) give no country row.
3. A man gets a row only if the link target (parenthetical disambiguator and full stops ignored) equals the placeholder name; a "(footballer, born YYYY)" year must equal the Wikidata birth year; age 14-45 in 2025/2026.
4. Era-split check: every id was grepped against all pre-1950 squad rows (staging and core): none shared. Ids used by two clubs' 2025-26 rows: none among the births.
5. Dedupe rows: a dated staged man with the same name and the same birth date.

## Clubs done
Auxerre, Brest, Lorient, Metz, Nantes, Le Havre, Toulouse, Freiburg, Union Berlin, Hamburg, Lyon, Mainz, PSG; Lecce, Cremonese, Verona, Udinese, Lazio (page was a redirect, read via SS_Lazio), Como, Cagliari, Fiorentina, Roma, Bologna; Dunfermline, St Mirren, Celtic; Konyaspor, Trabzonspor; Toluca, Tigres, Cruz Azul.

## Held (nothing set)
- Two birth dates on Wikidata: Mama Baldé (Brest), Charlie Cresswell (Toulouse), Nicolás Capaldo (Hamburg), Andrias Edmundsson and Simone Perilli (Verona).
- Link target differs from the placeholder name: Silas (Mainz; target Silas Katompa Mvumpa), Abner (Lyon; Abner Vinícius), Wesley (Roma; Wesley França), Filip Marchwinski (Lecce; Marchwiński), Marco Farfán (Tigres; Marco Farfan), Juan Vigón (Tigres; Juan Pablo Vigón), Rômulo (Tigres; Rômulo Zwarg), Jorge Díaz (Toluca; Jorge Díaz Price), Luan (Toluca; Luan Garcia), Vakoun Bayo (Udinese; Vakoun Issouf Bayo), Sandi Lovrič (Udinese; Sandi Lovrić), Mohamed Bamba (Lorient; disambiguated page), Panos Katseris (Lorient; accents differ).
- Jan-1 dates at day precision (Adrian Przyborek, Tobias Slotsager, Nicolas Kühn) were taken as printed by Wikidata.

## Not reached
See the final report of the lane; MLS, Chile, Colombia, A-League, Norway, Saudi, Africa and the Brazilian/Argentine leftovers follow in the next batch.
