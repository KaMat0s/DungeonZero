"""Animações dos 10 inimigos das Cavernas a partir dos recortes oficiais (enemies/caverns/cav_<nome>_0.png).

Não redesenha os inimigos: cada sprite oficial é dividido em partes (pernas, braços, arma, escudo, cabeça, capa,
cristais) por polígonos marcados sobre a arte, e as partes se movem quadro a quadro (deslocamento e giro em volta
de um pivô). O giro preserva a pixel art: a parte é ampliada 4x com Scale2x (que só repete cores da própria arte),
girada e reamostrada no centro de cada pixel de saída (vizinho mais próximo), como o RotSprite. Pernas e braços
deixam por baixo uma cópia escurecida da própria arte (o membro de trás aparece quando o da frente se move).

Saída por inimigo: enemies/caverns/anim/<nome>.png (folha: uma linha por clipe, uma coluna por quadro) e
<nome>.properties (tamanho da célula, âncora dos pés, e por clipe: quadros, duração, repetição e eventos).
A arte olha para a direita; o jogo espelha para a esquerda.
"""
import math
import os

import numpy as np
from PIL import Image

import anim_fx

SRC = '../../src/main/resources/assets/enemies/caverns'
OUT = '../../src/main/resources/assets/enemies/caverns/anim'
PAD = 10          # margem em volta do sprite para os movimentos
UP = 4            # ampliação para o giro (Scale2x duas vezes)
GLOW = (214, 150, 255)  # brilho dos cristais: violeta da paleta, não branco

# ----------------------------------------------------------------------------------------------------------------
# Rigs: partes de cada inimigo (polígono em pixels do recorte, pivô, camada, se deixa sombra por baixo)
# ----------------------------------------------------------------------------------------------------------------

def R(x0, y0, x1, y1):
    return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]


RIGS = {
    'slime': {'parts': {}},
    'bug': {'parts': {
        'legs_back': dict(poly=R(0, 14, 11, 26), pivot=(8, 16), z=-1, under=True),
        'legs_front': dict(poly=R(22, 14, 33, 26), pivot=(24, 16), z=1, under=True),
        'crystals': dict(poly=[(6, 0), (28, 0), (28, 13), (6, 13)], pivot=(17, 12), z=2, glow=True),
    }},
    'skeleton': {'parts': {
        'leg_back': dict(poly=R(13, 32, 22, 40), pivot=(18, 32), z=-1, under=True),
        'leg_front': dict(poly=R(22, 31, 31, 40), pivot=(26, 31), z=1, under=True),
        'weapon': dict(poly=[(20, 21), (32, 20), (44, 31), (44, 39), (36, 39), (22, 31)], pivot=(23, 23), z=3),
        'head': dict(poly=[(16, 0), (36, 0), (36, 18), (16, 18)], pivot=(25, 18), z=2),
        'cape': dict(poly=R(0, 22, 14, 38), pivot=(12, 22), z=-2),
    }},
    'goblin': {'parts': {
        'leg_back': dict(poly=R(6, 29, 18, 38), pivot=(13, 29), z=-1, under=True),
        'leg_front': dict(poly=R(18, 29, 31, 38), pivot=(23, 29), z=1, under=True),
        'bow': dict(poly=R(33, 0, 45, 37), pivot=(37, 19), z=3),
        'head': dict(poly=[(5, 2), (33, 2), (33, 15), (5, 15)], pivot=(19, 15), z=2),
    }},
    'golem': {'parts': {
        'arm_back': dict(poly=[(0, 13), (17, 13), (18, 44), (0, 44)], pivot=(12, 15), z=-1, under=True),
        'arm_front': dict(poly=[(46, 13), (62, 13), (62, 44), (45, 44)], pivot=(50, 15), z=2, under=True),
        'leg_back': dict(poly=R(17, 34, 31, 44), pivot=(24, 34), z=-1, under=True),
        'leg_front': dict(poly=R(31, 34, 46, 44), pivot=(38, 34), z=1, under=True),
        'core': dict(poly=[(29, 8), (47, 8), (44, 28), (32, 28)], pivot=(38, 18), z=3, glow=True),
    }},
    'crawler': {'parts': {
        'legs_left': dict(poly=R(0, 15, 15, 34), pivot=(13, 18), z=-1, under=True),
        'legs_mid': dict(poly=R(15, 25, 37, 34), pivot=(26, 25), z=1, under=True),
        'legs_right': dict(poly=R(37, 15, 52, 34), pivot=(39, 18), z=-1, under=True),
        'crystals': dict(poly=[(8, 0), (40, 0), (40, 15), (8, 15)], pivot=(24, 14), z=2, glow=True),
    }},
    'knight': {'parts': {
        'leg_back': dict(poly=R(14, 47, 30, 58), pivot=(22, 47), z=-1, under=True),
        'leg_front': dict(poly=R(30, 47, 46, 58), pivot=(37, 47), z=1, under=True),
        'shield': dict(poly=[(0, 15), (16, 15), (16, 52), (0, 52)], pivot=(13, 30), z=3),
        'weapon': dict(poly=[(34, 36), (44, 36), (70, 52), (70, 58), (60, 58), (36, 46)], pivot=(37, 39), z=4),
        'cape': dict(poly=[(43, 24), (66, 24), (66, 40), (45, 40)], pivot=(44, 26), z=-2),
        'head': dict(poly=[(17, 0), (47, 0), (47, 24), (17, 24)], pivot=(31, 24), z=2),
    }},
    'caster': {'parts': {
        'staff': dict(poly=[(42, 0), (62, 0), (62, 19), (52, 19), (53, 56), (46, 56), (46, 19), (42, 19)],
                      pivot=(49, 36), z=3),
        'orb': dict(poly=R(43, 0, 62, 19), pivot=(52, 10), z=4, glow=True),
        'hand': dict(poly=R(0, 21, 12, 35), pivot=(11, 25), z=2),
        'hood': dict(poly=[(22, 5), (42, 5), (42, 21), (22, 21)], pivot=(32, 21), z=2),
        'robe': dict(poly=R(8, 40, 46, 56), pivot=(27, 40), z=-1, under=True),
    }},
    'stalker': {'parts': {
        'claw_front': dict(poly=[(36, 10), (62, 12), (62, 30), (40, 34), (34, 22)], pivot=(37, 16), z=3),
        'claw_back': dict(poly=R(0, 18, 16, 39), pivot=(14, 22), z=-1, under=True),
        'leg_back': dict(poly=R(14, 30, 30, 42), pivot=(22, 30), z=-1, under=True),
        'leg_front': dict(poly=R(30, 30, 48, 42), pivot=(38, 30), z=1, under=True),
        'head': dict(poly=[(12, 0), (34, 0), (34, 16), (12, 16)], pivot=(22, 16), z=2),
    }},
    'sentinel': {'parts': {
        'crystal_left': dict(poly=[(2, 22), (15, 22), (15, 58), (2, 58)], pivot=(12, 26), z=2, under=True),
        'crystal_right': dict(poly=[(48, 8), (64, 8), (64, 60), (48, 60)], pivot=(52, 20), z=3, under=True),
        'crown': dict(poly=[(14, 0), (36, 0), (36, 28), (14, 28)], pivot=(25, 28), z=1, glow=True),
        'core': dict(poly=R(20, 26, 34, 36), pivot=(27, 31), z=4, glow=True),
        'leg_back': dict(poly=R(16, 50, 32, 60), pivot=(24, 50), z=-1, under=True),
        'leg_front': dict(poly=R(32, 50, 48, 60), pivot=(40, 50), z=1, under=True),
    }},
}

# ----------------------------------------------------------------------------------------------------------------
# Imagem: Scale2x, giro com vizinho mais próximo, máscaras
# ----------------------------------------------------------------------------------------------------------------

def scale2x(a):
    """EPX/Scale2x em RGBA (uint8): dobra o tamanho repetindo só cores existentes, suavizando diagonais."""
    h, w, _ = a.shape
    p = np.pad(a, ((1, 1), (1, 1), (0, 0)), mode='edge')
    B, D, E, F, H = p[0:h, 1:w + 1], p[1:h + 1, 0:w], p[1:h + 1, 1:w + 1], p[1:h + 1, 2:w + 2], p[2:h + 2, 1:w + 1]
    eq = lambda x, y: np.all(x == y, axis=2)
    out = np.zeros((h * 2, w * 2, 4), np.uint8)
    c = ~eq(B, H) & ~eq(D, F)
    e0 = np.where((c & eq(D, B))[..., None], D, E)
    e1 = np.where((c & eq(B, F))[..., None], F, E)
    e2 = np.where((c & eq(D, H))[..., None], D, E)
    e3 = np.where((c & eq(H, F))[..., None], F, E)
    out[0::2, 0::2], out[0::2, 1::2], out[1::2, 0::2], out[1::2, 1::2] = e0, e1, e2, e3
    return out


def poly_mask(poly, w, h):
    from PIL import ImageDraw
    m = Image.new('L', (w, h), 0)
    ImageDraw.Draw(m).polygon(poly, fill=255, outline=255)
    return np.array(m) > 0


def affine(dx=0.0, dy=0.0, ang=0.0, px=0.0, py=0.0, sx=1.0, sy=1.0):
    """Matriz 3x3: escala e giro em volta de (px, py), depois desloca."""
    c, s = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    to = np.array([[1, 0, -px], [0, 1, -py], [0, 0, 1]], float)
    sc = np.array([[sx, 0, 0], [0, sy, 0], [0, 0, 1]], float)
    rot = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], float)
    back = np.array([[1, 0, px + dx], [0, 1, py + dy], [0, 0, 1]], float)
    return back @ rot @ sc @ to


def render_layer(src4, mat, out_w, out_h):
    """Desenha a camada (já ampliada UP vezes) com a transformação mat (em pixels do recorte), NN no centro."""
    inv = np.linalg.inv(mat)
    ys, xs = np.mgrid[0:out_h, 0:out_w]
    # centro do pixel de saída, em coordenadas do recorte (a célula tem PAD de margem)
    cx = xs + 0.5 - PAD
    cy = ys + 0.5 - PAD
    sxp = inv[0, 0] * cx + inv[0, 1] * cy + inv[0, 2]
    syp = inv[1, 0] * cx + inv[1, 1] * cy + inv[1, 2]
    ix = np.floor(sxp * UP).astype(int)
    iy = np.floor(syp * UP).astype(int)
    h4, w4 = src4.shape[:2]
    ok = (ix >= 0) & (iy >= 0) & (ix < w4) & (iy < h4)
    out = np.zeros((out_h, out_w, 4), np.uint8)
    out[ok] = src4[iy[ok], ix[ok]]
    return out


def over(dst, src):
    a = src[..., 3:4] > 0
    return np.where(a, src, dst)


def tint(a, f, to=(255, 255, 255)):
    """Clareia (f>0, em direção à cor 'to') ou escurece (f<0) mantendo a transparência."""
    rgb = a[..., :3].astype(np.float32)
    rgb = rgb + (np.array(to, np.float32) - rgb) * f if f > 0 else rgb * (1 + f)
    out = a.copy()
    out[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    return out


class Rig:
    def __init__(self, name, path=None, rigs=None, glow=GLOW):
        img = np.array(Image.open(path or f'{SRC}/cav_{name}_0.png').convert('RGBA'))
        self.name = name
        self.glow_color = glow
        self.h, self.w = img.shape[:2]
        self.cell_w, self.cell_h = self.w + PAD * 2, self.h + PAD * 2
        opaque = img[..., 3] > 0
        spec = (rigs or RIGS)[name]['parts']
        claimed = np.zeros_like(opaque)
        self.parts = {}
        order = sorted(spec.items(), key=lambda kv: -kv[1]['z'])  # parte mais à frente fica com o pixel
        for pname, p in order:
            m = poly_mask(p['poly'], self.w, self.h) & opaque & ~claimed
            claimed |= m
            layer = np.where(m[..., None], img, 0).astype(np.uint8)
            self.parts[pname] = dict(p, layer=layer)
        body = np.where((opaque & ~claimed)[..., None], img, 0).astype(np.uint8)
        # sombra dos membros: a arte escurecida fica por baixo (membro de trás)
        for pname, p in self.parts.items():
            if p.get('under'):
                body = over(tint(p['layer'], -0.55), body)
        self.body = body
        self.cache = {}

    def up(self, key, layer):
        if key not in self.cache:
            self.cache[key] = scale2x(scale2x(layer))
        return self.cache[key]

    def frame(self, pose):
        """pose: {'g': global {dx,dy,ang,sx,sy,flash,alpha}, parte: {dx,dy,ang,glow}, 'drop': fração a apagar}"""
        g = pose.get('g', {})
        ax, ay = self.w / 2.0, self.h - 0.5  # âncora: pés
        G = affine(g.get('dx', 0), g.get('dy', 0), g.get('ang', 0), ax, ay, g.get('sx', 1), g.get('sy', 1))
        layers = [(-5, 'body', self.body, np.eye(3), 0.0)]
        for pname, p in self.parts.items():
            t = pose.get(pname, {})
            P = affine(t.get('dx', 0), t.get('dy', 0), t.get('ang', 0), p['pivot'][0], p['pivot'][1])
            glow = t.get('glow', 0.0)
            layers.append((p['z'], pname, p['layer'], P, glow))
        out = np.zeros((self.cell_h, self.cell_w, 4), np.uint8)
        for z, pname, layer, P, glow in sorted(layers, key=lambda l: l[0]):
            lay = layer if glow == 0 else tint(layer, min(glow, 0.32), self.glow_color)
            key = (pname, round(glow, 3))
            out = over(out, render_layer(self.up(key, lay), G @ P, self.cell_w, self.cell_h))
        if g.get('flash'):
            out = tint(out, g['flash'])
        drop = pose.get('drop', 0.0)
        if drop > 0:  # dissolução: some de baixo para cima com um padrão fixo (sem ruído a cada execução)
            ys, xs = np.mgrid[0:self.cell_h, 0:self.cell_w]
            noise = ((xs * 73 + ys * 151) % 97) / 97.0
            gone = noise < drop
            out[gone] = 0
        return out


# ----------------------------------------------------------------------------------------------------------------
# Clipes: poses por estado (a arte olha para a direita)
# ----------------------------------------------------------------------------------------------------------------

def legs(rig):
    names = [n for n in rig.parts if n.startswith('leg') or n.startswith('legs')]
    back = [n for n in names if 'back' in n or 'left' in n]
    front = [n for n in names if n not in back]
    return back, front


def walk_pose(rig, phase, stride=1.0, run=False):
    s = math.sin(phase)
    back, front = legs(rig)
    pose = {'g': {'dy': -abs(math.sin(phase)) * (1.5 if run else 1.0) * stride, 'ang': (2.5 if run else 0)}}
    for n in back:
        pose[n] = {'dx': -s * 2 * stride, 'dy': -max(0, s) * 1.5 * stride}
    for n in front:
        pose[n] = {'dx': s * 2 * stride, 'dy': -max(0, -s) * 1.5 * stride}
    for n, p in rig.parts.items():
        if n in ('weapon', 'bow', 'staff', 'claw_front', 'arm_front'):
            pose[n] = {'ang': s * 4 * stride}
        elif n in ('shield', 'claw_back', 'arm_back', 'hand'):
            pose[n] = {'ang': -s * 4 * stride}
        elif n in ('cape', 'robe'):
            pose[n] = {'ang': -2 - s * 3, 'dx': -1 if run else 0}
        elif n in ('head', 'hood'):
            pose[n] = {'dy': 0.5 * abs(s)}
        elif p.get('glow'):
            pose[n] = {'glow': 0.05}
    return pose


def clips_for(name, rig, directions=None):
    """Lista de (estado, [poses], segundos por quadro, repete, eventos {quadro: evento}).

    name escolhe o estilo de movimento (as espécies da Fundição reutilizam os estilos das Cavernas);
    directions força as direções do ataque (padrão: três direções só para os humanoides).
    """
    C = []
    # ---- repouso: respiração, cristais pulsando
    idle = []
    for i in range(6):
        b = math.sin(i / 6 * 2 * math.pi)
        p = {'g': {'sy': 1 + 0.015 * b, 'sx': 1 - 0.01 * b}}
        for n, part in rig.parts.items():
            if part.get('glow'):
                p[n] = {'glow': 0.12 + 0.12 * b}
            elif n in ('head', 'hood'):
                p[n] = {'dy': 0.6 * b}
            elif n in ('weapon', 'bow', 'staff', 'claw_front'):
                p[n] = {'ang': 1.5 * b}
            elif n in ('cape', 'robe'):
                p[n] = {'ang': 1.5 * b}
        idle.append(p)
    if name == 'slime':
        idle = [{'g': {'sy': 1 - 0.05 * (0.5 + 0.5 * math.sin(i / 6 * 6.283)),
                       'sx': 1 + 0.04 * (0.5 + 0.5 * math.sin(i / 6 * 6.283))}} for i in range(6)]
    C.append(('idle', idle, 0.16, True, {}))

    # ---- caminhada e corrida
    if name == 'slime':  # pulinhos: comprime, estica no ar, aterrissa
        hop = [(0.9, 1.1, 0), (0.8, 1.18, 0), (1.12, 0.88, -2), (1.08, 0.92, -4), (1.0, 1.0, -3), (0.86, 1.12, 0)]
        walk = [{'g': {'sy': a, 'sx': b, 'dy': c}} for a, b, c in hop]
        C.append(('walk', walk, 0.09, True, {0: 'FOOTSTEP'}))
        C.append(('run', walk, 0.065, True, {0: 'FOOTSTEP'}))
    else:
        n = 8
        walk = [walk_pose(rig, i / n * 2 * math.pi) for i in range(n)]
        run = [walk_pose(rig, i / 6 * 2 * math.pi, stride=1.5, run=True) for i in range(6)]
        if name in ('bug', 'crawler'):  # patas rápidas e corpo perto do chão, tremido
            for i, p in enumerate(walk):
                p['g']['dx'] = (0.6 if i % 2 else -0.6)
        C.append(('walk', walk, 0.09 if name not in ('golem', 'knight', 'sentinel') else 0.13, True,
                  {0: 'FOOTSTEP', n // 2: 'FOOTSTEP'}))
        C.append(('run', run, 0.07, True, {0: 'FOOTSTEP', 3: 'FOOTSTEP'}))

    # ---- ataque em 3 direções: preparação, impacto (quadro 0 do ataque) e recuperação
    weapon = next((w for w in ('weapon', 'bow', 'staff', 'claw_front', 'arm_front') if w in rig.parts), None)
    if directions is None:
        directions = ('side', 'up', 'down') if name in ('skeleton', 'knight', 'stalker', 'goblin', 'caster') \
            else ('side',)
    for d in directions:
        lift = {'side': 0, 'up': -1, 'down': 1}[d]
        wind, att = [], []
        for i in range(5):  # preparação: segue o tempo real de preparação do inimigo (progresso 0..1)
            t = (i + 1) / 5
            p = {'g': {'dx': -1.5 * t, 'dy': 0.5 * t, 'ang': -3 * t}}
            if name == 'slime':
                p = {'g': {'sy': 1 - 0.25 * t, 'sx': 1 + 0.2 * t, 'flash': 0.0}}
            if weapon:
                back_ang = {'weapon': -105, 'bow': -12, 'staff': -18, 'claw_front': -55, 'arm_front': -40}[weapon]
                p[weapon] = {'ang': back_ang * t + lift * 15 * t, 'dx': -1 * t,
                             'dy': (-2 * t if weapon != 'bow' else 0)}
                if weapon == 'bow':
                    p[weapon]['dx'] = -2 * t  # puxa a corda
            if 'arm_back' in rig.parts:
                p['arm_back'] = {'ang': 35 * t, 'dy': -2 * t}
            if 'shield' in rig.parts:
                p['shield'] = {'dx': 1 * t}
            for n2, part in rig.parts.items():
                if part.get('glow'):
                    p[n2] = {'glow': 0.15 + 0.35 * t}
            if 'hand' in rig.parts:
                p['hand'] = {'dy': -3 * t, 'ang': 10 * t}
            wind.append(p)
        for i in range(6):  # ataque: 0 = impacto (dano ou disparo neste quadro), depois acompanhamento
            k = [1.0, 0.85, 0.6, 0.35, 0.15, 0.0][i]
            p = {'g': {'dx': 2.5 * k, 'dy': lift * 2 * k, 'ang': 2 * k}}
            if name == 'slime':
                p = {'g': {'sx': 1 - 0.15 * k, 'sy': 1 + 0.2 * k, 'dx': 3 * k, 'dy': -2 * k}}
            if weapon:
                fwd = {'weapon': 30, 'bow': 6, 'staff': 22, 'claw_front': 40, 'arm_front': 45}[weapon]
                p[weapon] = {'ang': fwd * k - lift * 20 * k, 'dx': 2 * k, 'dy': (1 * k if weapon != 'bow' else 0)}
            if 'arm_back' in rig.parts:
                p['arm_back'] = {'ang': -30 * k, 'dy': 2 * k}
            for n2, part in rig.parts.items():
                if part.get('glow'):
                    p[n2] = {'glow': 0.5 * k}
            if name in ('bug', 'crawler'):
                p['g']['dx'] = 4 * k
            att.append(p)
        suffix = '' if d == 'side' else '_' + d
        C.append(('windup' + suffix, wind, 0.1, False, {0: 'WINDUP_START', 4: 'HITBOX_ON'}))
        C.append(('attack' + suffix, att, 0.06, False, {0: 'IMPACT', 1: 'HITBOX_OFF', 3: 'RECOVERY_START', 5: 'END'}))
    rec = [{'g': {'dx': -0.5 * (1 - i / 3)}} for i in range(3)]
    C.append(('recovery', rec, 0.1, False, {2: 'END'}))

    # ---- dano: recuo e clarão
    hurt = [{'g': {'dx': -2.5, 'flash': 0.42, 'ang': -4}}, {'g': {'dx': -1.5, 'flash': 0.25, 'ang': -2}},
            {'g': {'dx': -0.5}}]
    if name == 'slime':
        hurt = [{'g': {'sx': 1.18, 'sy': 0.82, 'flash': 0.42}}, {'g': {'sx': 0.9, 'sy': 1.1, 'flash': 0.2}},
                {'g': {'sx': 1.04, 'sy': 0.96}}]
    C.append(('hurt', hurt, 0.06, False, {}))

    # ---- desequilíbrio (postura quebrada): cambaleia de um lado para o outro
    stag = []
    for i in range(6):
        sw = math.sin(i / 6 * 2 * math.pi)
        p = {'g': {'ang': 7 * sw, 'dy': 1.5, 'dx': sw}}
        if weapon:
            p[weapon] = {'ang': 25, 'dy': 3}  # guarda aberta: a arma cai
        if 'head' in rig.parts:
            p['head'] = {'dy': 1.5, 'ang': 6 * sw}
        stag.append(p)
    C.append(('stagger', stag, 0.1, True, {}))

    # ---- quebra de postura (1.4.1): o tranco do golpe que quebrou a guarda, antes do atordoamento
    post = []
    for k, (dx, ang, dy, sy, wang, wdy, fl) in enumerate([(-3.5, -10, 0, 1.0, -70, -3, 0.35),
                                                          (-2.5, -7, 0.5, 0.98, -35, 0, 0.15),
                                                          (-1, 2, 2, 0.94, 30, 3, 0), (-0.5, 5, 2.5, 0.92, 45, 4, 0),
                                                          (0, 4, 2, 0.94, 35, 3, 0)]):
        p = {'g': {'dx': dx, 'ang': ang, 'dy': dy, 'sy': sy, 'flash': fl}}
        if name == 'slime':
            p = {'g': {'sx': 1 + 0.25 * (1 - k / 4), 'sy': 0.75 + 0.05 * k, 'flash': fl}}
        if weapon:
            p[weapon] = {'ang': wang, 'dy': wdy}
        if 'shield' in rig.parts:
            p['shield'] = {'dx': -2, 'ang': -12 if k < 2 else 8, 'dy': 2 if k > 1 else 0}
        if 'head' in rig.parts:
            p['head'] = {'dy': 1 if k > 1 else -1, 'ang': -10 if k < 2 else 6}
        for n2, part in rig.parts.items():
            if part.get('glow'):
                p[n2] = {'glow': 0.4 if k == 0 else 0.0}
        post.append(p)
    C.append(('posture', post, 0.07, False, {4: 'END'}))

    # ---- morte: cada espécie se desfaz do seu jeito
    death = []
    for i in range(10):
        t = i / 9
        p = {'g': {'flash': 0.35 if i == 0 else 0}}
        if name == 'slime':  # dissolve: derrete para o chão
            p['g'].update({'sy': 1 - 0.7 * t, 'sx': 1 + 0.35 * t})
            p['drop'] = max(0, t - 0.45) * 1.8
        elif name in ('skeleton',):  # desmontagem óssea: crânio rola, ossos caem
            p['g'].update({'dy': 4 * t})
            p['head'] = {'dx': 10 * t, 'dy': 16 * t * t, 'ang': 160 * t}
            p['weapon'] = {'dx': 6 * t, 'dy': 9 * t, 'ang': 80 * t}
            p['cape'] = {'dy': 6 * t, 'ang': -20 * t}
            p['leg_front'] = {'dx': 3 * t, 'ang': 40 * t}
            p['g']['sy'] = 1 - 0.35 * t
            p['drop'] = max(0, t - 0.7) * 3
        elif name in ('golem', 'sentinel', 'crawler', 'bug'):  # fragmenta: pedaços se separam e caem
            for k, n2 in enumerate(rig.parts):
                side = -1 if k % 2 else 1
                p[n2] = {'dx': side * (5 + 2 * k) * t, 'dy': (2 + 8 * t) * t * 2, 'ang': side * 50 * t}
            p['g'].update({'sy': 1 - 0.25 * t, 'dy': 2 * t})
            p['drop'] = max(0, t - 0.55) * 2.2
        elif name == 'caster':  # a energia se dissipa para cima
            p['orb'] = {'dy': -10 * t, 'glow': 0.6 * (1 - t)}
            p['staff'] = {'ang': 60 * t, 'dy': 6 * t}
            p['g'].update({'sy': 1 - 0.3 * t})
            p['drop'] = t * 1.05
        else:  # humanoides: cai de joelhos e tomba
            p['g'].update({'ang': -30 * t, 'dy': 6 * t, 'sy': 1 - 0.2 * t})
            if weapon:
                p[weapon] = {'dx': 5 * t, 'dy': 10 * t, 'ang': 70 * t}
            if 'shield' in rig.parts:
                p['shield'] = {'dx': -4 * t, 'dy': 10 * t, 'ang': -60 * t}
            p['drop'] = max(0, t - 0.7) * 3
        death.append(p)
    C.append(('death', death, 0.075, False, {9: 'END'}))

    # ---- habilidade característica
    sp = []
    for i in range(6):
        t = math.sin(i / 5 * math.pi)
        p = {'g': {}}
        for n2, part in rig.parts.items():
            if part.get('glow'):
                p[n2] = {'glow': 0.55 * t}
        if name == 'caster':
            p['staff'] = {'dy': -4 * t, 'ang': -10 * t}
            p['hand'] = {'dy': -5 * t, 'ang': 25 * t}
        elif name == 'knight':  # guarda: escudo à frente, corpo firme
            p['shield'] = {'dx': 4 * t, 'ang': 6 * t}
            p['weapon'] = {'ang': -20 * t, 'dx': -2 * t}
            p['g'] = {'dy': 1 * t}
        elif name == 'sentinel':  # pulso protetor
            p['crystal_left'] = {'ang': -8 * t}
            p['crystal_right'] = {'ang': 8 * t}
            p['g'] = {'sy': 1 + 0.03 * t}
        elif name == 'golem':  # pisão: levanta os braços e bate no chão
            p['arm_back'] = {'ang': 45 * t, 'dy': -4 * t}
            p['arm_front'] = {'ang': -45 * t, 'dy': -4 * t}
            p['g'] = {'dy': -2 * t}
        elif name in ('crawler', 'stalker', 'bug'):  # postura de caça: agacha antes de investir
            p['g'] = {'sy': 1 - 0.1 * t, 'sx': 1 + 0.06 * t, 'dy': 1 * t}
        elif name == 'slime':
            p['g'] = {'sy': 1 + 0.12 * t, 'sx': 1 - 0.08 * t, 'flash': 0.15 * t}
        elif name == 'goblin':  # recua ágil
            p['g'] = {'dx': -3 * t, 'dy': -2 * t, 'ang': -6 * t}
        elif name == 'skeleton':
            p['weapon'] = {'ang': -25 * t}
            p['g'] = {'dx': -2 * t}
        sp.append(p)
    C.append(('special', sp, 0.08, False, {2: 'RELEASE', 5: 'END'}))
    return C


def build(writer=None):
    os.makedirs(OUT, exist_ok=True)
    made = []
    for name in RIGS:
        rig = Rig(name)
        clips = clips_for(name, rig)
        cols = max(len(c[1]) for c in clips)
        sheet = Image.new('RGBA', (rig.cell_w * cols, rig.cell_h * len(clips)), (0, 0, 0, 0))
        meta = [f'cell={rig.cell_w}x{rig.cell_h}', f'anchor={PAD + rig.w // 2},{PAD + rig.h}',
                f'source={rig.w}x{rig.h}', f'clips={",".join(c[0] for c in clips)}']
        for row, (state, poses, secs, loop, events) in enumerate(clips):
            for col, pose in enumerate(poses):
                arr = anim_fx.decorate(name, state, col, len(poses), rig.frame(pose), pose)
                fr = Image.fromarray(arr, 'RGBA')
                sheet.alpha_composite(fr, (col * rig.cell_w, row * rig.cell_h))
            ev = ','.join(f'{k}:{v}' for k, v in sorted(events.items()))
            meta.append(f'clip.{state}={row};{len(poses)};{secs};{"loop" if loop else "once"};{ev}')
        sheet.save(f'{OUT}/{name}.png')
        with open(f'{OUT}/{name}.properties', 'w', encoding='utf-8') as fh:
            fh.write('# Gerado por tools/art/cavern_anim.py a partir de enemies/caverns/cav_' + name + '_0.png\n')
            fh.write('\n'.join(meta) + '\n')
        made.append(name)
    return made


if __name__ == '__main__':
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    print(build())
