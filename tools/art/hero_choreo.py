"""Coreografia dos golpes do herói por categoria (1.3, HeroPose.java), usada para o ângulo da arma em cada quadro.

Adaga estoca curto, martelo ergue e desce, alabarda varre longe, mangual gira, manoplas alternam as mãos, besta
recua. Ângulos em graus na tela (0 = direita, 90 = baixo), a partir da direção do golpe.
"""
import math


def ease(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


CATEGORIES = ['SWORD', 'GREATSWORD', 'DAGGER', 'DUAL_BLADES', 'SABER', 'AXE', 'HAMMER', 'SPEAR', 'SCYTHE', 'RAPIER',
              'HALBERD', 'FLAIL', 'GAUNTLETS', 'CROSSBOW']
GROUP = {'SWORD': 'one', 'SABER': 'one', 'DAGGER': 'one', 'RAPIER': 'one', 'AXE': 'one', 'FLAIL': 'one',
         'DUAL_BLADES': 'dual', 'GREATSWORD': 'heavy', 'HAMMER': 'heavy', 'HALBERD': 'heavy', 'SCYTHE': 'heavy',
         'SPEAR': 'heavy', 'GAUNTLETS': 'fist', 'CROSSBOW': 'bow'}
TWO_HANDED = {'GREATSWORD', 'HAMMER', 'HALBERD', 'SCYTHE', 'SPEAR', 'CROSSBOW'}


# ------------------------------------------------------------------ coreografia da 1.3 (HeroPose.java)
def _ease(t):
    return ease(t)


def jab(p):
    return _ease(p / 0.35) if p < 0.35 else 1 - 0.6 * _ease((p - 0.35) / 0.65)


def pose_windup(c, f, p):
    """(ângulo, distância, corpo dx, corpo dy) na preparação."""
    fx, fy = math.cos(math.radians(f)), math.sin(math.radians(f))
    p = _ease(p)
    if c == 'HAMMER':
        return f - 160 * p, 9 + 3 * p, -fx * 3 * p, -fy * 3 * p - 2 * p
    if c == 'GREATSWORD':
        return f - 120 * p, 10, -fx * 2 * p, -fy * 2 * p
    if c == 'AXE':
        return f - 130 * p, 9, -fx * 2 * p, -fy * 2 * p - p
    if c == 'HALBERD':
        return f + 150 * p, 11, -fx * 3 * p, -fy * 3 * p
    if c == 'FLAIL':
        return f + 360 * p * 1.5, 12 + 4 * p, 0, 0
    if c in ('SPEAR', 'RAPIER'):
        return f, 2 - 4 * p, -fx * 3 * p, -fy * 3 * p
    if c == 'CROSSBOW':
        return f, 6, -fx * p, -fy * p
    if c == 'SCYTHE':
        return f + 120 * p, 12, -fx * 2 * p, -fy * 2 * p
    return f - 60 * p, 8, -fx * p, -fy * p


def pose_strike(c, f, p, step=0, left=False):
    fx, fy = math.cos(math.radians(f)), math.sin(math.radians(f))
    impact = math.sin(math.pi * min(1, p * 1.4))
    side = 1 if step % 2 == 0 else -1
    if c == 'DAGGER':
        return f + side * 8, 4 + 12 * jab(p), fx * 3 * jab(p), fy * 3 * jab(p)
    if c == 'DUAL_BLADES':
        hand = -1 if left else 1
        return f + hand * (45 - 90 * _ease(p)), 9, fx * 2 * impact, fy * 2 * impact
    if c == 'GAUNTLETS':
        hand = -1 if left else 1
        return f + hand * 12, 3 + 11 * jab(p), fx * 3 * jab(p), fy * 3 * jab(p) - impact
    if c == 'RAPIER':
        return f, 4 + 16 * jab(p), fx * 4 * jab(p), fy * 4 * jab(p)
    if c == 'SPEAR':
        return f, 2 + 20 * jab(p), fx * 4 * jab(p), fy * 4 * jab(p)
    if c == 'CROSSBOW':
        return f - 8 * impact, 6 - 4 * impact, -fx * 2 * impact, -fy * 2 * impact
    if c == 'HAMMER':
        return f - 160 + 175 * _ease(min(1, p * 2.2)), 12, fx * 4 * impact, fy * 4 * impact + 2 * impact
    if c == 'AXE':
        return f - 130 + 150 * _ease(min(1, p * 2)), 11, fx * 3 * impact, fy * 3 * impact + impact
    if c == 'GREATSWORD':
        return f + side * (-110 + 220 * _ease(p)), 12, fx * 3 * impact, fy * 3 * impact
    if c == 'HALBERD':
        return f + 150 - 200 * _ease(p), 14 + 4 * impact, fx * 5 * impact, fy * 5 * impact
    if c == 'SCYTHE':
        return f + 120 - 240 * _ease(p), 14, fx * 2 * impact, fy * 2 * impact
    if c == 'FLAIL':
        return f + 540 + 720 * p, 16 + 2 * impact, 0, -impact
    if c == 'SABER':
        return f + side * (-80 + 140 * _ease(min(1, p * 1.3))), 10, fx * 3 * impact, fy * 3 * impact
    return f + side * (-70 + 140 * _ease(p)), 10, fx * 2 * impact, fy * 2 * impact   # SWORD


