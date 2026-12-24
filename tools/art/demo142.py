"""Demonstração 1.4.2 — quatro inimigos com animação articulada (antes x depois), para aprovação artística.

Criaturas: Corrupted Skeleton, Corrupted Golem, Vigia de Bronze, Prensador de Ferro. Clipes: parado, preparo,
ataque, recuperação e morte. Os assets do jogo NÃO são alterados: depois de aprovado, o mesmo padrão vai para as
folhas de todas as criaturas.

Saída: docs/inimigos-demo-1.4.2.gif (velocidade real), docs/inimigos-demo-1.4.2-lento.gif e
docs/inimigos-demo-1.4.2-quadros.png (quadros-chave lado a lado com a 1.4.1).
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import rig142 as R

SRC = '../../src/main/resources/assets/enemies'
DOCS = '../../docs'
FONT = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
FONTB = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 14)


def P(**kw):
    return kw


# ------------------------------------------------------------------------------------------------------------
# Corrupted Skeleton (44 x 40): lâmina de cristal na mão de trás, braço da frente estendido, capa violeta
# ------------------------------------------------------------------------------------------------------------

def skeleton():
    parts = [
        dict(name='cape', poly=[(0, 19), (14, 17), (20, 23), (20, 38), (0, 38)], pivot=(16, 21), z=-1, fill=False),
        dict(name='leg_b', poly=[(12, 33), (22, 33), (22, 40), (12, 40)], pivot=(18, 33), z=0),
        dict(name='leg_f', poly=[(22, 32), (34, 32), (34, 40), (22, 40)], pivot=(26, 33), z=1),
        dict(name='arm', poly=[(29, 15), (38, 15), (43, 18), (43, 26), (33, 26), (29, 22)], pivot=(30, 19), z=2),
        dict(name='skull', poly=[(16, 10), (17, 3), (24, 0), (31, 0), (36, 4), (36, 14), (30, 16), (19, 16)],
             pivot=(24, 15), z=3),
        dict(name='blade', poly=[(20, 22), (30, 21), (46, 31), (46, 39), (35, 39), (19, 30)], pivot=(24, 26), z=4),
    ]
    rig = R.Rig(f'{SRC}/caverns/cav_skeleton_0.png', parts)
    rest = {}
    clips = {}
    clips['idle'] = [(P(root=dict(dy=0), skull=dict(ang=0), cape=dict(ang=0)), 0.18),
                     (P(root=dict(dy=-1), skull=dict(ang=-3), cape=dict(ang=3), arm=dict(ang=-4)), 0.18),
                     (P(root=dict(dy=-1), skull=dict(ang=-4), cape=dict(ang=5), arm=dict(ang=-6)), 0.18),
                     (P(root=dict(dy=0), skull=dict(ang=-1), cape=dict(ang=2), arm=dict(ang=-2)), 0.18)]
    # preparo: recua o peso, ergue a lâmina por trás da cabeça, o crânio acompanha, a capa abre
    w1 = P(root=dict(ang=-4, dx=-1), blade=dict(ang=-45), skull=dict(ang=-4), arm=dict(ang=-15), cape=dict(ang=6))
    w2 = P(root=dict(ang=-8, dx=-2, dy=-1), blade=dict(ang=-110, dx=-5, dy=-3, z=-0.5), skull=dict(ang=-8),
           arm=dict(ang=-35), cape=dict(ang=12), leg_f=dict(ang=-8))
    w3 = P(root=dict(ang=-10, dx=-3, dy=-1), blade=dict(ang=-140, dx=-8, dy=-4, z=-0.5), skull=dict(ang=-10),
           arm=dict(ang=-45), cape=dict(ang=16), leg_f=dict(ang=-12))
    clips['windup'] = [(w1, 0.10), (w2, 0.12), (w3, 0.22)]
    # golpe: corte diagonal com rastro, passo à frente, compressão no impacto
    a1 = P(root=dict(ang=2, dx=1), blade=dict(ang=-40, dx=1), skull=dict(ang=0), arm=dict(ang=-5),
           cape=dict(ang=6), leg_f=dict(ang=6, dx=1))
    a2 = P(root=dict(ang=9, dx=4, sy=0.95, sx=1.04), blade=dict(ang=38, dx=3, dy=1), skull=dict(ang=8),
           arm=dict(ang=25), cape=dict(ang=-6), leg_f=dict(ang=14, dx=3), leg_b=dict(ang=-6))
    a3 = P(root=dict(ang=10, dx=5, sy=0.97), blade=dict(ang=55, dx=3, dy=2), skull=dict(ang=9), arm=dict(ang=30),
           cape=dict(ang=-10), leg_f=dict(ang=14, dx=3), leg_b=dict(ang=-6))
    clips['attack'] = [(a1, 0.05, ('blade', w3, 3, (196, 120, 255))), (a2, 0.06, ('blade', a1, 3, (166, 90, 240))),
                       (a3, 0.10)]
    r1 = R.blend(a3, rest, 0.35)
    r2 = R.blend(a3, rest, 0.7)
    clips['recovery'] = [(r1, 0.12), (r2, 0.12), (rest, 0.10)]
    # morte: o crânio salta e rola, a lâmina cai, o corpo desmonta, os ossos assentam e somem
    death = []
    sk = [(-6, -10, -30), (-2, -14, -80), (4, -8, -140), (9, 1, -200), (12, -3, -240), (14, 1, -270),
          (15, 1, -270), (15, 1, -270), (15, 1, -270), (15, 1, -270)]
    for i in range(10):
        f = min(1, i / 5)
        pose = P(root=dict(ang=-6 - 10 * f, dx=-2 * f, dy=3 * f, sy=1 - 0.45 * f, sx=1 + 0.2 * f),
                 skull=dict(dx=sk[i][0], dy=sk[i][1], ang=sk[i][2]),
                 blade=dict(ang=min(70, 20 + 14 * i), dx=4 * f, dy=6 * f),
                 arm=dict(ang=40 * f, dy=6 * f), cape=dict(ang=-25 * f, dy=4 * f),
                 leg_f=dict(ang=25 * f), leg_b=dict(ang=-20 * f))
        death.append((pose, 0.09 if i < 6 else 0.12))
    clips['death'] = death
    return rig, clips, dict(death_fade=(7, 10), glow=None)


# ------------------------------------------------------------------------------------------------------------
# Corrupted Golem (62 x 44): ombros de pedra, punhos enormes, cristal no peito
# ------------------------------------------------------------------------------------------------------------

def golem():
    parts = [
        dict(name='legs', poly=[(13, 33), (49, 33), (49, 44), (13, 44)], pivot=(31, 34), z=-1, fill=False),
        dict(name='sh_l', poly=[(7, 8), (23, 8), (24, 23), (8, 24)], pivot=(18, 15), z=1),
        dict(name='arm_l', poly=[(0, 22), (14, 21), (15, 44), (0, 44)], pivot=(9, 22), parent='sh_l', z=2),
        dict(name='sh_r', poly=[(43, 8), (57, 9), (57, 24), (43, 23)], pivot=(46, 15), z=1),
        dict(name='arm_r', poly=[(49, 21), (62, 22), (62, 44), (48, 44)], pivot=(54, 23), parent='sh_r', z=2),
        dict(name='core', poly=[(30, 8), (46, 8), (44, 30), (33, 30)], pivot=(38, 20), z=3, fill=False),
    ]
    rig = R.Rig(f'{SRC}/caverns/cav_golem_0.png', parts, pad=(30, 40, 30, 14))
    rest = {}
    clips = {}
    clips['idle'] = [(P(root=dict(dy=0), sh_l=dict(ang=0), sh_r=dict(ang=0)), 0.22),
                     (P(root=dict(dy=-1, sy=1.01), sh_l=dict(ang=-2), sh_r=dict(ang=2)), 0.22),
                     (P(root=dict(dy=-1, sy=1.02), sh_l=dict(ang=-3), sh_r=dict(ang=3)), 0.22),
                     (P(root=dict(dy=0), sh_l=dict(ang=-1), sh_r=dict(ang=1)), 0.22)]
    # preparo: o golem se ergue, abre os braços e os levanta acima da cabeça (os punhos se juntam)
    w1 = P(root=dict(dy=-2, sy=1.04), sh_l=dict(ang=30, dy=-2), arm_l=dict(ang=20), sh_r=dict(ang=-30, dy=-2),
           arm_r=dict(ang=-20))
    w2 = P(root=dict(dy=-3, sy=1.07, ang=-3), sh_l=dict(ang=55, dy=-3), arm_l=dict(ang=40, z=4),
           sh_r=dict(ang=-55, dy=-3), arm_r=dict(ang=-40, z=4))
    w3 = P(root=dict(dy=-4, sy=1.09, ang=-5), sh_l=dict(ang=68, dy=-4, dx=1), arm_l=dict(ang=48, z=4),
           sh_r=dict(ang=-68, dy=-4, dx=-1), arm_r=dict(ang=-48, z=4))
    clips['windup'] = [(w1, 0.10), (w2, 0.14), (w3, 0.28)]
    a1 = P(root=dict(dy=-1, sy=1.0, ang=4), sh_l=dict(ang=55, dy=-1), arm_l=dict(ang=10),
           sh_r=dict(ang=-55, dy=-1), arm_r=dict(ang=-10))
    a2 = P(root=dict(dy=3, sy=0.86, sx=1.1, ang=6), sh_l=dict(ang=-15, dy=4, dx=3), arm_l=dict(ang=-10, dy=2),
           sh_r=dict(ang=15, dy=4, dx=-3), arm_r=dict(ang=10, dy=2))
    a3 = P(root=dict(dy=2, sy=0.92, sx=1.06, ang=5), sh_l=dict(ang=-12, dy=3, dx=3), arm_l=dict(ang=-8, dy=2),
           sh_r=dict(ang=12, dy=3, dx=-3), arm_r=dict(ang=8, dy=2))
    clips['attack'] = [(a1, 0.05, ('arm_l', w3, 2, (150, 120, 170))), (a2, 0.08, None, 'slam'), (a3, 0.12, None, 'slam2')]
    clips['recovery'] = [(R.blend(a3, rest, 0.4), 0.14), (R.blend(a3, rest, 0.75), 0.14), (rest, 0.10)]
    death = []
    for i in range(4):
        f = i / 3
        death.append((P(root=dict(dy=f * 2, ang=-3 * f), sh_l=dict(ang=-10 * f, dy=3 * f),
                        sh_r=dict(ang=10 * f, dy=3 * f), core=dict(dx=0)), 0.10))
    clips['death'] = death
    return rig, clips, dict(shatter=True, glow='core')


# ------------------------------------------------------------------------------------------------------------
# Vigia de Bronze (41 x 56): espada na mão esquerda (lado de trás), escudo torre à frente
# ------------------------------------------------------------------------------------------------------------

def warden():
    parts = [
        dict(name='leg_b', poly=[(14, 38), (21, 38), (21, 56), (12, 56)], pivot=(18, 39), z=-1),
        dict(name='leg_f', poly=[(21, 40), (30, 40), (30, 56), (21, 56)], pivot=(24, 41), z=0),
        dict(name='upper', poly=[(12, 12), (21, 12), (21, 25), (12, 25)], pivot=(17, 14), z=1),
        dict(name='fore', poly=[(8, 24), (18, 24), (19, 38), (8, 39)], pivot=(15, 25), parent='upper', z=2),
        dict(name='sword', poly=[(0, 37), (13, 35), (13, 41), (5, 56), (0, 56)], pivot=(10, 37), parent='fore', z=3),
        dict(name='helm', poly=[(19, 0), (31, 0), (32, 14), (19, 14)], pivot=(25, 13), z=2),
        dict(name='shield', poly=[(26, 14), (41, 14), (41, 50), (27, 51)], pivot=(31, 24), z=4, fill=True),
    ]
    rig = R.Rig(f'{SRC}/foundry/fdy_warden_0.png', parts, pad=(34, 30, 24, 14))
    rest = {}
    clips = {}
    clips['idle'] = [(P(root=dict(dy=0), shield=dict(ang=0)), 0.2),
                     (P(root=dict(dy=-1), upper=dict(ang=2), helm=dict(ang=-2), shield=dict(dy=-1)), 0.2),
                     (P(root=dict(dy=-1), upper=dict(ang=3), helm=dict(ang=-3), shield=dict(dy=-1)), 0.2),
                     (P(root=dict(dy=0), upper=dict(ang=1), helm=dict(ang=-1)), 0.2)]
    # preparo: abaixa atrás do escudo, a espada vai para trás e para cima (estocada por cima do escudo)
    w1 = P(root=dict(dy=1, ang=-2), upper=dict(ang=-40), fore=dict(ang=-30), sword=dict(ang=-20),
           shield=dict(dx=1), leg_f=dict(ang=-6))
    w2 = P(root=dict(dy=2, ang=-4, dx=-1), upper=dict(ang=-95, dy=-1), fore=dict(ang=-60), sword=dict(ang=-40),
           helm=dict(ang=-5), shield=dict(dx=2, dy=1), leg_f=dict(ang=-10))
    w3 = P(root=dict(dy=2, ang=-6, dx=-2), upper=dict(ang=-120, dy=-2), fore=dict(ang=-70), sword=dict(ang=-45),
           helm=dict(ang=-7), shield=dict(dx=2, dy=1), leg_f=dict(ang=-12))
    clips['windup'] = [(w1, 0.10), (w2, 0.12), (w3, 0.24)]
    # golpe: corte por cima do escudo, avança, o escudo abre para o lado
    a1 = P(root=dict(dx=2, ang=3), upper=dict(ang=-85, dy=-1), fore=dict(ang=-35), sword=dict(ang=-25),
           shield=dict(dx=3, ang=6), leg_f=dict(ang=8, dx=2))
    a2 = P(root=dict(dx=5, ang=7, sy=0.96), upper=dict(ang=-35, dx=2), fore=dict(ang=-5), sword=dict(ang=-5),
           helm=dict(ang=6), shield=dict(dx=6, ang=14), leg_f=dict(ang=16, dx=4), leg_b=dict(ang=-8))
    a3 = P(root=dict(dx=5, ang=8, sy=0.97), upper=dict(ang=-15, dx=2), fore=dict(ang=5), sword=dict(ang=5),
           helm=dict(ang=6), shield=dict(dx=6, ang=14), leg_f=dict(ang=16, dx=4), leg_b=dict(ang=-8))
    clips['attack'] = [(a1, 0.05, ('sword', w3, 3, (220, 210, 190))), (a2, 0.06, ('sword', a1, 3, (190, 170, 140))),
                       (a3, 0.10)]
    clips['recovery'] = [(R.blend(a3, rest, 0.4), 0.12), (R.blend(a3, rest, 0.75), 0.12), (rest, 0.10)]
    # morte: o escudo cai primeiro, a vigia ajoelha e tomba para trás; a espada fica no chão
    death = []
    for i in range(11):
        f = min(1, i / 4)
        g = max(0, min(1, (i - 4) / 4))
        death.append((P(root=dict(dy=6 * f + 4 * g, ang=-8 * f - 70 * g, sy=1 - 0.12 * f),
                        shield=dict(dx=6 * f + 4 * g, dy=10 * f, ang=30 * f + 50 * g),
                        upper=dict(ang=40 * f), fore=dict(ang=30 * f), sword=dict(ang=60 * f),
                        helm=dict(ang=-10 * f), leg_f=dict(ang=-40 * f), leg_b=dict(ang=-30 * f)),
                      0.09 if i < 8 else 0.12))
    clips['death'] = death
    return rig, clips, dict(death_fade=(8, 11))


# ------------------------------------------------------------------------------------------------------------
# Prensador de Ferro (74 x 64): braços hidráulicos com blocos de prensa, grade incandescente no peito
# ------------------------------------------------------------------------------------------------------------

def presser():
    parts = [
        dict(name='leg_l', poly=[(17, 44), (35, 44), (35, 64), (17, 64)], pivot=(26, 45), z=-1),
        dict(name='leg_r', poly=[(41, 44), (58, 44), (58, 62), (41, 62)], pivot=(49, 45), z=-1),
        dict(name='sh_l', poly=[(16, 4), (29, 4), (29, 22), (16, 22)], pivot=(25, 12), z=1),
        dict(name='upper_l', poly=[(10, 20), (24, 20), (24, 37), (8, 37)], pivot=(19, 21), parent='sh_l', z=2),
        dict(name='press_l', poly=[(1, 36), (21, 36), (21, 52), (1, 52)], pivot=(12, 37), parent='upper_l', z=3),
        dict(name='sh_r', poly=[(49, 5), (62, 5), (62, 23), (49, 23)], pivot=(52, 12), z=1),
        dict(name='upper_r', poly=[(53, 20), (66, 20), (67, 37), (53, 37)], pivot=(57, 21), parent='sh_r', z=2),
        dict(name='press_r', poly=[(55, 36), (73, 36), (73, 52), (55, 52)], pivot=(63, 37), parent='upper_r', z=3),
        dict(name='grille', poly=[(34, 29), (44, 29), (44, 37), (34, 37)], pivot=(39, 33), z=4, fill=False),
        dict(name='head', poly=[(31, 0), (47, 0), (47, 9), (31, 9)], pivot=(39, 8), z=2),
    ]
    rig = R.Rig(f'{SRC}/foundry/fdy_presser_0.png', parts, pad=(30, 46, 30, 14))
    rest = {}
    clips = {}
    clips['idle'] = [(P(root=dict(dy=0)), 0.2),
                     (P(root=dict(dy=-1), sh_l=dict(dy=-1), sh_r=dict(dy=-1), head=dict(dy=-1)), 0.2),
                     (P(root=dict(dy=-1), sh_l=dict(dy=-1, ang=-2), sh_r=dict(dy=-1, ang=2), head=dict(dy=-2)), 0.2),
                     (P(root=dict(dy=0), head=dict(dy=-1)), 0.2)]
    # preparo: os pistões erguem os dois blocos acima da cabeça, o corpo estica, a grade esquenta
    w1 = P(root=dict(dy=-2, sy=1.03), sh_l=dict(dy=-2), sh_r=dict(dy=-2), upper_l=dict(ang=60),
           upper_r=dict(ang=-60), press_l=dict(ang=20), press_r=dict(ang=-20))
    w2 = P(root=dict(dy=-4, sy=1.06), sh_l=dict(dy=-4, ang=10), sh_r=dict(dy=-4, ang=-10), upper_l=dict(ang=140),
           upper_r=dict(ang=-140), press_l=dict(ang=40), press_r=dict(ang=-40), head=dict(dy=-1))
    w3 = P(root=dict(dy=-5, sy=1.08), sh_l=dict(dy=-5, ang=14), sh_r=dict(dy=-5, ang=-14), upper_l=dict(ang=160),
           upper_r=dict(ang=-160), press_l=dict(ang=30), press_r=dict(ang=-30), head=dict(dy=-2))
    clips['windup'] = [(w1, 0.12, None, None, 0.2), (w2, 0.14, None, None, 0.45), (w3, 0.3, None, None, 0.6)]
    a1 = P(root=dict(dy=-1), sh_l=dict(dy=-1), sh_r=dict(dy=-1), upper_l=dict(ang=70), upper_r=dict(ang=-70),
           press_l=dict(ang=10), press_r=dict(ang=-10))
    a2 = P(root=dict(dy=4, sy=0.88, sx=1.08), sh_l=dict(dy=3, ang=-8), sh_r=dict(dy=3, ang=8), upper_l=dict(ang=-15, dy=2),
           upper_r=dict(ang=15, dy=2), press_l=dict(ang=-5, dy=4), press_r=dict(ang=5, dy=4), head=dict(dy=2))
    a3 = P(root=dict(dy=3, sy=0.92, sx=1.05), sh_l=dict(dy=2, ang=-6), sh_r=dict(dy=2, ang=6), upper_l=dict(ang=-12, dy=2),
           upper_r=dict(ang=12, dy=2), press_l=dict(ang=-4, dy=3), press_r=dict(ang=4, dy=3), head=dict(dy=1))
    clips['attack'] = [(a1, 0.05, ('press_l', w3, 2, (200, 140, 80)), None, 0.6), (a2, 0.08, None, 'slam', 0.3),
                       (a3, 0.12, None, 'slam2', 0.1)]
    clips['recovery'] = [(R.blend(a3, rest, 0.4), 0.14), (R.blend(a3, rest, 0.75), 0.14), (rest, 0.10)]
    death = []
    for i in range(5):
        f = i / 4
        death.append((P(root=dict(dy=3 * f, sy=1 - 0.06 * f), sh_l=dict(ang=-12 * f, dy=4 * f),
                        sh_r=dict(ang=12 * f, dy=4 * f), upper_l=dict(ang=-25 * f), upper_r=dict(ang=25 * f),
                        head=dict(dy=3 * f, ang=8 * f)), 0.12, None, None, -0.3 * f))
    clips['death'] = death
    return rig, clips, dict(shatter=True, glow='grille', power_down=True)


CREATURES = [('Corrupted Skeleton', 'caverns', 'skeleton', skeleton),
             ('Corrupted Golem', 'caverns', 'golem', golem),
             ('Vigia de Bronze', 'foundry', 'fdy_warden', warden),
             ('Prensador de Ferro', 'foundry', 'fdy_presser', presser)]

SEQ = ['idle', 'windup', 'attack', 'recovery', 'idle', 'death']
LABEL = {'idle': 'parado', 'windup': 'preparo', 'attack': 'ataque', 'recovery': 'recuperação', 'death': 'morte',
         'posture': 'quebra de postura', 'walk': 'andar'}


def render_clips(rig, clips, opts):
    """Quadros (RGBA da célula, duração, rótulo) de toda a sequência da demonstração."""
    out = []
    floor = rig.pt + rig.h  # linha dos pés na célula
    prev = {}
    for name in SEQ:
        frames = clips[name]
        loops = 2 if name == 'idle' else 1
        for _ in range(loops):
            for k, fr in enumerate(frames):
                pose, dur = fr[0], fr[1]
                smear = fr[2] if len(fr) > 2 else None
                fx = fr[3] if len(fr) > 3 else None
                heat = fr[4] if len(fr) > 4 else 0
                glow = {}
                if opts.get('glow'):
                    glow[opts['glow']] = max(0, heat) if heat else (0.15 if name == 'idle' and k % 2 else 0.05)
                img = rig.frame(pose, smear=smear, glow=glow)
                img = rig.outline(img)
                if fx in ('slam', 'slam2'):
                    cx = rig.pl + rig.w / 2
                    img = R.dust(img, cx, floor - 1, 26 if fx == 'slam' else 18, rig.w * 0.7,
                                 tuple(int(c) for c in rig.pal[len(rig.pal) // 2]), seed=5,
                                 phase=0.2 if fx == 'slam' else 0.6)
                if opts.get('power_down') and name == 'death' and heat < 0:
                    pass
                out.append((img, dur, LABEL[name]))
            prev = frames[-1][0]
        if name == 'death':
            last = out[-1][0]
            if opts.get('shatter'):
                pieces = R.shatter(last, floor, 14, seed=11, cols=4, rows=3, kick=1.0)
                for k, im in enumerate(pieces):
                    out.append((im, 0.07, LABEL['death']))
                last = pieces[-1]
                for k in range(1, 5):
                    out.append((R.fade(last, k / 5), 0.1, LABEL['death']))
            else:
                a, b = opts.get('death_fade', (len(frames), len(frames)))
                for k in range(1, 5):
                    out.append((R.fade(last, k / 5), 0.1, LABEL['death']))
            out.append((np.zeros_like(last), 0.4, LABEL['death']))
    return out


def old_clips(biome, key):
    """A mesma sequência com as folhas da 1.4.1 (o que está no jogo hoje)."""
    base = os.path.join(SRC, biome, 'anim', key)
    props = {}
    for line in open(base + '.properties', encoding='utf-8'):
        if '=' in line and not line.startswith('#'):
            k, v = line.strip().split('=', 1)
            props[k] = v
    w, h = map(int, props['cell'].split('x'))
    sheet = np.array(Image.open(base + '.png').convert('RGBA'))
    names = {'idle': 'idle', 'windup': 'windup', 'attack': 'attack', 'recovery': 'recovery', 'death': 'death'}
    out = []
    for name in SEQ:
        row, count, dur, mode = props['clip.' + names[name]].split(';')[:4]
        loops = 2 if name == 'idle' else 1
        for _ in range(loops):
            for i in range(int(count)):
                out.append((sheet[int(row) * h:(int(row) + 1) * h, i * w:(i + 1) * w], float(dur), LABEL[name]))
        if name == 'death':
            out.append((np.zeros((h, w, 4), np.uint8), 0.4, LABEL['death']))
    return out


def timeline(frames, tick):
    t = []
    for img, dur, lab in frames:
        t += [(img, lab)] * max(1, round(dur / tick))
    return t


def compose_gif(path, tick, scale=3):
    rows = []
    for title, biome, key, fn in CREATURES:
        rig, clips, opts = fn()
        new = timeline(render_clips(rig, clips, opts), tick)
        old = timeline(old_clips(biome, key), tick)
        rows.append((title, old, new, rig))
    n = max(max(len(r[1]), len(r[2])) for r in rows)
    cell_w = max(max(r[1][0][0].shape[1], r[2][0][0].shape[1]) for r in rows) * scale
    cell_h = [max(r[1][0][0].shape[0], r[2][0][0].shape[0]) * scale + 22 for r in rows]
    W = 170 + 2 * cell_w + 30
    H = 30 + sum(cell_h)
    frames = []
    for t in range(n):
        o = Image.new('RGB', (W, H), (20, 17, 24))
        d = ImageDraw.Draw(o)
        d.text((170 + 10, 8), '1.4.1 (no jogo hoje)', fill=(160, 160, 170), font=FONTB)
        d.text((170 + cell_w + 30, 8), '1.4.2 (demonstração)', fill=(230, 200, 150), font=FONTB)
        y = 30
        for (title, old, new, rig), ch in zip(rows, cell_h):
            d.text((10, y + ch // 2 - 16), title, fill=(230, 200, 150), font=FONTB)
            for k, seq in enumerate((old, new)):
                img, lab = seq[t % len(seq)]
                x = 170 + k * (cell_w + 20)
                d.rectangle((x, y, x + cell_w - 1, y + ch - 4), fill=(34, 28, 42) if k else (28, 26, 30))
                im = Image.fromarray(img).resize((img.shape[1] * scale, img.shape[0] * scale), Image.NEAREST)
                o.paste(im, (x + (cell_w - im.width) // 2, y + ch - 22 - im.height), im)
                d.text((x + 6, y + ch - 18), lab, fill=(160, 200, 220), font=FONT)
            y += ch
        frames.append(o)
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=int(tick * 1000), loop=0)
    return len(frames), frames[0].size


def key_frames(path, scale=4):
    """Quadros-chave: preparo (máximo), golpe (impacto), recuperação, morte (meio) — 1.4.1 em cima, 1.4.2 embaixo."""
    blocks = []
    for title, biome, key, fn in CREATURES:
        rig, clips, opts = fn()
        new = render_clips(rig, clips, opts)
        old = old_clips(biome, key)

        def pick(seq, lab, which):
            fr = [f for f in seq if f[2] == lab]
            return fr[min(len(fr) - 1, int(which * (len(fr) - 1)))][0] if fr else None
        picks = [('preparo', 1.0), ('ataque', 0.5), ('recuperação', 0.0), ('morte', 0.35), ('morte', 0.7)]
        blocks.append((title, [(lab, pick(old, lab, w), pick(new, lab, w)) for lab, w in picks]))
    cw = max(max(max(p[1].shape[1], p[2].shape[1]) for p in b[1]) for b in blocks) * scale
    chs = [max(max(p[1].shape[0], p[2].shape[0]) for p in b[1]) * scale for b in blocks]
    W = 180 + 5 * cw + 40
    H = 40 + sum(2 * c + 30 for c in chs)
    o = Image.new('RGB', (W, H), (18, 15, 22))
    d = ImageDraw.Draw(o)
    y = 10
    for (title, ps), ch in zip(blocks, chs):
        d.text((10, y + 10), title, fill=(230, 200, 150), font=FONTB)
        d.text((10, y + 30 + ch // 2), '1.4.1', fill=(150, 150, 160), font=FONT)
        d.text((10, y + 30 + ch + ch // 2), '1.4.2', fill=(160, 220, 200), font=FONT)
        for j, (lab, a, b) in enumerate(ps):
            x = 180 + j * cw
            d.text((x + 4, y + 10), lab, fill=(160, 200, 220), font=FONT)
            for k, img in enumerate((a, b)):
                yy = y + 30 + k * ch
                d.rectangle((x + 2, yy, x + cw - 3, yy + ch - 3), fill=(34, 28, 42) if k else (28, 26, 30))
                if img is not None:
                    im = Image.fromarray(img).resize((img.shape[1] * scale, img.shape[0] * scale), Image.NEAREST)
                    o.paste(im, (x + (cw - im.width) // 2, yy + ch - 3 - im.height), im)
        y += 2 * ch + 30
    o.save(path)
    return o.size


if __name__ == '__main__':
    only = sys.argv[1:] or None
    if only:
        CREATURES[:] = [c for c in CREATURES if c[2] in only or c[3].__name__ in only]
        print(compose_gif('/tmp/demo142.gif', 0.05), key_frames('/tmp/demo142.png'))
    else:
        print(compose_gif(f'{DOCS}/inimigos-demo-1.4.2.gif', 0.05))
        print(compose_gif(f'{DOCS}/inimigos-demo-1.4.2-lento.gif', 0.125))
        print(key_frames(f'{DOCS}/inimigos-demo-1.4.2-quadros.png'))
