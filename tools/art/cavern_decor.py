"""Cenário das Cavernas da Corrupção (16x16, ampliado 2x como o resto do cenário), no espírito do guia do
bioma (reference/bioma2/bioma_guia.png): cristais violeta na rocha e cogumelos azuis luminosos."""
from common import BASE

PAL = dict(BASE)
PAL.update({'1': (236, 214, 255), '2': (196, 140, 255), '3': (150, 84, 222), '4': (96, 48, 150),
            '5': (58, 28, 92), '6': (170, 230, 255), '7': (92, 184, 255), '8': (46, 110, 190),
            '9': (210, 220, 236), '0': (120, 130, 150)})

WALL_CRYSTAL = [
    "................",
    "......K.........",
    ".....K1K....K...",
    ".....K2K...K1K..",
    "....K223K..K2K..",
    "....K223K.K23K..",
    "...K2233KK233K..",
    "...K2333K2334K..",
    "..K12334K3344K..",
    "..K23344K3445K..",
    ".K123344K3445K..",
    ".K233444K4455K..",
    "K1233445K4455KK.",
    "K2334455K45555K.",
    "KK3445555K5555K.",
    ".KKKKKKKKKKKKKK.",
]

MUSHROOM = [
    "................",
    "................",
    "................",
    "....KKKKK.......",
    "...K66677K......",
    "..K6677778K.....",
    "..K7778888K.KKK.",
    "...KKK9KKK.K677K",
    ".....K9K..K77888",
    ".....K9K...KK9KK",
    ".....K0K....K9K.",
    "....K90K....K0K.",
    "...KKKKKK..KKKK.",
    "................",
    "................",
    "................",
]


def build(writer):
    writer.save_grid('cave_wall_crystal', 'environment/caverns', WALL_CRYSTAL, PAL)
    writer.save_grid('cave_mushroom', 'environment/caverns', MUSHROOM, PAL)
