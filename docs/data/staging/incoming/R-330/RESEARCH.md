# R-330: the 2026 World Cup (Canada, Mexico, United States) and its qualification

Work in progress (checkpoint commits). Validated with `python tools/data/staging.py validate --incoming R-330`.

## Sources read (fetch tool, no bot check met)
en.wikipedia wikitext (`action=raw`): "2026 FIFA World Cup" (characters 0-100,000 only), "2026 FIFA World Cup Group A" to the groups listed under Counts. Every page was read through the fetch tool, which returns a small-model summary of the wikitext, so names, minutes, cards, substitution pairings and attendances are unverified; goal lists on some pages print surnames only and are staged as printed.

## Counts
- see the final section (updated at each checkpoint)

## Conflicts and unsure
- The group standings tables are template calls on the group pages (`{{2026 FIFA World Cup group tables}}`) and print no numbers; no group tables are staged.
- Several readings repeat one attendance for two matches at the same ground (e.g. 52,497 at BC Place, 64,146 at Gillette Stadium, 70,492 at SoFi Stadium, 68,827 at Levi's Stadium); staged as printed.
- Substitution on/off lists are staged without pairings; some off lists do not match the on lists in the reading (flagged in the event notes).
