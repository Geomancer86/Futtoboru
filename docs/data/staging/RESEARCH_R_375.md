# R-375: people for older finals' XIs outside Europe/South America (2010-2023)

Model: Sonnet 5.5. Wikidata through the fetch tool (query.wikidata.org, exact English label, footballer, full club statements `p:P54/ps:P54` filtered by a club keyword, copied by a small model: `unverified`). XIs cut by script from staged event notes; no page was read beyond those.

## Scope found
Events with printed XIs: CAF CL finals 2015, 2017-2022 (both legs where staged), AFC CL finals 2010-2022, CONCACAF CL finals 2014-15 to 2022 (2019-2022 incl.), FIFA Club World Cup finals 2010, 2011, 2012, 2014, 2015, 2017, 2019, 2021 (Feb 2022). Used substitutes and printed unused bench included.
No XIs printed in the staged events (nothing to add): AFCON 2019/2021/2023 finals and semis, Asian Cup 2019/2023, Gold Cup 2011-23 (notes say "line-ups not printed"), CAF CL 2010-14 and 2016, CONCACAF CL 2010-14, Club World Cup finals 2013, 2016, 2018, 2020, 2022, 2023. Retry those from the dedicated final articles.

## Counts
- `people.json`: 499 new men: 287 with a Wikidata birth, 212 `<name>-<club>-1865` placeholders (born 1865-01-01, country of club).
- Men reused from staged/core: 521 name matches (exact name + plausible age, or token subset among the club's squad rows) + 28 ambiguous pairs resolved (club-tagged placeholder first, else the only dated plausible man). 353 printed names were already in the club-season row.
- `seasons/*/squads.json`: 59 club-season rows, 946 new squad entries (calendar year for Asian, North American, Mexican, African clubs as their existing rows; European Club World Cup sides by match date).
- `validate --incoming R-375`: 0 errors. `squad_age_check.py`: 0 implausible; own check of incoming rows (14-45): 0.

## Rules applied
- Labels with two different Wikidata birth dates (e.g. Sabri Raheel, Ahmed El Sheikh, Zhang Linpeng, Sun Xiang, Liu Jian, Ryan Telfer, Alex Bono, Solomon Asante, Boubacar Diarra, Nathan Sinkala, Labinot Haliti, Shannon Cole) were dropped: placeholders. Hazem Emam (Wikidata 1975, Zamalek 2020) not taken: age implausible for the XI man, placeholder.
- Country from his single P27; several citizenships: club country. Edu, Rafinha (two staged namesakes) left as placeholders.
- Not queried (batches of 2-3 men): Barcelona, Liverpool, Real Madrid, River Plate, Tigres: placeholders. Many Wikidata rows lack the club statement: placeholders (e.g. Abdullah Al-Zori, Mukhtar Fallatah, Omar Kharbin).
- Names are typed as the staged notes print them; R-306 notes say diacritics were simplified there, so some R-306 names (USM Alger, Wydad) may lack accents.

## Gaps
- Part (4) Wales and Northern Ireland friendlies 2013-18: not started (time).
- 212 placeholders to retry through Wikipedia player pages; placeholder duplicates of dated twins: run `placeholder_born_dupes.py` after fold.
- Al-Ahli (Saudi) 2012 final men are filed under `al-ahli-saudi-fc`, the 2015 final under `shabab-al-ahli-dubai`.

## Next
1. XIs of the Gold Cup / AFCON / Asian Cup finals, CAF CL 2010-14, CONCACAF CL 2010-14, CWC 2013-23 finals from the dedicated final articles (staged notes have none).
2. Wales and Northern Ireland friendlies 2013-18.
3. Wikipedia births for the 212 placeholders.

## Fold (R-375, 2026-12-03)
- `incoming/R-375/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 499 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2010-11/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2010/squads.json`: 1 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2011-12/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2011/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2012/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2013/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2014-15/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2014/squads.json`: 0 new, 0 identical, 2 differing, 2 squads unioned
- `seasons/2015-16/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2015/squads.json`: 6 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2016/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2017-18/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2017/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2018/squads.json`: 2 new, 0 identical, 4 differing, 4 squads unioned
- `seasons/2019-20/squads.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2019/squads.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2020/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2021-22/squads.json`: 0 new, 0 identical, 1 differing, 1 squads unioned
- `seasons/2021/squads.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/2022/squads.json`: 0 new, 0 identical, 3 differing, 3 squads unioned
- `seasons/2023/squads.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - seasons/2010/squads.json: `seongnam-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2010-11/squads.json: `internazionale-milano` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2011-12/squads.json: `fc-barcelona` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2014/squads.json: `al-hilal-saudi-arabia` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2014/squads.json: `western-sydney-wanderers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2014-15/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2015/squads.json: `river-plate-buenos-aires` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2015-16/squads.json: `fc-barcelona` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2017-18/squads.json: `madrid-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2018/squads.json: `al-ahly` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2018/squads.json: `esperance-de-tunis` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2018/squads.json: `kashima-antlers` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2018/squads.json: `persepolis-fc` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2021-22/squads.json: `chelsea` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2022/squads.json: `al-ahly` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2022/squads.json: `palestra-italia-sao-paulo` differs from the top-level record (top-level kept, sources/notes merged)
  - seasons/2022/squads.json: `wydad-ac` differs from the top-level record (top-level kept, sources/notes merged)
