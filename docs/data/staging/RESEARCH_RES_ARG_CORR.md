# RES-ARG-CORR: event kinds in Argentine football governance (D89)

**Rule (D89, WS PM):** club + year examples are STAGING-ONLY reference. They sit in `staging_only_examples` (never
`examples`), each object has `"staging_only": true`, and a promotion step must skip them. Game data gets only the kinds,
eras and sources: corruption in the game is fiction, tied to no real club or person. No person is named anywhere in
this batch; kinds with no published decision carry no club example.

Rows: `proposed/arg_governance_event_kinds_RES-ARG-CORR.json` (20 kinds). Every fact read twice (second request for the
exact line) unless `verified` says otherwise; quotes are ASCII-folded (accents dropped), a personal name in a printed line
is shown as `[persona]`. `first_year` = first year in the sources read, not a claim of the historical first.

## Kinds per era
- **1967-72:** ineligible player -> match awarded (1968); abandoned match awarded (1970); remaining minutes played (1970);
  points deduction, reason not printed (1970, 1971); withdrawal + walkover (1971); bribery attempt -> 14-point deduction
  (1971 Primera B, printed as "alleged"). Context: 1967 first judicial use of "barrabrava".
- **1978 era:** matches "later awarded" with no printed reason (three lines, 1978 Nacional).
- **1986 era:** doping -> match awarded 0-1 (1986/87); abandoned match completed months later (1986/87). Described form:
  diverted club funds, late 1980s-1990s (no published decision, no club).
- **1990s-2000s:** club bankruptcy (quiebra, trustee closure 1999); trust law "Ley de Fideicomiso" (2000; law number not
  printed); private management (gerenciamiento, 2000-2008). Described barra forms: club funding, ticket resale, parking,
  extortion (1980s-90s, no club); illicit-association prosecution.
- **2013 onward:** league-wide away-fan ban (body not printed). Continental (CONMEBOL): disqualification after a fan
  attack (2015); fine US$400,000 + two games behind closed doors + final moved abroad (2018). Association level: tied
  presidential election in the assembly (Dec 2015, ballot envelope with two ballots); FIFA intervention with a
  normalisation committee, elections in 2017.
- **Excluded:** the es AFA page's 2025-26 items (a federal investigation with raids, a sponsor's audit demand, a charity
  match funds dispute) concern living people and have no published decision: not rows.

## Disagreements and gaps
- 1971 Nueva Chicago: arg71 prints the 14-point deduction with no reason; arg2-71 gives "alleged bribery attempt". Kept both.
- The deciding body (AFA tribunal) is printed for none of the domestic rows: `body` says "not printed", never inferred.
- Dead (404, not retried, no variants): es `Violencia_en_el_fútbol_de_Argentina`, es `Ley_23.184`. es `Sociedad_anónima_deportiva`
  answered but covers Spain only. en `Racing_Club_de_Avellaneda` first 100k chars had nothing; not pursued.
- Not found yet: AFA Tribunal de Disciplina rulings with printed article numbers, stadium closures by the AFA, the 1985/1993
  violence laws (page dead), AFA/state interventions of clubs (the 1966-74 AFA intervention is in RES-ARG-GOV, not re-read here).
- Governance context: RES-ARG-GOV lives on `origin/ws/R-RES-ARG-GOV` (incoming/RES-ARG-GOV/RESEARCH.md), not on `research`.

## Fold (RES-ARG-CORR, 2026-12-09)
- `incoming/RES-ARG-CORR/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/arg_governance_event_kinds_RES-ARG-CORR.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
