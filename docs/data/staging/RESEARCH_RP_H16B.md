# RP-H16B: second read of RP-H16 (52 facts)

`proposed/golden_facts_RP-H16B.json`: the 52 facts with `verified`, `second_read_quote`, fixed club ids (`clubs`; first read kept in `clubs_original`), plus 9 gap facts `H16G-001..009` (single read, `verified: single_read_new`). Quotes are the fetch tool's rendering of exact cells (not guaranteed verbatim; the tool summarises).

## Result
verified 50, differs 2, not re-readable 0.

- differs H16-012: Third Division infobox Promoted lists only "Millwall"; the table marks "Hull City (C, P)" and "Millwall (P)". Both kept.
- differs H16-014: Fourth Division infobox Promoted lists "Colchester United", "Darlington", "Torquay United"; the table rows read show Doncaster (C, P), Darlington (P), Torquay (P) (Colchester's row was not among the rows read). Both kept.
- H16-050 verified for "none relegated" and 34 matches; the "18 teams" part was not returned (not re-read).
- Runners-up (H16-002/004/006/008/020/023): the infobox cell is not printed; position 2 in the final table is the source.

## Gaps filled
- Cup Winners' Cup final 1966: 5 May 1966, Dortmund 2-1 aet Liverpool, Hampden Park (Liverpool season page; CWC page returned no date). H16G-001.
- Celtic v Zurich 1966-67: 28 Sep 1966 Celtic 2-0 (Celtic Park); 5 Oct 1966 Zurich 0-3 Celtic (Letzigrund). H16G-002/003.
- Fairs Cup 1965-66 final legs (played Sept 1966): 14 Sep 1966 Barcelona 0-1 Zaragoza; 21 Sep 1966 Zaragoza 2-4 Barcelona aet; agg 4-3. H16G-004/005 (page `1966_Inter-Cities_Fairs_Cup_final`).
- Clubs: Chivers = Southampton (page text "the club", infobox 1962-68); Irvine = Burnley (infobox); Carone = Velez Sarsfield (infobox). H16G-006/007/008.
- Celtic v Liverpool CWC semi: 14 and 19 Apr 1966 (bonus). H16G-009.

## Gaps not filled
- Airdrieonians promotion 1965-66: only Ayr United carries a promotion note; Airdrie not labelled promoted. Nothing asserted.
- Boca Juniors 1965 coach: the season page names none; `List_of_Boca_Juniors_managers` returned 404 (dead, not retried).
- Biggest wins 1965-66 (English and Scottish): no sentence printed on either season page (English page read to char 100000 of 152387).

## Club ids (develop gamedata)
Manchester City `ardwick` (core lineage per PM instruction; pack `season-1890-91`), Leyton Orient `clapton-orient` (`season-1905-06`), Manchester United `newton-heath` (`season-1889-90`), Morton `greenock-morton` (core), Independiente `club-atletico-independiente` (`season-1965`). All ids in the file exist in some develop `clubs.json`.

## Fold (RP-H16B, 2026-12-08)
- `incoming/RP-H16B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/golden_facts_RP-H16B.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
