# R-714 (D31 fix batch from R-710)

## Hearts 1892-93 squad
- **Tom Chambers (`tom-chambers-1865`): KEEP, no change.** The brief's premise does not hold: londonhearts player page
  (https://londonhearts.com/scores/newplayers/h00296.html) has Tom Chambers b. 25 Dec 1872 Broxburn, Burnley then Hearts
  from 1892, first game 10 Sep 1892, 1892-93: 3 apps, 1893-94: 17. He belongs in both Hearts squads (birth already applied).
- **Robert Gordon (`robert-gordon-1865`): PM INSTRUCTION, remove from Hearts 1892-93 only (keep 1893-94).**
  Source: https://en.wikipedia.org/wiki/Bob_Gordon_(footballer): Middlesbrough Ironopolis 1892-93, Hearts 1891-92 and from
  1893-94; the only 1892-93 Hearts trace is a friendly on 29 May 1893 (londonhearts games/189305291, "first game" marker).
  `staging.py fold` keeps existing players, so edit seasons/1892-93/squads.json by hand:
  club `heart-of-midlothian`, season `1892-93`, remove id `robert-gordon-1865`.
  (His staged birth 1870-07 matches Wikipedia, July 1870.)

## Smellie
- `bob-smellie-1865` v `robert-smellie-1867`: one man, dedupe row `certain` (proposed/dedupe.json; Wikipedia Bob Smellie
  = Robert Smellie, Queen's Park 1885-95, 1890 Scottish Cup winner, the cup final the staged bob-smellie-1865 came from).
  Keep `robert-smellie-1867`. Both are listed in the Queen's Park 1892-93 squad.

## William Sellar birth: LEFT OPEN, both kept
- Staged `william-sellar-1864` born 1864-10 (age at match). Wikipedia/Wikidata: 21 Sep 1866 (stub article).
  national-football-teams.com player/61712: 21 Oct 1864, which supports the staged year-month. No printed source
  decides (article full date v database date); no change.

## Jimmy Millar: RESOLVED, no change
- Staged `jimmy-millar-1871` 1871-02-10 equals Wikipedia (b. 10 Feb 1871 Annbank; Sunderland 1890-96, Rangers 1896-1900)
  and the londonhearts Scotland players-by-birth page (James Millar, Rangers: 10/2/1871). The 1870-03-02 noted in
  RESEARCH_1891-92 was the site's separate "Jimmy Miller" entry; two sources agree on 1871-02-10.

## Fold (R-714, 2026-12-04)
- `incoming/R-714/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/dedupe.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
