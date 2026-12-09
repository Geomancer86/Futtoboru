# R-127: Central Europe 2 (Austria XIs verified, Austria 1914-30, Hungary champions 1916-35, Austrian cups, Mitropa rounds)

Validated: `python tools/data/staging.py validate --incoming R-127` -> 0 errors.
Counts: events 180 new (93 Austria matches 1914-30 with the Austria XI, 70 Mitropa ties 1927-35 before the final, 17 Vienna/Lower Austria cup finals), 29 corrections (3 on the two Austria XIs, 7 existing Austria-match events enriched with the XI and referee, 19 Hungarian champion events annotated with coach, table and top scorer), 148 men (108 with a Wikidata birth, 40 placeholders at 1865), 19 champion squads (seasons/1916-17 to 1934-35).

## 1. The two Austria XIs (written as `proposed/staging_corrections.json`)
Both are now **verified from pages read in full**:
- 16 May 1931 Austria 5-0 Scotland (Hohe Warte): austriasoccer.at match page 19310516ostescho1.htm prints the Austria XI exactly as staged (Hiden; Schramseis, Blum; Braun, Smistik, Gall; Zischek, Gschweidl, Sindelar, Schall, Vogl) with clubs, the minutes 27/29/49/69/79 (the 8/13/77 version is not on this page), attendance 40,000, referee Paul Ruoff (Switzerland), and the Scotland XI (agrees with gottfriedfuchs.blogspot.com's Scotland list). The blog gives no Austria XI.
- 7 Dec 1932 England 4-3 Austria: austriasoccer.at 19321207engloste1.htm and englandstats.com match 184 agree on Hiden; Rainer (c), Sesta (Karl Szestak); Gall, Smistik, Nausch; Zischek, Gschweidl, Sindelar, Schall, Vogl (englandstats orders the half-backs Nausch, Smistik, Gall). Attendance 42,000 vs 40,000; Zischek's first goal 51 vs 50; Hampson 5' 27', Houghton 77', Crooks 82'.
The PM's "unverified" sentence is replaced in the two events and in `press-1932-1207-wunderteam-unbeaten-run-ends`. Event confidence is left `unverified` (other details of those events are single-sourced).

## 2. Sources
- **austriasoccer.at** (Fussball in Oesterreich, fetch tool, all pages open): Laenderspiele lists 1910-19, 1920-29, 1930-37 and one match page per game (date, venue, score, half-time, scorers with minutes, attendance, referee, both XIs with clubs, coach); Mitropacup pages mc1927 to mc1935; cup pages (cup.html and the per-season finals). The match page was read for every Austria international 1914-30 (100 matches: 26 + 69 + 5; three pages were retried after a socket error). The small fetch model printed team-agnostic scorer lists, so the notes say "order as printed" where the team is not marked; own goals and the opponents' men are named as printed.
- **de.wikipedia** Mitropapokal 1927-1935: all ties incl. non-Austrian pairings (BSK-Ferencvaros, Gradjanski-Viktoria Zizkov, the 1934 round of 16...), with the aggregates and (for 1932) the Slavia-Juventus abandoned semi-final.
- **hu.wikipedia** season pages `1916-1917-es_magyar_labdarugo-bajnoksag_(elso_osztaly)` ... 1934-35 (note the page names; the en pages carry no squads): final table, top scorer, coach, the champion squad with the number each man has in brackets (not labelled on the page; not stored) and the "also played" men.
- Wikidata SPARQL (query.wikidata.org, fetch tool): 108 births by exact name + footballer + club of the Budapest/Vienna set, born 1871-1919. Items that print several different days keep the year only; exact-name pairs resolving to two items (Kocsis Ferenc 1891/1904) and items with disagreeing years (Revesz Bela, Ginzery Denes, Feldmann Gyula, Nyul Ferenc, Potz-Nagy Arpad) stay at the 1865 placeholder.
Dead: hu/en/de pages for the Czechoslovak cup (en "Czechoslovak Cup" starts 1960-61; cs and RSSSF guesses 404); hu.wikipedia name variants without "labdarugo-" (404); de.wikipedia "Nemzeti Bajnokság I 1928/29" (404). No hu season page exists for the unofficial 1914-15 / 1915 titles (only year pages).

## 3. Conflicts and unsure
- Czechoslovakia stays `czech-republic` (schema proposal 8), Yugoslavia `serbia` (R-112 rule).
- Mitropa 1928 semi-final play-off Rapid 3-1 Viktoria Zizkov: 3 Oct 1928 (austriasoccer.at) vs 23 Sep 1928 (de.wikipedia); 3 Oct used. 1929 semi-final play-off Ujpest 3-1 Rapid (aet): 26 Aug (de.wikipedia) vs 25 Sep in Prague (austriasoccer.at); 26 Aug used, the event note names both. 1930 final second leg: austriasoccer.at has 12 Nov (R-122 stays on the staged 11 Nov id; a date correction needs the event id changed, left to the PM). 1934 and 1935: de.wikipedia misprints (Ferencvaros-Floridsdorf aggregate "10:10", Ujpest-Juventus "2:5"); the Sparta-MTK round of 16 1934 is a messy annulled-and-replayed series, noted as printed.
- Austria matches: the match page marks the XI in line order; some pages print 10 names (Belgium 13 Dec 1925) or 12 (Yugoslavia 10 Feb 1924); scorer lists occasionally carry 6-7 names for a 5-1 / 7-1 score (noted on those events). The 1919-04-06 opponent "Deutschoesterreich" is Austria; 1916-17 "OL" marks on the list page are unexplained.
- Hungary: the unlabelled bracket numbers are not stored. Names are stored with the staged given-name/surname order (surname first on the page); ordinals (I, II, III) are kept in `knownAs`, not in ids; Senkei/Senkey and Kompoti-Kleber/Kleber are treated as one man each. Haár Moric born 1901-01-01 etc. are year-only. 1928-29 squad includes Austria's Josef Schneider (page: "osztrak"). Coaches Burgess (1921-22, first name not printed) and Doeme Fronz are as printed.
- Cup finals are the **Vienna / Lower Austria cups** that austriasoccer.at lists as the cup of the period (the national Austrian cup starts 1936-37); Wiener Cup 1930-31 was a round-robin with no final.

## 4. Gaps (source ceiling)
- Czechoslovak cup finals; Hungarian 1914-15 / 1915 champions' squads (no season page); runners-up squads; Austrian champions' squads (Rapid/WAC/Admira...) per season; Mitropa venues, scorers and attendances before the final (no source prints them); the Austria 1931-35 matches' XIs of the staged events (only the two verified here; the page format is the same, a mechanical follow-up).
- 40 Hungarian placeholders (list in `people.json`).

## 5. Next
1. austriasoccer.at Austria internationals 1931-37 (l1930_37.html) with the same XI/scorer extraction, plus the Wunderteam page `wunderteam.html` and the `lsp_fraglich.html` list of doubts; Austrian championship season pages (Meisterschaft Oe1) for champions' squads.
2. Hungarian national team matches 1914-35 and Hungarian cup (Magyar Kupa) via hu.wikipedia season pages (same naming pattern).
3. Wikidata births for the 40 placeholders using hu.wikipedia player articles; Czechoslovak cup via a cs.wikipedia "Ceskoslovensky pohar" page found from the Sparta/Slavia pages.

## Fold (R-127, 2026-12-02)
- `incoming/R-127/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 180 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 147 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 29 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916-17/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917-18/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918-19/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1921-22/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1922-23/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1930-31/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1931-32/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1934-35/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gabor-p-szabo-1902` differs from the top-level record (top-level kept, sources/notes merged)
