"""Ícones (16x16) dos equipamentos da Fundição das Frequências (andar 21+).

Como nas Cavernas: cada ícone parte da silhueta de um item das Criptas da mesma categoria (a leitura da categoria
continua igual) e recebe o material da Fundição — ferro escuro, bronze, cobre, escória e brasas — com detalhes por
cima (brasas no pistão, bobina azul do relé, rebites).
"""
from cavern_items import java_grid, paint, remap
from common import BASE
from items import WEAPONS


def build_icons():
    w = WEAPONS
    icons = {}
    # Malho de Prensa: cabeça de pistão em ferro escuro com brasas, cabo de bronze.
    icons['press_maul'] = paint(remap(w['titanic_hammer'], {'W': 'a', 'L': 'i', 'i': 'u', 'a': 'O', 't': 'y',
                                                            'T': 't'}),
                                [(5, 3, 'j'), (8, 3, 'j'), (4, 5, 'G'), (8, 5, 'G')])
    # Lâminas de Relé: bronze com fio dourado e uma bobina azul no punho.
    icons['relay_blades'] = paint(remap(w['twin_fangs'], {'W': 'y', 'i': 'G', 'T': 'o'}),
                                  [(7, 9, 'z'), (8, 9, 'z')])
    # Lança de Cobre: ponta de cobre, haste enrolada em fio de cobre.
    icons['copper_lance'] = paint(remap(w['guardian_spear'], {'W': 'o', 'L': 'O', 'i': 'y', 'G': 'o'}),
                                  [(8, 7, 'O'), (6, 9, 'O'), (4, 11, 'O')])
    # Armadura de Escória: placas escuras com veios de brasa e rebites de bronze.
    icons['slag_armor'] = paint(remap(java_grid('IRON_ARMOR'), {'A': 'u', 'a': 'o', 'L': 'a', 'u': 'y'}),
                                [(6, 4, 'j'), (9, 5, 'j'), (7, 9, 'O'), (4, 3, 'G'), (11, 3, 'G')])
    # Amuleto do Relé: coração de bronze com bobina azul no centro.
    icons['relay_amulet'] = remap(java_grid('ABYSS_HEART'), {'p': 'y', 'P': 'G', 'x': 't', 'e': 'z'})
    # Grevas de Pistão: argola de bronze com mola de cobre.
    icons['piston_greaves'] = remap(java_grid('VIGIL_RING'), {'z': 'o', 'Z': 'O', 'w': 't', 'G': 'a', 'y': 'u'})
    return icons


FOLDERS = {
    'slag_armor': 'items/armor', 'relay_amulet': 'items/accessories', 'piston_greaves': 'items/accessories',
}


def build(writer):
    for key, grid in build_icons().items():
        writer.save_grid(key, FOLDERS.get(key, 'items/weapons'), grid, BASE)
