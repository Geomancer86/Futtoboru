# R-310: the 2022 World Cup (Qatar)

Validated: `python tools/data/staging.py validate --incoming R-310`.

## Sources read (fetch tool, no bot check met)
en.wikipedia wikitext (`action=raw`): "2022 FIFA World Cup Group A" to "Group H", "2022 FIFA World Cup knockout stage" (characters 0-100,000 and from 98,000), "2022 FIFA World Cup final", "Battle of Lusail" (the Netherlands-Argentina quarter-final, whose box the knockout page only transcludes), "2022 FIFA World Cup" (characters 0-100,000), and the eight stadium pages (Al Bayt, Lusail, Ahmad bin Ali, Education City, Khalifa International, Al Thumama, Stadium 974, Al Janoub). Every page was summarised by a small model, so XIs, minutes, cards, substitution pairings and attendances are unverified; names in the group-B matches and several Group F and knockout lines are surnames or as the reading gave them.

## Counts (incoming/R-310) after commit 1
- events 66: all 64 finals matches with referees, attendance, kick-off, scorers, cards, substitutions, VAR decisions where printed, XIs by shirt number (captain marked) and managers; the final Argentina 3-3 France (18 Dec 2022, Lusail, 88,966, 4-2 on penalties, Mbappé hat-trick) with both XIs, benches and shoot-out order; the hosting/timing line; the tournament summary (Mbappé 8 goals).
- grounds 8: the eight venues with opening, architect, capacities as printed and their 2022 match lists; coordinates as printed (decimal converted where the page printed degrees).

## Conflicts and unsure
- Assistants and stand-by officials are listed for groups A-F and the knockouts; groups G and H list referee, fourth official and VAR only (the reading was asked for less).
- Group B and Group F: several XIs and substitutions are given as surnames (as the reading returned them). Wales v Iran (25 Nov): the reading's VAR note (Hennessey red upgraded) is as printed.
- The knockout page's England v France box was cut off at character 100,000; read again from 98,000. The reading of the semi-final 1 box also named a sent-off Croatian staff member; the name did not look reliable and is not staged.
- Shoot-out kicks of Japan v Croatia, Morocco v Spain, Croatia v Brazil are listed team by team as the reading gave them (order not printed); the Netherlands v Argentina and final shoot-outs are in order.
- Half-time scores are not printed for the group matches; the group-table templates are not expanded in the wikitext (fair-play points are printed).
- Venue "capacity" figures are the infobox figures (the main page's table prints the same numbers as World Cup venue capacities for the eight venues).
