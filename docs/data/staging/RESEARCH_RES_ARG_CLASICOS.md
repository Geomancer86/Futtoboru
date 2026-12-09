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
