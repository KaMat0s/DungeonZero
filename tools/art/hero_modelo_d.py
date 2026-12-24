"""Módulo do build_assets: herói "Modelo D" (1.4.1).

Gera as armas na mão (held_weapons, a partir dos ícones em reference/armas_icones) e os quadros/clipes do herói
(hero_build, a partir das referências reference/heroi-modelo-d.png e reference/heroi-animacoes-d.png). Os arquivos
vão direto para assets/hero (carregados por HeroAtlas, fora do índice de sprites).
"""
import os

import held_weapons
import hero_build

HERE = os.path.dirname(os.path.abspath(__file__))
ICONS = os.path.join(HERE, 'reference', 'armas_icones')


def build(writer):
    held_weapons.build(ICONS, os.path.join(ICONS, 'weapons.csv'))
    frames, meta, _ = hero_build.build_frames()
    hero_build.write(frames, hero_build.all_clips(meta))
