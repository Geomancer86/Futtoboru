# R-01b: duplicate-man audit and placeholder births

## Output
- `proposed/dedupe.json`: 13 entries {keep, drop, confidence, sources, squads (where drop appears), notes}; `core: true` on the two core-vs-core pairs
  (jack-devey-1866 -> john-devey-1866; william-gunn-1865 -> billy-gunn-1858: the PM only proposes those). Two entries carry
  `mode: remove-squad-entries-only` (Joe Davies 1864/1870: both ids stay, only the wrong squad entries go).
- `proposed/staging_corrections.json`: 24 men, 73 rows (born, confidence, notes, country for Donnachie). Plain list in the `apply_corrections.py` shape.
- Audit method: throwaway script, same last name + first name equal or diminutive + birth year within 2 over core + staged people (48 pairs, mostly generated
  Halliwell/Smith fillers), plus every "unsure pair" line of RESEARCH_*.md. Sources: Wikipedia, mufcinfo.

## Decided
- certain: Hislop, Devey (core), Clements, Gunn (core), William Locker (the 1891 Cup-final record), Bob Cain, Claude Lambie.
- probable: arthur-locker-1865 (Wikipedia has no Arthur Locker), Jacobs (R-24), Munro and Chevallier-Boutell only if both ids exist (R-24).
- Joe Davies: Wikipedia 1864 man = Druids, Newton Heath to 1890, Wolves 1890-93; 1870 man = Chirk, Everton 1888-89, Ardwick 1891-94. Squads wrong in chirk 1890-91 (1864) and Wolves 1891-92 (1870).

## Not same man, or undecided (nothing proposed)
- Different men: jack-angus-1867 / john-angus-1867 (core note says so); jim-smith-1863 (Sheffield Wednesday only per Wikipedia) / core j-smith-1864 (Derby);
  henry-jackson-1865 is a non-player manager; david-haddow-1867 / -1869 (different dates); william-ingram-1867 / -2 (different dates and clubs);
  bob-brand-1865 (Wikipedia: Hearts 1887-88, Accrington, Sunderland Albion, Derby 1890-91; no Hearts 1891-92) vs bob-brand-1865-2: probably two men, undecided.
- robert-roberts-1866 (WBA 1890-91, b. 1866-08-06 per national-football-teams) vs bob-roberts-1864: Wikipedia's Robert Roberts b. July 1864 Penycae is at Bolton 1885-92
  without a WBA spell, so probably two men; not merged. The Welsh WBA man is unidentified.
- Undecided, no source: jimmy-birket-1868 / james-birket-1866 (South Shore), alex-lang-1865 / sandy-lang-1865, archie-ferguson-1865 / archibald-ferguson-1863,
  will-gibson-1865 / willie-gibson-1865, john-murray-1865 / -2, robert-mcfarlane-1865 / -2 / bob-mcfarlane-1866, fothergill-flores / fothergill-quilmes,
  wilson-flores / wilson-quilmes, william-graham-1865 / willie-graham-1866, walter-place-1865 (two Walter Places, b. 1869 and 1872, both Burnley; page gives no more),
  tom-mcknight-1865 (Wikipedia page title not found).
- The 1888-89 Halliwell/Smith core names are generated fillers; ignored.

## Births not found (page missing, disambiguation only, or no birth)
Sammy Holmes, Billy Dunn, Jimmy Owen, Bobby Smith, George Bateman, Billy Forrester (disambig only; already b. 1869 in staging), Walter Rushton (Wikipedia: no birth),
Charlie Short, Arthur Turner, Fred Allen, Walter Brown, Tom Haydock, Jack Hodgetts, David Robson, Hugh Morris, Joe Baker, Tom McCulloch, Harry Middleton (1870?),
Bob Donaldson, Alan Maxwell, Coombe Hall, John Baird, Harry Davies, Jack Hendry (a b. 1867 Notts County man exists; his page was not read), Archie Kaye. Ernie Watts and
Charlie Partridge searches hit other people. Fetches stayed on en.wikipedia.org.

## Next
1. The disambiguated Wikipedia pages (Jack Hendry b. 1867, Hugh Morris, Tom Haydock, Harry Middleton b. 1870) by their full titles.
2. The ~250 Scottish 1890-92 placeholders (Scottish Football Museum / Wikipedia club season pages).
3. Apply dedupe.json with a tool that rewrites squads and drops the `drop` ids (a tool on the PM side).

## Fold (R-01b, 2026-12-01)
- `incoming/R-01b/` folded into the top-level staging files by `tools/data/fold_incoming.py`; the folder is gone.
- `proposed/dedupe.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 61 new, 0 identical, 12 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/staging_corrections.json: `('person', 'sammy-nicholls-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'tommy-arthern-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'ike-brookes-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jesse-stanley-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'billy-draycott-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'jack-proctor-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'ted-evans-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'john-tunnicliffe-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'roddy-mcleod-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'alfred-geddes-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'len-mudie-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
  - proposed/staging_corrections.json: `('person', 'daniel-spiers-1865', 'born')` differs from the top-level record (top-level kept, sources/notes merged)
