# R-704: money by season 1888-1899 (D61 Q-5 gate deficit, G2)

Branch `ws/R-R-704` @ 67e63df4, 2026-12-04. The lane committed only its data file; these notes are the PM's summary of its report.

- `proposed/economy_R-704.json`: 23 rows, every sum as printed (£sd), with season, club and source. All `unverified`: the fetch tool returned page summaries, so the quotes are the summariser's.
- Per season: 1888-89 2 (Bootle wage offer to Holt), 1889-90 5 (Groves £3 a week, Everton season tickets 12s 6d / £1 1s, member subscription 15s), 1891-92 4 (Everton wages), 1892-93 2 (Everton League admission 1s, balance £1,967), 1893-94 3 (Stewart Preston→Everton £25, Groves WBA→Villa £100, FA Cup final receipts 1894 £1,189), 1894-95 3, 1895-96 2 (Foulke £3 a week), 1897-98 1, 1898-99 1; none for 1890-91, 1896-97, 1899-1900.
- Sources: bluecorrespondent.co.uk (transcribed Liverpool and Athletic News pieces) 19 rows; Wikipedia (Willie Groves) 1; gottfriedfuchs blog 2 (no primary source cited, low confidence); Spartacus Educational 1 (secondary).
- No League prize money, and no League-wide wage or admission figure, was found: `economy_build.py` holds these rows as evidence only and sets no league value.
- Ids `fa-cup-final` and `unspecified` and the guessed `hibernian` are not confirmed club records; several item names (season-ticket, transfer-fee, club-balance, gate-receipts, cup-final-receipts) are outside the tool's map. Review before promotion. The 1892-93 Everton accounts may overlap R-418.
- Dead or refused: Papers Past (403), Open Book Publishers snippets (405); several bluecorrespondent season-end pages sit under other months.

## Fold (PM, 2026-12-04)
- The lane wrote the file outside `proposed/`; it was placed directly at `proposed/economy_R-704.json` (23 rows) instead of `staging.py fold`, which would key id-less rows by club.
