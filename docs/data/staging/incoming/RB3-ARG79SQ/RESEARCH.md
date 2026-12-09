# RB3-ARG79SQ: Primera Division 1979 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG78SQ (same source family, file shapes and identity rule). The 1979 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1979"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1979.pdf; plain GET, 200, 150 pages). Every Metropolitano and Nacional match prints both XIs with full first names and
  surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: single-column pages, `pdftotext -enc UTF-8`; page headers removed; club heading (name + score) followed by the line-up up to "DT:". **823 line-up blocks parsed, every one with exactly 11 starters** (823 "DT:" marks).
  Two blocks printed on one long text line (Kimberley, Indep. Rivadavia, and the Argentinos Juniors block after the latter) were split by hand-fixed string replaces; stray page numbers inside a line-up were dropped; stray ")" and a trailing " ." removed.
  `#page=N` is the physical PDF page (form-feed index), the page of the man's first line-up.
- Clubs: 20 Metropolitano 1979 clubs + the 12 interior clubs of the Nacional = 32 squads (the 4 relegation-tournament clubs Atlanta, Chacarita, Gimnasia LP, Platense play the Metropolitano only). Club ids are those of
  `league_table_1979_argentina-metropolitano-{a,b}_RB3-ARG77R.csv` and `league_table_1979_argentina-nacional-{a..d}_RB3-ARG77R.csv`; the three `-ar-unresolved` ids use the RB3-ARG77CL resolutions
  (`alianza-juventud-unida-pringles-san-luis` for the PDF's "Juv. Unida Univ. (San Luis)", `atletico-ledesma-libertador-general-san-martin`, `altos-hornos-zapla-palpala`). Those three clubs are staged by RB3-ARG73CL/77CL.

## Counts
32 squads, 830 squad entries = 830 distinct men, **all 830 new sourced records, 0 reused**. 664 ids carry a `-1865-N` suffix because the plain id (or lower suffixes) is already taken by a man in core, packs, staging, research incoming
(RB3-ARG78SQ and the others) or b3/R-RB3-ARG74SQR, or listed in a dedupe file; taken ids were scanned from origin/develop, origin/research and origin/b3/R-RB3-ARG74SQR.

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record (`first-names-surname-1865`, then `-1865-2`, `-3`, ... when that id exists anywhere above). The PDF prints no club-page links, so no id is reused.
A man at two clubs in 1979 is two records. Spelling merges only inside one club, limited to a first-name prefix (or accent difference) against the full name, same surname: 14 merges:
- racing-club-avellaneda: "Gabriel Humberto CALDERON" (30+1) = "Gabriel CALDERON" (1+0)
- racing-club-avellaneda: "Miguel Ángel GIACHELLO" (9+3) = "Miguel Angel GIACHELLO" (1+0)
- quilmes-cricket-club: "Luis César GRANEROS" (10+10) = "Luis GRANEROS" (1+0)
- quilmes-cricket-club: "Luis Antonio ANDREUCHI" (23+0) = "Luis ANDREUCHI" (1+0)
- newells-old-boys: "Héctor Casimiro YAZALDE" (23+0) = "Héctor YAZALDE" (1+0)
- river-plate-buenos-aires: "Norberto Osvaldo ALONSO" (25+0) = "Norberto ALONSO" (1+0)
- gimnasia-y-esgrima-la-plata: "Osvaldo Miguel CERQUEIRO" (13+1) = "Osvaldo CERQUEIRO" (1+0)
- chacarita-juniors: "Pedro SANDOVAL" (7+1) = "Pedro Alberto SANDOVAL" (1+0)
- club-atletico-independiente: "Alejandro Esteban BARBERON" (23+2) = "Alejandro BARBERON" (0+1)
- boca-juniors: "Carlos Roberto SALGUERO" (14+4) = "Carlos SALGUERO" (0+1)
- boca-juniors: "Carlos Damián RANDAZZO" (14+2) = "Carlos RANDAZZO" (1+0)
- all-boys: "Juan Carlos Ángel CHAILE" (11+1) = "Juan Carlos CHAILE" (0+1)
- all-boys: "Mario Antonio BIANCHINI" (6+0) = "Mario BIANCHINI" (1+0)
- kimberley-mar-del-plata: "Ricardo Raúl ALBISBEASCOECHEA" (0+3) = "Ricardo ALBISBEASCOECHEA" (0+1)

Counts in brackets are starts+substitute appearances of each variant. Same-surname men with different first names in one club (e.g. Hugo Ismael and Carlos Zacarias LOPEZ at Union) stay two men.

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. A man at two clubs is two records; the same real man also appears as separate records in the 1965-78 batches (dedupe is a later step that needs a linking source).
- No `moves` rows (no transfer dates printed). Playoff / final-stage matches are included as printed in the volume.

## Next ideas
1. Births from non-Wikidata pages printing a full date. 2. Same method for 1980. 3. Linked-source dedupe across the 1965-79 squad batches.

## Validator
`validate_staging.py --incoming RB3-ARG79SQ --quiet`: see the lane report line (errors expected only as fold-order cross-references to clubs staged by RB3-ARG73CL/77CL).
