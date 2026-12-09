#!/usr/bin/env python3
"""Pixel diff of PNG screenshots, Python standard library only (E-21l).

    python tools/compare_shots.py A.png B.png [--channel-tol 8] [--pixel-tol 0.005] [--diff out.png]
    python tools/compare_shots.py DIR_A DIR_B ...      # every *.png of DIR_A against the same name in DIR_B

Exit 0 when the share of pixels that differ by more than --channel-tol in any channel is <= --pixel-tol, else 1
(missing files and size mismatches fail). --channel-tol 0 --pixel-tol 0 is the exact check used for A/A runs.
Reads 8-bit grey / RGB / RGBA / grey+alpha / palette, non-interlaced PNGs (what libGDX writes).
"""
import argparse
import os
import struct
import sys
import zlib

_SIG = b"\x89PNG\r\n\x1a\n"
_CHANNELS = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}


def read_png(path):
    """Returns (width, height, rgba bytes)."""
    with open(path, "rb") as f:
        data = f.read()
    if data[:8] != _SIG:
        raise ValueError("%s: not a PNG" % path)
    pos, idat, palette, ihdr = 8, [], None, None
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            ihdr = struct.unpack(">IIBBBBB", body)
        elif kind == b"PLTE":
            palette = body
        elif kind == b"IDAT":
            idat.append(body)
        elif kind == b"IEND":
            break
    w, h, depth, ctype, _, _, interlace = ihdr
    if depth != 8 or interlace or ctype not in _CHANNELS:
        raise ValueError("%s: only 8-bit non-interlaced PNGs are supported" % path)
    bpp = _CHANNELS[ctype]
    stride = w * bpp
    raw = zlib.decompress(b"".join(idat))
    rows, prev = [], bytearray(stride)
    for y in range(h):
        ft = raw[y * (stride + 1)]
        line = bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        if ft == 1:
            for i in range(bpp, stride):
                line[i] = (line[i] + line[i - bpp]) & 255
        elif ft == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 255
        elif ft == 3:
            for i in range(stride):
                left = line[i - bpp] if i >= bpp else 0
                line[i] = (line[i] + ((left + prev[i]) >> 1)) & 255
        elif ft == 4:
            for i in range(stride):
                a = line[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pred = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                line[i] = (line[i] + pred) & 255
        elif ft != 0:
            raise ValueError("%s: bad filter %d" % (path, ft))
        rows.append(line)
        prev = line
    out = bytearray()
    for line in rows:
        for x in range(w):
            p = line[x * bpp:(x + 1) * bpp]
            if ctype == 6:
                out += p
            elif ctype == 2:
                out += p + b"\xff"
            elif ctype == 0:
                out += bytes((p[0], p[0], p[0], 255))
            elif ctype == 4:
                out += bytes((p[0], p[0], p[0], p[1]))
            else:
                i = p[0] * 3
                out += palette[i:i + 3] + b"\xff"
    return w, h, bytes(out)


def write_png(path, w, h, rgba):
    def chunk(kind, body):
        crc = zlib.crc32(kind + body) & 0xFFFFFFFF
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", crc)
    raw = b"".join(b"\x00" + rgba[y * w * 4:(y + 1) * w * 4] for y in range(h))
    with open(path, "wb") as f:
        f.write(_SIG + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 6)) + chunk(b"IEND", b""))


def diff(a, b, channel_tol=8):
    """Compares two (w, h, rgba) images. Returns (differing_share, max_channel_diff, diff_rgba or None)."""
    if a[0] != b[0] or a[1] != b[1]:
        return 1.0, 255, None
    pa, pb = a[2], b[2]
    bad, worst = 0, 0
    mask = bytearray(len(pa))
    for i in range(0, len(pa), 4):
        d = max(abs(pa[i] - pb[i]), abs(pa[i + 1] - pb[i + 1]), abs(pa[i + 2] - pb[i + 2]), abs(pa[i + 3] - pb[i + 3]))
        worst = max(worst, d)
        if d > channel_tol:
            bad += 1
            mask[i:i + 4] = b"\xff\x00\x00\xff"
        else:
            g = pa[i] // 4
            mask[i:i + 4] = bytes((g, g, g, 255))
    return bad / (a[0] * a[1]), worst, bytes(mask)


def compare_files(pa, pb, channel_tol, pixel_tol, diff_out=None):
    share, worst, mask = diff(read_png(pa), read_png(pb), channel_tol)
    ok = share <= pixel_tol
    if diff_out and mask is not None and not ok:
        w, h, _ = read_png(pa)
        write_png(diff_out, w, h, mask)
    return ok, share, worst


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("a")
    ap.add_argument("b")
    ap.add_argument("--channel-tol", type=int, default=8)
    ap.add_argument("--pixel-tol", type=float, default=0.005)
    ap.add_argument("--diff", help="write a red-marked diff PNG (file mode) or into this folder (directory mode)")
    args = ap.parse_args(argv)
    pairs = []
    if os.path.isdir(args.a):
        for name in sorted(os.listdir(args.a)):
            if name.endswith(".png"):
                pairs.append((os.path.join(args.a, name), os.path.join(args.b, name), name))
        if not pairs:
            print("no PNG in %s" % args.a)
            return 1
    else:
        pairs.append((args.a, args.b, os.path.basename(args.a)))
    failed = 0
    for pa, pb, name in pairs:
        if not os.path.exists(pb):
            print("MISSING %s" % pb)
            failed += 1
            continue
        out = None
        if args.diff:
            out = os.path.join(args.diff, "diff-" + name) if os.path.isdir(args.a) else args.diff
            os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
        ok, share, worst = compare_files(pa, pb, args.channel_tol, args.pixel_tol, out)
        print("%s %s: %.4f%% pixels over tol, max channel diff %d" % ("OK  " if ok else "FAIL", name, share * 100, worst))
        failed += 0 if ok else 1
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
