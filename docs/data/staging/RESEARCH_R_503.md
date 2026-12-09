# R-503: Pack B start state 1898-99, sourced men per Football League club

Branch `ws/R-R-503`, 2026-12-04. Sonnet lane.

## Sources (all free, fetched with the fetch tool)
- **lfchistory.net game pages** (Liverpool 1898-99 First Division matches, ids 4606-4639, 33 pages): the *opposition* XI with names as printed (first name or short form + surname, e.g. "Billy Foulke"); initial-only entries (R Davies, WH Davies, P McKay, TA Miller, E Johnson) skipped. Covers the 17 other First Division clubs, two XIs each. The page text is unreliable on team labels: the Liverpool XI was recognised by Raisbeck/Dunlop/Goldie and the other list taken as the opponent. Skipped as doubtful: Jack Cox (printed in both XIs at Derby), Hugh Morgan (printed for Bolton and Sunderland as well as Liverpool), Jimmy Chalmers at Sunderland, "Jocky Wright" (nickname), "Walter Place jnr".
- **Wikidata P54 full statements** (`p:P54/ps:P54`, club label match, start year <= 1898 and end year >= 1899) for the Second Division clubs and Arsenal/Newton Heath/Port Vale; births from Wikidata, English Wikipedia article cited. Year-only spans (start Jan 1 of a year) cover the season starting that year. Hugh Robertson (Lincoln, Wikidata birth 1801) skipped as a data error; Herbert Lyon (two Wikidata items for one club) and Bob Donaldson (two items, 1868 and 1871) skipped as ambiguous.
- **Wikipedia**: "1898-99 Aston Villa season" (debutants named in the text: Leigh, Wilkes, Haggart, Bedingfield, Templeton, Gaudie); "List of Lincoln City / Leicester City / Grimsby Town / Luton Town F.C. players" (100+ apps tables with career years only); Rupert Cawthorne (Darwen 1898-99); 1898-99 Blackpool season page (7 staged placeholders lifted).
- No page: Wikipedia 1898-99 season pages for Everton, Sunderland, Notts County, Leicester Fosse, Barnsley, Walsall, Grimsby, Darwen, Glossop, Lincoln, Burton Swifts, Luton (404); Arsenal and Newton Heath pages exist but print no squad (surname scorers only). List of Walsall and Barnsley players: 404. national-football-teams.com not used (bot check, brief).

## Result (sourced = confidence not `placeholder`, men in the staged 1898-99 squad, before -> after)
See the table the lane reported; clubs still short after this batch: Walsall 3, Darwen 3, Burton Swifts 3, Loughborough 3, Glossop North End 4, Barnsley 4, Arsenal 6, Luton Town 7, Grimsby Town 7, Leicester Fosse 8, Gainsborough Trinity 9, New Brighton Tower 10. All other participants have 11+.

## Cautions
- New men from lfchistory carry the 1865 placeholder birth and the club country (England) as an unsourced default; names such as "Billy" and "Tom" are as printed, no full forename inferred.
- Existing staged/core men are reused only where the same first name and surname already sit in a staged or core squad of the same club (a different year at the same club); a Wikidata birth that differs from a reused placeholder (e.g. Harry Bailey 1870, Leicester) is not applied here.
- `proposed/staging_corrections.json` lifts `placeholder` -> `unverified` only (Blackpool page, plus reused placeholders printed in a cited line-up); `old` checked by script against staging people.json.

## Next
1. Second Division line-ups need a source with names: the Newton Heath/Man City/Small Heath/Port Vale/Blackpool/Burton club sites; Glossop North End history, Barnsley (Oakwell archive), Walsall (Saddlers archive), Darwen (Darwen FC history), Loughborough (Leicestershire Football Archive PDFs, surnames only).
2. Wikidata births for the placeholder men reused from earlier seasons.

## Fold (R-503, 2026-12-04)
- `incoming/R-503/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 146 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1898-99/squads.json`: 27 new, 0 identical, 5 differing, 4 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/1898-99/squads.json: `sheffield-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `newcastle-united` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `stoke` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `derby-county` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/1898-99/squads.json: `blackpool` differs from the top-level record (top-level kept, sources/notes merged)
