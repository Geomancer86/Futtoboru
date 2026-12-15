"""ES-COUNT (FUT-06/07, D82): how big the Spanish bill is. Counts keys, changes nothing.

Mirrors the game's merge order (BundleFragments.bundle / LanguageModLoader): a language's effective keys are its base
bundle (BaseBundle_<id>.properties) plus its fragments (mods/language/fragments/<id>/*.properties, file-name order).
The English (UK) key set is the one the bill is measured against: every en_uk key must have a twin in sp_la and sp_sp.
Variant keys (key@rung, key@argentina) count as their own keys.

Usage: python tools/i18n/es_count.py [--root DIR] [--top N]
  --root  the mods/language folder (default: futtoboru-core/src/main/resources/mods/language)
  --top   how many fragment files to list by missing count (default 10)
"""
from __future__ import annotations

import argparse
from pathlib import Path

DEFAULT_ROOT = (Path(__file__).resolve().parents[2]
                / "futtoboru-core" / "src" / "main" / "resources" / "mods" / "language")
BASE_LANG = "en_uk"
SPANISH = ("sp_la", "sp_sp")


def parse_properties(text: str) -> dict[str, str]:
    """Keys and values of a .properties text: comments, continuation lines and ':'/'='/space separators."""
    out: dict[str, str] = {}
    logical: list[str] = []
    cur: str | None = None
    for raw in text.splitlines():
        line = raw.lstrip() if cur is not None else raw
        if cur is None and (line.strip() == "" or line.lstrip().startswith(("#", "!"))):
            continue
        cur = line if cur is None else cur + line
        trailing = len(cur) - len(cur.rstrip("\\"))
        if trailing % 2 == 1:
            cur = cur[:-1]
            continue
        logical.append(cur)
        cur = None
    if cur is not None:
        logical.append(cur)
    for entry in logical:
        key, value = split_entry(entry)
        if key and key not in out:
            out[key] = value
    return out


def split_entry(entry: str) -> tuple[str, str]:
    """Splits one logical line into key and value at the first unescaped '=', ':' or whitespace."""
    i, n = 0, len(entry)
    while i < n:
        c = entry[i]
        if c == "\\":
            i += 2
            continue
        if c in "=: \t\f":
            break
        i += 1
    key = entry[:i]
    rest = entry[i:].lstrip(" \t\f")
    if rest[:1] in ("=", ":"):
        rest = rest[1:].lstrip(" \t\f")
    return key, rest


def read_keys(path: Path) -> dict[str, str]:
    return parse_properties(path.read_text(encoding="utf-8-sig"))


def language_keys(root: Path, lang: str) -> set[str]:
    """Base bundle keys plus the keys of every fragment of the language."""
    keys: set[str] = set()
    base = root / f"BaseBundle_{lang}.properties"
    if base.exists():
        keys |= set(read_keys(base))
    for fragment in fragment_files(root, lang):
        keys |= set(read_keys(fragment))
    return keys


def fragment_files(root: Path, lang: str) -> list[Path]:
    folder = root / "fragments" / lang
    if not folder.is_dir():
        return []
    return sorted(folder.glob("*.properties"), key=lambda p: p.name)


def count(root: Path, top: int = 10) -> dict:
    en = language_keys(root, BASE_LANG)
    spanish = {lang: language_keys(root, lang) for lang in SPANISH}
    missing = {lang: en - spanish[lang] for lang in SPANISH}
    per_fragment = []
    for fragment in fragment_files(root, BASE_LANG):
        keys = set(read_keys(fragment))
        per_fragment.append((fragment.name,
                             len(keys & missing["sp_la"]),
                             len(keys & missing["sp_sp"]),
                             len(keys)))
    per_fragment.sort(key=lambda row: (-row[1], -row[2], row[0]))
    return {
        "en_uk": len(en),
        "sp_la": len(missing["sp_la"]),
        "sp_sp": len(missing["sp_sp"]),
        "either": len(missing["sp_la"] | missing["sp_sp"]),
        "top": per_fragment[:top],
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Count en_uk keys with no Spanish twin (ES-COUNT).")
    parser.add_argument("--root", type=Path, default=DEFAULT_ROOT)
    parser.add_argument("--top", type=int, default=10)
    args = parser.parse_args()
    result = count(args.root, args.top)
    print(f"en_uk keys: {result['en_uk']}")
    print(f"no sp_la twin: {result['sp_la']}")
    print(f"no sp_sp twin: {result['sp_sp']}")
    print(f"no twin in either (missing sp_la or sp_sp): {result['either']}")
    print(f"top {args.top} en_uk fragments by missing count (file, missing sp_la, missing sp_sp, keys):")
    for name, la, sp, total in result["top"]:
        print(f"  {name}\t{la}\t{sp}\t{total}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
