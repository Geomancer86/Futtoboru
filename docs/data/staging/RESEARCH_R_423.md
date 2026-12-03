# R-423 (1888-93 FACTS, D57): real match officials, 1888-89 to 1892-93

Output: `proposed/officials_real_1888-93.json` (136 official records, 116 match rows folded into them). One record per official **as printed**:
name and town/club exactly as the page prints them; spelling variants and surname-only mentions stay separate records
(`sameSurnamePrinted` lists the records that were NOT merged: e.g. "Jope", "W.H.Jope", "W. H. Jope (Wednesbury)"). No strictness/eye (D30).
Every match entry carries date, home, away, competition, role (referee / umpire / linesman), source URL, and the printed variants in `printedNote`/`matchNote`.

## Sources
- Blue Correspondent monthly pages, 1888-89 Sep to 1892-93 Apr (every month except May/June, fetch tool, 100,000-character chunks). They transcribe the
  papers for **Everton's matches only**, so every count below is a floor: Everton League and Cup matches. 1891-92 Dec onward and 1892-93 Mar/Apr were read in full chunks;
  the 1891-92 Sep/Oct pages were read in full too and print few officials.
- Wikipedia FA Cup final pages 1889-1893 (referee only; umpires/linesmen not printed except 1893 via the Blue Correspondent).
- Not reached: Wikipedia season/club-season pages and club history sites print no officials for League matches; no non-Everton League match has a staged referee.
- Method caveat: the fetch tool returns a model summary of each chunk, not the raw text. Names are as that summary quoted them; OCR-like forms
  ("Mclntyre", "Famworth", "Grump") are kept. Treat all as `unverified`.

## Matches with a known referee (League / FA Cup, Everton matches, as staged)
| Season | League | FA Cup (ties + final) | with referee | with umpires/linesmen |
|---|---|---|---|---|
| 1888-89 | 19 | 1 (final) | 20 | 12 |
| 1889-90 | 19 | 3 (2 Everton ties + final) | 22 | 9 |
| 1890-91 | 15 | 2 (1 tie + final) | 17 | 4 |
| 1891-92 | 16 | 3 (2 Everton Burnley ties + final) | 19 | 3 |
| 1892-93 | 27 | 8 (7 Everton Cup ties incl. semi-final and replays, plus the final) | 35 | 4 |
Umpires: 1888-90 are printed in the Mercury/Courier with side markers "(e)" (Everton) and other letters; 1891-92 on only linesmen (Burnley 13 Feb 1892, Notts County, Geary) appear.
Only the 1893 final, the 1893 semi-finals and a few League matches print linesmen with towns.

## Excluded or flagged (competition not printed or disputed)
- Burnley v Everton 14 Dec 1889 (fog), Sheffield United v Everton 10 Dec 1889 (Beardshaw), Sheffield Wednesday v Everton 2 Feb 1891 (Clegg; Tomlinson, Muscroft): competition not printed, flagged `competition-not-printed`, not counted.
- Sheffield United v Everton 6 Oct 1890 (J.C. Clegg; Stringer, W. Sugg): the extraction said League; Sheffield United were not League members then, so left out until checked.
- Everton v Sheffield United 5 Sep 1892 (Lythgoe): League per Mercury/Echo, "friendly" per Courier; and 26 Apr 1893 (Lythgoe, column only). Both flagged.
- Date conflicts kept as printed: Newton Heath v Everton 1892-93 (printed 26 Sep, 3 Oct, 19 Oct, same referee Norris: one row), Bolton v Everton (29 Oct vs 5 Nov 1892, Lewis).
- Reports of 1892-93 December page that print 1903 dates (J. Adams, F. Kirkham) are outside the period and were dropped; "Mr. Roche" for an "Everton v Burton Swifts" preview (no such League match) was dropped.
- "Mr. Gough", "R.P. Gregson", "Mr. Lythgoe", "Mr. Brownlow (Halliwell)" etc. in friendlies, Liverpool local cups, Combination, Lancashire Cup: not staged (outside League/FA Cup).

## Gaps
- No referee found for the other clubs' League matches; the Blue Correspondent has none. Only Everton matches. Football League 1888-93 match-by-match officials need a source (British Newspaper Archive, not free).
- Umpires are mostly "Berry (e)"-style surname-only; never matched to full names.
- Full-name looks (e.g. J. C. Clegg, C. J. Hughes, Francis Marindin as FA officials) are already in `proposed/officials.json` (people ids); not matched here.

## Next
1. Wikipedia/RSSSF-style semi-final and quarter-final officials, if any free page prints them.
2. Re-read the Blue Correspondent May pages and 1892-93 Dec/Jan chunks for Cup replays missed by the summaries.
3. Cross-check the date of every "date-from-report" row against `league_1889-91_reference.json` etc.

## Fold (R-423, 2026-12-03)
- `incoming/R-423/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/officials_real_1888-93.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
