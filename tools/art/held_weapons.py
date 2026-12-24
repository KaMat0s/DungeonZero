"""Armas na mão do herói (1.4.1): um sprite por arma na mesma escala de pixel do herói 32x32.

O ícone de 16x16 continua sendo o do inventário; na mão, ele era ampliado 1,1x–1,9x (pixels grossos ao lado do
herói novo, de 1x). Aqui cada arma ganha um desenho próprio na mão, com o formato da categoria (comprimento,
guarda, cabo, cabeça) e as cores tiradas do próprio ícone (lâmina, guarda, cabo, brilho) — a identidade do item
continua a mesma. Cada sprite é girado em 32 ângulos com RotSprite (ampliação Scale2x 8x, giro, redução pelo centro
de cada bloco), como pixel art e não reamostragem suave.

Saída: assets/hero/weapons/<id>.png — 32 células de 96x96, ângulo k*11,25° (0 = apontando para a direita,
sentido horário na tela), com o ponto da mão no centro (48,48) — e weapons.properties (categoria e comprimento).
"""
import math
import os

import numpy as np
from PIL import Image

from pxrig import Frame

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'hero', 'weapons')
CELL = 96
ANGLES = 32
DOWN = 6           # RotSprite: amplia 8x e reduz 6x -> arma 4/3 maior, na escala do herói de 64 px
OUTLINE = (20, 13, 24)


# ---------------------------------------------------------------- cores a partir do ícone
def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def sat(c):
    return max(c) - min(c)


def analyze_icon(img):
    """Eixo do cabo para a ponta e cores por trecho (cabo, guarda, lâmina/cabeça)."""
    a = np.array(img.convert('RGBA'))
    if a.shape[0] == 32:
        a = a[::2, ::2]
    ys, xs = np.nonzero(a[:, :, 3] > 40)
    pts = np.stack([xs + 0.5, ys + 0.5], 1)
    c = pts.mean(0)
    cov = np.cov((pts - c).T)
    w, v = np.linalg.eigh(cov)
    ax = v[:, np.argmax(w)]
    if ax[1] > 0 or (abs(ax[1]) < 1e-6 and ax[0] < 0):
        ax = -ax
    proj = (pts - c) @ ax
    t = (proj - proj.min()) / max(1e-6, proj.max() - proj.min())
    cols = [tuple(int(x) for x in a[y, x, :3]) for x, y in zip(xs, ys)]
    groups = {'handle': [], 'guard': [], 'blade': []}
    for col, tt in zip(cols, t):
        if lum(col) < 30:       # contorno do ícone
            continue
        groups['handle' if tt < 0.22 else 'guard' if tt < 0.42 else 'blade'].append(col)
    return groups


def ramp_of(colors, fallback):
    """Rampa [realce, claro, médio, escuro] a partir das cores de um trecho."""
    if len(colors) < 2:
        colors = colors + [fallback]
    s = sorted(colors, key=lum)
    lo = s[int(len(s) * 0.15)]
    mid = s[len(s) // 2]
    hi = s[min(len(s) - 1, int(len(s) * 0.9))]
    if lum(hi) - lum(lo) < 30:
        lo = tuple(int(x * 0.62) for x in mid)
        hi = tuple(min(255, int(x * 1.3) + 12) for x in mid)
    hl = tuple(min(255, int(x * 1.18) + 22) for x in hi)
    dark = tuple(int(x * 0.7) for x in lo)
    return [hl, hi, mid, lo if lum(lo) > 40 else dark]


def accent_of(colors, fallback):
    if not colors:
        return fallback
    return max(colors, key=lambda c: sat(c) * 2 + lum(c))


def palette(img):
    g = analyze_icon(img)
    blade = ramp_of(g['blade'], (170, 172, 186))
    handle = ramp_of(g['handle'] or g['guard'], (110, 70, 44))
    guard_c = accent_of(g['guard'] or g['blade'], (210, 160, 60))
    guard = [tuple(min(255, int(x * 1.25) + 10) for x in guard_c), guard_c,
             tuple(int(x * 0.75) for x in guard_c), tuple(int(x * 0.5) for x in guard_c)]
    glow = accent_of(g['blade'], blade[1])
    return blade, guard, handle, glow


# ---------------------------------------------------------------- moldes (apontando para a direita, mão em x=0)
def template(cat, pal, wid):
    blade, guard, handle, glow = pal
    f = Frame(80, 40)
    ox, oy = 20, 20         # ponto da mão (cabo)
    B = f.part('blade', blade, 2)
    G = f.part('guard', guard, 3)
    Hd = f.part('handle', handle, 1)

    def hrow(part, x0, x1, y, c=2):
        for x in range(x0, x1 + 1):
            part.put(ox + x, oy + y, c)

    def blade_shape(x0, length, width, tip=3, curve=0.0, c_hi=1, c_lo=3):
        """Lâmina reta ou curva: linha de cima clara, de baixo escura, ponta afinando."""
        for i in range(length):
            x = x0 + i
            bend = int(round(curve * (i / max(1, length - 1)) ** 2 * length))
            wv = width if i < length - tip else max(1, int(round(width * (length - i) / (tip + 1))))
            for j in range(wv):
                y = -(wv // 2) + j - bend
                cc = c_hi if j == 0 else (c_lo if j == wv - 1 and wv > 2 else 2)
                B.put(ox + x, oy + y, cc)
        for i in range(0, length - tip, 3):    # brilho do fio
            bend = int(round(curve * (i / max(1, length - 1)) ** 2 * length))
            B.put(ox + x0 + i, oy - (width // 2) - bend, 0)

    if cat == 'SWORD':
        hrow(Hd, -3, 1, 0)
        hrow(Hd, -3, 1, 1, 3)
        G.rect(ox - 5, oy, ox - 4, oy + 1)          # pomo
        G.rect(ox + 2, oy - 3, ox + 3, oy + 4)
        blade_shape(4, 16, 4, tip=4)
        for i in range(5, 16):                      # sulco central
            B.put(ox + i, oy + 0, 3 if i % 2 else 2)
        length = 20
    elif cat == 'GREATSWORD':
        hrow(Hd, -4, 2, 0)
        hrow(Hd, -4, 2, 1, 3)
        Hd.put(ox - 5, oy, 1)
        G.rect(ox + 3, oy - 4, ox + 4, oy + 4)
        blade_shape(5, 22, 5, tip=4)
        length = 27
    elif cat == 'DAGGER':
        hrow(Hd, -2, 0, 0)
        G.rect(ox + 1, oy - 2, ox + 1, oy + 2)
        blade_shape(2, 8, 2, tip=2)
        length = 10
    elif cat == 'DUAL_BLADES':
        hrow(Hd, -2, 0, 0)
        G.rect(ox + 1, oy - 2, ox + 1, oy + 1)
        blade_shape(2, 10, 2, tip=3, curve=0.18)
        length = 12
    elif cat == 'SABER':
        hrow(Hd, -3, 1, 0)
        G.rect(ox + 2, oy - 2, ox + 2, oy + 2)
        G.line(ox - 2, oy + 2, ox + 2, oy + 2)    # guarda de mão (arco)
        blade_shape(3, 16, 3, tip=4, curve=0.14)
        length = 19
    elif cat == 'RAPIER':
        hrow(Hd, -3, 1, 0)
        G.ellipse(ox + 2, oy + 0.5, 1.8, 2.6)      # copo
        G.erase([(ox + 2, oy)])
        blade_shape(4, 19, 1, tip=2, c_hi=1)
        B.put(ox + 4, oy + 1, 3)
        length = 23
    elif cat == 'AXE':
        hrow(Hd, -4, 17, 0)
        hrow(Hd, -4, 17, 1, 3)
        B.poly([(ox + 12, oy - 2), (ox + 15, oy - 8), (ox + 19, oy - 9), (ox + 21, oy - 4), (ox + 21, oy + 5),
                (ox + 19, oy + 10), (ox + 15, oy + 9), (ox + 12, oy + 3)])
        for y in range(-8, 10):                     # fio claro
            if (ox + 21, oy + y) in B.pix:
                B.put(ox + 21, oy + y, 0)
            elif (ox + 20, oy + y) in B.pix:
                B.put(ox + 20, oy + y, 0)
        B.line(ox + 15, oy - 6, ox + 15, oy + 7, 3)  # bisel
        G.rect(ox + 11, oy - 2, ox + 13, oy + 3)
        G.rect(ox + 7, oy - 3, ox + 9, oy - 3)      # ponta de trás
        length = 21
    elif cat == 'HAMMER':
        hrow(Hd, -4, 16, 0)
        hrow(Hd, -4, 16, 1, 3)
        B.rect(ox + 14, oy - 6, ox + 21, oy + 7)
        for y in range(-6, 8):
            B.put(ox + 21, oy + y, 0 if y < 0 else 1)   # face de impacto
            B.put(ox + 14, oy + y, 3)
        G.rect(ox + 16, oy - 6, ox + 17, oy + 7)       # cinta
        G.rect(ox + 13, oy - 2, ox + 13, oy + 3)
        Hd.rect(ox - 5, oy - 1, ox - 4, oy + 2)
        length = 22
    elif cat == 'SPEAR':
        hrow(Hd, -8, 22, 0)
        hrow(Hd, -8, 22, 1, 3)
        B.poly([(ox + 22, oy - 2), (ox + 26, oy - 2), (ox + 31, oy), (ox + 31, oy + 1), (ox + 26, oy + 3),
                (ox + 22, oy + 3)])
        for x in range(23, 31):
            B.put(ox + x, oy, 0 if x < 29 else 1)        # nervura
        G.rect(ox + 20, oy - 1, ox + 21, oy + 2)
        length = 31
    elif cat == 'HALBERD':
        hrow(Hd, -8, 22, 0)
        hrow(Hd, -8, 22, 1, 3)
        B.poly([(ox + 17, oy - 6), (ox + 22, oy - 4), (ox + 22, oy - 1), (ox + 17, oy - 1)])
        B.poly([(ox + 22, oy - 1), (ox + 28, oy), (ox + 28, oy + 1), (ox + 22, oy + 2)])
        B.rect(ox + 17, oy + 2, ox + 18, oy + 4, 3)
        G.rect(ox + 19, oy - 1, ox + 21, oy + 2)
        length = 29
    elif cat == 'SCYTHE':
        hrow(Hd, -8, 20, 0)
        hrow(Hd, -8, 20, 1, 3)
        for i in range(13):          # lâmina curva voltando para trás
            x = 20 - int(round(i * 0.95))
            y = -1 - int(round(math.sin(i / 12 * math.pi * 0.55) * 7))
            B.put(ox + x, oy + y, 1)
            B.put(ox + x, oy + y + 1, 2)
            if i < 9:
                B.put(ox + x, oy + y + 2, 3)
        G.rect(ox + 19, oy - 1, ox + 21, oy + 2)
        length = 22
    elif cat == 'FLAIL':
        hrow(Hd, -3, 6, 0)
        hrow(Hd, -3, 6, 1, 3)
        G.rect(ox + 7, oy - 1, ox + 7, oy + 2)
        for k in range(4):           # corrente
            G.put(ox + 9 + k * 2, oy + (k % 2), 2)
            G.put(ox + 10 + k * 2, oy + (k % 2), 3)
        B.ellipse(ox + 19.5, oy + 0.5, 3.2, 3.2)
        for dx, dy in ((0, -4), (4, 0), (0, 4), (-4, 0)):
            B.put(ox + 19 + dx + (dx > 0), oy + dy + (dy > 0), 1)
        length = 23
    elif cat == 'CROSSBOW':
        hrow(Hd, -4, 10, 0)
        hrow(Hd, -4, 10, 1, 3)
        Hd.rect(ox - 5, oy - 1, ox - 3, oy + 2)
        B.line(ox + 9, oy - 7, ox + 11, oy)
        B.line(ox + 11, oy + 1, ox + 9, oy + 8)
        B.line(ox + 8, oy - 7, ox + 10, oy)
        B.line(ox + 10, oy + 1, ox + 8, oy + 8)
        G.line(ox + 8, oy - 6, ox + 3, oy, 1)       # corda
        G.line(ox + 3, oy + 1, ox + 8, oy + 7, 1)
        G.rect(ox + 11, oy, ox + 12, oy + 1)
        length = 13
    elif cat == 'GAUNTLETS':
        # garra/soqueira presa ao punho: placas dos nós dos dedos e pontas para a frente
        B.rect(ox - 1, oy - 2, ox + 2, oy + 2)
        for k in (-2, 0, 2):
            B.line(ox + 3, oy + k, ox + 5, oy + k, 1)
        G.rect(ox - 2, oy - 2, ox - 2, oy + 2)
        length = 6
    else:
        raise ValueError(cat)
    return f.render(outline=OUTLINE, inner=False), (ox, oy), length


# ---------------------------------------------------------------- RotSprite
def scale2x(a):
    """EPX/Scale2x num array HxWx4 (repete só cores da própria arte)."""
    h, w, _ = a.shape
    p = np.pad(a, ((1, 1), (1, 1), (0, 0)), mode='edge')
    B = p[0:h, 1:w + 1]
    D = p[1:h + 1, 0:w]
    E = p[1:h + 1, 1:w + 1]
    F = p[1:h + 1, 2:w + 2]
    Hh = p[2:h + 2, 1:w + 1]
    eq = lambda x, y: np.all(x == y, axis=2)
    c1 = ~eq(B, Hh) & ~eq(D, F)
    e0 = np.where((c1 & eq(D, B))[..., None], D, E)
    e1 = np.where((c1 & eq(B, F))[..., None], F, E)
    e2 = np.where((c1 & eq(D, Hh))[..., None], D, E)
    e3 = np.where((c1 & eq(Hh, F))[..., None], F, E)
    out = np.zeros((h * 2, w * 2, 4), a.dtype)
    out[0::2, 0::2] = e0
    out[0::2, 1::2] = e1
    out[1::2, 0::2] = e2
    out[1::2, 1::2] = e3
    return out


def rotsprite(img, pivot, angle):
    """Gira img em volta de pivot (sentido horário na tela) e devolve célula CELLxCELL com o pivô no centro.

    Amplia 8x com Scale2x, gira por vizinho mais próximo e reduz 6x (amostra o centro de cada bloco): a arma fica
    4/3 maior, na escala do herói, sem reamostragem suave."""
    a = np.array(img)
    for _ in range(3):
        a = scale2x(a)
    big = Image.fromarray(a)
    k = 8
    px, py = pivot[0] * k + k / 2, pivot[1] * k + k / 2
    side = CELL * DOWN
    canvas = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    canvas.paste(big, (int(side / 2 - px), int(side / 2 - py)))
    rot = canvas.rotate(-angle, resample=Image.NEAREST, center=(side / 2, side / 2))
    return rot.resize((CELL, CELL), Image.NEAREST)


def build(icons_dir, csv_path, out_dir=OUT):
    os.makedirs(out_dir, exist_ok=True)
    props = ['# Gerado por tools/art/held_weapons.py: armas na mão do herói (32 ângulos, mão no centro)',
             f'cell={CELL}', f'angles={ANGLES}']
    previews = []
    for line in open(csv_path, encoding='utf-8'):
        wid, cat = line.strip().split(';')[:2]
        icon = Image.open(os.path.join(icons_dir, wid + '.png')).convert('RGBA')
        img, piv, length = template(cat, palette(icon), wid)
        sheet = Image.new('RGBA', (CELL * ANGLES, CELL), (0, 0, 0, 0))
        for k in range(ANGLES):
            sheet.alpha_composite(rotsprite(img, piv, k * 360.0 / ANGLES), (k * CELL, 0))
        sheet.save(os.path.join(out_dir, wid + '.png'))
        props.append(f'{wid}={cat};{length}')
        previews.append((wid, cat, img))
    with open(os.path.join(out_dir, 'weapons.properties'), 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(props) + '\n')
    return previews


if __name__ == '__main__':
    import sys
    prev = build(sys.argv[1], os.path.join(sys.argv[1], 'weapons.csv'), sys.argv[2] if len(sys.argv) > 2 else OUT)
    cols = 5
    sheet = Image.new('RGBA', (cols * 84, ((len(prev) + cols - 1) // cols) * 44), (38, 32, 46, 255))
    for i, (wid, cat, img) in enumerate(prev):
        sheet.alpha_composite(img, ((i % cols) * 84 + 2, (i // cols) * 44 + 2))
    sheet.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST).save('/tmp/h32/held_preview.png')
    print(len(prev))
