# RP-31: T1 money anchors 1965-66 (England, Scotland, Argentina)

File: `proposed/economy_1965_RP-31.json` = `{"rows": [], "anchors": [41 rows]}`. No club row: no club balance or wage bill printed for 1964-66 was found (the club `rows` list is empty on purpose).

Main source: Report of the Committee on Football (Chester Report, HMSO 1968), archive.org OCR text (digits can be garbled; marked unverified). Others: en Wikipedia "1965-66 Football League" (per-club average gates), red11.org (Manchester United prices), Perfil (one Argentine gate). Nothing converted; years other than 1965-66 are in the `year` field and the note.

## Anchors per country
- England 33: wages 1964 by division (all players and first team, 1963/1961 in the note); Haynes 100 a week (1961); maximum wage 20 (1960); admission (Man Utd 1965-66 in decimal pence as converted by the source; league-wide 3s 1960, 4s 6d/5s 1967); total League attendance 1965-66 27.2 million; per-club extremes by division 1965-66; division gross profit/loss 1963-66; accumulated positions 1966; pools 1959 and 1966-67; tax 1965-66.
- Scotland 7: First/Second Division receipts and expenses 1965-66, attendance total, pools 1966-67, late-1960s pay bands.
- Argentina 1: one gate (2 May 1965, $2.779.660).

## Gaps
- No 1965-66 wage figure at all (Chester stops at 1964); no typical/top wage printed for 1965.
- No league-wide 1965-66 admission minimum; no division-average attendance for 1965-66 (only per-club and 1966-67 averages); no 1965-66 pools figure (1966-67 only).
- No individual English or Scottish club balance or wage bill: Chester prints only divisional sums. A Port Vale loss of 29,696 for 1965-66 turned up only on a secondary wiki mirror and was not used.
- Scotland: no admission prices, no per-division 1965-66 attendance.
- Argentina: no wages, ticket prices, socio dues or club balances found (es Wikipedia and El Gráfico pages gave none or refused: El Gráfico 403). Needs a newspaper or club-history source.
- Dead: englishfootballleaguetables.co.uk (403); Fulham timeline page returned empty.


## PM at fold (2026-12-06)
Dropped the two anchors that rested on search snippets only (Johnny Haynes £100 a week, 1961; the £20 maximum wage, 1960): staging takes only figures read on a fetched page. Re-add them from a fetched source.

## Fold (RP-31, 2026-12-06)
- `incoming/RP-31/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/economy_1965_RP-31.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
