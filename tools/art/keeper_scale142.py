"""1.4.2 — escala do Dungeon Keeper (chefe do andar 5) em relação ao herói Modelo D.

Medição (quadro de repouso, pixels opacos): herói 50x66, Guardião 44x44, esqueleto comum 44x40, Cavaleiro 69x82,
Malakar 96x121. O primeiro chefe era menor que o herói e do tamanho de um inimigo comum. Este passo amplia a folha
já gerada por crypt_anim.py com Scale2x (EPX: só repete cores existentes e suaviza diagonais), quadro a quadro, para
~88 px de altura: maior que o herói e abaixo dos chefes das Cavernas. A arte, os quadros, os tempos e os eventos não
mudam; a caixa de colisão (28x20, nos pés) é a mesma — como nos outros chefes, o sprite é maior que a caixa.

Idempotente: só amplia se a folha ainda estiver em 64x64 (rodar crypt_anim.py antes refaz a folha original).
"""
import os
import re
import sys

import numpy as np
from PIL import Image

from cavern_anim import scale2x

HERE = os.path.dirname(os.path.abspath(__file__))
ANIM = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'enemies', 'crypts', 'anim')


def main():
    png = os.path.join(ANIM, 'crypt_keeper.png')
    props = os.path.join(ANIM, 'crypt_keeper.properties')
    text = open(props, encoding='utf-8').read()
    cw, ch = map(int, re.search(r'^cell=(\d+)x(\d+)$', text, re.M).groups())
    if (cw, ch) != (64, 64):
        print('crypt_keeper já ampliado (cell=%dx%d); nada a fazer' % (cw, ch))
        return 0
    ax, ay = map(int, re.search(r'^anchor=(\d+),(\d+)$', text, re.M).groups())
    sw, sh = map(int, re.search(r'^source=(\d+)x(\d+)$', text, re.M).groups())
    sheet = np.array(Image.open(png).convert('RGBA'))
    out = np.zeros((sheet.shape[0] * 2, sheet.shape[1] * 2, 4), np.uint8)
    for y in range(0, sheet.shape[0], ch):
        for x in range(0, sheet.shape[1], cw):
            out[y * 2:(y + ch) * 2, x * 2:(x + cw) * 2] = scale2x(sheet[y:y + ch, x:x + cw])
    Image.fromarray(out, 'RGBA').save(png)
    text = re.sub(r'^cell=.*$', 'cell=%dx%d' % (cw * 2, ch * 2), text, flags=re.M)
    text = re.sub(r'^anchor=.*$', 'anchor=%d,%d' % (ax * 2, ay * 2), text, flags=re.M)
    text = re.sub(r'^source=.*$', 'source=%dx%d' % (sw * 2, sh * 2), text, flags=re.M)
    text = text.replace('(2x)\n', '(2x) + tools/art/keeper_scale142.py (Scale2x, 1.4.2)\n', 1)
    open(props, 'w', encoding='utf-8').write(text)
    print('crypt_keeper: cell %dx%d -> %dx%d' % (cw, ch, cw * 2, ch * 2))
    return 0


if __name__ == '__main__':
    sys.exit(main())
