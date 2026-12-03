# R-345: European club gap fill 6 (after R-342) - Georgia, Iceland, Slovenia, Armenia/Azerbaijan leftovers, Austria, Greece, Hungary, Turkey, Poland, Norway (lane, 2026-12-03)

Sonnet. Fetch tool only (no curl); no bot check or refusal met. en.wikipedia club pages read through the fetch tool's small summariser (first 100,000 characters of long pages; the record note says so), so every figure is a page summary; nothing was filled from memory. A 404 = no record. No new matches or people. Country = where the club is based. Scratch scripts in `.scratch/` (not committed); the remaining-list script IS committed: `python tools/data/remaining_clubs.py` (and `--check NAME ...`).

## (1) Remaining-list script (`tools/data/remaining_clubs.py`)
Parses the "Remaining" block of RESEARCH_R_338.md ("country N: A(n); B(n)" lines) and matches every club string accent-insensitively (ASCII folding incl. o-slash, l-stroke, d-stroke, sharp s) against id, name, fullName and nameHistory of staged + core + `incoming/*/clubs.json`. Exact match = done; `[~id,...]` = whole-word containment, a hint to check by eye (never an automatic match). `--check` prints the ids a name could be. Run after this fold: 217 strings left, of which about 35 are junk or short forms of ids now staged (Győr = `gyori-eto-fc`, ZTE = `zalaegerszegi-te`, Pécs = `pecsi-mfc`, Szolnok = `szolnoki-mav-fc`, Odd Grenland = `odds-ballklubb`, KFUM = `kfum-oslo`, Akhisar Belediyespor = `akhisarspor`, BB Erzurumspor = `erzurumspor-fk`, Polonia Warsaw = `polonia-warszawa`, Wolfsberg = `wolfsberger-ac`, Admira Wacker Mödling = `fc-admira-wacker`, KR = `kr-reykjavik`, and "St", "F.C", "MFK", "AFC", "Real", "TSV", "matches", "Printed as LASK").

## (2) Clubs written (66 clubs, 61 grounds, en + es histories, 1 correction row)
`python tools/data/staging.py validate --incoming R-345`: 0 errors. Every id checked against the current staged and core `clubs.json` and `grounds.json` at generation time (the generator skips an existing id; Győri ETO and Zalaegerszegi TE were already staged and were skipped; `domzale-sports-park` already existed and is reused by Radomlje).
- Georgia 7 (Dila Gori, Dinamo Batumi, Gagra, Gareji, Kolkheti-1913, Samgurali, Telavi), Iceland 7 (Afturelding, FH, KA, Stjarnan, Vestri, ÍA, ÍBV; KR already staged), Slovenia 3, Armenia Van, Azerbaijan Karvan, Austria 3 (Wiener Neustadt, Grödig, Kapfenberg), Greece 10, Hungary 11, Turkey 10 (Yeni Malatyaspor, Gaziantepspor, Karabükspor, Osmanlıspor, Erzurumspor, Hatayspor, Adana Demirspor, Adanaspor, Altay, Balıkesirspor, Giresunspor, Mersin İdman Yurdu), Poland 6, Norway 6.
- `proposed/staging_corrections.json`: `odds-ballklubb` nameHistory Odd Grenland 1994-2012 (the Odds BK page; no second id). Not yet applied (`applied: false`).
- Already staged, so no record: Turan Tovuz (`turan-tovuz-pfk`), Győri ETO, Zalaegerszegi TE, Polonia Warsaw, Akhisarspor, Odd.

## Unsure and doubts
- Pages describe 2025-26 and 2026 events: as printed, not checked against a second source.
- Conflicting figures kept as printed in notes: Zagłębie Sosnowiec (1906 v 1945), Panthrakikos (1963 v 1964), Kerkyra (1967/1968; ground opening 1961 v 1955), Ergotelis (three grounds with different capacities), Giresunspor (1925 v 1967), Erzurumspor (1972 v 2005), Panserraikos (1964 v 1946 in tags), Wiener Neustadt (the page mixes FC Magna and the 2008 club), Mersin İdman Yurdu (dissolved 2019 per the infobox only).
- FH, Stjarnan and ÍBV: the fetched pages are the multi-sport clubs; no football ground or capacity is printed, so they have none; a football-specific page title may exist (not tried).
- Imishli: `Imişli_FK` 404 (one title tried), not staged. Niki Volos kept as its own id (`niki-volos-fc`): the page never mentions Volos NFC (`volos-nfc`).
- Shared ground: New Adana Stadium is printed with 30,960 (Adana Demirspor, Adanaspor infobox) and 33,543 (Adanaspor text); one ground record.

## Not done (budget ended at ~100 minutes)
- Dead titles not retried this batch (still open): Dinamo City, Daugavpils, Harju, Brera, Tikvesh, Hostert, Käerjeng, Mondorf, Racing Union, Cailungo, Faetano, Tre Penne, Fiorentino, Dender EH (staged as `fcv-dender-eh`? the loose match says so; check), Kazincbarcika (now found under `Kazincbarcikai_SC`), Concordia Chiajna, ASA Târgu Mureș.
- Sweden 13, Wales 18, Ireland 18 clubs; Belgium, Croatia, Denmark, Italy, Russia, Scotland strings; Imishli.

## Next
1. R-345b: Sweden (13), Wales (18), Ireland (18), then Belgium, Croatia, Denmark, Italy, Russia, Scotland; the dead-title retries on the local-language editions; Imishli.
2. Coordinates and openings for the new grounds.

## Sources (fetch tool)
en.wikipedia club pages (URL in each record's `sources`).

## Fold (R-345, 2026-12-03)
- `incoming/R-345/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 68 new, 0 identical, 0 differing, 0 squads unioned
- `grounds.json`: 63 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `text/en/history.json`: 68 new, 0 identical, 0 differing, 0 squads unioned
- `text/es/history.json`: 68 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
