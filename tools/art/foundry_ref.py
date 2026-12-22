"""Fundição das Frequências (andares 21–30): sprites e cenário derivados das imagens oficiais de referência
(tools/art/reference/bioma3: inimigos.jpg, chefes.jpg, cenario.jpg).

As referências são conceitos, não folhas de sprites. Cada personagem é separado do fundo escuro (semente de
frente pelo contraste com o fundo + GrabCut), as partes soltas (texto, efeitos e o pequeno herói de escala) são
descartadas, e o recorte é reduzido por média de área para a altura de jogo (1 pixel da arte = 1 pixel da tela,
como nas Cavernas), quantizado em Lab (paleta controlada) e recebe um contorno escuro de 1 px. Tiles e objetos
são recortados do painel "Tiles e props (32px)" e da cena principal e reduzidos para a grade de 32 px.

Saída: enemies/foundry/<nome>_0.png, enemies/bosses/boss_<nome>_front.png, environment/foundry/*.png.
"""
import os

import cv2
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

from pixelize import quantize

HERE = os.path.dirname(os.path.abspath(__file__))
REF = os.path.join(HERE, 'reference', 'bioma3')
OUTLINE = (12, 9, 12, 255)

# nome: (imagem, caixa x0,y0,x1,y1, altura final, caixas a excluir em coordenadas da imagem)
CHARS = {
    'warden': ('inimigos.jpg', (55, 128, 268, 410), 54, []),
    'riveter': ('inimigos.jpg', (362, 228, 578, 375), 26, []),
    'harpooner': ('inimigos.jpg', (652, 162, 912, 395), 50, []),
    'bellows': ('inimigos.jpg', (952, 148, 1262, 402), 46, []),
    'bell': ('inimigos.jpg', (60, 485, 232, 770), 44, []),
    'presser': ('inimigos.jpg', (262, 452, 658, 798), 62, []),
    'weaver': ('inimigos.jpg', (672, 482, 958, 792), 56, []),
    'mirror': ('inimigos.jpg', (1005, 462, 1215, 798), 54, []),
    'varkos': ('chefes.jpg', (96, 198, 534, 520), 104, [(40, 465, 122, 530)]),
    'axioma': ('chefes.jpg', (632, 192, 1262, 520), 128, [(660, 470, 740, 530)]),
}


def segment(img, box, exclude):
    x0, y0, x1, y1 = box
    c = img[y0:y1, x0:x1].astype(np.int16)
    h, w = c.shape[:2]
    border = np.concatenate([c[0], c[-1], c[:, 0], c[:, -1]])
    bg = np.median(border, axis=0)
    dist = np.abs(c - bg).max(axis=2)
    mask = np.full((h, w), cv2.GC_PR_BGD, np.uint8)
    mask[dist > 18] = cv2.GC_PR_FGD
    mask[ndi.binary_erosion(dist > 34, iterations=1)] = cv2.GC_FGD
    mask[:2, :] = mask[-2:, :] = cv2.GC_BGD
    mask[:, :2] = mask[:, -2:] = cv2.GC_BGD
    for ex in exclude:
        ex0, ey0, ex1, ey1 = ex
        mask[max(0, ey0 - y0):max(0, ey1 - y0), max(0, ex0 - x0):max(0, ex1 - x0)] = cv2.GC_BGD
    bgm = np.zeros((1, 65))
    fgm = np.zeros((1, 65))
    cv2.setRNGSeed(5)
    cv2.grabCut(img[y0:y1, x0:x1][..., ::-1].copy(), mask, None, bgm, fgm, 5, cv2.GC_INIT_WITH_MASK)
    fg = (mask == cv2.GC_FGD) | (mask == cv2.GC_PR_FGD)
    fg = ndi.binary_opening(fg, iterations=1)
    fg = ndi.binary_fill_holes(ndi.binary_closing(fg, iterations=2))
    lab, n = ndi.label(fg)
    if n > 1:
        sizes = ndi.sum(fg, lab, range(1, n + 1))
        keep = [i + 1 for i, s in enumerate(sizes) if s >= sizes.max() * 0.08]
        fg = np.isin(lab, keep)
    return img[y0:y1, x0:x1], fg


def pixel_sprite(rgb, fg, height, colors=30):
    ys, xs = np.where(fg)
    rgb = rgb[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    fg = fg[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    w = max(1, int(round(rgb.shape[1] * height / rgb.shape[0])))
    small = cv2.resize(rgb, (w, height), interpolation=cv2.INTER_AREA)
    alpha = cv2.resize(fg.astype(np.float32), (w, height), interpolation=cv2.INTER_AREA) > 0.5
    rgba = np.zeros((height, w, 4), np.uint8)
    rgba[..., :3] = small
    rgba[..., 3] = alpha * 255
    rgba = np.asarray(quantize(Image.fromarray(rgba, 'RGBA'), colors)).copy()
    framed = np.zeros((height + 2, w + 2, 4), np.uint8)
    framed[1:-1, 1:-1] = rgba
    solid = framed[..., 3] > 0
    ring = ndi.binary_dilation(solid, structure=np.array([[0, 1, 0], [1, 1, 1], [0, 1, 0]])) & ~solid
    framed[ring] = OUTLINE
    return framed


def character(name):
    file, box, height, exclude = CHARS[name]
    img = np.array(Image.open(os.path.join(REF, file)).convert('RGB'))
    rgb, fg = segment(img, box, exclude)
    return pixel_sprite(rgb, fg, height, 34 if name in ('varkos', 'axioma') else 30)


# ---------- cenário ----------

def crop_tile(box, size=32, colors=20):
    img = Image.open(os.path.join(REF, 'cenario.jpg')).convert('RGB')
    t = img.crop(box).resize((size, size), Image.BOX).convert('RGBA')
    return np.asarray(quantize(t, colors)).copy()


def crop_prop(box, height, colors=24):
    img = np.array(Image.open(os.path.join(REF, 'cenario.jpg')).convert('RGB'))
    rgb, fg = segment(img, box, [])
    return pixel_sprite(rgb, fg, height, colors)


# Painel "Tiles e props": caixas na imagem original (x0, y0, x1, y1).
TILES = {
    'foundry_floor_0': (918, 606, 959, 646),
    'foundry_floor_1': (972, 606, 1013, 646),
    'foundry_floor_2': (1024, 606, 1065, 646),
    'foundry_plate': (1078, 606, 1119, 646),
    'foundry_mark_blue': (1131, 606, 1172, 646),
    'foundry_mark_red': (1183, 606, 1224, 646),
    'foundry_rune': (1235, 606, 1276, 646),
    'foundry_molten_0': (918, 662, 964, 708),
    'foundry_stripes': (974, 662, 1014, 708),
    'foundry_grate': (1021, 666, 1061, 708),
}
PROPS = {
    'foundry_anvil': ((915, 723, 968, 768), 26),
    'foundry_cart': ((1000, 724, 1046, 768), 24),
    'foundry_gear': ((1046, 724, 1108, 776), 36),
    'foundry_furnace_0': ((1118, 724, 1178, 776), 40),
    'foundry_pipe': ((1186, 726, 1278, 777), 34),
    'foundry_banner': ((1210, 660, 1250, 712), 34),
    # Relés da cena principal (fora do painel, inteiros): círculo (azul), triângulo (vermelho), quadrado (cinza).
    'foundry_relay_blue_on': ((417, 148, 520, 266), 40),
    'foundry_relay_red_on': ((594, 173, 716, 266), 34),
    'foundry_relay_gray_on': ((792, 158, 893, 266), 40),
}


def off(rgba):
    """Relé desligado: mesmas formas, luz apagada (cores saturadas viram bronze escuro)."""
    out = rgba.astype(np.float32)
    rgb = out[..., :3]
    sat = rgb.max(axis=2) - rgb.min(axis=2)
    glow = (sat > 70) & (rgba[..., 3] > 0)
    gray = rgb.mean(axis=2, keepdims=True)
    rgb[glow] = (gray[glow] * np.array([0.55, 0.45, 0.35]))
    out[..., :3] = rgb
    return np.clip(out, 0, 255).astype(np.uint8)


def wall_face():
    """Parede: blocos de basalto com friso de bronze e rebites (desenhada no código, paleta da referência)."""
    rng = np.random.default_rng(21)
    t = np.zeros((32, 32, 4), np.uint8)
    t[..., 3] = 255
    base = np.array([46, 42, 46])
    t[..., :3] = base
    for row, y in enumerate(range(0, 26, 8)):
        shift = 0 if row % 2 == 0 else 8
        for x in range(-16, 32, 16):
            x0 = x + shift
            tone = base + rng.integers(-6, 8)
            t[y + 1:y + 7, max(0, x0 + 1):max(0, min(32, x0 + 15)), :3] = tone
            t[y + 1, max(0, x0 + 1):max(0, min(32, x0 + 15)), :3] = tone + 14
    t[26:32, :, :3] = [92, 62, 34]
    t[26, :, :3] = [150, 104, 54]
    t[31, :, :3] = [40, 28, 18]
    for x in range(3, 32, 8):
        t[28:30, x:x + 2, :3] = [186, 138, 72]
    return t


def wall_top():
    t = np.zeros((32, 32, 4), np.uint8)
    t[..., 3] = 255
    t[..., :3] = [24, 22, 26]
    for y in range(0, 32, 8):
        t[y, :, :3] = [34, 31, 36]
    for x in range(0, 32, 16):
        t[:, x, :3] = [34, 31, 36]
    t[14:18, 14:18, :3] = [70, 50, 30]
    return t


def molten_frames(tile):
    """Metal fundido contínuo e sem emendas (o recorte da referência tem moldura e formaria grade ao repetir).

    A paleta vem do interior do tile oficial (crosta escura, laranja e amarelo); o padrão é ruído periódico de 32 px,
    então o canal emenda em qualquer direção. Dois quadros: as veias quentes se deslocam meio período.
    """
    a = tile.astype(np.float32)
    inner = a[8:24, 8:24, :3].reshape(-1, 3)
    lum = inner.mean(axis=1)
    hot = inner[lum >= np.percentile(lum, 85)].mean(axis=0)
    mid = inner[(lum >= np.percentile(lum, 40)) & (lum < np.percentile(lum, 85))].mean(axis=0)
    crust = np.array([92, 30, 14], np.float32)
    ys, xs = np.mgrid[0:32, 0:32].astype(np.float32)
    k = 2 * np.pi / 32
    frames = []
    for shift in (0.0, 0.8):
        # veias em crista: perto de zero da soma de ondas periódicas = rachadura incandescente
        w = (np.sin(xs * k * 2 + np.sin(ys * k * 1) * 1.6 + shift)
             + np.sin(ys * k * 2 + np.sin(xs * k * 3) * 1.2 - shift)
             + 0.5 * np.sin((xs - ys) * k * 3 + shift * 2))
        ridge = 1 - np.clip(np.abs(w) / 1.2, 0, 1)
        glow = 0.25 + 0.15 * np.sin(xs * k + ys * k * 2 + shift)  # brilho de fundo variando devagar
        v = np.maximum(ridge, glow)
        rgb = np.where(v[..., None] > 0.8, hot,
                       np.where(v[..., None] > 0.55, mid, np.where(v[..., None] > 0.35, crust * 0.5 + mid * 0.5,
                                                                    crust)))
        q = np.round(rgb / 8) * 8  # poucas cores, como pixel art
        out = np.zeros((32, 32, 4), np.uint8)
        out[..., :3] = np.clip(q, 0, 255).astype(np.uint8)
        out[..., 3] = 255
        frames.append(out)
    return frames[0], frames[1]


def gear_frames(g, n=4):
    """Engrenagem girando: quadros girados (vizinho mais próximo)."""
    img = Image.fromarray(g, 'RGBA')
    return [np.asarray(img.rotate(-i * 360 / (n * 8), resample=Image.NEAREST)) for i in range(n)]


def build(writer):
    for name in CHARS:
        sprite = character(name)
        if name in ('varkos', 'axioma'):
            writer.save('boss_' + name + '_front', 'enemies/bosses', Image.fromarray(sprite, 'RGBA'))
        else:
            writer.save('fdy_' + name + '_0', 'enemies/foundry', Image.fromarray(sprite, 'RGBA'))
    for key, box in TILES.items():
        tile = crop_tile(box)
        if key == 'foundry_molten_0':
            a, b = molten_frames(tile)
            writer.save('foundry_molten_0', 'environment/foundry', Image.fromarray(a, 'RGBA'))
            writer.save('foundry_molten_1', 'environment/foundry', Image.fromarray(b, 'RGBA'))
        else:
            writer.save(key, 'environment/foundry', Image.fromarray(tile, 'RGBA'))
    writer.save('foundry_floor_3', 'environment/foundry',
                Image.fromarray(np.ascontiguousarray(crop_tile(TILES['foundry_floor_0'])[:, ::-1]), 'RGBA'))
    writer.save('foundry_wall_face', 'environment/foundry', Image.fromarray(wall_face(), 'RGBA'))
    writer.save('foundry_wall_top', 'environment/foundry', Image.fromarray(wall_top(), 'RGBA'))
    for key, (box, height) in PROPS.items():
        prop = crop_prop(box, height)
        if key == 'foundry_gear':
            for i, f in enumerate(gear_frames(prop)):
                writer.save(f'foundry_gear_{i}', 'environment/foundry', Image.fromarray(f, 'RGBA'))
        elif key == 'foundry_furnace_0':
            a = prop
            b = prop.astype(np.float32)
            hot = (b[..., 0] > 170) & (b[..., 3] > 0)
            b[hot, 1] = np.clip(b[hot, 1] * 1.2, 0, 255)
            writer.save('foundry_furnace_0', 'environment/foundry', Image.fromarray(a, 'RGBA'))
            writer.save('foundry_furnace_1', 'environment/foundry', Image.fromarray(b.astype(np.uint8), 'RGBA'))
        elif key.endswith('_on'):
            writer.save(key, 'environment/foundry', Image.fromarray(prop, 'RGBA'))
            writer.save(key[:-3] + '_off', 'environment/foundry', Image.fromarray(off(prop), 'RGBA'))
        else:
            writer.save(key, 'environment/foundry', Image.fromarray(prop, 'RGBA'))
