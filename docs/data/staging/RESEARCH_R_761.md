# R-761 research: FIFA and the national associations of the staged 1900-1914 countries

Branch `ws/R-R-761`, 2026-12-04. `docs/design/GOVERNING_BODIES.md` read from origin/develop (design only); R-730 row shape used.

## Staged countries 1900-01..1913-14 (by script)
season.json editions: England only (football-league, football-league-second, fa-cup, 14 seasons). Squads' clubs (clubs.json country): england 14, scotland 14, austria 4 (from 1901-02), hungary 5 (1901-02), belgium 4 (1903-04), france 6 (1904-05), germany 9 (1905-06), italy 4 (1910-11), netherlands 1 (1912-13 only), plus clubs with no country (14 seasons).

## Output: `proposed/bodies_R-761.json`, 12 rows
fifa, dfb, austrian-football-association, hungarian-football-federation, belgian-football-association, knvb, figc, usfsa, cfi, fff, amateur-football-association, southern-league (1900-1914 changes only; reuses R-730 id, check on fold). Core/R-730 ids for the British associations are not repeated.

## Read (Wikipedia only, via fetch)
FIFA, History of FIFA, German Football Association, Austrian Football Association, Hungarian Football Federation, Royal Belgian Football Association, Royal Dutch Football Association, Italian Football Federation, USFSA, French Football Federation, Comite Francais Interfederal, Amateur Football Association, Southern Football League. No site refused.

## Conflicts kept, not resolved
Germany founding member of FIFA or not (FIFA lead vs History); USFSA left FIFA 1907 vs 1908; CFI founded 23 vs 27 March 1907; Chile 1912 vs 1913 and United States 1913 vs 1914 FIFA admission; Argentina/Chile years.

## Null and why
Seats, majority rules and meeting calendars of every body (not printed); FIFA's relation to the IFAB (1913) not printed on the pages read; Scotland/Wales/Ireland FIFA joining dates not printed; no 1900-1914 powers printed for the continental associations except those listed; KNVB intermediate name and year; AFA FIFA/pre-1907 FA membership. Years stay years (USFSA 1890-11 month only, CFI 1907, USFSA closure 1919). Large pages (FIFA, DFB, FIGC, FFF, Southern League) read only to the first 100000 characters.

## Gaps
Staged countries with no body: Scotland/Wales/Ireland are in R-730; none of the 1900-1914 staged countries lacks a national body now except: Bohemia (CSF) and Galicia/Poland (not staged), and Netherlands has only a 1912-13 squad. Regional/league bodies of the continent (state federations, Hungarian/Austrian leagues) not researched.

## Next ideas
1. FIFA statutes and congress dates 1906-1914 from a free primary text (FIFA history pages, archive.org). 2. IFAB 1913 FIFA seat (Wikipedia IFAB, already R-730 sources). 3. Scottish/Welsh/Irish FIFA join/leave dates (SFA, FAW, IFA pages).

## Fold (R-761, 2026-12-04)
- `incoming/R-761/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/bodies_R-761.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
