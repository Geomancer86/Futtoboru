# RB3-ARG84SQ: Primera Division 1984 (Metropolitano and Nacional clubs) squads and men

Sister batch of RB3-ARG82SQ (same source family, file shapes and identity rule). The 1984 volume was found, so no fallback was needed.

## Sources read
- **Main source:** historical-lineups.com PDF "Futbol Argentino: Cronicas y Estadisticas, A.F.A. 1a Division 1984"
  (https://www.historical-lineups.com/wp-content/uploads/2019/11/1984.pdf; plain GET, 200, 1.97 MB, 160 pages). Every Nacional and Metropolitano match prints both XIs with full first names and
  surnames (surname in capitals), substitutes as "(NNm. Name)", the bench (SUP.) and the coach (DT).
- Reading: `pdftotext -enc UTF-8` per page, page headers and page numbers removed, all text joined into one stream; each line-up is located from its "SUP.:" back through its three ";" separators to the goalkeeper
  and the club heading (all-caps name + optional "(Town)" + score). **936 line-up blocks, 935 with exactly 11 starters** (see Gaps for the one partial block). `#page=N` is the physical PDF page (form-feed index)
  where the man's text sits (first appearance).
- Clubs: 19 Metropolitano 1984 clubs + the 13 interior clubs of the Nacional = 32 squads. Club ids are those of
  `league_table_1984_argentina-metropolitano_RB3-ARG81R.csv` and `league_table_1984_argentina-nacional-{a..h}_RB3-ARG81R.csv` (unresolved ids `-ar-unresolved` as written there; resolutions by RB3-ARG81CL).

## Counts
32 squads, 796 printed names, **794 distinct men after 2 same-club merges; all 794 new sourced records, 0 reused.**
Ids follow the scheme `<full-name-slug>-<club id>-1984`; unique inside the batch (checked).

## Identity (PM rule of 9 Dec)
No name matching of any kind, no Wikidata. Every printed man is a new record; a man at two clubs in 1984 is two records (club id is in the id).
Spelling merges only inside one club, limited to case/accent and a first-name prefix against the full name, same surname: 2 merges
(counts are starts+substitute appearances of each variant):
- san-lorenzo-de-almagro: "Luis Antonio AMUCHASTEGUI" (31+8) = "Luis AMUCHASTEGUI" (1+0)
- river-plate-buenos-aires: "Julio Jorge OLARTICOECHEA" (27+5) = "Julio OLARTICOECHEA" (1+0)

Each merged record repeats its variants in its notes. Same-surname men with different first names in one club stay two men (e.g. Sergio Adolfo and Dalcio Victor GIOVAGNOLI at Newell's).

## Gaps
- **No births:** the PDF prints none; no Wikidata; all men sit on the 1865 placeholder (country = argentina, nationality not printed). Positions are not staged.
- Bench men who never came on and coaches (DT) are not staged. No `moves` rows. Knockout and final-stage matches of the Nacional are included as printed.
- **One partial block (PDF page 58):** the text layer of Newell's Old Boys in the 1st-fecha match (Racing (Cba.) page layout) holds only its tail, "Jorge REGGIARDO), Gustavo Abel DEZOTTI y Sergio Omar ALMIRON", the head and first eight men are missing from the PDF text. Dezotti and Almiron are counted from it; the cut fragment "Jorge REGGIARDO" (the sub's first name Marcelo is lost) is not staged as a man.
- The same real man appears as separate records in other seasons' batches (dedupe is a later step that needs a linking source).

## Fold (RB3-ARG84SQ, 2026-12-09)
- `incoming/RB3-ARG84SQ/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 756 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1984/squads.json`: 31 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
