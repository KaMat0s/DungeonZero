"""Elementos desenhados quadro a quadro sobre as folhas dos inimigos das Cavernas e da Fundição (1.4.1).

As folhas antigas moviam partes recortadas da arte oficial. Aqui cada quadro ganha o que não é "parte girada":
  * Cavernas — brilho correndo pelos cristais, esporos e bolhas subindo, brasas de corrupção, poeira, fiapos de
    sombra; Fundição — engrenagens girando (desenhadas a cada quadro, dente por dente), correntes balançando elo por
    elo, vapor dos pistões, metal aquecido pulsando, runas acendendo, gotas de escória, ondas do sino, mercúrio;
  * quebra de postura (clipe novo 'posture'): estilhaços dourados saindo do peito;
  * atordoamento ('stagger'): estrelas girando em volta da cabeça;
  * mortes por anatomia: respingos (gosma), estilhaços (cristal, espelho, sino), entulho (pedra, ferro), faíscas
    (máquinas) e partículas subindo (energia).
Tudo é determinístico (mesma folha a cada execução) e desenhado com pixels inteiros, sem suavização.
"""
import colorsys
import math

import numpy as np

OUT = (18, 12, 20)
VIOLET_GLINT = (238, 214, 255)
STAR = [(255, 236, 140), (255, 250, 220)]
SPORE = (196, 140, 255)
EMBER = (220, 120, 255)
DUST = (150, 132, 120)
STEAM = (214, 214, 222)
ORANGE = (255, 170, 70)
TEAL = (120, 235, 225)
SILVER = (220, 226, 236)
GOLD = (255, 214, 92)


# ------------------------------------------------------------------ máscaras por cor
def _hsv(frame):
    rgb = frame[..., :3].astype(np.float32) / 255.0
    mx = rgb.max(-1)
    mn = rgb.min(-1)
    d = mx - mn + 1e-6
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    h = np.where(mx == r, ((g - b) / d) % 6, np.where(mx == g, (b - r) / d + 2, (r - g) / d + 4)) / 6.0
    s = np.where(mx > 0, (mx - mn) / (mx + 1e-6), 0)
    return h, s, mx


def mask(frame, kind):
    a = frame[..., 3] > 0
    h, s, v = _hsv(frame)
    if kind == 'violet':
        return a & (h > 0.70) & (h < 0.92) & (s > 0.35) & (v > 0.45)
    if kind == 'orange':
        return a & (h > 0.02) & (h < 0.14) & (s > 0.5) & (v > 0.55)
    if kind == 'teal':
        return a & (h > 0.42) & (h < 0.56) & (s > 0.3) & (v > 0.45)
    if kind == 'silver':
        return a & (s < 0.14) & (v > 0.68)
    raise ValueError(kind)


def bbox(frame):
    ys, xs = np.nonzero(frame[..., 3] > 0)
    if len(xs) == 0:
        return 0, 0, frame.shape[1] - 1, frame.shape[0] - 1
    return xs.min(), ys.min(), xs.max(), ys.max()


# ------------------------------------------------------------------ primitivas
def put(frame, x, y, col, a=255):
    x, y = int(round(x)), int(round(y))
    if 0 <= x < frame.shape[1] and 0 <= y < frame.shape[0]:
        if a >= 255 or frame[y, x, 3] == 0:
            frame[y, x, :3] = col
            frame[y, x, 3] = max(int(frame[y, x, 3]), a)
        else:
            k = a / 255.0
            frame[y, x, :3] = (frame[y, x, :3] * (1 - k) + np.array(col) * k).astype(np.uint8)


def dot(frame, x, y, col, size=1, outline=True):
    if outline:
        for dx in range(-1, size + 1):
            for dy in range(-1, size + 1):
                xx, yy = int(round(x)) + dx, int(round(y)) + dy
                if 0 <= xx < frame.shape[1] and 0 <= yy < frame.shape[0] and frame[yy, xx, 3] == 0:
                    frame[yy, xx, :3] = OUT
                    frame[yy, xx, 3] = 200
    for dx in range(size):
        for dy in range(size):
            put(frame, x + dx, y + dy, col)


def plus(frame, x, y, cols):
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        xx, yy = int(round(x)) + dx, int(round(y)) + dy
        if 0 <= xx < frame.shape[1] and 0 <= yy < frame.shape[0]:
            frame[yy, xx, :3] = cols[1] if (dx, dy) == (0, 0) else cols[0]
            frame[yy, xx, 3] = 255


def line(frame, x0, y0, x1, y1, col):
    n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
    for i in range(n + 1):
        t = i / max(1, n)
        put(frame, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, col)


def lighten(frame, m, k, to=(255, 255, 255)):
    rgb = frame[..., :3].astype(np.float32)
    rgb[m] = rgb[m] + (np.array(to, np.float32) - rgb[m]) * k
    frame[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)


def scale_v(frame, m, k):
    rgb = frame[..., :3].astype(np.float32)
    rgb[m] = rgb[m] * k
    frame[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)


def gear(frame, cx, cy, r, teeth, ang, col=(150, 120, 90), dark=(84, 62, 48), hub=(220, 170, 90)):
    """Engrenagem desenhada no ângulo do quadro: anel, dentes, raios e cubo."""
    for y in range(int(cy - r - 3), int(cy + r + 4)):
        for x in range(int(cx - r - 3), int(cx + r + 4)):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = (math.atan2(dy, dx) - ang) % (2 * math.pi)
            tooth = (a / (2 * math.pi) * teeth) % 1.0 < 0.5
            if d <= r + (1.6 if tooth else 0):
                shade = col if (dx - dy) < 0 else dark
                if d > r - 1.2 or d < 1.6:
                    shade = dark if d > r - 1.2 else hub
                put(frame, x, y, shade)
    for k in range(3):   # raios
        a = ang + k * 2 * math.pi / 3
        line(frame, cx, cy, cx + math.cos(a) * (r - 1.5), cy + math.sin(a) * (r - 1.5), dark)
    put(frame, cx, cy, hub)


def chain(frame, p0, p1, sag, phase, col=(170, 150, 120), dark=(70, 56, 46)):
    """Corrente elo por elo numa curva que balança com a fase."""
    (x0, y0), (x1, y1) = p0, p1
    n = max(3, int(math.hypot(x1 - x0, y1 - y0) / 2.2))
    for i in range(n + 1):
        t = i / n
        x = x0 + (x1 - x0) * t + math.sin(phase + t * 3.1) * sag * 0.25
        y = y0 + (y1 - y0) * t + math.sin(t * math.pi) * sag
        if i % 2 == 0:
            put(frame, x, y, col)
            put(frame, x + 1, y, dark)
        else:
            put(frame, x, y, dark)
            put(frame, x, y + 1, col)


def ring(frame, cx, cy, rx, ry, col, a=255, step=1):
    n = int(2 * math.pi * max(rx, ry))
    for i in range(0, n, step):
        t = i / n * 2 * math.pi
        put(frame, cx + math.cos(t) * rx, cy + math.sin(t) * ry, col, a)


# ------------------------------------------------------------------ partículas determinísticas
def rising(frame, box, i, count, col, n=5, rise=14, seed=1, size=1):
    x0, y0, x1, y1 = box
    w = max(1, x1 - x0)
    for k in range(n):
        ph = ((k * 0.37 + seed * 0.13) + i / max(1, count)) % 1.0
        x = x0 + ((k * 37 + seed * 11) % w) + math.sin(ph * 6.28 + k) * 1.5
        y = y1 - ph * rise
        if ph < 0.85:
            dot(frame, x, y, col, size, outline=False)


def falling(frame, box, i, count, col, n=4, fall=10, seed=2):
    x0, y0, x1, y1 = box
    w = max(1, x1 - x0)
    for k in range(n):
        ph = ((k * 0.29 + seed * 0.17) + i / max(1, count)) % 1.0
        x = x0 + ((k * 23 + seed * 7) % w)
        y = y0 + ph * fall
        put(frame, x, y, col)


def burst(frame, cx, cy, t, col, n=10, speed=16, gravity=10, seed=3, size=1, shard=False):
    """Pedaços saindo do centro; t de 0 a 1."""
    for k in range(n):
        a = (k / n) * 2 * math.pi + seed * 0.7 + (k % 3) * 0.21
        v = speed * (0.6 + ((k * 7 + seed) % 5) / 10.0)
        x = cx + math.cos(a) * v * t
        y = cy + math.sin(a) * v * t * 0.7 + gravity * t * t
        if t >= 1.0:
            continue
        if shard:
            put(frame, x, y, col)
            put(frame, x + math.cos(a), y + math.sin(a), col)
            put(frame, x - math.cos(a), y - math.sin(a), (255, 255, 255) if k % 2 else col)
        else:
            dot(frame, x, y, col, size, outline=size > 1)


# ------------------------------------------------------------------ elementos por espécie
SPECIES = {
    # Cavernas da Corrupção: cristais, esporos, corrupção, poeira, sombra
    'slime': dict(bubbles=SPORE, death='splat'),
    'bug': dict(glint=True, death='shatter', shard=(200, 150, 255)),
    'skeleton': dict(embers=EMBER, death=None),
    'goblin': dict(embers=None, death=None, glint=True),
    'golem': dict(glint=True, dust=True, death='crumble', debris=(110, 96, 106)),
    'crawler': dict(glint=True, death='shatter', shard=(200, 150, 255)),
    'knight': dict(glint=True, embers=EMBER, death=None),
    'caster': dict(motes=SPORE, death='motes'),
    'stalker': dict(wisps=(60, 40, 80), glint=True, death='motes', mote=(120, 90, 160)),
    'sentinel': dict(glint=True, dust=True, death='crumble', debris=(120, 100, 140), shard=(200, 150, 255)),
    # Fundição das Frequências: engrenagens, pistões, correntes, metal aquecido, runas
    'warden': dict(heat=True, runes=True, death='sparks'),
    'riveter': dict(heat=True, gears=[(0.5, 0.42, 4.5, 8)], death='sparks'),
    'harpooner': dict(heat=True, chains=[((0.95, 0.56), (0.30, 0.42), 4)], death='sparks'),
    'bellows': dict(heat=True, gears=[(0.30, 0.35, 6.0, 10)], drips=ORANGE, death='crumble',
                    debris=(96, 80, 70)),
    'bell': dict(runes=True, death='shatter', shard=(200, 170, 110), rings=TEAL),
    'presser': dict(heat=True, gears=[(0.22, 0.34, 5.0, 9), (0.78, 0.34, 5.0, 9)], steam=True, death='crumble',
                    debris=(100, 90, 86)),
    'weaver': dict(heat=True, chains=[((0.12, 0.62), (0.82, 0.40), 6)], runes=True, death='motes', mote=ORANGE),
    'mirror': dict(mercury=True, runes=True, death='shatter', shard=SILVER),
    # Criptas (1.4.1): só o retorno de combate comum a todos os biomas (estilhaços da quebra de postura e estrelas do
    # atordoamento); a arte e as mortes das Criptas continuam as da 1.4
    'crypt_slime': dict(death=None),
    'crypt_skeleton': dict(death=None),
    'crypt_goblin': dict(death=None),
    'crypt_keeper': dict(death=None),
    # Chefes da Fundição (1.4.1): engrenagens dos ombros, vapor e fornalha (Varkos); runas, engrenagens dos braços e
    # ondas de frequência (Axioma)
    'varkos': dict(heat=True, gears=[(0.16, 0.30, 6.0, 10), (0.84, 0.30, 6.0, 10)], steam=True, death='crumble',
                   debris=(120, 92, 60)),
    'axioma': dict(runes=True, gears=[(0.14, 0.42, 6.5, 12), (0.86, 0.42, 6.5, 12)], rings=TEAL, death='sparks'),
    # Chefes das Cavernas (1.4.3, folhas articuladas): esporos do Mantenedor, brilho de cristal do Malakar
    'fungal': dict(bubbles=SPORE, death='motes', mote=SPORE),
    'malakar': dict(glint=True, embers=EMBER, death='shatter', shard=(220, 150, 255)),
}


def decorate(name, state, i, count, frame, pose=None):
    """Desenha os elementos do quadro i (de count) do clipe state na célula frame (array RGBA)."""
    spec = SPECIES.get(name)
    if spec is None:
        return frame
    f = frame.copy()
    t = i / max(1, count)
    x0, y0, x1, y1 = bbox(f)
    w, h = x1 - x0 + 1, y1 - y0 + 1
    dead = state == 'death'
    alive_frac = 1.0 if not dead else max(0.0, 1 - i / max(1, count - 1) * 1.6)
    head = (x0 + w * 0.55, y0 + 2)
    chest = (x0 + w * 0.5, y0 + h * 0.38)

    # ---- cores vivas: cristais, metal aquecido, runas, mercúrio
    if spec.get('glint') and alive_frac > 0:
        m = mask(f, 'violet')
        if m.any():
            ys, xs = np.mgrid[0:f.shape[0], 0:f.shape[1]]
            d = (xs + ys * 0.8 - (x0 + y0 * 0.8)) / max(1.0, w + h * 0.8)
            pos = (t * 1.4) % 1.4 - 0.2
            band = m & (np.abs(d - pos) < 0.09)
            lighten(f, band, 0.55 * alive_frac, VIOLET_GLINT)
    if spec.get('heat') and alive_frac > 0:
        m = mask(f, 'orange')
        if m.any():
            k = 0.82 + 0.3 * math.sin(t * 2 * math.pi)
            if state in ('windup', 'windup_up', 'windup_down', 'special'):
                k += 0.25 * t
            scale_v(f, m, min(1.35, k))
            if state in ('windup', 'special'):
                lighten(f, m, 0.25 * t, (255, 236, 160))
    if spec.get('runes') and alive_frac > 0:
        m = mask(f, 'teal')
        if m.any():
            ys, xs = np.mgrid[0:f.shape[0], 0:f.shape[1]]
            on = m & (((xs * 7 + ys * 3 + i * 5) % 6) < 2)
            lighten(f, on, 0.5, (220, 255, 250))
            scale_v(f, m & ~on, 0.85)
    if spec.get('mercury') and alive_frac > 0:
        m = mask(f, 'silver')
        if m.any():
            ys, xs = np.mgrid[0:f.shape[0], 0:f.shape[1]]
            wave = m & (np.abs(((ys - y0) - t * h * 1.3) % (h * 1.3) - h * 0.2) < 1.5)
            lighten(f, wave, 0.6, (255, 255, 255))

    # ---- partes mecânicas desenhadas no quadro
    for gx, gy, r, teeth in spec.get('gears', []):
        if dead and t > 0.5:
            break
        spin = t * 2 * math.pi * (2 if state in ('run', 'attack', 'special', 'windup') else 1)
        if state in ('stagger', 'posture'):
            spin = math.sin(t * 6.28) * 0.4      # emperrada
        gear(f, x0 + w * gx, y0 + h * gy, r, teeth, spin)
    for (ax, ay), (bx, by), sag in spec.get('chains', []):
        if dead and t > 0.6:
            break
        p0 = (x0 + w * ax, y0 + h * ay)
        p1 = (x0 + w * bx, y0 + h * by)
        chain(f, p0, p1, sag * (1.6 if state in ('special', 'attack') else 1), t * 2 * math.pi)
    if spec.get('steam') and state in ('windup', 'windup_up', 'windup_down', 'attack', 'attack_up',
                                         'attack_down', 'special', 'idle'):
        for k, px in enumerate((0.22, 0.78)):
            ph = (t + k * 0.5) % 1.0
            r = 1 + ph * 3
            ring(f, x0 + w * px, y0 + h * 0.2 - ph * 8, r, r * 0.8, STEAM, int(200 * (1 - ph)))
    if spec.get('drips') and not dead:
        falling(f, (x0 + int(w * 0.55), y0 + int(h * 0.62), x0 + int(w * 0.8), y1), i, count, spec['drips'], n=3,
                fall=max(4, h * 0.3))
    if spec.get('rings') and state in ('special', 'attack', 'attack_up', 'attack_down'):
        for k in range(2):
            ph = (t + k * 0.5) % 1.0
            ring(f, x0 + w * 0.5, y0 + h * 0.55, 4 + ph * w * 0.6, 2 + ph * h * 0.3, spec['rings'],
                 int(230 * (1 - ph)), step=2)

    # ---- partículas da criatura (vivas)
    if not dead:
        if spec.get('bubbles'):
            rising(f, (x0 + 3, y0 + 2, x1 - 3, y0 + h // 2), i, count, spec['bubbles'], n=4, rise=8)
        if spec.get('embers'):
            rising(f, (int(head[0]) - 3, y0 - 2, int(head[0]) + 3, y0 + 4), i, count, spec['embers'], n=2, rise=6,
                   seed=4)
        if spec.get('motes'):
            for k in range(4):
                a = t * 2 * math.pi + k * math.pi / 2
                dot(f, chest[0] + math.cos(a) * w * 0.42, chest[1] + math.sin(a) * h * 0.12, spec['motes'], 1,
                    outline=False)
        if spec.get('wisps'):
            rising(f, (x0, y1 - 6, x0 + w // 2, y1), i, count, spec['wisps'], n=4, rise=10, seed=6, size=2)
        if spec.get('dust') and state in ('walk', 'run', 'attack', 'special'):
            falling(f, (x0 + 2, y1 - 3, x1 - 2, y1), i, count, DUST, n=3, fall=3)

    # ---- quebra de postura e atordoamento
    if state == 'posture':
        if i < 3:
            burst(f, chest[0], chest[1], (i + 1) / 3.5, GOLD, n=9, speed=w * 0.5, gravity=2, seed=5, shard=True)
        if i == 0:
            ring(f, chest[0], chest[1], 5, 4, (255, 250, 220))
    if state == 'stagger':
        for k in range(3):
            a = t * 2 * math.pi + k * 2 * math.pi / 3
            sx = head[0] + math.cos(a) * max(6, w * 0.3)
            sy = head[1] - 3 + math.sin(a) * 2.5
            cols = STAR if math.sin(a) > -0.2 else [(180, 160, 100), (220, 210, 170)]
            plus(f, sx, sy, cols)

    # ---- morte por anatomia
    if dead:
        kind = spec.get('death')
        cx, cy = x0 + w * 0.5, y0 + h * 0.5
        if kind == 'splat':
            burst(f, cx, y1 - 3, t * 1.2, spec['bubbles'], n=8, speed=w * 0.6, gravity=6, seed=2, size=2)
        elif kind == 'shatter':
            burst(f, cx, cy, t * 1.15, spec.get('shard', SILVER), n=14, speed=w * 0.8, gravity=12, seed=7,
                  shard=True)
        elif kind == 'crumble':
            burst(f, cx, cy, t * 1.1, spec.get('debris', DUST), n=10, speed=w * 0.45, gravity=22, seed=9, size=2)
            falling(f, (x0, y0 + h // 2, x1, y1), i, count, DUST, n=5, fall=h * 0.4, seed=3)
        elif kind == 'sparks':
            burst(f, cx, cy, t * 1.2, ORANGE, n=10, speed=w * 0.7, gravity=14, seed=11, shard=True)
            if 0.2 < t < 0.8:
                ring(f, cx, y0 + h * 0.3 - t * 10, 2 + t * 4, 2 + t * 3, STEAM, int(180 * (1 - t)))
        elif kind == 'motes':
            rising(f, (x0, y0, x1, y1), i, count, spec.get('mote', spec.get('motes', SPORE)), n=10, rise=h * 0.7,
                   seed=8)
    return f
