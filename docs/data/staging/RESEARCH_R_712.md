# R-712: 1925-26 short clubs, sourced-men deficit, part 2 (D61 Q-5 G1)

Branch ws/R-R-712. Count: `pack_ready.season_report` (sourced, non-placeholder). Before 55/88 clubs with 11+; after (script on a merged copy) 61/88 (27 short). Method of R-708: Wikipedia CirrusSearch infobox regex per club (`years = a-b`, a <= 1925, b >= 1926, same row `clubs = [[Club`), club player lists (Plymouth, Norwich, QPR, Notts, Preston, Forest), then the raw wikitext of each article (lead name, birth, infobox row). Search was rate-limited ("too many regex searches") for most of the later run.

Added (12 new men, 2 reused ids, all confidence unverified, birth as printed, row covers 1925-26 as printed): Wrexham T. P. Griffiths; Wigan Borough W. T. Brandon, George Johnson (reused staged id, same name and birth); Crystal Palace W. G. Harper, Richard Cracknell (1893), J. F. Nixon, Ernest Osborne; Watford Fred Pagnam (reused staged id); Luton William Agnew, S. G. Bedford (1897), Arthur Purdy; Swindon T. W. Adey; Plymouth F. J. Sloan, Frank Cosgrove; Forest John Belton. Correction: Harold Kay (Crewe), printed name equals the staged name: born 1897-04-24, placeholder to unverified.

Not added (listed): a staged short form of the same man at that club, page prints a longer name: Coventry Frederick Herbert, Joseph Rowley, John Edward Bellas; Crewe Eli Fearn Turner; Northampton William Curfield Lockett, Thomas Edmond Jeffs; Luton George Thomas Dennis, Robert Currie Graham (staged placeholders George Dennis, Bob Graham); Preston Robert Crawford; Forest William Potter Thompson; Walsall George Frederick Binks (birth month only), Edwin Groves; Bury Cyril Henry Matthews, Arthur Reuben Gale, Thomas Kay Adamson, Frederick Heap; Leeds Robert Turnbull. Not placed: Harry Lovatt (born circa), Tober Weston (nickname in the printed name), Bill Brown at Coventry (page and search title disagree on the birth year). The Bury/Leeds placeholder corrections of the brief all fail the equal-name rule (printed names are the long forms), so none was written.

Still short (88-club count): Bury 7, Leeds 9, Notts County 6, South Shields 5, Preston 9, Forest 8, Orient 8, Bradford PA 6, Halifax 7, Hartlepools 8, Ashington 9, New Brighton 8, Durham City 7, Rotherham 8, Coventry 5, Accrington 8, Southport 8, Walsall 10, Barrow 3, Swindon 6, Aberdare 4, Northampton 7, Merthyr 10, Watford 9, Norwich 10, Newport 10, QPR 8. Not searched this run: Barrow, Aberdare, Merthyr, Newport, QPR, Norwich (regex search blocked).

## Fold (R-712, 2026-12-04)
- `incoming/R-712/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/squads.json`: 0 new, 0 identical, 0 differing, 8 squads unioned
- No conflicts.
