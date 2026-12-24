"""Animações dos 8 inimigos da Fundição a partir dos recortes oficiais (enemies/foundry/fdy_<nome>_0.png).

Mesmo método das Cavernas (cavern_anim.py): a arte não é redesenhada; cada recorte é dividido em partes por polígonos
marcados sobre a arte e as partes se movem quadro a quadro (giro RotSprite com Scale2x, vizinho mais próximo).
Cada espécie reutiliza um estilo de movimento das Cavernas e ganha um clipe de habilidade próprio.
Todas atacam em três direções (lado, cima, baixo); o jogo espelha o lado para a esquerda (N/S/L/O).

Saída: enemies/foundry/anim/fdy_<nome>.png e .properties.
"""
import math
import os

from PIL import Image

import anim_fx
import cavern_anim as ca
from cavern_anim import R

SRC = '../../src/main/resources/assets/enemies/foundry'
OUT = '../../src/main/resources/assets/enemies/foundry/anim'
ORANGE = (255, 176, 80)
TEAL = (120, 235, 225)

RIGS = {
    # flip: a arte oficial segura a espada à esquerda; espelhada, o golpe sai para a frente (direita).
    'warden': {'style': 'knight', 'glow': ORANGE, 'flip': True, 'parts': {
        'head': dict(poly=R(13, 0, 29, 13), pivot=(21, 13), z=2),
        'shield': dict(poly=[(20, 13), (41, 13), (41, 50), (20, 50)], pivot=(23, 30), z=3),
        'weapon': dict(poly=[(0, 28), (12, 28), (12, 56), (0, 56)], pivot=(10, 30), z=4),
        'leg_back': dict(poly=R(10, 44, 20, 56), pivot=(15, 44), z=-1, under=True),
        'leg_front': dict(poly=R(20, 50, 30, 56), pivot=(25, 50), z=1, under=True),
    }},
    'riveter': {'style': 'crawler', 'glow': ORANGE, 'parts': {
        'legs_left': dict(poly=R(0, 13, 10, 28), pivot=(8, 16), z=-1, under=True),
        'legs_mid': dict(poly=R(10, 23, 24, 28), pivot=(17, 23), z=1, under=True),
        'legs_right': dict(poly=R(24, 13, 33, 28), pivot=(25, 16), z=-1, under=True),
        'core': dict(poly=R(14, 16, 23, 24), pivot=(18, 20), z=2, glow=True),
    }},
    'harpooner': {'style': 'skeleton', 'glow': ORANGE, 'parts': {
        'weapon': dict(poly=[(28, 24), (58, 29), (58, 41), (28, 37)], pivot=(31, 30), z=3),
        'head': dict(poly=R(16, 0, 32, 14), pivot=(24, 14), z=2),
        'leg_back': dict(poly=R(10, 40, 22, 52), pivot=(16, 40), z=-1, under=True),
        'leg_front': dict(poly=R(22, 40, 32, 52), pivot=(27, 40), z=1, under=True),
    }},
    'bellows': {'style': 'golem', 'glow': ORANGE, 'parts': {
        'arm_back': dict(poly=[(0, 14), (14, 14), (14, 46), (0, 46)], pivot=(10, 16), z=-1, under=True),
        'arm_front': dict(poly=[(44, 14), (56, 14), (56, 46), (44, 46)], pivot=(46, 16), z=2, under=True),
        'core': dict(poly=R(32, 31, 46, 44), pivot=(39, 38), z=3, glow=True),
        'leg_back': dict(poly=R(14, 41, 28, 48), pivot=(21, 41), z=-1, under=True),
        'leg_front': dict(poly=R(28, 44, 44, 48), pivot=(36, 44), z=1, under=True),
    }},
    'bell': {'style': 'sentinel', 'glow': TEAL, 'parts': {
        'core': dict(poly=R(9, 13, 22, 27), pivot=(15, 20), z=4, glow=True),
        'clapper': dict(poly=R(11, 37, 21, 46), pivot=(16, 37), z=3),
        'crown': dict(poly=R(10, 0, 21, 8), pivot=(15, 8), z=1),
    }},
    'presser': {'style': 'golem', 'glow': ORANGE, 'parts': {
        'arm_back': dict(poly=[(0, 20), (20, 20), (20, 54), (0, 54)], pivot=(14, 24), z=-1, under=True),
        'arm_front': dict(poly=[(54, 20), (74, 20), (74, 54), (54, 54)], pivot=(58, 24), z=2, under=True),
        'core': dict(poly=R(30, 30, 45, 38), pivot=(37, 34), z=3, glow=True),
        'head': dict(poly=R(24, 0, 50, 14), pivot=(37, 14), z=1),
        'leg_back': dict(poly=R(20, 50, 36, 64), pivot=(28, 50), z=-1, under=True),
        'leg_front': dict(poly=R(36, 50, 54, 64), pivot=(45, 50), z=1, under=True),
    }},
    'weaver': {'style': 'caster', 'glow': ORANGE, 'parts': {
        'staff': dict(poly=[(40, 18), (54, 18), (54, 54), (40, 54)], pivot=(42, 22), z=3),
        'hand': dict(poly=R(0, 18, 14, 54), pivot=(12, 22), z=2),
        'hood': dict(poly=R(18, 0, 36, 14), pivot=(27, 14), z=2),
        'robe': dict(poly=R(14, 42, 40, 58), pivot=(27, 42), z=-1, under=True),
    }},
    'mirror': {'style': 'skeleton', 'glow': TEAL, 'parts': {
        'head': dict(poly=R(9, 0, 22, 12), pivot=(15, 12), z=2),
        'core': dict(poly=R(11, 16, 21, 26), pivot=(16, 21), z=3, glow=True),
        'weapon': dict(poly=R(22, 14, 31, 42), pivot=(24, 17), z=4),
        'leg_back': dict(poly=R(8, 40, 16, 56), pivot=(12, 40), z=-1, under=True),
        'leg_front': dict(poly=R(16, 40, 24, 56), pivot=(20, 40), z=1, under=True),
    }},
}

# Chefes: recortes de enemies/bosses/boss_<nome>_front.png (src) com clipes extras de entrada, fase e vulnerabilidade.
BOSS_RIGS = {
    'varkos': {'style': 'golem', 'glow': ORANGE, 'flip': True, 'src': 'bosses/boss_varkos_front.png', 'damp': 0.6,
               'pad': 18, 'parts': {
        'arm_front': dict(poly=[(0, 16), (47, 16), (47, 100), (0, 100)], pivot=(43, 24), z=3, under=True),
        'arm_back': dict(poly=[(108, 24), (143, 24), (143, 98), (108, 98)], pivot=(112, 30), z=-1, under=True),
        'core': dict(poly=R(72, 30, 101, 61), pivot=(86, 45), z=4, glow=True),
        'head': dict(poly=R(86, 0, 105, 22), pivot=(95, 22), z=2),
        'cape': dict(poly=R(76, 62, 93, 95), pivot=(84, 62), z=1),
        'leg_back': dict(poly=R(46, 84, 67, 106), pivot=(56, 84), z=-1, under=True),
        'leg_front': dict(poly=R(98, 84, 119, 106), pivot=(108, 84), z=1, under=True),
    }},
    'axioma': {'style': 'golem', 'glow': TEAL, 'src': 'bosses/boss_axioma_front.png', 'damp': 0.35, 'pad': 22,
               'parts': {
        'arm_back': dict(poly=[(0, 4), (61, 4), (61, 112), (0, 112)], pivot=(52, 20), z=3),
        'arm_front': dict(poly=[(200, 4), (261, 4), (261, 112), (200, 112)], pivot=(208, 20), z=3),
        'core': dict(poly=[(119, 12), (142, 12), (157, 27), (157, 52), (142, 67), (119, 67), (104, 52), (104, 27)],
                     pivot=(130, 40), z=5, glow=True),
        'ring': dict(poly=R(62, 0, 199, 84), pivot=(130, 42), z=4),
    }},
}


def boss_extras(name, rig):
    """Entrada, transição de fase e vulnerabilidade (armadura aberta / núcleo exposto)."""
    glow = [p for p, spec in rig.parts.items() if spec.get('glow')]
    entry = []
    for i in range(10):
        t = i / 9
        p = {'g': {'dy': 14 * (1 - t) ** 2, 'flash': 0.4 * (1 - t)}, 'drop': max(0.0, 0.8 - t * 1.4)}
        for n in glow:
            p[n] = {'glow': 0.6 * t}
        if name == 'varkos':  # os pistões descem e travam
            p['arm_front'] = {'ang': -30 * (1 - t), 'dy': -6 * (1 - t)}
            p['arm_back'] = {'ang': 20 * (1 - t)}
        else:  # os anéis giram até a posição de guarda
            p['ring'] = {'ang': 40 * (1 - t)}
            p['arm_back'] = {'ang': 25 * (1 - t), 'dy': -8 * (1 - t)}
            p['arm_front'] = {'ang': -25 * (1 - t), 'dy': -8 * (1 - t)}
        entry.append(p)
    phase = []
    for i in range(8):
        sh = (1 if i % 2 else -1) * (1 - i / 7)
        p = {'g': {'dx': 2 * sh, 'flash': 0.35 if i in (1, 3) else 0}}
        for n in glow:
            p[n] = {'glow': 0.7 * (1 - i / 8)}
        if name == 'axioma':
            p['ring'] = {'ang': 15 * sh}
        else:
            p['arm_front'] = {'ang': -15 * sh, 'dy': -3}
        phase.append(p)
    exposed = []
    for i in range(6):
        b = 0.5 + 0.5 * math.sin(i / 6 * 2 * math.pi)
        p = {'g': {}}
        for n in glow:
            p[n] = {'glow': 0.35 + 0.3 * b}
        if name == 'axioma':  # anéis abertos, núcleo à mostra
            p['ring'] = {'dy': -3, 'ang': 4 * b}
            p['arm_back'] = {'ang': 18}
            p['arm_front'] = {'ang': -18}
        else:  # falha na armadura: braços abertos, peito à mostra
            p['arm_front'] = {'ang': 25, 'dy': 3}
            p['arm_back'] = {'ang': -12}
            p['g'] = {'dy': 1.5}
        exposed.append(p)
    return [('entry', entry, 0.11, False, {9: 'END'}), ('phase', phase, 0.09, False, {7: 'END'}),
            ('exposed', exposed, 0.12, True, {})]


def special(name, rig):
    """Habilidade característica de cada espécie (6 a 8 quadros; RELEASE marca o efeito)."""
    frames = []
    n = 8 if name in ('bellows', 'bell', 'mirror', 'presser', 'varkos', 'axioma') else 6
    for i in range(n):
        t = math.sin(i / (n - 1) * math.pi)
        p = {'g': {}}
        for part, spec in rig.parts.items():
            if spec.get('glow'):
                p[part] = {'glow': 0.6 * t}
        if name == 'warden':  # contra-ataque sinalizado: escudo à frente, espada recolhida
            p['shield'] = {'dx': 4 * t, 'ang': 5 * t}
            p['weapon'] = {'ang': -35 * t, 'dy': -2 * t}
            p['g'] = {'dy': 1 * t}
        elif name == 'riveter':  # agacha antes da investida
            p['g'] = {'sy': 1 - 0.12 * t, 'sx': 1 + 0.08 * t, 'dy': 1 * t}
        elif name == 'harpooner':  # arremesso do arpão: puxa o braço para trás e projeta
            k = i / (n - 1)
            p['weapon'] = {'ang': -25 + 45 * k if k > 0.4 else -25 * k / 0.4, 'dx': (4 if k > 0.4 else -3) * t}
            p['g'] = {'dx': -1.5 * t}
        elif name == 'bellows':  # o fole abre e expande antes do cone
            p['g'] = {'sx': 1 + 0.08 * t, 'sy': 1 + 0.06 * t}
            p['arm_back'] = {'ang': 25 * t}
            p['arm_front'] = {'ang': -25 * t}
        elif name == 'bell':  # balança e badala: ondas de ressonância
            sw = math.sin(i / (n - 1) * 2 * math.pi)
            p['g'] = {'ang': 9 * sw}
            p['clapper'] = {'ang': -22 * sw}
        elif name == 'presser':  # pistões erguidos e esmagamento
            k = i / (n - 1)
            lift = math.sin(min(1, k / 0.6) * math.pi / 2) if k < 0.6 else 1 - (k - 0.6) / 0.4
            p['arm_back'] = {'ang': 50 * lift, 'dy': -6 * lift}
            p['arm_front'] = {'ang': -50 * lift, 'dy': -6 * lift}
            p['g'] = {'dy': -2 * lift}
        elif name == 'weaver':  # lança as correntes
            p['staff'] = {'ang': -30 * t, 'dy': -3 * t}
            p['hand'] = {'ang': 30 * t, 'dy': -3 * t}
        elif name == 'varkos':  # pistão erguido e golpe no chão (onda curta)
            k = i / (n - 1)
            lift = math.sin(min(1, k / 0.6) * math.pi / 2) if k < 0.6 else 1 - (k - 0.6) / 0.4
            p['arm_front'] = {'ang': -60 * lift, 'dy': -8 * lift}
            p['arm_back'] = {'ang': 15 * lift}
            p['g'] = {'dy': -2 * lift}
        elif name == 'axioma':  # anéis giram e os braços se abrem (ondas e ecos)
            p['ring'] = {'ang': 30 * t}
            p['arm_back'] = {'ang': 30 * t, 'dy': -4 * t}
            p['arm_front'] = {'ang': -30 * t, 'dy': -4 * t}
        elif name == 'mirror':  # tremula como mercúrio ao reproduzir o eco
            p['g'] = {'sx': 1 + 0.05 * math.sin(i * 1.7), 'sy': 1 - 0.04 * math.sin(i * 1.7),
                      'flash': 0.25 * t}
        frames.append(p)
    return ('special', frames, 0.08, False, {n // 3: 'RELEASE', n - 1: 'END'})


def build_one(name, spec, extras=()):
    saved_pad = ca.PAD
    ca.PAD = spec.get('pad', saved_pad)
    try:
        _build_one(name, spec, extras)
    finally:
        ca.PAD = saved_pad


def _damp(clips, factor):
    """Chefes grandes: braços giram menos (o mesmo ângulo deslocaria a mão para fora da célula)."""
    for _, poses, _, _, _ in clips:
        for pose in poses:
            for part in ('arm_front', 'arm_back'):
                if part in pose and 'ang' in pose[part]:
                    pose[part] = dict(pose[part], ang=pose[part]['ang'] * factor)
    return clips


def _build_one(name, spec, extras=()):
    path = f'{SRC}/' + spec.get('src', f'fdy_{name}_0.png')
    rigs = {name: spec}
    if spec.get('flip'):
        img = Image.open(path).transpose(Image.FLIP_LEFT_RIGHT)
        w = img.width
        path = f'/tmp/fdy_{name}_flip.png'
        img.save(path)
        parts = {k: dict(v, poly=[(w - x, y) for x, y in v['poly']], pivot=(w - v['pivot'][0], v['pivot'][1]))
                 for k, v in spec['parts'].items()}
        rigs = {name: dict(spec, parts=parts)}
    rig = ca.Rig(name, path=path, rigs=rigs, glow=spec['glow'])
    clips = [c for c in ca.clips_for(spec['style'], rig, directions=('side', 'up', 'down')) if c[0] != 'special']
    clips.append(special(name, rig))
    clips.extend(extras(name, rig) if extras else [])
    if spec.get('damp'):
        clips = _damp(clips, spec['damp'])
    cols = max(len(c[1]) for c in clips)
    sheet = Image.new('RGBA', (rig.cell_w * cols, rig.cell_h * len(clips)), (0, 0, 0, 0))
    meta = [f'cell={rig.cell_w}x{rig.cell_h}', f'anchor={ca.PAD + rig.w // 2},{ca.PAD + rig.h}',
            f'source={rig.w}x{rig.h}', f'clips={",".join(c[0] for c in clips)}']
    for row, (state, poses, secs, loop, events) in enumerate(clips):
        for col, pose in enumerate(poses):
            arr = anim_fx.decorate(name, state, col, len(poses), rig.frame(pose), pose)
            sheet.alpha_composite(Image.fromarray(arr, 'RGBA'), (col * rig.cell_w, row * rig.cell_h))
        ev = ','.join(f'{k}:{v}' for k, v in sorted(events.items()))
        meta.append(f'clip.{state}={row};{len(poses)};{secs};{"loop" if loop else "once"};{ev}')
    sheet.save(f'{OUT}/fdy_{name}.png')
    with open(f'{OUT}/fdy_{name}.properties', 'w', encoding='utf-8') as fh:
        fh.write(f'# Gerado por tools/art/foundry_anim.py a partir de {path.split("/")[-1]}\n')
        fh.write('\n'.join(meta) + '\n')


def build(writer=None):
    os.makedirs(OUT, exist_ok=True)
    made = []
    for name, spec in RIGS.items():
        build_one(name, spec)
        made.append(name)
    for name, spec in BOSS_RIGS.items():
        build_one(name, dict(spec, src='../' + spec['src']), boss_extras)
        made.append(name)
    return made


if __name__ == '__main__':
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    print(build())
