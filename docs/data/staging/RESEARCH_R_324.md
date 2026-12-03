# R-324: rest of the world 2018-25 follow-up (people, clubs, XIs)

Model: Sonnet 5.5. Every page read through the fetch tool (en.wikipedia.org and query.wikidata.org; a small model summarised each page or copied the SPARQL rows). Nothing from memory.

## Done
1. **XIs for the finals whose staged events had none** (`proposed/staging_corrections.json`, 12 `event` + `notes` rows; each `new` is the old note plus the R-324 line-ups): CONCACAF Champions League 2020, 2021, 2022 (both legs), 2023 (both legs) and Champions Cup 2025; AFC Champions League 2023-24 (both legs) and Elite 2024-25; CAF Champions League 2022-23, 2023-24, 2024-25 (both legs each); plus the MLS Cup 2022 note (the staged XIs were surnames only; full names from the MLS Cup 2022 article). Sources: the dedicated final articles (`2020_CONCACAF_Champions_League_final` ... `2025_CAF_Champions_League_final`, `MLS_Cup_2022`). The articles print team headings above the wrong blocks; assignments by managers, scorers and names are said in each note. The 2022-23 CAF final prints two attendances (infobox vs details); both kept.
2. **People** (`people.json`, 384 records): men of the MLS Cups 2019-25 (XI + substitutes who played) and of the finals above. 214 new men with a Wikidata birth (SPARQL, exact English label, footballer, full club statements `p:P54/ps:P54` filtered to the clubs a page places him at) and country from his single P27 where it maps to one game country; 170 placeholders (1865-01-01, `<name>-<club>-1865`, country of the club) where no Wikidata footballer with that exact label had the club in his list. 62 men were reused from staging by name + the same Wikidata birth (no record written).
3. **Squads** (`seasons/<s>/squads.json`, 504 entries): MLS clubs and Mexican, Asian clubs in calendar-year seasons (2019-2025); Al Ahly, Wydad, Espérance, Sundowns, Pyramids in split seasons (2022-23, 2023-24, 2024-25). Men of the finals only (XI + used substitutes), not full squads.
4. **Clubs** (`clubs.json`, 5 new): Philadelphia Union, Inter Miami CF, Pyramids FC (Al Assiouty Sport 2008-2018), Auckland FC, Wuhan Three Towns (Wuhan Shangwen 2013-2018); 5 grounds (Subaru Park, Chase Stadium, 30 June Stadium, Go Media Stadium, Wuhan Sports Center Stadium); en + es histories for all five. Checked and already staged (not added): Urawa `urawa-red-diamonds`, Yokohama `yokohama-f-marinos`, Al Ain `al-ain-fc`, Al Ahly `al-ahly`, Al-Ahli `al-ahli-saudi-fc`, Pachuca `cf-pachuca`, LA Galaxy `la-galaxy`, Columbus Crew, Shanghai Port, Al-Hilal `al-hilal-saudi-arabia`, Kawasaki, Wydad, Espérance, Sundowns, Ulsan, Pohang, Persepolis, A-League clubs (Melbourne City/Victory, Central Coast, Sydney, Wellington...). New York Red Bulls is staged as `new-york-red-bulls` (name MetroStars).

## Gaps
- **2024 CONCACAF Champions Cup final** (Pachuca 3-0 Columbus): the dedicated article prints no XIs (it links a CONCACAF report not read); Columbus 2024 and Pachuca 2024 squads are not staged for this final.
- 170 placeholder men: Wikidata returned no row with the exact label plus a club in his list (labels that differ from the printed name, missing club statements or one-name players such as Diogo, Kaku, Galeno). Unused substitutes were not researched. Examples to retry through Wikipedia/other-language labels: Mostafa Shobeir, Mohamed Abdelmonem, Hussein El Shahat, Percy Tau (Tau's Wikidata club list holds Mamelodi Sundowns, not Al Ahly: so left as placeholder for the Al Ahly squads), Guido Pizarro (Wikidata 1990-02-26 but no Tigres in his list), Carlos Rodríguez (a staged 1997-01-03 man exists, not reused without a club proof), Jesús Gallardo, Carlos Salcedo.
- Wikidata items with two different birth dates in the copied rows (dropped, so placeholders): Takuya Kida, Andrés Cubas, Wessam Abou Ali, Maxime Chanot, Ismael Tajouri-Shradi, Harrison Afful, Dario Župarić, Yimmi Chará, Christian Ramírez (the Wikidata item with that name is a Club América man born 1978, not the Columbus striker).
- Country: where Wikidata lists several citizenships (Ruidíaz, Zelarayán, Mahrez...), or only "United Kingdom" (Bale, Toney, Elliott, Morgan, Gauld: home nation not read), the country is the club's country and the note says so. Douglas Luiz is staged as `england` (club) while the Tokyo page says Brazil; not changed here.
- Tokyo 2020 gold-medal XIs: all 36 names were already staged with births (R-311 squads); the only same-name pair is Paulinho (several staged ids) - which id the R-311 squad uses was not checked; no new men needed.
- MLS Cup 2019-2021 and 2023-2025 notes already had full names; 2020 and 2021 XIs were matched by name to Wikidata with the club of the final as proof.
- Auckland FC is not a champion of the competitions covered (A-League Men 2024-25 champions Melbourne City; Auckland won the Premiership); added because the brief lists it. Western United and Macarthur were not added.
- The club pages (read in 2026) print events up to 2026 (Nu Stadium, Pyramids 2025-26 title, Wuhan relegation); only noted in the club notes, not used for the 2025-and-earlier events.

## Unsure id pairs
- `Jesús Murillo` (2020 final, Wikidata label) and `Jesús David Murillo` (2023 article) are treated as the same LAFC defender (Wikidata 1994-02-18, LAFC in his list); `Alex Roldan`/`Alex Roldán` (Seattle #16, same article) and `Dénis`/`Denis Bouanga`, `Ahmed Atef`/`Ahmed Atef Otta` likewise.
- `Alfredo Morales` (NYCFC) reused only where a staged man had the same Wikidata birth.

## Next
1. Wikipedia-label / Spanish-label retry for the 170 placeholders; the unused substitutes of the same finals; the 2024 CONCACAF final XIs (CONCACAF report not read).
2. Club records for Western United, Macarthur FC and the other A-League Men 2023-25 finalists without id; Leagues Cup 2023-25 finals.
3. A birth-correction pass for staged 1865 placeholders that now have a dated twin from this batch (`placeholder_born_dupes.py` after the fold).

## Fold (R-324, 2026-12-03)
- `incoming/R-324/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `people.json`: 384 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2019/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2020/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2021/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2022-23/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2022/squads.json`: 1 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/2023-24/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2023/squads.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2024-25/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2024/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2025/squads.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 5 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2022/squads.json: `los-angeles-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2022/squads.json: `pumas-unam` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2022/squads.json: `seattle-sounders-fc` differs from the top-level record (top-level kept, sources/notes merged)
