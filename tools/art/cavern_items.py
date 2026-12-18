"""Ícones (16x16) dos equipamentos das Cavernas da Corrupção (andar 6+).

Cada ícone parte da silhueta de um item das Criptas da mesma categoria (para manter a leitura da categoria) e
recebe material próprio das Cavernas: cristal violeta, esporos dourados, aço profanado ou pedra do núcleo, com
detalhes desenhados por cima (veios, runas, esporos, facetas).
"""
import re

from common import BASE
from items import WEAPONS

JAVA_GRIDS = '../../src/main/java/dungeonzero/utils/ItemSpriteData.java'


def java_grid(name):
    with open(JAVA_GRIDS, encoding='utf-8') as f:
        src = f.read()
    block = re.search(r'String\[\] ' + name + r' = \{(.*?)\};', src, re.S).group(1)
    rows = re.findall(r'"([^"]*)"', block)
    return [r.ljust(16, '.') for r in rows] + ['.' * 16] * (16 - len(rows))


def remap(grid, mapping):
    return [''.join(mapping.get(ch, ch) for ch in row) for row in grid]


def paint(grid, points):
    rows = [list(r) for r in grid]
    for (x, y, ch) in points:
        if rows[y][x] != '.':
            rows[y][x] = ch
    return [''.join(r) for r in rows]


def build_icons():
    w = WEAPONS
    icons = {}
    # Sabre de Cristal: lâmina violeta facetada, guarda de ouro.
    icons['crystal_saber'] = paint(remap(w['crimson_saber'], {'R': 'P', 'r': 'p', 'W': 'F'}),
                                   [(10, 5, 'W'), (8, 7, 'W'), (6, 9, 'W')])
    # Machado de Esporos: lâmina verde-musgo com pontos de esporo dourados.
    icons['spore_axe'] = paint(remap(w['war_axe'], {'W': 'l', 'L': 'g', 'i': 'v'}),
                               [(2, 3, 'Y'), (4, 4, 'Y'), (3, 6, 'Y'), (5, 2, 'O')])
    # Lança Cristalina: ponta de estalactite violeta, haste escura.
    icons['crystal_lance'] = remap(w['guardian_spear'], {'W': 'P', 'L': 'F', 'i': 'p', 't': 'm', 'T': 'x'})
    # Presas do Vazio: lâminas quase negras com fio violeta.
    icons['void_fangs'] = remap(w['twin_fangs'], {'W': 'p', 'L': 'P', 'i': 'x', 'G': 'n'})
    # Espadão Profanado: aço escurecido com runas vermelhas.
    icons['desecrated_greatsword'] = paint(remap(w['iron_greatsword'], {'W': 'n', 'L': 'M', 'i': 'm', 'G': 'r'}),
                                           [(12, 2, 'e'), (10, 4, 'e'), (8, 6, 'e'), (6, 8, 'e')])
    # Martelo do Núcleo: cabeça de cristal violeta com brilho.
    icons['core_hammer'] = remap(w['titanic_hammer'], {'W': 'P', 'L': 'F', 'i': 'p', 'u': 'x', 'a': 'x', 'A': 'p'})
    # Armaduras
    icons['spore_mantle'] = paint(remap(java_grid('LEATHER_ARMOR'), {'T': 'v', 't': 'g', 'B': 'Q', 'G': 'Y'}),
                                  [(5, 4, 'Y'), (10, 5, 'Y'), (7, 8, 'O'), (9, 9, 'Y')])
    icons['warden_mail'] = paint(remap(java_grid('IRON_ARMOR'), {'A': 'z', 'a': 'w', 'L': 'Z', 'u': 'G'}),
                                 [(7, 6, 'G'), (8, 6, 'G')])
    icons['crystal_plate'] = paint(remap(java_grid('IRON_ARMOR'), {'A': 'p', 'a': 'x', 'L': 'P', 'u': 'G'}),
                                   [(7, 4, 'F'), (8, 5, 'F'), (6, 9, 'F')])
    # Acessórios
    icons['purity_ring'] = remap(java_grid('VIGIL_RING'), {'z': 'b', 'Z': 'W', 'w': 'c'})
    icons['crystal_heart'] = paint(remap(java_grid('ABYSS_HEART'), {'p': 'P', 'P': 'F', 'x': 'p', 'e': 'Y'}),
                                   [(4, 3, 'W')])
    return icons


FOLDERS = {
    'spore_mantle': 'items/armor', 'warden_mail': 'items/armor', 'crystal_plate': 'items/armor',
    'purity_ring': 'items/accessories', 'crystal_heart': 'items/accessories',
}


def build(writer):
    for key, grid in build_icons().items():
        writer.save_grid(key, FOLDERS.get(key, 'items/weapons'), grid, BASE)
