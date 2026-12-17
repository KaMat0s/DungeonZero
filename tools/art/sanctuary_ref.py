"""Santuário do Abismo em camadas, derivado da imagem oficial (tools/art/reference/santuario.png).

A imagem é reduzida para a grade de pixels do jogo (1 pixel de arte = 2 pixels de tela; a sala tem 480x320 pixels
de arte e a imagem ocupa y 50..320) e recortada em camadas independentes, cada uma um PNG próprio:

* piso e paredes (objetos removidos e o fundo reconstruído);
* fundo de cada loja (prateleiras, armas, cortinas), placas e trepadeiras;
* sobreposições animadas quadro a quadro (fornalha, lanternas, velas, caldeirão, fios, cristais, astrolábio);
* balcões (com recorte onde as mãos dos mercadores passam por cima), tapetes, braseiros, barris, plantas e
  estandartes;
* mercadores e dragão-de-komodo (módulo merchants_ref).

As coordenadas dos recortes são as mesmas usadas por dungeonzero.dungeon.SanctuaryLayout (em pixels de tela, x2).
"""
import os

import cv2
import numpy as np
from PIL import Image

from pixelize import quantize
from refscene import Scene, TOP, ART_W, ART_H

HERE = os.path.dirname(os.path.abspath(__file__))
REFERENCE = os.path.join(HERE, 'reference', 'santuario.png')
FOLDER = 'environment/sanctuary'

# ---------- Recortes (x0, y0, x1, y1) em pixels de arte da sala ----------

BOOTHS = {
    'booth_chloe': (14, 66, 166, 186),
    'booth_luke': (166, 66, 312, 186),
    'booth_chrys': (312, 66, 466, 186),
}
SIGNS = {
    'sign_chloe': (62, 68, 140, 112),
    'sign_luke': (194, 68, 288, 112),
    'sign_chrys': (344, 68, 422, 112),
}
VINES = {
    'vine_left': (128, 50, 176, 98),
    'vine_right': (304, 50, 350, 98),
}
# nome: (retângulo, quadros, tipo de animação)
OVERLAYS = {
    'forge': ((18, 138, 56, 176), 4, 'fire'),
    'lantern_left': ((170, 104, 188, 132), 3, 'flame'),
    'lantern_right': ((294, 104, 312, 132), 3, 'flame'),
    'candles_luke': ((188, 156, 210, 180), 3, 'flame'),
    'cauldron': ((260, 132, 294, 178), 4, 'smoke'),
    'threads': ((350, 116, 424, 142), 4, 'threads'),
    'crystals': ((400, 146, 426, 172), 3, 'crystal'),
    'astrolabe': ((414, 118, 450, 166), 4, 'glint'),
    'candle_chrys': ((324, 160, 342, 184), 3, 'flame'),
    'candle_chrys_right': ((448, 124, 462, 148), 3, 'flame'),
}
COUNTERS = {
    'counter_chloe': (14, 176, 166, 218),
    'counter_luke': (166, 176, 312, 222),
    'counter_chrys': (312, 176, 466, 218),
}
RUGS = {
    'rug_chloe': (72, 212, 160, 238),
    'rug_chrys': (320, 210, 458, 240),
    'rug_central': (180, 224, 300, 284),
}
# nome: (retângulo, quadros)
PROPS = {
    'plant_side_left': ((2, 210, 40, 244), 1),
    'plant_side_right': ((446, 212, 478, 248), 1),
    'barrels_left': ((12, 238, 62, 282), 1),
    'barrels_right': ((418, 238, 468, 282), 1),
    'brazier_left': ((154, 238, 186, 308), 3),
    'brazier_right': ((294, 238, 326, 308), 3),
    'banner_left': ((56, 256, 90, 310), 1),
    'banner_right': ((388, 256, 424, 310), 1),
    'plant_left': ((90, 258, 126, 300), 1),
    'plant_right': ((356, 258, 394, 300), 1),
}

# Contornos aproximados dos mercadores (refinados pelo GrabCut) e retângulo do dragão.
NPC_SHAPES = {
    'chloe': [(101, 145), (117, 145), (121, 152), (121, 162), (123, 166), (125, 172), (126, 183), (91, 183),
              (90, 172), (95, 166), (98, 163), (98, 152)],
    'luke': [(226, 145), (240, 144), (245, 152), (247, 158), (253, 160), (257, 166), (258, 183), (213, 183),
             (213, 168), (216, 160), (223, 157), (223, 150)],
    'chrys': [(372, 142), (380, 140), (388, 141), (394, 145), (398, 151), (399, 158), (401, 164), (403, 170),
              (403, 180), (401, 186), (358, 186), (357, 178), (359, 170), (358, 164), (360, 157), (364, 150),
              (368, 145)],
}
KOMODO_SHAPE = [(398, 212), (400, 207), (406, 204), (414, 204), (422, 208), (428, 212), (440, 212), (450, 216),
                (456, 222), (457, 230), (454, 236), (440, 238), (420, 238), (404, 238), (396, 236), (394, 232),
                (400, 226), (404, 222), (398, 219)]
CHRYS_RUG_AXIS = 388.5  # o tapete do Ateliê é simétrico: a parte sob o dragão é refeita espelhando a outra
KOMODO_TOP = 196
CHRYS_COUNTER_AXIS = 378.0  # idem para a base do balcão (eixo do tecido com as luas)

ENV_COLORS = 128


class SanctuaryArt:
    """Calcula uma vez as máscaras e as imagens-base usadas por todos os recortes."""

    def __init__(self):
        self.scene = Scene(REFERENCE)
        self.scene.fix_sign_text()
        self.art = self._canvas()
        self.npc_masks = {name: self._npc_mask(shape) for name, shape in NPC_SHAPES.items()}
        self.komodo_mask = self._komodo_mask()
        self.env = self._environment()

    # ---------- imagem-base ----------

    def _canvas(self):
        art = np.zeros((ART_H, ART_W, 3), np.uint8)
        art[TOP:] = np.asarray(self.scene.art())
        # Acima da imagem: o mesmo vazio escuro do topo da referência.
        void = np.median(art[TOP:TOP + 3].reshape(-1, 3), axis=0)
        art[:TOP] = void
        return art

    def _npc_mask(self, shape):
        return keep_largest(self.scene.grabcut_polygon(shape))

    def _komodo_mask(self):
        mask = self.scene.grabcut_polygon(KOMODO_SHAPE)
        hsv = cv2.cvtColor(self.art, cv2.COLOR_RGB2HSV)
        leaves = (hsv[..., 0] > 22) & (hsv[..., 0] < 45) & (hsv[..., 1] > 90)  # folhas da planta ao lado
        mask[leaves & (np.arange(ART_W)[None, :] > 448)] = 0
        return keep_largest(mask)

    def _environment(self):
        """Cena sem mercadores e sem o dragão, quantizada com uma paleta única (sem emendas entre camadas)."""
        env = self.art.copy()
        # Tapete do Ateliê sob o dragão: espelho da metade esquerda.
        km = cv2.dilate(self.komodo_mask, np.ones((3, 3), np.uint8))
        rx0, ry0, rx1, ry1 = RUGS['rug_chrys']
        rug_rows = slice(212, 237)
        for y in range(rug_rows.start, rug_rows.stop):
            for x in range(rx0, rx1):
                if km[y, x]:
                    mx = int(round(2 * CHRYS_RUG_AXIS - x))
                    if rx0 <= mx < rx1 and not km[y, mx]:
                        env[y, x] = self.art[y, mx]
                        km[y, x] = 0
        for y in range(KOMODO_TOP, rug_rows.start):
            for x in range(rx0, rx1):
                if km[y, x]:
                    mx = int(round(2 * CHRYS_COUNTER_AXIS - x))
                    if not km[y, mx]:
                        env[y, x] = self.art[y, mx]
                        km[y, x] = 0
        removed = km.copy()
        for mask in self.npc_masks.values():
            removed |= cv2.dilate(mask, np.ones((3, 3), np.uint8))
        env = cv2.inpaint(env, removed * 255, 3, cv2.INPAINT_TELEA)
        q = np.asarray(quantize(Image.fromarray(env).convert('RGBA'), ENV_COLORS))[..., :3].copy()
        self.palette = np.unique(q.reshape(-1, 3), axis=0)
        return q

    def snap(self, rgb):
        """Cor da paleta do ambiente mais próxima (para pixels reconstruídos)."""
        flat = rgb.reshape(-1, 3).astype(np.int32)
        d = ((flat[:, None, :] - self.palette[None, :, :].astype(np.int32)) ** 2).sum(axis=2)
        return self.palette[d.argmin(axis=1)].reshape(rgb.shape).astype(np.uint8)

    # ---------- recortes ----------

    def opaque(self, rect, source=None):
        x0, y0, x1, y1 = rect
        src = self.env if source is None else source
        alpha = np.full((y1 - y0, x1 - x0, 1), 255, np.uint8)
        return np.concatenate([src[y0:y1, x0:x1], alpha], axis=2)

    def masked(self, rect, mask, source=None):
        x0, y0, x1, y1 = rect
        src = self.env if source is None else source
        alpha = (mask[y0:y1, x0:x1] > 0).astype(np.uint8)[..., None] * 255
        return np.concatenate([src[y0:y1, x0:x1], alpha], axis=2)

    def object_mask(self, rect):
        return keep_largest(self.scene.grabcut_mask(rect), min_ratio=0.08)

    def floor(self, removed):
        """Piso e paredes: o que fica sob as camadas removidas é reconstruído e o fundo das lojas vira parede."""
        base = cv2.inpaint(self.env, removed * 255, 3, cv2.INPAINT_TELEA)
        out = self.env.copy()
        rebuilt = removed > 0
        out[rebuilt] = self.snap(base[rebuilt])
        band = self.env[52:68, 16:128]  # fiada de pedras do alto da parede (trecho sem trepadeiras)
        dark = self.snap(np.clip(band.astype(np.float32) * 0.55, 0, 255).astype(np.uint8))
        for x0, y0, x1, y1 in list(BOOTHS.values()) + list(COUNTERS.values()):
            for y in range(y0, y1):
                for x in range(x0, x1):
                    out[y, x] = dark[(y - 66) % dark.shape[0], (x - 16) % dark.shape[1]]
        return out


def keep_largest(mask, min_ratio=0.0):
    """Mantém o maior componente conexo (e os que tiverem pelo menos min_ratio do tamanho dele)."""
    count, labels, stats, _ = cv2.connectedComponentsWithStats(mask.astype(np.uint8), connectivity=8)
    if count <= 1:
        return mask
    areas = stats[1:, cv2.CC_STAT_AREA]
    biggest = areas.max()
    keep = [i + 1 for i, a in enumerate(areas) if a == biggest or (min_ratio and a >= biggest * min_ratio)]
    return np.isin(labels, keep).astype(np.uint8)


# ---------- animações ----------

def _hsv(rgba):
    rgb = np.ascontiguousarray(rgba[..., :3])
    return cv2.cvtColor(rgb, cv2.COLOR_RGB2HSV).astype(np.float32)


def _rgb(hsv):
    return cv2.cvtColor(np.clip(hsv, 0, 255).astype(np.uint8), cv2.COLOR_HSV2RGB)


def animate(base, kind, frames, seed):
    """Quadros a partir do recorte: só os pixels emissivos (chama, fumaça, fios, cristais) mudam."""
    rng = np.random.default_rng(seed)
    hsv = _hsv(base)
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    hh, ww = v.shape
    yy, xx = np.mgrid[0:hh, 0:ww]
    out = []
    for i in range(frames):
        f = hsv.copy()
        phase = 2 * np.pi * i / frames
        if kind in ('fire', 'flame'):
            hot = (v > 150) & ((h < 35) | (h > 170)) & (s > 70)
            noise = rng.uniform(-1, 1, size=v.shape)
            gain = 1 + 0.16 * np.sin(phase + yy * 0.9) + 0.06 * noise
            f[..., 2] = np.where(hot, v * gain, v)
            f[..., 0] = np.where(hot, np.clip(h + 3 * np.sin(phase + xx), 0, 179), h)
            if kind == 'fire':
                core = hot & (v > 215)
                f[..., 1] = np.where(core, s * (0.75 + 0.25 * np.cos(phase + yy)), f[..., 1])
        elif kind == 'smoke':
            glow = (s > 90) & (h > 125) & (h < 165) & (v > 90)
            wave = 1 + 0.28 * np.sin(phase - yy * 0.55)
            f[..., 2] = np.where(glow, v * wave, v)
        elif kind == 'threads':
            glow = (s > 70) & (h > 125) & (h < 170) & (v > 110)
            wave = 1 + 0.35 * np.sin(phase - xx * 0.25)
            f[..., 2] = np.where(glow, v * wave, v)
            f[..., 1] = np.where(glow, s * (1 - 0.25 * np.clip(np.sin(phase - xx * 0.25), 0, 1)), s)
        elif kind == 'crystal':
            glow = (s > 60) & (h > 120) & (h < 170) & (v > 100)
            f[..., 2] = np.where(glow, v * (1 + 0.22 * np.sin(phase + yy * 0.3)), v)
        elif kind == 'glint':
            metal = (h > 10) & (h < 35) & (s > 80) & (v > 120)
            center = (i / frames) * (ww + hh)
            band = np.abs((xx + yy) - center) < 2.5
            f[..., 2] = np.where(metal & band, np.minimum(255, v * 1.45), v)
            f[..., 1] = np.where(metal & band, s * 0.6, s)
        frame = base.copy()
        frame[..., :3] = _rgb(f)
        out.append(frame)
    return out


def build(writer):
    sa = SanctuaryArt()
    writer.reference = sa  # compartilhado com merchants_ref (evita recalcular as máscaras)

    removed = np.zeros((ART_H, ART_W), np.uint8)
    for key, rect in BOOTHS.items():
        writer.save(key, FOLDER, Image.fromarray(sa.opaque(rect), 'RGBA'))
    for key, rect in list(SIGNS.items()) + list(VINES.items()):
        mask = sa.object_mask(rect)
        removed |= mask
        writer.save(key, FOLDER, Image.fromarray(sa.masked(rect, mask), 'RGBA'))
    for key, (rect, frames, kind) in OVERLAYS.items():
        base = sa.opaque(rect)
        for i, frame in enumerate(animate(base, kind, frames, seed=len(key))):
            writer.save(f'{key}_{i}', FOLDER, Image.fromarray(frame, 'RGBA'))
    npc_union = np.zeros_like(removed)
    for mask in sa.npc_masks.values():
        npc_union |= mask
    for key, rect in COUNTERS.items():
        x0, y0, x1, y1 = rect
        img = sa.opaque(rect)
        img[..., 3][npc_union[y0:y1, x0:x1] > 0] = 0  # mãos e braços dos mercadores ficam por cima
        writer.save(key, FOLDER, Image.fromarray(img, 'RGBA'))
    for key, rect in RUGS.items():
        mask = sa.object_mask(rect)
        removed |= mask
        writer.save(key, FOLDER, Image.fromarray(sa.masked(rect, mask), 'RGBA'))
    for key, (rect, frames) in PROPS.items():
        mask = sa.object_mask(rect)
        removed |= mask
        base = sa.masked(rect, mask)
        if frames == 1:
            writer.save(key, FOLDER, Image.fromarray(base, 'RGBA'))
        else:
            for i, frame in enumerate(animate(base, 'fire', frames, seed=len(key))):
                writer.save(f'{key}_{i}', FOLDER, Image.fromarray(frame, 'RGBA'))
    floor = sa.floor(removed)
    alpha = np.full((ART_H, ART_W, 1), 255, np.uint8)
    writer.save('sanctuary_floor', FOLDER, Image.fromarray(np.concatenate([floor, alpha], axis=2), 'RGBA'))
