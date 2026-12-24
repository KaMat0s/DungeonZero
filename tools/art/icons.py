"""Ícones exclusivos das modificações de Ressonância e dos encantamentos (16x16)."""
import math

from canvas import Canvas

RED = (230, 60, 60)
RED_L = (255, 150, 110)
BLUE = (80, 160, 255)
BLUE_L = (190, 228, 255)
GRAY = (170, 176, 196)
GRAY_L = (230, 232, 240)
PURPLE = (150, 90, 230)
PURPLE_L = (210, 170, 255)
GOLD = (230, 180, 60)
GREEN = (110, 220, 120)
BG = (34, 24, 44)


def base():
    c = Canvas(16, 16)
    c.ellipse(8, 8, 7.5, 7.5, BG)
    return c


def slash(c, col, light, length=1.0, width=1):
    n = int(10 * length)
    for i in range(n):
        x = 3 + i * 10 / max(1, n - 1) * length
        y = 12 - i * 9 / max(1, n - 1) * length
        for w in range(width):
            c.px(int(x) + w, int(y), col)
        c.px(int(x), int(y) - 1, light)


def rings(c, col, r, count=1):
    for k in range(count):
        rr = r - k * 2.5
        for a in range(0, 360, 10):
            c.px(int(8 + math.cos(math.radians(a)) * rr), int(8 + math.sin(math.radians(a)) * rr), col)


def flake(c, col, x=8, y=8, s=4):
    for dx, dy in ((1, 0), (0, 1), (1, 1), (1, -1)):
        for i in range(-s, s + 1):
            c.px(x + dx * i, y + dy * i, col)


def mods():
    out = {}
    c = base(); slash(c, RED, RED_L, 0.8, 2); c.px(5, 4, (255, 200, 80)); c.px(10, 3, (255, 200, 80))
    out['mod_rupture_voracious'] = c
    c = base(); slash(c, PURPLE, BLUE_L, 1.1, 1); slash(c, BLUE, PURPLE_L, 0.9, 1)
    out['mod_rupture_spectral'] = c
    c = base(); slash(c, RED, RED_L, 0.9, 1); c.rect(10, 9, 3, 1, GREEN); c.rect(11, 8, 1, 3, GREEN)
    out['mod_rupture_vital'] = c
    c = base(); rings(c, BLUE_L, 6); flake(c, BLUE, s=3); c.px(2, 2, GRAY_L); c.px(13, 13, GRAY_L)
    out['mod_veil_eternal'] = c
    c = base(); rings(c, BLUE, 7, 2); flake(c, BLUE_L, s=2)
    out['mod_veil_expansive'] = c
    c = base(); flake(c, BLUE, 5, 5, 2); flake(c, BLUE_L, 11, 11, 2); c.px(8, 8, GRAY_L); c.px(7, 7, GRAY_L)
    out['mod_veil_shattered'] = c
    c = base(); rings(c, RED, 4); c.ellipse(8, 8, 2, 2, RED_L); c.px(3, 12, GRAY); c.px(12, 3, GRAY)
    out['mod_collapse_brutal'] = c
    c = base(); rings(c, PURPLE, 6); rings(c, GRAY_L, 3.5)
    for a in range(0, 360, 90):
        c.px(int(8 + math.cos(math.radians(a)) * 5), int(8 + math.sin(math.radians(a)) * 5), PURPLE_L)
    c.px(8, 8, PURPLE_L)
    out['mod_collapse_gravitational'] = c
    c = base(); rings(c, RED, 6.5); rings(c, GRAY_L, 4); c.px(8, 8, RED_L)
    out['mod_collapse_echoing'] = c
    # Fundição: Ruptura Condutora (corte de cobre que leva carga ao relé) e Colapso Estabilizador (trava engrenagens)
    copper, copper_l = (196, 118, 64), (255, 190, 120)
    c = base(); slash(c, copper, copper_l, 0.9, 2); c.rect(11, 10, 3, 3, BLUE); c.px(12, 11, BLUE_L)
    out['mod_rupture_conductive'] = c
    c = base(); rings(c, GRAY, 6.5); c.rect(6, 6, 5, 5, GRAY_L); c.rect(7, 7, 3, 3, GRAY); c.px(2, 8, copper)
    c.px(13, 8, copper)
    out['mod_collapse_stabilizing'] = c
    return out


def gem(col, light, ring=None):
    c = base()
    if ring:
        rings(c, ring, 7)
    for y in range(4, 13):
        w = 4 - abs(y - 7) if y <= 7 else max(0, 4 - (y - 7))
        c.hline(8 - w, y, w * 2, col)
    c.px(7, 5, light)
    c.px(6, 6, light)
    return c


def enchants():
    return {
        'ench_persistent_fury': gem(RED, RED_L),
        'ench_arcane_reflex': gem(BLUE, BLUE_L),
        'ench_ancestral_fortitude': gem(GRAY, GRAY_L),
        'ench_abyss_harmony': gem(PURPLE, PURPLE_L, ring=GOLD),
        # 1.3: técnicas da Chrys (gema da frequência ligada à técnica, com anel que a distingue)
        'ench_cadence_echo': gem(GOLD, (255, 236, 170), ring=GRAY),
        'ench_exact_step': gem(BLUE, BLUE_L, ring=GOLD),
        'ench_exact_guard': gem(GRAY, GRAY_L, ring=GOLD),
        'ench_terrain_dominion': gem((90, 200, 220), (200, 245, 250), ring=BLUE),
        'ench_posture_breaker': gem(RED, RED_L, ring=GRAY),
        'ench_scene_attunement': gem((110, 200, 120), (200, 245, 200), ring=PURPLE),
    }


def build(writer):
    for key, c in mods().items():
        writer.save(key, 'items/resonance', c.outline().img)
    for key, c in enchants().items():
        writer.save(key, 'items/resonance', c.outline().img)
