# RB3-ARG-CAP: period capacities of Argentine grounds, 1965-72

Output: `proposed/grounds_period_capacity_RB3-ARG-CAP.json` (20 grounds keyed by pack ground id; `periodCapacity` has value, years, status, quote, sources).

## Result
- derived (largest dated crowd, a lower bound): River 99,739 (1966), Racing 99,148 (1967), Boca 65,134 (1968, conflicts with the es stadium page's 35,000 for the same match), Independiente 60,000 (1972; 80,000 in 1964).
- sourced: Newell's Old Boys about 32,000 after the 1971-73 reform (valid from 1973, not a 1965-72 value).
- placeholder: Estudiantes (55,000 vs 28,000 conflict kept), Velez, Rosario Central, Colon, San Lorenzo, Huracan, Gimnasia, Talleres, Instituto, Banfield, Chacarita, Ferro, Lanus, Union, Platense.
- Pack capacities of the big grounds (River 107,500, Racing 105,500, Independiente 90,500, Boca 81,500, Colon 61,000) have no source behind them.

## Sources
- AFA "Cronicas y Estadisticas" 1965-72 PDFs (historical-lineups.com, plain GET, pdftotext): all 8 fetched. They print RECAUDACION (gate receipts in pesos) per match, no crowd and no ground name. Dead for capacities.
- es.wikipedia ground pages (Armando, Monumental, Amalfitani, Presidente Peron, Arroyito, Marcelo Bielsa, Julio Cesar Villagra, Estanislao Lopez) and Copa Libertadores/Intercontinental pages (via GROUNDS-ARG-DATA1/2). Big pages read in 100,000-char windows; Armando and Monumental fully, Amalfitani/Arroyito/Lopez partly.
- Dead URL, not retried: es Estadio_Libertadores_de_America_(1928) (404).
- Not reached: RSSSF, club sites, press archives, interior grounds (Cordoba, Tucuman, Mendoza).

## Gaps and next
1. Gate receipts give a crowd only with a ticket price per season: not sourced.
2. Newspaper archives (El Grafico, La Nacion) for Superclasico/Nacional crowds by ground.
3. Interior grounds (Talleres, Belgrano, San Martin de Tucuman) for the 1967 Nacional.

## Fold (RB3-ARG-CAP, 2026-12-09)
- `incoming/RB3-ARG-CAP/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/grounds_period_capacity_RB3-ARG-CAP.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
