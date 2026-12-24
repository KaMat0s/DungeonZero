"""Gera todos os PNGs empacotados do Dungeon Zero e o índice assets/index.txt.

Itens e ícones: pixel art original desenhada em código. Santuário, mercadores, dragão e retratos: derivados das
imagens oficiais de referência em tools/art/reference (ver sanctuary_ref.py e merchants_ref.py).

Uso (na raiz do projeto): python3 tools/art/build_assets.py
Os PNGs podem ser substituídos por artes novas com o mesmo nome e tamanho, sem alterar o código do jogo.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from common import AssetWriter  # noqa: E402
import items  # noqa: E402
import sanctuary_ref  # noqa: E402
import merchants_ref  # noqa: E402
import icons  # noqa: E402
import arsenal_items  # noqa: E402
import arsenal_14  # noqa: E402
import hero_modelo_d  # noqa: E402  (herói Modelo D: quadros da referência + armas na mão)
import decor_14  # noqa: E402
import crypt_anim  # noqa: E402
import title_ref  # noqa: E402
import cavern_items  # noqa: E402
import cavern_enemies  # noqa: E402
import cavern_decor  # noqa: E402
import cavern_bosses  # noqa: E402
import foundry_items  # noqa: E402
import foundry_ref  # noqa: E402
import foundry_anim  # noqa: E402  (depois de foundry_ref: anima os recortes gerados por ele)

# sanctuary_ref precisa vir antes de merchants_ref (calcula as máscaras da imagem oficial usadas pelos dois).
MODULES = [items, sanctuary_ref, merchants_ref, icons, title_ref, cavern_items, cavern_enemies, cavern_decor, cavern_bosses, foundry_items, foundry_ref, foundry_anim, arsenal_items, arsenal_14, hero_modelo_d, decor_14, crypt_anim]


def main():
    resources = os.path.join(HERE, '..', '..', 'src', 'main', 'resources')
    writer = AssetWriter(os.path.normpath(resources))
    for module in MODULES:
        module.build(writer)
    writer.write_index()
    print(f'{len(writer.entries)} assets gerados')


if __name__ == '__main__':
    main()
