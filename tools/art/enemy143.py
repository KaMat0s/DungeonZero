"""1.4.3 — folhas completas dos inimigos com o rig articulado aprovado na demonstração da 1.4.2.

A demonstração (tools/art/demo142.py) mostrou repouso, preparo, golpe, recuperação e morte de quatro criaturas e foi
aprovada para continuar. Aqui o mesmo rig (tools/art/rig142.py: boneco com hierarquia, RotSprite, corpo reconstruído
por trás das partes, rastro do golpe, mortes físicas) gera TODOS os estados que o jogo usa, na mesma estrutura das
folhas antigas (mesmos clipes, mesmas quantidades de quadros, mesmos eventos), para não mudar a lógica:

  idle, walk, run, windup(+_up/_down), attack(+_up/_down), recovery, hurt, stagger, posture, death, special
  (+ clipes extras dos chefes, quando houver).

Regras de sincronia (as mesmas do AnimationController):
  * a preparação é escolhida pelo progresso real do golpe: o último quadro (HITBOX_ON) é o pico, segurado e tremendo;
  * o quadro 0 do ataque (IMPACT) é o quadro do dano — é o contato (com o rastro do golpe vindo do pico);
  * o resto do ataque é acompanhamento e assentamento; a recuperação volta ao repouso.

Personalidade: cada criatura tem peso (0 = leve e rápida, 1 = pesada) que muda amplitude dos passos, balanço do
corpo, compressão nos contatos, atraso da cabeça/capa, tempo do repouso e o tamanho da reação ao dano.

Uso:  python3 enemy143.py [nomes...]      (sem nomes: todas as criaturas registradas)
      python3 enemy143.py --preview nome  (folha de contato em /tmp/enemy143_<nome>.png, sem gravar asset)
"""
import math
import os
import sys

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

import anim_fx
import rig142 as R

ROOT = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(ROOT, '..', '..', 'src', 'main', 'resources', 'assets', 'enemies')


def P(**kw):
    return kw


def merge(*poses):
    """Soma poses (deslocamentos e giros somam; escalas multiplicam)."""
    out = {}
    for pose in poses:
        for part, t in pose.items():
            d = dict(out.get(part, {}))
            for k, v in t.items():
                if k == 'z':
                    d[k] = v
                elif k in ('sx', 'sy'):
                    d[k] = d.get(k, 1.0) * v
                else:
                    d[k] = d.get(k, 0.0) + v
            out[part] = d
    return out


def clean_specks(img, min_px=4):
    """Remove pixels soltos (restos de recorte) longe do corpo: componentes com menos de min_px pixels."""
    a = (img[..., 3] > 0).astype(np.uint8)
    n, lab, stats, _ = cv2.connectedComponentsWithStats(a, connectivity=8)
    out = img.copy()
    for i in range(1, n):
        if stats[i, cv2.CC_STAT_AREA] < min_px:
            out[lab == i] = 0
    return out


def scale_pose(pose, f):
    out = {}
    for part, t in pose.items():
        d = {}
        for k, v in t.items():
            if k == 'z':
                d[k] = v
            elif k in ('sx', 'sy'):
                d[k] = 1 + (v - 1) * f
            else:
                d[k] = v * f
        out[part] = d
    return out


def cyc(keys, n):
    """n poses de um ciclo a partir de poses-chave (interpolação suave, volta ao começo)."""
    out = []
    m = len(keys)
    for i in range(n):
        t = i * m / n
        k = int(t)
        out.append(R.blend(keys[k % m], keys[(k + 1) % m], R.ease(t - k)))
    return out


class Creature:
    """Definição de uma criatura: rig, poses-chave e papéis das partes.

    roles: legs=(trás, frente) | arms=[partes que balançam ao andar] | head | trail=[capa, robe...] |
           weapon=[cadeia girada nas variantes para cima/baixo] | glow (parte que acende no preparo)
    keys:  windup=[w1, w2, w3] | contact | follow | smear=(parte, passos, cor) | slam (poeira no impacto)
           idle=[poses] | death=função(c) -> lista de imagens | special=[(pose, extra)] | special_hold
    """

    def __init__(self, key, biome, fx, rig, keys, roles, weight=0.5, props=None, flipx=False):
        self.key, self.biome, self.fx, self.rig = key, biome, fx, rig
        self.keys, self.roles, self.weight = keys, roles, weight
        self.props = props or self._old_props()
        self.floor_y = rig.pt + rig.h

    def _old_props(self):
        path = os.path.join(ASSETS, self.biome, 'anim', self.key + '.properties')
        props = {}
        for line in open(path, encoding='utf-8'):
            if '=' in line and not line.startswith('#'):
                k, v = line.strip().split('=', 1)
                props[k] = v
        return props

    # ------------------------------------------------------------------ estrutura antiga (contagens e eventos)
    def clip_spec(self, name):
        row, count, dur, mode, ev = (self.props['clip.' + name].split(';') + [''])[:5]
        return int(count), float(dur), mode, ev

    def clip_names(self):
        return self.props['clips'].split(',')

    # ------------------------------------------------------------------ desenho de um quadro
    def draw(self, pose, smear=None, glow=None, fx=None, fx_phase=0.0, hide=()):
        img = self.rig.frame(pose, glow=glow, hide=hide)
        img = clean_specks(img)
        if smear:
            img = self.arc(img, pose, *smear)
        img = self.rig.outline(img)
        if fx == 'slam':
            cx = self.rig.pl + self.rig.w / 2
            col = tuple(int(c) for c in self.rig.pal[len(self.rig.pal) // 2])
            img = R.dust(img, cx, self.floor_y - 1, int(14 + 18 * self.weight), self.rig.w * 0.75, col, seed=5,
                         phase=fx_phase)
        return img

    def arc(self, img, pose, part, prev, steps, color):
        """Rastro do golpe (1.4.3): só o contorno da ponta da parte em posições intermediárias do arco, pontilhado
        nas mais antigas — lê como um arco de movimento, sem blocos sólidos (a 1.4.2 preenchia a ponta inteira)."""
        rig = self.rig
        tip = rig._up((part, 'tip'), rig._tip_layer(part))
        out = img.copy()
        ys, xs = np.mgrid[0:rig.ch, 0:rig.cw]
        light = np.array(color, np.uint8)
        dark = (light.astype(np.int32) * 0.55).astype(np.uint8)
        n = max(2, steps + 1)
        for k in range(1, n + 1):
            f = k / (n + 1)
            g = rig._render(tip, rig.world(R.blend(prev, pose, f), part))[..., 3] > 0
            if not g.any():
                continue
            edge = g & ~(cv2.erode(g.astype(np.uint8), np.ones((3, 3), np.uint8)) > 0)
            if f < 0.5:
                edge &= ((xs + ys) % 2) == 0
            m = edge & (out[..., 3] == 0)
            out[m, :3] = light if f >= 0.5 else dark
            out[m, 3] = 255
        return out

    def glow(self, k):
        g = self.roles.get('glow')
        k = k * self.keys.get('glow_scale', 1.0)
        return {g: k} if g and k > 0 else None

    # ------------------------------------------------------------------ poses geradas
    def rest(self):
        return {}

    def idle(self, n):
        keys = self.keys.get('idle') or [{}]
        return [(p, None) for p in cyc(keys, n)]

    def gait(self, n, run=False):
        if self.keys.get('gait'):
            return [(p, None) for p in self.keys['gait'](self, n, run)]
        w = self.weight
        legs = self.roles.get('legs')
        arms = self.roles.get('arms', [])
        head = self.roles.get('head')
        trail = self.roles.get('trail', [])
        amp = (24 - 12 * w) * (1.3 if run else 1.0)
        bob = 1 + round(w + (0.6 if run else 0))
        lean = (7 if run else 2) * (1 - 0.5 * w)
        frames = []
        for i in range(n):
            ph = 2 * math.pi * i / n
            s, c = math.sin(ph), math.cos(ph)
            contact = abs(s)
            pose = {'root': dict(dy=round(bob * contact) - (2 if run and contact < 0.4 else 0),
                                 ang=lean + 1.5 * w * s, sy=1 - 0.035 * w * contact, sx=1 + 0.02 * w * contact)}
            if legs:
                pose[legs[0]] = dict(ang=amp * s)
                pose[legs[1]] = dict(ang=-amp * s)
            for k, (leg, off) in enumerate(self.roles.get('legs_multi', [])):
                pose[leg] = dict(ang=amp * 0.8 * math.sin(ph + off), dy=-round(max(0, math.sin(ph + off))))
            if self.roles.get('hover'):  # sem pernas: flutua (sobe e desce), sem impacto no chão
                pose['root'] = dict(dy=round(1.5 * math.sin(ph)) - 1, ang=lean * 0.6 + 1.5 * math.sin(ph - 0.5))
            for k, a in enumerate(arms):
                sign = -1 if k % 2 == 0 else 1
                pose[a] = dict(ang=sign * amp * 0.55 * s * (1 - 0.4 * w))
            if head:
                pose[head] = dict(ang=-lean * 0.5 + 2.5 * (1 - w) * math.sin(ph - 0.9), dy=round(0.6 * contact))
            for t in trail:
                pose[t] = dict(ang=(10 if run else 5) * (1 - 0.3 * w) + 5 * math.sin(ph - 1.3))
            for t in self.roles.get('carry', []):  # escudo, bloco: acompanha o passo com atraso (inércia)
                pose[t] = dict(dy=round(1.2 * abs(math.sin(ph - 0.8))), ang=1.5 * math.sin(ph - 0.8))
            extra = self.keys.get('gait_extra')
            if extra:
                pose = merge(pose, extra(ph, run))
            frames.append((pose, None))
        return frames

    def windup(self, n, variant=''):
        w1, w2, w3 = self.variant_poses(self.keys['windup'], variant)
        seq = [R.blend({}, w1, 0.55), w1, w2, w3]
        while len(seq) < n:
            seq.insert(-1, R.blend(seq[-2], w3, 0.5))
        seq = seq[:n]
        out = []
        for i, pose in enumerate(seq):
            heat = (i + 1) / n * 0.3
            if i == n - 1:  # pico segurado: tremor de 1 px (o golpe vai sair)
                pose = merge(pose, {'root': dict(dx=1)})
            out.append((pose, dict(glow=self.glow(heat))))
        return out

    def attack(self, n, variant=''):
        w3 = self.variant_poses(self.keys['windup'], variant)[-1]
        a2, a3 = self.variant_poses([self.keys['contact'], self.keys['follow']], variant)
        part, steps, color = self.keys['smear']
        slam = self.keys.get('slam')
        out = [(a2, dict(smear=(part, w3, steps, color), fx='slam' if slam else None, fx_phase=0.25,
                         glow=self.glow(0.22))),
               (a3, dict(smear=(part, a2, max(1, steps - 1), color), fx='slam' if slam else None, fx_phase=0.6,
                         glow=self.glow(0.12)))]
        settle = [0.12, 0.28, 0.42, 0.55, 0.65, 0.72]
        k = 0
        while len(out) < n:
            out.append((R.blend(a3, {}, settle[min(k, len(settle) - 1)]), dict(glow=self.glow(0.05))))
            k += 1
        return out[:n]

    def recovery(self, n):
        a3 = self.keys['follow']
        return [(R.blend(a3, {}, 0.6 + 0.4 * (i + 1) / n), None) for i in range(n)]

    def hurt(self, n):
        w = self.weight
        head = self.roles.get('head')
        arms = self.roles.get('arms', [])
        k0 = P(root=dict(ang=-(10 - 6 * w), dx=-(3 - 2 * w), sy=1 - 0.05 * (1 - w), sx=1 + 0.03))
        if head:
            k0[head] = dict(ang=-12 * (1 - 0.5 * w), dx=-1)
        for i, a in enumerate(arms):
            k0[a] = dict(ang=(18 if i % 2 == 0 else -14) * (1 - 0.4 * w))
        for t in self.roles.get('trail', []):
            k0[t] = dict(ang=12)
        fr = [1.0, 0.55, 0.2, 0.05]
        return [(scale_pose(k0, fr[i]), None) for i in range(n)]

    def stagger(self, n):
        w = self.weight
        head = self.roles.get('head')
        arms = self.roles.get('arms', [])
        out = []
        for i in range(n):
            ph = 2 * math.pi * i / n
            pose = P(root=dict(ang=4 * math.sin(ph), dy=1 + round(0.5 + 0.5 * math.sin(2 * ph)), sy=0.96))
            if head:
                pose[head] = dict(ang=10 + 8 * math.sin(ph + 0.8), dy=1)
            for k, a in enumerate(arms):
                pose[a] = dict(ang=(28 if k % 2 == 0 else -22) * (1 - 0.3 * w) + 4 * math.sin(ph + k))
            legs = self.roles.get('legs')
            if legs:
                pose[legs[0]] = dict(ang=-6)
                pose[legs[1]] = dict(ang=8)
            out.append((pose, None))
        return out

    def posture(self, n):
        st = self.stagger(6)[0][0]
        jolt = merge(scale_pose(self.hurt(1)[0][0], 1.5), P(root=dict(sy=0.9, sx=1.08, dy=2)))
        seq = [jolt, merge(jolt, P(root=dict(dx=-1, ang=-3))), R.blend(jolt, st, 0.4), R.blend(jolt, st, 0.75), st]
        return [(seq[min(i, 4)], None) for i in range(n)]

    def special(self, n):
        sp = self.keys.get('special')
        if sp is None:
            # pose característica: o preparo pela metade, segurado (aviso/guarda)
            w1, w2, _ = self.keys['windup']
            sp = [R.blend({}, w1, 0.5), w1, w2, w2, R.blend(w2, {}, 0.4), R.blend(w2, {}, 0.8)]
        return [(sp[min(i * len(sp) // n, len(sp) - 1)], None) for i in range(n)]

    def variant_poses(self, poses, variant):
        if not variant:
            return list(poses)
        chain = self.roles.get('weapon', [])
        off = -28 if variant == 'up' else 24
        lean = P(root=dict(ang=-4 if variant == 'up' else 3, dy=-1 if variant == 'up' else 1))
        out = []
        for p in poses:
            add = {chain[0]: dict(ang=off)} if chain else {}
            out.append(merge(p, add, lean))
        return out

    # ------------------------------------------------------------------ folha
    def render_clip(self, name):
        n, dur, mode, ev = self.clip_spec(name)
        base, _, variant = name.partition('_')
        gen = {
            'idle': lambda: self.idle(n),
            'walk': lambda: self.gait(n),
            'run': lambda: self.gait(n, run=True),
            'windup': lambda: self.windup(n, variant),
            'attack': lambda: self.attack(n, variant),
            'recovery': lambda: self.recovery(n),
            'hurt': lambda: self.hurt(n),
            'stagger': lambda: self.stagger(n),
            'posture': lambda: self.posture(n),
            'special': lambda: self.special(n),
        }
        if name in self.keys.get('extra', {}) and name != 'death':
            res = self.keys['extra'][name](self, n)
            frames = [r if isinstance(r, np.ndarray) else self.draw(r[0], **(r[1] or {})) for r in res]
        elif base == 'death':
            frames = self.keys['death'](self, n)
        elif base in gen and (variant in ('', 'up', 'down')):
            frames = [self.draw(p, **(o or {})) for p, o in gen[base]()]
        elif name in self.keys.get('extra', {}):
            res = self.keys['extra'][name](self, n)
            frames = [r if isinstance(r, np.ndarray) else self.draw(r[0], **(r[1] or {})) for r in res]
        else:
            raise KeyError(f'{self.key}: clipe sem gerador: {name}')
        out = []
        for i, img in enumerate(frames):
            out.append(anim_fx.decorate(self.fx, base, i, len(frames), img))
        dur = self.keys.get('durations', {}).get(name, dur)
        return out, dur, mode, ev

    def build(self, write=True):
        names = self.clip_names()
        rows = [(nm,) + self.render_clip(nm) for nm in names]
        cols = max(len(r[1]) for r in rows)
        cw, ch = self.rig.cw, self.rig.ch
        sheet = np.zeros((ch * len(rows), cw * cols, 4), np.uint8)
        meta = [f'cell={cw}x{ch}', f'anchor={self.rig.pl + self.rig.w // 2},{self.rig.pt + self.rig.h}',
                f'source={self.rig.w}x{self.rig.h}', 'clips=' + ','.join(names)]
        for r, (nm, frames, dur, mode, ev) in enumerate(rows):
            for c, img in enumerate(frames):
                sheet[r * ch:(r + 1) * ch, c * cw:(c + 1) * cw] = img
            meta.append(f'clip.{nm}={r};{len(frames)};{dur};{mode};{ev}')
        if write:
            base = os.path.join(ASSETS, self.biome, 'anim', self.key)
            Image.fromarray(sheet, 'RGBA').save(base + '.png')
            with open(base + '.properties', 'w', encoding='utf-8') as fh:
                fh.write(f'# Gerado por tools/art/enemy143.py (rig articulado aprovado na 1.4.2) a partir de '
                         f'{os.path.basename(self.src_path)}\n')
                fh.write('\n'.join(meta) + '\n')
        return rows, sheet, meta


# ================================================================================================================
# Mortes
# ================================================================================================================

def death_poses_fade(poses, fade_from):
    """Poses da morte + desvanecimento no fim (o último quadro fica vazio)."""

    def make(c, n):
        imgs = [c.draw(p) for p in poses]
        keep = imgs[:fade_from]
        last = imgs[min(len(imgs) - 1, fade_from + 2)]
        tail = n - len(keep) - 1
        for k in range(tail):
            keep.append(R.fade(last, (k + 1) / (tail + 1)))
        keep.append(np.zeros_like(last))
        return keep[:n]
    return make


def death_shatter(poses, seed=11, cols=4, rows=3):
    """Poses da queda + a criatura se parte em blocos que caem e assentam; o último quadro fica vazio."""

    def make(c, n):
        imgs = [c.draw(p) for p in poses]
        k = min(3, len(imgs))
        picked = [imgs[round(i * (len(imgs) - 1) / max(1, k - 1))] for i in range(k)]
        pieces = R.shatter(imgs[-1], c.floor_y, 16, seed=seed, cols=cols, rows=rows, kick=0.8 + 0.4 * c.weight)
        rest = n - k - 1
        idx = [round(1 + i * 14 / max(1, rest - 1)) for i in range(rest)]
        out = picked + [pieces[i] for i in idx]
        out[-1] = R.fade(out[-1], 0.45)
        out.append(np.zeros_like(imgs[0]))
        return out[:n]
    return make


# ================================================================================================================
# Criaturas aprovadas na demonstração (poses-chave da demonstração, sem mudança)
# ================================================================================================================

import demo142 as D  # noqa: E402


def _demo(fn):
    rig, clips, opts = fn()
    w = clips['windup']
    a = clips['attack']
    return rig, clips, [x[0] for x in w], a


def skeleton():
    rig, clips, (w1, w2, w3), a = _demo(D.skeleton)
    keys = dict(windup=[w1, w2, w3], contact=a[1][0], follow=a[2][0], smear=('blade', 3, (196, 120, 255)),
                idle=[x[0] for x in clips['idle']],
                death=death_poses_fade([x[0] for x in clips['death']], 7),
                durations={'idle': 0.14},
                # especial: postura de ameaça — abaixa o corpo, lâmina para trás, crânio à frente (agressivo)
                special=[P(root=dict(dy=1, ang=6), blade=dict(ang=-30), skull=dict(ang=8, dx=1), arm=dict(ang=-10)),
                         P(root=dict(dy=2, ang=9, sy=0.95), blade=dict(ang=-60), skull=dict(ang=12, dx=2),
                           arm=dict(ang=-20), cape=dict(ang=10)),
                         P(root=dict(dy=2, ang=10, sy=0.94), blade=dict(ang=-70), skull=dict(ang=14, dx=2),
                           arm=dict(ang=-24), cape=dict(ang=14)),
                         P(root=dict(dy=1, ang=5), blade=dict(ang=-35), skull=dict(ang=6))])
    roles = dict(legs=('leg_b', 'leg_f'), arms=['arm'], head='skull', trail=['cape'], weapon=['blade'])
    c = Creature('skeleton', 'caverns', 'skeleton', rig, keys, roles, weight=0.15)
    c.src_path = 'cav_skeleton_0.png'
    return c


def golem():
    rig, clips, (w1, w2, w3), a = _demo(D.golem)
    death = [x[0] for x in clips['death']]
    keys = dict(windup=[w1, w2, w3], contact=a[1][0], follow=a[2][0], smear=('arm_l', 2, (150, 120, 170)),
                slam=True, idle=[x[0] for x in clips['idle']], death=death_shatter(death, seed=11),
                durations={'idle': 0.22}, glow_scale=0.4,
                # especial (pisão do grupo): ergue um braço e bate no próprio peito/chão
                special=[P(root=dict(dy=-1, sy=1.03), sh_r=dict(ang=-40, dy=-2), arm_r=dict(ang=-30)),
                         P(root=dict(dy=-2, sy=1.05), sh_r=dict(ang=-75, dy=-3), arm_r=dict(ang=-45)),
                         P(root=dict(dy=2, sy=0.9, sx=1.06), sh_r=dict(ang=10, dy=3), arm_r=dict(ang=6, dy=2)),
                         P(root=dict(dy=1, sy=0.95), sh_r=dict(ang=6, dy=2)),
                         P(root=dict(dy=0))])
    roles = dict(legs=None, arms=['sh_l', 'sh_r'], head=None, trail=[], weapon=[], glow='core')

    def gait_extra(ph, run):
        # sem pernas separadas na arte: o peso passa de um lado ao outro (corpo inclina e afunda no apoio), os
        # ombros rolam em oposição e os punhos balançam pesados, com atraso; o bloco das pernas avança e sobe
        s = math.sin(ph)
        lag = math.sin(ph - 0.7)
        k = 1.4 if run else 1.0
        return P(root=dict(ang=3.0 * s * k, dy=round(1.5 * abs(s))), legs=dict(dy=-round(2 * abs(math.cos(ph))),
                                                                              dx=1.5 * s, ang=-3 * s),
                 sh_l=dict(ang=-9 * s * k, dy=round(abs(s))), sh_r=dict(ang=9 * s * k, dy=round(abs(s))),
                 arm_l=dict(ang=-10 * lag * k), arm_r=dict(ang=10 * lag * k))
    keys['gait_extra'] = gait_extra
    c = Creature('golem', 'caverns', 'golem', rig, keys, roles, weight=0.95)
    c.src_path = 'cav_golem_0.png'
    return c


def warden():
    rig, clips, (w1, w2, w3), a = _demo(D.warden)
    keys = dict(windup=[w1, w2, w3], contact=a[1][0], follow=a[2][0], smear=('sword', 3, (220, 210, 190)),
                idle=[x[0] for x in clips['idle']],
                death=death_poses_fade([x[0] for x in clips['death']], 7),
                durations={'idle': 0.18},
                # especial (guarda): escudo à frente e firme, corpo baixo atrás dele, espada recolhida
                special=[P(root=dict(dy=1), shield=dict(dx=2, ang=-2), upper=dict(ang=-15)),
                         P(root=dict(dy=2, sy=0.97), shield=dict(dx=3, ang=-4), upper=dict(ang=-25), helm=dict(dx=1, dy=1)),
                         P(root=dict(dy=2, sy=0.96), shield=dict(dx=4, ang=-4), upper=dict(ang=-28), helm=dict(dx=1, dy=1),
                           leg_f=dict(ang=6), leg_b=dict(ang=-6)),
                         P(root=dict(dy=2, sy=0.96), shield=dict(dx=4, ang=-4), upper=dict(ang=-28), helm=dict(dx=1, dy=1),
                           leg_f=dict(ang=6), leg_b=dict(ang=-6)),
                         P(root=dict(dy=1), shield=dict(dx=2, ang=-2), upper=dict(ang=-12)),
                         P(root=dict(dy=0))])
    roles = dict(legs=('leg_b', 'leg_f'), arms=['upper'], head='helm', trail=[], weapon=['upper'], carry=['shield'])
    c = Creature('fdy_warden', 'foundry', 'warden', rig, keys, roles, weight=0.6)
    c.src_path = 'fdy_warden_0.png'
    return c


def presser():
    rig, clips, (w1, w2, w3), a = _demo(D.presser)
    death = [x[0] for x in clips['death']]
    keys = dict(windup=[w1, w2, w3], contact=a[1][0], follow=a[2][0], smear=('press_l', 2, (200, 140, 80)),
                slam=True, idle=[x[0] for x in clips['idle']], death=death_shatter(death, seed=13, cols=4, rows=4),
                durations={'idle': 0.2},
                # especial (escora, 8 quadros): blocos cruzados à frente do corpo, pés abertos, segura a pressão
                special=[P(root=dict(dy=1), upper_l=dict(ang=-30), upper_r=dict(ang=30)),
                         P(root=dict(dy=2, sy=0.96), upper_l=dict(ang=-55), upper_r=dict(ang=55), press_l=dict(ang=-20),
                           press_r=dict(ang=20)),
                         P(root=dict(dy=3, sy=0.93, sx=1.04), upper_l=dict(ang=-70), upper_r=dict(ang=70),
                           press_l=dict(ang=-30, dx=4), press_r=dict(ang=30, dx=-4), leg_l=dict(ang=8),
                           leg_r=dict(ang=-8)),
                         P(root=dict(dy=3, sy=0.93, sx=1.04), upper_l=dict(ang=-70), upper_r=dict(ang=70),
                           press_l=dict(ang=-30, dx=4), press_r=dict(ang=30, dx=-4), leg_l=dict(ang=8),
                           leg_r=dict(ang=-8)),
                         P(root=dict(dy=3, sy=0.94, sx=1.03), upper_l=dict(ang=-68), upper_r=dict(ang=68),
                           press_l=dict(ang=-28, dx=4), press_r=dict(ang=28, dx=-4)),
                         P(root=dict(dy=2, sy=0.96), upper_l=dict(ang=-45), upper_r=dict(ang=45)),
                         P(root=dict(dy=1), upper_l=dict(ang=-20), upper_r=dict(ang=20)),
                         P(root=dict(dy=0))])
    roles = dict(legs=('leg_l', 'leg_r'), arms=['upper_l', 'upper_r'], head='head', trail=[],
                 weapon=['upper_l', 'upper_r'], glow='grille')

    def variant(poses, v):
        return poses
    c = Creature('fdy_presser', 'foundry', 'presser', rig, keys, roles, weight=1.0)
    c.src_path = 'fdy_presser_0.png'
    return c




# ================================================================================================================
# Demais criaturas (1.4.3): mesma metodologia; partes, poses-chave e personalidade próprias de cada uma
# ================================================================================================================

def fall(roles, n=8, back=True, k=1.0, extra=None):
    """Queda genérica: o corpo tomba (para trás ou de frente), a cabeça pende, os braços soltam e a arma cai."""
    out = []
    head, arms, legs = roles.get('head'), roles.get('arms', []), roles.get('legs')
    weapon = roles.get('drop')
    sgn = -1 if back else 1
    for i in range(n):
        f = R.ease(min(1.0, i / (n * 0.6)))
        g = R.ease(max(0.0, min(1.0, (i - n * 0.35) / (n * 0.5))))
        pose = P(root=dict(ang=sgn * (8 * f + 62 * g) * k, dy=3 * f + 5 * g, dx=sgn * 2 * g, sy=1 - 0.1 * f))
        if head:
            pose[head] = dict(ang=sgn * 18 * f, dy=f)
        for j, a in enumerate(arms):
            pose[a] = dict(ang=(30 if j % 2 == 0 else -20) * f, dy=2 * f)
        if legs:
            pose[legs[0]] = dict(ang=-25 * f)
            pose[legs[1]] = dict(ang=20 * f)
        if weapon:
            pose[weapon] = dict(ang=sgn * -50 * g, dx=-sgn * 4 * g, dy=5 * g)
        if extra:
            pose = merge(pose, extra(f, g))
        out.append(pose)
    return out


def _make(key, biome, fx, src, parts, pad, keys, roles, weight):
    rig = R.Rig(os.path.join(ASSETS, biome, src), parts, pad=pad)
    c = Creature(key, biome, fx, rig, keys, roles, weight=weight)
    c.src_path = src
    return c


def breath(*poses):
    return [{}] + list(poses) + [R.blend(poses[-1], {}, 0.5)]


# ---------------------------------------------------------------- Cavernas
def slime():
    parts = [dict(name='dome', poly=[(3, 0), (33, 0), (33, 15), (3, 15)], pivot=(18, 15), z=1, fill=False)]

    def gait(c, n, run):
        out = []
        for i in range(n):
            ph = i / n
            up = math.sin(ph * math.pi)  # um pulo por ciclo: amassa, estica no ar, amassa ao cair
            if ph < 0.15 or ph > 0.85:
                pose = P(root=dict(sy=0.84, sx=1.14), dome=dict(dy=1))
            else:
                pose = P(root=dict(dy=-round((5 if run else 3) * up), sy=1 + 0.12 * up, sx=1 - 0.08 * up,
                                   ang=4 * (0.5 - ph)), dome=dict(dx=-round(2 * up), dy=-round(up)))
            out.append(pose)
        return out
    keys = dict(windup=[P(root=dict(sy=1.08, sx=0.94, ang=-3), dome=dict(dx=-1)),
                        P(root=dict(sy=1.16, sx=0.88, ang=-7, dx=-1), dome=dict(dx=-2, dy=-1)),
                        P(root=dict(sy=1.22, sx=0.84, ang=-10, dx=-2), dome=dict(dx=-3, dy=-2))],
                contact=P(root=dict(dx=8, sy=0.76, sx=1.28, ang=6), dome=dict(dx=3, dy=1)),
                follow=P(root=dict(dx=6, sy=0.86, sx=1.14, ang=3), dome=dict(dx=2)),
                smear=('dome', 2, (196, 140, 255)), gait=gait,
                idle=breath(P(root=dict(sy=0.95, sx=1.05), dome=dict(dy=1)), P(root=dict(sy=1.04, sx=0.97), dome=dict(dy=-1))),
                death=death_poses_fade([P(root=dict(sy=0.8, sx=1.15)), P(root=dict(sy=0.62, sx=1.3), dome=dict(dy=2)),
                                        P(root=dict(sy=0.48, sx=1.45), dome=dict(dy=4)),
                                        P(root=dict(sy=0.4, sx=1.55), dome=dict(dy=5)),
                                        P(root=dict(sy=0.36, sx=1.6), dome=dict(dy=6))] * 2, 5),
                durations={'idle': 0.15}, glow_scale=0.3)
    roles = dict(legs=None, head=None, trail=[], weapon=[], glow='dome')
    return _make('slime', 'caverns', 'slime', 'cav_slime_0.png', parts, (26, 26, 26, 12), keys, roles, 0.4)


def bug():
    parts = [dict(name='legs_l', poly=[(0, 13), (11, 13), (11, 26), (0, 26)], pivot=(8, 16), z=-1),
             dict(name='legs_r', poly=[(22, 13), (33, 13), (33, 26), (22, 26)], pivot=(24, 16), z=1),
             dict(name='crystals', poly=[(6, 0), (28, 0), (28, 12), (6, 12)], pivot=(17, 12), z=2)]
    keys = dict(windup=[P(root=dict(sy=0.94, sx=1.04, dy=1), legs_l=dict(ang=-10), legs_r=dict(ang=10), crystals=dict(ang=-4)),
                        P(root=dict(sy=0.88, sx=1.07, dy=2, dx=-1, ang=-4), legs_l=dict(ang=-18), legs_r=dict(ang=18),
                          crystals=dict(ang=-8)),
                        P(root=dict(sy=0.84, sx=1.08, dy=2, dx=-2, ang=-7), legs_l=dict(ang=-24), legs_r=dict(ang=24),
                          crystals=dict(ang=-12, dy=1))],
                contact=P(root=dict(dx=8, dy=-3, ang=10, sx=1.06, sy=0.98), legs_l=dict(ang=24), legs_r=dict(ang=-30),
                          crystals=dict(ang=8)),
                follow=P(root=dict(dx=6, dy=0, ang=4), legs_l=dict(ang=10), legs_r=dict(ang=-12), crystals=dict(ang=4)),
                smear=('crystals', 2, (210, 160, 255)),
                idle=breath(P(root=dict(sy=0.97), legs_l=dict(ang=-4), legs_r=dict(ang=4)),
                            P(root=dict(sy=1.02), legs_l=dict(ang=3), legs_r=dict(ang=-3), crystals=dict(ang=-2))),
                death=death_shatter([P(root=dict(dy=1, ang=-6), legs_l=dict(ang=30), legs_r=dict(ang=-30)),
                                     P(root=dict(dy=2, ang=-10, sy=0.9), legs_l=dict(ang=50), legs_r=dict(ang=-50))],
                                    seed=21, cols=3, rows=2),
                durations={'idle': 0.12}, glow_scale=0.35)
    roles = dict(legs=None, legs_multi=[('legs_l', 0.0), ('legs_r', math.pi)], head=None, trail=[], weapon=['crystals'],
                 glow='crystals')
    return _make('bug', 'caverns', 'bug', 'cav_bug_0.png', parts, (26, 30, 26, 12), keys, roles, 0.1)


def goblin():
    parts = [dict(name='leg_b', poly=[(6, 29), (18, 29), (18, 38), (6, 38)], pivot=(13, 29), z=-1),
             dict(name='leg_f', poly=[(18, 29), (31, 29), (31, 38), (18, 38)], pivot=(23, 29), z=1),
             dict(name='arm', poly=[(21, 15), (34, 15), (34, 27), (21, 27)], pivot=(23, 18), z=2),
             dict(name='bow', poly=[(33, 0), (45, 0), (45, 38), (33, 38)], pivot=(36, 21), parent='arm', z=3),
             dict(name='head', poly=[(5, 2), (32, 2), (32, 15), (5, 15)], pivot=(19, 15), z=4)]
    keys = dict(windup=[P(root=dict(ang=-2), arm=dict(ang=-4), bow=dict(ang=-4, dx=-1), head=dict(ang=-2)),
                        P(root=dict(ang=-5, dx=-1), arm=dict(ang=-8, dx=-1), bow=dict(ang=-10, dx=-2, sx=0.94),
                          head=dict(ang=-4), leg_f=dict(ang=6)),
                        P(root=dict(ang=-7, dx=-2), arm=dict(ang=-10, dx=-2), bow=dict(ang=-14, dx=-3, sx=0.9),
                          head=dict(ang=-6, dx=-1), leg_f=dict(ang=10), leg_b=dict(ang=-4))],
                contact=P(root=dict(ang=3, dx=1), arm=dict(ang=4, dx=1), bow=dict(ang=4, dx=2), head=dict(ang=2)),
                follow=P(root=dict(ang=-2, dx=-1), arm=dict(ang=-2), bow=dict(ang=-3), head=dict(ang=-1)),
                smear=('bow', 1, (200, 170, 150)),
                idle=breath(P(root=dict(dy=1), head=dict(ang=-3), bow=dict(ang=2)),
                            P(root=dict(dy=0), head=dict(ang=2, dx=1), arm=dict(ang=-2))),
                durations={'idle': 0.13},
                # especial: recuo ágil depois do disparo (salto para trás)
                special=[P(root=dict(dy=1, sy=0.92)), P(root=dict(dx=-4, dy=-4, ang=-10), leg_f=dict(ang=20), leg_b=dict(ang=-20)),
                         P(root=dict(dx=-6, dy=-2, ang=-6), leg_f=dict(ang=12)), P(root=dict(dx=-6, dy=1, sy=0.92))])
    roles = dict(legs=('leg_b', 'leg_f'), arms=['arm'], head='head', trail=[], weapon=['arm'], drop='bow')
    keys['death'] = death_poses_fade(fall(roles, 8, back=True), 6)
    return _make('goblin', 'caverns', 'goblin', 'cav_goblin_0.png', parts, (24, 30, 24, 12), keys, roles, 0.2)


def crawler():
    parts = [dict(name='legs_l', poly=[(0, 15), (15, 15), (15, 34), (0, 34)], pivot=(13, 18), z=-1),
             dict(name='legs_m', poly=[(15, 25), (37, 25), (37, 34), (15, 34)], pivot=(26, 25), z=1),
             dict(name='legs_r', poly=[(37, 15), (52, 15), (52, 34), (37, 34)], pivot=(39, 18), z=-1),
             dict(name='crystals', poly=[(8, 0), (40, 0), (40, 14), (8, 14)], pivot=(24, 14), z=2)]
    keys = dict(windup=[P(root=dict(sy=0.94, dy=1), legs_l=dict(ang=-8), legs_r=dict(ang=8), crystals=dict(ang=-3)),
                        P(root=dict(sy=0.88, sx=1.05, dy=2, dx=-2, ang=-3), legs_l=dict(ang=-16), legs_r=dict(ang=16),
                          legs_m=dict(dy=-1), crystals=dict(ang=-6)),
                        P(root=dict(sy=0.84, sx=1.07, dy=3, dx=-3, ang=-5), legs_l=dict(ang=-22), legs_r=dict(ang=22),
                          legs_m=dict(dy=-1), crystals=dict(ang=-9, dy=1))],
                contact=P(root=dict(dx=10, dy=-3, ang=8, sx=1.05), legs_l=dict(ang=22), legs_r=dict(ang=-26),
                          legs_m=dict(ang=10), crystals=dict(ang=6)),
                follow=P(root=dict(dx=8, dy=0, ang=3), legs_l=dict(ang=8), legs_r=dict(ang=-10), crystals=dict(ang=2)),
                smear=('crystals', 2, (210, 160, 255)),
                idle=breath(P(root=dict(sy=0.97), legs_l=dict(ang=-3), legs_r=dict(ang=3)),
                            P(root=dict(sy=1.02), crystals=dict(ang=-2), legs_m=dict(dy=-1))),
                death=death_shatter([P(root=dict(dy=2, ang=-5), legs_l=dict(ang=35), legs_r=dict(ang=-35)),
                                     P(root=dict(dy=3, sy=0.86), legs_l=dict(ang=55), legs_r=dict(ang=-55), legs_m=dict(dy=2))],
                                    seed=23, cols=4, rows=2),
                durations={'idle': 0.15}, glow_scale=0.35)
    roles = dict(legs=None, legs_multi=[('legs_l', 0.0), ('legs_r', math.pi), ('legs_m', math.pi / 2)], head=None,
                 trail=[], weapon=['crystals'], glow='crystals')
    return _make('crawler', 'caverns', 'crawler', 'cav_crawler_0.png', parts, (28, 30, 28, 12), keys, roles, 0.35)


def knight():
    parts = [dict(name='leg_b', poly=[(14, 47), (30, 47), (30, 58), (14, 58)], pivot=(22, 47), z=-1),
             dict(name='leg_f', poly=[(30, 47), (46, 47), (46, 58), (30, 58)], pivot=(37, 47), z=1),
             dict(name='cape', poly=[(43, 24), (66, 24), (66, 42), (45, 42)], pivot=(44, 26), z=-2),
             dict(name='arm', poly=[(24, 28), (38, 28), (40, 45), (26, 46)], pivot=(28, 30), z=3),
             dict(name='sword', poly=[(36, 37), (44, 36), (70, 52), (70, 58), (58, 58), (36, 46)], pivot=(37, 40),
                  parent='arm', z=4),
             dict(name='shield', poly=[(0, 15), (16, 15), (16, 52), (0, 52)], pivot=(13, 30), z=5),
             dict(name='head', poly=[(17, 0), (37, 0), (37, 24), (17, 24)], pivot=(27, 24), z=2)]
    w1 = P(root=dict(ang=-3, dx=-1), arm=dict(ang=-45), sword=dict(ang=-10), head=dict(ang=-3), shield=dict(dx=1))
    w2 = P(root=dict(ang=-6, dx=-2), arm=dict(ang=-95, dy=-2), sword=dict(ang=-20), head=dict(ang=-5),
           shield=dict(dx=2), cape=dict(ang=8), leg_f=dict(ang=-6))
    w3 = P(root=dict(ang=-8, dx=-3, dy=-1), arm=dict(ang=-120, dy=-3), sword=dict(ang=-25), head=dict(ang=-7),
           shield=dict(dx=2, ang=-3), cape=dict(ang=12), leg_f=dict(ang=-10))
    contact = P(root=dict(ang=7, dx=4, sy=0.97), arm=dict(ang=10, dy=1), sword=dict(ang=18), head=dict(ang=5),
                shield=dict(dx=-1, ang=4), cape=dict(ang=-6), leg_f=dict(ang=14, dx=3), leg_b=dict(ang=-6))
    follow = P(root=dict(ang=8, dx=4, sy=0.98), arm=dict(ang=22, dy=1), sword=dict(ang=28), head=dict(ang=5),
               shield=dict(dx=-1, ang=4), cape=dict(ang=-10), leg_f=dict(ang=14, dx=3), leg_b=dict(ang=-6))
    keys = dict(windup=[w1, w2, w3], contact=contact, follow=follow, smear=('sword', 3, (210, 150, 255)),
                idle=breath(P(root=dict(dy=0), cape=dict(ang=3), head=dict(ang=-1)),
                            P(root=dict(dy=1, sy=0.99), cape=dict(ang=5), head=dict(ang=-2), arm=dict(ang=-3))),
                durations={'idle': 0.18},
                # especial (guarda): escudo à frente, corpo baixo, espada recolhida
                special=[P(root=dict(dy=1), shield=dict(dx=3, ang=-3), arm=dict(ang=-15)),
                         P(root=dict(dy=2, sy=0.97), shield=dict(dx=5, ang=-5), arm=dict(ang=-25), head=dict(dx=1, dy=1)),
                         P(root=dict(dy=2, sy=0.96), shield=dict(dx=6, ang=-5), arm=dict(ang=-28), head=dict(dx=1, dy=1)),
                         P(root=dict(dy=2, sy=0.96), shield=dict(dx=6, ang=-5), arm=dict(ang=-28), head=dict(dx=1, dy=1)),
                         P(root=dict(dy=1), shield=dict(dx=3, ang=-2), arm=dict(ang=-12)), {}])
    roles = dict(legs=('leg_b', 'leg_f'), arms=['arm'], head='head', trail=['cape'], weapon=['arm'], carry=['shield'],
                 drop='sword')
    keys['death'] = death_poses_fade(fall(roles, 9, back=True, extra=lambda f, g: P(shield=dict(dx=-3 * g, dy=6 * g, ang=-30 * g))), 7)
    return _make('knight', 'caverns', 'knight', 'cav_knight_0.png', parts, (30, 36, 30, 14), keys, roles, 0.7)


def caster():
    parts = [dict(name='robe', poly=[(8, 40), (46, 40), (46, 56), (8, 56)], pivot=(27, 40), z=-1, fill=False),
             dict(name='hand', poly=[(0, 21), (12, 21), (12, 35), (0, 35)], pivot=(11, 25), z=2),
             dict(name='staff', poly=[(42, 0), (60, 0), (60, 19), (52, 19), (53, 56), (46, 56), (46, 19), (42, 19)],
                  pivot=(49, 36), z=3),
             dict(name='orb', poly=[(43, 0), (60, 0), (60, 18), (43, 18)], pivot=(52, 9), parent='staff', z=4),
             dict(name='hood', poly=[(22, 5), (42, 5), (42, 21), (22, 21)], pivot=(32, 21), z=2)]
    keys = dict(windup=[P(root=dict(dy=-1), staff=dict(ang=-8, dy=-2), hand=dict(ang=-12), hood=dict(ang=-2)),
                        P(root=dict(dy=-2, ang=-3), staff=dict(ang=-16, dy=-4), hand=dict(ang=-26, dy=-1), hood=dict(ang=-4),
                          robe=dict(ang=3)),
                        P(root=dict(dy=-3, ang=-4), staff=dict(ang=-22, dy=-6), hand=dict(ang=-36, dy=-2), hood=dict(ang=-6),
                          robe=dict(ang=5))],
                contact=P(root=dict(dy=-1, ang=4, dx=2), staff=dict(ang=22, dx=3), hand=dict(ang=10), hood=dict(ang=4),
                          robe=dict(ang=-4)),
                follow=P(root=dict(dy=-1, ang=3, dx=2), staff=dict(ang=16, dx=2), hand=dict(ang=6), hood=dict(ang=3),
                         robe=dict(ang=-3)),
                smear=('staff', 2, (220, 170, 255)),
                idle=breath(P(root=dict(dy=-1), robe=dict(ang=2), staff=dict(ang=-2), hand=dict(ang=-6)),
                            P(root=dict(dy=-2), robe=dict(ang=-2), staff=dict(ang=1), hand=dict(ang=4))),
                durations={'idle': 0.16})
    roles = dict(legs=None, hover=True, arms=['hand'], head='hood', trail=['robe'], weapon=['staff'], glow='orb',
                 drop='staff')
    keys['death'] = death_poses_fade(fall(roles, 8, back=True, k=0.6,
                                          extra=lambda f, g: P(root=dict(sy=1 - 0.35 * g), robe=dict(sy=1 - 0.3 * g))), 5)
    return _make('caster', 'caverns', 'caster', 'cav_caster_0.png', parts, (26, 34, 26, 12), keys, roles, 0.2)


def stalker():
    parts = [dict(name='leg_b', poly=[(14, 30), (30, 30), (30, 42), (14, 42)], pivot=(22, 30), z=-1),
             dict(name='leg_f', poly=[(30, 30), (48, 30), (48, 42), (30, 42)], pivot=(38, 30), z=1),
             dict(name='claw_b', poly=[(0, 18), (16, 18), (16, 40), (0, 40)], pivot=(14, 22), z=-1),
             dict(name='claw_f', poly=[(36, 10), (62, 12), (62, 30), (40, 34), (34, 22)], pivot=(37, 16), z=3),
             dict(name='head', poly=[(12, 0), (34, 0), (34, 16), (12, 16)], pivot=(22, 16), z=2)]
    keys = dict(windup=[P(root=dict(sy=0.96, dy=1, ang=-3), claw_f=dict(ang=-25), head=dict(ang=-3)),
                        P(root=dict(sy=0.92, dy=2, ang=-6, dx=-2), claw_f=dict(ang=-55, dy=-2), claw_b=dict(ang=-10),
                          head=dict(ang=-6), leg_f=dict(ang=-8)),
                        P(root=dict(sy=0.9, dy=2, ang=-8, dx=-3), claw_f=dict(ang=-70, dy=-3), claw_b=dict(ang=-16),
                          head=dict(ang=-8), leg_f=dict(ang=-12), leg_b=dict(ang=6))],
                contact=P(root=dict(dx=9, dy=-1, ang=9), claw_f=dict(ang=35), claw_b=dict(ang=18), head=dict(ang=6),
                          leg_f=dict(ang=18), leg_b=dict(ang=-14)),
                follow=P(root=dict(dx=8, ang=8), claw_f=dict(ang=50), claw_b=dict(ang=22), head=dict(ang=5),
                         leg_f=dict(ang=14), leg_b=dict(ang=-10)),
                smear=('claw_f', 3, (170, 120, 220)),
                idle=breath(P(root=dict(dy=1, sy=0.98), head=dict(ang=-2), claw_f=dict(ang=-4)),
                            P(root=dict(dy=0), head=dict(ang=2), claw_f=dict(ang=3), claw_b=dict(ang=-3))),
                durations={'idle': 0.14})
    roles = dict(legs=('leg_b', 'leg_f'), arms=['claw_f', 'claw_b'], head='head', trail=[], weapon=['claw_f'])
    keys['death'] = death_poses_fade(fall(roles, 8, back=False, k=0.5,
                                          extra=lambda f, g: P(root=dict(sy=1 - 0.3 * g))), 5)
    return _make('stalker', 'caverns', 'stalker', 'cav_stalker_0.png', parts, (28, 30, 28, 12), keys, roles, 0.25)


def sentinel():
    parts = [dict(name='leg_b', poly=[(16, 50), (32, 50), (32, 60), (16, 60)], pivot=(24, 50), z=-1),
             dict(name='leg_f', poly=[(32, 50), (48, 50), (48, 60), (32, 60)], pivot=(40, 50), z=1),
             dict(name='cr_l', poly=[(2, 22), (15, 22), (15, 58), (2, 58)], pivot=(12, 26), z=2),
             dict(name='cr_r', poly=[(48, 8), (64, 8), (64, 60), (48, 60)], pivot=(52, 20), z=3),
             dict(name='crown', poly=[(14, 0), (36, 0), (36, 26), (14, 26)], pivot=(25, 26), z=1),
             dict(name='core', poly=[(20, 26), (34, 26), (34, 36), (20, 36)], pivot=(27, 31), z=4, fill=False)]
    keys = dict(windup=[P(root=dict(dy=-1, sy=1.02), cr_l=dict(ang=25, dy=-1), cr_r=dict(ang=-25, dy=-1)),
                        P(root=dict(dy=-2, sy=1.05, ang=-2), cr_l=dict(ang=50, dy=-3), cr_r=dict(ang=-50, dy=-3),
                          crown=dict(dy=-1)),
                        P(root=dict(dy=-3, sy=1.07, ang=-3), cr_l=dict(ang=62, dy=-4), cr_r=dict(ang=-62, dy=-4),
                          crown=dict(dy=-2))],
                contact=P(root=dict(dy=3, sy=0.88, sx=1.08, ang=3), cr_l=dict(ang=-14, dy=4, dx=2),
                          cr_r=dict(ang=14, dy=4, dx=-2), crown=dict(dy=2)),
                follow=P(root=dict(dy=2, sy=0.93, sx=1.05, ang=2), cr_l=dict(ang=-10, dy=3, dx=2),
                         cr_r=dict(ang=10, dy=3, dx=-2), crown=dict(dy=1)),
                smear=('cr_r', 2, (200, 150, 255)), slam=True,
                idle=breath(P(root=dict(dy=-1, sy=1.01), cr_l=dict(ang=-2), cr_r=dict(ang=2)),
                            P(root=dict(dy=0), cr_l=dict(ang=2), cr_r=dict(ang=-2), crown=dict(dy=-1))),
                death=death_shatter([P(root=dict(dy=2, ang=-3), cr_l=dict(ang=-15, dy=3), cr_r=dict(ang=15, dy=3)),
                                     P(root=dict(dy=4, sy=0.9), cr_l=dict(ang=-25, dy=6), cr_r=dict(ang=25, dy=6),
                                       crown=dict(dy=3))], seed=25, cols=4, rows=4),
                durations={'idle': 0.2}, glow_scale=0.35)
    roles = dict(legs=('leg_b', 'leg_f'), arms=['cr_l', 'cr_r'], head='crown', trail=[], weapon=['cr_r'], glow='core')
    return _make('sentinel', 'caverns', 'sentinel', 'cav_sentinel_0.png', parts, (30, 36, 30, 14), keys, roles, 0.85)


# ---------------------------------------------------------------- Fundição
def riveter():
    parts = [dict(name='legs_l', poly=[(0, 13), (10, 13), (10, 28), (0, 28)], pivot=(8, 16), z=-1),
             dict(name='legs_m', poly=[(10, 23), (24, 23), (24, 28), (10, 28)], pivot=(17, 23), z=1),
             dict(name='legs_r', poly=[(24, 13), (33, 13), (33, 28), (24, 28)], pivot=(25, 16), z=-1),
             dict(name='core', poly=[(14, 16), (23, 16), (23, 24), (14, 24)], pivot=(18, 20), z=2, fill=False)]
    keys = dict(windup=[P(root=dict(sy=0.94, dy=1), legs_l=dict(ang=-8), legs_r=dict(ang=8)),
                        P(root=dict(sy=0.88, sx=1.05, dy=2, dx=-1, ang=-4), legs_l=dict(ang=-16), legs_r=dict(ang=16)),
                        P(root=dict(sy=0.84, sx=1.07, dy=2, dx=-2, ang=-6), legs_l=dict(ang=-22), legs_r=dict(ang=22),
                          legs_m=dict(dy=-1))],
                contact=P(root=dict(dx=7, dy=-3, ang=10), legs_l=dict(ang=22), legs_r=dict(ang=-26), legs_m=dict(ang=8)),
                follow=P(root=dict(dx=5, ang=4), legs_l=dict(ang=8), legs_r=dict(ang=-10)),
                smear=('legs_r', 1, (230, 170, 90)),
                idle=breath(P(root=dict(sy=0.97), legs_l=dict(ang=-3), legs_r=dict(ang=3)), P(root=dict(sy=1.02))),
                death=death_shatter([P(root=dict(dy=1, ang=-8), legs_l=dict(ang=35), legs_r=dict(ang=-35))], seed=31,
                                    cols=3, rows=2),
                durations={'idle': 0.12})
    roles = dict(legs=None, legs_multi=[('legs_l', 0.0), ('legs_r', math.pi), ('legs_m', math.pi / 2)], head=None,
                 trail=[], weapon=[], glow='core')
    return _make('fdy_riveter', 'foundry', 'riveter', 'fdy_riveter_0.png', parts, (24, 28, 24, 12), keys, roles, 0.15)


def harpooner():
    parts = [dict(name='leg_b', poly=[(0, 36), (16, 36), (16, 52), (0, 52)], pivot=(12, 37), z=-1),
             dict(name='leg_f', poly=[(20, 36), (34, 36), (34, 52), (20, 52)], pivot=(26, 37), z=1),
             dict(name='gun', poly=[(14, 22), (58, 26), (58, 40), (14, 42)], pivot=(24, 31), z=3),
             dict(name='head', poly=[(20, 0), (36, 0), (36, 16), (20, 16)], pivot=(28, 16), z=2)]
    keys = dict(windup=[P(root=dict(ang=-3, dx=-1), gun=dict(ang=-5, dx=-2), head=dict(ang=-2)),
                        P(root=dict(ang=-6, dx=-2), gun=dict(ang=-10, dx=-4), head=dict(ang=-4), leg_f=dict(ang=-6)),
                        P(root=dict(ang=-8, dx=-3), gun=dict(ang=-12, dx=-5, dy=-1), head=dict(ang=-6), leg_f=dict(ang=-10),
                          leg_b=dict(ang=6))],
                contact=P(root=dict(ang=5, dx=3), gun=dict(ang=3, dx=5), head=dict(ang=3), leg_f=dict(ang=12, dx=2),
                          leg_b=dict(ang=-8)),
                follow=P(root=dict(ang=3, dx=2), gun=dict(ang=-4, dx=2), head=dict(ang=2), leg_f=dict(ang=10, dx=2),
                         leg_b=dict(ang=-6)),
                smear=('gun', 2, (230, 180, 120)),
                idle=breath(P(root=dict(dy=1), gun=dict(ang=2), head=dict(ang=-2)),
                            P(root=dict(dy=0), gun=dict(ang=-1), head=dict(ang=1))),
                durations={'idle': 0.16})
    roles = dict(legs=('leg_b', 'leg_f'), arms=[], head='head', trail=[], weapon=['gun'], carry=['gun'], drop='gun')
    keys['death'] = death_poses_fade(fall(roles, 8, back=True), 6)
    return _make('fdy_harpooner', 'foundry', 'harpooner', 'fdy_harpooner_0.png', parts, (26, 30, 26, 12), keys, roles, 0.45)


def bellows():
    parts = [dict(name='claw_l', poly=[(0, 30), (14, 30), (14, 48), (0, 48)], pivot=(10, 32), z=1),
             dict(name='claw_r', poly=[(44, 30), (56, 30), (56, 48), (44, 48)], pivot=(46, 32), z=1),
             dict(name='fan', poly=[(6, 0), (50, 0), (50, 20), (6, 20)], pivot=(28, 20), z=-1),
             dict(name='mouth', poly=[(30, 31), (46, 31), (46, 48), (30, 48)], pivot=(38, 36), z=3, fill=False)]
    keys = dict(windup=[P(root=dict(dy=-1), fan=dict(sy=1.08, dy=-1)),
                        P(root=dict(dy=-2, ang=-3, dx=-1), fan=dict(sy=1.16, dy=-2), claw_l=dict(ang=-6), claw_r=dict(ang=6)),
                        P(root=dict(dy=-2, ang=-5, dx=-2), fan=dict(sy=1.22, dy=-3, sx=1.04), claw_l=dict(ang=-10),
                          claw_r=dict(ang=10))],
                contact=P(root=dict(dy=1, ang=4, dx=3, sy=0.94), fan=dict(sy=0.82, dy=2), claw_l=dict(ang=8),
                          claw_r=dict(ang=-8)),
                follow=P(root=dict(dy=1, ang=3, dx=2, sy=0.96), fan=dict(sy=0.88, dy=1), claw_l=dict(ang=6),
                         claw_r=dict(ang=-6)),
                smear=('fan', 1, (200, 130, 80)),
                idle=breath(P(fan=dict(sy=1.05, dy=-1)), P(fan=dict(sy=0.96, dy=1), root=dict(dy=0))),
                death=death_shatter([P(root=dict(dy=2, ang=-4), fan=dict(sy=0.8, dy=3)),
                                     P(root=dict(dy=3, sy=0.92), fan=dict(sy=0.7, dy=4), claw_l=dict(ang=20),
                                       claw_r=dict(ang=-20))], seed=33, cols=4, rows=3),
                durations={'idle': 0.2})
    roles = dict(legs=None, legs_multi=[('claw_l', 0.0), ('claw_r', math.pi)], head=None, trail=['fan'], weapon=[],
                 glow='mouth')
    return _make('fdy_bellows', 'foundry', 'bellows', 'fdy_bellows_0.png', parts, (28, 30, 28, 12), keys, roles, 0.9)


def bell():
    parts = [dict(name='crown', poly=[(10, 0), (21, 0), (21, 8), (10, 8)], pivot=(15, 8), z=1),
             dict(name='clapper', poly=[(11, 37), (21, 37), (21, 46), (11, 46)], pivot=(16, 37), z=-1)]
    keys = dict(windup=[P(root=dict(ang=-6, dy=-1), clapper=dict(ang=18)),
                        P(root=dict(ang=-12, dy=-2, dx=-1), clapper=dict(ang=32)),
                        P(root=dict(ang=-16, dy=-3, dx=-2), clapper=dict(ang=40), crown=dict(ang=4))],
                contact=P(root=dict(ang=14, dy=-1, dx=2), clapper=dict(ang=-38), crown=dict(ang=-4)),
                follow=P(root=dict(ang=8, dy=-1, dx=1), clapper=dict(ang=-20)),
                smear=('clapper', 2, (130, 230, 220)),
                idle=breath(P(root=dict(dy=-1, ang=2), clapper=dict(ang=-6)), P(root=dict(dy=-2, ang=-2), clapper=dict(ang=6))),
                death=death_shatter([P(root=dict(ang=10, dy=1), clapper=dict(ang=-30)),
                                     P(root=dict(ang=20, dy=3), clapper=dict(ang=-45))], seed=35, cols=3, rows=4),
                durations={'idle': 0.18})
    roles = dict(legs=None, hover=True, head=None, trail=['clapper'], weapon=[])
    return _make('fdy_bell', 'foundry', 'bell', 'fdy_bell_0.png', parts, (26, 30, 26, 12), keys, roles, 0.5)


def weaver():
    parts = [dict(name='robe', poly=[(14, 42), (40, 42), (40, 58), (14, 58)], pivot=(27, 42), z=-1, fill=False),
             dict(name='chain_l', poly=[(0, 18), (14, 18), (14, 54), (0, 54)], pivot=(12, 22), z=2),
             dict(name='chain_r', poly=[(40, 18), (54, 18), (54, 54), (40, 54)], pivot=(42, 22), z=3),
             dict(name='hood', poly=[(18, 0), (36, 0), (36, 16), (18, 16)], pivot=(27, 16), z=2)]
    keys = dict(windup=[P(root=dict(ang=-3), chain_r=dict(ang=-30), chain_l=dict(ang=10), hood=dict(ang=-2)),
                        P(root=dict(ang=-6, dx=-1), chain_r=dict(ang=-70, dy=-2), chain_l=dict(ang=18), hood=dict(ang=-4),
                          robe=dict(ang=4)),
                        P(root=dict(ang=-8, dx=-2), chain_r=dict(ang=-95, dy=-3), chain_l=dict(ang=22), hood=dict(ang=-6),
                          robe=dict(ang=6))],
                contact=P(root=dict(ang=6, dx=3), chain_r=dict(ang=40, dx=2), chain_l=dict(ang=-10), hood=dict(ang=4),
                          robe=dict(ang=-5)),
                follow=P(root=dict(ang=5, dx=3), chain_r=dict(ang=55, dx=2), chain_l=dict(ang=-14), hood=dict(ang=4),
                         robe=dict(ang=-6)),
                smear=('chain_r', 3, (240, 170, 90)),
                idle=breath(P(chain_l=dict(ang=-4), chain_r=dict(ang=4), robe=dict(ang=2)),
                            P(chain_l=dict(ang=3), chain_r=dict(ang=-3), robe=dict(ang=-2), hood=dict(ang=-1))),
                durations={'idle': 0.16})
    roles = dict(legs=None, hover=False, arms=['chain_l', 'chain_r'], head='hood', trail=['robe'], weapon=['chain_r'],
                 drop='chain_r')
    keys['death'] = death_poses_fade(fall(roles, 8, back=True, k=0.5,
                                          extra=lambda f, g: P(root=dict(sy=1 - 0.3 * g))), 5)
    return _make('fdy_weaver', 'foundry', 'weaver', 'fdy_weaver_0.png', parts, (28, 32, 28, 12), keys, roles, 0.3)


def mirror():
    parts = [dict(name='leg_b', poly=[(6, 40), (16, 40), (16, 56), (6, 56)], pivot=(12, 40), z=-1),
             dict(name='leg_f', poly=[(16, 40), (26, 40), (26, 56), (16, 56)], pivot=(20, 40), z=1),
             dict(name='arm_b', poly=[(0, 14), (9, 14), (9, 42), (0, 42)], pivot=(7, 17), z=-1),
             dict(name='arm', poly=[(22, 14), (31, 14), (31, 42), (22, 42)], pivot=(24, 17), z=3),
             dict(name='head', poly=[(9, 0), (22, 0), (22, 12), (9, 12)], pivot=(15, 12), z=2),
             dict(name='core', poly=[(11, 16), (21, 16), (21, 26), (11, 26)], pivot=(16, 21), z=4, fill=False)]
    keys = dict(windup=[P(root=dict(ang=-3), arm=dict(ang=-40), head=dict(ang=-3), arm_b=dict(ang=10)),
                        P(root=dict(ang=-6, dx=-1), arm=dict(ang=-100, dy=-1), head=dict(ang=-5), arm_b=dict(ang=18),
                          leg_f=dict(ang=-6)),
                        P(root=dict(ang=-8, dx=-2), arm=dict(ang=-135, dy=-2), head=dict(ang=-7), arm_b=dict(ang=22),
                          leg_f=dict(ang=-10))],
                contact=P(root=dict(ang=7, dx=3), arm=dict(ang=25, dx=1), head=dict(ang=5), arm_b=dict(ang=-12),
                          leg_f=dict(ang=14, dx=2), leg_b=dict(ang=-6)),
                follow=P(root=dict(ang=7, dx=3), arm=dict(ang=40, dx=1), head=dict(ang=5), arm_b=dict(ang=-16),
                         leg_f=dict(ang=14, dx=2), leg_b=dict(ang=-6)),
                smear=('arm', 3, (230, 236, 246)),
                idle=breath(P(root=dict(dy=1), head=dict(ang=-2), arm=dict(ang=3)),
                            P(root=dict(dy=0), head=dict(ang=2), arm_b=dict(ang=-3))),
                death=death_shatter([P(root=dict(dy=1, ang=-6), head=dict(ang=-10)),
                                     P(root=dict(dy=3, ang=-12, sy=0.92), head=dict(ang=-20), arm=dict(ang=30))],
                                    seed=37, cols=3, rows=5),
                durations={'idle': 0.14})
    roles = dict(legs=('leg_b', 'leg_f'), arms=['arm', 'arm_b'], head='head', trail=[], weapon=['arm'], glow='core')
    return _make('fdy_mirror', 'foundry', 'mirror', 'fdy_mirror_0.png', parts, (26, 32, 26, 12), keys, roles, 0.2)


CREATURES = {'skeleton': skeleton, 'golem': golem, 'fdy_warden': warden, 'fdy_presser': presser,
             'slime': slime, 'bug': bug, 'goblin': goblin, 'crawler': crawler, 'knight': knight, 'caster': caster,
             'stalker': stalker, 'sentinel': sentinel, 'fdy_riveter': riveter, 'fdy_harpooner': harpooner,
             'fdy_bellows': bellows, 'fdy_bell': bell, 'fdy_weaver': weaver, 'fdy_mirror': mirror}


# ================================================================================================================
# Prévia (folha de contato) e linha de comando
# ================================================================================================================

def preview(c, path, scale=2):
    rows, sheet, meta = c.build(write=False)
    font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 11)
    cw, ch = c.rig.cw * scale, c.rig.ch * scale
    cols = max(len(r[1]) for r in rows)
    o = Image.new('RGB', (110 + cols * cw, len(rows) * ch), (26, 22, 30))
    d = ImageDraw.Draw(o)
    for r, (nm, frames, dur, mode, ev) in enumerate(rows):
        d.text((4, r * ch + ch // 2 - 6), nm, fill=(230, 200, 150), font=font)
        for k, img in enumerate(frames):
            im = Image.fromarray(img).resize((img.shape[1] * scale, img.shape[0] * scale), Image.NEAREST)
            x, y = 110 + k * cw, r * ch
            d.rectangle((x, y, x + cw - 2, y + ch - 2), fill=(36, 30, 44))
            o.paste(im, (x, y), im)
            d.line((x, y + (c.floor_y) * scale, x + cw - 2, y + c.floor_y * scale), fill=(60, 50, 70))
    o.save(path)
    return o.size


def main(argv):
    os.chdir(ROOT)
    if argv and argv[0] == '--preview':
        for name in argv[1:]:
            print(name, preview(CREATURES[name](), f'/tmp/enemy143_{name}.png'))
        return
    for name in argv or list(CREATURES):
        c = CREATURES[name]()
        rows, sheet, meta = c.build(write=True)
        print(name, sheet.shape, meta[0])


if __name__ == '__main__':
    main(sys.argv[1:])
