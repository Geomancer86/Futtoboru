# R-732 research: G2 economy sourcing for 1892-93 and 1893-94 (D61 Q-6)

Branch `ws/R-R-732`, 2026-12-04. Result: no G2 item could be sourced for either season. Nothing was inferred; G2.economy stays 0 for both.

## Per item (printed text, or not found)
- leagueAdmissionPence, both seasons: not found. Only the rule's introduction is printed: Northumbria dissertation (O. White), p. 39: "the League imposed a minimum admission fee, set at six pence, for the first time at its 1890 Annual Meeting" (citing Inglis p. 21); Scambler: "The minimum price of admission for a League match was sixpence", undated. Neither says the rule stood in 1892-93 or 1893-94, and no repeal is printed. Not recorded as a value. Everton's "popular sixpence" (Athletic News 1 Aug 1892; Cricket and Football Field 6 May 1893) is a club tier, not the League rule.
- seasonWageMin / seasonWageMax, 1892-93: not found for League clubs. Only one-club evidence: Everton offer to A. Elliott, "50 pounds down, 2 pounds per week" (Glasgow Evening Post / Dundee Evening Telegraph 22 Nov 1892).
- seasonWageMin / seasonWageMax, 1893-94: not found. Southworth's "3 pounds per week winter and summer" (Cricket and Football Field 2 Sep 1893) is a player's rejected demand; Derby's Sept 1893 proposal of a 4 pounds maximum was not enacted (Spartacus Fwages).
- prizeMoneyPence, both seasons: not found. No page prints that League clubs received prize money, or none, so no 0 is recorded.

Read: bluecorrespondent.co.uk Everton diary (1892-93 Aug-Mar, May; 1893-94 Aug-Dec; mostly first 100k to 300k chars of each month, tails unread), Wikipedia 1892-93 Football League and Professionalism pages (no figures), Spartacus Fwages, Scambler, the Northumbria PDF. Dead and skipped: Trove (bot check), Papers Past (empty page), archive.org search (unrelated hits), bluecorrespondent May 1894 (404).

## Rows
`proposed/economy_R-732.json` holds four evidence rows (one club, or a proposal; item names outside `ITEM_MAP`). economy_build puts such rows in `evidence` only; none feeds a gate field. Nothing in `seasons/` was edited.

## Rebuild
economy_build.py reads only `proposed/economy_R-704.json`. If a later lane stages real league rows (club `league`, item `wage-min`, `wage-max`, `admission`, `prize-money`), the fold must append them to `proposed/economy_R-704.json`, then run `python tools/data/economy_build.py --all`; G2.economy comes from `pack_gate.py`. With the R-732 rows folded in, 1892-93 and 1893-94 league provenance is unchanged, so G2.economy = 0.

## Fold (R-732, 2026-12-04)
- `incoming/R-732/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/economy_R-732.json`: 3 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - proposed/economy_R-732.json: `everton` differs from the top-level record (top-level kept, sources/notes merged)
