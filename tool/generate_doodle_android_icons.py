#!/usr/bin/env python3
"""Android launcher icons and Doodle poses from the approved Doodle artwork.

Usage: python3 tool/generate_doodle_android_icons.py <android res dir> [--poses <dir>]

Writes only into the given `res` directory (and the optional poses directory),
so iOS, macOS and website icons are never touched. The artwork itself is not
redrawn: the gold background is keyed out of the logo, and poses are cropped
from the sheet.

- drawable-<dpi>/ic_launcher_foreground.png: the charcoal and cream mark on a
  transparent 108dp canvas, its enclosing circle 67dp across so that every
  launcher mask (circle, squircle, rounded square) keeps all of it.
- drawable-<dpi>/ic_launcher_monochrome.png: the charcoal strokes only (the
  face is left open), for Android 13 themed icons.
- mipmap-<dpi>/ic_launcher.png: the full square logo, opaque gold, for
  launchers without adaptive icons.
- drawable-<dpi>/splash_logo.png: the square logo for the pre-Android 12
  launch screen.
"""

import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
LOGO = ROOT / 'assets/branding/patterns-doodle-logo-v1.png'
SHEET = ROOT / 'assets/mascot/doodle-pose-sheet-v1.png'

DENSITIES = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}
SAFE_RADIUS_DP = 33.5  # of the 108dp canvas; the safe zone is a 66dp circle
LEGACY_DP = 48
SPLASH_DP = 112

# Poses used by the app, by their position in the 3 x 3 sheet.
POSES = {'wave': 2, 'journal': 4, 'heart': 7}


def keyed_mark():
    """The logo with its gold background made transparent, edges kept soft."""
    src = np.asarray(Image.open(LOGO).convert('RGB')).astype(float)
    border = np.concatenate(
        [src[:8].reshape(-1, 3), src[-8:].reshape(-1, 3),
         src[:, :8].reshape(-1, 3), src[:, -8:].reshape(-1, 3)])
    gold = np.median(border, 0)
    charcoal = np.median(src[src.sum(2) < 200], 0)
    d = gold - charcoal
    t = ((gold - src) * d).sum(2) / (d * d).sum()  # 0 gold, 1 charcoal
    proj = gold - np.clip(t, 0, 1)[..., None] * d
    on_line = np.sqrt(((src - proj) ** 2).sum(2)) < 18
    alpha = np.where(on_line, np.clip(t, 0, 1), 1.0)
    rgb = np.where((on_line & (alpha < 1))[..., None], charcoal, src)
    # Drop the background's grain: keep the main shape and its soft edge.
    core = Image.fromarray(((alpha > 0.5) * 255).astype(np.uint8))
    core = core.filter(ImageFilter.MinFilter(5)).filter(ImageFilter.MaxFilter(5))
    keep = np.asarray(core.filter(ImageFilter.MaxFilter(9))) > 0
    alpha = np.where(keep, alpha, 0)
    rgba = np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)
    return Image.fromarray(rgba), gold, charcoal


def enclosing_circle(mark):
    ys, xs = np.nonzero(np.asarray(mark)[..., 3] > 40)
    pts = np.stack([xs, ys], 1)[::7].astype(float)
    cx0, cy0 = (xs.min() + xs.max()) / 2, (ys.min() + ys.max()) / 2
    best = None
    for cx in np.arange(cx0 - 80, cx0 + 80, 2):
        for cy in np.arange(cy0 - 80, cy0 + 80, 2):
            r = np.sqrt(((pts - [cx, cy]) ** 2).sum(1)).max()
            if best is None or r < best[0]:
                best = (r, cx, cy)
    return best


def monochrome(mark, charcoal):
    """White where the charcoal strokes are; the cream face becomes a hole."""
    arr = np.asarray(mark).astype(float)
    lum = arr[..., :3].mean(2)
    cream = 235.0
    dark = np.clip((cream - lum) / (cream - charcoal.mean()), 0, 1)
    alpha = arr[..., 3] * dark
    out = np.dstack([np.full(lum.shape, 255.0)] * 3 + [alpha])
    return Image.fromarray(out.clip(0, 255).astype(np.uint8))


def place(mark, circle, size_px):
    r, cx, cy = circle
    scale = (SAFE_RADIUS_DP / 108 * size_px) / r
    scaled = mark.resize(
        (round(mark.width * scale), round(mark.height * scale)), Image.LANCZOS)
    canvas = Image.new('RGBA', (size_px, size_px), (0, 0, 0, 0))
    canvas.alpha_composite(
        scaled, (round(size_px / 2 - cx * scale), round(size_px / 2 - cy * scale)))
    return canvas


def poses(out_dir):
    sheet = Image.open(SHEET).convert('RGBA')
    arr = np.asarray(sheet).copy()
    arr[arr[..., 3] < 12] = 0  # the sheet's near-invisible stray pixels
    sheet = Image.fromarray(arr)
    cell = sheet.width // 3
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, index in POSES.items():
        row, col = divmod(index - 1, 3)
        tile = sheet.crop((col * cell, row * cell, (col + 1) * cell, (row + 1) * cell))
        box = tile.getchannel('A').point(lambda v: 255 if v > 40 else 0).getbbox()
        tile.crop(box).save(out_dir / f'doodle_{name}.png', optimize=True)


def main():
    res = Path(sys.argv[1])
    mark, gold, charcoal = keyed_mark()
    circle = enclosing_circle(mark)
    mono = monochrome(mark, charcoal)
    logo = Image.open(LOGO).convert('RGB')
    for dpi, factor in DENSITIES.items():
        canvas = round(108 * factor)
        drawable = res / f'drawable-{dpi}'
        drawable.mkdir(parents=True, exist_ok=True)
        place(mark, circle, canvas).save(drawable / 'ic_launcher_foreground.png', optimize=True)
        place(mono, circle, canvas).save(drawable / 'ic_launcher_monochrome.png', optimize=True)
        splash = round(SPLASH_DP * factor)
        logo.resize((splash, splash), Image.LANCZOS).save(drawable / 'splash_logo.png', optimize=True)
        mipmap = res / f'mipmap-{dpi}'
        mipmap.mkdir(parents=True, exist_ok=True)
        legacy = round(LEGACY_DP * factor)
        logo.resize((legacy, legacy), Image.LANCZOS).save(mipmap / 'ic_launcher.png', optimize=True)
    print('gold #%02X%02X%02X' % tuple(int(round(v)) for v in gold))
    if '--poses' in sys.argv:
        poses(Path(sys.argv[sys.argv.index('--poses') + 1]))


if __name__ == '__main__':
    main()
