"""Ícones (16x16) das três armas da 1.4 (Refinamento do Abismo) que fecham buracos de progressão do arsenal.

A 1.3 deixou a besta sem nenhuma opção antes do andar 9 e as adagas sem nada acima de incomum. As três armas novas
usam as silhuetas da 1.3 (mesma grade diagonal e contorno automático) com o material do bioma de cada uma:
madeira e ferro nas Criptas, cristal violeta nas Cavernas, cobre e brasas na Fundição.
"""
from common import BASE
from arsenal_items import Icon, crossbow


def build_icons():
    icons = {}
    # Criptas: besta de caça leve (madeira clara, corda de couro)
    hc = crossbow(stock='t', bow='h', string='b', bolt='A', metal='a')
    hc.pts([(3, 13), (2, 14)], 'T')
    icons['hunter_crossbow'] = hc.outline().grid()
    # Cavernas: adaga de cristal partido (lâmina em lasca, cabo de obsidiana)
    cd = Icon()
    cd.line(5, 10, 11, 4, 'P').line(6, 10, 11, 5, 'p').line(12, 3, 13, 2, 'P')
    cd.pts([(10, 3), (12, 5)], 'F')  # lascas soltas
    cd.line(3, 8, 6, 11, 'M').line(4, 11, 2, 13, 'x').px(1, 14, 'p')
    icons['shard_dagger'] = cd.outline().grid()
    # Fundição: estilete de cobre (lâmina fina e longa, guarda em cruz de bronze, brasa no pomo)
    st = Icon()
    st.line(5, 10, 13, 2, 'o').line(6, 10, 13, 3, 'O')
    st.line(3, 8, 7, 12, 'y').line(4, 11, 2, 13, 'u').px(1, 14, 'j')
    icons['copper_stiletto'] = st.outline().grid()
    return icons


def build(writer):
    for key, grid in build_icons().items():
        writer.save_grid(key, 'items/weapons', grid, BASE)
