# RES-ARG-PRESS-V: second reads of the Argentine press 1965-72

Method: WebFetch + WebSearch only, one request per step; no curl, no Wikidata. Dead and not retried: en La_Razón_(Argentina), en Noticias_Gráficas, en La_Capital_(Rosario) (404); es.hispanopedia.com Noticias_Gráficas (bot check); elgrafico.com.ar first-issue page (403); webacademicos.udesa.edu.ar ficha 402 (503). en Clarín_(newspaper) is a disambiguation page (used Clarín_(Argentine_newspaper)).
Per-fact value, quote, source1, source2 and status are in `proposed/arg_press_verify_RES-ARG-PRESS-V.json`. Page text is data.

## Results
- El Gráfico: founded 1919-05-30 verified (en+es first read; the paper's own site only as a search snippet); weekly, exclusively sports; print ended Jan 2018.
- Clarín: 1945-08-28 verified (es+en). en adds "highest sold Argentine newspaper in 1965" and a 1969 split into topic supplements; no sports supplement named.
- La Nación: 1870-01-04 verified (es+en). No sports section named in en.
- La Razón: 1905-03-01 verified (es+en; en page is La_Razón_(Buenos_Aires)). Closed 2017-12-29 (en) agrees with the proposed json; the RESEARCH note "1905-1986" is not supported. No sports text.
- La Prensa: 1869-10-18 verified. Expropriated April 1951, returned 1956 (en), agrees with first read.
- Noticias Gráficas: 1931, one read only (search snippet of an es mirror); end date and 1965-72 existence NOT established.
- La Capital (Rosario): 1867-11-15 verified against the paper's own anniversary page; still published. "Ovación" appears only as present-day articles.
- La Voz del Interior 1904-03-15, La Gaceta 1912-08-04, Los Andes 1882-10-20: verified (es first read + en). No sports coverage in any en page.
- Crónica: founded 1963-07-29 verified (en + Cadena 3). Daily, morning/evening/night editions (en only). Shuttered 1975, reopened 1977 (outside window). Sports pages unnamed.
- Buenos Aires Herald: founded 1876-09-15 (en; BA Times month only). Closing DIFFERS, both kept: en last edition 28 July 2017, daily ended 26 Oct 2016; BA Times shuttered 31 July 2017 and one passage says Oct 2017. Daily status 1965-72 not stated by either page.
- The Standard: closed 1959 (en), so it did not exist in 1965. Second source (udesa archive 1861-05-01 to 1959-02-05) only as a search snippet; its fetch gave 503.

## Gaps
No 1965-72 sports section names or frequencies for any daily; no en page carries them.

## Fold (RES-ARG-PRESS-V, 2026-12-09)
- `incoming/RES-ARG-PRESS-V/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_press_verify_RES-ARG-PRESS-V.json`: 39 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
