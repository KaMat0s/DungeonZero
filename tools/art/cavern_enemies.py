"""Inimigos das Cavernas da Corrupção recortados da folha oficial (reference/bioma2/inimigos_bioma.png).

Fidelidade à arte enviada: cada inimigo é recortado da folha com um polígono traçado à mão sobre a silhueta
(contorno preto do desenho), refinado por GrabCut numa faixa estreita em volta do polígono; "buracos" marcam o
fundo preso entre pernas e braços; "forçados" devolvem partes finas e escuras (cajado, pernas). O recorte é
reduzido (média por área) para a altura do jogo e quantizado em Lab. Ao contrário dos sprites de 16 px, estes
ficam na resolução da tela (1 pixel da arte = 1 pixel da tela): a 2 px por pixel o desenho virava borrão.

Saída: enemies/caverns/<nome>_0.png (pose) e _1.png (respiração: corpo 1 px acima), mais um contorno escuro de
1 px para ler sobre o chão escuro das cavernas.
"""
import os

import cv2
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi

from pixelize import quantize

HERE = os.path.dirname(os.path.abspath(__file__))
SHEET = os.path.join(HERE, 'reference', 'bioma2', 'inimigos_bioma.png')
FOLDER = 'enemies/caverns'
COLORS = 28
OUTLINE = (10, 6, 16, 255)

# nome: (recorte x0,y0,x1,y1 na folha, polígonos em coordenadas do recorte, altura final em pixels)
E = {
 'crawler': ((60,460,290,612), [[(14,147),(18,118),(28,92),(36,80),(44,76),(56,82),(58,70),(60,50),(72,47),(84,48),(84,25),(100,25),(110,32),(122,40),(128,22),(136,20),(150,40),(152,55),(164,52),(168,70),(176,76),(186,76),(198,80),(206,94),(212,110),(216,130),(216,147)]], 32),
 'knight': ((345,385,630,606), [[(10,214),(10,135),(40,112),(75,100),(98,92),(95,65),(100,50),(110,40),(125,45),(130,55),(140,50),(140,10),(150,8),(155,28),(175,25),(185,18),(193,40),(190,55),(200,50),(212,55),(214,80),(225,95),(240,68),(250,66),(258,85),(266,88),(270,130),(262,180),(252,202),(238,198),(225,192),(222,214),(100,214),(100,192),(60,202),(14,214)]], 56),
 'caster': ((660,385,920,606), [[(20,100),(35,93),(70,72),(85,62),(100,40),(110,28),(125,22),(140,28),(150,40),(160,55),(163,62),(166,80),(178,86),(192,100),(203,62),(190,40),(185,30),(195,12),(212,5),(230,8),(245,25),(248,42),(240,58),(225,62),(218,72),(213,100),(215,110),(213,118),(222,120),(227,140),(225,160),(215,168),(200,172),(194,200),(192,212),(80,212),(35,206),(18,200),(16,175),(18,150),(20,130),(24,115)]], 54),
 'sentinel': ((930,370,1200,606), [[(22,125),(25,105),(40,94),(48,106),(62,85),(72,78),(75,48),(82,42),(98,32),(100,20),(118,9),(126,12),(132,44),(145,40),(153,48),(156,66),(195,66),(211,38),(226,36),(233,54),(250,80),(262,90),(264,180),(259,216),(246,229),(196,229),(162,233),(158,200),(150,183),(130,178),(113,186),(106,233),(70,233),(66,216),(48,226),(24,226),(20,200),(28,188),(40,178),(20,170),(16,150)]], 58),
 'stalker': ((1245,440,1500,606), [[(10,112),(12,98),(25,82),(40,70),(55,66),(68,66),(82,60),(96,48),(108,45),(118,50),(126,40),(128,22),(140,18),(160,25),(172,35),(178,50),(178,68),(185,82),(195,88),(210,92),(222,96),(230,110),(232,130),(228,152),(215,156),(200,142),(190,134),(183,130),(180,140),(178,152),(172,163),(150,163),(148,140),(140,128),(128,120),(120,130),(112,150),(100,156),(70,163),(50,163),(40,152),(28,149),(20,146),(25,135),(38,127),(55,118),(72,110),(76,96),(62,98),(52,106),(40,112),(28,108),(20,113)]], 40),
 'slime': ((180,790,345,895), [[(22,90),(22,80),(30,72),(48,62),(50,35),(56,28),(70,18),(92,17),(108,25),(116,40),(118,55),(126,65),(138,72),(140,90),(130,91),(30,91)]], 22),
 'skeleton': ((420,755,580,895), [[(18,126),(24,104),(42,78),(50,57),(62,52),(64,32),(68,30),(76,40),(80,22),(95,18),(98,10),(105,12),(118,22),(122,30),(118,45),(122,65),(140,72),(146,78),(145,88),(135,92),(126,86),(118,90),(122,96),(150,118),(152,128),(140,128),(122,115),(122,132),(108,134),(98,120),(82,118),(78,132),(55,134),(50,122),(40,128),(25,130)]], 38),
 'goblin': ((665,765,835,900), [[(22,50),(28,38),(40,42),(44,28),(60,38),(65,25),(75,20),(95,22),(103,32),(118,30),(112,45),(118,55),(125,40),(133,25),(135,16),(146,18),(146,28),(150,50),(152,72),(158,78),(158,84),(150,88),(145,100),(135,115),(122,130),(115,128),(118,120),(108,120),(100,118),(98,124),(80,124),(70,110),(60,118),(52,124),(35,124),(30,112),(38,100),(25,95),(22,80),(28,65)]], 36),
 'bug': ((925,780,1100,895), [[(17,108),(20,85),(30,68),(45,62),(48,42),(45,38),(52,35),(62,22),(78,25),(82,12),(92,15),(100,30),(108,35),(112,45),(118,62),(128,62),(138,70),(142,85),(145,108),(135,108),(130,92),(120,95),(118,110),(108,108),(105,92),(70,92),(62,95),(60,110),(52,108),(48,92),(38,90),(30,108)]], 24),
 'golem': ((1170,755,1370,900), [[(16,128),(17,82),(25,70),(38,62),(40,45),(55,35),(65,28),(80,22),(100,18),(105,12),(120,12),(128,22),(145,35),(160,40),(168,55),(165,72),(175,75),(185,85),(188,110),(185,128),(155,130),(150,118),(140,128),(120,128),(118,120),(85,118),(80,128),(60,130),(55,118),(45,128)]], 42),
}

# Fundo preso dentro da silhueta (sempre fundo).
HOLES = {
 'crawler': [[(40,118),(50,112),(52,148),(36,148)], [(84,125),(120,122),(122,148),(84,148)],
             [(142,125),(170,120),(172,148),(142,148)], [(188,118),(196,118),(196,148),(188,148)]],
 'sentinel': [[(113,233),(130,182),(150,186),(158,233)]],
}

# Faixa (px) em que o GrabCut pode mudar a borda do polígono; ausente = GrabCut livre dentro do polígono.
BAND = {'stalker': 3, 'crawler': 3, 'slime': 2, 'skeleton': 2, 'goblin': 2, 'bug': 2, 'golem': 2}

# Partes finas e escuras que o GrabCut perderia (sempre personagem).
FORCE = {
 'caster': [[(211,60),(218,60),(196,212),(189,212)]],
 'crawler': [[(34,78),(46,80),(26,146),(15,146)], [(64,80),(78,84),(66,146),(56,146)],
             [(178,78),(190,80),(184,146),(174,146)], [(196,80),(206,84),(216,146),(205,146)],
             [(96,110),(104,110),(103,146),(97,146)], [(138,110),(146,110),(145,146),(139,146)]],
}


def _mask(size, polys):
    m = Image.new('L', size, 0)
    d = ImageDraw.Draw(m)
    for p in polys:
        d.polygon([tuple(v) for v in p], fill=255)
    return np.array(m) > 0


def cut(sheet, name):
    box, polys, _ = E[name]
    x0, y0, x1, y1 = box
    c = sheet[y0:y1, x0:x1].copy()
    h, w = c.shape[:2]
    inside = _mask((w, h), polys)
    ring = 6
    mask = np.full((h, w), cv2.GC_BGD, np.uint8)
    mask[ndi.binary_dilation(inside, iterations=ring)] = cv2.GC_PR_BGD
    mask[inside] = cv2.GC_PR_FGD
    mx = c.max(axis=2)
    mn = c.min(axis=2)
    strong = ((mx > 120) | ((mx > 70) & (mx - mn < 35))) & ndi.binary_erosion(inside, iterations=ring)
    mask[strong] = cv2.GC_FGD
    band = BAND.get(name)
    if band:
        mask[ndi.binary_erosion(inside, iterations=band)] = cv2.GC_FGD
        mask[~ndi.binary_dilation(inside, iterations=band)] = cv2.GC_BGD
    if name in HOLES:
        mask[_mask((w, h), HOLES[name])] = cv2.GC_BGD
    bgm = np.zeros((1, 65))
    fgm = np.zeros((1, 65))
    cv2.setRNGSeed(11)
    cv2.grabCut(c[..., ::-1].copy(), mask, None, bgm, fgm, 6, cv2.GC_INIT_WITH_MASK)
    fg = (mask == cv2.GC_FGD) | (mask == cv2.GC_PR_FGD)
    fg = ndi.binary_opening(fg, iterations=1)
    if name in FORCE:
        fg |= _mask((w, h), FORCE[name])
    return c, fg


def sprite(sheet, name):
    c, fg = cut(sheet, name)
    ys, xs = np.where(fg)
    c = c[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    fg = fg[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    h = E[name][2]
    w = max(1, int(round(c.shape[1] * h / c.shape[0])))
    rgb = cv2.resize(c, (w, h), interpolation=cv2.INTER_AREA)
    alpha = cv2.resize(fg.astype(np.float32), (w, h), interpolation=cv2.INTER_AREA) > 0.45
    rgba = np.zeros((h, w, 4), np.uint8)
    rgba[..., :3] = rgb
    rgba[..., 3] = alpha * 255
    rgba = np.asarray(quantize(Image.fromarray(rgba, 'RGBA'), COLORS)).copy()
    # Contorno escuro de 1 px (moldura de 1 px em volta para caber).
    framed = np.zeros((h + 2, w + 2, 4), np.uint8)
    framed[1:-1, 1:-1] = rgba
    solid = framed[..., 3] > 0
    ring = ndi.binary_dilation(solid, structure=np.array([[0, 1, 0], [1, 1, 1], [0, 1, 0]])) & ~solid
    framed[ring] = OUTLINE
    return framed


def breathe(rgba):
    """Quadro 2: corpo 1 px acima (a linha de baixo fica no lugar: os pés não flutuam)."""
    out = np.zeros_like(rgba)
    out[:-2] = rgba[1:-1]
    out[-2:] = rgba[-2:]
    return out


NAMES = list(E)
# Desenhados olhando para a esquerda na folha: espelhados para o padrão do jogo (olhando para a direita).
FACING_LEFT = {'knight', 'stalker'}


def build(writer):
    sheet = np.array(Image.open(SHEET).convert('RGB'))
    for name in NAMES:
        base = sprite(sheet, name)
        if name in FACING_LEFT:
            base = base[:, ::-1].copy()
        writer.save(f'cav_{name}_0', FOLDER, Image.fromarray(base, 'RGBA'))
        writer.save(f'cav_{name}_1', FOLDER, Image.fromarray(breathe(base), 'RGBA'))
