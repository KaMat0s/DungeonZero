"""Gera uma prancha ampliada de uma pasta de assets (conferência visual). Uso: preview.py <pasta> <saida> [escala]"""
import os
import sys
from PIL import Image

folder, out = sys.argv[1], sys.argv[2]
scale = int(sys.argv[3]) if len(sys.argv) > 3 else 6
files = sorted(f for f in os.listdir(folder) if f.endswith('.png'))
imgs = [Image.open(os.path.join(folder, f)).convert('RGBA') for f in files]
cell_w = max(i.width for i in imgs) * scale + 8
cell_h = max(i.height for i in imgs) * scale + 8
cols = min(6, len(imgs))
rows = (len(imgs) + cols - 1) // cols
sheet = Image.new('RGBA', (cols * cell_w, rows * cell_h), (40, 34, 48, 255))
for n, img in enumerate(imgs):
    big = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    sheet.alpha_composite(big, ((n % cols) * cell_w + 4, (n // cols) * cell_h + 4))
sheet.save(out)
print(' '.join(files))
