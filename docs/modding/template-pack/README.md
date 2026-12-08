# Template pack: a country as data only

`fan.template/` is Testland (the fictional country the DC-01 test plays a full season in), cut down to a copyable
pack: 1 country, 1 authority, 2 leagues of 4 clubs and a cup, 8 grounds, 112 men, a currency, a recruiting pool and
the season 1900 (a career may start there). It loads and passes `validate.py` as it stands. See `docs/MODDING.md`,
"Data packs".

Try it as it is: copy `fan.template/` to `<game folder>/mods/data/fan.template/` (Windows:
`Documents\RndModGames\Futtoboru\mods\data\`), restart the game.

Make it yours:
1. Rename the folder to `<yourname>.<slug>` and set the same string as `id` in `pack.json` (the folder name must equal `id`).
2. Rename `testland` and the `testland-` ids to your country and clubs (ids are lower-case slugs). Do it in every file
   (search and replace), then in `ids.json` too, or delete `ids.json` and let step 4 write a new one.
3. Edit the names, grounds, men, the season's start date and calendar. Keep `sources` on every record
   (`fictional: ...` is a fine source for an invented thing) and `confidence: placeholder` for anything you made up.
4. `python tools/data/assign_ids.py --mod <folder>` gives every record a number in a block of 10 000 that nobody uses.
   Never edit a number later.
5. `python tools/data/validate.py --mod <folder>` must say `0 errors`. Warnings (placeholders) are fine.

This folder is outside the game's data (`gamedata/`), so the normal `validate.py` run does not read it; it is checked
by `ModTemplatePackTests` (loaded through the real loader) and with `--mod` as above.
