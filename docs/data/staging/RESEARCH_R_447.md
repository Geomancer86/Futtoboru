# R-447 (PACK A, D56/D57): first leagues 1893-98, final tables

Branch `ws/R-R-447`, 2026-12-03. Sources: English Wikipedia season pages (fetch tool; the Dutch and Argentine tables cite RSSSF), nl Wikipedia (Rapiditas). No dead site was touched.

## Already staged (checked by id and grep, not repeated)
Argentine tables 1893-97, Belgian First Division tables 1895-96 to 1897-98, Dutch champions 1893-98 (champion events only), Swiss 1897-98 results (no table exists: single-elimination groups), Scottish and Irish tables (R-417).

## Staged
- `era/events.json` (7 table events, every row checked in code: P = W+D+L, 2 points a win, wins = losses, goals for = goals against; all pass, no printed adjustments):
  - Dutch Eerste Klasse West 1893-94, 1894-95, 1895-96, 1896-97, 1897-98; Eerste Klasse East 1897-98 (3 clubs, 4 matches each).
  - Argentine Primera Division 1898 (Lomas and Lobos level on 20; playoff already staged).
  - Season-placeholder dates for the Dutch ones, as the earlier Dutch events; 1898 table dated 11 Sep 1898 (replay day, printed).
- `clubs.json`: 4 new clubs (Rapiditas Rotterdam, founded 10 May 1887 and dissolved 30 June 1906 as printed by nl Wikipedia; Victoria Rotterdam, Celeritas, Go Ahead Wageningen with no founding printed) and Vitesse Arnhem updated with the printed founding 14 May 1892 (fold lists it as differing from the minimal staged record).
- Linked, not created: rap-amsterdam, hvv-den-haag, hbs-craeyenhout, sparta-rotterdam, koninklijke-hfc, hfc-haarlem, pw-enschede, and the Argentine ids lomas-athletic, lobos-athletic-club, belgrano-athletic-club, lanus-athletic-club, united-banks, palermo-athletic-club, banfield-athletic-club.

## Unsure id pairs
- 1897-98 West prints "HFC Haarlem", earlier years "Koninklijke HFC"; staged `hfc-haarlem` (1889) and `koninklijke-hfc` (1879) are distinct records and the page does not say which is meant. Used hfc-haarlem for 1897-98 as printed, flagged in the note.
- Go Ahead Wageningen is not go-ahead-deventer (1902). PW linked to pw-enschede as the staged record says; unchecked.

## Gaps
- Dutch 1892-93 table (outside 1893-94 start; unequal matches, page calls it unofficial) not staged; Dutch 1893-98 East divisions before 1897-98 not printed.
- Swiss: no table exists for 1897-98 (knockout groups). Denmark: the KBU page prints no championship or table for 1893-98 (only foundings of Frederiksberg Boldklub 1885 and Olympia 1900, outside range). Germany: Berlin championship page 404; no regional tables fetched.
- Dutch pages print no dates; Victoria Rotterdam, Celeritas, Go Ahead Wageningen nl pages were 404 at the tried titles.

## Next
1. Dutch club histories (Victoria Rotterdam, Celeritas, Go Ahead Wageningen, RC en VV) via RSSSF/nl Wikipedia correct titles; settle Koninklijke HFC vs HFC Haarlem in the champions list.
2. German regional championships 1893-98 (Berlin, Hamburg-Altona, Southern Germany) from de Wikipedia season pages.
3. Danish KBU Copenhagen championship tables from da Wikipedia.

## Fold (R-447, 2026-12-03)
- `incoming/R-447/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `vitesse-arnhem` differs from the top-level record (top-level kept, sources/notes merged)
