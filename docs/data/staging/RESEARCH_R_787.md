# R-787 (CAREER-R): club secretaries 1888-1900

Staging only. Sources fetched: Wikipedia articles (one per man), Spartacus Educational (Sudell), the Woolwich Arsenal history blog (Bradshaw). Dead: uptheclarets.com (403). A PDF (HSLC Mason) came back as unreadable binary; the Warwick thesis (Carter 2002) exceeded the fetch size limit. Search summaries were used only to find URLs.

## Result
- `secretaries_R-787.json`: 20 rows, 16 men, 15 clubs (Aston Villa 2, Bolton 2, Newton Heath, Everton, Stoke, Wolves, West Brom 2, Walsall, Small Heath 2, Nottingham Forest, Sheffield Wednesday, Burnley 2, Sunderland, Preston, Celtic).
- `secretary_moves_R-787.json`: 9 moves (Watson x2, Brettell x2, Bradshaw, Albut, Ford, Lockett, Bentley). All unverified, Wikipedia-printed.
- `secretary_wages_R-787.json`: 2 rows: Aston Villa 1886 "Salary £100 per annum" (advert for a manager); West Bromwich Albion "annual salary of £50" (Louis Ford, paid secretary 1890-1892, no single year printed).
- Rule on approaching another club's official: none printed on any page fetched (Wikipedia Football League page read to 100,000 characters only). Not found; do not invent one. Poaching rules in the sources concern players (the 1885 professionalism rules), not officials.
- Not staged (search summary only, no fetched page): Everton secretary £156 and trainer £96 (1892), Newcastle William Watt £140 plus a house, Celtic financial secretary £20. The 1892 and 1893 Everton meeting pages that were fetched print no secretary pay.

## Backgrounds as printed (20 rows)
| key | rows | men |
|---|---|---|
| clerk (existing) | 1 | Ramsay (clerk in a brass foundry) |
| schoolmaster (existing) | 1 | Addenbrooke (teacher, St Luke's School) |
| tradesman (existing) | 3 | Albut (candy salesman), Jones x2 (scale manufacturer) |
| old-player (existing) | 0 | no man's printed pre-post job is "player"; Ramsay, Molyneux, Brettell, Maley played but the pages give their jobs |
| gentleman-amateur (existing) | 0 | none printed |
| journalist (NEW) | 2 | Bentley (accountant/tax collector, then Athletic News editor), Brettell (Liverpool Mercury reporter; also teacher) |
| works-manager (NEW) | 1 | Sudell (mill/factory manager) |
| surveyor (NEW) | 1 | Rinder (Birmingham Corporation surveyor, financial secretary) |
| businessman (NEW) | 2 | Ford x2 (his honorary 1887-90 row carries null) |
| none printed (null) | 9 | Molyneux, Lockett, Ford (1887-90 row), Radford, Dickinson, Bradshaw x2, Watson, Maley |

## Mapping onto backgrounds.json (placeholders)
- clerk: now sourced by one case (Ramsay); Bentley's accountant/tax-collector years are a second clerk-type but his later career is journalism.
- schoolmaster: sourced by Addenbrooke (Wolves, paid from 1885) and arguably Brettell.
- tradesman: sourced by Albut and Alf Jones.
- old-player and gentleman-amateur: no sourced case found; stay placeholder.
- Suggested new keys if CAREER-07 wants them: journalist, works-manager (or fold into tradesman), surveyor/professional, businessman. All counts are tiny (Wikipedia only); the numeric trait values stay placeholder (D30): no page prints skills or reputations.
- Network keys ("lancashire", "scotland-west") are not sourced by anything here.

## Gaps and cautions
- Many pages give a role label by navbox only; the Wikipedia article of Ramsay, Addenbrooke, Radford and Lockett disagree internally on years; both values are kept in notes.
- Tom Watson, Molyneux, Lockett: no job outside football printed. Wages are almost unprinted on the Wikipedia pages; a next batch needs the Liverpool Mercury/Athletic News via bluecorrespondent.co.uk or playupliverpool.com season pages (club balance sheets printing "secretary's salary").
- Maley: uses the core id willie-maley-1868 (it cites the same Wikipedia article); no new people record, not merged with the staged `william-maley-1865` placeholder (name only).

## Next batch ideas
1. Balance sheets/AGM reports (bluecorrespondent, playupliverpool) for secretary salaries 1889-1899 per club.
2. Secretary Alliance clubs and Scottish clubs (Rangers' William Wilton, Hearts, Dundee) with a source other than Wikipedia.
3. FA Council minutes / League rules 1888-1900 on approaching officials (archive.org public-domain annuals).

## Fold (R-787, 2026-12-05)
- `incoming/R-787/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `people.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
