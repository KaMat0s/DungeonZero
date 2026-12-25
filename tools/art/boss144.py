"""1.4.4 — investida e conjuração do Cavaleiro Profanado e conjuração do Mantenedor Fúngico, quadro a quadro.

Na 1.4.3 essas ações mostravam UMA pose desenhada à mão parada durante todo o aviso (boss_knight_ch_0/1/2,
boss_knight_co_0/1, boss_fungal_prep). Aqui cada pose desenhada vira uma chave articulada (mesmo rig dos inimigos,
tools/art/rig142.py): a espada recua, a cabeça baixa, a poeira cresce, a energia acende e pulsa, o braço do
Mantenedor ergue o orbe de esporos. As poses desenhadas continuam sendo os quadros-chave (nada redesenhado).

Saída: PNGs em assets/enemies/bosses/ (mesma âncora das poses estáticas: centro embaixo; a tela só ganha margem
igual dos lados e em cima) e as linhas do índice de assets. O jogo escolhe o quadro pelo progresso real do aviso
(DesecratedKnight/FungalKeeper.getSpriteKey), então a animação nunca se adianta ao golpe.

Uso: python3 boss144.py [--preview saída.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

import rig142 as R
from enemy143 import ASSETS, clean_specks

BOSS = os.path.join(ASSETS, 'bosses')
PAD = (6, 6, 6, 0)  # esquerda, cima, direita, baixo — simétrico dos lados: o centro de baixo (âncora) não muda


def P(**kw):
    return kw


def sparks(img, center, t, color, n=6, radius=10, seed=0):
    """Faíscas de energia girando em volta de um ponto (cristal, lâmina, orbe)."""
    a = img.copy()
    rnd = np.random.RandomState(seed)
    cx, cy = center
    for k in range(n):
        ang = t * 4.0 + k * (2 * math.pi / n) + rnd.uniform(-0.3, 0.3)
        r = radius * (0.6 + 0.4 * ((k + int(t * 10)) % 3) / 2)
        x = int(round(cx + math.cos(ang) * r))
        y = int(round(cy + math.sin(ang) * r * 0.7))
        for dx, dy, f in ((0, 0, 1.0), (1, 0, 0.6), (0, 1, 0.6)):
            xx, yy = x + dx, y + dy
            if 0 <= xx < a.shape[1] and 0 <= yy < a.shape[0]:
                c = np.array(color) * f + np.array((255, 255, 255)) * (1 - f) * 0.3
                a[yy, xx, :3] = np.clip(c, 0, 255)
                a[yy, xx, 3] = 255
    return a


def energize(img, k):
    """Acende só a energia (pixels violeta/rosa já claros): mistura com branco-rosado na força k.

    O brilho do rig (por parte) clareava também o fundo escuro do recorte e virava um bloco pálido; aqui só os
    pixels que já são da cor da energia acendem — armadura, contorno e chão continuam iguais."""
    a = img.copy()
    rgb = a[..., :3].astype(np.float32)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    m = (a[..., 3] > 0) & (b > g * 1.35 + 20) & (r > g * 1.15 + 10) & ((r + g + b) > 260)
    target = np.array((255, 215, 255), np.float32)
    rgb[m] = rgb[m] + (target - rgb[m]) * min(0.8, k * 1.4)
    a[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    return a


class Key:
    """Uma pose desenhada à mão articulada em partes."""

    def __init__(self, src, parts):
        self.name = src
        self.rig = R.Rig(os.path.join(BOSS, src + '.png'), parts, pad=PAD)

    def frame(self, pose, glow=None, fx=None):
        img = self.rig.frame(pose)
        img = clean_specks(img, 3)
        if glow:
            img = energize(img, max(glow.values()))
        if fx:
            img = fx(img)
        return img

    def pt(self, x, y):
        return x + PAD[0], y + PAD[1]


# --------------------------------------------------------------------------------------------------------------
# Cavaleiro: investida (preparação 6 quadros + avanço em laço de 4) e conjuração (6 quadros)
# --------------------------------------------------------------------------------------------------------------
def knight_charge():
    ch0 = Key('boss_knight_ch_0', [
        dict(name='sword', poly=[(0, 18), (78, 18), (78, 44), (0, 44)], pivot=(80, 33), z=2),
        dict(name='dust', poly=[(0, 45), (72, 45), (72, 59), (0, 59)], pivot=(70, 58), z=-2, fill=False),
        dict(name='head', poly=[(84, 0), (112, 0), (112, 19), (84, 19)], pivot=(96, 19), z=3)])
    ch1 = Key('boss_knight_ch_1', [
        dict(name='sword', poly=[(30, 12), (78, 12), (78, 40), (30, 40)], pivot=(80, 30), z=2),
        dict(name='trail', poly=[(0, 10), (30, 10), (30, 40), (0, 40)], pivot=(30, 25), z=1, fill=False),
        dict(name='dust', poly=[(0, 40), (64, 40), (64, 59), (0, 59)], pivot=(64, 58), z=-2, fill=False),
        dict(name='head', poly=[(84, 0), (112, 0), (112, 19), (84, 19)], pivot=(96, 19), z=3)])
    blade = ch0.pt(40, 31)
    wind = [
        ch0.frame({}),
        ch0.frame(P(sword=dict(ang=-3, dx=-1), head=dict(ang=3, dy=1), root=dict(dy=1), dust=dict(sx=1.06)),
                  glow={'sword': 0.12}),
        ch0.frame(P(sword=dict(ang=-6, dx=-2), head=dict(ang=5, dy=1), root=dict(dy=1), dust=dict(sx=1.14)),
                  glow={'sword': 0.25}, fx=lambda a: sparks(a, blade, 0.2, (230, 120, 255), n=4, radius=8, seed=1)),
        ch1.frame(P(dust=dict(sx=1.04)), glow={'sword': 0.2}),
        ch1.frame(P(root=dict(dx=-1), sword=dict(ang=-2), head=dict(dy=1), trail=dict(sx=1.08), dust=dict(sx=1.1)),
                  glow={'sword': 0.32, 'trail': 0.2},
                  fx=lambda a: sparks(a, ch1.pt(50, 25), 0.5, (230, 120, 255), n=5, radius=9, seed=2)),
        ch1.frame(P(root=dict(dx=1), sword=dict(ang=1), head=dict(dy=1), trail=dict(sx=1.16), dust=dict(sx=1.16)),
                  glow={'sword': 0.42, 'trail': 0.3},
                  fx=lambda a: sparks(a, ch1.pt(50, 25), 0.8, (240, 150, 255), n=6, radius=10, seed=3))]
    ch2 = Key('boss_knight_ch_2', [
        dict(name='trail', poly=[(0, 0), (66, 0), (66, 63), (0, 63)], pivot=(66, 32), z=-1, fill=False),
        dict(name='head', poly=[(84, 4), (112, 4), (112, 24), (84, 24)], pivot=(96, 24), z=3)])
    dash = []
    for k in range(4):
        sx = (1.0, 1.07, 1.13, 1.06)[k]
        dy = (0, -1, 0, 1)[k]
        dash.append(ch2.frame(P(trail=dict(sx=sx, dy=-dy), root=dict(dy=dy), head=dict(dy=dy * 0.5)),
                              glow={'trail': (0.1, 0.22, 0.32, 0.18)[k]}))
    return {'boss_knight_chw': wind, 'boss_knight_chg': dash}


def knight_cast():
    co0 = Key('boss_knight_co_0', [
        dict(name='blade', poly=[(46, 0), (66, 0), (66, 34), (46, 34)], pivot=(52, 34), z=3),
        dict(name='aura', poly=[(0, 54), (66, 54), (66, 65), (0, 65)], pivot=(33, 64), z=-2, fill=False),
        dict(name='head', poly=[(30, 2), (50, 2), (50, 20), (30, 20)], pivot=(40, 20), z=4)])
    co1 = Key('boss_knight_co_1', [
        dict(name='arm_l', poly=[(0, 0), (22, 0), (22, 40), (0, 40)], pivot=(20, 30), z=3),
        dict(name='arm_r', poly=[(52, 0), (74, 0), (74, 44), (52, 44)], pivot=(54, 30), z=3),
        dict(name='aura', poly=[(0, 54), (74, 54), (74, 65), (0, 65)], pivot=(37, 64), z=-2, fill=False),
        dict(name='head', poly=[(28, 4), (48, 4), (48, 22), (28, 22)], pivot=(38, 22), z=4)])
    tip0 = co0.pt(56, 6)
    frames = [
        co0.frame({}),
        co0.frame(P(blade=dict(ang=-4, dy=-1), head=dict(ang=-3), aura=dict(sx=1.05)), glow={'blade': 0.15, 'aura': 0.1}),
        co0.frame(P(blade=dict(ang=-6, dy=-2), head=dict(ang=-5), root=dict(dy=-1), aura=dict(sx=1.1)),
                  glow={'blade': 0.32, 'aura': 0.2}, fx=lambda a: sparks(a, tip0, 0.3, (235, 130, 255), n=5, radius=7, seed=4)),
        co1.frame(P(aura=dict(sx=1.06)), glow={'aura': 0.2}),
        co1.frame(P(arm_l=dict(ang=-6), arm_r=dict(ang=6), root=dict(dy=-1), aura=dict(sx=1.14)),
                  glow={'arm_l': 0.3, 'arm_r': 0.3, 'aura': 0.35},
                  fx=lambda a: sparks(sparks(a, co1.pt(8, 10), 0.6, (235, 130, 255), n=4, radius=6, seed=5),
                                      co1.pt(66, 8), 0.6, (235, 130, 255), n=4, radius=6, seed=6)),
        co1.frame(P(arm_l=dict(ang=-3), arm_r=dict(ang=3), aura=dict(sx=1.08)),
                  glow={'arm_l': 0.18, 'arm_r': 0.18, 'aura': 0.22})]
    return {'boss_knight_cast': frames}


def knight_charge_vertical():
    """1.4.4 (revisão): investida para cima/para baixo. Os quadros de avanço desenhados à mão são de perfil, com o
    rastro horizontal — numa investida vertical o rastro apontava para o lado errado (achado nas capturas do
    renderizador real). Para baixo usa a vista de frente e para cima a de costas (as mesmas do andar vertical), com a
    energia pulsando e faíscas soltas para trás; o rastro na direção do movimento vem do renderizador (imagens que
    ficam para trás ao longo da direção travada da investida)."""
    out = {}
    for view, src, back_y in (('dn', 'boss_knight_front', 0.18), ('up', 'boss_knight_back', 0.92)):
        key = Key(src, [])
        h = key.rig.frame({}).shape[0]
        w = key.rig.frame({}).shape[1]
        frames = []
        for k in range(4):
            dy = (0, -1, 0, 1)[k]
            squash = (0.97, 0.95, 0.97, 0.99)[k] if view == 'dn' else (1.0, 1.02, 1.0, 0.99)[k]
            glow = (0.14, 0.26, 0.34, 0.2)[k]
            frames.append(key.frame(P(root=dict(dy=dy, sy=squash)), glow={'body': glow},
                                    fx=lambda a, k=k, by=back_y: sparks(a, (w // 2, int(h * by)), 0.25 * k,
                                                                        (235, 130, 255), n=6, radius=14, seed=20 + k)))
        out['boss_knight_chv_' + view] = frames
    return out


# --------------------------------------------------------------------------------------------------------------
# Mantenedor Fúngico: conjuração (4 quadros: ergue o orbe de esporos, o chapéu treme, o orbe acende)
# --------------------------------------------------------------------------------------------------------------
def fungal_cast():
    prep = Key('boss_fungal_prep', [
        dict(name='arm_r', poly=[(66, 30), (104, 30), (104, 66), (66, 66)], pivot=(70, 52), z=3),
        dict(name='orb', poly=[(56, 72), (80, 72), (80, 98), (56, 98)], pivot=(68, 84), z=4),
        dict(name='jaw', poly=[(36, 46), (62, 46), (62, 62), (36, 62)], pivot=(49, 46), z=3),
        dict(name='cap', poly=[(8, 0), (96, 0), (96, 34), (8, 34)], pivot=(50, 34), z=5)])
    orb = prep.pt(68, 86)
    frames = [
        prep.frame({}),
        prep.frame(P(arm_r=dict(ang=-5, dy=-1), orb=dict(dy=-2), cap=dict(ang=-2), jaw=dict(dy=1)),
                   glow={'orb': 0.2, 'arm_r': 0.1}),
        prep.frame(P(arm_r=dict(ang=-9, dy=-2), orb=dict(dy=-4, sx=1.08, sy=1.08), cap=dict(ang=-3, dy=-1), jaw=dict(dy=2),
                     root=dict(dy=-1)),
                   glow={'orb': 0.38, 'arm_r': 0.2},
                   fx=lambda a: sparks(a, (orb[0], orb[1] - 4), 0.4, (225, 120, 240), n=5, radius=9, seed=7)),
        prep.frame(P(arm_r=dict(ang=-10, dy=-2, dx=1), orb=dict(dy=-5, sx=1.12, sy=1.12), cap=dict(ang=-1, dy=-1),
                     jaw=dict(dy=3), root=dict(dy=-1, dx=1)),
                   glow={'orb': 0.5, 'arm_r': 0.25, 'cap': 0.08},
                   fx=lambda a: sparks(a, (orb[0], orb[1] - 5), 0.9, (240, 150, 255), n=7, radius=11, seed=8))]
    return {'boss_fungal_cast': frames}


def build(write=True):
    out = {}
    for fn in (knight_charge, knight_charge_vertical, knight_cast, fungal_cast):
        out.update(fn())
    index = []
    for base, frames in out.items():
        for k, img in enumerate(frames):
            name = f'{base}_{k}'
            if write:
                Image.fromarray(img, 'RGBA').save(os.path.join(BOSS, name + '.png'))
            index.append(f'{name}=enemies/bosses/{name}.png')
    return out, index


def preview(out, path, scale=2):
    rows = list(out.items())
    h = max(f.shape[0] for _, fr in rows for f in fr) * scale
    w = max(sum(f.shape[1] * scale + 8 for f in fr) for _, fr in rows)
    canvas = Image.new('RGB', (w, h * len(rows)), (40, 34, 46))
    for r, (_, frames) in enumerate(rows):
        x = 0
        for f in frames:
            im = Image.fromarray(f, 'RGBA').resize((f.shape[1] * scale, f.shape[0] * scale), Image.NEAREST)
            canvas.paste(im, (x, r * h + h - im.height), im)
            x += im.width + 8
    canvas.save(path)


if __name__ == '__main__':
    if len(sys.argv) > 2 and sys.argv[1] == '--preview':
        o, _ = build(write=False)
        preview(o, sys.argv[2])
    else:
        o, idx = build()
        print('\n'.join(idx))
