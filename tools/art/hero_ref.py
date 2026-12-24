"""Herói "Modelo D — Assimétrico" (1.4.1): quadros tirados das referências aprovadas pelo usuário.

Referências (tools/art/reference):
  heroi-modelo-d.png      — turnaround (frente, direita, costas, esquerda) e poses (corte, estocada, bloqueio,
                            esquiva, poção, ressonância);
  heroi-animacoes-d.png   — andar nas 4 direções (4 quadros cada), corte, esquiva, bloqueio e dano/morte (4 cada).

Cada quadro da referência é pixelizado para a escala do jogo (~48 px de altura, 1 px de arte = 1 px lógico):
fundo removido, redução por moda das cores (sem borrar), paleta única tirada das próprias referências, limpeza de
pixels soltos e contorno escuro de 1 px. A espada e os efeitos desenhados na referência (arcos de corte, linhas de
velocidade, faísca do bloqueio) saem do quadro — o jogo desenha a arma equipada e os próprios efeitos —, mas a
posição da mão e o ângulo da lâmina de cada quadro ficam gravados para a arma do jogo cair exatamente na mão.

Saída: dicionário nome -> (imagem RGBA 64x64 com os pés em y=60, mão (x,y) ou None, ângulo ou None).
"""
import os

import numpy as np
from PIL import Image
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
REF = os.path.join(HERE, 'reference')
SRC = {'anim': os.path.join(REF, 'heroi-animacoes-d.png'), 'sheet': os.path.join(REF, 'heroi-modelo-d.png')}
CELL = 80          # altura da célula
CELL_W = 128       # largura (golpes com o braço estendido)
FEET_Y = 76
K = 64 / 48        # herói com ~64 px de altura (pedido do usuário: detalhes visíveis)
BG = np.array([17, 16, 24])
OUTLINE = (18, 11, 19)

S_ANIM = 2.25 / K  # andar/ações da folha de animações
S_TURN = 6.6 / K / 1.1   # turnaround (1,1x: cabeça do mesmo tamanho da dos quadros de andar)
S_POSE = 4.0 / K   # poses grandes da folha do modelo

# nome: (fonte, caixa x0,y0,x1,y1, escala, recortes de efeitos (caixas que viram fundo))
FRAMES = {}
for i, b in enumerate([(403, 45, 500, 168), (633, 45, 732, 170), (855, 45, 965, 168), (1087, 45, 1186, 170)]):
    FRAMES[f'walk_down_{i}'] = ('anim', b, S_ANIM, [])
for i, b in enumerate([(400, 168, 495, 288), (620, 168, 730, 286), (853, 168, 962, 284), (1092, 168, 1183, 288)]):
    FRAMES[f'walk_right_{i}'] = ('anim', b, S_ANIM, [])
for i, b in enumerate([(416, 286, 502, 405), (644, 286, 733, 405), (880, 286, 967, 407), (1106, 286, 1190, 405)]):
    FRAMES[f'walk_up_{i}'] = ('anim', b, S_ANIM, [])
for i, b in enumerate([(420, 402, 514, 516), (647, 403, 750, 515), (875, 402, 979, 518), (1104, 402, 1189, 516)]):
    FRAMES[f'walk_left_{i}'] = ('anim', b, S_ANIM, [])
FRAMES['cut_0'] = ('anim', (399, 518, 529, 631), S_ANIM, [(500, 518, 529, 575)])
FRAMES['cut_1'] = ('anim', (606, 520, 779, 633), S_ANIM, [])
FRAMES['cut_2'] = ('anim', (840, 522, 1024, 631), S_ANIM, [(958, 536, 1024, 600)])
FRAMES['cut_3'] = ('anim', (1076, 518, 1209, 630), S_ANIM, [])
FRAMES['dodge_0'] = ('anim', (403, 634, 493, 737), S_ANIM, [])
FRAMES['dodge_1'] = ('anim', (607, 639, 728, 734), S_ANIM, [(600, 700, 650, 730)])
FRAMES['dodge_2'] = ('anim', (825, 646, 998, 735), S_ANIM, [(820, 660, 872, 725)])
FRAMES['dodge_3'] = ('anim', (1089, 632, 1182, 737), S_ANIM, [])
FRAMES['block_0'] = ('anim', (404, 737, 518, 855), S_ANIM, [])
FRAMES['block_1'] = ('anim', (623, 731, 732, 855), S_ANIM, [])
FRAMES['block_2'] = ('anim', (858, 732, 995, 856), S_ANIM, [(958, 732, 995, 800)])
FRAMES['block_3'] = ('anim', (1092, 737, 1204, 855), S_ANIM, [])
FRAMES['hurt_0'] = ('anim', (404, 855, 519, 980), S_ANIM, [])
FRAMES['hurt_1'] = ('anim', (623, 865, 733, 982), S_ANIM, [])
FRAMES['death_0'] = ('anim', (841, 892, 970, 981), S_ANIM, [])
FRAMES['death_1'] = ('anim', (1054, 922, 1229, 982), S_ANIM, [])
FRAMES['idle_down'] = ('sheet', (494, 176, 674, 507), S_TURN, [])
FRAMES['idle_right'] = ('sheet', (747, 177, 911, 507), S_TURN, [])
FRAMES['idle_up'] = ('sheet', (1015, 179, 1197, 507), S_TURN, [])
FRAMES['idle_left'] = ('sheet', (1298, 177, 1453, 507), S_TURN, [])
FRAMES['pose_cut'] = ('sheet', (411, 683, 588, 872), S_POSE, [])
FRAMES['pose_thrust'] = ('sheet', (561, 702, 808, 880), S_POSE, [])
FRAMES['pose_block'] = ('sheet', (796, 672, 949, 878), S_POSE, [])
FRAMES['pose_dodge'] = ('sheet', (953, 709, 1145, 876), S_POSE, [(953, 709, 1010, 876)])
FRAMES['pose_potion'] = ('sheet', (1164, 671, 1296, 879), S_POSE, [])
FRAMES['pose_cast'] = ('sheet', (1299, 620, 1517, 889), S_POSE, [(1299, 620, 1517, 690), (1299, 690, 1345, 889),
                                                                  (1470, 690, 1517, 889), (1299, 850, 1517, 889)])


def _load(name, cache={}):
    if name not in cache:
        cache[name] = np.array(Image.open(SRC[name]).convert('RGB')).astype(int)
    return cache[name]


def fg_mask(a):
    diff = np.abs(a - BG).sum(2)
    lum = a.mean(2)
    return (diff > 26) & (lum > 14)


RAY = 16


def interior_mask(a, fg, blade=None):
    """Silhueta com o interior escuro (1.4.1, correção do tronco).

    O peitoral do Modelo D é quase preto na referência (mais escuro que o fundo), e fg_mask o descartava: o tronco
    virava um buraco e a parte cinza do peito, solta do resto, saía como resto pequeno — o herói ficava sem tronco.
    Aqui a silhueta é fechada (fechamento morfológico + preenchimento de buracos), os canais do fundo verdadeiro
    que chegam da borda do recorte saem de novo e o contorno escuro de fora da referência é descartado (o jogo
    desenha o próprio contorno de 1 px)."""
    lum = a.mean(2)
    base = fg | (lum < 9)
    st = ndimage.generate_binary_structure(2, 1)
    sil = ndimage.binary_fill_holes(ndimage.binary_closing(np.pad(base, 4), structure=st, iterations=3))[4:-4, 4:-4]
    sil |= base
    border = np.concatenate([a[0], a[-1], a[:, 0], a[:, -1]])
    bg = np.median(border, 0)
    bgl = np.abs(a - bg).sum(2) <= 10
    lab, _ = ndimage.label(bgl)
    edge_labels = np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))
    reach = np.isin(lab, edge_labels[edge_labels > 0])
    sil &= ~reach
    dist = ndimage.distance_transform_edt(np.pad(sil, 1))[1:-1, 1:-1]
    cand = sil & ~fg & (dist > 2.5)
    # interior de verdade: corpo (sem a espada desenhada) em pelo menos 3 das 4 direções, a até RAY px — o tronco
    # entre cachecol, braços e cinto entra; o vão entre o punho e a guarda da espada, não
    solid = fg & ~sword_mask(a)
    h, w = fg.shape
    hits = np.zeros((h, w), int)
    below = None
    for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        hit = np.zeros((h, w), bool)
        for k in range(1, RAY + 1):
            sh = np.zeros((h, w), bool)
            ys = slice(max(0, -dy * k), h - max(0, dy * k))
            yd = slice(max(0, dy * k), h - max(0, -dy * k))
            xs = slice(max(0, -dx * k), w - max(0, dx * k))
            xd = slice(max(0, dx * k), w - max(0, -dx * k))
            sh[ys, xs] = solid[yd, xd]
            hit |= sh
        hits += hit
        if (dy, dx) == (1, 0):
            below = hit
    # e sempre com corpo embaixo (cinto, pernas): o chão entre os pés e a sombra não viram corpo
    cand &= (hits >= 3) & below
    if blade is not None:
        # a lâmina desenhada na referência (e o contorno dela) não volta pelo interior: o jogo desenha a arma equipada
        (gx, gy), (tx, ty) = blade[0], blade[1]
        yy, xx = np.mgrid[0:h, 0:w].astype(float)
        vx, vy = tx - gx, ty - gy
        ln2 = max(1e-6, vx * vx + vy * vy)
        t = np.clip(((xx - gx) * vx + (yy - gy) * vy) / ln2, -0.15, 1.05)
        d = np.hypot(xx - (gx + t * vx), yy - (gy + t * vy))
        cand &= (d > 4) & (np.hypot(xx - gx, yy - gy) > 8)
    return fg | cand


def sword_mask(a):
    """Lâmina, arcos de corte e linhas de velocidade: claros e pouco saturados (a pele e o dourado ficam).

    Também o azul dos efeitos de Ressonância (não existe azul na roupa do herói)."""
    lum = a.mean(2)
    sat = a.max(2) - a.min(2)
    blue = (a[:, :, 2] > a[:, :, 0] + 25) & (a[:, :, 2] > a[:, :, 1] + 8) & (lum > 40)
    return ((lum > 128) & (sat < 62)) | blue


def blade_geometry(sw, body):
    """Maior componente alongada da máscara da espada: ponta, cabo (lado do corpo) e ângulo (graus, tela)."""
    lab, n = ndimage.label(sw)
    best = None
    cy, cx = ndimage.center_of_mass(body)
    for k in range(1, n + 1):
        ys, xs = np.nonzero(lab == k)
        if len(xs) < 25:
            continue
        pts = np.stack([xs, ys], 1).astype(float)
        c = pts.mean(0)
        cov = np.cov((pts - c).T)
        w, v = np.linalg.eigh(cov)
        if w[0] <= 0:
            w[0] = 1e-3
        elong = w[1] / w[0]
        if elong < 18:
            continue            # arco ou faísca, não lâmina
        ax = v[:, 1]
        proj = (pts - c) @ ax
        e1 = c + ax * proj.min()
        e2 = c + ax * proj.max()
        # cabo = ponta mais perto do centro do corpo
        if np.hypot(e1[0] - cx, e1[1] - cy) < np.hypot(e2[0] - cx, e2[1] - cy):
            grip, tip = e1, e2
        else:
            grip, tip = e2, e1
        score = len(xs) * elong
        if best is None or score > best[0]:
            best = (score, grip, tip)
    if best is None:
        return None
    _, grip, tip = best
    ang = np.degrees(np.arctan2(tip[1] - grip[1], tip[0] - grip[0])) % 360
    return grip, tip, ang


def kmeans(X, k, it=25, seed=3):
    rng = np.random.default_rng(seed)
    C = X[rng.choice(len(X), k, replace=False)].astype(float)
    for _ in range(it):
        d = ((X[:, None, :] - C[None]) ** 2).sum(2)
        lab = d.argmin(1)
        for j in range(k):
            m = X[lab == j]
            if len(m):
                C[j] = m.mean(0)
    return C.round().astype(int)


def prepare(name, interior=True):
    """Recorte da referência sem fundo, sem espada/efeitos (buracos do corpo preenchidos) + geometria da lâmina.

    interior=False reproduz a máscara antiga (só para manter o enquadramento: âncora e mão iguais às de antes)."""
    src, (x0, y0, x1, y1), s, cuts = FRAMES[name]
    a = _load(src)[y0:y1, x0:x1].copy()
    fg = fg_mask(a)
    for (cx0, cy0, cx1, cy1) in cuts:
        fg[max(0, cy0 - y0):max(0, cy1 - y0), max(0, cx0 - x0):max(0, cx1 - x0)] = False
    if interior:
        _, body0, g0, _ = prepare(name, interior=False)
        fg = interior_mask(a, fg, g0)
    sw = sword_mask(a) & fg
    sw = ndimage.binary_dilation(sw, iterations=1) & fg
    body = fg & ~sw
    geom = blade_geometry(sw, body)
    # buracos deixados pela lâmina dentro do corpo: cor do pixel do corpo mais próximo
    closed = ndimage.binary_closing(body, iterations=4) | ndimage.binary_fill_holes(body)
    holes = closed & ~body & sw
    if holes.any():
        _, (iy, ix) = ndimage.distance_transform_edt(~body, return_indices=True)
        a[holes] = a[iy[holes], ix[holes]]
        body = body | holes
    # o que sobrou da espada fora do corpo some; pequenos restos soltos também
    body = drop_small(body)
    if interior and g0 is not None:
        # perto da espada desenhada nada novo entra (guarda, cabo, ponta e o contorno deles): fica como antes
        body &= ~(near_blade(body.shape, g0) & ~body0)
        body = drop_small(body)
    if interior:
        # nada novo abaixo da sola de antes: os pés continuam na âncora
        rows = np.nonzero(body0.any(1))[0]
        if len(rows):
            body[rows.max() + 1:] &= body0[rows.max() + 1:]
            body = drop_small(body)
    return a, body, geom, s


def near_blade(shape, blade, r=5, grip_r=10):
    (gx, gy), (tx, ty) = blade[0], blade[1]
    yy, xx = np.mgrid[0:shape[0], 0:shape[1]].astype(float)
    vx, vy = tx - gx, ty - gy
    ln2 = max(1e-6, vx * vx + vy * vy)
    t = np.clip(((xx - gx) * vx + (yy - gy) * vy) / ln2, -0.15, 1.08)
    d = np.hypot(xx - (gx + t * vx), yy - (gy + t * vy))
    return (d <= r) | (np.hypot(xx - gx, yy - gy) <= grip_r)


def drop_small(body):
    """O que sobrou da espada fora do corpo some; pequenos restos soltos também."""
    lab, n = ndimage.label(body)
    if n > 1:
        sizes = ndimage.sum(body, lab, range(1, n + 1))
        keep = np.isin(lab, [i + 1 for i, sz in enumerate(sizes) if sz >= max(60, sizes.max() * 0.08)])
        body = body & keep
    return body


def palette(names, k=48):
    X = []
    for n in names:
        a, body, _, _ = prepare(n, interior=False)  # paleta de antes: as demais cores do herói não mudam
        X.append(a[body])
    X = np.concatenate(X)
    X = X[np.random.default_rng(0).choice(len(X), min(60000, len(X)), replace=False)]
    return kmeans(X.astype(float), k)


def pixelize(a, body, s, pal, thr=0.45):
    """Redução por média da área de cada pixel (só o corpo) e cor mais próxima da paleta."""
    h = int(round(a.shape[0] / s))
    w = int(round(a.shape[1] / s))
    out = np.zeros((h, w), int) - 1
    for j in range(h):
        ys = slice(int(j * s), max(int(j * s) + 1, int((j + 1) * s)))
        for i in range(w):
            xs = slice(int(i * s), max(int(i * s) + 1, int((i + 1) * s)))
            mm = body[ys, xs]
            if mm.mean() < thr:
                continue
            c = a[ys, xs][mm].mean(0)
            out[j, i] = ((pal - c) ** 2).sum(1).argmin()
    return out


def clean(ix):
    """Pixel isolado (cor diferente dos 4 vizinhos, que concordam entre si) vira a cor dos vizinhos."""
    out = ix.copy()
    h, w = ix.shape
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            c = ix[y, x]
            if c < 0:
                continue
            nb = [ix[y - 1, x], ix[y + 1, x], ix[y, x - 1], ix[y, x + 1]]
            if c not in nb and nb.count(nb[0]) >= 3 and nb[0] >= 0:
                out[y, x] = nb[0]
            elif nb.count(-1) >= 3:
                out[y, x] = -1           # fiapo solto na borda
    return out


def frame_offset(ix):
    """Deslocamento da célula: pés em FEET_Y-1 e centro do tronco (35%–70% da altura) no meio da célula."""
    h, w = ix.shape
    rows = np.nonzero((ix >= 0).any(1))[0]
    bottom = rows.max()
    top = rows.min()
    band = ix[int(top + (bottom - top) * 0.35):int(top + (bottom - top) * 0.7)]
    cols = np.nonzero(band >= 0)[1]
    cxm = cols.mean() if len(cols) else w / 2
    return int(round(CELL_W / 2 - cxm)), FEET_Y - 1 - bottom


def to_cell(ix, pal, grip, s, name, offset=None):
    """Monta a célula: pés em FEET_Y, centro do tronco no meio; contorno de 1 px.

    offset: (ox, oy) fixo — o enquadramento da máscara antiga, para a mão gravada continuar na mão."""
    h, w = ix.shape
    ox, oy = offset if offset is not None else frame_offset(ix)
    img = np.zeros((CELL, CELL_W, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            c = ix[y, x]
            if c >= 0 and 0 <= x + ox < CELL_W and 0 <= y + oy < CELL:
                img[y + oy, x + ox, :3] = pal[c]
                img[y + oy, x + ox, 3] = 255
    al = img[:, :, 3] > 0
    pad = np.pad(al, 1)
    nb = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
    edge = nb & ~al
    img[edge, :3] = OUTLINE
    img[edge, 3] = 255
    hand = None
    if grip is not None:
        hand = (grip[0] / s + ox, grip[1] / s + oy)
    return Image.fromarray(img), hand, (ox, oy)


def extract(names=None, pal=None):
    names = names or list(FRAMES)
    if pal is None:
        pal = palette(names)
    out = {}
    for n in names:
        a0, body0, geom, s0 = prepare(n, interior=False)   # enquadramento e lâmina medidos como antes
        offset = frame_offset(clean(pixelize(a0, body0, s0, pal)))
        a, body, _, s = prepare(n)
        ix = clean(pixelize(a, body, s, pal))
        grip = geom[0] if geom else None
        img, hand, off = to_cell(ix, pal, grip, s, n, offset)
        out[n] = (img, hand, geom[2] if geom else None)
    return out, pal


if __name__ == '__main__':
    frames, pal = extract()
    np.save('/tmp/h32/pal_d.npy', pal)
    names = list(frames)
    cols = 8
    sheet = Image.new('RGBA', (cols * (CELL + 2), ((len(names) + cols - 1) // cols) * (CELL + 2)), (38, 32, 46, 255))
    from PIL import ImageDraw
    for i, n in enumerate(names):
        img, hand, ang = frames[n]
        x, y = (i % cols) * (CELL + 2), (i // cols) * (CELL + 2)
        sheet.alpha_composite(img, (x, y))
    big = sheet.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST)
    d = ImageDraw.Draw(big)
    for i, n in enumerate(names):
        img, hand, ang = frames[n]
        x, y = (i % cols) * (CELL + 2) * 4, (i // cols) * (CELL + 2) * 4
        d.text((x + 2, y + 2), n, fill=(255, 255, 255))
        if hand:
            hx, hy = x + hand[0] * 4, y + hand[1] * 4
            d.ellipse((hx - 4, hy - 4, hx + 4, hy + 4), outline=(0, 255, 0))
            import math
            d.line((hx, hy, hx + math.cos(math.radians(ang)) * 40, hy + math.sin(math.radians(ang)) * 40),
                   fill=(0, 255, 0))
    big.save('/tmp/h32/ref_frames.png')
    for n in names:
        print(n, frames[n][1], frames[n][2])
