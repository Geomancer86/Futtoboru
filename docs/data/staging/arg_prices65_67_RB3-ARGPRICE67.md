# RB3-ARGPRICE67: Argentine prices, dues and wages 1965-67 (SEEN-67 R3 + R4)
CSV: `arg_prices65_67_RB3-ARGPRICE67.csv`. Result: most R3 fields NOT FOUND; R4 has only the Panorama 1965 wage anchors, one source.
## What the game holds now (read, not changed)
- `season-1967/.../economy.json` league row (also 1965): startingBalance 829.2857, leagueAdmissionPence 11.0571, friendlyAdmissionPence 8.2929,
  admissionSteps 5.5286..16.5857, subscriptions 110.5714, friendlyGuarantee 165.8571; all `placeholder` (1888 record x 5.625, FX 0.49143);
  the only anchor is the Perfil gate $2,779,660 of Estudiantes-Boca (2 May 1965) / 61,500 = ~45 m$n a head. Squad balance and wage bill (Boca 33,967,000) are placeholders.
## R3 admission, socios, guarantee
- General / platea list price 1965-67: NOT FOUND (AFA Cronicas print gross RECAUDACION only; elgrafico.com.ar 403; Juvenal XIV 403; searches return only modern prices).
- Implied ticket value ~200 m$n (1965): Panorama counts 600 free tickets as ~120,000 m$n and 20-200 tickets as 4,000-40,000 m$n. One article, category unknown, low.
  It is 4x the pack's 45 m$n a head: either platea-weighted or the 45 is a full-ground divisor; do not promote, but do not call 45 sourced either.
- Socios' monthly dues: NOT FOUND. River 60,000 socios (1965, low). AFA free-ticket quota 1% of socios.
- Visiting-side garantia / tour fee: NOT FOUND (RSSSF Santos 1967 trip page prints no money; Pelé/Santos pages blocked or silent).
## R4 wages (m$n, 1965 unless noted, all `low`: Panorama 10/1965 is the one source, read by RP-MON65 and again here)
- Legal annual 33,800 (12 months plus aguinaldo); convenio scale 2,600 a month; few outside the convenio pass 30,000 a month; 20 men above 320,000 a month (Boca, River); ~80 above 1 million a year; prima up to 3 million a season; River/Boca win bonus ~40,000.
- 1967 (Primera Plana 22 Apr 1969, read once): Brandao offer of 16 Dec 1967: salary 250,000, prima 3,000,000 a year, 100,000 away win / 50,000 home win / 25,000 draw, 1.5m Metropolitano, 2m Nacional. A coach, not a player. Boca's 1967 signings added 81 million to its liabilities.
- National scale: minimum wage 14,000 m$n a month at creation (Ley 16.459, 1964); 1965-67 values not found. So the 2,600 convenio figure is a low grade scale, not a living wage.
- AFA/FAA minimum 1965-67: NOT FOUND. The FAA history (Pandolfi) prints 1948 (min Primera 250, max 1,500) and the 1971 strike for the convenio/Estatuto, which sit outside the window; 1 Jul 1969 TV fee minimum 10,000; mid-1970 clubs owed players 110 million.
- Club total wage bill: NOT FOUND for any club.
## Mapping to economy fields
- `friendlyGuarantee`, `subscriptions`, admission steps: no change supported; keep `placeholder`. Ticket ~200 could set an upper step only after a second read.
- wage band: 30,000 typical ceiling, 320,000 top-20 floor, 2,600 floor feed contract min/typical/star (placeholder until a second source).
- `startingBalance` and wage bill: no data (R1 balances need club memorias).
## Gaps and next reads
Hemeroteca La Nacion/Clarin/La Razon 1965-67 (prices, "reparto"), El Gráfico print, Primera Plana 1966-67 issues on magicasruinas, Campano 1966 ILO article, Boletin Oficial minimum-wage decrees, INDEC wage series.
