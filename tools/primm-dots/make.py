import sys, math, numpy as np
from fontTools.ttLib import TTFont
from fontTools.ttLib.tables._g_l_y_f import Glyph, GlyphComponent
from fontTools.pens.ttGlyphPen import TTGlyphPen
from PIL import Image, ImageDraw, ImageFont
src, out = sys.argv[1:3]
P = 91.0; DOT = float(sys.argv[3]) if len(sys.argv) > 3 else 43   # pitch and dot radius
font = TTFont(src); glyf = font['glyf']; cmap = font.getBestCmap()
S = 10  # font units per pixel
def raster(name):
    g = glyf[name]; co, ends, fl = g.getCoordinates(glyf)
    x0, y0, x1, y1 = g.xMin - 100, g.yMin - 100, g.xMax + 100, g.yMax + 100
    w, h = int((x1 - x0) / S) + 1, int((y1 - y0) / S) + 1
    acc = np.zeros((h, w), int); s = 0
    for e in ends:
        pts = [((x - x0) / S, (y - y0) / S) for x, y in co[s:e + 1]]; s = e + 1
        im = Image.new('L', (w, h), 0); ImageDraw.Draw(im).polygon(pts, fill=1)
        area = sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(pts, pts[1:] + pts[:1]))
        acc += np.array(im, int) * (1 if area < 0 else -1)
    return acc != 0, x0, y0
def cells(name):
    img, x0, y0 = raster(name); H, W = img.shape
    integ = np.pad(img.astype(float).cumsum(0).cumsum(1), ((1, 0), (1, 0)))
    def cov(cx, cy, r=P / 2):
        a, b = [min(W, max(0, int(round((v - x0) / S)))) for v in (cx - r, cx + r)]
        c, d = [min(H, max(0, int(round((v - y0) / S)))) for v in (cy - r, cy + r)]
        return (integ[d, b] - integ[c, b] - integ[d, a] + integ[c, a]) / max(1, (P / S) ** 2)
    best = None
    g = glyf[name]
    for px in range(0, 91, 9):
        for py in ((0,) if g.yMin % 1 == 0 and abs((g.yMin + 12) % 91) < 8 or abs((g.yMin + 12) % 91) > 83 else range(0, 91, 9)):
            on = []; score = 0
            for i in range(int((g.xMin - 60 - px) // P) - 1, int((g.xMax - 60 - px) // P) + 2):
                for j in range(int((g.yMin + 12 - py) // P) - 1, int((g.yMax + 12 - py) // P) + 2):
                    cx, cy = 60 + px + P * (i + .5), -12 + py + P * (j + .5); v = cov(cx, cy)
                    if v > .5: on.append((cx, cy))
                    score += abs(v - .5)
                    if v > .5: score += .05
                    elif v > .1: score -= v
            score -= (px > 0) * .02
            if on and (best is None or score > best[0]): best = (score, on)
    return best[1] if best else []
pen = TTGlyphPen(None); k = DOT / math.cos(math.pi / 8)
pts = [(k * math.cos(a), k * math.sin(a)) for a in [-(i + .5) * math.pi / 4 for i in range(8)]]
pen.qCurveTo(*[(round(x), round(y)) for x, y in pts], None); pen.closePath()
new = {}
for name in font.getGlyphOrder():
    if glyf[name].numberOfContours != 0: new[name] = cells(name)
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
from art import A, cells as drawn
order = font.getGlyphOrder()
for ch, art in A.items():
    on, width = drawn(art); name = 'pgd%04X' % ord(ch); new[name] = on
    glyf[name] = Glyph(); font['hmtx'][name] = (round(91 * width + 120), 60)
    for t in font['cmap'].tables:
        if t.isUnicode(): t.cmap[ord(ch)] = name
glyf['pgdot'] = pen.glyph(); font['hmtx']['pgdot'] = (91, -int(DOT))
for name, on in new.items():
    g = Glyph(); g.numberOfContours = -1 if on else 0
    if on:
        g.components = []
        for x, y in sorted(on):
            c = GlyphComponent(); c.glyphName = 'pgdot'; c.x, c.y = round(x), round(y); c.flags = 0x4; g.components.append(c)
    glyf[name] = g
    if on: g.recalcBounds(glyf); font['hmtx'][name] = (font['hmtx'][name][0], g.xMin)
for t in ('fpgm', 'prep', 'cvt ', 'gasp', 'DSIG', 'STAT', 'avar', 'fvar', 'gvar', 'MVAR', 'HVAR', 'GPOS', 'GSUB', 'GDEF'):
    if t in font: del font[t]
for r in font['name'].names:
    if r.nameID in (1, 3, 4, 6, 16): r.string = str(r).replace('Primm Grid', 'Primm Dots').replace('PrimmGrid', 'PrimmDots')
if 'post' in font: font['post'].formatType = 3
font.save(out); print(out, len(new), sum(map(len, new.values())))
