"""Base comum para recortar camadas da imagem oficial do Santuário.

Coordenadas em pixels de arte do jogo (sala de 480x320; a imagem ocupa y 50..320, x 0..480).
Uma unidade de arte = 2 pixels de tela = 3,48 pixels da imagem original.
"""
import cv2
import numpy as np
from PIL import Image

SRC_W, SRC_H = 1672, 941
ART_W, ART_H = 480, 320
TOP = 50
SX = SRC_W / ART_W
SY = SRC_H / (ART_H - TOP)


def to_src(x, y):
    return x * SX, (y - TOP) * SY


class Scene:
    def __init__(self, path):
        self.src = np.asarray(Image.open(path).convert('RGB')).copy()

    def fix_sign_text(self):
        """Placas: troca "de" pelo texto exato do documento (da Chloe / do Luke / da Chrys).

        A letra "e" de "de" é coberta com a cor da placa e recebe a letra certa copiada da própria imagem
        ("a" de "Forja"; "o" de "Caldeirão")."""
        a_glyph = (370, 133, 14, 15)
        o_glyph = (881, 132, 15, 15)
        for target, glyph in (((413, 133, 13, 15), a_glyph), ((925, 132, 12, 15), o_glyph),
                              ((1408, 132, 11, 15), a_glyph)):
            tx, ty, tw, th = target
            gx, gy, gw, gh = glyph
            pad = 3
            board = np.median(self.src[ty - 6:ty - 2, tx - 4:tx + tw + 4].reshape(-1, 3), axis=0)
            self.src[ty - pad:ty + th + pad, tx - pad:tx + tw + pad] = board
            patch = self.src[gy - 1:gy + gh + 1, gx - 1:gx + gw + 1].astype(int)
            lum = patch.mean(axis=2)
            m = lum > 120
            region = self.src[ty + th - gh - 1:ty + th + 1, tx - 1:tx + gw + 1]
            region[m] = patch[m]

    # Fonte compacta (9 linhas: 0 acentos, 1-7 maiúsculas/hastes, 3-7 corpo das minúsculas, 8 descendente)
    # usada para reescrever as linhas pequenas das placas com o texto exato do documento.
    SMALL_FONT = {
        'A': ["....", ".##.", "#..#", "#..#", "####", "#..#", "#..#", "#..#", "...."],
        'C': ["....", ".##.", "#..#", "#...", "#...", "#...", "#..#", ".##.", "...."],
        'F': ["....", "####", "#...", "#...", "###.", "#...", "#...", "#...", "...."],
        'O': ["....", ".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##.", "...."],
        'a': ["....", "....", "....", ".##.", "...#", ".###", "#..#", ".###", "...."],
        'ã': [".#.#", "#.#.", "....", ".##.", "...#", ".###", "#..#", ".###", "...."],
        'd': ["....", "...#", "...#", ".###", "#..#", "#..#", "#..#", ".###", "...."],
        'e': ["....", "....", "....", ".##.", "#..#", "####", "#...", ".###", "...."],
        'ê': [".##.", "#..#", "....", ".##.", "#..#", "####", "#...", ".###", "...."],
        'i': [".", "#", ".", "#", "#", "#", "#", "#", "."],
        'j': ["..", ".#", "..", ".#", ".#", ".#", ".#", ".#", "#."],
        'l': [".", "#", "#", "#", "#", "#", "#", "#", "."],
        'o': ["....", "....", "....", ".##.", "#..#", "#..#", "#..#", ".##.", "...."],
        'r': ["...", "...", "...", "#.#", "##.", "#..", "#..", "#..", "..."],
        't': ["...", "...", ".#.", "###", ".#.", ".#.", ".#.", "..#", "..."],
        ' ': ["..", "..", "..", "..", "..", "..", "..", "..", ".."],
    }
    # (texto, centro x, linha de topo) de cada linha pequena, em pixels de arte da imagem (y sem o TOPO).
    SMALL_LINES = (("A Forja da", 99.5, 34), ("O Caldeirão do", 239.5, 34), ("O Ateliê da", 388.0, 34))

    @classmethod
    def small_text_width(cls, text):
        return sum(len(cls.SMALL_FONT[c][0]) for c in text) + len(text) - 1

    def _reletter(self, small):
        """Reescreve as linhas pequenas com a fonte compacta: a redução de ~3,5x deixava letras ambíguas
        (o "ê" de "Ateliê" virava "ë"). Cor das letras e da madeira tiradas da própria placa."""
        for (text, cx, top), (sx0, _, sx1, _) in zip(self.SMALL_LINES, self.SIGN_LINES):
            width = self.small_text_width(text)
            x0 = int(round(cx - width / 2))
            left = min(x0 - 2, int(sx0 / SX))
            right = max(x0 + width + 2, int(np.ceil(sx1 / SX)))
            area = small[top:top + 9, left:right].astype(np.float32)
            lum = area.mean(axis=2)
            lit = (area[..., 0] > 150) & (lum > 110)
            ink = np.median(area[lit], axis=0) if lit.any() else np.array([243, 170, 92], np.float32)
            board = np.median(area[~lit], axis=0)
            area[lum > board.mean() + 18] = board
            x = x0 - left
            for ch in text:
                rows = self.SMALL_FONT[ch]
                for gy, row in enumerate(rows):
                    for gx, c in enumerate(row):
                        if c == '#':
                            area[gy, x + gx] = ink
                x += len(rows[0]) + 1
            small[top:top + 9, left:right] = area.astype(np.uint8)

    # Linhas pequenas das placas (fonte ~4 px de arte de altura): reduzidas com nitidez (ver art()).
    SIGN_LINES = ((276, 116, 432, 156), (762, 116, 948, 156), (1280, 114, 1434, 156))

    def art(self):
        """Imagem inteira na grade de arte (480x270), sem quantização.

        Redução por média de cada bloco, exceto nas linhas pequenas das placas: ali cada pixel de arte vira letra
        (cor média das letras do bloco) ou placa (média só da madeira do bloco), para o texto continuar legível."""
        small = np.asarray(Image.fromarray(self.src).resize((ART_W, ART_H - TOP), Image.BOX)).copy()
        src = self.src.astype(np.float32)
        for x0, y0, x1, y1 in self.SIGN_LINES:
            ax0, ay0 = int(x0 / SX), int(y0 / SY)
            ax1, ay1 = int(np.ceil(x1 / SX)), int(np.ceil(y1 / SY))
            for ay in range(ay0, ay1):
                for ax in range(ax0, ax1):
                    bx0, bx1 = int(round(ax * SX)), int(round((ax + 1) * SX))
                    by0, by1 = int(round(ay * SY)), int(round((ay + 1) * SY))
                    block = src[by0:by1, bx0:bx1].reshape(-1, 3)
                    text = (block[:, 0] > 150) & (block.mean(axis=1) > 110)
                    if text.mean() >= 0.34:
                        small[ay, ax] = block[text].mean(axis=0)
                    elif (~text).any():
                        small[ay, ax] = block[~text].mean(axis=0)
        self._reletter(small)
        return Image.fromarray(small)

    def grabcut_polygon(self, polygon, iterations=8):
        """Máscara (grade de arte) a partir de um contorno aproximado: dentro = provável objeto, núcleo = objeto,
        fora = fundo. O GrabCut ajusta as bordas na resolução original."""
        pts = np.array([to_src(x, y) for x, y in polygon], np.float32)
        x0, y0 = pts.min(axis=0) - 16
        x1, y1 = pts.max(axis=0) + 16
        x0, y0 = int(max(0, x0)), int(max(0, y0))
        x1, y1 = int(min(SRC_W, x1)), int(min(SRC_H, y1))
        crop = self.src[y0:y1, x0:x1].copy()
        local = (pts - [x0, y0]).astype(np.int32)
        mask = np.full(crop.shape[:2], cv2.GC_BGD, np.uint8)
        cv2.fillPoly(mask, [local], cv2.GC_PR_FGD)
        inner = np.zeros(crop.shape[:2], np.uint8)
        cv2.fillPoly(inner, [local], 1)
        inner = cv2.erode(inner, np.ones((15, 15), np.uint8))
        mask[inner == 1] = cv2.GC_FGD
        bgd = np.zeros((1, 65), np.float64)
        fgd = np.zeros((1, 65), np.float64)
        cv2.grabCut(cv2.cvtColor(crop, cv2.COLOR_RGB2BGR), mask, None, bgd, fgd, iterations, cv2.GC_INIT_WITH_MASK)
        fg = np.where((mask == cv2.GC_FGD) | (mask == cv2.GC_PR_FGD), 255, 0).astype(np.uint8)
        full = np.zeros((SRC_H, SRC_W), np.uint8)
        full[y0:y1, x0:x1] = fg
        small = cv2.resize(full, (ART_W, ART_H - TOP), interpolation=cv2.INTER_AREA)
        out = np.zeros((ART_H, ART_W), np.uint8)
        out[TOP:] = small > 110
        return out

    def grabcut_mask(self, rect, hints=None, iterations=6):
        """Máscara (na grade de arte, 0/1) do objeto dentro do retângulo de arte (x0, y0, x1, y1)."""
        x0, y0, x1, y1 = rect
        sx0, sy0 = to_src(x0, y0)
        sx1, sy1 = to_src(x1, y1)
        sx0, sy0, sx1, sy1 = int(sx0), int(max(0, sy0)), int(min(SRC_W, sx1)), int(min(SRC_H, sy1))
        pad = 12
        cx0, cy0 = max(0, sx0 - pad), max(0, sy0 - pad)
        cx1, cy1 = min(SRC_W, sx1 + pad), min(SRC_H, sy1 + pad)
        crop = self.src[cy0:cy1, cx0:cx1].copy()
        mask = np.zeros(crop.shape[:2], np.uint8)
        r = (sx0 - cx0, sy0 - cy0, sx1 - sx0, sy1 - sy0)
        bgd = np.zeros((1, 65), np.float64)
        fgd = np.zeros((1, 65), np.float64)
        cv2.grabCut(cv2.cvtColor(crop, cv2.COLOR_RGB2BGR), mask, r, bgd, fgd, iterations, cv2.GC_INIT_WITH_RECT)
        if hints:
            for kind, (hx0, hy0, hx1, hy1) in hints:
                a0 = to_src(hx0, hy0)
                a1 = to_src(hx1, hy1)
                mask[int(a0[1]) - cy0:int(a1[1]) - cy0, int(a0[0]) - cx0:int(a1[0]) - cx0] = \
                    cv2.GC_FGD if kind == 'fg' else cv2.GC_BGD
            cv2.grabCut(cv2.cvtColor(crop, cv2.COLOR_RGB2BGR), mask, None, bgd, fgd, iterations,
                        cv2.GC_INIT_WITH_MASK)
        fg = np.where((mask == cv2.GC_FGD) | (mask == cv2.GC_PR_FGD), 255, 0).astype(np.uint8)
        full = np.zeros((SRC_H, SRC_W), np.uint8)
        full[cy0:cy1, cx0:cx1] = fg
        # Reduz para a grade de arte (área), dentro do retângulo pedido.
        small = cv2.resize(full, (ART_W, ART_H - TOP), interpolation=cv2.INTER_AREA)
        out = np.zeros((ART_H, ART_W), np.uint8)
        out[TOP:] = small > 110
        cut = np.zeros_like(out)
        cut[y0:y1, x0:x1] = out[y0:y1, x0:x1]
        return cut
