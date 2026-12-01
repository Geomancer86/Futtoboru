# R-16: Argentina 1891 and 1893-95 (research for the 1.1 Argentina 1893 pack)

Sources: English and Spanish Wikipedia season pages (1891, 1893, 1894, 1895 Argentine Primera Division), the Argentine
Association Football League articles (en/es), club pages (Lomas Athletic, Flores Athletic, St. Andrew's, Rosario Athletic,
Lobos Athletic, Belgrano Athletic, Alumni, Quilmes Athletic es, Old Caledonians es), Alexander Watson Hutton, C. D. Moffatt,
James Gifford, town pages. RSSSF and the Spanish season pages were not read: es "Campeonato de Primera Division 1893"
URLs returned 404 here (RSSSF not tried). Season folders `1891`, `1893`, `1894` use the validator-accepted plain-year ids
(no league season id format was rejected; 1895 has no squad file because no man is named).

## League format (for a later competitions.json entry)
Authority: Argentine Association Football League (AAFL), 1891 body dissolved after one season; refounded 21 Feb 1893 by
Watson Hutton (forerunner of the AFA). Season = calendar year, April to September. No relegation in any season.
Points: 2 for a win, 1 for a draw (inferred from tables, never stated).
- **1891** (12 Apr-13 Sep): 5 clubs (Old Caledonians, St. Andrew's, Buenos Aires and Rosario Railway, Buenos Aires F.C., Belgrano F.C.; Hurlingham registered, no games), double round-robin, 8 games each. St. Andrew's and Old Caledonians level on 13 points (32-11 and 23-12 goals), playoff 13 Sep at Flores Old Ground, St. Andrew's 3-1 a.e.t. (1-1 first per es). Table: B&AR 6, Buenos Aires F.C. 5, Belgrano 3. Top scorer F. Archer (B&AR) 7.
- **1893** (23 Apr-20 Aug): 5 clubs, planned triple round-robin, third round cancelled when B&AR and English High School retired; 21 matches, 67 goals. Lomas 15 (W7 D1 L0, 26-2), Flores 10, Quilmes Rovers 9, English High School 4, B&AR 2. Top scorer W. Leslie. Wikipedia's "8 played each" does not fit 21 matches: unsure.
- **1894** (15 Apr-9 Sep): 6 clubs, 10 games each (30 matches, 112 goals): Lomas 18, Rosario A.C. 14, Flores 12, Lobos 9, St. Andrew's 6, Retiro 1. Top scorer J. Gifford (Flores). Table "citation needed"; most results lost.
- **1895** (10 May-30 Aug): 6 clubs, 10 games: Lomas 18, Lomas Academy 13, Flores 12, Retiro 7, English High School 5, Quilmes Rovers 5. "citation needed".

## Gaps and decisions
- Census 1895 populations for Buenos Aires, Lomas, Quilmes, Flores, Belgrano not found on any reachable cited page; only the national 1895 total (4,044,911) and Rosario 1887 (50,914, used). Barrio coordinates not sourced (lat/lon omitted).
- No full line-ups for 1891, 1894, 1895 and no 1893 line-up beyond Lomas (12 names, Spanish article) and Flores' debut XI (surnames). Men known only by initial/surname: firstName is the initial or "(unknown)", born 1865 placeholder, country "argentina" (residence; nationality unsourced). Ids like `brown-flores-1865`.
- Core has no Argentine authority: era events use `press`, scope countries `argentina`.
- Origin enum: St. Andrew's 'school' (English article) although the team was formed by railwaymen; Quilmes Rovers, Flores, Buenos Aires F.C., Belgrano, Retiro, Lobos 'other' (no source gives it).
- Conflicts: Lomas rename 1892 (en) vs 1893 (es); English High School opening 1 vs 4 Feb 1884 (pages); Lamont headmaster (Watson Hutton page) vs railway clerk; Moffatt's three playoff goals and E. Wilson's goal come from goal icons on the page. 1891 Buenos Aires F.C. is not the Hogg brothers' club (per page); Hurlingham es page says it played, en page says it did not.
- Not staged: Hogg brothers, J. Brown, Jordan/McKechnie/Buchanan (Alumni and Lobos men, no birth data), 1893 board members other than Watson Hutton, Guy, Webb, Lamont (only initials: F. Syngleton, W. Reynolds, E. Morgan, G. Bridges, W. Rudd, B. Syers; listed in the 1893 event note).
- The Spanish text (`text/es/history.json`) covers the 8 clubs with English text plus Watson Hutton; core's validator only checks text/en.

## Next ideas
1. RSSSF Argentina 1891-95 pages and Spanish-language club histories (Lomas, Alumni, Quilmes) for line-ups, grounds and results; 1895 census figures (INDEC / Censo 1895 PDF).
2. 1896-1900 Argentina (Belgrano Athletic, Banfield, Alumni era, Segunda Division 1899).
3. Buenos Aires Cricket Club / British community sports pre-1891 (first match 1867, Hogg brothers' Buenos Aires F.C.).

## Fold (R-16, 2026-12-01)
- `incoming/R-16/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `clubs.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 40 new, 0 identical, 0 differing, 0 squads unioned
- `places.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1891/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1893/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1894/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
