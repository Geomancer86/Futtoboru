# R-181: Rest of the world 1962-66

Validated: `python tools/data/staging.py validate --incoming R-181` -> 0 errors.

## Counts
- events 152 (all `press`, news-only): CONCACAF Championship 1963 (24 matches incl. 2 qualifiers, tables) and 1965 (18 matches, tables); AFCON 1963 (8 matches, tables, squads) and 1965 (8 matches, tables, final XIs); 1964 AFC Asian Cup (6 matches, table, Israel squad); 1966 Asian Games (28 matches, five group tables, final standings); 1964 Tokyo Olympic football (29 matches, group tables, final with both XIs); Mexico Primera Division 1962-63 to 1965-66 tables + Copa Mexico finals; US Open Cup finals 1962-66, ASL champions 1962-67, International Soccer League 1963/64/65, USA/NPSL 1967 plans note; Egyptian Premier League 1962-63 to 1965-66; Ghana champions; Liga Leumit 1962-63 to 1965-66; Turkish league 1962-63 to 1965-66; Japan Soccer League founding, 1965 and 1966.
- clubs 4 (Toyo Industries, Hapoel Ramat Gan, Philadelphia Ukrainian Nationals, Olympic Club Alexandria), people 40 (18 new Olympic-final XI men and 22 AFCON 1965 final men; en + es bios and histories). Szentmihalyi, Ihasz, Farkas and Schmucker were already staged (R-173) and are reused unchanged.

## Checks done in code
- Every league table: W+D+L = P, 2W+D = Pts (3 per win for Egypt 1962-63, as on the page), total GF = total GA. All pass except Egypt 1963-64 Group 2 (GF 374 v GA 373, one row off on the page or the fetch) and Egypt 1965-66 El Qanah (11 played after cancelled results). Egypt 1962-63 play-off table GF = GA = 18.
- Every group table of CONCACAF 1963/1965, AFCON 1963/1965, Asian Cup 1964, Asian Games 1966 and the Olympics recomputed from the staged scores: all rows agree with the printed tables.
- Olympic standings: Hungary 22-6 and Czechoslovakia 19-5 agree with the staged scores.

## Sources read (fetch tool)
en.wikipedia season/tournament pages (listed per event), the 1964 Olympic team-squads page, 1963 AFCON squads, 1964 Asian Cup squads, Sanfrecce Hiroshima, Hapoel Ramat Gan, Philadelphia Ukrainian Nationals, Olympic Club (Egypt); de.wikipedia Olympische Sommerspiele 1964/Fussball (final XIs); hu.wikipedia Olympic football page; Wikidata SPARQL (seven names, one query).
Dead or refused: worldfootball.net (HTTP 402, whole site dead); olympedia result page tried returned an unrelated page; Turkish season pages are titled "<season> 1.Lig" from 1963-64; Real Republicans F.C. is only a disambiguation page (club not staged).

## Conflicts and unsure
- Olympic final: goal at 47' is an own goal by Weiss (en) but credited to Farkas (hu); attendance 65,610 (en) v 75,000 (de); Hungary coach Lakat (en, hu with Sos) v Baroti (de); Brumovsky is Jan (en squads) v Jan (de prints Ján). The XIs come from de.wikipedia only, rows unlabelled by position.
- AFCON 1965 rankings table prints Ethiopia GA 3 against 9 in the group table and results.
- Turkey: Galatasaray 1962-63 second title on its season page v third in the champions list; Fenerbahce 1963-64 third v twelfth; Karsiyaka 28 points listed below Beykoz 27.
- Philadelphia Ukrainian Nationals' cup seasons differ between their club page and the cup list.
- Hapoel Ramat Gan, Hakoah and others: Wikipedia season tables for Israel carry no tie-break text (Hakoah/Hapoel Petah Tikva level on 37).
- Hong Kong has no country slug (omitted from scopes); Curacao/Netherlands Antilles netherlands; Burma myanmar; UAR egypt; Yugoslavia serbia; Czechoslovakia czech-republic; Congo-Leopoldville democratic-republic-of-the-congo.
- Names in match notes are ASCII-folded where typed from the pages; XI names keep accents.
- Only Osei Kofi has a Wikidata birth (Asante Kotoko on the 1963 squads page matches his Wikidata club list); other AFCON 1965 men are 1865 placeholders (no page places a club that Wikidata confirms).

## Gaps
- No XIs printed for any CONCACAF, AFCON 1963, Asian Cup, Asian Games or Olympic group/knockout match; only the Olympic final and the AFCON 1965 final.
- No results beyond finals for US Open Cup/ISL; no dates for ASL. Egypt/Israel/Turkey top-scorer and cup data only as printed. AFCON 1965 and Olympic squads not staged as squads (no squad file for a 1960s season).

## Next
1. Egypt Cup, Ghana FA Cup, Mexican Segunda and Campeon de Campeones 1962-66; clubs Real Republicans, Hakoah Ramat Gan, Tersana, Ismaily.
2. Olympic squads of Hungary/Czechoslovakia (squads pages 19+17 men) and AFCON 1965 squads; Asian Cup 1964 India/Korea squads with births.
3. 1966-67: Asian Games 1970 qualifiers? JSL 1967-68, Turkey 1966-67, Israel 1966-67, Mexico 1966-67.

## Fold (R-181, 2026-12-02)
- `incoming/R-181/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 152 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 38 new, 0 identical, 2 differing, 0 squads unioned
- `text/en/history.json`: 44 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 44 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `gusztav-szepesi-1939` differs from the top-level record (top-level kept, sources/notes merged)
  - people.json: `ferenc-bene-1944` differs from the top-level record (top-level kept, sources/notes merged)
