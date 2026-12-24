"""Mercadores, dragão-de-komodo e retratos derivados das imagens oficiais.

* Sprites no Santuário: recortados da imagem oficial do Santuário (mesma pose, mesma escala da cena), com máscara
  própria; quadros de respiração, piscada, fala, reação e gestos feitos alterando os pixels do próprio recorte.
* Retratos das lojas: recortados das imagens individuais (tools/art/reference/chloe.png, luke.png, chrys.png),
  reduzidos para a grade de pixels de cada imagem e quantizados.

Coordenadas dos traços do rosto em pixels de arte da sala (as mesmas da imagem do Santuário reduzida).
"""
import os

import cv2
import numpy as np
from PIL import Image

from pixelize import quantize

HERE = os.path.dirname(os.path.abspath(__file__))
REFERENCE = os.path.join(HERE, 'reference')
FOLDER = 'npcs'
PET_FOLDER = 'pets/komodo'
NPC_COLORS = 32

# Retângulos inclusivos (x0, y0, x1, y1).
FACES = {
    'chloe': {
        'eyes': [(107, 155, 110, 157), (113, 155, 114, 157)],
        'skin': (111, 159),
        'mouth': (107, 162, 110, 163), 'open': [(108, 162), (109, 162)],
        'neck': 164, 'waist': 175,
        'gestures': ('blink', 'tilt', 'nod'),
    },
    'luke': {
        'eyes': [(233, 153, 235, 154), (239, 153, 241, 154)],
        'skin': (236, 155),
        'mouth': (235, 158, 240, 159), 'open': [(236, 159), (237, 159), (238, 159), (239, 159)],
        'brow': (238, 151, 241, 152), 'forehead': (239, 150),
        'neck': 163, 'waist': 173,
        'gestures': ('blink', 'tilt', 'brow'),
    },
    'chrys': {
        'eyes': [(382, 156, 383, 157), (389, 155, 390, 156)],
        'skin': (386, 158),
        'mouth': (385, 160, 389, 161), 'open': [(386, 161), (387, 161), (388, 161)],
        'glints': [[(381, 155)], [(388, 154)]],
        'neck': 165, 'waist': 177,
        'gestures': ('blink', 'tilt', 'glint'),
    },
}
MOUTH_DARK = (58, 18, 30)
GLINT = (255, 250, 228)

# ---------- 1.4.1: gestos de trabalho (objetos da loja desenhados em pixel, coordenadas locais do sprite) ----------
OUTLINE = (18, 11, 19)
PROP_COLORS = {
    'k': OUTLINE, 'c': (140, 92, 52), 'g': (196, 214, 226), 'r': (198, 40, 64), 'R': (255, 118, 132),
    'S': (196, 202, 214), 's': (132, 138, 152), 'h': (206, 162, 64), 'b': (104, 66, 40), 'G': GLINT,
    'o': (255, 172, 62),
}
VIAL = ['.kck.', '.kgk.', 'kgrrk', 'krRrk', 'krrrk', '.kkk.']
VIAL_SWIRL = ['.kck.', '.kgk.', 'kGRrk', 'krrRk', 'krrrk', '.kkk.']
DAGGER = ['kkkkkkk.kkk', 'kSSSSSSkhbb', '.ksssssk.kk']
RESONANCE = [(226, 52, 52), (84, 170, 255), (196, 202, 214)]  # Fúria, Reflexo, Fortaleza (Palette.RES_*)
WORK = {
    # Luke: frasco na mão esquerda, sobre o balcão (a mão sobe junto quando ele ergue o frasco)
    'luke': {'gesture': 'potion', 'at': (36, 31), 'hand': (32, 24, 44, 40), 'skin': (38, 28)},
    # Chloe: adaga sobre o balcão; o brilho corre pela lâmina e solta faíscas na ponta
    'chloe': {'gesture': 'whet', 'at': (12, 35)},
    # Chrys: três frequências giram perto da mão, cada uma com a cor da sua Ressonância
    'chrys': {'gesture': 'weave', 'center': (35, 25), 'radius': (7, 3)},
}


class Sprite:
    """Recorte de um mercador: imagem RGBA com 1 pixel de margem e conversão de coordenadas da sala."""

    def __init__(self, art, mask):
        ys, xs = np.where(mask > 0)
        self.x0, self.y0 = int(xs.min()) - 1, int(ys.min()) - 1
        x1, y1 = int(xs.max()) + 2, int(ys.max()) + 1
        rgba = np.zeros((y1 - self.y0, x1 - self.x0, 4), np.uint8)
        sub = art[self.y0:y1, self.x0:x1]
        m = mask[self.y0:y1, self.x0:x1] > 0
        rgba[..., :3][m] = sub[m]
        rgba[..., 3][m] = 255
        self.base = np.asarray(quantize(Image.fromarray(rgba, 'RGBA'), NPC_COLORS)).copy()

    def p(self, x, y):
        return x - self.x0, y - self.y0

    def color(self, img, x, y):
        lx, ly = self.p(x, y)
        return img[ly, lx, :3].copy()

    def paint(self, img, x, y, rgb):
        lx, ly = self.p(x, y)
        if img[ly, lx, 3]:
            img[ly, lx, :3] = rgb

    # ---------- operações ----------

    def breathe(self, img, waist):
        """Tronco e cabeça sobem 1 pixel (a linha da cintura se repete; nada fica vazio)."""
        out = img.copy()
        _, w = self.p(0, waist)
        out[0:w - 1] = img[1:w]
        return out

    def tilt(self, img, neck):
        """Cabeça desloca 1 pixel para o lado (inclinação)."""
        out = img.copy()
        _, n = self.p(0, neck)
        out[:n, 1:] = img[:n, :-1]
        out[:n, 0] = 0
        return out

    def nod(self, img, neck):
        """Cabeça desce 1 pixel (aceno)."""
        out = img.copy()
        _, n = self.p(0, neck)
        out[1:n + 1] = img[0:n]
        out[0] = 0
        return out

    def blink(self, img, face):
        out = img.copy()
        lid = np.clip(self.color(img, *face['skin']).astype(int) * 0.86, 0, 255).astype(np.uint8)
        for x0, y0, x1, y1 in face['eyes']:
            region = [(x, y) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)]
            lash = min((self.color(img, x, y) for x, y in region), key=lambda c: int(c.sum()))
            for x, y in region:
                self.paint(out, x, y, lash if y == y1 else lid)
        return out

    def talk(self, img, face):
        out = img.copy()
        for x, y in face['open']:
            self.paint(out, x, y, MOUTH_DARK)
        return out

    def brow(self, img, face):
        """Ergue a sobrancelha direita 1 pixel."""
        out = img.copy()
        x0, y0, x1, y1 = face['brow']
        skin = self.color(img, *face['forehead'])
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                self.paint(out, x, y - 1, self.color(img, x, y))
            self.paint(out, x, y1, skin)
        return out

    # ---------- 1.4.1 ----------

    @staticmethod
    def put(img, lx, ly, rgb):
        """Pinta um pixel (mesmo fora da silhueta), dentro da célula."""
        if 0 <= ly < img.shape[0] and 0 <= lx < img.shape[1]:
            img[ly, lx, :3] = rgb
            img[ly, lx, 3] = 255

    def prop(self, img, pattern, lx, ly):
        out = img.copy()
        for dy, row in enumerate(pattern):
            for dx, ch in enumerate(row):
                if ch != '.':
                    self.put(out, lx + dx, ly + dy, PROP_COLORS[ch])
        return out

    def half_breathe(self, img, neck, waist):
        """Meio fôlego: só o peito (entre o pescoço e o meio do tronco) e a cabeça sobem 1 pixel."""
        out = img.copy()
        _, w = self.p(0, (neck + waist) // 2)
        out[0:w - 1] = img[1:w]
        return out

    def lift_region(self, img, box, dy):
        """Ergue a região local (x0, y0, x1, y1) dy pixels; o que ficaria vazio embaixo continua com a arte."""
        x0, y0, x1, y1 = box
        out = img.copy()
        for y in range(y0, min(y1, img.shape[0])):
            for x in range(x0, min(x1, img.shape[1])):
                if img[y, x, 3] and y - dy >= 0:
                    out[y - dy, x] = img[y, x]
        return out

    def glint(self, img, points):
        out = img.copy()
        for x, y in points:
            self.paint(out, x, y, GLINT)
        return out


def merchant_frames(name, sprite):
    """Todos os quadros de um mercador: idle, gestos, fala e reação (2 quadros cada; reação 1)."""
    face = FACES[name]
    base = sprite.base
    breath = sprite.breathe(base, face['waist'])
    half = sprite.half_breathe(base, face['neck'], face['waist'])
    frames = {
        # 1.4.1: respiração em quatro tempos (meio fôlego entre o repouso e o fôlego cheio)
        'idle_0': base,
        'idle_1': half,
        'idle_2': breath,
        'idle_3': half,
        'talk_0': sprite.talk(base, face),
        'talk_1': base,
        'react_0': sprite.talk(sprite.blink(base, face), face),
    }
    for gesture in face['gestures']:
        if gesture == 'blink':
            frames['blink_0'] = sprite.blink(base, face)
            frames['blink_1'] = base
        elif gesture == 'tilt':
            tilted = sprite.tilt(base, face['neck'])
            frames['tilt_0'] = tilted
            frames['tilt_1'] = sprite.breathe(tilted, face['waist'])
        elif gesture == 'nod':
            frames['nod_0'] = sprite.nod(base, face['neck'])
            frames['nod_1'] = base
        elif gesture == 'brow':
            raised = sprite.brow(base, face)
            frames['brow_0'] = raised
            frames['brow_1'] = sprite.breathe(raised, face['waist'])
        elif gesture == 'glint':
            frames['glint_0'] = sprite.glint(base, face['glints'][0])
            frames['glint_1'] = sprite.glint(base, face['glints'][1])
    frames.update(work_frames(name, sprite, face))
    return frames


def work_frames(name, sprite, face):
    """Gesto de trabalho de cada mercador (1.4.1), quatro quadros, sem redesenhar o personagem."""
    work = WORK[name]
    base = sprite.base
    g = work['gesture']
    out = {}
    if g == 'potion':
        x, y = work['at']
        skin = base[work['skin'][1], work['skin'][0], :3]

        def held(img, pattern, dy):
            img = sprite.lift_region(img, work['hand'], dy) if dy else img
            img = sprite.prop(img, pattern, x, y - dy)
            sprite.put(img, x, y - dy + 4, skin)       # dedos em volta do frasco
            sprite.put(img, x + 4, y - dy + 4, skin)
            return img
        out['potion_0'] = held(base, VIAL, 0)
        out['potion_1'] = held(base, VIAL, 2)
        lifted = held(sprite.tilt(base, face['neck']), VIAL_SWIRL, 3)   # olha para o frasco e o gira
        sprite.put(lifted, x + 2, y - 5, PROP_COLORS['R'])             # bolha subindo
        out['potion_2'] = lifted
        out['potion_3'] = held(base, VIAL, 1)
    elif g == 'whet':
        x, y = work['at']
        blade = [(x + 1 + i, y + 1) for i in range(6)]
        for i in range(4):
            img = sprite.nod(base, face['neck']) if i in (1, 2) else base   # baixa a cabeça para a lâmina
            img = sprite.prop(img, DAGGER, x, y)
            if i < 3:
                gx, gy = blade[min(5, i * 2 + 1)]
                sprite.put(img, gx, gy, GLINT)
                sprite.put(img, gx - 1, gy, PROP_COLORS['S'])
            if i == 2:
                sprite.put(img, x - 1, y, PROP_COLORS['o'])                 # faíscas na ponta
                sprite.put(img, x - 2, y - 1, PROP_COLORS['o'])
                sprite.put(img, x, y - 2, GLINT)
            out[f'whet_{i}'] = img
    elif g == 'weave':
        import math
        cx, cy = work['center']
        rx, ry = work['radius']
        for i in range(4):
            img = sprite.glint(base, face['glints'][0]) if i == 0 else base.copy()
            for k, color in enumerate(RESONANCE):
                a = 2 * math.pi * (i / 4 + k / 3)
                px, py = round(cx + math.cos(a) * rx), round(cy + math.sin(a) * ry)
                ta = a - 0.6
                tx, ty = round(cx + math.cos(ta) * rx), round(cy + math.sin(ta) * ry)
                dim = tuple(int(c * 0.55) for c in color)
                sprite.put(img, tx, ty, dim)                                    # rastro
                for ox, oy in ((0, 0), (1, 0), (0, 1), (1, 1)):                 # frequência: 2x2, legível a 1x
                    sprite.put(img, px + ox, py + oy, color)
            out[f'weave_{i}'] = img
    return out


# ---------- Dragão-de-komodo ----------

KOMODO_COLORS = 32
KOMODO_EYE = (409, 206, 411, 207)  # olho amarelo (retângulo inclusivo, pixels de arte da sala)


def komodo_frames(art, mask):
    """Quadros do dragão a partir do recorte da cena (deitado, cabeça à esquerda, língua para fora)."""
    ys, xs = np.where(mask > 0)
    x0, y0 = int(xs.min()) - 2, int(ys.min()) - 2
    x1, y1 = int(xs.max()) + 3, int(ys.max()) + 1
    rgba = np.zeros((y1 - y0, x1 - x0, 4), np.uint8)
    m = mask[y0:y1, x0:x1] > 0
    rgba[..., :3][m] = art[y0:y1, x0:x1][m]
    rgba[..., 3][m] = 255
    base = np.asarray(quantize(Image.fromarray(rgba, 'RGBA'), KOMODO_COLORS)).copy()
    h, w = base.shape[:2]
    head_end = int(w * 0.36)    # cabeça e pescoço (lado esquerdo)
    tail_start = int(w * 0.80)  # cauda (lado direito)
    hsv = cv2.cvtColor(np.ascontiguousarray(base[..., :3]), cv2.COLOR_RGB2HSV).astype(int)
    opaque = base[..., 3] > 0
    cols = np.arange(w)[None, :]
    rows = np.arange(h)[:, None]
    # Língua: rosa, na ponta do focinho. Olho: amarelo, no alto da cabeça.
    tongue = opaque & ((hsv[..., 0] > 160) | (hsv[..., 0] < 4)) & (hsv[..., 1] > 70) & (hsv[..., 2] > 150) \
        & (cols < head_end // 2)
    eye = np.zeros_like(opaque)
    ex0, ey0, ex1, ey1 = KOMODO_EYE
    eye[ey0 - y0:ey1 - y0 + 1, ex0 - x0:ex1 - x0 + 1] = True
    eye &= opaque
    skin = np.median(base[opaque & (cols < head_end) & (rows < h // 2) & ~eye & ~tongue][:, :3], axis=0)
    lid = np.clip(skin * 0.8, 0, 255).astype(np.uint8)

    def retract(img):
        out = img.copy()
        out[tongue] = 0
        return out

    def flick(img):
        """Língua mais comprida: cada pixel da língua ganha um vizinho à esquerda e embaixo."""
        out = img.copy()
        ty, tx = np.where(tongue)
        for y, x in zip(ty, tx):
            for dy, dx in ((1, 0), (0, -1), (1, -1)):
                ny, nx = y + dy, x + dx
                if 0 <= ny < h and 0 <= nx < w and out[ny, nx, 3] == 0:
                    out[ny, nx] = img[y, x]
        return out

    def eye_closed(img):
        out = img.copy()
        out[..., :3][eye] = lid
        return out

    def lift(img, c0, c1, dy):
        """Desloca verticalmente as colunas c0..c1 (cabeça, cauda ou patas) sem abrir buracos."""
        out = img.copy()
        part = img[:, c0:c1].copy()
        moved = np.zeros_like(part)
        if dy < 0:
            moved[:dy] = part[-dy:]
        elif dy > 0:
            moved[dy:] = part[:-dy]
        else:
            moved = part
        keep = moved[..., 3] > 0
        region = out[:, c0:c1]
        region[keep] = moved[keep]
        gone = (moved[..., 3] == 0) & (part[..., 3] > 0)
        if dy < 0:
            # O que sobrou embaixo continua sendo corpo apoiado no chão.
            region[gone] = part[gone]
        else:
            region[gone] = 0
        out[:, c0:c1] = region
        return out

    def breathe(img):
        """O dorso sobe 1 pixel."""
        out = img.copy()
        for x in range(head_end, tail_start):
            column = np.where(img[:, x, 3] > 0)[0]
            if len(column) and column[0] > 0:
                out[column[0] - 1, x] = img[column[0], x]
        return out

    def half_breathe(img):
        """Meio fôlego (1.4.1): só o meio do dorso sobe."""
        out = img.copy()
        a = head_end + (tail_start - head_end) // 4
        b = tail_start - (tail_start - head_end) // 4
        for x in range(a, b):
            column = np.where(img[:, x, 3] > 0)[0]
            if len(column) and column[0] > 0:
                out[column[0] - 1, x] = img[column[0], x]
        return out

    half = w // 2
    tip = tail_start + (w - tail_start) // 2
    frames = {
        # 1.4.1: respiração em quatro tempos, cauda em três (a ponta sobe mais) e língua em três
        'komodo_rest_0': base,
        'komodo_rest_1': half_breathe(base),
        'komodo_rest_2': breathe(base),
        'komodo_rest_3': half_breathe(base),
        'komodo_blink': eye_closed(base),
        'komodo_tail_0': lift(base, tail_start, w, -1),
        'komodo_tail_1': lift(lift(base, tail_start, w, -1), tip, w, -1),
        'komodo_tail_2': lift(base, tail_start, w, -1),
        'komodo_tail_3': base,
        'komodo_tongue_2': base,
        'komodo_sleep_0': eye_closed(retract(base)),
        'komodo_sleep_1': breathe(eye_closed(retract(base))),
        'komodo_tongue_0': retract(base),
        'komodo_tongue_1': flick(base),
        'komodo_look_0': lift(base, 0, head_end, -1),
        'komodo_look_1': eye_closed(lift(base, 0, head_end, -1)),
        'komodo_walk_0': lift(retract(base), 0, half, -1),
        'komodo_walk_1': breathe(retract(base)),
        'komodo_walk_2': lift(retract(base), half, w, -1),
        'komodo_walk_3': retract(base),
    }
    return frames, (x0, y0)


# ---------- Retratos (imagens individuais) ----------

# imagem, recorte (x0, y0, x1, y1) na imagem original, pixels da imagem por pixel de arte, fundo
PORTRAITS = {
    'chloe': ('chloe.png', (90, 80, 446, 500), 7.0, 'white'),
    'luke': ('luke.png', (60, 10, 960, 760), 10.5, 'checker'),
    'chrys': ('chrys.png', (60, 60, 440, 520), 7.0, 'white'),
}
PORTRAIT_COLORS = 40
# Traços do rosto em pixels do retrato (retângulos inclusivos).
PORTRAIT_FACES = {
    'chloe': {'eyes': [(28, 19, 31, 20), (35, 18, 37, 20)], 'skin': (33, 22), 'open': [(33, 25), (34, 25)]},
    'luke': {'eyes': [(35, 13, 38, 14), (42, 12, 45, 13)], 'skin': (40, 15),
             'open': [(37, 20), (38, 20), (39, 20), (40, 20)]},
    'chrys': {'eyes': [(30, 15, 32, 16), (36, 15, 38, 16)], 'skin': (35, 18), 'open': [(33, 22), (34, 22)]},
}


class PortraitSprite(Sprite):
    """Retrato com as mesmas operações de rosto dos sprites (coordenadas já locais)."""

    def __init__(self, rgba):
        self.x0, self.y0 = 0, 0
        self.base = rgba


def remove_background(rgb, kind):
    """Fundo (branco ou xadrez cinza/branco) ligado às bordas vira transparente."""
    lum = rgb.astype(np.float32).mean(axis=2)
    sat = rgb.max(axis=2).astype(int) - rgb.min(axis=2).astype(int)
    candidate = ((lum > 200) & (sat < 26)).astype(np.uint8)
    if kind == 'checker':
        candidate |= ((lum > 150) & (sat < 14)).astype(np.uint8)
    h, w = candidate.shape
    count, labels = cv2.connectedComponents(candidate, connectivity=4)
    border = set(np.unique(np.concatenate([labels[0], labels[-1], labels[:, 0], labels[:, -1]])))
    border.discard(0)
    bg = np.isin(labels, list(border))
    # Fundo cercado pelo personagem (entre braço e corpo): áreas grandes de branco/xadrez puro.
    areas = np.bincount(labels.ravel())
    for label in range(1, count):
        if label not in border and areas[label] > 900:
            bg |= labels == label
    return ~bg


def portrait(name):
    file, (x0, y0, x1, y1), block, kind = PORTRAITS[name]
    img = np.asarray(Image.open(os.path.join(REFERENCE, file)).convert('RGB'))
    crop = img[y0:y1, x0:x1]
    keep = remove_background(crop, kind)
    w = int(round((x1 - x0) / block))
    h = int(round((y1 - y0) / block))
    rgb = cv2.resize(crop, (w, h), interpolation=cv2.INTER_AREA)
    alpha = cv2.resize(keep.astype(np.float32), (w, h), interpolation=cv2.INTER_AREA) > 0.5
    rgba = np.zeros((h, w, 4), np.uint8)
    rgba[..., :3] = rgb
    rgba[..., 3] = alpha * 255
    count, labels, stats, _ = cv2.connectedComponentsWithStats(alpha.astype(np.uint8), connectivity=8)
    if count > 2:  # só o personagem (sem lanterna ou pedaços da barraca)
        biggest = 1 + int(np.argmax(stats[1:, cv2.CC_STAT_AREA]))
        rgba[labels != biggest] = 0
    return np.asarray(quantize(Image.fromarray(rgba, 'RGBA'), PORTRAIT_COLORS)).copy()


def build(writer):
    sa = writer.reference  # calculado por sanctuary_ref.build
    for name, mask in sa.npc_masks.items():
        sprite = Sprite(sa.art, mask)
        for key, frame in merchant_frames(name, sprite).items():
            writer.save(f'{name}_{key}', f'{FOLDER}/{name}', Image.fromarray(frame, 'RGBA'))
    frames, _ = komodo_frames(sa.art, sa.komodo_mask)
    for key, frame in frames.items():
        writer.save(key, PET_FOLDER, Image.fromarray(frame, 'RGBA'))
    for name in PORTRAITS:
        sprite = PortraitSprite(portrait(name))
        face = PORTRAIT_FACES[name]
        variants = {'': sprite.base, '_blink': sprite.blink(sprite.base, face), '_talk': sprite.talk(sprite.base, face)}
        for suffix, image in variants.items():
            writer.save(f'portrait_{name}{suffix}', f'{FOLDER}/portraits', Image.fromarray(image, 'RGBA'))
