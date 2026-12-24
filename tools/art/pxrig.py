"""Motor de pixel art por partes (1.4.1): desenha personagens quadro a quadro a partir de primitivas.

Cada quadro é desenhado do zero: as partes do corpo (cabeça, tronco, braços, pernas, capa...) são preenchidas
pixel a pixel na posição daquele quadro — nada é um bitmap girado ou esticado. Depois vêm:
  * sombreamento por parte (luz de cima e da esquerda: borda de cima clara, borda de baixo escura);
  * contornos internos (a parte de trás escurece onde encosta numa parte da frente, para os membros se lerem
    sobre o tronco);
  * contorno externo escuro em volta da silhueta.

Sem antisserrilhado: um pixel pertence a uma forma quando o centro dele está dentro dela.
"""
import math

from PIL import Image

OUTLINE = (20, 13, 24)


class Part:
    """Pixels de uma parte (máscara), rampa de cores e camada."""

    def __init__(self, name, ramp, z, group=None, shade=True, outline_inner=True):
        self.name = name
        self.ramp = ramp          # [realce, claro, médio, escuro, (mais escuro)]
        self.z = z
        self.group = group or name
        self.shade = shade
        self.outline_inner = outline_inner
        self.pix = {}             # (x, y) -> índice da rampa ou cor RGB explícita
        self.tag = None           # marca opcional (ex.: 'main' para a mão que segura a arma)

    # ---------- primitivas ----------
    def put(self, x, y, c=2):
        self.pix[(int(x), int(y))] = c

    def rect(self, x0, y0, x1, y1, c=2):
        for y in range(int(y0), int(y1) + 1):
            for x in range(int(x0), int(x1) + 1):
                self.put(x, y, c)

    def poly(self, pts, c=2):
        ys = [p[1] for p in pts]
        for y in range(int(math.floor(min(ys))), int(math.ceil(max(ys))) + 1):
            cy = y + 0.5
            xs = []
            n = len(pts)
            for i in range(n):
                x0, y0 = pts[i]
                x1, y1 = pts[(i + 1) % n]
                if (y0 <= cy < y1) or (y1 <= cy < y0):
                    xs.append(x0 + (cy - y0) * (x1 - x0) / (y1 - y0))
            xs.sort()
            for i in range(0, len(xs) - 1, 2):
                for x in range(int(math.ceil(xs[i] - 0.5)), int(math.floor(xs[i + 1] - 0.5)) + 1):
                    self.put(x, y, c)

    def ellipse(self, cx, cy, rx, ry, c=2):
        for y in range(int(math.floor(cy - ry)), int(math.ceil(cy + ry)) + 1):
            for x in range(int(math.floor(cx - rx)), int(math.ceil(cx + rx)) + 1):
                dx = (x + 0.5 - cx) / max(rx, 0.01)
                dy = (y + 0.5 - cy) / max(ry, 0.01)
                if dx * dx + dy * dy <= 1.0:
                    self.put(x, y, c)

    def capsule(self, x0, y0, x1, y1, r, c=2):
        """Segmento grosso (membro): pixels a até r do segmento."""
        minx, maxx = min(x0, x1) - r - 1, max(x0, x1) + r + 1
        miny, maxy = min(y0, y1) - r - 1, max(y0, y1) + r + 1
        vx, vy = x1 - x0, y1 - y0
        ll = vx * vx + vy * vy
        for y in range(int(math.floor(miny)), int(math.ceil(maxy)) + 1):
            for x in range(int(math.floor(minx)), int(math.ceil(maxx)) + 1):
                px, py = x + 0.5 - x0, y + 0.5 - y0
                t = 0 if ll == 0 else max(0.0, min(1.0, (px * vx + py * vy) / ll))
                dx, dy = px - t * vx, py - t * vy
                if dx * dx + dy * dy <= r * r:
                    self.put(x, y, c)

    def line(self, x0, y0, x1, y1, c=2):
        """Linha de 1 px (Bresenham) — frisos, costuras, cordas."""
        x0, y0, x1, y1 = int(round(x0)), int(round(y0)), int(round(x1)), int(round(y1))
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx + dy
        while True:
            self.put(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    def erase(self, pts):
        for p in pts:
            self.pix.pop((int(p[0]), int(p[1])), None)

    def shift(self, dx, dy):
        self.pix = {(x + dx, y + dy): c for (x, y), c in self.pix.items()}

    # ---------- sombreamento ----------
    def shaded(self):
        """Aplica luz de cima/esquerda: borda de cima e esquerda clara, de baixo e direita escura."""
        if not self.shade:
            return dict(self.pix)
        out = {}
        keys = self.pix
        for (x, y), c in self.pix.items():
            if isinstance(c, tuple) or c != 2:
                out[(x, y)] = c          # cor explícita ou tom pedido: respeita
                continue
            up = (x, y - 1) in keys
            left = (x - 1, y) in keys
            down = (x, y + 1) in keys
            right = (x + 1, y) in keys
            if not down or (not right and down and (x + 1, y + 1) not in keys):
                out[(x, y)] = 3
            elif not up:
                out[(x, y)] = 1
            elif not left:
                out[(x, y)] = 1 if (x - 1, y - 1) not in keys else 2
            else:
                out[(x, y)] = 2
        return out


class Frame:
    def __init__(self, w, h):
        self.w = w
        self.h = h
        self.parts = []

    def part(self, name, ramp, z, **kw):
        p = Part(name, ramp, z, **kw)
        self.parts.append(p)
        return p

    def render(self, outline=OUTLINE, inner=True, only=None):
        """Compõe as partes por camada; contornos interno e externo; devolve imagem RGBA.

        only: se dado, desenha só as partes com essas marcas (camada da mão por cima do cabo da arma)."""
        owner = {}
        color = {}
        parts = self.parts if only is None else [q for q in self.parts if q.tag in only]
        for p in sorted(parts, key=lambda q: q.z):
            sh = p.shaded()
            for (x, y), c in sh.items():
                if not (0 <= x < self.w and 0 <= y < self.h):
                    continue
                rgb = c if isinstance(c, tuple) else p.ramp[min(c, len(p.ramp) - 1)]
                owner[(x, y)] = p
                color[(x, y)] = rgb
        if inner:
            darken = []
            for (x, y), p in owner.items():
                if not p.outline_inner:
                    continue
                for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    q = owner.get((nx, ny))
                    if q is not None and q.group != p.group and q.z > p.z and q.outline_inner:
                        darken.append((x, y, p))
                        break
            for x, y, p in darken:
                color[(x, y)] = p.ramp[-1]
        img = Image.new('RGBA', (self.w, self.h), (0, 0, 0, 0))
        px = img.load()
        for (x, y), rgb in color.items():
            px[x, y] = rgb + (255,)
        if outline is not None:
            edge = set()
            for (x, y) in owner:
                for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    if (nx, ny) not in owner and 0 <= nx < self.w and 0 <= ny < self.h:
                        edge.add((nx, ny))
            for x, y in edge:
                px[x, y] = outline + (255,)
        return img


def ik2(sx, sy, tx, ty, l1, l2, bend):
    """Junta do meio (cotovelo/joelho) de um membro de 2 segmentos indo de (sx,sy) até perto de (tx,ty).

    bend = +1/-1 escolhe o lado da dobra. Se o alvo estiver longe demais, o membro estica na direção dele.
    Devolve (jx, jy, ex, ey): junta do meio e ponta efetivamente alcançada."""
    dx, dy = tx - sx, ty - sy
    d = math.hypot(dx, dy)
    reach = l1 + l2 - 0.01
    if d > reach:
        tx, ty = sx + dx / d * reach, sy + dy / d * reach
        d = reach
    if d < 1e-6:
        return sx, sy + l1, sx, sy
    a = (l1 * l1 - l2 * l2 + d * d) / (2 * d)
    h = math.sqrt(max(0.0, l1 * l1 - a * a))
    mx, my = sx + dx * a / d, sy + dy * a / d
    jx, jy = mx - bend * h * dy / d, my + bend * h * dx / d
    return jx, jy, tx, ty


def lerp(a, b, t):
    return a + (b - a) * t


def ease(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def scale_up(img, k):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)


def on_bg(img, bg=(38, 32, 46)):
    out = Image.new('RGBA', img.size, bg + (255,))
    out.alpha_composite(img)
    return out
