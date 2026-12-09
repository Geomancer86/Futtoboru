# RB3-ARG-ASKS10B: Liga Santafesina 1965-68 and linesmen rule dates

## Answers
1. **Liga Santafesina 1965-68 members: NOT FOUND.** No page reached prints a club list for 1965-68. `regional_members_liga-santafesina_1965-68.csv` is header-only on purpose (copying 1969's list would be inference). ARG67-18 stays blocked on a source. What is printed: champions 1965 "Unión (Reserva)", 1966 "Unión (Reserva)", 1967 "Unión II", 1968 "Colón II" (es Wikipedia, which has no annexes before 1969). Colón was promoted to the AFA first division in 1965 and Unión in 1966 (El Litoral; first Colón-Unión top-flight clasico 30 Apr 1967, Aire de Santa Fe), so both sides ran reserve teams in the Liga. El Litoral (Colón San Justo, 1970 article) names the circuit's clubs "durante aquellos años": Unión, Colón, Gimnasia, Atenas de Santo Tomé, Ciclón Racing, Sportivo Guadalupe, Ferrocarril Santa Fe, Sunchales, Chacarita (not season-specific).
2. **AFA linesmen 1930-72: no date found, `unverified`.** No AFA or Colegio de Árbitros rule reached; only the ASKS10 1922 interior chronicle (own linesman per club). The 1950-07-01 placeholder has no source.
3. **Scotland: no league rule found** (only Scottish Cup ties, 5 May 1920, one read, ASKS10). **England all-league-matches date: not found** (only 1898-99 for important games, ASKS10; 1891 umpires became linesmen, now also read on Sheffield Home of Football).

## Sources tried
- es.wikipedia Liga Santafesina de Fútbol (first 100k chars read: champions table, 2025 club table only).
- El Litoral "Santa Fe 1966, año de ascenso" (read: no league list); other El Litoral hits seen as search snippets only.
- sheffieldhomeoffootball.org referee history (read). kenaston.org Referee page: HTTP 500. es Wikipedia Colegio de Árbitros AFA: guessed URL, 404, not retried.
- Searches on AFA/Colegio de Árbitros linesmen, Scottish League neutral linesmen, Football League neutral linesmen: nothing usable.

## Gaps and next ideas
- Liga Santafesina 1965-68: El Litoral hemeroteca, the Liga's own history, club books (Ciclón Racing, Atenas, Sportivo Guadalupe), "Unión II"/"Colón II" reserve histories. The 1969 annex list could be a labelled placeholder proxy only if WS accepts it.
- AFA linesmen: mine the historical-lineups.com annual PDFs for printed linesmen names, AFA statutes, Iwanczuk 1992.
- Scotland/England: SFL minutes, British Newspaper Archive, Football League handbooks.

## Fold (RB3-ARG-ASKS10B, 2026-12-09)
- `incoming/RB3-ARG-ASKS10B/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/linesmen_neutral_dates_RB3-ARG-ASKS10B.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): null result: kept as a record (header-only CSV and the not-found linesmen rows as a proposal).
