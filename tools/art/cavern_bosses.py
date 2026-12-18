"""Bosses das Cavernas recortados exatamente das folhas oficiais (reference/bioma2):

* Cavaleiro Profanado (cavaleiro_profanado.png): sprites de jogo (frente, costas, três quadros de movimento) e as
  animações de combate da folha (ataque horizontal, ataque pesado, investida, ataque de corrupção e os cristais
  que brotam do chão).
* Mantenedor Fúngico (mantenedor_fungico.png): os seis quadros da folha (parado, movimento, preparação, ataque,
  dano e morte).
* Malakar (malakar.png): frente, costas e lado, reduzidos para o tamanho de chefe principal.

As folhas têm fundo escuro liso atrás dos sprites: o recorte é o preenchimento a partir das bordas com tolerância
baixa (o fundo ligado às bordas sai; o interior escuro da armadura fica). Cada quadro é alinhado pelo centro do
corpo (âncora) e pelos pés (base do recorte), para que as animações não "pulem" ao trocar de quadro.
Os quadros ficam na resolução da tela (1 pixel da arte = 1 pixel da tela), como os inimigos das Cavernas.
"""
import os

import cv2
import numpy as np
from PIL import Image
from scipy import ndimage as ndi

HERE = os.path.dirname(os.path.abspath(__file__))
REF = os.path.join(HERE, 'reference', 'bioma2')
FOLDER = 'enemies/bosses'

KNIGHT = 'cavaleiro_profanado.png'
FUNGAL = 'mantenedor_fungico.png'
MALAKAR = 'malakar.png'

# chave: (folha, recorte x0,y0,x1,y1 com y1 = linha dos pés, x da âncora (centro do corpo), escala)
FRAMES = {
    # Cavaleiro Profanado — jogo
    'boss_knight_front': (KNIGHT, (895, 55, 985, 146), 940, 1.0),
    'boss_knight_back': (KNIGHT, (1125, 55, 1210, 146), 1167, 1.0),
    'boss_knight_walk_0': (KNIGHT, (1245, 55, 1320, 146), 1283, 1.0),
    'boss_knight_walk_1': (KNIGHT, (1315, 55, 1390, 146), 1351, 1.0),
    'boss_knight_walk_2': (KNIGHT, (1385, 55, 1455, 146), 1420, 1.0),
    # Cavaleiro Profanado — combate (vista lateral, olhando para a direita)
    'boss_knight_hz_0': (KNIGHT, (1052, 228, 1125, 296), 1080, 1.0),
    'boss_knight_hz_1': (KNIGHT, (1142, 228, 1222, 296), 1170, 1.0),
    'boss_knight_hz_2': (KNIGHT, (1245, 226, 1352, 296), 1275, 1.0),
    'boss_knight_hv_0': (KNIGHT, (1038, 318, 1102, 388), 1072, 1.0),
    'boss_knight_hv_1': (KNIGHT, (1132, 318, 1248, 388), 1170, 1.0),
    'boss_knight_hv_2': (KNIGHT, (1252, 318, 1432, 392), 1320, 1.0),
    'boss_knight_ch_0': (KNIGHT, (1033, 413, 1152, 476), 1125, 1.0),
    'boss_knight_ch_1': (KNIGHT, (1198, 413, 1312, 476), 1280, 1.0),
    'boss_knight_ch_2': (KNIGHT, (1378, 413, 1492, 476), 1460, 1.0),
    'boss_knight_co_0': (KNIGHT, (1062, 503, 1128, 568), 1105, 1.0),
    'boss_knight_co_1': (KNIGHT, (1288, 503, 1357, 568), 1325, 1.0),
    # Cristais de corrupção que brotam do chão (efeito)
    'boss_spike_0': (KNIGHT, (1143, 503, 1197, 570), 1170, 1.0),
    'boss_spike_1': (KNIGHT, (1222, 503, 1278, 570), 1250, 1.0),
    'boss_spike_2': (KNIGHT, (1393, 500, 1522, 574), 1457, 1.0),
    # Mantenedor Fúngico
    'boss_fungal_idle': (FUNGAL, (833, 763, 927, 882), 880, 1.0),
    'boss_fungal_move': (FUNGAL, (943, 763, 1037, 882), 990, 1.0),
    'boss_fungal_prep': (FUNGAL, (1058, 763, 1162, 882), 1110, 1.0),
    'boss_fungal_attack': (FUNGAL, (1173, 763, 1277, 882), 1225, 1.0),
    'boss_fungal_hurt': (FUNGAL, (1288, 763, 1387, 882), 1340, 1.0),
    'boss_fungal_death': (FUNGAL, (1383, 763, 1522, 882), 1450, 1.0),
    # Malakar (reduzido: chefe colossal, cerca de 3,5 tiles de altura)
    'boss_malakar_front': (MALAKAR, (1093, 196, 1258, 406), 1175, 0.58),
    'boss_malakar_back': (MALAKAR, (1263, 196, 1423, 406), 1340, 0.58),
    'boss_malakar_side': (MALAKAR, (1428, 196, 1518, 406), 1470, 0.58),
}
TOLERANCE = 7


def cut(sheet, box):
    x0, y0, x1, y1 = box
    c = sheet[y0:y1, x0:x1].astype(int)
    border = np.concatenate([c[0], c[-1], c[:, 0], c[:, -1]])
    bg = np.median(border, axis=0)
    passable = np.abs(c - bg).max(axis=2) < TOLERANCE
    lab, _ = ndi.label(passable)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    fg = ndi.binary_fill_holes(~np.isin(lab, list(edge)))
    lab2, n2 = ndi.label(fg)
    keep = np.zeros_like(fg)
    if n2:
        sizes = ndi.sum(fg, lab2, range(1, n2 + 1))
        for i, s in enumerate(sizes):
            if s >= 30:
                keep |= lab2 == (i + 1)
    return c.astype(np.uint8), keep


def frame(sheets, key):
    file, box, anchor, scale = FRAMES[key]
    c, fg = cut(sheets[file], box)
    rgba = np.zeros((c.shape[0], c.shape[1], 4), np.uint8)
    rgba[..., :3] = c
    rgba[..., 3] = fg * 255
    ax = anchor - box[0]
    if scale != 1.0:
        h, w = rgba.shape[:2]
        nw, nh = max(1, round(w * scale)), max(1, round(h * scale))
        rgb = cv2.resize(rgba[..., :3], (nw, nh), interpolation=cv2.INTER_AREA)
        a = cv2.resize(fg.astype(np.float32), (nw, nh), interpolation=cv2.INTER_AREA) > 0.5
        rgba = np.zeros((nh, nw, 4), np.uint8)
        rgba[..., :3] = rgb
        rgba[..., 3] = a * 255
        ax = round(ax * scale)
    # Corta só as linhas vazias de cima (a base continua sendo a linha dos pés).
    rows = np.where(rgba[..., 3].any(axis=1))[0]
    rgba = rgba[rows.min():]
    # Centraliza a âncora: o corpo fica no meio da imagem, efeitos podem passar para um lado.
    w = rgba.shape[1]
    half = max(ax, w - ax)
    out = np.zeros((rgba.shape[0], half * 2, 4), np.uint8)
    off = half - ax
    out[:, off:off + w] = rgba
    return out


def build(writer):
    sheets = {f: np.array(Image.open(os.path.join(REF, f)).convert('RGB')) for f in (KNIGHT, FUNGAL, MALAKAR)}
    for key in FRAMES:
        writer.save(key, FOLDER, Image.fromarray(frame(sheets, key), 'RGBA'))
