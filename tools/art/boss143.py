"""1.4.3 — folhas articuladas dos seis chefes (mesmo rig aprovado para os inimigos: tools/art/enemy143.py).

Cada chefe ganha, além dos estados comuns (repouso, andar, correr, preparo, golpe, recuperação, dano, atordoamento,
quebra de postura, especial), três clipes próprios e uma derrota exclusiva:
  entry   — entrada na arena (cada um do seu jeito: sobe do chão, se materializa, liga as caldeiras...)
  phase   — transição de fase (recuo, rugido, pico de brilho e assentamento)
  exposed — janela de vulnerabilidade em laço (o corpo cede e o ponto fraco pulsa)
  death   — 18 a 20 quadros: derrota própria de cada chefe (desmorona, ajoelha e se desfaz, murcha, implode...)

Os chefes de 10, 20 e 30 (Cavaleiro, Malakar, Axioma) têm movimentos maiores, mais quadros de derrota e efeitos de
impacto mais fortes que os de 5, 15 e 25 — sem mudar vida, dano ou caixas de colisão.

O Cavaleiro e o Mantenedor já tinham poses de golpe desenhadas à mão (boss_knight_hz/hv/ch/co, boss_fungal_prep/
attack); o jogo continua usando essas poses nos golpes (Enemy.poseSpriteOverride) e a folha nos outros estados.

Uso: python3 boss143.py [nomes] | --preview nome
"""
import math
import os
import sys

import numpy as np
from PIL import Image

import rig142 as R
from enemy143 import (ASSETS, Creature, P, merge, scale_pose, breath, death_shatter, clean_specks)

BOSS = os.path.join(ASSETS, 'bosses')


def props(clips, with_dirs=False):
    """Estrutura da folha: (nome, quadros, duração, laço, eventos)."""
    base = [('idle', 6, 0.18, 'loop', ''), ('walk', 8, 0.13, 'loop', '0:FOOTSTEP,4:FOOTSTEP'),
            ('run', 6, 0.08, 'loop', '0:FOOTSTEP,3:FOOTSTEP'),
            ('windup', 5, 0.1, 'once', '0:WINDUP_START,4:HITBOX_ON'),
            ('attack', 6, 0.07, 'once', '0:IMPACT,1:HITBOX_OFF,3:RECOVERY_START,5:END')]
    if with_dirs:
        base += [('windup_up', 5, 0.1, 'once', '0:WINDUP_START,4:HITBOX_ON'),
                 ('attack_up', 6, 0.07, 'once', '0:IMPACT,1:HITBOX_OFF,3:RECOVERY_START,5:END'),
                 ('windup_down', 5, 0.1, 'once', '0:WINDUP_START,4:HITBOX_ON'),
                 ('attack_down', 6, 0.07, 'once', '0:IMPACT,1:HITBOX_OFF,3:RECOVERY_START,5:END')]
    base += [('recovery', 4, 0.12, 'once', '3:END'), ('hurt', 3, 0.06, 'once', ''),
             ('stagger', 6, 0.1, 'loop', ''), ('posture', 5, 0.07, 'once', '4:END')] + clips
    out = {'clips': ','.join(c[0] for c in base)}
    for i, (n, k, d, m, e) in enumerate(base):
        out['clip.' + n] = f'{i};{k};{d};{m};{e}'
    return out


def extras_std(death_n, entry_n=10, phase_n=10, exposed_n=6, special_n=6):
    return [('death', death_n, 0.09, 'once', f'{death_n - 1}:END'),
            ('special', special_n, 0.09, 'once', f'2:RELEASE,{special_n - 1}:END'),
            ('entry', entry_n, 0.1, 'once', f'{entry_n - 1}:END'),
            ('phase', phase_n, 0.08, 'once', f'{phase_n - 1}:END'),
            ('exposed', exposed_n, 0.12, 'loop', '')]


def boss(key, biome, fx, src_img, parts, pad, keys, roles, weight, prop, src_name):
    rig = R.Rig(src_img, parts, pad=pad)
    c = Creature(key, biome, fx, rig, keys, roles, weight=weight, props=prop)
    c.src_path = src_name
    return c


# ------------------------------------------------------------------------------------------------ geradores próprios
def poses_clip(poses, glow=None):
    """Extra a partir de poses (com brilho opcional por quadro)."""

    def make(c, n):
        out = []
        for i in range(n):
            p = poses[min(len(poses) - 1, i * len(poses) // n)]
            g = glow(i / max(1, n - 1)) if glow else None
            out.append(c.draw(p, glow=c.glow(g) if g else None))
        return out
    return make


def rise_entry(rest_dy=26, sy0=0.6, fade=True):
    """Entrada: sobe do chão (ou cresce), revelada de baixo para cima."""

    def make(c, n):
        out = []
        for i in range(n):
            t = R.ease(i / max(1, n - 1))
            pose = P(root=dict(dy=rest_dy * (1 - t), sy=sy0 + (1 - sy0) * t))
            img = c.draw(pose, glow=c.glow(0.3 * (1 - t)))
            if fade and t < 1:
                img = R.fade(img, 0.85 * (1 - t))
            out.append(img)
        return out
    return make


def kneel_fade(kneel, collapse, motes=True):
    """Derrota: ajoelha (poses), segura, tomba e se desfaz em fragmentos que somem."""

    def make(c, n):
        a = int(n * 0.35)
        b = int(n * 0.6)
        out = []
        for i in range(n - 1):
            if i < a:
                p = R.blend({}, kneel, R.ease(i / max(1, a - 1)))
            elif i < b:
                p = merge(kneel, P(root=dict(dx=(1 if i % 2 else -1))))  # tremor antes de cair
            else:
                p = R.blend(kneel, collapse, R.ease((i - b) / max(1, n - 2 - b)))
            img = c.draw(p)
            if i >= b + 1:
                img = R.fade(img, (i - b) / (n - b))
            out.append(img)
        out.append(np.zeros_like(out[0]))
        return out
    return make


def shatter_death(poses, seed, cols, rows, hold=3):
    """Derrota: poses (incluindo um pico de brilho) e a criatura se parte; o último quadro fica vazio."""

    def make(c, n):
        imgs = []
        k = len(poses)
        for i, (p, g) in enumerate(poses):
            imgs.append(c.draw(p, glow=c.glow(g) if g else None))
        last = imgs[-1]
        for _ in range(hold):
            imgs.append(last)
        rest = n - len(imgs) - 1
        pieces = R.shatter(last, c.floor_y, max(16, rest + 2), seed=seed, cols=cols, rows=rows,
                           kick=0.9 + 0.5 * c.weight)
        for i in range(rest):
            img = pieces[1 + round(i * (len(pieces) - 2) / max(1, rest - 1))]
            if i >= rest - 3:
                img = R.fade(img, (i - rest + 4) / 4)
            imgs.append(img)
        imgs.append(np.zeros_like(last))
        return imgs[:n]
    return make


# ================================================================================================================
# Dungeon Keeper (andar 5): corpo encapuzado com chifres, capa vermelha; golpe circular (pisão)
# ================================================================================================================
def keeper():
    src = '/tmp/keeper143_src.png'
    sheet = Image.open(os.path.join(ASSETS, 'crypts', 'anim', 'crypt_keeper.png')).convert('RGBA')
    sheet.crop((20, 20, 108, 108)).save(src)  # quadro de repouso (88 x 88, já na escala revista da 1.4.2)
    parts = [dict(name='arm_l', poly=[(0, 34), (16, 34), (16, 66), (0, 66)], pivot=(12, 40), z=1),
             dict(name='arm_r', poly=[(72, 34), (88, 34), (88, 66), (72, 66)], pivot=(76, 40), z=1),
             dict(name='hood', poly=[(4, 0), (84, 0), (84, 38), (4, 38)], pivot=(44, 38), z=2),
             dict(name='buckle', poly=[(32, 40), (54, 40), (54, 58), (32, 58)], pivot=(43, 50), z=3, fill=False)]
    w = [P(root=dict(dy=-2, sy=1.04), arm_l=dict(ang=30), arm_r=dict(ang=-30), hood=dict(dy=-1)),
         P(root=dict(dy=-5, sy=1.08), arm_l=dict(ang=70, dy=-3), arm_r=dict(ang=-70, dy=-3), hood=dict(dy=-2, ang=-3)),
         P(root=dict(dy=-8, sy=1.1), arm_l=dict(ang=100, dy=-5), arm_r=dict(ang=-100, dy=-5), hood=dict(dy=-3, ang=-5))]
    contact = P(root=dict(dy=4, sy=0.82, sx=1.14), arm_l=dict(ang=-30, dy=4), arm_r=dict(ang=30, dy=4), hood=dict(dy=3))
    follow = P(root=dict(dy=3, sy=0.88, sx=1.08), arm_l=dict(ang=-24, dy=3), arm_r=dict(ang=24, dy=3), hood=dict(dy=2))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('arm_r', 2, (220, 90, 90)), slam=True,
                idle=breath(P(root=dict(sy=1.02, dy=-1), arm_l=dict(ang=-3), arm_r=dict(ang=3)),
                            P(root=dict(sy=0.99), hood=dict(ang=2), arm_l=dict(ang=2), arm_r=dict(ang=-2))),
                special=[P(root=dict(dy=-2), arm_l=dict(ang=60), arm_r=dict(ang=-60), hood=dict(ang=-6)),
                         P(root=dict(dy=-4, sy=1.05), arm_l=dict(ang=120), arm_r=dict(ang=-120), hood=dict(ang=-8)),
                         P(root=dict(dy=-4, sy=1.05), arm_l=dict(ang=125), arm_r=dict(ang=-125), hood=dict(ang=-8)),
                         P(root=dict(dy=-2), arm_l=dict(ang=60), arm_r=dict(ang=-60))],
                durations={'idle': 0.2}, glow_scale=0.4)
    roles = dict(legs=None, hover=True, arms=['arm_l', 'arm_r'], head='hood', trail=[], weapon=['arm_r'],
                 glow='buckle')
    keys['extra'] = {
        'entry': rise_entry(30, 0.5),
        # fase: os chifres se erguem, os braços se abrem, a capa infla (fúria)
        'phase': poses_clip([P(root=dict(dy=2, sy=0.9)), P(root=dict(dy=-4, sy=1.1), arm_l=dict(ang=80), arm_r=dict(ang=-80),
                                                         hood=dict(dy=-3, ang=-6)),
                             P(root=dict(dy=-6, sy=1.14, sx=1.06), arm_l=dict(ang=110), arm_r=dict(ang=-110), hood=dict(dy=-4)),
                             P(root=dict(dy=-6, sy=1.14, sx=1.06, dx=1), arm_l=dict(ang=110), arm_r=dict(ang=-110), hood=dict(dy=-4)),
                             P(root=dict(dy=-2, sy=1.04), arm_l=dict(ang=40), arm_r=dict(ang=-40)), {}],
                            glow=lambda t: 0.4 * math.sin(math.pi * t)),
        # brecha: corpo cede para a frente, braços pendem, a fivela (ponto fraco) pulsa
        'exposed': poses_clip([P(root=dict(dy=3, sy=0.92, ang=4), arm_l=dict(ang=-15, dy=3), arm_r=dict(ang=15, dy=3),
                                 hood=dict(ang=8, dy=3)),
                               P(root=dict(dy=4, sy=0.9, ang=5), arm_l=dict(ang=-18, dy=4), arm_r=dict(ang=18, dy=4),
                                 hood=dict(ang=10, dy=4))],
                              glow=lambda t: 0.25 + 0.2 * math.sin(t * math.pi * 2)),
        'death': shatter_death([(P(root=dict(dy=3, sy=0.92), hood=dict(ang=8)), 0.2),
                                (P(root=dict(dy=6, sy=0.84, sx=1.06), arm_l=dict(ang=-30, dy=6), arm_r=dict(ang=30, dy=6),
                                   hood=dict(ang=14, dy=6)), 0.5),
                                (P(root=dict(dy=8, sy=0.78, sx=1.1), arm_l=dict(ang=-40, dy=8), arm_r=dict(ang=40, dy=8),
                                   hood=dict(ang=18, dy=9)), 0.6)], seed=51, cols=4, rows=4)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(18), with_dirs=True)
    c = boss('crypt_keeper', 'crypts', 'crypt_keeper', src, parts, (40, 50, 40, 16), keys, roles, 0.9, prop,
             'crypt_keeper (quadro de repouso 1.4.2)')
    return c


# ================================================================================================================
# Cavaleiro Profanado (andar 10, chefe principal): armadura, espada violeta, cachecol vermelho
# ================================================================================================================
def dknight():
    parts = [dict(name='leg_l', poly=[(32, 66), (46, 66), (46, 86), (32, 86)], pivot=(39, 66), z=-1),
             dict(name='leg_r', poly=[(46, 66), (60, 66), (60, 86), (46, 86)], pivot=(53, 66), z=-1),
             dict(name='sh_l', poly=[(18, 16), (40, 16), (40, 42), (18, 42)], pivot=(36, 28), z=2),
             dict(name='arm_l', poly=[(8, 42), (34, 42), (34, 84), (8, 84)], pivot=(28, 44), parent='sh_l', z=3),
             dict(name='sh_r', poly=[(54, 16), (78, 16), (78, 42), (54, 42)], pivot=(58, 28), z=2),
             dict(name='arm_r', poly=[(58, 42), (86, 42), (86, 84), (58, 84)], pivot=(64, 44), parent='sh_r', z=4),
             dict(name='head', poly=[(34, 0), (58, 0), (58, 24), (34, 24)], pivot=(46, 24), z=3)]
    w = [P(root=dict(ang=-3), sh_r=dict(ang=-30), arm_r=dict(ang=-20), head=dict(ang=-3)),
         P(root=dict(ang=-6, dx=-2), sh_r=dict(ang=-80, dy=-2), arm_r=dict(ang=-40), head=dict(ang=-5), sh_l=dict(ang=10)),
         P(root=dict(ang=-8, dx=-3, dy=-1), sh_r=dict(ang=-110, dy=-3), arm_r=dict(ang=-50), head=dict(ang=-7), sh_l=dict(ang=14))]
    contact = P(root=dict(ang=8, dx=4, sy=0.97), sh_r=dict(ang=20, dy=1), arm_r=dict(ang=10), head=dict(ang=5),
                sh_l=dict(ang=-8), leg_r=dict(ang=12, dx=2))
    follow = P(root=dict(ang=8, dx=4, sy=0.98), sh_r=dict(ang=32), arm_r=dict(ang=18), head=dict(ang=5), sh_l=dict(ang=-10))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('arm_r', 3, (230, 120, 255)),
                idle=breath(P(root=dict(dy=1, sy=0.99), sh_l=dict(ang=-2), sh_r=dict(ang=2), head=dict(ang=-1)),
                            P(root=dict(dy=0), sh_l=dict(ang=2), sh_r=dict(ang=-2), head=dict(ang=1))),
                durations={'idle': 0.18})
    roles = dict(legs=('leg_l', 'leg_r'), arms=['sh_l', 'sh_r'], head='head', trail=[], weapon=['sh_r'])
    kneel = P(root=dict(dy=10, sy=0.86, ang=6), leg_l=dict(ang=-40, dy=-4), leg_r=dict(ang=30, dy=-4), head=dict(ang=14, dy=2),
              sh_r=dict(ang=-10), arm_r=dict(ang=-20), sh_l=dict(ang=20), arm_l=dict(ang=20))
    collapse = P(root=dict(dy=18, ang=80, dx=8, sy=0.86), head=dict(ang=20), sh_l=dict(ang=40), sh_r=dict(ang=-30))
    keys['extra'] = {
        # entrada: desembainha — a espada sai de baixo e sobe à frente do rosto, depois volta à guarda
        'entry': poses_clip([P(root=dict(dy=2), sh_r=dict(ang=30)), P(sh_r=dict(ang=-40), arm_r=dict(ang=-40)),
                             P(sh_r=dict(ang=-100), arm_r=dict(ang=-70), head=dict(ang=-4)),
                             P(sh_r=dict(ang=-105), arm_r=dict(ang=-75), head=dict(ang=-4), root=dict(dy=-1)),
                             P(sh_r=dict(ang=-40), arm_r=dict(ang=-20)), {}]),
        # fase: juramento quebrado — recua, ergue a espada ao alto, crava no chão (o chão racha)
        'phase': poses_clip([P(root=dict(ang=-8, dx=-3), head=dict(ang=-10)),
                             P(sh_r=dict(ang=-150, dy=-4), arm_r=dict(ang=-30), root=dict(dy=-2, sy=1.04), head=dict(ang=-12)),
                             P(sh_r=dict(ang=-155, dy=-4), arm_r=dict(ang=-30), root=dict(dy=-2, sy=1.04, dx=1), head=dict(ang=-12)),
                             P(sh_r=dict(ang=30, dy=2), arm_r=dict(ang=20), root=dict(dy=3, sy=0.92, ang=6)),
                             P(sh_r=dict(ang=28, dy=2), arm_r=dict(ang=20), root=dict(dy=2, sy=0.95, ang=5)), {}]),
        # guarda aberta: arqueado, espada baixa, respira pesado
        'exposed': poses_clip([P(root=dict(dy=3, ang=7, sy=0.95), head=dict(ang=10, dy=1), sh_r=dict(ang=20), sh_l=dict(ang=14)),
                               P(root=dict(dy=4, ang=8, sy=0.93), head=dict(ang=12, dy=2), sh_r=dict(ang=24), sh_l=dict(ang=18))]),
        'death': kneel_fade(kneel, collapse)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(20, entry_n=12, phase_n=12))
    return boss('boss_dknight', 'bosses', 'knight', os.path.join(BOSS, 'boss_knight_front.png'), parts, (40, 40, 40, 16), keys,
                roles, 0.75, prop, 'boss_knight_front.png')


# ================================================================================================================
# Mantenedor Fúngico (andar 15): chapéu de cogumelo, boca aberta, braços de raízes
# ================================================================================================================
def fungal():
    parts = [dict(name='leg_l', poly=[(32, 90), (50, 90), (50, 113), (32, 113)], pivot=(42, 90), z=-1),
             dict(name='leg_r', poly=[(50, 90), (72, 90), (72, 113), (50, 113)], pivot=(58, 90), z=-1),
             dict(name='arm_l', poly=[(0, 48), (34, 48), (34, 86), (0, 86)], pivot=(30, 54), z=2),
             dict(name='arm_r', poly=[(62, 48), (94, 48), (94, 88), (62, 88)], pivot=(66, 54), z=2),
             dict(name='jaw', poly=[(36, 46), (62, 46), (62, 62), (36, 62)], pivot=(49, 46), z=3),
             dict(name='cap', poly=[(8, 0), (88, 0), (88, 36), (8, 36)], pivot=(48, 36), z=4)]
    w = [P(root=dict(dy=-1, sy=1.03), arm_l=dict(ang=20), arm_r=dict(ang=-20), cap=dict(ang=-3), jaw=dict(dy=1)),
         P(root=dict(dy=-3, sy=1.06, ang=-3), arm_l=dict(ang=50, dy=-2), arm_r=dict(ang=-50, dy=-2), cap=dict(ang=-6, dy=-1),
           jaw=dict(dy=3)),
         P(root=dict(dy=-4, sy=1.08, ang=-4), arm_l=dict(ang=65, dy=-3), arm_r=dict(ang=-65, dy=-3), cap=dict(ang=-8, dy=-2),
           jaw=dict(dy=4))]
    contact = P(root=dict(dy=3, sy=0.88, sx=1.08, ang=4), arm_l=dict(ang=-20, dy=3), arm_r=dict(ang=20, dy=3),
                cap=dict(ang=4, dy=3), jaw=dict(dy=2))
    follow = P(root=dict(dy=2, sy=0.92, sx=1.05, ang=3), arm_l=dict(ang=-15, dy=2), arm_r=dict(ang=15, dy=2), cap=dict(dy=2))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('arm_r', 2, (220, 110, 230)), slam=True,
                idle=breath(P(cap=dict(ang=-2, dy=-1), jaw=dict(dy=1), arm_l=dict(ang=-3), arm_r=dict(ang=3)),
                            P(cap=dict(ang=2), root=dict(sy=0.98), arm_l=dict(ang=3), arm_r=dict(ang=-3))),
                durations={'idle': 0.2})
    roles = dict(legs=('leg_l', 'leg_r'), arms=['arm_l', 'arm_r'], head='cap', trail=[], weapon=['arm_r'])
    wilt = P(root=dict(dy=6, sy=0.85), cap=dict(ang=18, dy=10, dx=4), jaw=dict(dy=4), arm_l=dict(ang=-40, dy=6),
             arm_r=dict(ang=40, dy=6))
    flat = P(root=dict(dy=16, sy=0.55, sx=1.15), cap=dict(ang=30, dy=22, dx=6), arm_l=dict(ang=-70, dy=12),
             arm_r=dict(ang=70, dy=12))
    keys['extra'] = {
        # entrada: brota do chão (cresce de baixo para cima)
        'entry': rise_entry(0, 0.25),
        # fase: grito de esporos — o chapéu se ergue, a boca escancara, braços para cima
        'phase': poses_clip([P(root=dict(dy=2, sy=0.92)), P(cap=dict(dy=-5, ang=-10), jaw=dict(dy=7), arm_l=dict(ang=80, dy=-4),
                                                         arm_r=dict(ang=-80, dy=-4), root=dict(sy=1.06)),
                             P(cap=dict(dy=-6, ang=-12), jaw=dict(dy=8), arm_l=dict(ang=90, dy=-5), arm_r=dict(ang=-90, dy=-5),
                               root=dict(sy=1.07, dx=1)),
                             P(cap=dict(dy=-2), jaw=dict(dy=3), arm_l=dict(ang=30), arm_r=dict(ang=-30)), {}]),
        # esgotado: chapéu caído para a frente, braços arrastando
        'exposed': poses_clip([P(root=dict(dy=4, sy=0.92, ang=5), cap=dict(ang=12, dy=6), arm_l=dict(ang=-30, dy=4),
                                 arm_r=dict(ang=30, dy=4), jaw=dict(dy=3)),
                               P(root=dict(dy=5, sy=0.9, ang=6), cap=dict(ang=14, dy=7), arm_l=dict(ang=-34, dy=5),
                                 arm_r=dict(ang=34, dy=5), jaw=dict(dy=4))]),
        'death': kneel_fade(wilt, flat)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(18))
    return boss('boss_fungal', 'bosses', 'fungal', os.path.join(BOSS, 'boss_fungal_idle.png'), parts, (40, 40, 40, 16), keys,
                roles, 0.6, prop, 'boss_fungal_idle.png')


# ================================================================================================================
# Malakar (andar 20, chefe principal): armadura de cristal, núcleo no peito, capa longa
# ================================================================================================================
def malakar():
    parts = [dict(name='cape_l', poly=[(0, 80), (32, 80), (32, 121), (0, 121)], pivot=(30, 82), z=-1),
             dict(name='cape_r', poly=[(64, 80), (96, 80), (96, 121), (64, 121)], pivot=(66, 82), z=-1),
             dict(name='sh_l', poly=[(4, 14), (38, 14), (38, 46), (4, 46)], pivot=(34, 30), z=2),
             dict(name='arm_l', poly=[(4, 46), (32, 46), (32, 84), (4, 84)], pivot=(24, 48), parent='sh_l', z=3),
             dict(name='sh_r', poly=[(58, 14), (92, 14), (92, 46), (58, 46)], pivot=(62, 30), z=2),
             dict(name='arm_r', poly=[(64, 46), (92, 46), (92, 84), (64, 84)], pivot=(72, 48), parent='sh_r', z=3),
             dict(name='crown', poly=[(34, 0), (62, 0), (62, 30), (34, 30)], pivot=(48, 30), z=4),
             dict(name='core', poly=[(40, 32), (58, 32), (58, 48), (40, 48)], pivot=(49, 40), z=5, fill=False)]
    w = [P(root=dict(dy=-2), sh_l=dict(ang=20), sh_r=dict(ang=-20), arm_l=dict(ang=20), arm_r=dict(ang=-20), crown=dict(dy=-1)),
         P(root=dict(dy=-5, sy=1.04), sh_l=dict(ang=45, dy=-2), sh_r=dict(ang=-45, dy=-2), arm_l=dict(ang=50),
           arm_r=dict(ang=-50), crown=dict(dy=-2, ang=-3), cape_l=dict(ang=8), cape_r=dict(ang=-8)),
         P(root=dict(dy=-8, sy=1.06), sh_l=dict(ang=60, dy=-3), sh_r=dict(ang=-60, dy=-3), arm_l=dict(ang=80),
           arm_r=dict(ang=-80), crown=dict(dy=-3, ang=-5), cape_l=dict(ang=14), cape_r=dict(ang=-14))]
    contact = P(root=dict(dy=3, sy=0.92, sx=1.05), sh_l=dict(ang=-12, dy=2), sh_r=dict(ang=12, dy=2), arm_l=dict(ang=-30),
                arm_r=dict(ang=30), crown=dict(dy=2), cape_l=dict(ang=-6), cape_r=dict(ang=6))
    follow = P(root=dict(dy=2, sy=0.95), sh_l=dict(ang=-8, dy=1), sh_r=dict(ang=8, dy=1), arm_l=dict(ang=-24),
               arm_r=dict(ang=24), crown=dict(dy=1))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('arm_r', 3, (236, 140, 255)), slam=True,
                idle=breath(P(root=dict(dy=-1), cape_l=dict(ang=3), cape_r=dict(ang=-3), sh_l=dict(ang=-2), sh_r=dict(ang=2)),
                            P(root=dict(dy=-2), cape_l=dict(ang=-2), cape_r=dict(ang=2), crown=dict(dy=-1))),
                durations={'idle': 0.2}, glow_scale=0.6)
    roles = dict(legs=None, hover=True, arms=['sh_l', 'sh_r'], head='crown', trail=['cape_l', 'cape_r'],
                 weapon=['sh_r'], glow='core')
    spread = P(root=dict(dy=-3, sy=1.04), sh_l=dict(ang=40, dy=-2), sh_r=dict(ang=-40, dy=-2), arm_l=dict(ang=60),
               arm_r=dict(ang=-60), crown=dict(ang=-8, dy=-2), cape_l=dict(ang=12), cape_r=dict(ang=-12))
    keys['extra'] = {
        # entrada: materializa-se (revela de baixo para cima) com os braços se abrindo
        'entry': lambda c, n: [R.fade(c.draw(R.blend({}, spread, math.sin(math.pi * i / (n - 1)) * 0.8),
                                             glow=c.glow(0.5 * (1 - i / (n - 1)))), 0.9 * (1 - R.ease(i / (n - 1))))
                               for i in range(n)],
        # fase (colapso): dobra-se sobre o núcleo e explode para fora
        'phase': poses_clip([P(root=dict(dy=3, sy=0.92), sh_l=dict(ang=-30), sh_r=dict(ang=30), arm_l=dict(ang=-40),
                               arm_r=dict(ang=40), crown=dict(ang=10, dy=4)),
                             P(root=dict(dy=4, sy=0.88), sh_l=dict(ang=-40), sh_r=dict(ang=40), arm_l=dict(ang=-50),
                               arm_r=dict(ang=50), crown=dict(ang=14, dy=5)),
                             merge(spread, P(root=dict(dy=-3, sy=1.06), sh_l=dict(ang=20), sh_r=dict(ang=-20))),
                             merge(spread, P(root=dict(dy=-3, sy=1.06, dx=1), sh_l=dict(ang=20), sh_r=dict(ang=-20))),
                             R.blend(spread, {}, 0.5), {}],
                            glow=lambda t: 0.6 * math.sin(math.pi * min(1, t * 1.4))),
        # núcleo exposto: o peito se abre (ombros para trás), o núcleo pulsa forte
        'exposed': poses_clip([P(root=dict(dy=2, ang=-4), sh_l=dict(ang=30, dx=-2), sh_r=dict(ang=-30, dx=2),
                                 arm_l=dict(ang=30), arm_r=dict(ang=-30), crown=dict(ang=-10, dy=-1)),
                               P(root=dict(dy=3, ang=-5), sh_l=dict(ang=36, dx=-2), sh_r=dict(ang=-36, dx=2),
                                 arm_l=dict(ang=34), arm_r=dict(ang=-34), crown=dict(ang=-12, dy=-1))],
                              glow=lambda t: 0.45 + 0.25 * math.sin(t * math.pi * 2)),
        # derrota (implosão): fecha-se sobre o núcleo, o núcleo estoura e a armadura se parte em cristais
        'death': shatter_death([(P(root=dict(dy=2, sy=0.95), crown=dict(ang=8, dy=2)), 0.2),
                                (P(root=dict(dy=4, sy=0.9), sh_l=dict(ang=-35), sh_r=dict(ang=35), arm_l=dict(ang=-45),
                                   arm_r=dict(ang=45), crown=dict(ang=12, dy=4)), 0.4),
                                (P(root=dict(dy=5, sy=0.86), sh_l=dict(ang=-45), sh_r=dict(ang=45), arm_l=dict(ang=-55),
                                   arm_r=dict(ang=55), crown=dict(ang=16, dy=5)), 0.6),
                                (P(root=dict(dy=5, sy=0.86, dx=1), sh_l=dict(ang=-45), sh_r=dict(ang=45), arm_l=dict(ang=-55),
                                   arm_r=dict(ang=55), crown=dict(ang=16, dy=5)), 0.6)], seed=57, cols=5, rows=5, hold=2)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(20, entry_n=12, phase_n=12))
    return boss('boss_malakar', 'bosses', 'malakar', os.path.join(BOSS, 'boss_malakar_front.png'), parts, (44, 44, 44, 16), keys,
                roles, 0.8, prop, 'boss_malakar_front.png')


# ================================================================================================================
# Varkos (andar 25): martelo na direita, escudo na esquerda, fornalha no peito
# ================================================================================================================
def varkos():
    src = '/tmp/varkos143_src.png'
    Image.open(os.path.join(BOSS, 'boss_varkos_front.png')).transpose(Image.FLIP_LEFT_RIGHT).save(src)
    parts = [dict(name='leg_l', poly=[(44, 84), (70, 84), (70, 106), (44, 106)], pivot=(56, 84), z=-1),
             dict(name='leg_r', poly=[(72, 84), (100, 84), (100, 106), (72, 106)], pivot=(86, 84), z=-1),
             dict(name='shield', poly=[(0, 16), (44, 16), (44, 100), (0, 100)], pivot=(38, 28), z=3),
             dict(name='arm_h', poly=[(96, 10), (126, 10), (126, 62), (96, 62)], pivot=(104, 24), z=2),
             dict(name='hammer', poly=[(98, 62), (143, 62), (143, 104), (98, 104)], pivot=(112, 64), parent='arm_h', z=4),
             dict(name='head', poly=[(40, 0), (66, 0), (66, 24), (40, 24)], pivot=(54, 24), z=2),
             dict(name='banner', poly=[(56, 70), (72, 70), (72, 94), (56, 94)], pivot=(64, 70), z=3),
             dict(name='core', poly=[(48, 28), (84, 28), (84, 58), (48, 58)], pivot=(66, 42), z=1, fill=False)]
    w = [P(root=dict(dy=-1, ang=-2), arm_h=dict(ang=40), hammer=dict(ang=10), shield=dict(dx=2)),
         P(root=dict(dy=-2, ang=-4, dx=-2), arm_h=dict(ang=110, dy=-3), hammer=dict(ang=20), shield=dict(dx=3), head=dict(ang=-4)),
         P(root=dict(dy=-3, ang=-6, dx=-3, sy=1.03), arm_h=dict(ang=150, dy=-5), hammer=dict(ang=20), shield=dict(dx=3, ang=-3),
           head=dict(ang=-6))]
    contact = P(root=dict(dy=3, ang=6, dx=3, sy=0.92, sx=1.05), arm_h=dict(ang=-35, dy=2), hammer=dict(ang=-10),
                shield=dict(dx=-2), head=dict(ang=4))
    follow = P(root=dict(dy=2, ang=5, dx=3, sy=0.95), arm_h=dict(ang=-40, dy=2), hammer=dict(ang=-12), head=dict(ang=3))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('hammer', 3, (255, 180, 90)), slam=True,
                idle=breath(P(root=dict(dy=1, sy=0.99), arm_h=dict(ang=-2), banner=dict(ang=3)),
                            P(root=dict(dy=0), arm_h=dict(ang=2), banner=dict(ang=-3), head=dict(dy=-1))),
                durations={'idle': 0.2}, glow_scale=1.0)
    roles = dict(legs=('leg_l', 'leg_r'), arms=['arm_h'], head='head', trail=['banner'], weapon=['arm_h'],
                 carry=['shield'], glow='core')
    keys['extra'] = {
        # entrada: caldeiras acendem — o corpo estremece, o martelo bate no chão
        'entry': poses_clip([P(root=dict(dy=2, sy=0.95)), P(root=dict(dy=1, dx=1)), P(root=dict(dy=1, dx=-1)),
                             P(arm_h=dict(ang=120, dy=-4), root=dict(dy=-2)),
                             P(arm_h=dict(ang=-35, dy=2), root=dict(dy=3, sy=0.92)), {}],
                            glow=lambda t: 0.6 * t),
        'phase': poses_clip([P(root=dict(dy=2, sy=0.94)), P(root=dict(dy=-3, sy=1.06), head=dict(ang=-10, dy=-2),
                                                         arm_h=dict(ang=60), shield=dict(dx=-4, ang=10)),
                             P(root=dict(dy=-3, sy=1.06, dx=1), head=dict(ang=-10, dy=-2), arm_h=dict(ang=60),
                               shield=dict(dx=-4, ang=10)), {}],
                            glow=lambda t: 0.7 * math.sin(math.pi * t)),
        # armadura aberta: escudo afasta, a fornalha fica à mostra e pulsa
        'exposed': poses_clip([P(root=dict(dy=2, ang=-3), shield=dict(dx=-6, ang=14), arm_h=dict(ang=-10), head=dict(ang=-6)),
                               P(root=dict(dy=3, ang=-4), shield=dict(dx=-7, ang=16), arm_h=dict(ang=-12), head=dict(ang=-8))],
                              glow=lambda t: 0.5 + 0.25 * math.sin(t * math.pi * 2)),
        'death': shatter_death([(P(root=dict(dy=1), head=dict(dx=1)), 0.7), (P(root=dict(dy=1, dx=-1)), 0.8),
                                (P(root=dict(dy=4, sy=0.9), arm_h=dict(ang=-50, dy=4), shield=dict(dx=-3, dy=4, ang=12),
                                   head=dict(ang=12, dy=3)), 0.9),
                                (P(root=dict(dy=8, sy=0.84, ang=4), arm_h=dict(ang=-60, dy=8), shield=dict(dx=-5, dy=8, ang=20),
                                   head=dict(ang=18, dy=6)), 0.4)], seed=61, cols=5, rows=4)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(18, special_n=8), with_dirs=True)
    return boss('fdy_varkos', 'foundry', 'varkos', src, parts, (44, 50, 44, 16), keys, roles, 1.0, prop,
                'boss_varkos_front.png (espelhado)')


# ================================================================================================================
# Axioma (andar 30, chefe final): núcleo de frequências, anéis, dois braços mecânicos, base
# ================================================================================================================
def axioma():
    parts = [dict(name='arm_l', poly=[(0, 4), (62, 4), (62, 112), (0, 112)], pivot=(54, 22), z=3),
             dict(name='arm_r', poly=[(200, 4), (261, 4), (261, 112), (200, 112)], pivot=(208, 22), z=3),
             dict(name='core', poly=[(104, 12), (160, 12), (160, 70), (104, 70)], pivot=(132, 40), z=5, fill=False),
             dict(name='ring', poly=[(62, 0), (200, 0), (200, 86), (62, 86)], pivot=(131, 44), z=4)]
    w = [P(root=dict(dy=-2), arm_l=dict(ang=20), arm_r=dict(ang=-20), ring=dict(ang=4)),
         P(root=dict(dy=-4, sy=1.03), arm_l=dict(ang=45, dy=-3), arm_r=dict(ang=-45, dy=-3), ring=dict(ang=9, dy=-2)),
         P(root=dict(dy=-6, sy=1.05), arm_l=dict(ang=60, dy=-5), arm_r=dict(ang=-60, dy=-5), ring=dict(ang=14, dy=-3))]
    contact = P(root=dict(dy=3, sy=0.94, sx=1.03), arm_l=dict(ang=-22, dy=4, dx=6), arm_r=dict(ang=22, dy=4, dx=-6),
                ring=dict(ang=-6, dy=2))
    follow = P(root=dict(dy=2, sy=0.96), arm_l=dict(ang=-18, dy=3, dx=5), arm_r=dict(ang=18, dy=3, dx=-5), ring=dict(ang=-4, dy=1))
    keys = dict(windup=w, contact=contact, follow=follow, smear=('arm_r', 3, (130, 240, 230)), slam=True,
                idle=breath(P(root=dict(dy=-1), ring=dict(ang=3), arm_l=dict(ang=-2), arm_r=dict(ang=2)),
                            P(root=dict(dy=-2), ring=dict(ang=-3), arm_l=dict(ang=2), arm_r=dict(ang=-2), core=dict(dy=-1))),
                durations={'idle': 0.2}, glow_scale=0.9)
    roles = dict(legs=None, hover=True, arms=['arm_l', 'arm_r'], head=None, trail=['ring'], weapon=['arm_r'], glow='core')
    keys['extra'] = {
        # entrada: os braços chegam de fora e se encaixam, os anéis giram até travar, o núcleo acende
        'entry': lambda c, n: [c.draw(P(arm_l=dict(dx=-40 * (1 - R.ease(i / (n - 1))), ang=-30 * (1 - R.ease(i / (n - 1)))),
                                        arm_r=dict(dx=40 * (1 - R.ease(i / (n - 1))), ang=30 * (1 - R.ease(i / (n - 1)))),
                                        ring=dict(ang=60 * (1 - R.ease(i / (n - 1))))),
                                      glow=c.glow(0.6 * i / (n - 1))) for i in range(n)],
        # fase (recalibração): anéis giram, braços abrem, núcleo no máximo
        'phase': poses_clip([P(ring=dict(ang=10)), P(ring=dict(ang=24, dy=-3), arm_l=dict(ang=50, dy=-4), arm_r=dict(ang=-50, dy=-4),
                                                  root=dict(dy=-3)),
                             P(ring=dict(ang=-20, dy=-4), arm_l=dict(ang=60, dy=-5), arm_r=dict(ang=-60, dy=-5), root=dict(dy=-4)),
                             P(ring=dict(ang=30, dy=-4), arm_l=dict(ang=60, dy=-5), arm_r=dict(ang=-60, dy=-5), root=dict(dy=-4, dx=1)),
                             P(ring=dict(ang=-8)), {}],
                            glow=lambda t: 0.7 * math.sin(math.pi * t)),
        # núcleo exposto: anéis caem para os lados, braços abertos e pesados, núcleo pulsa
        'exposed': poses_clip([P(root=dict(dy=3), ring=dict(dy=8, sy=0.9), arm_l=dict(ang=-12, dy=4), arm_r=dict(ang=12, dy=4)),
                               P(root=dict(dy=4), ring=dict(dy=9, sy=0.88), arm_l=dict(ang=-14, dy=5), arm_r=dict(ang=14, dy=5))],
                              glow=lambda t: 0.5 + 0.25 * math.sin(t * math.pi * 2)),
        # derrota: os anéis giram soltos e caem, os braços desabam, o núcleo pisca e a estrutura se parte
        'death': shatter_death([(P(ring=dict(ang=15)), 0.7), (P(ring=dict(ang=-20, dy=4)), 0.2), (P(ring=dict(ang=35, dy=8)), 0.8),
                                (P(ring=dict(ang=50, dy=14, sy=0.9), arm_l=dict(ang=-40, dy=10), arm_r=dict(ang=40, dy=10),
                                   root=dict(dy=4)), 0.3),
                                (P(ring=dict(ang=60, dy=18, sy=0.86), arm_l=dict(ang=-55, dy=14), arm_r=dict(ang=55, dy=14),
                                   root=dict(dy=6, sy=0.94)), 0.9)], seed=67, cols=6, rows=4)}
    keys['death'] = keys['extra']['death']
    prop = props(extras_std(16, entry_n=12, phase_n=12, special_n=6), with_dirs=True)
    return boss('fdy_axioma', 'foundry', 'axioma', os.path.join(BOSS, 'boss_axioma_front.png'), parts, (36, 40, 36, 14), keys,
                roles, 0.95, prop, 'boss_axioma_front.png')


BOSSES = {'crypt_keeper': keeper, 'dknight': dknight, 'fungal': fungal, 'malakar': malakar, 'fdy_varkos': varkos,
          'fdy_axioma': axioma}


def build(c):
    rows, sheet, meta = c.build(write=False)
    folder = 'bosses' if c.biome == 'bosses' else c.biome
    base = os.path.join(ASSETS, folder, 'anim', c.key)
    os.makedirs(os.path.dirname(base), exist_ok=True)
    Image.fromarray(sheet, 'RGBA').save(base + '.png')
    with open(base + '.properties', 'w', encoding='utf-8') as fh:
        fh.write(f'# Gerado por tools/art/boss143.py (rig articulado, 1.4.3) a partir de {c.src_path}\n')
        fh.write('\n'.join(meta) + '\n')
    return sheet.shape


if __name__ == '__main__':
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    args = sys.argv[1:]
    if args and args[0] == '--preview':
        import enemy143
        for n in args[1:]:
            print(n, enemy143.preview(BOSSES[n](), f'/tmp/boss143_{n}.png', scale=1))
    else:
        for n in args or list(BOSSES):
            print(n, build(BOSSES[n]()))
