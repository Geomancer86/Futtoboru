# RB3-ARG97B: Argentine lower levels 1997-98 to 1999-2000

Sources: RSSSF arg2-98/99/00 (Primera B Nacional), arg3-98/99/00 (Primera B Metropolitana), arg4-99/00 (Primera C), arg5-99/00 (Primera D),
raw HTML parsed by script; every table re-summed from its printed results (3 points per win).

## Done
- Primera B Nacional 1997-98, 1998-99, 1999-2000: results, zone/group tables, playoffs, relegation (promedios) tables.
- Primera B Metropolitana 1997-98, 1998-99, 1999-2000: Apertura/Clausura where played, aggregate, promotion playoffs, promedios.
- Primera C 1998-99 (Apertura, Clausura, aggregate, second-promotion playoff, promedios) and 1999-2000 (single table, promotion playoffs, promedios).
- Primera D 1998-99 and 1999-2000 (Apertura, Clausura, championship and second-promotion playoffs, promedios).

## Conventions
- Printed faults kept as printed; the `note` column gives the re-sum when it differs. Deductions and awards are applied to the re-sum and explained.
- Abandoned matches: the printed abandoned score is stored; the award is in the note unless the printed table counts the award.
- Second legs print the qualifier in capitals; noted. Ids: clubs.json first, then existing, then new `-ar-unresolved`.
- Promedios `pts_` columns of seasons not on the page are blank where the page does not print them.

## Gaps
- Primera C and Primera D 1997-98 (no RSSSF page: arg4-98/arg5-98 do not exist; es Wikipedia not staged in this lane's time).
- Primera D 1999-2000 has no aggregate table (none printed).
- Divisional movements from argall.html not staged.
- Venues are only present where the source printed them (Nacional B 1997-98 via CHP scrape); C and D have none.

## Fold (RB3-ARG97B, 2026-12-09)
- `incoming/RB3-ARG97B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
