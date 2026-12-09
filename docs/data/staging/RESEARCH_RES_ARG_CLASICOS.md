# RES-ARG-CLASICOS

Model found: rivalries are not a separate file. `clubs.json` records carry an optional `rivals` (list of club ids, symmetric by
convention, one-sided = warning; DATA_MODEL.md). No club in season-1965/clubs.json has `rivals` yet. Rows here are pairs
(`clubs`) to be written into both clubs' `rivals`; extra fields (rivalName, origin, notes, quote, source, verified) are research-only.

Source: en.wikipedia.org/wiki/Football_rivalries_in_Argentina (the only page read; two reads per row, second asked for the verbatim
sentence; reads go through a summarising fetch tool, so quotes are as returned). es.wikipedia annex URL: 404 (dead, not retried).
Counts: 15 rows. Tier A (Primera 1965): 8. Tier B (Primera B 1965): 3 (tier labels taken from the batch brief, not checked against 1965 tables). Interior: 3, plus Lomas derby (tier unchecked).
Verified 12; "differs" 2: Banfield-Lanus (no origin date; "modern derby", intensified 1980s-90s), Tucuman (match printed, not stated as the first).
Temperley-Los Andes: heading not confirmable on read 2.
Gaps: Atletico Tucuman has no club id in the 1965 pack (clubs[1] null). Argentino de Quilmes-Quilmes not a row (pack's quilmes-cricket-club is a different club).
Chacarita-Tigre and Palmira-San Martin (Mendoza) are listed without a name: not rows. Not done: second source for intensity; time-boxed.

## Fold (RES-ARG-CLASICOS, 2026-12-09)
- `incoming/RES-ARG-CLASICOS/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_rivalries_RES-ARG-CLASICOS.json`: 0 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
  - proposed/arg_rivalries_RES-ARG-CLASICOS.json: an incoming record has no id (appended unchanged)
