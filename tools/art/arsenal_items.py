"""Ícones (16x16) das 20 armas novas da 1.3 (Domínio das Ressonâncias).

Cada ícone é desenhado com primitivas (linhas, pontos) numa grade e recebe contorno escuro automático, no mesmo
padrão diagonal dos ícones existentes (cabo embaixo à esquerda, ponta em cima à direita). As cinco categorias novas
(rapier, alabarda, mangual, manoplas, besta) têm silhuetas próprias; as armas novas de categorias antigas mudam a
forma (guarda, lâmina, cabeça) além do material de cada bioma: osso e ferro velho nas Criptas, cristal e corrupção
nas Cavernas, bronze, cobre e escória na Fundição.
"""
from common import BASE

SIZE = 16


class Icon:
    def __init__(self):
        self.g = [['.'] * SIZE for _ in range(SIZE)]

    def px(self, x, y, ch):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            self.g[y][x] = ch
        return self

    def line(self, x0, y0, x1, y1, ch):
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx, sy = (1 if x1 > x0 else -1), (1 if y1 > y0 else -1)
        err = dx - dy
        x, y = x0, y0
        while True:
            self.px(x, y, ch)
            if x == x1 and y == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x += sx
            if e2 < dx:
                err += dx
                y += sy
        return self

    def pts(self, points, ch):
        for x, y in points:
            self.px(x, y, ch)
        return self

    def outline(self):
        out = [row[:] for row in self.g]
        for y in range(SIZE):
            for x in range(SIZE):
                if self.g[y][x] != '.':
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < SIZE and 0 <= ny < SIZE and self.g[ny][nx] not in ('.', 'K'):
                        out[y][x] = 'K'
                        break
        self.g = out
        return self

    def grid(self):
        return [''.join(r) for r in self.g]


# ---------- silhuetas base ----------

def sword(blade='W', edge='i', guard='G', grip='T', pommel='G', guard_len=2, tip=13, wide=False):
    ic = Icon()
    ic.line(4, 11, tip, 2, blade)
    ic.line(5, 11, tip, 3, edge)
    if wide:
        ic.line(4, 10, tip - 1, 2, blade)
    ic.line(4 - guard_len + 1, 9 - guard_len + 1, 6 + guard_len - 1, 13 + guard_len - 1, guard)
    ic.line(3, 12, 1, 14, grip)
    ic.px(1, 14, pommel)
    return ic


def dagger(blade='W', edge='i', guard='G', grip='T'):
    ic = Icon()
    ic.line(6, 9, 11, 4, blade)
    ic.line(7, 9, 11, 5, edge)
    ic.line(4, 8, 7, 11, guard)
    ic.line(5, 10, 3, 12, grip)
    return ic


def rapier(blade='W', guard='G', grip='T', bell='G'):
    ic = Icon()
    ic.line(5, 10, 14, 1, blade)
    ic.pts([(3, 9), (4, 8), (5, 8), (3, 10), (4, 11), (5, 12)], guard)  # arco da guarda envolvendo a mão
    ic.pts([(6, 11), (6, 12), (5, 12)], bell)
    ic.line(4, 11, 2, 13, grip)
    ic.px(1, 14, bell)
    return ic


def axe(head='A', edge='L', haft='t', spike=None):
    ic = Icon()
    ic.line(2, 14, 11, 5, haft)
    ic.pts([(9, 2), (10, 2), (11, 2), (8, 3), (9, 3), (10, 3), (11, 3), (12, 3), (8, 4), (9, 4), (12, 4),
            (13, 4), (9, 5), (13, 5), (13, 6)], head)
    ic.pts([(12, 1), (13, 2), (14, 3), (14, 4), (14, 5), (14, 6)], edge)
    if spike:
        ic.pts([(12, 7), (13, 8)], spike)
    return ic


def halberd(blade='A', edge='L', pole='t', tip='W'):
    ic = Icon()
    ic.line(1, 15, 12, 4, pole)
    ic.line(12, 4, 14, 1, tip)  # ponta de estocada
    ic.pts([(9, 3), (10, 3), (8, 4), (9, 4), (10, 4), (8, 5), (9, 5), (8, 6)], blade)  # lâmina de machado
    ic.pts([(7, 4), (7, 5), (7, 6), (7, 7)], edge)
    ic.pts([(13, 6), (14, 7)], blade)  # gancho de trás
    return ic


def flail(ball='a', spikes='L', chain='i', grip='T', cap='G'):
    ic = Icon()
    ic.line(1, 15, 4, 12, grip)
    ic.px(5, 11, cap)
    ic.pts([(6, 10), (7, 9), (7, 8), (8, 7), (9, 7)], chain)  # corrente em curva
    for y in range(3, 8):
        for x in range(10, 15):
            if (x - 12) ** 2 + (y - 5) ** 2 <= 5:
                ic.px(x, y, ball)
    ic.pts([(12, 1), (15, 5), (12, 9), (9, 5)], spikes)
    return ic


def gauntlets(metal='A', light='L', knuckle='G', cuff='t'):
    ic = Icon()
    for y in range(4, 11):
        for x in range(4, 12):
            if not ((x == 4 or x == 11) and (y == 4 or y == 10)):
                ic.px(x, y, metal)
    ic.line(5, 4, 10, 4, knuckle)  # nós dos dedos
    ic.pts([(5, 5), (6, 6), (5, 7)], light)
    ic.pts([(11, 6), (12, 6), (12, 7), (12, 8)], metal)  # polegar
    for x in range(5, 11):
        ic.px(x, 11, cuff)
        ic.px(x, 12, cuff)
    ic.pts([(6, 13), (9, 13)], cuff)
    return ic


def crossbow(stock='t', bow='A', string='b', bolt='W', metal='i'):
    ic = Icon()
    ic.line(2, 14, 11, 5, stock)  # coronha
    ic.line(6, 4, 13, 11, bow)  # arco atravessado
    ic.line(7, 6, 11, 10, string)
    ic.line(8, 8, 13, 3, bolt)  # virote engatilhado
    ic.pts([(14, 2), (13, 2), (14, 3)], bolt)
    ic.pts([(4, 11), (5, 12)], metal)  # gatilho
    return ic


def spear(head='W', edge='i', shaft='t', band='G'):
    ic = Icon()
    ic.line(1, 15, 11, 5, shaft)
    ic.pts([(12, 4), (12, 3), (13, 3), (13, 2), (14, 2), (14, 1), (11, 4), (12, 5)], head)
    ic.pts([(13, 4), (11, 3)], edge)
    ic.pts([(9, 7), (10, 6)], band)
    return ic


def hammer(head='A', light='L', haft='t', band='G'):
    ic = Icon()
    ic.line(2, 14, 9, 7, haft)
    cx, cy = 11, 5
    for y in range(SIZE):
        for x in range(SIZE):
            u = (x - cx) - (y - cy)  # ao longo do cabo
            v = (x - cx) + (y - cy)  # transversal: a cabeça do martelo
            if abs(u) <= 2 and abs(v) <= 5:
                ic.px(x, y, head)
    ic.pts([(8, 1), (9, 1), (7, 2), (14, 7), (14, 8), (13, 9)], light)
    ic.pts([(7, 9), (8, 8)], band)
    return ic


def scythe(blade='W', edge='i', shaft='t'):
    ic = Icon()
    ic.line(3, 15, 9, 3, shaft)
    ic.pts([(9, 2), (10, 2), (11, 2), (12, 3), (13, 4), (14, 6), (14, 7), (13, 8)], blade)
    ic.pts([(10, 3), (11, 3), (12, 4), (13, 5), (13, 6)], edge)
    return ic


def greatsword(blade='W', edge='i', guard='G', grip='T'):
    ic = Icon()
    ic.line(4, 11, 14, 1, blade)
    ic.line(4, 10, 13, 1, blade)
    ic.line(5, 11, 14, 2, edge)
    ic.line(2, 8, 7, 13, guard)
    ic.line(3, 12, 1, 14, grip)
    return ic


# ---------- as 20 armas ----------

def build_icons():
    icons = {}
    # Criptas: ferro gasto, osso e couro
    s = sword(blade='L', edge='A', guard='a', grip='T', pommel='a', guard_len=3)
    s.pts([(2, 8), (3, 7), (7, 13), (8, 14)], 'L')  # guarda em forma de escudo, larga
    icons['sentinel_sword'] = s.outline().grid()
    d = Icon()
    d.line(4, 11, 10, 5, 'n').line(5, 11, 10, 6, 'M').line(3, 9, 6, 12, 'p').line(3, 12, 1, 14, 'x')
    d.line(11, 11, 5, 5, 'n').line(11, 10, 6, 5, 'M').line(12, 9, 9, 12, 'p').line(12, 12, 14, 14, 'x')
    icons['silent_daggers'] = d.outline().grid()
    a = axe(head='b', edge='c', haft='T', spike='b')
    a.pts([(10, 4), (11, 4)], 'x')  # órbitas do crânio na lâmina
    icons['sepulchral_axe'] = a.outline().grid()
    icons['oath_rapier'] = rapier(blade='L', guard='G', grip='R', bell='G').outline().grid()
    icons['crypt_flail'] = flail(ball='c', spikes='b', chain='a', grip='T', cap='a').outline().grid()
    sp = spear(head='L', edge='A', shaft='t', band='R')
    sp.pts([(7, 8), (6, 8), (6, 9)], 'R')  # flâmula do vigia
    icons['watch_spear'] = sp.outline().grid()

    # Cavernas: cristal violeta, corrupção e obsidiana
    c = sword(blade='P', edge='p', guard='G', grip='x', pommel='P', wide=True)
    c.pts([(9, 4), (11, 2)], 'F')
    icons['shared_crystal_blade'] = c.outline().grid()
    g = gauntlets(metal='M', light='p', knuckle='P', cuff='m')
    g.line(5, 3, 6, 0, 'P').line(7, 3, 8, 0, 'P').line(9, 3, 10, 0, 'P')  # garras de cristal sobre os dedos
    icons['corruption_claws'] = g.outline().grid()
    sc = scythe(blade='P', edge='p', shaft='x')
    sc.pts([(8, 4), (7, 6)], 'P')
    icons['abyss_crystal_scythe'] = sc.outline().grid()
    icons['obsidian_hammer'] = hammer(head='x', light='p', haft='M', band='P').outline().grid()
    icons['desecrated_halberd'] = halberd(blade='M', edge='p', pole='x', tip='P').outline().grid()
    icons['void_crossbow'] = crossbow(stock='x', bow='p', string='P', bolt='P', metal='M').outline().grid()
    gs = greatsword(blade='q', edge='Q', guard='G', grip='T')
    gs.pts([(8, 5), (11, 3), (6, 8)], 'Y')  # esporos dourados na lâmina
    icons['spore_greatsword'] = gs.outline().grid()

    # Fundição: bronze, cobre, escória e brasas
    cs = sword(blade='o', edge='O', guard='y', grip='u', pommel='z')
    cs.pts([(7, 8), (9, 6), (11, 4)], 'z')  # fio de cobre e faíscas azuis
    icons['conductive_sword'] = cs.outline().grid()
    pg = gauntlets(metal='y', light='Y', knuckle='u', cuff='o')
    pg.line(6, 6, 6, 9, 'u').line(9, 6, 9, 9, 'u').pts([(6, 5), (9, 5)], 'j')  # pistões e brasas nos nós
    icons['pressure_gauntlets'] = pg.outline().grid()
    fl = flail(ball='u', spikes='j', chain='y', grip='o', cap='y')
    fl.pts([(11, 5), (12, 4)], 'O')
    icons['slag_flail'] = fl.outline().grid()
    icons['mercury_rapier'] = rapier(blade='Z', guard='i', grip='u', bell='L').outline().grid()
    hb = halberd(blade='y', edge='Y', pole='u', tip='z')
    hb.pts([(9, 4)], 'z')
    icons['overload_halberd'] = hb.outline().grid()
    icons['bronze_crossbow'] = crossbow(stock='o', bow='y', string='b', bolt='L', metal='u').outline().grid()
    vh = hammer(head='u', light='j', haft='y', band='O')
    vh.pts([(10, 4), (11, 5), (12, 6)], 'j')  # brasas do pistão
    icons['varkos_hammer'] = vh.outline().grid()
    return icons


def build(writer):
    for key, grid in build_icons().items():
        writer.save_grid(key, 'items/weapons', grid, BASE)
