"""1.4.3 — animações direcionais do herói "Modelo D" (esquiva, queda/morte, poção, ativação de ressonância) e corrida
revista, nas quatro direções.

Provisório até chegarem as referências "Animações D — Parte 2A/2B": os quadros saem das quatro vistas APROVADAS
(parado de frente, de lado direito, de costas e de lado esquerdo, que já têm a armadura assimétrica do lado certo),
articuladas com o mesmo rig dos inimigos (tools/art/rig142.py: partes recortadas da própria arte, giro RotSprite,
corpo reconstruído por trás das partes, contorno). Nada é redesenhado: cabelo, cachecol, capa, armadura, proporções e
paleta são os pixels da referência — só a pose muda. A arma continua desenhada pelo jogo na mão de cada quadro (a
posição da mão vem do próprio rig).

Corrida (6 quadros por vista): tronco inclinado, pernas com elevação do joelho e fase aérea, braço oposto à perna,
capa esvoaçando para trás e cabeça acompanhando — antes era a caminhada inclinada.
"""
import math

import numpy as np
from PIL import Image

import rig142 as R

X0 = 36  # recorte das vistas: colunas 36..96 da célula 128 x 80
PAD = (X0, 0, 128 - X0 - 60, 0)
FEET = (28, 77)  # pés (recorte), pivô do corpo inteiro

PARTS = {
    'down': [dict(name='leg_l', poly=[(14, 60), (30, 60), (30, 78), (14, 78)], pivot=(24, 61), z=-1),
             dict(name='leg_r', poly=[(30, 60), (48, 60), (48, 78), (30, 78)], pivot=(36, 61), z=-1),
             dict(name='arm_l', poly=[(12, 26), (26, 26), (26, 58), (12, 58)], pivot=(20, 30), z=2),
             dict(name='arm_r', poly=[(40, 30), (54, 30), (54, 60), (40, 60)], pivot=(44, 32), z=2),
             dict(name='head', poly=[(12, 4), (44, 4), (44, 29), (12, 29)], pivot=(28, 29), z=3)],
    'right': [dict(name='cape', poly=[(10, 30), (30, 30), (30, 76), (10, 76)], pivot=(28, 32), z=-2),
              dict(name='leg_b', poly=[(30, 60), (38, 60), (38, 78), (30, 78)], pivot=(34, 61), z=-1),
              dict(name='leg_f', poly=[(38, 60), (48, 60), (48, 78), (38, 78)], pivot=(41, 61), z=1),
              dict(name='arm_f', poly=[(30, 30), (46, 30), (46, 58), (30, 58)], pivot=(36, 33), z=2),
              dict(name='head', poly=[(24, 6), (50, 6), (50, 29), (24, 29)], pivot=(36, 29), z=3)],
    'up': [dict(name='leg_l', poly=[(14, 66), (27, 66), (27, 79), (14, 79)], pivot=(20, 66), z=-1),
           dict(name='leg_r', poly=[(29, 66), (42, 66), (42, 79), (29, 79)], pivot=(35, 66), z=-1),
           dict(name='arm_l', poly=[(4, 36), (18, 36), (18, 62), (4, 62)], pivot=(14, 38), z=2),
           dict(name='arm_r', poly=[(40, 34), (54, 34), (54, 62), (40, 62)], pivot=(44, 37), z=2),
           dict(name='cape', poly=[(16, 32), (42, 32), (42, 76), (16, 76)], pivot=(29, 34), z=1),
           dict(name='head', poly=[(16, 10), (42, 10), (42, 33), (16, 33)], pivot=(29, 33), z=3)],
    'left': [dict(name='cape', poly=[(30, 30), (46, 30), (46, 76), (30, 76)], pivot=(32, 32), z=-2),
             dict(name='leg_b', poly=[(24, 60), (32, 60), (32, 78), (24, 78)], pivot=(28, 61), z=-1),
             dict(name='leg_f', poly=[(14, 60), (24, 60), (24, 78), (14, 78)], pivot=(21, 61), z=1),
             dict(name='arm_f', poly=[(14, 32), (30, 32), (30, 58), (14, 58)], pivot=(22, 34), z=2),
             dict(name='head', poly=[(8, 4), (36, 4), (36, 29), (8, 29)], pivot=(22, 29), z=3)],
}
# braço que segura a arma em cada vista (a mão do quadro "parado" da referência)
WEAPON_ARM = {'down': 'arm_l', 'up': 'arm_r', 'right': 'arm_f', 'left': 'arm_f'}
SIGN = {'right': 1, 'left': -1, 'down': 1, 'up': -1}


def P(**kw):
    return kw


def fill_gaps(img):
    """Fecha as frestas que abrem entre as partes quando um braço ou a capa gira (tronco vazado).

    Cada pixel transparente cercado pela figura recebe a cor da parte mais próxima, 30% mais escura: lê-se como
    a sombra do tronco atrás do braço, nunca como um buraco no corpo (teste HR03)."""
    from scipy import ndimage
    a = img[:, :, 3] > 0
    lab, n = ndimage.label(~a)
    if n == 0:
        return img
    border = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    holes = (lab > 0) & ~np.isin(lab, list(border))
    if not holes.any():
        return img
    lum = img[:, :, :3].astype(np.int32).sum(axis=2)
    src = a & (lum > 90)
    if not src.any():
        src = a
    _, (iy, ix) = ndimage.distance_transform_edt(~src, return_indices=True)
    out = img.copy()
    fill = img[iy[holes], ix[holes], :3].astype(np.float32) * 0.7
    out[holes, :3] = fill.astype(np.uint8)
    out[holes, 3] = 255
    return out


class HeroRig:
    def __init__(self, view, cell_img, hand, pad=PAD):
        self.view = view
        src = np.array(cell_img)[:, X0:X0 + 60]
        path = f'/tmp/hero143_{view}.png'
        Image.fromarray(src, 'RGBA').save(path)
        self.rig = R.Rig(path, PARTS[view], pad=pad, anchor=FEET)
        self.hand = (hand[0] - X0, hand[1]) if hand else None

    def back_arm(self, pose):
        """1.4.4: braço de trás nas vistas de lado (a referência só desenha o da frente). Cópia do braço da frente,
        mais escura, desenhada ATRÁS do corpo com a transformação pose['back_arm'] — só a mão aparece à frente do rosto."""
        t = pose.get('back_arm')
        if not t or 'arm_f' not in self.rig.parts:
            return None
        rig = self.rig
        lay = rig.parts['arm_f']['layer'].copy()
        m = lay[..., 3] > 0
        lay[m, :3] = R.shade(lay[m, :3][None], -0.3, rig.pal)[0]
        tmp = dict(pose)
        tmp['arm_f'] = t
        return rig._render(rig._up(('arm_back', 0), lay), rig.world(tmp, 'arm_f'))

    def frame(self, pose, extra=None):
        img = self.rig.frame(pose)
        back = self.back_arm(pose)
        if back is not None:
            img = R.over(back, img)
        img = fill_gaps(img)
        img = fill_gaps(self.rig.outline(img))
        if extra:
            img = extra(img, pose)
        return Image.fromarray(img, 'RGBA')

    def back_hand(self, pose):
        """Ponto da mão do braço de trás (onde fica o frasco)."""
        tmp = dict(pose)
        tmp['arm_f'] = pose['back_arm']
        return self.rig.point(tmp, 'arm_f', 38 if self.view == 'right' else 20, 56)

    def hand_at(self, pose):
        if self.hand is None:
            return None
        x, y = self.rig.point(pose, WEAPON_ARM[self.view], *self.hand)
        return (x, y)

    def point(self, pose, part, x, y):
        return self.rig.point(pose, part, x, y)


# ------------------------------------------------------------------------------------------------ desenhos auxiliares
def streaks(img, pose, view, n=3, length=10, color=(230, 220, 210)):
    """Riscos de velocidade atrás do corpo (como na esquiva da referência)."""
    a = img.copy()
    ys, xs = np.nonzero(a[..., 3] > 0)
    if len(xs) == 0:
        return a
    x0, x1, y0, y1 = xs.min(), xs.max(), ys.min(), ys.max()
    for k in range(n):
        if view in ('right', 'left'):
            yy = int(y0 + (y1 - y0) * (0.35 + 0.22 * k))
            xx = x0 - 3 if view == 'right' else x1 + 3
            d = -1 if view == 'right' else 1
            for t in range(length - 3 * k):
                x = xx + d * (t + 2 * k)
                if 0 <= x < a.shape[1] and a[yy, x, 3] == 0 and (t % 4 != 3):
                    a[yy, x] = (*color, 200 - 40 * k)
        else:
            xx = int(x0 + (x1 - x0) * (0.3 + 0.2 * k))
            yy = y0 - 3 if view == 'down' else y1 + 1
            d = -1 if view == 'down' else 1
            for t in range(length - 3 * k):
                y = yy + d * (t + k)
                if 0 <= y < a.shape[0] and a[y, xx, 3] == 0 and (t % 4 != 3):
                    a[y, xx] = (*color, 200 - 40 * k)
    return a


def flask(img, pos):
    """Frasco de poção (vermelho, rolha e brilho) na posição da mão livre."""
    a = img.copy()
    x, y = int(round(pos[0])), int(round(pos[1]))
    px = {(0, -3): (120, 90, 60), (0, -2): (40, 20, 20), (-1, -1): (40, 20, 20), (0, -1): (210, 40, 50), (1, -1): (40, 20, 20),
          (-1, 0): (40, 20, 20), (0, 0): (230, 60, 70), (1, 0): (170, 20, 40), (-1, 1): (40, 20, 20), (0, 1): (180, 30, 45),
          (1, 1): (40, 20, 20), (0, 2): (40, 20, 20), (-1, -2): (255, 200, 200)}
    for (dx, dy), c in px.items():
        if 0 <= x + dx < a.shape[1] and 0 <= y + dy < a.shape[0]:
            a[y + dy, x + dx] = (*c, 255)
    return a


def sparks(img, pts, t):
    """Faíscas das três frequências (vermelha, azul, cinza) girando em volta das mãos na ativação."""
    a = img.copy()
    cols = [(255, 120, 120), (130, 190, 255), (210, 210, 220)]
    for i, (hx, hy) in enumerate(pts):
        for k in range(3):
            ang = t * 6.28 + k * 2.09 + i
            x = int(round(hx + math.cos(ang) * (4 + 3 * t)))
            y = int(round(hy + math.sin(ang) * (3 + 2 * t)))
            if 0 <= x < a.shape[1] and 0 <= y < a.shape[0]:
                a[y, x] = (*cols[k], 255)
    return a


# ------------------------------------------------------------------------------------------------ poses
def run_poses(view, n=6):
    s = SIGN[view]
    out = []
    bob = [1, -2, -1, 1, -2, -1]
    for k in range(n):
        ph = 2 * math.pi * k / n
        sn = math.sin(ph)
        if view in ('right', 'left'):
            pose = P(root=dict(ang=s * 6, dy=bob[k]),
                     leg_f=dict(ang=-s * 24 * sn, dy=-round(2 * max(0, -sn))),
                     leg_b=dict(ang=s * 24 * sn, dy=-round(2 * max(0, sn))),
                     arm_f=dict(ang=s * 26 * sn),
                     cape=dict(ang=s * (14 + 6 * math.sin(2 * ph)), sx=1.05),
                     head=dict(ang=-s * 3, dy=round(0.5 * bob[k] > 0)))
        else:
            l_up = max(0, sn)
            r_up = max(0, -sn)
            pose = P(root=dict(dy=bob[k], sy=0.98),
                     arm_l=dict(ang=s * 12 * sn), arm_r=dict(ang=s * 12 * sn),
                     head=dict(dy=round(0.5 * bob[k] > 0)))
            pose['leg_l'] = dict(sy=1 - 0.16 * l_up, dy=-round(3 * l_up))
            pose['leg_r'] = dict(sy=1 - 0.16 * r_up, dy=-round(3 * r_up))
            if view == 'up':
                pose['cape'] = dict(ang=5 * math.sin(ph), sx=1.04, dy=-1)
        out.append(pose)
    return out


def dodge_poses(view):
    s = SIGN[view]
    if view in ('right', 'left'):
        return [P(root=dict(dy=3, sy=0.9, ang=s * 6), cape=dict(ang=s * 10), leg_f=dict(ang=-s * 8)),
                P(root=dict(dy=3, dx=s * 3, ang=s * 14, sy=0.92), leg_b=dict(ang=s * 22), leg_f=dict(ang=-s * 16),
                  arm_f=dict(ang=-s * 24), cape=dict(ang=s * 30, sx=1.08), head=dict(ang=-s * 5)),
                P(root=dict(dy=4, dx=s * 4, ang=s * 16, sy=0.9), leg_b=dict(ang=s * 26), leg_f=dict(ang=-s * 18),
                  arm_f=dict(ang=-s * 28), cape=dict(ang=s * 36, sx=1.1), head=dict(ang=-s * 6)),
                P(root=dict(dy=1, dx=s * 2, ang=s * 6), cape=dict(ang=s * 12), arm_f=dict(ang=-s * 8))]
    down = view == 'down'
    return [P(root=dict(dy=3, sy=0.88), arm_l=dict(ang=12), arm_r=dict(ang=-12)),
            P(root=dict(dy=5 if down else 2, sy=0.8 if down else 0.86, sx=1.06), arm_l=dict(ang=16, dy=-1),
              arm_r=dict(ang=-16, dy=-1), head=dict(dy=2 if down else -1),
              **({} if down else {'cape': dict(sy=1.1, dy=-3, sx=1.06)})),
            P(root=dict(dy=6 if down else 3, sy=0.78 if down else 0.84, sx=1.08), arm_l=dict(ang=20, dy=-1),
              arm_r=dict(ang=-20, dy=-1), head=dict(dy=3 if down else -1),
              **({} if down else {'cape': dict(sy=1.14, dy=-4, sx=1.08)})),
            P(root=dict(dy=1, sy=0.96), arm_l=dict(ang=10), arm_r=dict(ang=-10))]


def death_poses(view):
    """1.4.4: recua, cai de joelhos, tomba e fica deitado. O tronco nunca é achatado (a 1.4.3 usava sy 0,86–0,9 no
    corpo inteiro); os joelhos dobram encurtando só as pernas, e o tombo gira o corpo inteiro em volta dos joelhos.
    De lado tomba para trás; de frente e de costas, para um lado. Os quadros 2 e 3 são desenhados numa tela maior e
    enquadrados na célula (deitado ele não cabe girando em volta dos pés: a 1.4.3 cortava a cabeça e a capa)."""
    s = 1 if view in ('right', 'down') else -1
    back = -1 if view in ('right', 'left') else 1
    fall = back * s
    legs = ('leg_f', 'leg_b') if view in ('right', 'left') else ('leg_l', 'leg_r')
    arms = [p['name'] for p in PARTS[view] if p['name'].startswith('arm')]
    kneel = {legs[0]: dict(sy=0.55), legs[1]: dict(sy=0.55)}
    out = [P(root=dict(ang=fall * 9, dx=-fall * 1), head=dict(ang=fall * 14),
             **{a: dict(ang=(-18 if i == 0 else 18)) for i, a in enumerate(arms)}),
           P(root=dict(dy=8, ang=-fall * 4), head=dict(ang=-fall * 10, dy=1), **kneel,
             **{a: dict(ang=(8 if i == 0 else -8), dy=1) for i, a in enumerate(arms)}),
           P(root=dict(dy=8, ang=fall * 48), head=dict(ang=fall * 14), **kneel,
             **{a: dict(ang=fall * 22, dy=1) for a in arms}),
           P(root=dict(ang=fall * 90), head=dict(ang=fall * 6),
             **{a: dict(ang=fall * 14 + (6 if i else -6), dy=1) for i, a in enumerate(arms)})]
    if 'cape' in [p['name'] for p in PARTS[view]]:
        for i, p in enumerate(out):
            p['cape'] = dict(ang=fall * (6, 4, 14, 10)[i], sx=(1.0, 1.02, 1.06, 1.1)[i])
    return out


BIG = (X0 + 48, 40, 128 - X0 - 60 + 48, 12)   # tela maior para o tombo (0,0 da célula = 48,40 da tela grande)


def fit_cell(img, hand, ground=78):
    """Enquadra o corpo caído (tela grande) numa célula 128 x 80: base no chão (y=78) e centro no meio da célula."""
    a = np.asarray(img)
    ys, xs = np.nonzero(a[..., 3] > 0)
    cx = (xs.min() + xs.max()) / 2.0
    x0 = int(round(cx - 64))
    y0 = int(ys.max() - ground)
    x0 = max(0, min(a.shape[1] - 128, x0))
    y0 = max(0, min(a.shape[0] - 80, y0))
    cell = img.crop((x0, y0, x0 + 128, y0 + 80))
    h = (hand[0] - x0, hand[1] - y0) if hand else None
    return cell, h


def potion_poses(view):
    """1.4.4: a mão livre pega o frasco no cinto, leva à boca e baixa. De frente e de costas o braço livre gira para
    dentro, encurtado (o antebraço vem na direção da câmera); a 1.4.3 girava para fora e o frasco ficava longe da boca.
    De lado entra o braço de trás (atrás do corpo) com o frasco à frente do rosto; o da frente segura a arma."""
    if view == 'down':
        return [P(arm_r=dict(ang=22)),
                P(arm_r=dict(ang=135, sy=0.72, z=4), head=dict(ang=-4, dy=-1)),
                P(arm_r=dict(ang=70, sy=0.85))]
    if view == 'up':
        return [P(arm_l=dict(ang=-22)),
                P(arm_l=dict(ang=-147, sy=1.0, z=2), head=dict(dy=-1)),
                P(arm_l=dict(ang=-80, sy=0.9))]
    s = SIGN[view]
    return [P(back_arm=dict(ang=-s * 28, sy=0.95)),
            P(back_arm=dict(ang=-s * 125, sy=0.74), head=dict(ang=-s * 12, dy=-1), root=dict(ang=-s * 3)),
            P(back_arm=dict(ang=-s * 70, sy=0.86), head=dict(ang=-s * 4))]


def potion_flask_pos(hr, view, pose, k):
    """Onde fica o frasco em cada quadro: sempre na mão que bebe."""
    if view == 'down':
        return hr.point(pose, 'arm_r', 48, 56)
    if view == 'up':
        return hr.point(pose, 'arm_l', 9, 58)
    return hr.back_hand(pose)


def cast_poses(view):
    """Ativação de ressonância: recolhe, ergue os braços e libera (o corpo sobe 1 px)."""
    if view in ('down', 'up'):
        return [P(arm_l=dict(ang=-15), arm_r=dict(ang=15), root=dict(dy=1, sy=0.97)),
                P(arm_l=dict(ang=70, dy=-2), arm_r=dict(ang=-70, dy=-2), root=dict(dy=-1), head=dict(dy=-1)),
                P(arm_l=dict(ang=95, dy=-3), arm_r=dict(ang=-95, dy=-3), root=dict(dy=-2, sy=1.02), head=dict(dy=-1))]
    s = SIGN[view]
    return [P(arm_f=dict(ang=s * 20), root=dict(dy=1, sy=0.97)),
            P(arm_f=dict(ang=-s * 80, dy=-2), root=dict(dy=-1, ang=-s * 3), head=dict(ang=-s * 4),
              cape=dict(ang=s * 10)),
            P(arm_f=dict(ang=-s * 110, dy=-2), root=dict(dy=-2, ang=-s * 4, sy=1.02), head=dict(ang=-s * 6),
              cape=dict(ang=s * 16))]


def cast_hands(hr, view, pose):
    if view == 'down':
        return [hr.point(pose, 'arm_l', 10, 56), hr.point(pose, 'arm_r', 48, 58)]
    if view == 'up':
        return [hr.point(pose, 'arm_l', 8, 60), hr.point(pose, 'arm_r', 48, 60)]
    return [hr.point(pose, 'arm_f', 38 if view == 'right' else 20, 56)]


WEAPON_ANGLE = {'dodge': {'right': 150.0, 'left': 30.0, 'down': 100.0, 'up': 80.0},
                'potion': {'right': 72.0, 'left': 108.0, 'down': 112.0, 'up': 68.0},
                'cast': {'right': 300.0, 'left': 240.0, 'down': 250.0, 'up': 290.0},
                'death': {'right': 160.0, 'left': 20.0, 'down': 110.0, 'up': 70.0}}


def _alpha(img):
    return np.asarray(img.convert('RGBA'))[:, :, 3] if not isinstance(img, np.ndarray) else img[:, :, 3]


def feet_x(img, rows=6):
    """Centro horizontal das 6 linhas mais baixas da figura (o mesmo critério do teste HR02)."""
    a = _alpha(img)
    ys = np.nonzero(a.any(axis=1))[0]
    if len(ys) == 0:
        return 0.0
    band = a[max(0, ys[-1] + 1 - rows):ys[-1] + 1]
    yy, xx = np.nonzero(band)
    return float(xx.mean())


def top_x(img, rows=30):
    a = _alpha(img)
    ys = np.nonzero(a.any(axis=1))[0]
    if len(ys) == 0:
        return 0.0
    yy, xx = np.nonzero(a[ys[0]:ys[0] + rows])
    return float(xx.mean())


def shift_x(img, dx):
    if dx == 0:
        return img
    if isinstance(img, np.ndarray):
        out = np.zeros_like(img)
        if dx > 0:
            out[:, dx:] = img[:, :-dx]
        else:
            out[:, :dx] = img[:, -dx:]
        return out
    out = Image.new('RGBA', img.size, (0, 0, 0, 0))
    out.paste(img, (dx, 0))
    return out


def build(frames, meta, hands):
    """Gera os quadros novos; devolve {nome: imagem}, {nome: (mão, ângulo)} e o desenho dos clipes por vista."""
    new_frames, new_meta, clips = {}, {}, {}
    for v in ('down', 'right', 'up', 'left'):
        hr = HeroRig(v, frames[f'idle_{v}'], hands.get(f'idle_{v}'))
        big = HeroRig(v, frames[f'idle_{v}'], hands.get(f'idle_{v}'), pad=BIG)
        feet_ref = feet_x(frames[f'walk_{v}_1'])
        top_ref = top_x(frames[f'walk_{v}_1'])
        for k, pose in enumerate(run_poses(v)):
            name = f'run_{v}_{k}'
            # pés no lugar do andar: a passada não pode arrastar a figura para fora da caixa de colisão; nas vistas
            # de lado o tronco ainda precisa ficar à frente dos pés em todos os quadros (inclinação da corrida)
            for extra in (0, 2, 4, 6, 8):
                if v in ('right', 'left') and extra:
                    pose = dict(pose)
                    root = dict(pose.get('root', {}))
                    root['ang'] = root.get('ang', 0) + SIGN[v] * 2
                    pose['root'] = root
                img = hr.frame(pose)
                shift = int(round(feet_ref - feet_x(img)))
                if v not in ('right', 'left') or SIGN[v] * (top_x(img) + shift - top_ref) >= 1.5:
                    break
            new_frames[name] = shift_x(img, shift)
            hand = hr.hand_at(pose)
            new_meta[name] = ((hand[0] + shift, hand[1]) if hand else None, None)
        for kind, poses in (('dodge', dodge_poses(v)), ('death', death_poses(v)), ('potion', potion_poses(v)),
                            ('cast', cast_poses(v))):
            names = []
            for k, pose in enumerate(poses):
                name = f'{kind}_{v}_{k}'
                if kind == 'dodge' and k in (1, 2):
                    img = hr.frame(pose, lambda a, p, v=v: streaks(a, p, v))
                elif kind == 'potion':
                    pos = potion_flask_pos(hr, v, pose, k)
                    img = hr.frame(pose, lambda a, p, pos=pos: flask(a, pos))
                elif kind == 'cast':
                    pts = cast_hands(hr, v, pose)
                    img = hr.frame(pose, lambda a, p, pts=pts, k=k: sparks(a, pts, k / 2))
                elif kind == 'death' and k >= 2:
                    img = big.frame(pose)
                else:
                    img = hr.frame(pose)
                hand = hr.hand_at(pose)
                if kind == 'death' and k >= 2:
                    img, hand = fit_cell(img, big.hand_at(pose))
                new_frames[name] = img
                if kind == 'death' and k == len(poses) - 1 and hand:
                    hand = (hand[0], min(hand[1], 75))     # a arma fica no chão, junto da mão
                new_meta[name] = (hand, WEAPON_ANGLE[kind][v])
                names.append(name)
            clips[(kind, v)] = names
    return new_frames, new_meta, clips
