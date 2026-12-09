# R-534: PACK C start state 1905-06, sourced men per Football League club

Branch `ws/R-R-534`, 2026-12-04. Sonnet lane. Participants: 40 clubs of the Wikipedia "1905-06 Football League" page (20 + 20).

## Sources (fetch tool, free)
- lfchistory.net Liverpool 1905-06 league game pages 4246-4283 (38 pages): opposition XI for the 19 First Division opponents (two XIs each). Team labels swap on some pages (4259, 4274 label Liverpool's XI as the opponent): Liverpool's XI was recognised by its players. Left out: initials-only (J Kelly, A Gaskell, RE Rutherford), nickname-only forenames (Jock Rutherford, Tot Hedley, Jackery Jones), "John Love Jones", Steve Bloomer (printed at Middlesbrough 4275 and Derby; one man, kept at Derby only), Willie Layton (printed for Wednesday and Wolves; kept at Wednesday).
- Wikidata SPARQL full P54 statements (`p:P54/ps:P54`, club label, start year <= 1905 and end year >= 1906, births from Wikidata, -01-01 read as year only) for 19 Second Division clubs; skipped: two-birth items (John Tait Robertson, James Swarbrick, Joe Cottle), no-birth blanks used as 1865 only when also printed elsewhere, nickname Soldier Wilson, initials W. Edwards/W. Jones.
- Wikipedia: 1905-06 Leeds City season page (scorer names) plus the player articles Fred Parnell, Harry Singleton, Jack Lavery, Thomas Drain, Bob Watson (career tables 1905-1908 etc.); Fred Bisby (Grimsby 1905-1907).
- bounder.friardale.co.uk Chelsea 1905-06 match results (https://www.bounder.friardale.co.uk/Results/1905.htm): both XIs of every Chelsea match with full first names; the 19 Second Division opposition XIs used for the short clubs (not Chelsea's own men).
- theoszone.com line-up Chesterfield Town v Clapton Orient, 27 Jan 1906 (both XIs).
- No page: Wikipedia 1905-06 season pages for Stockport, Barnsley, West Brom, Clapton Orient, Burnley, Chesterfield, Glossop, Grimsby, Burton United, Gainsborough (404). Lists of Chesterfield / Grimsby / West Brom players (100+ apps) add only Fred Bisby.

## Result: sourced men (confidence not placeholder) in the staged 1905-06 squad, before -> after
ardwick 15->20; aston-villa 28->30; barnsley 0->16; blackburn-rovers 10->17; blackpool 10->12; bolton-wanderers 3->14; bradford-city 7->15; bristol-city 13->13; burnley 9->15; burslem-port-vale 22->22; burton-united 0->15; bury 7->16; chelsea 14->14; chesterfield-town 0->11; clapton-orient 0->24; derby-county 9->19; everton 11->19; gainsborough-trinity 0->13; glossop-north-end 0->11; grimsby-town 3->19; hull-city 12->12; leeds-city 2->11; leicester-fosse 4->11; lincoln-city 8->16; liverpool 20->20; middlesbrough 8->18; newcastle-united 13->22; newton-heath 25->25; nottingham-forest 4->16; notts-county 2->12; preston-north-end 4->15; royal-arsenal 9->22; sheffield-united 8->18; sheffield-wednesday 16->19; small-heath 23->26; stockport-county 0->17; stoke 21->21; sunderland 7->19; west-bromwich-albion 1->14; wolverhampton-wanderers 4->15;

All 40 participants now have >= 11. Minimum 11 (Chesterfield Town, Glossop North End, Leeds City, Leicester Fosse). Not touched: Hull City 12, Chelsea 14, Bristol City 13, Blackpool 12 -> 12, Port Vale 22, Newton Heath 25, Liverpool 20, Stoke 21.

## Rules and cautions
- Men from lfchistory/friardale/theoszone carry the 1865 placeholder birth and England as an unsourced default; Wikidata/Wikipedia men carry the printed birth. Short forms (Billy, Jack, Bob) as printed, never merged with the long form by guess.
- Where a page prints a long form and Wikidata (or an earlier staged man of that club, 1888-1915 squads) already holds the same surname with a different forename form, the page's man was left out rather than duplicated: stockport-county: Robert Suart ~ Bob Suart; stockport-county: Sam Dodd ~ George Dodd; stockport-county: Walter Roberts ~ Billy Roberts; barnsley: Thomas Thorpe ~ Tommy Thorpe; barnsley: Michael Donagher ~ Mike Donagher; barnsley: Joseph Ryalls ~ Joe Ryalls; barnsley: George Beech ~ Jack Beech; barnsley: Alexander Hellewell ~ Alec Hellewell; gainsborough-trinity: William Jenkinson ~ Thomas Jenkinson/Bill Jenkinson; glossop-north-end: John Eastham ~ Jack Eastham; glossop-north-end: Jack Cuffe ~ John Cuffe; glossop-north-end: William Orr ~ Willie Orr; glossop-north-end: Thomas Callaghan ~ Tommy Callaghan; glossop-north-end: William Cameron ~ Kilty Cameron; glossop-north-end: Joe Irvine ~ Joseph Irvine; chesterfield-town: William Banner ~ Billy Banner; chesterfield-town: Jimmy Haig ~ James Haig; burton-united: Alf Aston ~ Charlie Aston/Charlie Aston/Alfred Aston; burton-united: Charles Axcell ~ Charlie Axcell; grimsby-town: Frederick Coles ~ Gordon Coles; west-bromwich-albion: Freddie Haycock ~ Fred Haycock; west-bromwich-albion: Jimmy Williams ~ Billy Williams; leicester-fosse: William Oakes ~ Bill Oakes; leicester-fosse: William Morgan ~ Billy Morgan; leicester-fosse: Jimmy Blessington ~ James Blessington; leicester-fosse: Archibald Hubbard ~ Archie Hubbard; leicester-fosse: Albert Hodgkinson ~ Bert Hodgkinson. These are probably the same men (dedupe candidates), never merged here.
- Reuse: exact full name already in that club's staged/core squads (1888-1915) keeps its id; two same-name staged men at one club (John Dick, Irvine Thornley, Andrew Davidson, Ernest Needham) go to a club-suffixed id. `proposed/staging_corrections.json` lifts placeholder -> unverified for reused placeholder men printed at the club; `old` checked by script against people.json.
- Squads are partial (one game per opponent home and away); Second Division clubs rely on Chelsea's two games plus Wikidata spans.

## Next
1. Chesterfield, Glossop, Leeds, Leicester sit at 11: more Second Division line-ups (theoszone.com line-ups for Clapton Orient, other club archives).
2. Wikidata births for the 1865-placeholder men; Jimmy McLean (Preston, printed in 4277) also has an Orient 1905-06 Wikidata span (left out of Orient).

## Fold (R-534, 2026-12-04)
- `incoming/R-534/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 225 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 15 new, 1 identical, 1 differing, 0 squads unioned
- `seasons/1905-06/squads.json`: 7 new, 0 identical, 27 differing, 26 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'joe-bache-1865', 'confidence', '"unverified"')` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `royal-arsenal` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `blackburn-rovers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `aston-villa` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `sunderland` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `small-heath` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `sheffield-wednesday` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `nottingham-forest` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `ardwick` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `bury` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `middlesbrough` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `preston-north-end` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `wolverhampton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `notts-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `bolton-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `west-bromwich-albion` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `leeds-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `grimsby-town` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `leicester-fosse` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `bradford-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `lincoln-city` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `burnley` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1905-06/squads.json: `blackpool` differs from the top-level record (top-level kept, sources/notes merged)
