# Modding: language packs (MOD-01)

Data packs and themes come later (MOD-01 rest, PK-00). Today a player can add or fix a language.

## Where

`<game folder>/mods/language/`, next to `savegames/`. On Windows: `Documents\RndModGames\Futtoboru\mods\language\`.
Settings → Language shows the exact path. Packs are read at start: restart the game after adding one.

## A pack

One folder per pack, holding two files:

```
mods/language/catalan/
  language.json
  BaseBundle_ca_ES.properties
```

`language.json`:

```json
{ "id": "ca_ES", "name": "Català", "base": "sp_SP", "locale": "ca-ES" }
```

| Field | Needed | Meaning |
|---|---|---|
| `id` | yes | Letters, optional `_` + region (`ca`, `ca_ES`, `pt_BR`). The properties file is `BaseBundle_<id>.properties` (case ignored). |
| `name` | no | Shown in Settings, followed by "(mod)". Default: the id. |
| `base` | no | Built-in language for keys the pack lacks: `en_US`, `en_UK`, `sp_SP`, `sp_LA`. Default `en_UK`. |
| `locale` | no | BCP-47 tag for month/day names and number marks (`ca-ES`). Default: the base language's. |

The properties file is UTF-8, same keys as `futtoboru-core/src/main/resources/mods/language/BaseBundle_en_uk.properties`.
Any subset of keys is fine: a missing key falls back to the base language, then to English (UK).
Placeholders are `{0}`, `{1}`... with no MessageFormat quoting.

## Fixing a built-in language

A pack whose `id` is a built-in language (`en_UK`, ...) is not listed again: its keys replace only those keys of that
language. `name`, `base` and `locale` are ignored.

## Bad packs

A pack with broken JSON, a bad id, no or empty properties file, a file that is not UTF-8, or an id already loaded is
skipped with one line in the log (`logs/`). The game never stops for a pack.
