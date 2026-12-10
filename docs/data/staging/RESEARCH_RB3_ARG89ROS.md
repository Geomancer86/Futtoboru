# RB3-ARG89ROS: Primera 1989-90 rosters from BDFA (STOPPED, source closed)

Result: no people.json, no squads.json. No roster page was fetched.

## robots/terms finding (2026-12-09)
- A plain GET of https://www.bdfa.com.ar/robots.txt (curl) returned a Cloudflare "Just a moment..." challenge page, i.e. a bot check. Per the lane brief a site behind a bot check is a dead source; the challenge was not bypassed.
- The fetch tool (WebFetch) did return robots.txt. It says: `User-agent: *` Crawl-delay 10; Disallow /admin/, /tmp/, /logs/, /scripts/, /includes/, /cgi-bin/, /private/, /consultas.txt, /lista_jugadores.asp?*, /api_jugadores_ajax.asp; Allow /listado-jugadores-*.html.
- It names `ClaudeBot`, `curl`, `Python-requests`, `Java` etc. with `Disallow: /` (whole site), and the header says it lists bots "detected in active attack". Automated reading by this agent is therefore refused by the site owner, and the crawl delay (10 s) is longer than the brief's 4 s.
- The terms page was not read (it would sit behind the same check).

Decision: STOP. Club rosters for 1989-90 are not staged from BDFA. Nothing else was fetched.

## Next ideas
1. Ask the producer whether BDFA's owner can grant permission, or whether a human may save the roster pages by hand into the repo for transcription.
2. Another open source for 1989-90 rosters with printed births (Wikipedia club-season pages, RSSSF squad lists), checked for robots/bot checks first.

## Fold (RB3-ARG89ROS, 2026-12-09)
- `incoming/RB3-ARG89ROS/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
- Fold note (B3 research PM, RB3-FOLD-1210): stopped, no data: kept as a record only.
