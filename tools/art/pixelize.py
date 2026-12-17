"""Converte as imagens oficiais de referência em pixel art na resolução interna do jogo.

1. Reduz a imagem para a grade de pixels do jogo (média de cada bloco).
2. Quantiza com k-means no espaço Lab, separadamente para cada camada (paleta controlada, sem pontilhado).
O resultado é ampliado 2x por vizinho mais próximo pelo AssetManager, como o restante do jogo.
"""
import cv2
import numpy as np
from PIL import Image


def downscale(img, size):
    return img.resize(size, Image.BOX)


def quantize(rgba, colors, seed=7, protect=()):
    """k-means em Lab sobre os pixels opacos. `protect`: cores RGB que entram na paleta como estão."""
    arr = np.asarray(rgba.convert('RGBA')).copy()
    alpha = arr[..., 3] > 0
    px = arr[..., :3][alpha].reshape(-1, 1, 3).astype(np.uint8)
    if len(px) == 0:
        return rgba
    lab = cv2.cvtColor(px, cv2.COLOR_RGB2LAB).reshape(-1, 3).astype(np.float32)
    k = min(colors, len(np.unique(lab, axis=0)))
    criteria = (cv2.TERM_CRITERIA_EPS + cv2.TERM_CRITERIA_MAX_ITER, 40, 0.5)
    cv2.setRNGSeed(seed)
    _, labels, centers = cv2.kmeans(lab, k, None, criteria, 3, cv2.KMEANS_PP_CENTERS)
    if protect:
        extra = cv2.cvtColor(np.array(protect, dtype=np.uint8).reshape(-1, 1, 3), cv2.COLOR_RGB2LAB)
        centers = np.vstack([centers, extra.reshape(-1, 3).astype(np.float32)])
        d = ((lab[:, None, :] - centers[None, :, :]) ** 2).sum(axis=2)
        labels = d.argmin(axis=1)
    rgb_centers = cv2.cvtColor(centers.astype(np.uint8).reshape(-1, 1, 3), cv2.COLOR_LAB2RGB).reshape(-1, 3)
    out = arr.copy()
    out[..., :3][alpha] = rgb_centers[labels.ravel()]
    return Image.fromarray(out, 'RGBA')
