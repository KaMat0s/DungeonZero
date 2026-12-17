"""Ferramentas comuns do gerador de pixel art do Dungeon Zero.

As artes são grades de caracteres (um caractere por pixel, '.' transparente) convertidas em PNG sem escala.
O jogo amplia 2x por vizinho mais próximo (AssetManager). A paleta base é a mesma de Palette.SPRITE_COLORS.
"""
import os
from PIL import Image

# Paleta base (idêntica a dungeonzero.utils.Palette.SPRITE_COLORS).
BASE = {
    'K': (18, 13, 22), 'H': (59, 42, 38), 'h': (96, 66, 54), 'S': (224, 169, 138), 's': (185, 122, 98),
    'E': (26, 20, 32), 'A': (138, 143, 163), 'a': (86, 90, 110), 'L': (196, 200, 214), 'R': (142, 27, 42),
    'r': (92, 15, 28), 'B': (58, 38, 32), 'G': (214, 162, 58), 'W': (216, 220, 230), 'Y': (255, 214, 92),
    'O': (240, 128, 40), 'o': (176, 60, 24), 'F': (255, 246, 196), 'M': (70, 62, 82), 'm': (44, 38, 54),
    'n': (100, 90, 116), 'd': (30, 25, 38), 'g': (88, 168, 92), 'v': (44, 104, 60), 'l': (170, 230, 150),
    'b': (220, 212, 190), 'c': (150, 140, 124), 'e': (255, 60, 60), 'q': (110, 150, 64), 'Q': (66, 96, 40),
    't': (120, 78, 44), 'T': (78, 48, 28), 'i': (120, 124, 140), 'u': (58, 60, 72), 'p': (150, 90, 230),
    'P': (210, 170, 255), 'x': (12, 8, 16), 'y': (190, 120, 30), 'z': (84, 170, 255), 'Z': (196, 228, 255),
    'w': (30, 64, 128), 'j': (255, 120, 40),
}


def hexrgb(value):
    return ((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF)


def shade(rgb, factor):
    return tuple(max(0, min(255, int(round(c * factor)))) for c in rgb)


def render(grid, palette):
    """Converte uma grade em imagem RGBA. Linhas de larguras diferentes ou cores desconhecidas geram erro."""
    width = len(grid[0])
    img = Image.new('RGBA', (width, len(grid)), (0, 0, 0, 0))
    for y, row in enumerate(grid):
        if len(row) != width:
            raise ValueError(f'linha {y} com largura {len(row)} (esperado {width})')
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            if ch not in palette:
                raise ValueError(f'cor desconhecida {ch!r}')
            rgb = palette[ch]
            img.putpixel((x, y), rgb + (255,) if len(rgb) == 3 else rgb)
    return img


class AssetWriter:
    """Grava PNGs em src/main/resources/assets e monta o índice chave=caminho lido pelo AssetManager."""

    def __init__(self, resources_dir):
        self.root = os.path.join(resources_dir, 'assets')
        self.entries = []

    def save(self, key, folder, image):
        rel = f'{folder}/{key}.png'
        path = os.path.join(self.root, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path, optimize=True)
        if any(k == key for k, _ in self.entries):
            raise ValueError(f'chave duplicada {key}')
        self.entries.append((key, rel))

    def save_grid(self, key, folder, grid, palette):
        self.save(key, folder, render(grid, palette))

    def write_index(self):
        lines = ['# Gerado por tools/art/build_assets.py. Formato: chave=caminho relativo a /assets/']
        lines += [f'{k}={p}' for k, p in sorted(self.entries)]
        with open(os.path.join(self.root, 'index.txt'), 'w', encoding='utf-8') as f:
            f.write('\n'.join(lines) + '\n')
