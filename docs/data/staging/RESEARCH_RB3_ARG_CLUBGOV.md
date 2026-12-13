# RB3-ARG-CLUBGOV: Argentine club governance 1965-72 (D89)

Adds to the folded RES-ARG-CLUBGOV (structural rules, River 1901, Racing 1998-2008, TV, undated socios); none of those rows are redone.
No club president existed as a Person on develop (only AAF/FA officials), so every man here is new: id `<name>-<club id>-president`,
born 1865 placeholder (D30), confidence `placeholder`. No Wikidata. No name matching to players.

## Files
- `club_presidents_1965-72.json`: 49 term rows (47 men; Saccol and Escuti have two stages), 13 clubs.
- `club_elections_1965-72.csv`: 4 rows (Rosario Central 1963, 1965, 1970; Velez 1970).
- `club_socios_1965-72.csv`: 1 row (Estudiantes 1971).
- `club_events_1965-72.json`: 9 rows.

## Sources read (each fetched once; "sourced" only where two different pages agree)
es Wikipedia presidents annexes: Boca, River, Racing, Independiente, San Lorenzo, Velez; es "Presidentes del Club Atletico Newell's Old Boys";
es club articles: Estudiantes, Rosario Central, Belgrano (Cordoba), Instituto (printed dated table), Gimnasia y Esgrima de Mendoza;
en Wikipedia: List of Boca Juniors chairmen, Talleres de Cordoba (presidents by year); La Capital "Historia de las urnas" (Rosario Central elections 1963-2010).
Fetch tool returns summaries of long pages: rows are as the tool quoted them. Velez notes (Feijoo election 11 Apr 1970, 2717 votes, Agrupacion Amalfitani) were
returned as a paraphrase, kept `unverified`. All presidents lists are year-level except Instituto (day-level), Independiente (some months) and the Rosario Central election days.

## Conflicts and doubts
- River: row 22 (1964-67) and row 25 (1971-73) print no name in the read; a second read said Liberti 1964-67 and Kent 1971-73. Liberti row kept `differs`; the two unnamed rows are not staged.
- Belgrano: "Salvador Martinez (1924-1965)" printed as a 41-year span; start doubtful.
- Rosario Central: a fetched summary said membership "grew to 4000" in 1965, which cannot be squared with 7913 voters on 31 Jan 1965; not staged as socios.
  Terms use the election dates as from/to; handover days are not printed.
- Independiente gaps: 1966-67 and 1968-69 between Sande/Radrizzani/Arias have no named president in the read.

## Gaps (next)
- Huracan (es annexes/article 0-376k chars read: no presidents list; Anexo 404), Estudiantes before/after Mangano, San Martin de Tucuman (Mirkin elected 9 Dec 1973 per a search lead, not read; 1964-73 list not found), Gimnasia Mendoza before 1973, Boca elections (Armando re-elected? not printed), Racing and Boca socios by year, Velez rival lists, interventions (1966-73 de facto regime) and ground sales: nothing printed in the pages read.
- Next ideas: club official history pages and Hemeroteca/El Grafico issues for assemblies 1966-72; es "Historia del Club Atletico Newell's Old Boys"; a lane for Chacarita, Lanus, Banfield, Atlanta, Platense, Argentinos, Union, Colon presidents.

## Fold (RB3-ARG-CLUBGOV, 2026-12-09)
- `incoming/RB3-ARG-CLUBGOV/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 47 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_events_1965_72_RB3-ARG-CLUBGOV.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/club_presidents_1965_72_RB3-ARG-CLUBGOV.json`: 49 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): presidents (49 rows) and events (9) stay proposals in proposed/*_RB3-ARG-CLUBGOV.json, verbatim; the 47 president persons fold into people.json (0 id clashes); elections and socios CSVs carry the batch suffix.
