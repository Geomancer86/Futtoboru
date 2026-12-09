# RES-ARG-INTGROUNDS2: ground name 1965-72, 13 interior clubs (2026-12-09)

Output: `proposed/grounds_arg_interior2_RES-ARG-INTGROUNDS2.json` (GROUNDS-B row shape + `name_1965_72`). WebFetch only (es/en Wikipedia, estadiosdeargentina), one web search for Don Orione's address. No Wikidata, no curl. Dead, not retried: es Club_Deportivo_Independiente_Rivadavia, es Estadio_Ernesto_Cucchiaroni, en Club_Social_y_Deportivo_Don_Orione.

Result: only two clubs have a name that a source dates over 1965-72. Everything else is "name printed, no naming date" and is left null (never inferred).

## Per club
- Juventud Antoniana: **Basílica Mayor**, from the 24 May 1931 opening until the renaming after Honorato Pistoia's death (Nov 1987). Verified, 2 reads of the exact sentence. Floodlights only "1990s".
- Gimnasia y Esgrima (Mendoza): **no official name** 1934-1975 (es infobox); en: named Víctor Legrotaglie in 1975. Verified es + en. Lights 13 Feb 1943 (known).
- San Martín (San Juan): Estadio Ingeniero Hilario Sánchez, opened 9 Sep 1951 "y lleva ese nombre"; no separate naming date. PARTIAL (a value with from=1951 is proposed, flagged).
- Guaraní Antonio Franco: Clemente Argentino Fernández de Oliveira, named in the same sentence as the inauguration (1961 vs 1963, differ). PARTIAL.
- Central Córdoba (S. del Estero): name Alfredo Terrera undated. **Floodlights first used 6 Dec 1967** (club page stadium section; history section says 5 Dec 1967; differ by a day).
- Chaco For Ever: García name tied to the 1986 concrete stadium; wooden stadium (first match 25 May 1960) unnamed. Null.
- San Martín (Mendoza): Libertador General San Martín / General José de San Martín, opened 1 Apr 1956; no start date for either. Null.
- Independiente Rivadavia: Bautista Gargantini, no naming year. Null.
- Huracán (Ing. White): Bruno Lentini, undated. Null.
- Don Orione: old Villa Forestación ground (1950-1984) has no printed name. Null.
- Huracán (Comodoro Rivadavia): Pietrobelli ground (1930-1980) unnamed. Null.
- Bartolomé Mitre: Cucchiaroni stadium opened 9 Jul 1968; no earlier ground or name printed. Null.
- Independiente (Trelew): Nacional '72 / Ingeniero Alfredo García, undated. Null.

No capacity for any year 1960-72 is printed in any page read. Not read: the last third of the San Martín (Mendoza) and San Martín (San Juan) club pages (partly), club official sites, period press.

## Fold (RES-ARG-INTGROUNDS2, 2026-12-09)
- `incoming/RES-ARG-INTGROUNDS2/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_arg_interior2_RES-ARG-INTGROUNDS2.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
