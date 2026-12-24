"""Animações das Criptas (andares 1–5): Slime, Esqueleto, Goblin arqueiro e Dungeon Keeper (1.4).

Até a 1.3 os inimigos das Criptas tinham só dois quadros (respiração) e o Guardião um terceiro de conjuração. Aqui
eles ganham as mesmas folhas por estado das Cavernas e da Fundição (repouso, caminhada, corrida, preparação e ataque
em três direções, recuperação, dano, atordoamento, morte e habilidade), pelo mesmo método de cavern_anim.py: a arte
não é redesenhada — cada sprite 16x16 (24x24 no Guardião) de SpriteData.java é ampliado 2x (a escala de pixel do
jogo), dividido em partes por polígonos e as partes se movem quadro a quadro (giro RotSprite, vizinho mais próximo).

Saída: enemies/crypts/anim/crypt_<nome>.png e .properties.
"""
import os
import re

from PIL import Image

import anim_fx
import cavern_anim as ca
from cavern_anim import R
from common import BASE, render

HERE = os.path.dirname(os.path.abspath(__file__))
SPRITE_DATA = os.path.join(HERE, '..', '..', 'src', 'main', 'java', 'dungeonzero', 'utils', 'SpriteData.java')
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'enemies', 'crypts', 'anim')
BONE = (240, 236, 214)
VIOLET = (214, 150, 255)

# Polígonos em pixels da arte já ampliada 2x (32x32; Guardião 48x48).
RIGS = {
    'slime': {'grid': 'SLIME_0', 'style': 'slime', 'glow': (170, 230, 150), 'parts': {}},
    'skeleton': {'grid': 'SKELETON_0', 'style': 'skeleton', 'glow': BONE, 'parts': {
        'head': dict(poly=R(6, 0, 24, 14), pivot=(15, 14), z=2),
        'weapon': dict(poly=[(22, 14), (31, 14), (31, 26), (22, 26)], pivot=(22, 20), z=3),
        'leg_back': dict(poly=R(6, 24, 15, 32), pivot=(11, 24), z=-1, under=True),
        'leg_front': dict(poly=R(15, 24, 24, 32), pivot=(19, 24), z=1, under=True),
    }},
    'goblin': {'grid': 'GOBLIN_0', 'style': 'goblin', 'glow': (255, 214, 92), 'parts': {
        'bow': dict(poly=R(23, 6, 32, 30), pivot=(26, 18), z=3),
        'head': dict(poly=R(4, 2, 23, 16), pivot=(14, 16), z=2),
        'leg_back': dict(poly=R(7, 24, 15, 30), pivot=(11, 24), z=-1, under=True),
        'leg_front': dict(poly=R(15, 24, 23, 30), pivot=(19, 24), z=1, under=True),
    }},
    'keeper': {'grid': 'KEEPER_0', 'style': 'golem', 'glow': VIOLET, 'damp': 0.6, 'parts': {
        'arm_back': dict(poly=R(0, 22, 9, 34), pivot=(6, 24), z=-1, under=True),
        'arm_front': dict(poly=R(39, 22, 48, 34), pivot=(42, 24), z=2, under=True),
        'core': dict(poly=R(20, 23, 28, 31), pivot=(24, 27), z=3, glow=True),
        'head': dict(poly=R(4, 0, 44, 20), pivot=(24, 20), z=2),
        'leg_back': dict(poly=R(8, 40, 24, 46), pivot=(16, 40), z=-1, under=True),
        'leg_front': dict(poly=R(24, 40, 40, 46), pivot=(32, 40), z=1, under=True),
    }},
}


def load_grid(name):
    text = open(SPRITE_DATA, encoding='utf-8').read()
    m = re.search(name + r'\s*=\s*\{(.*?)\};', text, re.S)
    return re.findall(r'"([^"]*)"', m.group(1))


def source(name, spec):
    img = render(load_grid(spec['grid']), BASE)
    img = img.resize((img.width * 2, img.height * 2), Image.NEAREST)
    path = f'/tmp/crypt_{name}_src.png'
    img.save(path)
    return path


def build(writer=None):
    os.makedirs(OUT, exist_ok=True)
    made = []
    saved = ca.PAD
    try:
        for name, spec in RIGS.items():
            ca.PAD = 8
            rig = ca.Rig(name, path=source(name, spec), rigs={name: spec}, glow=spec['glow'])
            clips = ca.clips_for(spec['style'], rig, directions=('side', 'up', 'down'))
            if spec.get('damp'):
                for _, poses, _, _, _ in clips:
                    for pose in poses:
                        for part in ('arm_front', 'arm_back'):
                            if part in pose and 'ang' in pose[part]:
                                pose[part] = dict(pose[part], ang=pose[part]['ang'] * spec['damp'])
            cols = max(len(c[1]) for c in clips)
            sheet = Image.new('RGBA', (rig.cell_w * cols, rig.cell_h * len(clips)), (0, 0, 0, 0))
            meta = [f'cell={rig.cell_w}x{rig.cell_h}', f'anchor={ca.PAD + rig.w // 2},{ca.PAD + rig.h}',
                    f'source={rig.w}x{rig.h}', f'clips={",".join(c[0] for c in clips)}']
            for row, (state, poses, secs, loop, events) in enumerate(clips):
                for col, pose in enumerate(poses):
                    # 1.4.1: estrelas do atordoamento e estilhaços da quebra de postura (iguais aos outros biomas)
                    fr = Image.fromarray(anim_fx.decorate('crypt_' + name, state, col, len(poses), rig.frame(pose),
                                                          pose), 'RGBA')
                    sheet.alpha_composite(fr, (col * rig.cell_w, row * rig.cell_h))
                ev = ','.join(f'{k}:{v}' for k, v in sorted(events.items()))
                meta.append(f'clip.{state}={row};{len(poses)};{secs};{"loop" if loop else "once"};{ev}')
            sheet.save(f'{OUT}/crypt_{name}.png')
            with open(f'{OUT}/crypt_{name}.properties', 'w', encoding='utf-8') as fh:
                fh.write(f'# Gerado por tools/art/crypt_anim.py a partir de SpriteData.{spec["grid"]} (2x)\n')
                fh.write('\n'.join(meta) + '\n')
            made.append('crypt_' + name)
    finally:
        ca.PAD = saved
    return made


if __name__ == '__main__':
    os.chdir(HERE)
    print(build())
