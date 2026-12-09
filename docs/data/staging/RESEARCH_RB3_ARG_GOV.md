# RB3-ARG-GOV: AFA governance 1965-72 as printed

Files: `officeholders_afa_1965-72.json` (8 persons, all new ids; develop has no named AFA office holder, the `aafl` offices in `era/bodies.json` are unnamed placeholders), `events_afa_1965-72.json` (10 events, staging event shape, authority `press`, newsOnly), `quotes.md`.
Row confidence in the persons file: sourced / differs / unverified. In events the staging enum is used (verified = sourced, disputed = differs) and the lane label sits in `notes`.

## Found
- Presidents with exact dates (es table, read now plus twice in RES-ARG-GOV): Colombo to 26 Feb 1965; Perette 26 Feb 1965-10 Jul 1966; Suárez 10 Jul 1966-11 Jul 1968; Ramos Ruiz to 4 Jul 1969; Porri to 10 Sep 1969; Ferrari to 16 Nov 1969; Oneto Gaona 17 Nov 1969-7 Jun 1971; D'Onofrio 7 Jun 1971-15 Jan 1973.
- Interventor label: en list labels Suárez (1967) to D'Onofrio; the es AFA text does not; es Suárez page says Onganía called him "para encargarle la intervención de la AFA"; en 1971 page calls D'Onofrio "the 4th interventor". Perette (to Jul 1966) carries no label.
- The coup of 28 Jun 1966 (en Perette page) ends Perette's term 12 days later. 442.perfil prints 1967 for the coup: differs.

## Differs
Suárez end (11 Jul 1968 table/infobox vs "hasta 1967" es text vs en 1967-68); Oneto Gaona start (17 Nov 1969 table vs "en 1971 aterrizó" 442); en "4th interventor" vs five names after Suárez in the table; Colombo start 1956 es vs 1957 en; Perette start 1965 es vs 1966 en.

## The 1967 Metropolitano/Nacional decision: NOT PRINTED
No page read prints a date, a body (Asamblea, Consejo Directivo, Comité Ejecutivo), a resolution text or a vote. Printed: "la reforma establecida por la AFA"; "ideado en 1967 por la AFA"; Suárez "propuso desdoblar los torneos y darle participación a los clubes del Interior" (es Suárez); "creó los campeonatos Nacionales" (442). So the decision is attributed to the interventor's initiative, not to a vote. The event row carries the first Metropolitano day (3 Mar 1967) as the effective date, certainty year.

## Not found (gaps)
- Intervention decree, number, legal basis, reason beyond the quotes above (no page prints one).
- Statute changes 1965-72 and their bodies: none printed (es infobox "Estatuto de 1893" only; 2017/2020 statute is current).
- Delegates per club, club voting, interior representation in the assembly 1965-72: not printed. Only the Consejo Federal / "indirectamente afiliados" frame is printed (via the Nacional pages) and, from a search result only, the current art. 85 and "ad-referéndum de la Asamblea". Under interventors an assembly may not have voted at all: not stated.
- Fixed places in the Nacional from 1970: body and date not printed.

## Dead / refused (not retried)
El Gráfico (Suárez interview 1988, Juvenal ch. XIV, AFA 130 años): 403. es Wikipedia guessed pages 404: Campeonato_de_Primera_División_1967_(Argentina), Torneo_Nacional_1967, Juan_Martín_Oneto_Gaona, Armando_Ramos_Ruiz, Campeonato_de_Primera_División_de_Argentina_de_1967. Clarín datawrapper: footnotes only. No Wikidata used. Web search results were used to find URLs only; the Suárez 1988 interview quotes and D'Onofrio family claims that came only from search snippets are not staged.

## Next
1. Hemeroteca (La Nación / Clarín July 1966, March 1967) for the decree and the format resolution, if reachable.
2. AFA Memoria y Balance 1966-72 or Consejo Federal history page for the interior's seats.
3. Perón-era AFA statute text (1893 statute revisions) to date the Asamblea composition.

## Relation to RES-ARG-GOV / RES-ARG-GOV2 (origin/research)
Read first: `proposed/afa_governance_RES-ARG-GOV.json` (presidents 1966-79) and `afa_electorate_1966_89_RES-ARG-GOV2.json` (1966-69 bodies, membership, votes, term, selection procedure: all "not printed" in AFA Cronicas). This lane does not redo those rows; person ids cite the RES-ARG-GOV table (1966-73 presidents are the same men). New here: 1965-66 (Colombo, Perette), the 1967 format decision search (still not printed), the Consejo Federal frame, the 1970 fixed places, and the 442.perfil / en 1971 "interventor" labels.

## Fold (RB3-ARG-GOV, 2026-12-09)
- `incoming/RB3-ARG-GOV/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/afa_events_1965_72_RB3-ARG-GOV.json`: 11 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/afa_officeholders_1965_72_RB3-ARG-GOV.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): officeholders and events stay proposals (proposed/afa_*_1965_72_RB3-ARG-GOV.json), as RES-ARG-GOV did; nothing enters era/events.json.
