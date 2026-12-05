# R-846: Mexican amateur leagues 1920-21 .. 1929-30 (RSSSF Mexico pages)

Source: RSSSF `tablesm/mex21.html` .. `mex30.html` (page = end year). The pages were read through the fetch tool's page summary (no raw text), so scores are as that read gave them; accents are garbled on the pages (club names staged without accents). Mexico's calendar is northern: the editions sit in the existing English season files (`seasons/<YYYY-YY>/season.json`: all editions and fields kept, `mexico` added to `countries`, no countryCalendars entry). 1920-21 and 1921-22 hold two leagues each: the official Liga Mexicana (competition `liga-mexicana-de-football-amateur-association`, files `_mexico`) and the Liga Nacional formed by Club Espana (new competition `liga-nacional-de-football-association-mexico`, files `_mexico-nacional`). From 1922-23 one league, new competition `campeonato-de-primera-fuerza-mexico` (files `_mexico`). RSSSF says both 1920-21 and 1921-22 seasons were annulled when the leagues merged (28 Aug 1922).

| Season | Clubs | Rows (scored) | Table check | Gaps |
|---|---|---|---|---|
| 1920-21 Liga Mexicana | 5 | 20 (9) | 0/5 (exception) | table printed as of 13 Mar with no goals; 9 rows only a winner/tie, 2 unknown |
| 1920-21 Liga Nacional | 5 | 20 (16) | 1/5 (exception) | 3 rows winner only, 1 rescheduled no score; printed table gives Espana 0 defeats but the round-18 line is L'Amicale 1-0 Espana (staged as printed); the original 2-3 of round 6 (replayed) has no date, not staged |
| 1921-22 Liga Mexicana | 4 | 12 (3) | 0/4 (exception) | 9 rows winner or tie only; no goals in the table |
| 1921-22 Liga Nacional | 6 | 9 (1) + 1 playoff | no table printed | 8 results "unk"; two rounds "not played" have no row; title playoff (score not printed) in `_playoff` |
| 1922-23 | 8 | 56 (55) | 6/8 (exception: America, Guerra y Marina) | 1 award (Guerra y Marina did not start) |
| 1923-24 | 9 | 73 (72) + 1 playoff | 9/9 | 1 suspended match (replayed); playoff Espana 2-1 America in `_playoff` |
| 1924-25 | 7 | 43 (36) | 0/7 (exception) | 1 suspended (replayed), 6 awards after Espana, Asturias, Aurrera withdrew (printed table counts only rounds 1-18) |
| 1925-26 | 7 | 44 (41) + 4 playoff | 3/7 (exception: Espana, Necaxa, Germania) | annulled replayed match, 1 award; a Germania no-show / Asturias 1-0 award is described in the notes but no match line is printed, not staged; Necaxa GF and Germania GA printed 1 lower than the results |
| 1926-27 | 7 | 43 (42) | 7/7 | 1 annulled match (America had won 5-0, printed) |
| 1927-28 | 8 | 56 (52) | 3/8 (exception) | 4 awards after Espana withdrew |
| 1928-29 | 9 | 37 (36) | 9/9 | 1 annulled (replayed as pending round 12); summary printed only 2 matches for some rounds |
| 1929-30 | 8 | 57 (56) | 8/8 | 1 annulled (replayed 25 May) |

Notes: ids are reused when the same name continues in the lineage of the same league (Asturias, Germania FV, Club Mexico, America, Real Club Espana, Reforma AC, Tigres; Reforma Athletic Club "returns" in the page's own words); Son-Sin is the printed rename of Guerra y Marina (one id); Necaxa is `necaxa-mexico-city` (page: Tranvias and Luz y Fuerza merged 21 Aug 1923 to form Necaxa); `atlante-mexico-city` and `marte-mexico-city` are the existing records. L'Amicale Francaise of 1920-21 gets a new id (the 1913-14 club of that name is recorded as dissolved). 7 new clubs. The Copa Tower, Copa Eliminatoria and friendlies are not staged (cups). Awards are rows without goals, the printed text quoted in the note.

## Fold (R-846, 2026-12-05)
- `incoming/R-846/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
