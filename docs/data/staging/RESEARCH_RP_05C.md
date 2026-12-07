# RP-05c: 1965-66 England Division 4 squads by membership (Wikipedia club list pages)

Method as RP-05 / RP-05b: the club's Wikipedia list page prints each man's club years; he is in only when they cover 1965-66 and his own article prints a full birth date and years covering 1965-66. Position only where the list prints GK/FW/FB/HB (DF, MF, CB, ST, W, U and word positions not written). No evidence rows. Reuse of an id only on exact name plus the same full birth date. No Wikidata. People's country as printed on his article (Northern Irish and Irish both written as `ireland`: no northern-ireland value exists in people.json). Most list pages are the "100+ appearances" lists, so squads are thin.

## Clubs done
- darlington: 10 men (10 new, 0 reused), 3 positions. List_of_Darlington_F.C._players (100+ section read). McGeachie list 1964-66, article 1964-67 (kept).
- torquay-united: 7 men (7 new, 0 reused), 2 positions. List_of_Torquay_United_F.C._players.
- colchester-united: 8 men (6 new, 2 reused), 4 positions. List_of_Colchester_United_F.C._players. Left out: Brian Hall (born 1939-03-09; staged brian-hall-1946 is under 10 years apart, listed not staged). Mick Loughton list 1964-68, article infobox 1961-68 (kept).
- tranmere-rovers: 9 men (8 new, 1 reused), 4 positions. List_of_Tranmere_Rovers_F.C._players. Left out: Ken Beamish (list 1965-72, article 1966-72, conflict), Mandy Hill (link title Steve Hill, name mismatch), Johnny King (article title John King, name mismatch). Barrie Martin article prints "1965-????" (kept, list 1965-68).
- luton-town: 10 men (8 new, 2 reused), 0 positions (list prints words). List_of_Luton_Town_F.C._players. Bruce Rioch country written scotland (article says British, Scotland caps).
- chester: 0 men. List_of_Chester_City_F.C._players 404; List_of_Chester_F.C._players is the 2010 club (no 1965 men): generated fill stays.
- notts-county: 2 men (1 new, 1 reused), 0 positions. List_of_Notts_County_F.C._players (only two rows cover 1965-66).
- newport-county: 2 men (2 new, 0 reused), 0 positions. List_of_Newport_County_A.F.C._players. Left out: Ken Morgans (link title Kenny Morgans, name mismatch).
- southport-central: 0 men. List_of_Southport_F.C._players 404: generated fill stays.
- bradford-park-avenue: 1 man (1 new, 0 reused), 0 positions. List_of_Bradford_Park_Avenue_A.F.C._players. Left out: Eric Burns (no article, red link).
- barrow: 0 men. List_of_Barrow_A.F.C._players 404: generated fill stays.
- stockport-county: 0 men. List_of_Stockport_County_F.C._players 404: generated fill stays.
- crewe-alexandra: 11 men (10 new, 1 reused), 7 positions. List_of_Crewe_Alexandra_F.C._players. Left out: Johnny King (born 1932-08-09; staged johnny-king-1926 is 6 years apart, listed not staged), Kevin McHale (list 1958-70, article 1967-70, conflict). Wheatley article prints no end year (kept).
- halifax-town: 3 men (3 new, 0 reused), 1 position. List_of_Halifax_Town_A.F.C._players.
- barnsley: 0 men. List_of_Barnsley_F.C._players 404: generated fill stays.
- aldershot: 0 men. List_of_Aldershot_F.C._players 404: generated fill stays.
- hartlepools-united: 0 men. List_of_Hartlepool_United_F.C._players 404: generated fill stays.
- burslem-port-vale: 15 men (13 new, 2 reused), 8 positions. List_of_Port_Vale_F.C._players (read to 200000 chars, 16 cap reached). Left out: John Ritchie (born 1944-04-10; staged john-ritchie-1941 is 3 years apart, listed not staged), Port Vale men later on the page not read.
- chesterfield-fc: 2 men (2 new, 0 reused), 0 positions. List_of_Chesterfield_F.C._players. Left out: Dave Blakey (article prints two birth days, 22 and 29 August 1929), Gerry Sears (no article).
- rochdale: 4 men (4 new, 0 reused), 2 positions. List_of_Rochdale_A.F.C._players. Left out: David Storf (article prints two birth dates), Brian Taylor (born 1942-06-29; brian-taylor-1937 staged in this batch is 5 years apart, listed not staged).
- lincoln-city: 7 men (7 new, 0 reused), 2 positions. List_of_Lincoln_City_F.C._players. Left out: Roger Holmes (article prints no Lincoln years). Jim Grummett Jr. staged as Jim Grummett.
- bradford-city: 6 men (5 new, 1 reused), 0 positions. List_of_Bradford_City_A.F.C._players (first 100000 chars only).
- wrexham: 4 men (2 new, 2 reused), 1 position. List_of_Wrexham_A.F.C._players (first 100000 chars only).

## Same-name rule (PM)
A same-name staged record 10+ years apart is a different man (new id); under 10 years is listed and not staged (Brian Hall, Johnny King, John Ritchie, Brian Taylor above).

## Not reached
None: all 23 clubs visited (7 have no list page or no usable men, so generated fill stays: chester, southport-central, barrow, stockport-county, barnsley, aldershot, hartlepools-united).


## PM at fold (2026-12-07)
Dropped Barrie Martin and Barrie Wheatley: their articles print a start year but no end year, so they do not show club years covering 1965-66 (the method needs both). Re-add from a page that prints the span.

## Fold (RP-05c, 2026-12-07)
- `incoming/RP-05c/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 86 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/positions_RP-05c.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1965-66/squads.json`: 16 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - people.json: `albert-broadbent-1934` differs from the top-level record (top-level kept, sources/notes merged)
