"""Menu inicial derivado da imagem oficial (tools/art/reference/menu.png, 1672x941).

A imagem é reduzida para a largura da tela (960 px; escala 960/1672) e centralizada na altura (faixas de 50 px em
cima e embaixo, que continuam as bordas da imagem e escurecem). Por ser uma ilustração com texto, fica na resolução
da tela (pasta ui/screen/, não ampliada pelo AssetManager), e não na grade de 2x2 do cenário.

Camadas (cada uma um PNG):
* fundo (logo, divisórias, Guardião e herói) com os itens do menu removidos; 4 quadros com as chamas roxas
  pulsando;
* runas da espada (4 quadros com brilho pulsando);
* moldura de seleção, seta ▶, ícones e rótulos de cada item.

As coordenadas abaixo estão em pixels da imagem original; dungeonzero.ui.TitleLayout usa as mesmas e a mesma
conversão (floor/ceil), então cada PNG cai exatamente no lugar.
"""
import os

import cv2
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REFERENCE = os.path.join(HERE, 'reference', 'menu.png')
FOLDER = 'ui/screen/title'

SCREEN_W, SCREEN_H = 960, 640
SCALE = SCREEN_W / 1672.0
OFFSET_Y = 50  # (640 - 540) / 2
PREFIX = 'title_'

# Versão em alta resolução (tela cheia): a imagem oficial sem redução (1672 px de largura), com as mesmas faixas
# proporcionais (87 px ≈ 50 × 1672/960). O jogo usa estes PNGs quando a tela do menu é ampliada (ex.: 1920×1080) e
# os desenha no lugar dos de 960 px, nas mesmas posições.
HD = dict(SCREEN_W=1672, SCREEN_H=1115, SCALE=1.0, OFFSET_Y=87, FOLDER='ui/screen/title_hd', PREFIX='hd_title_')
SD = dict(SCREEN_W=SCREEN_W, SCREEN_H=SCREEN_H, SCALE=SCALE, OFFSET_Y=OFFSET_Y, FOLDER=FOLDER, PREFIX=PREFIX)


def _use(profile):
    globals().update(profile)

# Itens: (chave, retângulo do ícone, retângulo do rótulo) — x0, y0, x1, y1 na imagem original.
ITEMS = [
    ('new_game', None, (198, 408, 390, 462)),
    ('continue', (130, 481, 184, 527), (198, 481, 376, 527)),
    ('options', (130, 543, 184, 593), (198, 543, 334, 595)),
    ('statistics', (132, 606, 180, 654), (198, 602, 400, 652)),
    ('credits', (130, 668, 184, 716), (198, 664, 350, 714)),
    ('quit', (132, 732, 184, 782), (198, 733, 278, 779)),
]
FRAME = (62, 390, 530, 476)
FRAME_INTERIOR = (126, 404, 470, 461)
ARROW = (140, 414, 176, 451)
RUNES = (1410, 685, 1550, 895)


def to_screen(rect):
    x0, y0, x1, y1 = rect
    return (int(np.floor(x0 * SCALE)), int(np.floor(y0 * SCALE)) + OFFSET_Y,
            int(np.ceil(x1 * SCALE)), int(np.ceil(y1 * SCALE)) + OFFSET_Y)


def _resize_rgba(rgba):
    """Redução com alfa pré-multiplicado (bordas suaves sem halo escuro)."""
    a = rgba[..., 3:4].astype(np.float32) / 255.0
    pre = rgba[..., :3].astype(np.float32) * a
    w, h = SCREEN_W, int(round(rgba.shape[0] * SCALE))
    pre_s = cv2.resize(pre, (w, h), interpolation=cv2.INTER_AREA)
    a_s = cv2.resize(a, (w, h), interpolation=cv2.INTER_AREA)[..., None]
    rgb = np.where(a_s > 1e-4, pre_s / np.maximum(a_s, 1e-4), 0)
    out = np.zeros((SCREEN_H, SCREEN_W, 4), np.uint8)
    out[OFFSET_Y:OFFSET_Y + h, :, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    out[OFFSET_Y:OFFSET_Y + h, :, 3] = np.clip(a_s[..., 0] * 255, 0, 255).astype(np.uint8)
    return out


def _crop(canvas, rect):
    x0, y0, x1, y1 = to_screen(rect)
    return canvas[y0:y1, x0:x1]


def _ink(src, rect, background):
    """Texto/ícone claro sobre fundo escuro: alfa pela distância à cor do fundo, cor sem o fundo misturado."""
    x0, y0, x1, y1 = rect
    region = src[y0:y1, x0:x1].astype(np.float32)
    bg = np.array(background, np.float32)
    lum = region.mean(axis=2)
    fg_lum = np.percentile(lum, 98)
    alpha = np.clip((lum - bg.mean() - 12) / max(1.0, fg_lum - bg.mean() - 12), 0, 1)
    rgb = np.where(alpha[..., None] > 0.02,
                   (region - (1 - alpha[..., None]) * bg) / np.maximum(alpha[..., None], 0.02), 0)
    full = np.zeros((src.shape[0], src.shape[1], 4), np.uint8)
    full[y0:y1, x0:x1, :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    full[y0:y1, x0:x1, 3] = (alpha * 255).astype(np.uint8)
    return full


def _bands(canvas):
    """Faixas de 50 px: repetem a primeira/última linha da imagem e escurecem até quase preto."""
    # Linha da borda suavizada na horizontal: sem ela a repetição vira listras verticais.
    k = int(round(61 * SCREEN_W / 960)) | 1
    top = cv2.GaussianBlur(canvas[OFFSET_Y:OFFSET_Y + 1].astype(np.float32), (k, 1), 0)[0]
    bottom = cv2.GaussianBlur(canvas[SCREEN_H - OFFSET_Y - 1:SCREEN_H - OFFSET_Y].astype(np.float32), (k, 1), 0)[0]
    void = np.array([8, 5, 12, 255], np.float32)
    for i in range(OFFSET_Y):
        t = (OFFSET_Y - i) / OFFSET_Y  # 1 na borda da tela
        canvas[i] = (top * (1 - t) + void * t).astype(np.uint8)
        canvas[SCREEN_H - 1 - i] = (bottom * (1 - t) + void * t).astype(np.uint8)
    return canvas


def _flicker(base, frames):
    """Chamas e névoa roxas: brilho em onda que sobe pela imagem; o resto não muda."""
    hsv = cv2.cvtColor(np.ascontiguousarray(base[..., :3]), cv2.COLOR_RGB2HSV).astype(np.float32)
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    purple = (h > 125) & (h < 160) & (s > 90) & (v > 70)
    yy, xx = np.mgrid[0:base.shape[0], 0:base.shape[1]]
    out = []
    for i in range(frames):
        phase = 2 * np.pi * i / frames
        k = 960 / SCREEN_W  # mesma onda em qualquer resolução
        gain = 1 + 0.14 * np.sin(phase + (yy * 0.045 - xx * 0.012) * k)
        f = hsv.copy()
        f[..., 2] = np.where(purple, np.clip(v * gain, 0, 255), v)
        frame = base.copy()
        frame[..., :3] = cv2.cvtColor(f.astype(np.uint8), cv2.COLOR_HSV2RGB)
        out.append(frame)
    return out


def _runes(crop, frames):
    """Runas vermelha, azul e branca da espada: brilho pulsando, cada uma numa fase."""
    hsv = cv2.cvtColor(np.ascontiguousarray(crop[..., :3]), cv2.COLOR_RGB2HSV).astype(np.float32)
    v, s = hsv[..., 2], hsv[..., 1]
    glow = (v > 150) & ((s > 120) | (v > 215))
    yy = np.mgrid[0:crop.shape[0], 0:crop.shape[1]][0]
    out = []
    for i in range(frames):
        phase = 2 * np.pi * i / frames
        gain = 1 + 0.22 * np.sin(phase - yy * 0.05 * 960 / SCREEN_W)
        f = hsv.copy()
        f[..., 2] = np.where(glow, np.clip(v * gain, 0, 255), v)
        frame = crop.copy()
        frame[..., :3] = cv2.cvtColor(f.astype(np.uint8), cv2.COLOR_HSV2RGB)
        out.append(frame)
    return out


def build(writer):
    for profile in (SD, HD):
        _use(profile)
        _build(writer)
    _use(SD)


def _build(writer):
    src = np.asarray(Image.open(REFERENCE).convert('RGB'))
    lum = src.astype(np.float32).mean(axis=2)
    background = np.median(src[600:700, 420:520].reshape(-1, 3), axis=0)
    interior = np.median(src[436:446, 400:460].reshape(-1, 3), axis=0)

    # --- itens removidos do fundo ---
    remove = np.zeros(src.shape[:2], np.uint8)
    for _, icon, label in ITEMS:
        for rect in (icon, label):
            if rect:
                x0, y0, x1, y1 = rect
                remove[y0:y1, x0:x1] = (lum[y0:y1, x0:x1] > background.mean() + 25)
    fx0, fy0, fx1, fy1 = FRAME
    r, g = src[..., 0].astype(int), src[..., 1].astype(int)
    # Moldura: vermelho e os reflexos dourados/alaranjados do metal.
    red = ((r > 110) & (r > g * 1.6)) | ((lum > 120) & (r > g * 1.15))
    ix0, iy0, ix1, iy1 = FRAME_INTERIOR
    remove[fy0:fy1, fx0:fx1] = 1  # a moldura inteira sai do fundo
    remove = cv2.dilate(remove, np.ones((5, 5), np.uint8))
    clean = cv2.inpaint(src, remove * 255, 6, cv2.INPAINT_TELEA)

    full = np.dstack([clean, np.full(src.shape[:2], 255, np.uint8)])
    base = _bands(_resize_rgba(full))
    for i, frame in enumerate(_flicker(base, 4)):
        writer.save(f'{PREFIX}bg_{i}', FOLDER, Image.fromarray(frame, 'RGBA'))

    runes = _crop(base, RUNES).copy()
    for i, frame in enumerate(_runes(runes, 4)):
        writer.save(f'{PREFIX}runes_{i}', FOLDER, Image.fromarray(frame, 'RGBA'))

    # --- moldura de seleção (sem o texto e a seta de dentro) ---
    frame_src = src.copy()
    inner = np.zeros(src.shape[:2], np.uint8)
    inner[iy0:iy1, ix0:ix1] = (lum[iy0:iy1, ix0:ix1] > interior.mean() + 30)
    inner = cv2.dilate(inner, np.ones((5, 5), np.uint8))
    frame_src = cv2.inpaint(frame_src, inner * 255, 5, cv2.INPAINT_TELEA)
    alpha = np.zeros(src.shape[:2], np.uint8)
    alpha[fy0:fy1, fx0:fx1] = cv2.dilate(red[fy0:fy1, fx0:fx1].astype(np.uint8), np.ones((3, 3), np.uint8))
    alpha = cv2.morphologyEx(alpha, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8))
    alpha[iy0:iy1, ix0:ix1] = 1
    frame_rgba = np.dstack([frame_src, alpha * 255])
    writer.save(f'{PREFIX}frame', FOLDER, Image.fromarray(_crop(_resize_rgba(frame_rgba), FRAME), 'RGBA'))

    # --- seta, ícones e rótulos ---
    arrow = _ink(src, ARROW, interior)
    writer.save(f'{PREFIX}arrow', FOLDER, Image.fromarray(_crop(_resize_rgba(arrow), ARROW), 'RGBA'))
    for key, icon, label in ITEMS:
        if icon:
            ink = _ink(src, icon, background)
            writer.save(f'{PREFIX}icon_{key}', FOLDER, Image.fromarray(_crop(_resize_rgba(ink), icon), 'RGBA'))
        ink = _ink(src, label, interior if key == 'new_game' else background)
        writer.save(f'{PREFIX}label_{key}', FOLDER, Image.fromarray(_crop(_resize_rgba(ink), label), 'RGBA'))
