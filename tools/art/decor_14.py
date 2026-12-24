"""Cenário dos três biomas (1.4): obstáculos com arte do bioma e decoração plana de chão e de parede.

Regra de leitura do jogo: só parece sólido o que é sólido. Por isso:
- os obstáculos (tiles 'O' dos layouts, já sólidos) ganham arte própria por bioma — coluna, coluna partida, estátua
  e sarcófago nas Criptas; formação de cristal, rocha e raiz petrificada nas Cavernas; bloco de máquina, prensa e
  pilha de canos na Fundição;
- a decoração de chão é plana (rachaduras, ossadas, musgo, selos, raízes, esporos, placas de circuito, metal
  incandescente no piso) e a de parede fica na face da parede (estátuas em nicho, trepadeiras, raízes, correntes,
  prensa na parede). Nada disso bloqueia passagem, e nada parece bloquear.

Todos 16x16 na escala de pixel do jogo (o jogo amplia 2x com vizinho mais próximo), paleta BASE.
"""
from common import BASE
from arsenal_items import Icon


def grid(ic, outline=False):
    return (ic.outline() if outline else ic).grid()


# ---------------------------------------------------------------- Criptas

def crypt_column(broken=False):
    ic = Icon()
    top = 6 if broken else 1
    for y in range(top, 15):
        ic.line(4, y, 11, y, 'M')
        ic.px(5, y, 'n')
        ic.px(10, y, 'm')
    ic.line(3, 14, 12, 14, 'm').line(3, 15, 12, 15, 'm')  # base
    if broken:
        ic.pts([(4, 6), (6, 5), (7, 6), (9, 4), (11, 6)], 'n')  # topo quebrado
        ic.pts([(2, 15), (13, 15), (14, 14)], 'M')  # lascas no chão
    else:
        ic.line(3, 0, 12, 0, 'n').line(3, 1, 12, 1, 'M')  # capitel
    ic.pts([(7, 9), (8, 10), (7, 11)], 'm')  # rachadura
    return grid(ic, True)


def crypt_statue():
    ic = Icon()
    for y in range(11, 16):
        ic.line(3, y, 12, y, 'M')
    ic.line(3, 11, 12, 11, 'n')
    ic.line(6, 3, 9, 3, 'n').line(5, 4, 10, 4, 'n').line(5, 5, 10, 5, 'M')  # cabeça encapuzada
    ic.pts([(6, 5), (9, 5)], 'x')  # olhos vazios
    for y in range(6, 11):
        ic.line(5 - (y - 6) // 3, y, 10 + (y - 6) // 3, y, 'M')
    ic.line(7, 6, 7, 10, 'n')  # dobra do manto
    ic.pts([(4, 9), (11, 9)], 'n')  # mãos postas
    return grid(ic, True)


def crypt_sarcophagus():
    ic = Icon()
    for y in range(4, 15):
        ic.line(3, y, 12, y, 'M')
    ic.line(3, 4, 12, 4, 'n').line(4, 3, 11, 3, 'n')
    ic.line(5, 6, 10, 6, 'n').line(7, 6, 7, 12, 'n').line(8, 6, 8, 12, 'n')  # cruz da tampa
    ic.pts([(4, 13), (11, 13), (3, 14), (12, 14)], 'm')
    ic.pts([(6, 9), (9, 9)], 'G')  # selos dourados gastos
    return grid(ic, True)


def crypt_bones():
    ic = Icon()
    ic.line(3, 11, 8, 9, 'b').line(4, 12, 8, 10, 'c')
    ic.pts([(2, 11), (2, 12), (9, 8), (9, 9)], 'b')  # pontas do osso
    ic.line(9, 12, 12, 13, 'b').pts([(8, 12), (13, 13)], 'b')
    ic.pts([(10, 6), (11, 6), (12, 6), (10, 7), (12, 7), (11, 8)], 'b').pts([(11, 7)], 'x')  # crânio
    return grid(ic)


def crypt_crack():
    ic = Icon()
    ic.line(2, 4, 6, 7, 'm').line(6, 7, 7, 11, 'm').line(7, 11, 12, 13, 'm').line(6, 7, 10, 6, 'm')
    ic.pts([(3, 5), (8, 12), (9, 6)], 'd')
    return grid(ic)


def crypt_moss():
    ic = Icon()
    for x, y in [(3, 12), (4, 12), (5, 11), (6, 12), (4, 13), (5, 13), (10, 4), (11, 4), (11, 5), (12, 5),
                 (9, 13), (10, 12), (11, 13), (12, 12)]:
        ic.px(x, y, 'v')
    ic.pts([(5, 12), (11, 4), (10, 13)], 'g')
    return grid(ic)


def crypt_seal():
    """Selo de ressonância no chão: anel de runas apagado (acende de leve no escuro)."""
    ic = Icon()
    import math
    for i in range(24):
        a = i / 24 * 2 * math.pi
        ic.px(int(round(7.5 + 6 * math.cos(a))), int(round(7.5 + 5 * math.sin(a))), 'p' if i % 4 else 'P')
    ic.pts([(7, 5), (8, 5), (6, 7), (9, 7), (7, 9), (8, 9)], 'p')
    return grid(ic)


def crypt_vines():
    ic = Icon()
    ic.line(3, 0, 4, 9, 'v').line(4, 9, 3, 13, 'v').line(11, 0, 12, 6, 'v')
    ic.pts([(2, 4), (5, 6), (3, 11), (13, 3), (10, 5)], 'g')
    return grid(ic)


def crypt_niche_statue():
    ic = Icon()
    for y in range(2, 16):
        ic.line(4, y, 11, y, 'm')  # nicho escuro na parede
    ic.line(6, 4, 9, 4, 'n').line(6, 5, 9, 5, 'n').pts([(6, 5), (9, 5)], 'x')
    for y in range(6, 15):
        ic.line(6, y, 9, y, 'M')
    ic.line(7, 6, 7, 14, 'n')
    return grid(ic, True)


# ---------------------------------------------------------------- Cavernas

def cave_crystal_cluster(variant=0):
    ic = Icon()
    for y in range(11, 16):
        ic.line(2, y, 13, y, 'm')
    spikes = [(4, 2, 6), (8, 0, 7), (11, 4, 5)] if variant == 0 else [(3, 4, 5), (7, 1, 8), (10, 3, 6)]
    for x, top, w in spikes:
        for y in range(top, 12):
            half = max(0, (y - top) // 3)
            ic.line(x - half, y, x + half, y, 'p')
            ic.px(x - half, y, 'P')
    ic.pts([(8, 1), (4, 3), (11, 5)], 'F')
    return grid(ic, True)


def cave_rock():
    ic = Icon()
    for y in range(5, 15):
        w = 5 - abs(y - 10) // 2
        ic.line(7 - w, y, 8 + w, y, 'M')
    ic.line(4, 6, 9, 5, 'n').pts([(5, 8), (10, 9)], 'n').pts([(6, 12), (11, 13)], 'm')
    ic.pts([(9, 7), (10, 8)], 'p')  # veio de cristal
    return grid(ic, True)


def cave_root_pillar():
    ic = Icon()
    for y in range(0, 16):
        ic.line(5, y, 10, y, 'T')
    ic.line(4, 12, 2, 15, 'T').line(11, 12, 13, 15, 'T').line(6, 0, 6, 15, 't')
    ic.pts([(8, 3), (9, 7), (7, 11)], 'p').pts([(8, 4), (9, 8)], 'P')  # corrupção correndo na raiz
    return grid(ic, True)


def cave_roots_floor():
    ic = Icon()
    ic.line(1, 9, 6, 10, 'T').line(6, 10, 10, 8, 'T').line(10, 8, 14, 9, 'T').line(6, 10, 7, 14, 'T')
    ic.pts([(3, 9), (9, 8), (7, 13)], 'p')
    return grid(ic)


def cave_spores(frame):
    ic = Icon()
    pts = [(4, 10), (7, 8), (10, 11), (12, 7), (6, 12)]
    for i, (x, y) in enumerate(pts):
        ic.px(x, y - (frame + i) % 3, 'Y' if (i + frame) % 2 else 'G')
    ic.pts([(3, 13), (4, 13), (5, 13), (10, 14), (11, 14)], 'q')  # tapete de musgo dourado
    return grid(ic)


def cave_shards():
    ic = Icon()
    ic.pts([(3, 11), (4, 10), (4, 11), (9, 12), (10, 11), (12, 8), (12, 9)], 'p')
    ic.pts([(4, 10), (10, 11), (12, 8)], 'P')
    return grid(ic)


def cave_hanging_roots():
    ic = Icon()
    ic.line(3, 0, 4, 12, 'T').line(8, 0, 7, 8, 'T').line(12, 0, 12, 10, 'T')
    ic.pts([(4, 12), (7, 8), (12, 10)], 'p')
    return grid(ic)


# ---------------------------------------------------------------- Fundição

def fdy_machine():
    ic = Icon()
    for y in range(2, 16):
        ic.line(2, y, 13, y, 'u')
    ic.line(2, 2, 13, 2, 'i').line(2, 15, 13, 15, 'x')
    for x in (4, 11):
        for y in (4, 13):
            ic.px(x, y, 'i')  # rebites
    ic.line(5, 7, 10, 7, 'y').line(5, 10, 10, 10, 'y')  # frisos de bronze
    ic.pts([(7, 8), (8, 9)], 'O')  # janela da caldeira
    return grid(ic, True)


def fdy_press():
    ic = Icon()
    ic.line(2, 0, 2, 15, 'u').line(13, 0, 13, 15, 'u').line(3, 0, 12, 0, 'i')
    for y in range(3, 8):
        ic.line(4, y, 11, y, 'y')  # pistão
    ic.line(7, 0, 7, 2, 'i').line(8, 0, 8, 2, 'i')
    for y in range(12, 16):
        ic.line(3, y, 12, y, 'u')  # bigorna da prensa
    ic.line(4, 11, 11, 11, 'j')  # chapa quente
    return grid(ic, True)


def fdy_pipes():
    ic = Icon()
    for x0 in (3, 7, 11):
        for y in range(1, 16):
            ic.line(x0, y, x0 + 2, y, 'y' if x0 != 7 else 'o')
        ic.line(x0 - 1, 6, x0 + 3, 6, 'u').line(x0 - 1, 12, x0 + 3, 12, 'u')  # braçadeiras
    return grid(ic, True)


def fdy_circuit():
    """Placa de circuito no chão: trilhas de cobre e runas da Fundição (plana)."""
    ic = Icon()
    ic.line(1, 8, 6, 8, 'y').line(6, 8, 6, 3, 'y').line(6, 3, 12, 3, 'y').line(9, 8, 14, 8, 'y')
    ic.line(9, 8, 9, 13, 'y')
    ic.pts([(6, 8), (12, 3), (9, 13)], 'z').pts([(1, 8), (14, 8)], 'O')
    return grid(ic)


def fdy_ingots(frame):
    ic = Icon()
    hot = 'j' if frame else 'O'
    ic.line(3, 10, 7, 10, hot).line(3, 11, 7, 11, 'o')
    ic.line(8, 12, 12, 12, hot).line(8, 13, 12, 13, 'o')
    ic.pts([(4, 9), (9, 11)], 'Y')
    return grid(ic)


def fdy_scorch():
    ic = Icon()
    for x, y in [(4, 7), (5, 8), (6, 8), (7, 9), (8, 9), (9, 8), (10, 9), (6, 10), (8, 10), (11, 7)]:
        ic.px(x, y, 'd')
    ic.pts([(7, 8), (9, 9)], 'o')
    return grid(ic)


def fdy_chains():
    ic = Icon()
    for x in (4, 11):
        for y in range(0, 14, 2):
            ic.px(x, y, 'i').px(x, y + 1, 'u')
    ic.pts([(3, 14), (4, 15), (5, 14), (10, 12), (11, 13), (12, 12)], 'i')  # ganchos
    return grid(ic, True)


def build_grids():
    return {
        # obstáculos ('O'): 3 variantes por bioma
        'pillar_crypt_0': crypt_column(), 'pillar_crypt_1': crypt_column(True), 'pillar_crypt_2': crypt_statue(),
        'pillar_crypt_3': crypt_sarcophagus(),
        'pillar_cave_0': cave_crystal_cluster(0), 'pillar_cave_1': cave_rock(), 'pillar_cave_2': cave_root_pillar(),
        'pillar_cave_3': cave_crystal_cluster(1),
        'pillar_fdy_0': fdy_machine(), 'pillar_fdy_1': fdy_press(), 'pillar_fdy_2': fdy_pipes(),
        'pillar_fdy_3': fdy_machine(),
        # chão (planos)
        'crypt_bones': crypt_bones(), 'crypt_crack': crypt_crack(), 'crypt_moss': crypt_moss(),
        'crypt_seal': crypt_seal(),
        'cave_roots': cave_roots_floor(), 'cave_spores_0': cave_spores(0), 'cave_spores_1': cave_spores(1),
        'cave_spores_2': cave_spores(2), 'cave_shards': cave_shards(),
        'fdy_circuit': fdy_circuit(), 'fdy_ingots_0': fdy_ingots(0), 'fdy_ingots_1': fdy_ingots(1),
        'fdy_scorch': fdy_scorch(),
        # parede
        'crypt_vines': crypt_vines(), 'crypt_niche': crypt_niche_statue(),
        'cave_hanging_roots': cave_hanging_roots(), 'fdy_chains': fdy_chains(),
    }


def build(writer):
    for key, g in build_grids().items():
        writer.save_grid(key, 'environment/decor14', g, BASE)
