# R-143: Germany 1933-50 (finals 1934-44 and 1948-50, Tschammerpokal 1935-43, internationals 1933-42, the post-war structure)

Validated: `python tools/data/staging.py validate --incoming R-143` -> 0 errors.
Counts: clubs 9, people 271 (249 with Wikidata births, 22 placeholders at 1865), events 120 (15 championship finals incl. the 1938 replay and 1948-50, 9 Tschammerpokal finals, 85 Germany internationals 1933-03-19 to 1942-11-22 (77 with XIs), 11 structure events), squads 41 (XIs of the 23 finals, merged per club and season, in 14 season folders), en + es histories for 9 clubs and 2 men.

Ids reused: every club and man already staged (Schalke, Nürnberg, Fortuna, Rapid, Admira, First Vienna, VfB Leipzig, FSV Frankfurt, 1860, Dortmund, 90 men incl. the Vienna men of R-120/R-130/R-132, Hahnemann and Simetsreiter under their Wilhelm ids, Hans Urbanek as johann-urbanek-1910). Not duplicated: the 1934 and 1938 World Cup matches, the 1936 Olympic matches, Germany v Hungary 1934/36/38, v England 1935/38, v Ireland 1935/36/39, v France 1935, v Italy 1939/39/40 (all already staged).

## Sources
de.wikipedia: Deutsche Fußballmeisterschaft 1933/34 to 1943/44 and 1947/48 to 1949/50 (final, XIs, referees, semi-finals), 1944/45; Tschammerpokal 1935 to 1943 (each edition page: final, XIs, coaches), Tschammerpokal; Gauliga (Fußball); Deutscher Fußball-Bund; Fußball in Deutschland; Oberliga (Fußball); Liste der Länderspiele der deutschen Fußballnationalmannschaft (dates, venues, scores 1933-42). en.wikipedia: 1948 German football championship, German Football Association, Hannover 96, Dresdner SC, Dynamo Dresden, VfB Stuttgart, VfR Mannheim, 1. FC Kaiserslautern, SV Waldhof Mannheim, Kickers Offenbach. de.wikipedia club pages: Luftwaffen-Sportverein Hamburg, 1. FC Saarbrücken. fussballdaten.de match pages `.../freundschaftsspiele/<year>/<home>-<away>/aufstellung/` (Germany XI, goals with minutes, half-time; no venue, referee or attendance). Wikidata SPARQL (births, exact German label, footballer occupation, birth 1886-1931; Q id in each man's sources; five queries under 2000 characters plus two small ones; labels that only exist in English were tried with an English query).

## Conflicts and unsure
- 1948 final: de.wikipedia scorers at 8, 24, 57; en.wikipedia at 10, 25, 62. The German page prints the XIs in lines without positions; the English page gives positions and captains (Gebhardt, Fritz Walter). The German order is used.
- 1949 final: the German page prints two XI blocks without naming the clubs and does not label the scorers by club; assigned by the coaches and the players.
- 1943 final: attendance 80,000 (table) or 90,000 (prose), goal minutes differ between table and prose (table used). 1944 final: 70,000 (infobox) or 65,000 (report). 1941 cup: 65,000 or 70,000.
- Tschammerpokal pages name the edition by its start year, not the final date: edition 1936 was played on 3 January 1937, 1937 on 9 January 1938, 1938 on 8 January 1939; the season folder follows the date of the final. The de "Tschammerpokal" overview page had the 1936-38 finals inconsistent; the edition pages were used. The 1941 cup final page lists the second goal before the equaliser (as printed).
- Germany v Croatia 15 June 1941: the fussballdaten.de page contradicts itself on the scorers; the 80th-minute scorer is not named. Several 1935-42 B-team matches (Luxembourg 1935, 1937) list unfamiliar men.
- Names: "Ala Urban" is Adolf Urban; "Ötte/Otte Tibulsky" is Otto Tibulski; Willy Fitz also printed Wilhelm Fitz; "Wilhelm Tiefel" on fussballdaten.de is Willi Tiefel on Wikidata; Hermann Gramlich and Rudolf Gramlich are two men; Hans Jakob = the 1908 man (two staged).
- Wikidata duplicate birth dates (first used, others in no note): Haaga, Halfen, Hempel, Schneider, Meng, Gramlich, Buddenberg, Henninger, Schaletzki, Jakob Müller. Czaika: Wikidata has a 1909 and a 1924 footballer of that name; the 1909 man (Fortuna, 1936-38) is used. 1 January dates (Böttgen, H. Wolf, Plückhahn, Kurtsiefer, Gornick) are kept as bare years. Jakob May, Walter Jähnig and Heini Wörner have 1900-01-01 on Wikidata (an import default); they are placeholders.
- DFB refounding: 21 January 1950 (both DFB pages) or a proclamation on 10 July 1949 (Fußball in Deutschland); FIFA readmission 22 September 1950 in Brussels (DFB pages) or at the Rio congress (the other page). Both are in the event notes.
- Hannover 96 page: "dissolved by the occupying authorities in 1945"; LSV Hamburg page names Otto Faist in prose but the squad table and the finals pages name Karl Höger; the LSV page dates the end to 1944.

## Gaps (source ceiling)
- Eight Germany internationals have no XI: 5 Nov 1933 (Netherlands), 11 Mar 1934 (Luxembourg, qualifier), 26 May 1935 (Czechoslovakia), 27 Sep 1936 (Prague), 29 Jun 1937 (Finland, qualifier), 29 Aug 1937 (Estonia, qualifier), 21 Nov 1937 (Sweden), 12 Nov 1939 (Bohemia and Moravia): the fussballdaten.de URLs (including the qualifier path) returned 404. Dates, venues and scores come from the de list as read through the fetch tool. No venues, referees or attendances for most matches (fussballdaten.de does not print them).
- Quarter-final XIs, the Tschammerpokal rounds before the final, referee pages and the 1938 replay XIs (the page says the same XIs as the first match).
- 22 placeholders at 1865: Strauch, H. Köpping, Holeschofsky, Lechner, H. Decker, Kasperski, Richter, May, Gabriel, Armbruster, Heldmann, Faust, Wörner, Rockinger, Kanitz, Schwarzer, Gröbel, Widhalm, H. Werner, Jellinek, Riegler, Jähnig. Wikidata items with the exact label either do not exist or are ambiguous.
- Coaches are named in event notes only (no person records); no officials. Grounds were not added (no page read gave coordinates or capacities for the 1933-50 grounds). The 1945 Oberliga event gives no club counts (not printed). Nationality is the side or club a page places him in, not checked against birthplace.
- No Spanish text for the 270 men (only the two bios); the clubs have en + es.

## Next
1. Quarter- and semi-final XIs of the German championship 1934-44 and the 1945-50 zone championships (the Oberliga Süd, Nord, West, Südwest and Berlin tables with grounds).
2. The 22 placeholders and the eight missing international XIs (DFB Datencenter or another page that fetches); venues, referees, attendances for 1933-42 internationals.
3. Germany 1950-54 (West Germany internationals, the 1954 World Cup XIs, 1. FC Nürnberg and Kaiserslautern 1951-54 finals), the Saar national team 1950-56, and the East German zone football (SG Planitz, DS-Oberliga 1949-50).

## Fold (R-143, 2026-12-02)
- `incoming/R-143/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 120 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 271 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1935-36/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1939-40/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1940-41/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1941-42/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1942-43/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1943-44/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1947-48/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1948-49/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1949-50/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
