"""BUNDLE-FRAG (D57): fold the language fragments into the four base bundles, then delete them.

Lanes add new keys in `mods/language/fragments/<lang>/<LANE-ID>.properties` (en_uk at least), so they never edit the
base bundles. The nightly lane translates each en_uk fragment into en_us, sp_sp and sp_la (same file name, same keys),
then runs this tool. A fragment folds only when all four languages have it with the same keys; any other fragment is
left in place and listed. Each folded fragment is appended to the end of its base bundle (in file-name order, with a
`# <file name>` line), in the base bundle's own line endings; the rest of the base file is never rewritten.

Usage: python tools/i18n/fold_fragments.py [--root DIR] [--check]
  --check  only report what would fold (exit 1 if any fragment cannot fold)
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

LANGS = ("en_us", "en_uk", "sp_sp", "sp_la")
DEFAULT_ROOT = (Path(__file__).resolve().parents[2]
                / "futtoboru-core" / "src" / "main" / "resources" / "mods" / "language")


def logical_lines(text: str) -> list[str]:
    """Properties logical lines (a line ending in an odd number of backslashes continues on the next)."""
    out, cur = [], None
    for raw in text.splitlines():
        line = raw.lstrip() if cur is not None else raw
        cur = line if cur is None else cur + line
        trailing = len(cur) - len(cur.rstrip("\\"))
        if trailing % 2 == 1:
            cur = cur[:-1]
            continue
        out.append(cur)
        cur = None
    if cur is not None:
        out.append(cur)
    return out


def keys_of(text: str) -> list[str]:
    """The keys of a properties text, in file order (duplicates kept)."""
    keys = []
    for line in logical_lines(text):
        s = line.lstrip()
        if not s or s[0] in "#!":
            continue
        key, i = [], 0
        while i < len(s):
            c = s[i]
            if c == "\\" and i + 1 < len(s):
                key.append(s[i + 1])
                i += 2
                continue
            if c in "=: \t\f":
                break
            key.append(c)
            i += 1
        keys.append("".join(key))
    return keys


def newline_of(data: bytes) -> bytes:
    return b"\r\n" if b"\r\n" in data else b"\n"


def plan(root: Path) -> tuple[list[str], dict[str, str]]:
    """(fragment names that fold, {name: why it cannot fold}) for the fragments under root/fragments."""
    frag_root = root / "fragments"
    names: set[str] = set()
    for lang in LANGS:
        d = frag_root / lang
        if d.is_dir():
            names.update(p.name for p in d.glob("*.properties"))
    base_keys = {lang: set(keys_of((root / f"BaseBundle_{lang}.properties").read_text(encoding="utf-8")))
                 for lang in LANGS}
    ok, skipped = [], {}
    seen: dict[str, dict[str, str]] = {lang: {} for lang in LANGS}  # lang -> key -> fragment
    for name in sorted(names):
        missing = [lang for lang in LANGS if not (frag_root / lang / name).is_file()]
        if missing:
            skipped[name] = "not translated yet: missing in " + ", ".join(missing)
            continue
        key_sets, why = {}, None
        for lang in LANGS:
            keys = keys_of((frag_root / lang / name).read_text(encoding="utf-8"))
            dupes = sorted({k for k in keys if keys.count(k) > 1})
            if dupes:
                why = f"{lang}: keys twice: {', '.join(dupes)}"
                break
            in_base = sorted(set(keys) & base_keys[lang])
            if in_base:
                why = f"{lang}: keys already in the base bundle: {', '.join(in_base)}"
                break
            other = sorted(k for k in keys if k in seen[lang])
            if other:
                why = f"{lang}: keys also in {seen[lang][other[0]]}: {', '.join(other)}"
                break
            key_sets[lang] = set(keys)
        if why is None and len({frozenset(v) for v in key_sets.values()}) != 1:
            ref = key_sets["en_uk"]
            diff = {lang: sorted(ref ^ v) for lang, v in key_sets.items() if v != ref}
            why = "keys differ from en_uk: " + "; ".join(f"{lang} {d}" for lang, d in diff.items())
        if why:
            skipped[name] = why
            continue
        for lang in LANGS:
            for k in key_sets[lang]:
                seen[lang][k] = name
        ok.append(name)
    return ok, skipped


def fold(root: Path, names: list[str]) -> None:
    """Appends the fragments `names` (in order) to each base bundle, then deletes them."""
    frag_root = root / "fragments"
    for lang in LANGS:
        base = root / f"BaseBundle_{lang}.properties"
        data = base.read_bytes()
        nl = newline_of(data)
        add = bytearray()
        if data and not data.endswith(b"\n"):
            add += nl
        for name in names:
            text = (frag_root / lang / name).read_text(encoding="utf-8")
            lines = text.splitlines()
            while lines and not lines[-1].strip():
                lines.pop()
            add += f"# {name}".encode("utf-8") + nl
            for ln in lines:
                add += ln.encode("utf-8") + nl
        if add:
            base.write_bytes(data + bytes(add))
    for lang in LANGS:
        for name in names:
            (frag_root / lang / name).unlink()


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--root", type=Path, default=DEFAULT_ROOT, help="the mods/language folder")
    ap.add_argument("--check", action="store_true", help="report only, change nothing")
    args = ap.parse_args(argv)
    ok, skipped = plan(args.root)
    for name in ok:
        print(f"fold {name}")
    for name, why in skipped.items():
        print(f"skip {name}: {why}")
    if args.check:
        return 1 if skipped else 0
    if ok:
        fold(args.root, ok)
    print(f"{len(ok)} folded, {len(skipped)} left")
    return 0


if __name__ == "__main__":
    sys.exit(main())
