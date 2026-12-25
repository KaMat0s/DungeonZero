"""Rig articulado (1.4.2) — demonstração para aprovação artística dos inimigos revistos.

Diferente da 1.4.1 (recortes deslocados e girados alguns graus + camada de efeitos), aqui cada criatura é um boneco
articulado com hierarquia (ombro → braço → mão → arma), poses-chave desenhadas para cada estado (antecipação,
golpe, acompanhamento, recuperação, morte), arcos de movimento (rastro da arma no golpe), compressão e estiramento
do corpo, e mortes físicas (partes que caem, quicam e assentam). Onde uma parte sai do lugar, o corpo por trás é
preenchido com as cores vizinhas da própria arte (reconstrução + paleta da criatura), em vez de um buraco ou de uma
cópia escurecida da parte.

O giro usa o RotSprite (Scale2x duas vezes + vizinho mais próximo), como no restante do jogo: nenhuma cor nova entra
na arte a não ser as do próprio sprite (e o brilho/rastro em cores da paleta dele).

Uso: python3 rig142.py  → docs/inimigos-demo-1.4.2*.gif e .png (não altera os assets do jogo: é a demonstração).
"""
import math
import os

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

from cavern_anim import scale2x, poly_mask

UP = 4


def affine(dx=0.0, dy=0.0, ang=0.0, px=0.0, py=0.0, sx=1.0, sy=1.0):
    c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    to = np.array([[1, 0, -px], [0, 1, -py], [0, 0, 1]], float)
    sc = np.array([[sx, 0, 0], [0, sy, 0], [0, 0, 1]], float)
    rot = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], float)
    back = np.array([[1, 0, px + dx], [0, 1, py + dy], [0, 0, 1]], float)
    return back @ rot @ sc @ to


def over(dst, src):
    a = src[..., 3:4] > 0
    return np.where(a, src, dst)


def palette_of(img):
    px = img[img[..., 3] > 0][:, :3]
    cols = np.unique(px, axis=0)
    return cols.astype(np.int32)


def quantize(rgb, pal):
    """Cada cor vai para a mais próxima da paleta da criatura."""
    flat = rgb.reshape(-1, 3).astype(np.int32)
    d = ((flat[:, None, :] - pal[None, :, :]) ** 2).sum(2)
    return pal[d.argmin(1)].reshape(rgb.shape).astype(np.uint8)


def shade(rgb, f, pal):
    """Escurece (f<0) ou clareia (f>0, para o tom mais claro da paleta) e volta para a paleta."""
    x = rgb.astype(np.float32)
    if f < 0:
        x = x * (1 + f)
    else:
        top = pal[pal.sum(1).argmax()].astype(np.float32)
        x = x + (top - x) * f
    return quantize(np.clip(x, 0, 255).astype(np.uint8), pal)


class Rig:
    """Boneco articulado sobre um sprite.

    parts: lista de dict(name, poly, pivot, parent=None, z, fill=True) — 'poly' em pixels do sprite; a parte mais à
    frente (z maior) fica com o pixel disputado; 'fill' reconstrói o corpo por trás quando a parte sai do lugar.
    """

    def __init__(self, path, parts, pad=(28, 34, 28, 14), anchor=None):
        img = np.array(Image.open(path).convert('RGBA'))
        self.src = img
        self.h, self.w = img.shape[:2]
        self.pal = palette_of(img)
        self.dark = self.pal[self.pal.sum(1).argmin()]
        self.pl, self.pt, self.pr, self.pb = pad
        self.cw, self.ch = self.w + self.pl + self.pr, self.h + self.pt + self.pb
        self.anchor = anchor or (self.w / 2.0, self.h - 0.5)
        opaque = img[..., 3] > 0
        claimed = np.zeros_like(opaque)
        self.parts = {}
        self.order = []
        for p in sorted(parts, key=lambda p: -p['z']):
            m = poly_mask(p['poly'], self.w, self.h) & opaque & ~claimed
            claimed |= m
            layer = np.where(m[..., None], img, 0).astype(np.uint8)
            self.parts[p['name']] = dict(p, mask=m, layer=layer)
        for p in parts:
            self.order.append(p['name'])
        body = np.where((opaque & ~claimed)[..., None], img, 0).astype(np.uint8)
        # reconstrução por trás das partes que saem do lugar (só dentro da silhueta do corpo)
        fill = np.zeros_like(opaque)
        for p in self.parts.values():
            if p.get('fill', True):
                fill |= p['mask']
        body_alpha = (body[..., 3] > 0).astype(np.uint8)
        hull = cv2.morphologyEx(body_alpha, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8)) > 0
        hole = fill & hull
        if hole.any():
            rgb = cv2.inpaint(np.ascontiguousarray(body[..., :3]), hole.astype(np.uint8), 3, cv2.INPAINT_TELEA)
            rgb = shade(rgb, -0.25, self.pal)
            body[hole, :3] = rgb[hole]
            body[hole, 3] = 255
        self.body = body
        self.cache = {}

    def _up(self, key, layer):
        if key not in self.cache:
            self.cache[key] = scale2x(scale2x(layer))
        return self.cache[key]

    def _render(self, layer4, mat):
        inv = np.linalg.inv(mat)
        ys, xs = np.mgrid[0:self.ch, 0:self.cw]
        cx = xs + 0.5 - self.pl
        cy = ys + 0.5 - self.pt
        sx = inv[0, 0] * cx + inv[0, 1] * cy + inv[0, 2]
        sy = inv[1, 0] * cx + inv[1, 1] * cy + inv[1, 2]
        ix = np.floor(sx * UP).astype(int)
        iy = np.floor(sy * UP).astype(int)
        h4, w4 = layer4.shape[:2]
        ok = (ix >= 0) & (iy >= 0) & (ix < w4) & (iy < h4)
        out = np.zeros((self.ch, self.cw, 4), np.uint8)
        out[ok] = layer4[iy[ok], ix[ok]]
        return out

    def world(self, pose, name):
        p = self.parts[name]
        t = pose.get(name, {})
        local = affine(t.get('dx', 0), t.get('dy', 0), t.get('ang', 0), p['pivot'][0], p['pivot'][1],
                       t.get('sx', 1), t.get('sy', 1))
        parent = p.get('parent')
        return (self.world(pose, parent) if parent else self.root(pose)) @ local

    def root(self, pose):
        r = pose.get('root', {})
        ax, ay = self.anchor
        return affine(r.get('dx', 0), r.get('dy', 0), r.get('ang', 0), ax, ay, r.get('sx', 1), r.get('sy', 1))

    def point(self, pose, name, x, y):
        m = self.world(pose, name)
        v = m @ np.array([x, y, 1.0])
        return v[0] + self.pl, v[1] + self.pt

    def frame(self, pose, smear=None, glow=None, hide=()):
        """pose: {'root': {...}, parte: {dx, dy, ang, sx, sy}}; smear: (parte, pose_anterior, passos, cor);
        glow: {parte: força 0..1} (clareia para o tom mais claro da paleta)."""
        out = np.zeros((self.ch, self.cw, 4), np.uint8)
        layers = [(-100, None)] + sorted(((pose.get(n, {}).get('z', self.parts[n]['z']), n) for n in self.order),
                                         key=lambda t: t[0])
        for z, name in layers:
            if name is None:
                out = over(out, self._render(self._up('body', self.body), self.root(pose)))
                continue
            if name in hide:
                continue
            if smear and smear[0] == name:
                # rastro do golpe: só a ponta (a metade mais longe do pivô) em posições intermediárias, com
                # pontilhado que rareia para trás — um arco, não um bloco
                part, prev, steps, color = smear
                tip = self._tip_layer(name)
                ys, xs = np.mgrid[0:self.ch, 0:self.cw]
                for k in range(steps, 0, -1):
                    f = k / (steps + 1)
                    mid = blend(prev, pose, 1 - f)
                    ghost = self._render(self._up((name, 'tip'), tip), self.world(mid, name))
                    a = (ghost[..., 3] > 0) & (out[..., 3] == 0)
                    keep = ((xs + ys + k) % k) == 0 if k > 1 else np.ones_like(a)
                    m = a & keep
                    out[m, :3] = color
                    out[m, 3] = 255
            layer = self.parts[name]['layer']
            g = (glow or {}).get(name, 0)
            key = name
            if g > 0:
                lay = layer.copy()
                m = lay[..., 3] > 0
                # 1.4.3: só os pixels claros da parte acendem (cristal, brasa, runa); o contorno e o fundo escuro do
                # recorte continuam escuros — antes a parte inteira clareava e virava um bloco
                lum = lay[..., :3].astype(np.int32).sum(2)
                if m.any():
                    m &= lum >= np.percentile(lum[m], 45)
                lay[m, :3] = shade(lay[m, :3][None], min(g, 0.6), self.pal)[0]
                layer, key = lay, (name, round(g, 2))
            out = over(out, self._render(self._up(key, layer), self.world(pose, name)))
        return out

    def _tip_layer(self, name):
        p = self.parts[name]
        lay = p['layer'].copy()
        ys, xs = np.nonzero(lay[..., 3] > 0)
        if len(xs) == 0:
            return lay
        px, py = p['pivot']
        d = np.hypot(xs - px, ys - py)
        cut = d < d.max() * 0.45
        lay[ys[cut], xs[cut], 3] = 0
        return lay

    def outline(self, img):
        """Contorno escuro de 1 px onde a silhueta ficou sem borda depois dos giros."""
        a = img[..., 3] > 0
        grown = cv2.dilate(a.astype(np.uint8), np.ones((3, 3), np.uint8)) > 0
        edge = grown & ~a
        out = img.copy()
        # só fecha a borda onde o pixel vizinho dentro é claro (a arte já tem contorno escuro na maior parte)
        lum = img[..., :3].astype(int).sum(2)
        near_light = cv2.dilate(((lum > 150) & a).astype(np.uint8), np.ones((3, 3), np.uint8)) > 0
        m = edge & near_light
        out[m, :3] = self.dark
        out[m, 3] = 255
        return out


def blend(a, b, t):
    """Interpola duas poses (giro, deslocamento e escala por parte)."""
    out = {}
    for k in set(a) | set(b):
        pa, pb = a.get(k, {}), b.get(k, {})
        d = {}
        for f in set(pa) | set(pb):
            if f == 'z':
                d[f] = (pb if t >= 0.5 else pa).get('z', (pa if t >= 0.5 else pb).get('z'))
                if d[f] is None:
                    del d[f]
                continue
            base = 1.0 if f in ('sx', 'sy') else 0.0
            d[f] = pa.get(f, base) + (pb.get(f, base) - pa.get(f, base)) * t
        out[k] = d
    return out


def ease(t):
    return t * t * (3 - 2 * t)


# ------------------------------------------------------------------------------------------------------------
# Morte em pedaços (golem, prensador): a criatura se parte em blocos que caem, quicam e assentam
# ------------------------------------------------------------------------------------------------------------

def shatter(img, floor_y, n_frames, seed=7, cols=4, rows=4, kick=1.0, keep_glow=None):
    """Quebra a imagem (RGBA) em blocos irregulares e simula a queda. Devolve uma lista de quadros."""
    rng = np.random.default_rng(seed)
    h, w = img.shape[:2]
    a = img[..., 3] > 0
    ys, xs = np.nonzero(a)
    if len(xs) == 0:
        return [img] * n_frames
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    # sementes de Voronoi dentro da silhueta
    seeds = []
    for r in range(rows):
        for c in range(cols):
            sx = x0 + (c + 0.2 + 0.6 * rng.random()) * (x1 - x0) / cols
            sy = y0 + (r + 0.2 + 0.6 * rng.random()) * (y1 - y0) / rows
            seeds.append((sx, sy))
    seeds = np.array(seeds)
    gy, gx = np.mgrid[0:h, 0:w]
    lab = ((gx[..., None] - seeds[:, 0]) ** 2 + (gy[..., None] - seeds[:, 1]) ** 2).argmin(2)
    pieces = []
    cx_all = (x0 + x1) / 2
    for i in range(len(seeds)):
        m = a & (lab == i)
        if m.sum() < 3:
            continue
        py, px = np.nonzero(m)
        cx, cy = px.mean(), py.mean()
        vx = (cx - cx_all) / max(1, (x1 - x0)) * 40 * kick + rng.normal(0, 6)
        vy = -rng.uniform(10, 40) * kick * (1.2 - (cy - y0) / max(1, (y1 - y0)))
        pieces.append(dict(px=px, py=py, col=img[py, px], cx=cx, cy=cy, x=0.0, y=0.0, vx=vx, vy=vy,
                           bottom=py.max(), rest=False))
    frames = []
    dt = 1 / 12
    for f in range(n_frames):
        out = np.zeros_like(img)
        for p in pieces:
            if f > 0 and not p['rest']:
                p['vy'] += 220 * dt
                p['x'] += p['vx'] * dt
                p['y'] += p['vy'] * dt
                if p['bottom'] + p['y'] >= floor_y:
                    p['y'] = floor_y - p['bottom']
                    if abs(p['vy']) > 25:
                        p['vy'] *= -0.35
                        p['vx'] *= 0.5
                    else:
                        p['rest'] = True
            nx = np.clip(np.round(p['px'] + p['x']).astype(int), 0, w - 1)
            ny = np.clip(np.round(p['py'] + p['y']).astype(int), 0, h - 1)
            out[ny, nx] = p['col']
        frames.append(out)
    return frames


def dust(img, cx, cy, n, spread, color, seed=3, phase=0.0, rise=6):
    """Poeira/estilhaços em pixels da paleta (secundário, junto do impacto)."""
    rng = np.random.default_rng(seed)
    out = img.copy()
    h, w = img.shape[:2]
    for i in range(n):
        ang = rng.uniform(math.pi, 2 * math.pi) if rise > 0 else rng.uniform(0, 2 * math.pi)
        r = spread * (0.3 + 0.7 * rng.random()) * (0.4 + phase)
        x = int(round(cx + math.cos(ang) * r))
        y = int(round(cy + math.sin(ang) * r * 0.45 - rise * phase))
        if 0 <= x < w and 0 <= y < h and (i % 3 != 0 or phase < 0.7):
            out[y, x, :3] = color
            out[y, x, 3] = 255
    return out


def fade(img, f):
    """Some de baixo para cima com padrão fixo (fim da morte)."""
    out = img.copy()
    h, w = img.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w]
    noise = ((xs * 73 + ys * 151) % 97) / 97.0
    out[noise < f] = 0
    return out
