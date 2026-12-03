# R-393: club-gap scan before 1960, part 2 (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. English/Spanish/German Wikipedia club pages read through the fetch tool's small summariser, so every figure is a page summary. No new matches or people. Page titles were taken from links on the event's source page (the link table of each source page was asked of the fetch tool), never guessed. Checked before writing: `tools/data/remaining_clubs.py` / staged + core clubs and `origin/develop` (which holds the folded R-392).

## Unsure pairs decided
- **Hespanha = Jabaquara** (`jabaquara-atletico-clube-santos`): the Jabaquara page prints founding 15 Nov 1914 as Hespanha Foot Ball Club and the rename to Jabaquara in 1942. Correction row adds nameHistory (1914, 1942). The R-135 note (tables print Hespanha 1941-42, Jabaquara from 1943) fits a rename during 1942.
- **Sportivo del Norte = Colegiales (Argentina)**: the Colegiales page prints Libertarios Unidos 1908, Sportivo del Norte 1919, Colegiales 1925 (a rename, no merger); the 1923 Primera table links the label to this club. New record `club-atletico-colegiales-argentina` (not the Paraguayan `colegiales-lambare`).
- **Evergreen United = Cork Celtic**: the Cork Celtic page prints "originally Evergreen United", renamed 1959. R-392 wrote `cork-celtic` first (with the Evergreen note); R-393 wrote none. No founding year is printed for Evergreen, so no nameHistory row for it.
- **Over Wanderers = Winsford United**: Winsford page prints founded 1883 as Over Wanderers. New record `winsford-united`.
- **Crusaders (1890-91)**: the 1890-91 FA Cup page links the Crusaders first-round tie to Brentwood F.C. (1877), i.e. the staged `crusaders` (not the 1859 club). Correction row replaces the "inference" note. The Brentwood page itself prints no 1890-91 tie, only the 1889 and 1892-93 ties.

## Written (32 clubs, 11 grounds)
winsford-united, club-atletico-colegiales-argentina, dorogi-fc, gorton-villa, nantwich-town, whitburn-fc-england, gateshead-ner, whitby-town, tennis-borussia-berlin, sportivo-dock-sud, club-san-fernando, boca-alumni, old-wykehamists, beeston-fc-nottinghamshire, psim-yogyakarta, psm-makassar, belper-town, matlock-town, old-st-pauls, gimnastico-futbol-club-valencia, petone-fc, waterside-karori, dalhousie-athletic-club, calcutta-customs-club, breslauer-sc-08, hyderabad-city-police-fc, 1-fc-lok-stendal, club-union-callao, sc-westfalia-herne, sportivo-villa-urquiza, new-bedford-whalers, once-deportivo-de-manizales. Each with en + es history; grounds only where the page prints one.

## Name = staged club under another form (no new record)
Koninklijke HFC = `hfc-haarlem` (the champions page links HFC to the HFC Haarlem article); CDNA Sofia = `cska-sofia` (link target PFC CSKA Sofia); São Christóvão = `sao-cristovao-rio` (target São Cristóvão de Futebol e Regatas); Llanelly = `llanelli`; Persibaya Surabaya = `persebaya-surabaya` (link target Persebaya Surabaya); Wacker Halle = `hallescher-fc` (link target Hallescher FC); Frem = `boldklubben-frem`; Welshpool = `welshpool-town`; Preston NE = `preston-north-end`; Scarborough, La Chaux-de-Fonds already written by R-392; Cork Celtic by R-392. SV Amateure / Amateure: the staged `fk-austria-wien` has name Wiener Amateur-SV (not checked on a page, so not asserted).

## Red links or no link on the source page (no record)
Velocitas (CVV Velocitas, red link), Titania Stettin (red link), Uruguay Onward (red link), Lusitano (Paulista 1915-16 pages: no link), Kilnhurst, Southwick, Folkestone, Hunts County, Brierley Hill Alliance, Old Foresters, Hillsborough (no link on the 1889-90 qualifying page, other pages not read), Argentino del Sud (no link on the 1923 page), Wuppertaler SV (unlinked), Wad Madani (the Sudan Cup page only links Al Ahli / Al-Ittihad of Wad Madani: the label is ambiguous), London Welsh and Old Malvernians (the Home Championship pages name no club links), Dulwich Hamlet (no link found on the Home Championship and Spain results pages), Royal Irish Rifles / Highland Light Infantry (regiments on the IFA Shield pages, not clubs written), Amílcar (the Sudamericano page links the man Amílcar Barbuy, not a club), Notts Forest (short form of Nottingham Forest), Notts Olympic, Attercliffe, Schorne College, Great Bridge Unity, Norwich CEYMS (link targets are known, pages not read).

## Gaps (not read)
Link target known, page not read for time: Notts Olympic F.C., Attercliffe F.C., Schorne College F.C., Great Bridge Unity F.C., Norwich CEYMS F.C., Léopards Douala (page read: no founding date, no colours; honours league 1972-74 only, so not written). Still without a link source: FC Wien, SV Amateure, FC Locarno, Santarém, Salgótarjáni Bányász, LFLS Kaunas, Cervena Hviezda Bratislava, Cantonal Neuchatel, Simmering (not on the Challenge Cup page), Cholín (the Copa del Rey 1928 source page returned 404 in English), Benrath, PSV Chemnitz, Real Fortuna. Page limits: Dorogi FC read to 100,000 of 115,767 characters, Tennis Borussia to 100,000 of 105,229, PSM Makassar to 100,000 of 211,692.

## Next
1. Read the five English cup-qualifier pages above and the FA Cup qualifying pages of 1891-92 (Hunts County, Brierley Hill Alliance) for their link targets.
2. Resolve the single-link names with the Austria (SV Amateure, FC Wien, Simmering) and Swiss (Locarno, Cantonal Neuchatel) league pages.
3. New Bedford Whalers I/II/III as separate ids if a season-level use needs it.

## Fold (R-393, 2026-12-03)
- `incoming/R-393/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 10 new, 0 identical, 1 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 32 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - grounds.json: `mommsenstadion-berlin` differs from the top-level record (top-level kept, sources/notes merged)
