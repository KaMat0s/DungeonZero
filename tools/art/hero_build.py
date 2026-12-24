"""Monta o herói "Modelo D" do jogo (1.4.1): quadros da referência + clipes por estado e por categoria de arma.

Saídas (src/main/resources/assets/hero):
  hero_frames.png          — atlas de quadros do corpo (células 96x64, pés em (48,60)), na ordem de hero_frames.txt;
  hero_frames.properties   — nome de cada célula;
  hero_clips.properties    — clipes: para cada quadro, corpo (M: = espelhado), deslocamento, mão, ângulo da arma,
                             camada e mão secundária;
  weapons/<id>.png         — arma na mão em 32 ângulos (tools/art/held_weapons.py).

O corpo é sempre um quadro desenhado da referência aprovada (andar nas 4 direções, corte, esquiva, bloqueio,
dano/morte, poção, ressonância, estocada). A arma equipada é desenhada pelo jogo na mão de cada quadro, com o
ângulo da coreografia da categoria — o mesmo herói nas 14 categorias.
"""
import math
import os

import numpy as np
from PIL import Image

import hero_ref as R
from hero_choreo import pose_windup, pose_strike, CATEGORIES, GROUP, TWO_HANDED

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'hero')
CW, CH = R.CELL_W, R.CELL
AX, AY = CW // 2, R.FEET_Y

# mão principal (direita do herói) nos quadros sem espada — medida nos quadros pixelizados
_HANDS48 = {   # medidas na grade antiga (células 96x64, pés em (48,60)); convertidas abaixo para a escala 64 px
    'walk_down_0': (38.5, 42.5), 'walk_down_1': (40.0, 43.0), 'walk_down_2': (39.5, 42.5), 'walk_down_3': (38.5, 44.0),
    'walk_up_0': (61.5, 44.5), 'walk_up_1': (63.0, 41.5), 'walk_up_2': (57.0, 40.5), 'walk_up_3': (56.0, 42.5),
    'walk_right_0': (44.5, 47.0), 'walk_right_1': (52.5, 46.5), 'walk_right_2': (62.0, 47.5), 'walk_right_3': (55.0, 46.5),
    'walk_left_0': (46.0, 46.5), 'walk_left_1': (50.0, 46.5), 'walk_left_2': (38.5, 46.5), 'walk_left_3': (46.5, 48.5),
    'cut_0': (60.5, 38.5), 'hurt_1': (51.0, 46.5), 'cut_2': (65.5, 39.2),
}
HANDS = {k: ((x - 48) * R.K + R.CELL_W / 2, (y - 60) * R.K + R.FEET_Y - 1) for k, (x, y) in _HANDS48.items()}
# parado: figuras em pé do turnaround (medidas já na escala de 64 px)
HANDS.update({'idle_down': (51.0, 46.0), 'idle_right': (69.5, 51.5), 'idle_up': (78.5, 36.5), 'idle_left': (60.0, 53.0)})
ANGLE_OVERRIDE = {'cut_0': 290.0, 'hurt_1': 60.0, 'cut_2': 0.5}
VIEWS = ('down', 'up', 'right', 'left')
FACING = {'down': 90.0, 'up': 270.0, 'right': 0.0, 'left': 180.0}
GROUPS = ('one', 'dual', 'heavy', 'fist', 'bow')


def breath(img):
    """Respiração: tudo acima da cintura desce 1 px (os pés ficam)."""
    a = np.array(img)
    out = a.copy()
    waist = AY - 15
    out[1:waist + 1] = a[0:waist]
    out[0] = 0
    return Image.fromarray(out)


def crouch(img, rows=2):
    """Agachado para a esquiva de frente/costas: some com `rows` linhas na altura dos joelhos."""
    a = np.array(img)
    knee = AY - 7
    out = np.zeros_like(a)
    out[rows:knee] = a[0:knee - rows]
    out[knee:] = a[knee:]
    return Image.fromarray(out)


def run_frame(img, view, k):
    """Corrida (1.4.2), derivada do andar da própria referência: tronco inclinado para a frente (até 3 px na cabeça,
    os pés ficam), corpo 1 px mais baixo no apoio e 1 px mais alto na passagem. Devolve (imagem, (dx, dy) da mão
    em função da altura) — a mão acompanha a inclinação."""
    a = np.array(img)
    out = np.zeros_like(a)
    lean = {'right': 3, 'left': -3}.get(view, 0)
    knee = AY - 8
    for y in range(a.shape[0]):
        f = max(0.0, (knee - y) / float(knee - 10)) if y < knee else 0.0
        sh = int(round(lean * min(1.0, f)))
        row = a[y]
        if sh > 0:
            out[y, sh:] = row[:-sh]
        elif sh < 0:
            out[y, :sh] = row[-sh:]
        else:
            out[y] = row
    bob = 1 if k in (0, 2) else -1     # apoio desce, passagem sobe
    final = np.zeros_like(out)
    if bob > 0:
        final[1:knee + 1] = out[0:knee]
        final[knee + 1:] = out[knee + 1:]
    else:
        final[0:AY - 1] = out[1:AY]
        final[AY - 1:] = out[AY - 1:]
    return Image.fromarray(final), lean, bob


def run_hand(hand, lean, bob):
    if hand is None:
        return None
    knee = AY - 8
    f = max(0.0, (knee - hand[1]) / float(knee - 10)) if hand[1] < knee else 0.0
    return (hand[0] + lean * min(1.0, f), hand[1] + bob)


def mirror_pt(p):
    return (CW - p[0], p[1]) if p else None


def mirror_ang(a):
    return None if a is None else (180.0 - a) % 360


class Entry:
    def __init__(self, body, hand=None, ang=None, layer='front', dx=0, dy=0, off=None, off_ang=None):
        self.body, self.hand, self.ang, self.layer = body, hand, ang, layer
        self.dx, self.dy, self.off, self.off_ang = dx, dy, off, off_ang

    def mirrored(self):
        b = self.body[2:] if self.body.startswith('M:') else 'M:' + self.body
        return Entry(b, mirror_pt(self.hand), mirror_ang(self.ang), self.layer, -self.dx, self.dy,
                     mirror_pt(self.off), mirror_ang(self.off_ang))

    def line(self):
        def f(v):
            return '' if v is None else f'{v:.1f}'
        hx, hy = self.hand if self.hand else (None, None)
        ox, oy = self.off if self.off else (None, None)
        return '|'.join([self.body, str(self.dx), str(self.dy), f(hx), f(hy), f(self.ang), self.layer, f(ox), f(oy),
                         f(self.off_ang)])


def build_frames():
    names = list(R.FRAMES)
    pal = R.palette(names)
    raw, _ = R.extract(names, pal)
    frames = {}
    meta = {}
    for n, (img, hand, ang) in raw.items():
        frames[n] = img
        if n in HANDS:
            hand = HANDS[n]
        if n in ANGLE_OVERRIDE:
            ang = ANGLE_OVERRIDE[n]
        meta[n] = (hand, ang)
    # derivados: respiração do parado e agachado da esquiva de frente/costas
    for v in VIEWS:
        base = f'idle_{v}'          # figura em pé do turnaround aprovado
        frames[f'idle_{v}_0'] = frames[base]
        frames[f'idle_{v}_1'] = breath(frames[base])
        meta[f'idle_{v}_0'] = meta[base]
        h = meta[base][0]
        meta[f'idle_{v}_1'] = ((h[0], h[1] + 1) if h else None, None)
    for v in VIEWS:
        for k in range(4):
            img, lean, bob = run_frame(frames[f'walk_{v}_{k}'], v, k)
            frames[f'run_{v}_{k}'] = img
            meta[f'run_{v}_{k}'] = (run_hand(meta[f'walk_{v}_{k}'][0], lean, bob), meta[f'walk_{v}_{k}'][1])
    for v in ('down', 'up'):
        for k in (1, 3):
            frames[f'crouch_{v}_{k}'] = crouch(frames[f'walk_{v}_{k}'])
            h = meta[f'walk_{v}_{k}'][0]
            meta[f'crouch_{v}_{k}'] = ((h[0], h[1] + 2) if h else None, None)
    return frames, meta, pal


# ------------------------------------------------------------------ ângulos por categoria
def rest_angle(view, group):
    base = {'down': 112.0, 'up': 68.0, 'right': 72.0, 'left': 108.0}[view]
    if group == 'heavy':
        base += {'down': 12, 'up': -12, 'right': -10, 'left': 10}[view]
    if group == 'bow':
        base = {'down': 80.0, 'up': 100.0, 'right': 25.0, 'left': 155.0}[view]
    if group == 'fist':
        base = FACING[view]
    return base


def rest_layer(view):
    return 'back' if view == 'up' else 'front'


def side_layer(view, ang):
    """Na vista de lado, a arma que aponta para trás passa por trás do corpo; de costas, sempre atrás."""
    if view == 'up':
        return 'back'
    if view in ('right', 'left'):
        back = math.cos(math.radians(ang)) < -0.35 if view == 'right' else math.cos(math.radians(ang)) > 0.35
        return 'back' if back else 'front'
    return 'back' if math.sin(math.radians(ang)) < -0.8 else 'front'


def off_from(view, hand):
    """Mão secundária aproximada (lâminas duplas/manoplas): do outro lado do tronco ou atrás do corpo."""
    if hand is None:
        return None
    if view in ('down', 'up'):
        return (CW - hand[0], hand[1] - 0.5)
    return (hand[0] - 5, hand[1] - 2)


def entry_for(view, body, meta, ang, c=None, dx=0, dy=0):
    hand, _ = meta[body[2:] if body.startswith('M:') else body]
    if body.startswith('M:'):
        hand = mirror_pt(hand)
    if hand is None:
        ang = None
    layer = side_layer(view, ang) if ang is not None else 'none'
    off = off_ang = None
    if c in ('DUAL_BLADES', 'GAUNTLETS') and ang is not None:
        off = off_from(view, hand)
        f = FACING[view]
        off_ang = (2 * f - ang) % 360 if c == 'DUAL_BLADES' else f
    return Entry(body, hand, None if ang is None else ang % 360, layer, dx, dy, off, off_ang)


# ------------------------------------------------------------------ clipes
SIDE_BODIES = {
    'windup': ['block_0', 'cut_0'], 'heavy': ['cut_0', 'cut_0'],
    'strike': ['cut_1', 'cut_2', 'cut_2'], 'thrust': ['cut_1', 'pose_thrust', 'cut_2'],
    'recovery': ['cut_3', 'block_3'],
}
FRONT_BODIES = {
    'windup': [0, 0], 'heavy': [0, 0], 'strike': [2, 2, 3], 'thrust': [2, 2, 3], 'recovery': [1, 1],
}
THRUST = ('SPEAR', 'RAPIER', 'DAGGER', 'GAUNTLETS', 'CROSSBOW')


def attack_clip(c, view, part, meta):
    """Quadros de uma parte do ataque da categoria c na vista.

    1.4.2: a vista esquerda não espelha mais a direita (o espelho invertia a armadura assimétrica e a capa): usa o
    corpo de quem anda para a esquerda, da própria referência, com a arma na coreografia da categoria (os ângulos
    são os da direita refletidos, para a coreografia ser a mesma)."""
    if view == 'left':
        ref = attack_clip(c, 'right', part, meta)
        out = []
        for i, e in enumerate(ref):
            kind = 'thrust' if part.startswith('strike') and c in THRUST else part.replace('A', '').replace('B', '')
            kind = 'strike' if kind.startswith('strike') else kind
            k = FRONT_BODIES[kind][min(i, len(FRONT_BODIES[kind]) - 1)]
            out.append(entry_for('left', f'walk_left_{k}', meta, None if e.ang is None else mirror_ang(e.ang), c,
                                 -e.dx, e.dy))
        return out
    f = FACING[view]
    if part == 'windup':
        samples = [pose_windup(c, f, 0.5), pose_windup(c, f, 1.0)]
    elif part == 'heavy':
        a, d, bx, by = pose_windup(c, f, 1.0)
        samples = [(a, d, bx, by), (a + (a - f) * 0.25, d + 1, bx * 1.3, by * 1.3)]
    elif part in ('strikeA', 'strikeB'):
        step, left = (0, False) if part == 'strikeA' else (1, True)
        samples = [pose_strike(c, f, p, step, left) for p in (0.12, 0.38, 0.7)]
    else:
        a1 = pose_strike(c, f, 0.95, 0, False)
        rest = rest_angle(view, GROUP[c])
        samples = [a1, (a1[0] + (rest - a1[0]) * 0.5, a1[1], 0, 0)]
    if c == 'RAPIER':   # floreio do esgrimista: ponta erguida no preparo, estocada levemente de cima
        samples = [(a + (-28 if part in ('windup', 'heavy') else -6 if part.startswith('strike') else 0), d, bx, by)
                   for a, d, bx, by in samples]
    kind = 'thrust' if part.startswith('strike') and c in THRUST else part.replace('A', '').replace('B', '')
    kind = 'strike' if kind.startswith('strike') else kind
    out = []
    for i, (ang, dist, bdx, bdy) in enumerate(samples):
        if view == 'right':
            body = SIDE_BODIES[kind][i]
            e = entry_for(view, body, meta, ang, c)
        else:
            k = FRONT_BODIES[kind][i]
            body = f'walk_{view}_{k}'
            e = entry_for(view, body, meta, ang, c, int(round(bdx)), int(round(bdy)))
        out.append(e)
    return out


SPECIAL = {   # (ângulo relativo à frente, deslocamento para a frente, para cima) por quadro: preparo, golpe, golpe, fim
    'SWORD': [(60, 0, 0), (-40, 1, -1), (-100, 2, -2), (-60, 1, 0)],            # corte de abertura: sobe
    'GREATSWORD': [(-150, 0, 0), (-60, 1, 0), (40, 2, 0), (130, 1, 0)],          # arco devastador
    'DAGGER': [(10, -1, 0), (0, 6, 0), (0, 9, 0), (20, 6, 0)],                   # investida
    'DUAL_BLADES': [(-40, 1, 0), (40, 2, 0), (-30, 3, 0), (50, 2, 0)],           # sequência
    'SABER': [(-70, 0, 0), (0, -2, 0), (60, -4, 0), (40, -4, 0)],                # corte em retirada
    'AXE': [(-140, 0, -2), (-100, 1, -3), (20, 2, 0), (60, 2, 1)],               # execução: salta e desce
    'HAMMER': [(-170, 0, -1), (-120, 0, -2), (30, 1, 1), (60, 1, 1)],            # impacto sísmico
    'SPEAR': [(0, -2, 0), (0, 4, 0), (0, 7, 0), (5, 4, 0)],                      # estocada penetrante
    'SCYTHE': [(120, 0, 0), (30, 0, 0), (-60, 0, 0), (-150, 0, 0)],              # corte circular
    'RAPIER': [(-60, -1, 0), (-20, -1, 0), (0, 5, 0), (0, 3, 0)],                # aparar e estocar
    'HALBERD': [(150, 0, 0), (40, 2, 0), (0, 5, 0), (10, 3, 0)],                 # varre e estoca
    'FLAIL': [(-90, 0, 0), (0, 0, 0), (90, 0, 0), (180, 0, 0)],                  # giro crescente
    'GAUNTLETS': [(10, 2, 0), (-10, 3, 0), (10, 4, 0), (0, 3, 0)],               # sequência de impactos
    'CROSSBOW': [(0, -1, 1), (0, -1, 1), (-12, -3, 0), (0, -1, 0)],              # disparo carregado: recuo
}


def special_clip(c, view, meta):
    f = FACING[view]
    fx, fy = math.cos(math.radians(f)), math.sin(math.radians(f))
    bodies = ['cut_0', 'cut_1', 'cut_2', 'cut_3'] if view == 'right' else \
        [f'walk_{view}_0', f'walk_{view}_2', f'walk_{view}_2', f'walk_{view}_3']
    if c in THRUST and view == 'right':
        bodies = ['block_0', 'cut_1', 'pose_thrust', 'cut_3']
    out = []
    for body, (rel, fwd, up) in zip(bodies, SPECIAL[c]):
        ang = f + rel if view != 'left' else 180.0 - rel   # esquerda: a coreografia da direita refletida
        if view == 'right':
            e = entry_for(view, body, meta, ang, c, fwd, -up)
        else:
            e = entry_for(view, body, meta, ang, c, int(round(fx * fwd)), int(round(fy * fwd - up)))
        out.append(e)
    return out


def loco_clip(group, view, kind, meta):
    rest = rest_angle(view, group)
    c = {'dual': 'DUAL_BLADES', 'fist': 'GAUNTLETS'}.get(group)
    if kind == 'idle':
        bodies = [f'idle_{view}_0', f'idle_{view}_1']
        swing = [0, 2]
    else:
        bodies = [f'{"run" if kind == "run" else "walk"}_{view}_{k}' for k in range(4)]
        swing = [-6, 0, 6, 0] if kind == 'walk' else [-10, 0, 10, 0]
    out = []
    for b, s in zip(bodies, swing):
        out.append(entry_for(view, b, meta, rest + s, c))
        if view == 'up':
            out[-1].layer = 'back'
    return out


def guard_clip(group, view, kind, meta):
    """Bloqueio (2), bloqueio perfeito (2), contra-ataque (3). Esquerda (1.4.2): corpo da vista esquerda."""
    f = FACING[view]
    c = {'dual': 'DUAL_BLADES', 'fist': 'GAUNTLETS'}.get(group)
    if view == 'right':
        if kind == 'block':
            seq = [('block_1', None), ('block_2', None)]
        elif kind == 'parry':
            seq = [('block_2', -30), ('cut_3', None)]
        else:
            seq = [('cut_1', 0), ('cut_2', 20), ('cut_3', None)]
        out = []
        for body, ang in seq:
            a = meta[body][1] if ang is None else f + ang
            if group == 'bow':
                a = 330.0 if kind != 'counter' else 0.0
            if group == 'fist':
                a = f
            out.append(entry_for(view, body, meta, a, c))
        return out
    base = f'walk_{view}_1'
    guard = (f - 90) % 360 if view == 'down' else (f + 90) % 360    # atravessada na frente do corpo
    if group == 'fist':
        guard = f
    if kind == 'block':
        return [entry_for(view, base, meta, guard, c), entry_for(view, base, meta, guard + 6, c)]
    if kind == 'parry':
        return [entry_for(view, base, meta, guard - 35, c), entry_for(view, base, meta, guard - 10, c)]
    fx, fy = math.cos(math.radians(f)), math.sin(math.radians(f))
    return [entry_for(view, f'walk_{view}_2', meta, f, c, int(fx * 3), int(fy * 3)),
            entry_for(view, f'walk_{view}_2', meta, f + 20, c, int(fx * 4), int(fy * 4)),
            entry_for(view, f'walk_{view}_3', meta, f + 40, c, int(fx * 2), int(fy * 2))]


def misc_clips(meta):
    clips = {}
    for v in VIEWS:
        if v in ('right', 'left'):
            m = (lambda e: e) if v == 'right' else (lambda e: e.mirrored())
            clips[f'dodge.{v}'] = [m(Entry(f'dodge_{k}')) for k in range(4)]
            clips[f'death.{v}'] = [m(Entry('hurt_0')), m(Entry('death_0')),
                                   m(Entry('death_1', meta['death_1'][0], meta['death_1'][1], 'back'))]
            clips[f'potion.{v}'] = [m(Entry('pose_potion')), m(Entry('pose_potion'))]
            clips[f'cast.{v}'] = [m(Entry('pose_cast')), m(Entry('pose_cast'))]
        else:
            clips[f'dodge.{v}'] = [Entry(f'crouch_{v}_1'), Entry(f'crouch_{v}_3'), Entry(f'crouch_{v}_1'),
                                   Entry(f'walk_{v}_3')]
            clips[f'death.{v}'] = [Entry('hurt_0'), Entry('death_0'),
                                   Entry('death_1', meta['death_1'][0], meta['death_1'][1], 'back')]
            clips[f'potion.{v}'] = [Entry('pose_potion'), Entry('pose_potion')]
            clips[f'cast.{v}'] = [Entry('pose_cast'), Entry('pose_cast')]
    return clips


def hurt_clip(group, view, meta):
    c = {'dual': 'DUAL_BLADES', 'fist': 'GAUNTLETS'}.get(group)
    if view == 'right':
        e = entry_for('right', 'hurt_1', meta, 60.0 if group != 'fist' else 0.0, c)
        e2 = entry_for('right', 'hurt_1', meta, 70.0 if group != 'fist' else 0.0, c, -1, 0)
        return [e, e2]
    f = FACING[view]
    fx, fy = math.cos(math.radians(f)), math.sin(math.radians(f))
    rest = rest_angle(view, group)
    return [entry_for(view, f'walk_{view}_1', meta, rest + 15, c, int(-fx * 2), int(-fy * 2)),
            entry_for(view, f'walk_{view}_1', meta, rest + 8, c, int(-fx), int(-fy))]


def reload_clip(view, meta):
    if view == 'right':
        return [entry_for(view, 'block_0', meta, 50.0), entry_for(view, 'block_3', meta, 40.0)]
    return [entry_for(view, f'walk_{view}_1', meta, rest_angle(view, 'bow') + 25),
            entry_for(view, f'walk_{view}_1', meta, rest_angle(view, 'bow') + 15)]


def all_clips(meta):
    clips = {}
    for g in GROUPS:
        for v in VIEWS:
            for kind in ('idle', 'walk', 'run'):
                clips[f'{kind}.{g}.{v}'] = loco_clip(g, v, kind, meta)
            for kind in ('block', 'parry', 'counter'):
                clips[f'{kind}.{g}.{v}'] = guard_clip(g, v, kind, meta)
            clips[f'hurt.{g}.{v}'] = hurt_clip(g, v, meta)
    for c in CATEGORIES:
        for v in VIEWS:
            for part in ('windup', 'heavy', 'strikeA', 'strikeB', 'recovery'):
                clips[f'atk.{c}.{v}.{part}'] = attack_clip(c, v, part, meta)
            clips[f'spc.{c}.{v}'] = special_clip(c, v, meta)
    for v in VIEWS:
        clips[f'reload.{v}'] = reload_clip(v, meta)
    clips.update(misc_clips(meta))
    return clips


def write(frames, clips, out=OUT):
    os.makedirs(out, exist_ok=True)
    used = set()
    for seq in clips.values():
        for e in seq:
            used.add(e.body[2:] if e.body.startswith('M:') else e.body)
    keys = [k for k in frames if k in used]
    cols = 10
    rows = (len(keys) + cols - 1) // cols
    atlas = Image.new('RGBA', (cols * CW, rows * CH), (0, 0, 0, 0))
    for i, k in enumerate(keys):
        atlas.alpha_composite(frames[k], ((i % cols) * CW, (i // cols) * CH))
    atlas.save(os.path.join(out, 'hero_frames.png'))
    with open(os.path.join(out, 'hero_frames.properties'), 'w', encoding='utf-8') as fh:
        fh.write('# Gerado por tools/art/hero_build.py: quadros do herói "Modelo D" (referência aprovada)\n')
        fh.write(f'cell={CW}x{CH}\nanchor={AX},{AY}\ncolumns={cols}\n')
        fh.write('frames=' + ','.join(keys) + '\n')
    with open(os.path.join(out, 'hero_clips.properties'), 'w', encoding='utf-8') as fh:
        fh.write('# Gerado por tools/art/hero_build.py. Quadro: corpo|dx|dy|maoX|maoY|angulo|camada|mao2X|mao2Y|angulo2\n')
        fh.write('# corpo com "M:" = quadro espelhado. Ângulo em graus na tela (0 = direita, 90 = baixo).\n')
        for name in sorted(clips):
            fh.write(name + '=' + ';'.join(e.line() for e in clips[name]) + '\n')
    return keys


if __name__ == '__main__':
    frames, meta, pal = build_frames()
    clips = all_clips(meta)
    keys = write(frames, clips)
    print(len(keys), 'quadros,', len(clips), 'clipes')
