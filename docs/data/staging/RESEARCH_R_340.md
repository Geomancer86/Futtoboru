# R-340: 2026 World Cup squad clubs, club records and squad rows

Model: Sonnet 5.5. Every page read through the fetch tool (en.wikipedia.org club pages, one de.wikipedia page for Cosmos Koblenz; a small model summarises each page, so everything is `unverified`; items a reading did not print are marked "not printed"). No new matches. `python tools/data/staging.py validate --incoming R-340` -> 0 errors.

## Counts (incoming/R-340)
- `clubs.json` 73 new clubs, `grounds.json` 64 new grounds (capacity and opening year only where printed), `text/en/history.json` and `text/es/history.json` 73 club entries each (hook + 2 short paragraphs, nothing beyond the page).
- `seasons/2026/squads.json` 85 club rows with 132 men: new men from the R-330 person notes (club printed on the squads page) plus the reused men found by a second pass through the "2026 FIFA World Cup squads" wikitext (action=raw, four 100,000-character windows; names matched to staged men by name and exact birth date, 140 of 142 matched; the 2 unmatched are the two Dibba men, below). No person created.

## Alias check (accent-insensitive on id, name, fullName, nameHistory, staged + core)
- Already staged under the same club, no new record: Gaziantep -> `gaziantep-fk`; Estrela Amadora -> `cf-estrela-da-amadora-sad` (my record dropped); Como `como-1907`, Telstar `sc-telstar`, Tatran Prešov `fc-tatran-presov`, Machida Zelvia `machida-zelvia`, Gil Vicente `gil-vicente-fc`, Union Berlin `1-fc-union-berlin`, Torreense `sport-clube-uniao-torreense`, Elche `elche-cf`, RS Berkane `renaissance-sportive-de-berkane` (R-337), Corinthians `sport-club-corinthians-paulista` and Shabab Al Ahli `shabab-al-ahli-dubai` (men now identified), plus the R-335 pairs (rows extended). Castellón and CD Castellón (two printed spellings) -> `cd-castellon`.
- Not mapped, kept as separate records on purpose: `fc-den-bosch` (the staged `bvv-den-bosch` is BVV, the club the page says FC Den Bosch succeeded), `fc-barcelona-atletic` (the reserve side, not `fc-barcelona`), `fc-dynamo-makhachkala` (not `fc-anzhi-makhachkala`), `san-diego-fc` (not `san-diego-sockers`), `miami-fc` (not `inter-miami-cf`), `fc-dallas` (not `dallas-tornado`), `ael-larissa-fc` (AEL (GRE); not `ael-limassol`, Cyprus), `fc-nizhny-novgorod` (not `fc-lokomotiv-nizhny-novgorod`).
- Left unmapped, no record, no row (R-335 reasons stand, no page proves a match): Estudiantes (ARG) (La Plata or Buenos Aires not printed), Talleres (ARG) (Córdoba or Remedios de Escalada not printed; the Córdoba page was read but the squads page does not say which), FCSB (ROU) (disputed with `steaua-bucuresti`), Red Bull Bragantino (BRA) (the page calls Clube Atlético Bragantino, staged as `clube-atletico-bragantino`, its predecessor and "effectively a new club"; not merged), Dibba (UAE) x2 (Mohanad Ali, `mohanad-ali-2000`, and Abdulla Abdullaev, `abdulla-abdullaev-1997`: the page printed only "Dibba", and Dibba Al-Hisn and Dibba Al-Fujairah are two clubs; a Dibba Al-Hisn record is staged as `dibba-al-hisn-sc` without a squad row).
- Clubs remaining without an id: 5 of the 89 (Dibba, Estudiantes, FCSB, Red Bull Bragantino, Talleres), 4 clubs by name plus the Dibba pair.
- Pouso Alegre (`pouso-alegre-fc`) and Al-Kholood (`al-kholood-club`) are staged (R-337 gaps closed); neither has a 2026 World Cup squad man.

## Gaps
- The squads-page readings are summaries; they surfaced the men listed in the rows. A man whose club label the summary dropped, or whose club label differs (e.g. a spelling the filter did not include), is missing. Per-club counts match R-330 for the Qatari, Jordanian, Iraqi and Uzbek clubs checked (Al-Hussein 7, Al-Duhail 7, Al-Karma 4, Al-Wakrah 4, Nasaf 3, Neftchi 3); Al-Ahli (KSA) 9 in R-330's count, 8 now placed (Majrashi, Ibanez, Demiral, Al-Buraikan, Al-Johani, Mahrez, Mendy, Toney) - one man still unplaced.
- Ground rows: Gangwon, Kifisia, Mazatlán have none (the pages print no usable capacity or conflict). Capacities that conflict on a page are noted in the club note.
- Siwelele FC: the page says it was formed after SuperSport United was bought; it is staged as its own record because no SuperSport United record is staged (no name or alias match).
- Nashville SC: the reading printed "Supporters' Shield 2026" and an Eastern Conference 2026 title; kept only in the note as unverified.
- Mazatlán: dissolved 25 April 2026 as printed; the Monarcas Morelia franchise origin is noted; no Monarcas record matched.
- Pages read only to character 100,000: Al-Duhail, FC Dallas, Nasaf, Neftchi Fergana, Gangwon, Gaziantep, Astana, El Paso, Albirex, Atlanta, Cincinnati, Miami FC, Terengganu, Den Bosch, VVV, Barcelona B, Port, Nashville, San Diego, Frosinone, Austin, Charlotte, Juárez and more; their notes say so.

## Next
1. R-340B: the one missing Al-Ahli man and any men the summary missed (re-read the squads page by team with a different filter per window); a second source for the Dibba pair (Dibba Al-Hisn v Dibba Al-Fujairah).
2. Grounds with conflicting printed capacity (Gaziantep, Kifisia, Nizhny Novgorod) from the stadium pages; coordinates for the 64 new grounds.
3. The club-to-man link for the 2026 squads of clubs staged earlier whose rows hold only some men (R-335's 21 rows).

## Fold (R-340, 2026-12-03)
- `incoming/R-340/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 72 new, 0 identical, 1 differing, 0 squads unioned
- `grounds.json`: 63 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/2026/squads.json`: 81 new, 0 identical, 4 differing, 2 squads unioned
- `text/en/history.json`: 72 new, 0 identical, 1 differing, 0 squads unioned
- `text/es/history.json`: 72 new, 0 identical, 1 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `fc-astana` differs from the top-level record (top-level kept, sources/notes merged)
  - grounds.json: `astana-arena` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `afc-bournemouth` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `al-ahli-saudi-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `machida-zelvia` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2026/squads.json: `sport-club-corinthians-paulista` differs from the top-level record (top-level kept, sources/notes merged)
  - text/en/history.json: club `fc-astana` differs (the longer text kept, sources unioned)
  - text/es/history.json: club `fc-astana` differs (the longer text kept, sources unioned)
