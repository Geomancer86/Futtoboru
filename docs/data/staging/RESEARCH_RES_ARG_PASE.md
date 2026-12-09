# RES-ARG-PASE (ARGD-07): the pase, libre, windows, loans, fees, Argentina 1965-72

Files: `proposed/arg_pase_rules_1965_72_RES-ARG-PASE.json` (10 rows), `proposed/arg_transfer_fees_1965_72_RES-ARG-PASE.json` (1 fee row, 11 fee-less movement rows). Currency as printed; nothing inferred.

## Per target
1. **Pase ownership / libre / contract length-ending:** nothing printed for 1965-72. First printed rule is Ley 20.160 (sanctioned 15 Feb 1973, BO 23 Feb 1973): contracts 1-4 years to 31 Dec, club option years, libre if the club fails to register by 1 Feb, right of first refusal with 3x annual pay, 10 percent of any transfer to the player (Arts. 12-14, 17). Read on argentina.gob.ar and justia (verified; the 3x detail read once). FAA page: 1973 Estatuto + convenio 141/73 only. Undated ex-player testimony (TiempoAr) kept as a lead, not a rule.
2. **Transfer periods:** no dates by season. Two scraps: AFA 1968 chronicle p.3, signings impossible during the Nacional; es Wikipedia, Menotti bought in the "mercado invernal de 1965" (AFA 1965 p.2 puts the same pair at Boca before the championship: timing disagreement kept). No "libro de pases" text anywhere.
3. **Loans:** no "prestamo" rule before 1973. Ley 20.160 Art. 15 "cesion temporaria", max one year (the word prestamo is not used).
4. **Fees:** NONE dated 1965-72. Only Gatti 23m pesos + five players (Cronista, year not named, pre-1965; read once). AFA Cronicas 1965/1966/1971 name 11 movements without fees. Matosas/Sanfilippo/Menotti-16m/Bargas-30m are summaries of dead elgrafico pages: not rows. Sivori 1957 already folded.
5. **Nacionalizados / foreign quota:** none. Ley 20.160 has no foreigner article; AFA 1967, 1969, 1970, 1972 chronicles have no pase/transfer text (see RES-ARG-QUOTA2).

## Method and limits
WebFetch only, one request per URL: argentina.gob.ar Ley 20.160, justia, tiempoar, 90min, cronista, en Wikipedia Babington, es Wikipedia Menotti (first 100k chars read; last 88k not read), es Wikipedia FAA, cihf Boletin10, AFA PDFs 1965-72 except 1964 (1965, 1966, 1967, 1968, 1969, 1970, 1971, 1972; text searched with PyMuPDF for pase, transfer, prestamo, contrata, millon, vend, compra, adquir, libro de, cedid, incorpor, refuerz, mercado). "Verified" for PDF rows = two PyMuPDF extractions of the same text layer. Web answers from WebFetch are model-condensed; quotes are short. Not reached: AFA reglamento, Rivello/Pandolfi book, press archives that load. Dead per brief: elgrafico.com.ar (not fetched).

## Fold (RES-ARG-PASE, 2026-12-09)
- `incoming/RES-ARG-PASE/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_pase_rules_1965_72_RES-ARG-PASE.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/arg_transfer_fees_1965_72_RES-ARG-PASE.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
