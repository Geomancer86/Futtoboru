# Research plan (D42): the staging pack, batch by batch

The driver for the continuous research track. The WORKSTATION PM keeps **three research lanes running at all
times** (D43: lanes 1-2 take the queue in order, lane 3 works R-16 → R-17 → R-18, then joins the queue), takes the next `todo` batch from the queue, merges each result, folds it and pushes, then starts the next.
Any new or restarted session resumes from this file (see "Resume"). Only the PM edits this file.

## The loop (PM)
1. Pick the first `todo` batch; set it `running` with branch `ws/R-<id>` and today's date; push.
2. Launch a Sonnet lane in a worktree with the **lane brief** below (prompt = brief + the batch row). Three at a time,
   never two batches that write the same `incoming/` folder.
3. On hand-back: `git merge --no-ff origin/ws/R-<id>` on develop → `python tools/data/fold_incoming.py <id>` → `python tools/data/apply_corrections.py` →
   `python tools/data/validate_staging.py --quiet` (0 errors) → `python tools/data/staging_status.py` →
   commit, push, set the batch `merged` with its numbers in one line, start the next batch at once.
4. Add new batches found by lanes (their "next" lines) to the end of the queue. Glance at Jenkins once per few merges.
5. A batch that hits its source ceiling is `merged` with its gaps listed. Never retry the same dead sources, and never
   get around a bot check or paywall.

## Resume (after a restart, a crash or a new session)
1. `git fetch origin`; read this file and the bottom of `docs/log/WORKSTATION.md`.
2. For each `running` batch: if `origin/ws/R-<id>` has commits not in develop, merge + fold as in step 3 (lanes push
   after every sub-batch, so partial work survives) and relaunch the lane for the remainder with "continue from
   your branch"; if the branch is missing, relaunch the batch from scratch.
3. Recreate the watchdog cron (session-only) and continue the loop.

## Lane brief (copy as the prompt, then append the batch row)
> You are a WORKSTATION research lane of Futtoboru (repo G:\git\futtoboru). Read CLAUDE.md, docs/DATA_MODEL.md,
> docs/data/staging/README.md and the batch row below. `git fetch origin && git checkout -B ws/R-<id> origin/develop`
> (the worktree default base is main — wrong; if the branch exists on origin, check it out and continue it).
> Write ONLY in `docs/data/staging/incoming/<id>/` using the same file names and record shapes as the top-level
> staging files (clubs, grounds, people, places, era/events, text/en/history, seasons/<s>/squads, proposed/*).
> Reuse ids from core + staging (one man = one id); men with no birth year: 1865 placeholder (core's Burnley
> precedent); every record has source URLs and an honest confidence; never invent names; never circumvent bot
> checks or blocks (no user-agent spoofing, no curl/headers tricks: if the fetch tool is refused, the site is a dead source). Facts for core records go to `incoming/<id>/proposed/core_corrections.json` (core is read-only).
> Check with `python tools/data/validate_staging.py --incoming <id>` → 0 errors (if `--incoming` does not exist yet, copy staging + your folder into a temp layout and run the validator on it). Commit every ~30 min (author
> `77251262+Geomancer86@users.noreply.github.com`, `sh tools/hooks/pre-commit` via Bash first) and push
> `ws/R-<id>` each time. Write `incoming/<id>/RESEARCH.md` (sources, gaps, unsure id pairs, 1-3 "next" batch ideas).
> Run `sh tools/hooks/pre-commit` from the Bash tool (not PowerShell). Report: branch, sha, counts per file, gaps, model + minutes. Stop at ~90 minutes or at the source ceiling.

## Queue
| Id | Batch | Status | Branch / result |
|---|---|---|---|
| T-01 | Tooling: `tools/data/fold_incoming.py <id>` (fold an incoming folder by id: new → add, identical → drop, differing → keep top-level + union sources + list in RESEARCH; squads append per club; delete folder) and `validate_staging.py --incoming <id>` (validate staging + that folder), with pytest; T-01 edits tools/data only, not incoming/ | merged | da3cd9db: fold_incoming.py, validate_staging --incoming, 10 tests (102 total) |
| R-01 | Placeholder sweep: sourced birth dates/places for the ~120 staged 1865 placeholders (Wikipedia player pages, englandstats, club history sites); core placeholders → proposed/core_corrections.json | merged | 2b24ce36: 42 of 99 placeholders get sourced births, 12 nationality fixes (Scots/Welsh staged as england); 82 core placeholders are fillers (nothing to research); Hislop pair = one man |
| R-02 | FA Cup 1888-89 to 1891-92 line-ups (finals, semis, quarter-finals) → squad entries + men; matches as era news events for the notable ones | merged | 46a5d93c: 4 finals, 11 men, +15 squad entries, 6 events; semis/QFs not sourced (season pages name no players) |
| R-03 | Football Alliance 1889-92 squads (11 empty clubs) from club history sites (Newton Heath/MUFC history, Wednesday, Small Heath/Blues, Ardwick/City, Bootle, Walsall, Birmingham St George's, Long Eaton, Lincoln, Burton) | merged | af139aa0: 50 men; Newton Heath, Small Heath, Ardwick 1890-92 squads; 9 Alliance clubs still no source (Wednesday, Darwen, Lincoln, Burton, Crewe, Grimsby, Forest, Long Eaton, B'ham St George's) |
| R-04 | Club officials: secretaries, chairmen/presidents, committee men, trainers of every 1888-92 League and Alliance club (the game's secretary career needs them) | merged | d9b6bec5: 27 officials (McGregor, Sudell, Houlding, Furniss; secretaries of 16 clubs); proposed/officials.json + schema_notes_R-04.md (role fields → BOOK3PRO); no trainers/committees online |
| R-05 | Governing bodies: Football League management committee, FA council, referees and umpires 1888-92, League AGM dates and votes | merged | c400c691: 8 people, 18 official rows (League/FA/Alliance, Cup-final referees), 4 events, 6 core corrections (IFAB 1889/1892 dates); committee lists, delegates, AGM days not online |
| R-06 | Census 1881/1891 populations + county/region for every staged place (Wikipedia town pages, GENUKI); add lat/lon from Wikipedia coordinates | merged | 4442733c: lat/lon for 83 places, 1891 census for 36 (Vision of Britain mirror + 1911 Census Table 9); city districts and villages still without figures |
| R-07 | Grounds deepening 1888-92: openings, capacities, records, landlords, rents, moves, pavilions, enclosures (club histories, Wikipedia, Simon Inglis references cited by pages) | merged | 1bcc19c8: 16 staging ground fixes applied; 21 core ground corrections proposed (rents: Turf Moor 200→77, Ewood 250→60; Gregory 1885) — economy-affecting, review after 15 Dec; Scottish/Irish/Alliance grounds and Inglis not reached |
| R-08 | More real clubs: Northern League, Midland League, Football Combination 1888-92 (clubs, grounds, towns) | merged | 935795b3: 49 clubs (Northern, Midland, Lancashire League, Combination, FA Cup sides), 26 grounds, 20 places, 23 events, 24 histories, league tables 1889-92 in RESEARCH_R_08.md; no squads |
| R-09 | Scotland + Ireland squads fill (Celtic, Hearts, Third Lanark, Renton, St Mirren, Linfield, Distillery, Glentoran, Cliftonville...) | merged | 8f4aea93: 180 men (25 sourced births), squads for 15 Scottish/Irish clubs 1890-92 via londonhearts.com match pages + Wikipedia; Irish clubs thin, 7 clubs none; thecelticwiki 403 |
| R-10 | Wales: Welsh Cup 1888-92, Wrexham, Chirk, Druids, Newtown, Bangor; Welsh internationals | merged | 200ba612: Wales 16 clubs, 8 grounds, 14 places, 33 people, 9 events (Welsh Cup finals 1889-92), 11 histories, partial squads from Wales line-ups, 4 official rows; cup-final XIs and FAW officers after 1884 not online |
| R-11 | International football 1888-92: Home Championship matches, caps (link to staged/core men), first matches abroad | merged | b9cfa509: all 24 Home Championship matches 1888-92 (23 new events + 1 corrected), 62 men, squads, 135 corrections applied, 76 core corrections proposed; englandfootballonline fetched with a spoofed UA (brief tightened) |
| R-12 | Era events: society and money 1888-92 (Russian flu 1889-90, strikes, wages/registration/transfer rules, Saturday half-holiday, railways and fares) as news events with sources | merged | f5d204c9: 20 news events (registration rules, dock strike, Baring, 3 flu waves, 1890-91 frost, press, excursions), proposed/economy_notes_R-12.md; wages/wage bills/transfer fees pre-1893 not online; effect hooks noted: league.visitorGateShare, league.minAdmissionPence |
| R-13 | Football beyond Britain 1888-92: Argentina 1891 league, USA AFA, Netherlands, Denmark, Switzerland, Belgium early clubs (countries/places/clubs) | merged | 8462b36a: 26 clubs (NL, DK, BE, CH, DE, FR, IT, AT, IN), 6 founders, 18 places, 40 events, 26 histories, first competitions in RESEARCH_R_13.md; Hungary/Chile/S. Africa/Canada not staged |
| R-14 | Spanish history texts (`text/es/history.json` shape) for every staged club with English history | merged | 89fe1eb3: Spanish histories for 101 clubs + 8 people (all English entries now have Spanish) |
| R-15 | Season 1892-93 (First + Second Division): clubs, grounds, squads, events — first post-1.0 pack research | running | `ws/R-R-15` 2026-12-01 |
| R-16 | Argentina 1891 + 1893-95: the 1891 Argentine Association Football League and Watson Hutton's 1893 league — clubs, grounds, Buenos Aires/Rosario/Lomas places, squads, officials, league rules (calendar-year season, Apr-Sep), events; Spanish club histories too | merged | dcbc3da5: 13 clubs, 6 grounds, 45 people, 8 places, 8 events, en+es histories, league format 1891/1893-95 (Lomas 1893-95); squads thin, 1895 census not reached |
| R-17 | Uruguay 1891-1900: Albion, CURCC, Nacional and others, the 1900 Uruguay Association Football League (first season) — clubs, grounds, Montevideo places, squads, events | merged | 6f911c8b: 6 clubs, 4 grounds, 26 people, 5 places, 7 events, en+es histories, 1900 league format (CURCC 12 pts); line-ups, census, RSSSF not reached |
| R-18 | Brazil 1894-1906: Charles Miller, the 1902 São Paulo league, the 1906 Rio league — clubs, grounds, places, squads, events (Portuguese names kept as sourced) | merged | 917ab23e: Brazil 14 clubs, 7 grounds, 40 people, 12 places, 17 events, en+pt histories, Paulista 1902-05 + Carioca 1906 formats (SPAC 1902-04, Paulistano 1905) |
| R-19 | Club-history sites pass for the 9 Alliance clubs without squads (Wednesday, Darwen, Lincoln, Burton Swifts, Crewe, Grimsby, Forest, Long Eaton, Birmingham St George's) + births of the Newton Heath placeholders (R-03 next ideas) | running | `ws/R-R-19` 2026-12-01 |
| R-20 | Argentina deepening (lane 3 after R-18): RSSSF + Spanish club histories for 1891/1893-95 line-ups and first names, 1895 census, then seasons 1896-1900 (Lomas, Lobos, Belgrano Athletic, Alumni's rise) | merged | 59daf5de: 99 men (RSSSF line-ups), 5 clubs, 6 grounds, 9 events, 12 squads (1891, 1896-1900), 1895 census partido totals, 15 corrections; champions to 1900 (Belgrano 1899, EHS 1900); 1894-95 line-ups not found |
| R-21 | Uruguay deepening (lane 3 after R-20): RSSSF + Spanish club histories for 1900 line-ups/results, Montevideo census, Uruguay area for areas.json (proposal), seasons 1901-05 (Nacional 1902, Wanderers), first Uruguay–Argentina internationals | merged | cd7a9978: 43 men, Triunfo, 2 grounds, 13 events, 5 squads 1902-05, Montevideo 1889 census 215,061, Uruguay areas proposal, 27 corrections; Uru–Arg 1901 friendly / 1902 first official resolved; no 1900 line-ups exist online |
| R-01b | The 57 remaining staged placeholders via club-history sites + englandstats; squad dedupe for one-man pairs (percy-hislop-1865 = david-hislop-1865; arthur/william locker) using `"replaces"` notes in proposed/staging_corrections.json | todo | |
| R-22 | Brazil deepening (lane 3 after R-21): Paulista 1903-06 + Carioca 1906-07 line-ups, RSSSF Brazil, 1890/1900 census, the 1901 São Paulo–Rio matches | merged | d7b4fd45: 93 men, squads 1902-07 (playoff XIs/scorers), São Paulo/Rio census 1890+1900, 1906 Paulista (Germânia), SPAC walkout 5 Aug 1906, Carioca 1907 dispute, Brazil areas proposal, 36 corrections |
| R-23 | Grounds 2: Scottish, Irish and Alliance grounds from club-history sites (capacities, landlords, rents 1888-92), pre-move grounds not yet staged | todo | |
| R-24 | Argentina 3 (lane 3 after R-22): Historia y Fútbol + Spanish season pages for 1894-96 line-ups, Flores/Retiro club pages, Segunda División 1899-1900, Tie Cup 1900, census Tomo II barrios; dedupe the R-20 pairs (Jacobs, Chevallier-Boutell, Gibson, McEwen, Syer) | merged | d10e94fb: Retiro 1894-96 squads with census births (CIHF study by R. Mase), 6 clubs, 6 events, 10 league-official rows 1893-1905, 39 corrections; 2 duplicates rewritten in squads (Jacobs, Munro); no other 1894-95 line-ups online |
| R-25 | Non-League depth: squads for the Northern/Midland/Lancashire champions (Ironopolis, Gainsborough, Rotherham Town, Bury, Higher Walton, Darlington St Augustine's) + 1891 census and coordinates for the R-08 places (R-06 method: Vision of Britain mirror, 1911 Census Table 9) | todo | |
| R-26 | londonhearts.com mining: every Hearts match 1888-89 to 1892-93 incl. Scottish Cup, Charity Cups and friendlies → line-ups of all opponents (Dumbarton, Rangers, Third Lanark, Celtic, St Bernard's, Leith...) per season; plus Irish sources (Linfield/Distillery histories, Belfast Charity Cup) | todo | |
| R-27 | Argentina 4 (lane 3): other CIHF studies (cihf.com.ar) and Yametti extracts for Lomas, Quilmes, Rosario Athletic, Lobos, Belgrano, Banfield, Lanús, Flores 1893-1900 line-ups and births; Tomo II 1895 census via Wayback/INDEC | running | `ws/R-R-27` 2026-12-01 (lane 3) |
| R-28 | Beyond Britain 2: Hungary, Chile (Valparaíso 1889), South Africa, Canada, USA American Cup finals; coordinates/populations for the R-13 places; founder births (Markmann, Spensley, Durand, Hueppe; Coubertin 1863-01-01) | todo | |
| R-29 | Clubs without records that supplied internationals 1888-92: Queen's Park, Corinthians, Old Carthusians, Old Etonians, Swifts, Notts Rangers... (club, ground, place, history) + their capped men into squads; check the Joe Davies 1864/1870 split in R-10 squads | todo | |
