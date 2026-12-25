package dungeonzero.ui;

import dungeonzero.animation.AnimationController;
import dungeonzero.animation.AnimationSet;
import dungeonzero.animation.AnimationState;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.items.Chest;
import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.Decoration;
import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Entity;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Desenha a sala, as entidades (ordenadas pela base, para profundidade correta), efeitos e iluminação.
 * Não altera estado de jogo. Os tiles estáticos ficam em cache enquanto a sala não muda.
 */
public class WorldRenderer {

    private static final java.awt.Font ELITE_FONT =
            new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.BOLD, 10);
    private static final Color COMMAND_MARK = new Color(255, 212, 92);
    private final java.util.Map<OutlineKey, BufferedImage> outlines = new java.util.HashMap<>();
    private boolean cavernTiles;
    private Biome cachedBiome = Biome.CRYPTS;

    private static final int T = GameConfig.TILE_SIZE;
    private static final double TORCH_FPS = 6.0;
    private static final double TORCH_LIGHT_RADIUS = 230;
    private static final double PLAYER_LIGHT_RADIUS = 220;
    private static final int ENEMY_BAR_WIDTH = 24;

    private final AssetManager assets;
    private final EffectRenderer effectRenderer;
    /** Mecanismos e perigos da Fundição (relés, prensas, metal fundido, calor, correntes, ecos). */
    private final FoundryRenderer foundry;
    private final AIIndicatorRenderer aiIndicators;
    private final LightingRenderer lighting = new LightingRenderer();
    /** Teto de luzes acesas por perigos num quadro (1.4.1). */
    static final int MAX_HAZARD_LIGHTS = 24;
    /** Raio máximo da luz de um perigo (1.4.1). */
    static final double MAX_HAZARD_LIGHT_RADIUS = 96;
    private final List<LightSource> lights = new ArrayList<>();
    private final List<Object> drawOrder = new ArrayList<>();
    private double ambientTime;
    private dungeonzero.combat.ResonanceState currentResonance;

    private Room cachedRoom;
    static final int MAX_PROJECTILE_LIGHTS = 12;
    static final double PROJECTILE_LIGHT_RADIUS = 26;
    private int cachedFloor;
    private BufferedImage roomImage;

    public WorldRenderer(AssetManager assets) {
        this.assets = assets;
        this.effectRenderer = new EffectRenderer(assets);
        this.foundry = new FoundryRenderer(assets);
        this.aiIndicators = new AIIndicatorRenderer(assets);
    }

    public void render(Graphics2D g, GameView view) {
        Room room = view.getCurrentRoom();
        Player player = view.getPlayer();
        double time = view.getPlayTimeSeconds();
        Biome biome = Biome.of(view.getFloorNumber());
        boolean caverns = biome != Biome.CRYPTS; // luz dos perigos e dos inimigos (Cavernas e Fundição)
        if (room != cachedRoom || biome != cachedBiome || view.getFloorNumber() != cachedFloor) {
            cavernTiles = caverns;
            cachedBiome = biome;
            cachedFloor = view.getFloorNumber();
            roomImage = buildRoomImage(room);
            cachedRoom = room;
        }
        int shakeX = view.getEffects().getShakeOffsetX();
        int shakeY = view.getEffects().getShakeOffsetY();
        g.translate(shakeX, shakeY);
        g.drawImage(roomImage, 0, 0, null);
        drawDoors(g, room);
        drawStairsState(g, room, view.isExitUnlocked(), time);
        drawTorches(g, room, time);
        drawRoomObjects(g, room);
        ambientTime = view.getAnimationTime();
        currentResonance = view.getResonanceState();
        drawDecorations(g, room, Decoration.Layer.FLOOR);
        drawDecorations(g, room, Decoration.Layer.WALL);
        drawSeals(g, room, time);
        drawHazards(g, room, time);
        foundry.drawMechanisms(g, room, time);
        effectRenderer.renderGround(g, view, time);
        aiIndicators.drawTelegraphs(g, room.getEnemies(), view.getAI());
        drawEntities(g, room, player, view, time);
        drawWeaponFx(g, view);
        drawLighting(g, room, player, view.isExitUnlocked(), time);
        effectRenderer.renderEmissive(g, view);
        aiIndicators.drawIndicators(g, room.getEnemies(), view.getAI(), time);
        effectRenderer.renderTexts(g, view.getEffects());
        g.translate(-shakeX, -shakeY);
    }

    /**
     * Rocha em volta da sala, nas margens que completam a proporção do monitor (em 16:9, dos lados). Usa o topo de
     * parede do bioma alinhado à grade da sala e escurece em direção às bordas da tela; acompanha o tremor.
     *
     * @param offsetX margem à esquerda (a sala começa aqui)
     * @param offsetY margem no alto
     */
    public void renderSurroundings(Graphics2D g, GameView view, int viewW, int viewH, int offsetX, int offsetY) {
        if (offsetX <= 0 && offsetY <= 0) {
            return;
        }
        Room room = view.getCurrentRoom();
        Biome biome = Biome.of(view.getFloorNumber());
        boolean caverns = biome != Biome.CRYPTS;
        BufferedImage rock = assets.get(biome.getTilePrefix() + "wall_top");
        int roomW = room.getWidthPx();
        int roomH = room.getHeightPx();
        int shakeX = view.getEffects().getShakeOffsetX();
        int shakeY = view.getEffects().getShakeOffsetY();
        int originX = offsetX + shakeX;
        int originY = offsetY + shakeY;
        int startCol = -Math.floorDiv(originX + T - 1, T) - 1;
        int startRow = -Math.floorDiv(originY + T - 1, T) - 1;
        int endCol = (viewW - originX) / T + 1;
        int endRow = (viewH - originY) / T + 1;
        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                int x = originX + col * T;
                int y = originY + row * T;
                boolean insideRoom = col >= 0 && row >= 0 && col * T < roomW && row * T < roomH;
                if (!insideRoom) {
                    g.drawImage(rock, x, y, null);
                }
            }
        }
        // Escurece: já sombrio junto à sala e quase preto na borda do monitor.
        Color near = new Color(0, 0, 0, caverns ? 150 : 120);
        Color far = new Color(0, 0, 0, 238);
        if (offsetX > 0) {
            g.setPaint(new GradientPaint(originX, 0, near, originX - offsetX, 0, far));
            g.fillRect(0, 0, originX, viewH);
            int right = originX + roomW;
            g.setPaint(new GradientPaint(right, 0, near, right + offsetX, 0, far));
            g.fillRect(right, 0, viewW - right, viewH);
        }
        if (offsetY > 0) {
            g.setPaint(new GradientPaint(0, originY, near, 0, originY - offsetY, far));
            g.fillRect(originX, 0, roomW, originY);
            int bottom = originY + roomH;
            g.setPaint(new GradientPaint(0, bottom, near, 0, bottom + offsetY, far));
            g.fillRect(originX, bottom, roomW, viewH - bottom);
        }
    }

    // ---------- Elementos dinâmicos da sala ----------

    private void drawDoors(Graphics2D g, Room room) {
        if (!room.isLocked()) {
            return;
        }
        for (Direction side : room.getDoors().keySet()) {
            for (Point p : Door.tilesFor(side)) {
                if (side == Direction.UP && p.y == 0) {
                    continue; // o portão fica na face da parede (linha 1)
                }
                String key = (side == Direction.LEFT || side == Direction.RIGHT) ? "gate_side" : "gate";
                g.drawImage(assets.get(key), p.x * T, p.y * T, null);
            }
        }
    }

    private void drawStairsState(Graphics2D g, Room room, boolean unlocked, double time) {
        for (int row = 0; row < room.getRows(); row++) {
            for (int col = 0; col < room.getCols(); col++) {
                if (room.getTile(col, row) != Tile.STAIRS) {
                    continue;
                }
                if (!unlocked) {
                    Composite old = g.getComposite();
                    float alpha = (float) (0.65 + 0.35 * Math.sin(time * 3));
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                    g.drawImage(assets.get("seal"), col * T, row * T, null);
                    g.setComposite(old);
                }
            }
        }
    }

    private void drawTorches(Graphics2D g, Room room, double time) {
        for (Point p : room.getTorchTiles()) {
            int frame = (int) (time * TORCH_FPS + p.x) % 2;
            g.drawImage(assets.get("torch_" + frame), p.x * T, p.y * T, null);
        }
    }

    // ---------- Perigos no chão (Cavernas) ----------

    private static final Color PATCH_FILL = new Color(130, 56, 205, 96);
    private static final Color PATCH_CORE = new Color(80, 28, 140, 90);
    private static final Color PATCH_RIM = new Color(205, 140, 255, 200);
    private static final Color VOID_ACTIVE = new Color(24, 6, 40, 170);
    private static final Color VOID_RIM = new Color(230, 90, 255);

    /**
     * Regiões contaminadas (violeta com cristais cintilando), poças temporárias (somem aos poucos) e áreas do
     * vazio (anel de aviso que se fecha; depois, núcleo escuro com borda magenta girando).
     */
    private final java.util.List<Hazard> sweepCells = new java.util.ArrayList<>();

    /**
     * Varredura da Recalibração (1.4.1): cada coluna acende do fraco ao forte conforme o aviso acaba, formando uma
     * parede que corre pela arena — a faixa livre aparece como o vão na parede. As células da mesma coluna são
     * desenhadas como trechos contínuos (poucos retângulos por coluna, não quatro por célula: medido, a versão por
     * célula custava 25–50 ms por quadro no renderizador por software).
     */
    private void drawSweeps(Graphics2D g, double time) {
        if (sweepCells.isEmpty()) {
            return;
        }
        sweepCells.sort((a, b) -> a.getX() != b.getX() ? Double.compare(a.getX(), b.getX())
                : Double.compare(a.getY(), b.getY()));
        int i = 0;
        while (i < sweepCells.size()) {
            Hazard first = sweepCells.get(i);
            int j = i + 1;
            while (j < sweepCells.size() && sweepCells.get(j).getX() == first.getX()
                    && sweepCells.get(j).getY() - sweepCells.get(j - 1).getY() <= 33
                    && sweepCells.get(j).isWarning() == first.isWarning()) {
                j++;
            }
            Hazard last = sweepCells.get(j - 1);
            int x = (int) Math.round(first.getX() - 32);
            int y = (int) Math.round(first.getY() - 16);
            int h = (int) Math.round(last.getY() + 16) - y;
            if (first.isWarning()) {
                double p = first.getWarningProgress(first.getTotalWarning());
                double near = Math.max(0, (p - 0.55) / 0.45);
                g.setColor(new Color(70, 220, 200, (int) (20 + 60 * p + 90 * near)));
                g.fillRect(x + 2, y, 60, h);
                g.setColor(new Color(190, 255, 245, (int) (60 + 150 * near)));
                g.fillRect(x + 2, y, 1, h);
                g.fillRect(x + 61, y, 1, h);
                int scan = (int) ((time * 48 + first.getX()) % Math.max(1, h));
                g.fillRect(x + 6, y + scan, 52, 1);
            } else {
                g.setColor(new Color(220, 255, 250, (int) (90 + 150 * first.getLifeFraction())));
                g.fillRect(x, y, 64, h);
            }
            i = j;
        }
        sweepCells.clear();
    }

    /** Micélio (1.4.1): mancha esverdeada com fios ramificados que pulsam; some aos poucos. */
    private static void drawMycelium(Graphics2D g, Hazard h, double r, double ry, double time) {
        double life = Math.min(1, h.getLifeFraction() * 2.5);
        g.setColor(new Color(70, 96, 52, (int) (90 * life)));
        g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r, h.getY() - ry, r * 2, ry * 2));
        long seed = Double.doubleToLongBits(h.getX() * 17 + h.getY() * 3);
        java.util.Random rnd = new java.util.Random(seed);
        for (int i = 0; i < 6; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double len = r * (0.55 + rnd.nextDouble() * 0.45);
            double pulse = 0.6 + 0.4 * Math.sin(time * 2.4 + i);
            g.setColor(new Color(206, 214, 160, (int) (170 * life * pulse)));
            double x0 = h.getX();
            double y0 = h.getY();
            for (int k = 1; k <= 3; k++) {
                double ak = a + (rnd.nextDouble() - 0.5) * 0.8;
                double x1 = h.getX() + Math.cos(ak) * len * k / 3;
                double y1 = h.getY() + Math.sin(ak) * len * k / 3 / 1.35;
                g.drawLine((int) Math.round(x0), (int) Math.round(y0), (int) Math.round(x1), (int) Math.round(y1));
                x0 = x1;
                y0 = y1;
            }
            g.fillRect((int) Math.round(x0) - 1, (int) Math.round(y0) - 1, 2, 2);
        }
    }

    private static final BasicStroke HAZARD_SEPARATION = new BasicStroke(2f);
    static final Color HAZARD_SEPARATION_COLOR = new Color(0, 0, 0, 120);

    private void drawHazards(Graphics2D g, Room room, double time) {
        if (room.getHazards().isEmpty()) {
            return;
        }
        Stroke old = g.getStroke();
        for (Hazard h : room.getHazards()) {
            double r = h.getRadius();
            double ry = r / 1.35;
            java.awt.geom.Ellipse2D.Double shape = new java.awt.geom.Ellipse2D.Double(h.getX() - r, h.getY() - ry,
                    r * 2, ry * 2);
            if (h.isMycelium()) {
                drawMycelium(g, h, r, ry, time);
                continue;
            }
            if (h.isSweep()) {
                sweepCells.add(h); // desenhadas juntas, em colunas (ver drawSweeps)
                continue;
            }
            if (h.getKind() != Hazard.Kind.SHOCKWAVE) {
                // 1.4.3: contorno escuro por fora de toda área que fere (ou vai ferir): separa a ameaça do chão da
                // mesma cor (mancha violeta no piso violeta das Cavernas). Efeitos só decorativos não ganham contorno.
                g.setStroke(HAZARD_SEPARATION);
                g.setColor(HAZARD_SEPARATION_COLOR);
                g.draw(new java.awt.geom.Ellipse2D.Double(h.getX() - r - 2, h.getY() - ry - 2, r * 2 + 4, ry * 2 + 4));
                g.setStroke(old);
            }
            switch (h.getKind()) {
                case CRYSTAL_PATCH, POOL -> {
                    double life = h.getKind() == Hazard.Kind.POOL ? Math.min(1, h.getLifeFraction() * 2.5) : 1;
                    g.setColor(withAlpha(PATCH_FILL, life));
                    g.fill(shape);
                    g.setColor(withAlpha(PATCH_CORE, life));
                    g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * 0.55, h.getY() - ry * 0.55, r * 1.1,
                            ry * 1.1));
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f,
                            new float[]{6f, 4f}, (float) (time * 6)));
                    g.setColor(withAlpha(PATCH_RIM, life));
                    g.draw(shape);
                    g.setStroke(old);
                    // Lascas de cristal cintilando (posições fixas por perigo, brilho alternado no tempo).
                    long seed = Double.doubleToLongBits(h.getX() * 31 + h.getY());
                    java.util.Random rnd = new java.util.Random(seed);
                    for (int i = 0; i < 5; i++) {
                        double a = rnd.nextDouble() * Math.PI * 2;
                        double d = rnd.nextDouble() * 0.75;
                        int sx = (int) Math.round(h.getX() + Math.cos(a) * r * d);
                        int sy = (int) Math.round(h.getY() + Math.sin(a) * ry * d);
                        double tw = 0.5 + 0.5 * Math.sin(time * 3 + i * 1.7);
                        g.setColor(new Color(210, 160, 255, (int) (120 + 120 * tw * life)));
                        g.fillRect(sx, sy - 3, 2, 4);
                        g.fillRect(sx - 1, sy - 1, 4, 1);
                    }
                }
                case VOID_ZONE -> {
                    if (h.isWarning()) {
                        double p = h.getWarningProgress(VoidCaster.ZONE_WARNING);
                        g.setColor(new Color(150, 60, 220, (int) (40 + 60 * p)));
                        g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * p, h.getY() - ry * p, r * 2 * p,
                                ry * 2 * p));
                        g.setStroke(new BasicStroke(2f));
                        g.setColor(new Color(230, 90, 255, (int) (120 + 120 * VisualComfort.blink(time, 12))));
                        g.draw(shape);
                    } else {
                        g.setColor(VOID_ACTIVE);
                        g.fill(shape);
                        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 4f,
                                new float[]{10f, 8f}, (float) (time * 40)));
                        g.setColor(VOID_RIM);
                        g.draw(shape);
                    }
                    g.setStroke(old);
                }
                case HEAT, SNARE, PRESS, ECHO -> foundry.drawHazard(g, h, shape, time);
                case SPIKE -> drawSpike(g, h, shape);
                case BLAST -> {
                    if (h.isSlag()) {
                        foundry.drawSlagBlast(g, h, shape, time);
                    } else {
                        drawBlast(g, h, shape, time);
                    }
                }
                case SHOCKWAVE -> {
                    g.setStroke(new BasicStroke((float) Hazard.WAVE_THICKNESS * 0.6f));
                    g.setColor(new Color(230, 110, 255, (int) (200 * h.getLifeFraction() + 40)));
                    double rr = h.getRadius() - Hazard.WAVE_THICKNESS / 2;
                    g.draw(new java.awt.geom.Ellipse2D.Double(h.getX() - rr, h.getY() - rr / 1.35, rr * 2,
                            rr * 2 / 1.35));
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(new Color(255, 230, 255, 200));
                    g.draw(shape);
                    g.setStroke(old);
                }
            }
        }
        drawSweeps(g, time);
    }

    /** Cristal que brota: rachadura brilhando no aviso; depois, os cristais da folha do Cavaleiro Profanado. */
    private void drawSpike(Graphics2D g, Hazard h, java.awt.geom.Ellipse2D.Double shape) {
        double r = h.getRadius();
        if (h.isWarning()) {
            double p = h.getWarningProgress(h.getTotalWarning());
            g.setColor(new Color(230, 80, 255, (int) (50 + 120 * p)));
            g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * p, h.getY() - r * p / 1.35, r * 2 * p,
                    r * 2 * p / 1.35));
            g.setColor(new Color(255, 200, 255, (int) (80 + 150 * p)));
            g.draw(shape);
            return;
        }
        BufferedImage img = assets.get(h.getLifeFraction() > 0.5 ? "boss_spike_1" : "boss_spike_0");
        double scale = r * 2.6 / img.getWidth();
        int w = (int) Math.round(img.getWidth() * scale);
        int hh = (int) Math.round(img.getHeight() * scale);
        g.drawImage(img, (int) Math.round(h.getX() - w / 2.0), (int) Math.round(h.getY() + r * 0.4 - hh), w, hh, null);
    }

    /** Cogumelo explosivo: cresce e pulsa durante o aviso; explode num clarão violeta. */
    private void drawBlast(Graphics2D g, Hazard h, java.awt.geom.Ellipse2D.Double shape, double time) {
        double r = h.getRadius();
        if (h.isWarning()) {
            double p = h.getWarningProgress(h.getTotalWarning());
            double pulse = 0.5 + 0.5 * Math.sin(time * (8 + 14 * p));
            g.setColor(new Color(200, 60, 255, (int) (30 + 60 * p)));
            g.fill(shape);
            g.setColor(new Color(255, 120, 255, (int) (110 + 120 * pulse)));
            g.setStroke(new BasicStroke(2f));
            g.draw(shape);
            if (h.isCrystal()) {
                // implosão de cristal: o cristal treme e racha, crescendo com o aviso
                BufferedImage c = assets.get("boss_spike_1");
                double sc = (0.7 + 0.5 * p) * r * 1.4 / c.getWidth();
                int cw = (int) Math.round(c.getWidth() * sc);
                int ch = (int) Math.round(c.getHeight() * sc);
                int jitter = (int) Math.round(Math.sin(time * 40) * 2 * p);
                g.drawImage(c, (int) Math.round(h.getX() - cw / 2.0) + jitter, (int) Math.round(h.getY() - ch * 0.8),
                        cw, ch, null);
                return;
            }
            BufferedImage m = assets.get("cave_mushroom");
            int size = (int) Math.round(m.getWidth() * (0.8 + 0.6 * p));
            g.drawImage(m, (int) Math.round(h.getX() - size / 2.0), (int) Math.round(h.getY() - size * 0.8), size,
                    size, null);
            return;
        }
        g.setColor(new Color(255, 170, 255, 200));
        g.fill(shape);
        g.setColor(new Color(150, 40, 220, 160));
        g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * 0.6, h.getY() - r * 0.45, r * 1.2, r * 0.9));
    }

    private static Color withAlpha(Color c, double factor) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(c.getAlpha() * factor));
    }

    // ---------- Entidades ----------

    private void drawEntities(Graphics2D g, Room room, Player player, GameView view, double time) {
        drawOrder.clear();
        drawOrder.addAll(room.getCoins());
        drawOrder.addAll(room.getItems());
        drawOrder.addAll(room.getEnemies());
        drawOrder.add(player);
        drawOrder.addAll(room.getProjectiles());
        drawOrder.addAll(room.getMerchants());
        if (room.getPet() != null) {
            drawOrder.add(room.getPet());
        }
        for (Decoration decoration : room.getDecorations()) {
            if (decoration.getLayer() == Decoration.Layer.OBJECT) {
                drawOrder.add(decoration);
            }
        }
        drawOrder.sort(Comparator.comparingDouble(WorldRenderer::sortKey));
        for (Object entity : drawOrder) {
            if (entity instanceof Decoration decoration) {
                drawDecoration(g, decoration);
            } else if (entity instanceof Merchant merchant) {
                drawMerchant(g, merchant);
            } else if (entity instanceof KomodoDragon pet) {
                drawPet(g, pet);
            } else if (entity instanceof Player p) {
                drawPlayer(g, p, view, time);
            } else if (entity instanceof Enemy enemy) {
                drawEnemy(g, enemy);
            } else if (entity instanceof Projectile projectile) {
                drawProjectile(g, projectile);
            } else if (entity instanceof GoldCoin coin) {
                drawCoin(g, coin);
            } else if (entity instanceof ItemDrop drop) {
                drawItemDrop(g, drop);
            }
        }
    }

    /** Base usada para ordenar objetos e entidades (quem está mais abaixo é desenhado por cima). */
    private static double sortKey(Object o) {
        if (o instanceof Decoration d) {
            return d.getSortY();
        }
        if (o instanceof Merchant m) {
            return m.getSortY();
        }
        Entity e = (Entity) o;
        return e.getY() + e.getHeight();
    }

    // ---------- Santuário: cenário em camadas, mercadores e dragão-de-komodo ----------

    /** Decorações animadas do chão e da parede (as estáticas já estão na imagem da sala). */
    private void drawDecorations(Graphics2D g, Room room, Decoration.Layer layer) {
        for (Decoration decoration : room.getDecorations()) {
            if (decoration.getLayer() == layer && decoration.getFrames() > 1) {
                drawDecoration(g, decoration);
            }
        }
    }

    private void drawDecoration(Graphics2D g, Decoration decoration) {
        g.drawImage(assets.get(decoration.frameKey(ambientTime)), (int) Math.round(decoration.getX()),
                (int) Math.round(decoration.getY()), null);
    }

    private void drawMerchant(Graphics2D g, Merchant merchant) {
        BufferedImage image = assets.get(merchant.getSpriteKey());
        int x = (int) Math.round(merchant.getCenterX() - image.getWidth() / 2.0);
        int y = (int) Math.round(merchant.getAnchorY() - image.getHeight());
        g.drawImage(image, x, y, null);
    }

    private void drawPet(Graphics2D g, KomodoDragon pet) {
        BufferedImage image = assets.get(pet.getSpriteKey());
        int w = image.getWidth();
        int x = (int) Math.round(pet.getCenterX() - w / 2.0);
        int y = (int) Math.round(pet.getY() + pet.getHeight() + 4 - image.getHeight());
        g.setColor(new Color(0, 0, 0, 70));
        g.fillOval(x + 10, (int) Math.round(pet.getY() + pet.getHeight() - 2), w - 20, 8);
        if (pet.isFacingLeft()) {
            g.drawImage(image, x, y, null);
        } else {
            g.drawImage(image, x + w, y, -w, image.getHeight(), null);
        }
    }

    /** Opacidade do herói nos quadros "apagados" do piscar de invulnerabilidade (1.4.2). */
    static final float HERO_BLINK_ALPHA = 0.35f;

    private void drawPlayer(Graphics2D g, Player player, GameView view, double time) {
        drawShadow(g, player);
        drawPreparedAura(g, player, view, time);
        boolean blinkHidden = player.isAlive() && player.isInvulnerable() && ((int) (time * 16) % 2 == 0);
        if (player.isAlive()) {
            deathSeenAt = -1;
        } else if (deathSeenAt < 0) {
            deathSeenAt = time;
        }
        // 1.4.1: herói "Modelo D" — quadro desenhado da referência aprovada + arma equipada na mão do quadro
        // 1.4.3: a queda usa o relógio da derrota (o da partida para quando o herói cai)
        double dead = view.getDeathSeconds() > 0 ? view.getDeathSeconds() : deathSeenAt < 0 ? 0 : time - deathSeenAt;
        HeroAnimator.Pick pick = HeroAnimator.pick(player, dead, time);
        dungeonzero.utils.HeroAtlas atlas = assets.heroAtlas();
        dungeonzero.utils.HeroAtlas.Frame[] clip = atlas.clip(pick.clip());
        if (clip == null) {
            clip = atlas.clip("idle." + HeroAnimator.group(player.getWeaponCategory()) + "."
                    + HeroAnimator.view(player.getFacing()));
        }
        dungeonzero.utils.HeroAtlas.Frame fr = clip[Math.min(pick.index(), clip.length - 1)];
        int ax = (int) Math.round(player.getCenterX()) + fr.dx();
        int ay = (int) Math.round(player.getY()) + player.getHeight() + fr.dy();
        dungeonzero.items.Weapon weapon = player.getWeapon();
        String wid = weapon == null ? null : weapon.getId();
        // 1.4.2: na invulnerabilidade o herói pisca translúcido com a arma junto (antes o corpo sumia e a arma
        // ficava sozinha no ar; o herói nunca desaparece por completo)
        java.awt.Composite blinkOld = g.getComposite();
        if (blinkHidden) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, HERO_BLINK_ALPHA));
        }
        if (fr.hasWeapon() && fr.back()) {
            drawHeroWeapon(g, atlas, wid, ax, ay, fr, false);
        }
        dungeonzero.utils.HeroAtlas.Body body = atlas.body(fr.body());
        g.drawImage(body.image(), ax + body.offX(), ay + body.offY(), null);
        if (fr.hasWeapon() && !fr.back()) {
            drawHeroWeapon(g, atlas, wid, ax, ay, fr, true);
            if (fr.handPatch() != null) {   // punho por cima do cabo
                g.drawImage(fr.handPatch().image(), ax + fr.handPatch().offX(), ay + fr.handPatch().offY(), null);
            }
        }
        g.setComposite(blinkOld);
        if (player.isBlocking()) {
            drawGuard(g, player, time);
        }
        if (player.isSwinging() && !player.isSpecialAttack() && !player.getWeaponCategory().isRanged()) {
            drawSlash(g, player);
        }
    }

    /** Arma equipada (e a segunda, nas lâminas duplas e manoplas) no ângulo e na mão do quadro. */
    private void drawHeroWeapon(Graphics2D g, dungeonzero.utils.HeroAtlas atlas, String wid, int ax, int ay,
                                dungeonzero.utils.HeroAtlas.Frame fr, boolean offFirst) {
        if (wid == null) {
            return;
        }
        if (fr.hasOffWeapon() && offFirst) {
            drawWeaponAt(g, atlas, wid, ax + fr.offHandX(), ay + fr.offHandY(), fr.offAngle());
        }
        drawWeaponAt(g, atlas, wid, ax + fr.handX(), ay + fr.handY(), fr.angle());
        if (fr.hasOffWeapon() && !offFirst) {
            drawWeaponAt(g, atlas, wid, ax + fr.offHandX(), ay + fr.offHandY(), fr.offAngle());
        }
    }

    private void drawWeaponAt(Graphics2D g, dungeonzero.utils.HeroAtlas atlas, String wid, double hx, double hy,
                              double angle) {
        dungeonzero.utils.HeroAtlas.Body w = atlas.weapon(wid, angle);
        if (w != null) {
            g.drawImage(w.image(), (int) Math.round(hx) + w.offX(), (int) Math.round(hy) + w.offY(), null);
        } else {
            drawIconWeapon(g, wid, hx, hy, angle);
        }
    }

    private final WeaponSprites weaponSprites = new WeaponSprites();
    /** Instante em que o herói caiu (quadros da morte); -1 vivo. */
    private double deathSeenAt = -1;

    /** Arma sem desenho na mão (item novo sem sprite gerado): o ícone girado em volta do cabo, na mão do quadro. */
    private void drawIconWeapon(Graphics2D g, String wid, double hx, double hy, double angle) {
        dungeonzero.items.Weapon weapon = dungeonzero.items.ItemCatalog.weapon(wid);
        WeaponSprites.Grip grip = weaponSprites.grip(wid, assets.get(weapon.getSpriteKey()));
        if (grip == null) {
            return;
        }
        double unit = 1.5 * 16.0 / grip.image().getWidth();
        java.awt.geom.AffineTransform old = g.getTransform();
        g.translate(hx, hy);
        g.rotate(Math.toRadians(angle - grip.angle()));
        g.scale(unit, unit);
        g.drawImage(grip.image(), (int) Math.round(-grip.pivotX()), (int) Math.round(-grip.pivotY()), null);
        g.setTransform(old);
    }

    /** Anel pulsante com as cores das duas frequências da habilidade preparada. */
    private void drawPreparedAura(Graphics2D g, Player player, GameView view, double time) {
        ResonanceCombination prepared = view.getResonanceState().getPrepared();
        if (prepared == null) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(time * 8);
        int alpha = (int) Math.round(120 + 100 * pulse);
        double rx = 18 + pulse * 2;
        double cx = player.getCenterX();
        double cy = player.getY() + player.getHeight() - 3;
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(2f));
        Color a = HUDColors.of(prepared.getFirst());
        Color b = HUDColors.of(prepared.getSecond());
        g.setColor(new Color(a.getRed(), a.getGreen(), a.getBlue(), alpha));
        g.draw(new Arc2D.Double(cx - rx, cy - rx * 0.4, rx * 2, rx * 0.8, time * 200, 180, Arc2D.OPEN));
        g.setColor(new Color(b.getRed(), b.getGreen(), b.getBlue(), alpha));
        g.draw(new Arc2D.Double(cx - rx, cy - rx * 0.4, rx * 2, rx * 0.8, time * 200 + 180, 180, Arc2D.OPEN));
        g.setStroke(old);
    }

    /** Arco prateado de 120° na direção travada do bloqueio. */
    private void drawGuard(Graphics2D g, Player player, double time) {
        Direction dir = player.getBlockDirection();
        double angle = switch (dir) {
            case RIGHT -> 0;
            case UP -> 90;
            case LEFT -> 180;
            case DOWN -> 270;
        };
        double half = GameConfig.BLOCK_ARC_DEGREES / 2;
        double cx = player.getCenterX();
        double cy = player.getCenterY() - 8;
        double r = 22;
        Stroke old = g.getStroke();
        int shimmer = (int) Math.round(30 * Math.sin(time * 12));
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(150, 156, 170, 200));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, angle - half, half * 2, Arc2D.OPEN));
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(225, 228, 238, 200 + Math.max(-40, Math.min(55, shimmer))));
        g.draw(new Arc2D.Double(cx - r - 2, cy - r - 2, r * 2 + 4, r * 2 + 4, angle - half, half * 2, Arc2D.OPEN));
        g.setStroke(old);
    }

    /**
     * Preparação de arma pesada: anel dourado que se fecha em volta do herói e brilho no lado oposto ao golpe
     * (a arma sendo erguida). Avisa que o golpe está comprometido.
     */
    private void drawWindup(Graphics2D g, Player player, Direction dir) {
        double p = player.getWindupProgress();
        double cx = player.getCenterX();
        double cy = player.getCenterY() - 8;
        double r = 24 - 10 * p;
        Stroke stroke = g.getStroke();
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(255, 214, 92, (int) (70 + 150 * p)));
        g.draw(new java.awt.geom.Ellipse2D.Double(cx - r, cy - r * 0.6, r * 2, r * 1.2));
        g.setStroke(stroke);
        int gx = (int) Math.round(cx - dir.getDx() * 14);
        int gy = (int) Math.round(cy - 8 - dir.getDy() * 10);
        int glow = (int) Math.round(2 + 3 * p);
        g.setColor(new Color(255, 236, 160, (int) (120 + 120 * p)));
        g.fillRect(gx - glow, gy, glow * 2 + 1, 1);
        g.fillRect(gx, gy - glow, 1, glow * 2 + 1);
        g.setColor(Color.WHITE);
        g.fillRect(gx - 1, gy - 1, 3, 3);
    }

    /**
     * Golpe comum com o visual da categoria: corte frontal (sprite), estocada (linha longa) ou arco amplo.
     * A Espada da Ressonância tinge o golpe com a frequência ativa.
     */
    private void drawSlash(Graphics2D g, Player player) {
        Direction dir = player.getAttackDirection();
        if (player.isAttackWindingUp()) {
            drawWindup(g, player, dir);
            return;
        }
        WeaponCategory category = player.getWeaponCategory();
        dungeonzero.combat.Attack swing = dungeonzero.combat.Attack.forPlayer(player); // golpe atual da sequência
        double reach = swing.getReach();
        double lateral = swing.getLateral();
        HitboxShape shape = swing.getShape();
        double bodyY = player.getCenterY() - 8;
        Composite old = g.getComposite();
        float alpha = (float) Math.max(0.2, 1 - player.getAttackProgress());
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        Color tint = resonanceTint(player);
        if (shape == HitboxShape.ARC) {
            double r = reach + player.getWidth() / 2.0;
            double angle = switch (dir) {
                case RIGHT -> 0;
                case UP -> 90;
                case LEFT -> 180;
                case DOWN -> 270;
            };
            double sweep = lateral * Math.min(1, player.getAttackProgress() * 1.6 + 0.2);
            Stroke stroke = g.getStroke();
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g.setColor(tint == null ? new Color(230, 232, 245) : tint);
            g.draw(new Arc2D.Double(player.getCenterX() - r, bodyY - r, r * 2, r * 2,
                    angle + lateral / 2 - sweep, sweep, Arc2D.OPEN));
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(255, 255, 255, 180));
            double r2 = r - 6;
            g.draw(new Arc2D.Double(player.getCenterX() - r2, bodyY - r2, r2 * 2, r2 * 2,
                    angle + lateral / 2 - sweep, sweep, Arc2D.OPEN));
            g.setStroke(stroke);
        } else if (shape == HitboxShape.LINE) {
            double start = 12;
            double end = 12 + reach * Math.min(1, player.getAttackProgress() * 2 + 0.3);
            Stroke stroke = g.getStroke();
            g.setStroke(new BasicStroke(4f));
            g.setColor(tint == null ? new Color(230, 232, 245) : tint);
            g.drawLine((int) (player.getCenterX() + dir.getDx() * start), (int) (bodyY + dir.getDy() * start),
                    (int) (player.getCenterX() + dir.getDx() * end), (int) (bodyY + dir.getDy() * end));
            g.setStroke(stroke);
        } else {
            double offset = Math.max(18, reach * 0.55 + 6);
            double side = category.isAlternating() ? (player.isLeftHandStrike() ? -8 : 8) : 0;
            double cx = player.getCenterX() + dir.getDx() * offset + (dir.getDx() == 0 ? side : 0);
            double cy = bodyY + dir.getDy() * offset + (dir.getDy() == 0 ? side : 0);
            g.drawImage(assets.slash(dir.getSpriteKey()), (int) Math.round(cx - T / 2.0),
                    (int) Math.round(cy - T / 2.0), null);
            if (tint != null) {
                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 90));
                g.fillOval((int) cx - 14, (int) cy - 14, 28, 28);
            }
        }
        g.setComposite(old);
    }

    /**
     * Selos antigos das Criptas (1.3): círculo de runas gravado no chão, com brilho frio enquanto não foi usado.
     * Gasto, fica só o desenho apagado.
     */
    private void drawSeals(Graphics2D g, Room room, double time) {
        if (room.getSeals().isEmpty()) {
            return;
        }
        Stroke old = g.getStroke();
        for (dungeonzero.dungeon.CryptSeal seal : room.getSeals()) {
            double cx = seal.centerX();
            double cy = seal.centerY();
            boolean live = !seal.isUsed();
            double pulse = live ? 0.5 + 0.5 * VisualComfort.blink(time, 2.2) : 0;
            int a = live ? (int) (120 + 90 * pulse) : 70;
            g.setStroke(new BasicStroke(2f));
            g.setColor(live ? new Color(150, 200, 230, a) : new Color(70, 66, 80, a));
            g.draw(new java.awt.geom.Ellipse2D.Double(cx - 14, cy - 9, 28, 18));
            g.setStroke(new BasicStroke(1f));
            g.draw(new java.awt.geom.Ellipse2D.Double(cx - 9, cy - 6, 18, 12));
            for (int i = 0; i < 6; i++) {
                double ang = i * Math.PI / 3 + (live ? time * 0.3 : 0);
                int x1 = (int) Math.round(cx + Math.cos(ang) * 9);
                int y1 = (int) Math.round(cy + Math.sin(ang) * 6);
                int x2 = (int) Math.round(cx + Math.cos(ang) * 14);
                int y2 = (int) Math.round(cy + Math.sin(ang) * 9);
                g.drawLine(x1, y1, x2, y2);
            }
            if (live) {
                g.setColor(new Color(200, 235, 255, (int) (60 + 60 * pulse)));
                g.fillOval((int) cx - 3, (int) cy - 2, 6, 4);
            }
        }
        g.setStroke(old);
    }

    /** Virotes da besta e golpes das habilidades de arma (1.3), por cima das entidades. */
    private void drawWeaponFx(Graphics2D g, GameView view) {
        Stroke old = g.getStroke();
        for (dungeonzero.combat.WeaponAbilitySystem.Bolt b : view.getPlayerBolts()) {
            int x = (int) Math.round(b.getX());
            int y = (int) Math.round(b.getY());
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(120, 78, 44));
            g.drawLine((int) Math.round(x - b.getVx() * 10), (int) Math.round(y - b.getVy() * 10), x, y);
            g.setColor(new Color(225, 228, 238));
            g.fillRect(x - 1, y - 1, 3, 3);
        }
        Composite oldComposite = g.getComposite();
        for (dungeonzero.combat.WeaponAbilitySystem.StrikeFx fx : view.getWeaponStrikeFx()) {
            float alpha = (float) Math.max(0.05, fx.getLifeFraction());
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            double r = fx.getRadius();
            Direction d = fx.getDirection();
            double angle = switch (d) {
                case RIGHT -> 0;
                case UP -> 90;
                case LEFT -> 180;
                case DOWN -> 270;
            };
            Color c = abilityColor(fx.getCategory());
            switch (fx.getShape()) {
                case ARC -> {
                    double ext = Math.min(360, fx.getWidth());
                    g.setStroke(new BasicStroke(6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                    g.setColor(c);
                    g.draw(new Arc2D.Double(fx.getX() - r, fx.getY() - r, r * 2, r * 2, angle - ext / 2, ext,
                            ext >= 359 ? Arc2D.OPEN : Arc2D.OPEN));
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(new Color(255, 255, 255, 170));
                    double r2 = r - 7;
                    g.draw(new Arc2D.Double(fx.getX() - r2, fx.getY() - r2, r2 * 2, r2 * 2, angle - ext / 2, ext,
                            Arc2D.OPEN));
                }
                case LINE -> {
                    g.setStroke(new BasicStroke((float) Math.max(4, fx.getWidth() * 0.5), BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g.setColor(c);
                    g.drawLine((int) fx.getX(), (int) fx.getY(), (int) (fx.getX() + d.getDx() * r),
                            (int) (fx.getY() + d.getDy() * r));
                    g.setStroke(new BasicStroke(1.5f));
                    g.setColor(new Color(255, 255, 255, 200));
                    g.drawLine((int) fx.getX(), (int) fx.getY(), (int) (fx.getX() + d.getDx() * r),
                            (int) (fx.getY() + d.getDy() * r));
                }
                case FRONT -> {
                    double cx = fx.getX() + d.getDx() * r * 0.6;
                    double cy = fx.getY() + d.getDy() * r * 0.6;
                    double w = Math.max(18, fx.getWidth());
                    g.setStroke(new BasicStroke(4f));
                    g.setColor(c);
                    g.draw(new Arc2D.Double(cx - w / 2, cy - w / 2, w, w, angle - 70, 140, Arc2D.OPEN));
                }
            }
        }
        g.setComposite(oldComposite);
        g.setStroke(old);
    }

    private static final float[] CHARGE_TRAIL_ALPHA = {0.32f, 0.2f, 0.1f};
    private static final int CHARGE_TRAIL_STEP = 13;

    /**
     * 1.4.4: rastro da investida vertical — cópias translúcidas do quadro atual para trás, ao longo da direção
     * travada da investida (a mesma da linha de aviso). Sem estado: nada a guardar nem a limpar.
     */
    private static void drawChargeTrail(Graphics2D g, BufferedImage sprite, int x, int y, double dx, double dy) {
        Composite old = g.getComposite();
        for (int k = CHARGE_TRAIL_ALPHA.length; k >= 1; k--) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, CHARGE_TRAIL_ALPHA[k - 1]));
            g.drawImage(sprite, x - (int) Math.round(dx * CHARGE_TRAIL_STEP * k),
                    y - (int) Math.round(dy * CHARGE_TRAIL_STEP * k), null);
        }
        g.setComposite(old);
    }

    /** Cor do rastro de cada família de arma (metal claro, impacto quente, haste azulada). */
    private static Color abilityColor(WeaponCategory c) {
        return switch (c) {
            case HAMMER, FLAIL, GAUNTLETS, AXE -> new Color(255, 196, 120);
            case SPEAR, HALBERD, RAPIER, CROSSBOW -> new Color(170, 210, 255);
            case SCYTHE -> new Color(200, 170, 255);
            default -> new Color(232, 234, 246);
        };
    }

    /** Cor da Espada da Ressonância conforme a frequência ativa (ou null para as demais armas). */
    private Color resonanceTint(Player player) {
        if (player.getWeapon() == null || player.getWeapon().getEffect() != WeaponEffect.RESONANCE_FOCUS) {
            return null;
        }
        java.util.Set<dungeonzero.combat.ResonanceType> active = currentResonance == null ? java.util.Set.of()
                : currentResonance.getActiveTypes();
        if (active.contains(dungeonzero.combat.ResonanceType.RED)) {
            return Palette.RES_RED;
        }
        if (active.contains(dungeonzero.combat.ResonanceType.BLUE)) {
            return Palette.RES_BLUE;
        }
        if (active.contains(dungeonzero.combat.ResonanceType.GRAY)) {
            return Palette.RES_GRAY;
        }
        return Palette.AI_VIOLET;
    }

    private void drawEnemy(Graphics2D g, Enemy enemy) {
        int ex = (int) Math.round(enemy.getX());
        int ey = (int) Math.round(enemy.getY());
        if (enemy.isBoss()) {
            ArenaRenderer.drawBossAura(g, enemy, cachedBiome, cachedFloor,
                    enemy.getAnimation() != null ? enemy.getAnimation().getSet().getSourceWidth() : 48, ambientTime);
        }
        drawShadow(g, enemy);
        AnimationController anim = enemy.getAnimation();
        BufferedImage sprite;
        int size;
        int sx;
        int sy;
        int drawX;
        int drawY;
        String pose = enemy.poseSpriteOverride(); // 1.4.3: golpes desenhados à mão dos chefes das Cavernas
        if (anim != null && pose == null) {
            // Quadro da folha de animação: os pés ficam na âncora; as marcas (barras, alerta) usam a caixa do corpo.
            AnimationSet set = anim.getSet();
            boolean left = enemy.isFacingLeft();
            boolean flash = enemy.isHurtFlashing() && anim.getState() != AnimationState.HURT // o dano já tem clarão
                    && !VisualComfort.isReduceFlashes();
            AssetManager.AnimFrame frame = assets.animationSprite(set, anim.getClip().row(), anim.getFrame(), left,
                    flash); // 1.4.1: quadro recortado + deslocamento na célula
            sprite = frame.image();
            int footX = (int) Math.round(enemy.getCenterX());
            int footY = ey + enemy.getHeight() + 1;
            drawX = footX - (left ? set.getMirroredAnchorX() : set.getAnchorX()) + frame.offX();
            drawY = footY - set.getAnchorY() + frame.offY();
            size = set.getSourceWidth();
            sx = footX - size / 2;
            sy = footY - set.getSourceHeight();
        } else {
            sprite = assets.enemy(pose != null ? pose : enemy.getSpriteKey(), enemy.isFacingLeft(),
                    enemy.isHurtFlashing() && !VisualComfort.isReduceFlashes());
            size = sprite.getWidth(); // 32 px nos inimigos comuns, 48 px no Guardião
            sx = ex + (enemy.getWidth() - size) / 2;
            sy = ey + enemy.getHeight() - sprite.getHeight() + 1;
            drawX = sx;
            drawY = sy;
        }
        if (enemy.isWindingUp()) {
            drawX += (int) Math.round(Math.sin(enemy.getCenterX() + System.nanoTime() / 2.0e7));
        }
        if (enemy instanceof dungeonzero.entities.caverns.CavernBoss cb && cb.getPose()
                == dungeonzero.entities.caverns.CavernBoss.Pose.CHARGING && cb.isVerticalCharge()) {
            drawChargeTrail(g, sprite, drawX, drawY, cb.getChargeDirX(), cb.getChargeDirY());
        }
        if (enemy.isElite()) {
            drawEliteUnder(g, enemy, sprite, drawX, drawY);
        } else {
            drawRim(g, sprite, drawX, drawY);
        }
        g.drawImage(sprite, drawX, drawY, null);
        if (enemy.isBoss() && enemy.isAlive() && HUD.isVulnerable(enemy)) {
            drawVulnerableMark(g, enemy.getCenterX(), sy - 8, ambientTime);
        }
        if (enemy.isWarded()) {
            double pulse = 0.5 + 0.5 * Math.sin(enemy.getAnimationTime() * 8);
            g.setColor(new Color(150, 230, 255, (int) (70 + 80 * pulse)));
            g.drawRect(sx + 1, sy + 1, size - 3, ey + enemy.getHeight() + 1 - sy - 3);
            g.setColor(new Color(220, 250, 255, (int) (110 + 100 * pulse)));
            g.fillRect(sx + size / 2 - 1, sy - 2, 3, 3);
        }
        if (enemy.isCommanded()) {
            g.setColor(COMMAND_MARK);
            int mx = sx + size / 2;
            g.fillRect(mx - 2, sy - 9, 5, 1);
            g.fillRect(mx - 1, sy - 8, 3, 1);
            g.fillRect(mx, sy - 7, 1, 1);
        }
        if (enemy.isWindingUp()) {
            BufferedImage mark = assets.get("exclaim");
            g.drawImage(mark, sx + (size - mark.getWidth()) / 2, sy - mark.getHeight() - 4, null);
        }
        if (enemy.isSlowed()) {
            BufferedImage frost = assets.get("frost");
            g.drawImage(frost, sx + size - frost.getWidth() / 2, sy - 2, null);
        }
        if (enemy.getHp() < enemy.getMaxHp()) {
            int barX = sx + (size - ENEMY_BAR_WIDTH) / 2;
            int barY = sy - 4;
            g.setColor(Palette.ENEMY_HP_BACK);
            g.fillRect(barX - 1, barY - 1, ENEMY_BAR_WIDTH + 2, 5);
            g.setColor(Palette.ENEMY_HP_FILL);
            g.fillRect(barX, barY, (int) Math.round(ENEMY_BAR_WIDTH * enemy.getHp() / (double) enemy.getMaxHp()), 3);
        }
        drawPosture(g, enemy, sx, sy, size);
        if (enemy.isElite() && enemy.isAggro()) {
            g.setFont(ELITE_FONT);
            String title = enemy.getElite().getDisplayName();
            int tw = g.getFontMetrics().stringWidth(title);
            int ty = (int) Math.round(enemy.getY() + enemy.getHeight()) + 11; // abaixo dos pés: não disputa o topo
            g.setColor(Palette.UI_SHADOW);
            g.drawString(title, sx + (size - tw) / 2 + 1, ty + 1);
            g.setColor(new Color(enemy.getElite().color(), true));
            g.drawString(title, sx + (size - tw) / 2, ty);
        }
    }

    /**
     * Elite: contorno de 1 px na cor do modificador (silhueta do sprite) e, no Comandante, anel pulsante nos pés.
     * O contorno é gerado uma vez por sprite e cor.
     */
    private void drawEliteUnder(Graphics2D g, Enemy enemy, BufferedImage sprite, int sx, int sy) {
        int color = enemy.getElite().color();
        if (enemy.getElite() == EliteModifier.COMMANDER) {
            double pulse = 0.5 + 0.5 * Math.sin(enemy.getAnimationTime() * 4);
            g.setColor(new Color(255, 212, 92, (int) (60 + 80 * pulse)));
            double r = 18 + 3 * pulse;
            g.draw(new java.awt.geom.Ellipse2D.Double(enemy.getCenterX() - r, enemy.getY() + enemy.getHeight() - r * 0.4,
                    r * 2, r * 0.8));
        }
        BufferedImage outline = outlines.computeIfAbsent(new OutlineKey(sprite, color), k -> silhouette(sprite, color));
        g.drawImage(outline, sx - 1, sy, null);
        g.drawImage(outline, sx + 1, sy, null);
        g.drawImage(outline, sx, sy - 1, null);
        g.drawImage(outline, sx, sy + 1, null);
    }

    /**
     * Contorno de leitura (1.4.2): 1 px claro e translúcido em volta da silhueta, para os inimigos escuros não se
     * fundirem ao chão escuro das Cavernas e da Fundição. É bem mais fraco que o contorno colorido dos elites (que
     * continua sendo o único contorno opaco) e não altera o sprite.
     */
    private void drawRim(Graphics2D g, BufferedImage sprite, int sx, int sy) {
        int color = cachedBiome == Biome.FOUNDRY ? RIM_FOUNDRY : RIM_CAVERNS;
        BufferedImage rim = outlines.computeIfAbsent(new OutlineKey(sprite, color), k -> silhouette(sprite, color));
        g.drawImage(rim, sx - 1, sy, null);
        g.drawImage(rim, sx + 1, sy, null);
        g.drawImage(rim, sx, sy - 1, null);
        g.drawImage(rim, sx, sy + 1, null);
    }

    /**
     * 1.4.3: marca de vulnerabilidade sobre a cabeça do chefe (dois chevrons dourados pulsando): a informação mais
     * importante da luta fica onde o jogador já está olhando, sem texto.
     */
    private static void drawVulnerableMark(Graphics2D g, double cx, double y, double time) {
        double bob = Math.sin(time * 6) * 2;
        int a = (int) (160 + 90 * VisualComfort.blink(time, 6));
        int x = (int) Math.round(cx);
        int top = (int) Math.round(y + bob);
        for (int k = 0; k < 2; k++) {
            int yy = top + k * 5;
            g.setColor(new Color(0, 0, 0, a / 2));
            g.fillPolygon(new int[]{x - 7, x, x + 7, x + 7, x, x - 7}, new int[]{yy + 1, yy + 6, yy + 1, yy + 4, yy + 9, yy + 4}, 6);
            g.setColor(new Color(255, 214, 92, a));
            g.fillPolygon(new int[]{x - 6, x, x + 6, x + 6, x, x - 6}, new int[]{yy, yy + 5, yy, yy + 2, yy + 7, yy + 2}, 6);
        }
    }

    /** Cores do contorno de leitura (ARGB com a opacidade embutida): frio nas Cavernas, quente na Fundição. */
    static final int RIM_CAVERNS = 0x4CCFC6E6;
    static final int RIM_FOUNDRY = 0x4CE6D6BE;

    private record OutlineKey(BufferedImage sprite, int color) {
        @Override
        public boolean equals(Object o) {
            return o instanceof OutlineKey k && k.sprite == sprite && k.color == color;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(sprite) * 31 + color;
        }
    }

    private static BufferedImage silhouette(BufferedImage sprite, int color) {
        BufferedImage out = new BufferedImage(sprite.getWidth(), sprite.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int rgb = color & 0x00FFFFFF;
        int alpha = color >>> 24 == 0 ? 0xFF : color >>> 24; // elites: cor sem alfa (opaca); contorno de leitura: alfa
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                if ((sprite.getRGB(x, y) >>> 24) > 40) {
                    out.setRGB(x, y, alpha << 24 | rgb);
                }
            }
        }
        return out;
    }

    /** Barra de postura (dourada) e estrelas girando enquanto a postura está quebrada. */
    private void drawPosture(Graphics2D g, Enemy enemy, int sx, int sy, int size) {
        if (!enemy.hasPosture()) {
            return;
        }
        int barX = sx + (size - ENEMY_BAR_WIDTH) / 2;
        int barY = sy + 1;
        if (enemy.isPostureBroken()) {
            double t = enemy.getAnimationTime() * 6;
            g.setColor(Palette.CRITICAL_TEXT);
            for (int i = 0; i < 3; i++) {
                double a = t + i * Math.PI * 2 / 3;
                int px = (int) Math.round(sx + size / 2.0 + Math.cos(a) * 9);
                int py = (int) Math.round(sy - 10 + Math.sin(a) * 3);
                g.fillRect(px - 1, py, 3, 1);
                g.fillRect(px, py - 1, 1, 3);
            }
            return;
        }
        if (enemy.getPosture() <= 0) {
            return;
        }
        g.setColor(Palette.ENEMY_HP_BACK);
        g.fillRect(barX - 1, barY - 1, ENEMY_BAR_WIDTH + 2, 4);
        g.setColor(enemy.isPostureImmune() ? Palette.UI_TEXT_MUTED : Palette.POSTURE_FILL);
        g.fillRect(barX, barY, (int) Math.round(ENEMY_BAR_WIDTH * enemy.getPosture() / enemy.getMaxPosture()), 2);
    }

    private void drawProjectile(Graphics2D g, Projectile projectile) {
        if (projectile.getOwner() != null) {
            drawThreatTrail(g, projectile);
        }
        if (projectile.isHarpoon() || projectile.isChain()) {
            foundry.drawProjectile(g, projectile);
            return;
        }
        if (AIIndicatorRenderer.isArcane(projectile)) {
            aiIndicators.drawArcaneBolt(g, projectile);
            return;
        }
        if (projectile.isCrystal()) {
            drawCrystalShard(g, projectile);
            return;
        }
        BufferedImage arrow = assets.get("arrow");
        AffineTransform old = g.getTransform();
        g.translate(projectile.getCenterX(), projectile.getCenterY());
        g.rotate(projectile.getAngle());
        g.drawImage(arrow, -arrow.getWidth() / 2, -arrow.getHeight() / 2, null);
        g.setTransform(old);
    }

    /**
     * 1.4.3: rastro curto atrás dos projéteis inimigos (três pontos que somem) e sombra escura embaixo: o projétil se
     * destaca do chão e mostra a direção, sem brilho excessivo. Os do jogador não ganham rastro (não são ameaça).
     */
    private void drawThreatTrail(Graphics2D g, Projectile p) {
        double a = p.getAngle();
        double cx = p.getCenterX();
        double cy = p.getCenterY();
        g.setColor(new Color(0, 0, 0, 90));
        g.fillOval((int) Math.round(cx - 4), (int) Math.round(cy + 3), 8, 3);
        for (int k = 1; k <= 3; k++) {
            int x = (int) Math.round(cx - Math.cos(a) * 5 * k);
            int y = (int) Math.round(cy - Math.sin(a) * 5 * k);
            g.setColor(new Color(255, 214, 150, 150 - 40 * k));
            g.fillRect(x - 1, y - 1, 3 - (k > 1 ? 1 : 0), 3 - (k > 1 ? 1 : 0));
        }
    }

    /** Estilhaço de cristal: losango violeta com brilho claro, girado na direção do voo. */
    private void drawCrystalShard(Graphics2D g, Projectile projectile) {
        AffineTransform old = g.getTransform();
        g.translate(projectile.getCenterX(), projectile.getCenterY());
        g.rotate(projectile.getAngle());
        java.awt.Polygon shard = new java.awt.Polygon(new int[]{-6, 0, 7, 0}, new int[]{0, -3, 0, 3}, 4);
        g.setColor(new Color(60, 20, 90));
        g.fillPolygon(new java.awt.Polygon(new int[]{-7, 0, 8, 0}, new int[]{0, -4, 0, 4}, 4));
        g.setColor(new Color(180, 92, 255));
        g.fillPolygon(shard);
        g.setColor(new Color(236, 210, 255));
        g.fillRect(0, -1, 4, 1);
        g.setTransform(old);
    }

    /** Baús e fonte de cura: objetos sólidos desenhados sobre o tile (o estado muda durante a partida). */
    private void drawRoomObjects(Graphics2D g, Room room) {
        for (Chest chest : room.getChests()) {
            BufferedImage sprite = assets.get(chest.isOpened() ? "chest_open" : "chest_closed");
            int x = chest.getCol() * T;
            int y = chest.getRow() * T + T - sprite.getHeight();
            g.setColor(Palette.ENTITY_SHADOW);
            g.fillOval(x + 2, chest.getRow() * T + T - 6, T - 4, 8);
            g.drawImage(sprite, x, y, null);
        }
        Fountain fountain = room.getFountain();
        if (fountain != null) {
            BufferedImage sprite = assets.get(fountain.isUsed() ? "fountain_empty" : "fountain_full");
            int x = fountain.getCol() * T;
            int y = fountain.getRow() * T + T - sprite.getHeight();
            g.setColor(Palette.ENTITY_SHADOW);
            g.fillOval(x, fountain.getRow() * T + T - 6, T, 8);
            g.drawImage(sprite, x, y, null);
        }
    }

    /** Item no chão: brilho na cor da raridade, sombra e ícone em 24 px flutuando. */
    private void drawItemDrop(Graphics2D g, ItemDrop drop) {
        BufferedImage sprite = assets.get(drop.getItem().getSpriteKey());
        int size = 24;
        int cx = (int) Math.round(drop.getCenterX());
        int cy = (int) Math.round(drop.getCenterY() + drop.getBobOffset());
        Color glow = HUDColors.of(drop.getItem().getRarity());
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) (0.18 + 0.22 * drop.getGlow())));
        g.setColor(glow);
        g.fillOval(cx - 15, cy - 13, 30, 26);
        g.setComposite(old);
        g.setColor(Palette.ENTITY_SHADOW);
        g.fillOval((int) drop.getX(), (int) (drop.getY() + drop.getHeight() - 3), drop.getWidth(), 6);
        g.drawImage(sprite, cx - size / 2, cy - size / 2 - 2, size, size, null);
    }

    private void drawCoin(Graphics2D g, GoldCoin coin) {
        BufferedImage sprite = assets.get("coin_" + coin.getAnimationFrame());
        int x = (int) Math.round(coin.getCenterX() - sprite.getWidth() / 2.0);
        int y = (int) Math.round(coin.getCenterY() - sprite.getHeight() / 2.0 + coin.getBobOffset());
        g.setColor(Palette.ENTITY_SHADOW);
        g.fillOval((int) coin.getX(), (int) (coin.getY() + coin.getHeight() - 2), coin.getWidth(), 4);
        g.drawImage(sprite, x, y, null);
    }

    /** Sombras por largura, desenhadas uma vez (a elipse translúcida alocava buffers do Java2D a cada quadro). */
    private final java.util.Map<Integer, BufferedImage> shadows = new java.util.HashMap<>();

    private void drawShadow(Graphics2D g, Entity entity) {
        int w = Math.max(1, entity.getWidth());
        BufferedImage shadow = shadows.computeIfAbsent(w, width -> {
            BufferedImage img = new BufferedImage(width + 1, 9, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = img.createGraphics();
            sg.setRenderingHints(g.getRenderingHints());
            sg.setColor(Palette.ENTITY_SHADOW);
            sg.fillOval(0, 0, width, 8);
            sg.dispose();
            return img;
        });
        g.drawImage(shadow, (int) Math.round(entity.getX()), (int) Math.round(entity.getY() + entity.getHeight() - 6),
                null);
    }

    /** Sprites de 32x32 ficam centralizados na caixa de colisão e apoiados na base dela. */
    private static int spriteX(int hitboxX, int hitboxWidth) {
        return hitboxX + (hitboxWidth - T) / 2;
    }

    private static int spriteY(int hitboxY, int hitboxHeight) {
        return hitboxY + hitboxHeight - T + 1;
    }

    // ---------- Efeitos e luz ----------

    private void drawLighting(Graphics2D g, Room room, Player player, boolean exitUnlocked, double time) {
        lights.clear();
        for (Point p : room.getTorchTiles()) {
            double flicker = Math.sin(time * 9 + p.x * 1.7) * 6 + Math.sin(time * 23 + p.x) * 3;
            lights.add(new LightSource(p.x * T + T / 2.0, p.y * T + 10, TORCH_LIGHT_RADIUS + flicker, 1.0));
        }
        lights.add(new LightSource(player.getCenterX(), player.getCenterY() - 8, PLAYER_LIGHT_RADIUS, 0.85));
        List<Point> stairs = stairsTiles(room);
        for (Point s : stairs) {
            double radius = exitUnlocked ? 130 + Math.sin(time * 4) * 8 : 80;
            lights.add(new LightSource(s.x * T + T / 2.0, s.y * T + T / 2.0, radius, exitUnlocked ? 0.9 : 0.5));
        }
        // Itens no chão, baús fechados e a fonte cheia brilham um pouco: ficam visíveis no escuro.
        for (ItemDrop drop : room.getItems()) {
            lights.add(new LightSource(drop.getCenterX(), drop.getCenterY(), 46, 0.55));
        }
        for (Chest chest : room.getChests()) {
            if (!chest.isOpened()) {
                lights.add(new LightSource(chest.getCol() * T + T / 2.0, chest.getRow() * T + T / 2.0, 70, 0.6));
            }
        }
        Fountain fountain = room.getFountain();
        if (fountain != null && !fountain.isUsed()) {
            lights.add(new LightSource(fountain.getCol() * T + T / 2.0, fountain.getRow() * T + T / 2.0, 90, 0.7));
        }
        for (Decoration decoration : room.getDecorations()) {
            Decoration.Light light = decoration.getLight();
            if (light != null) {
                double flicker = Math.sin(time * 7 + decoration.getX() * 0.1) * 5;
                lights.add(new LightSource(decoration.getX() + light.offsetX(), decoration.getY() + light.offsetY(),
                        light.radius() + flicker, light.intensity()));
            }
        }
        if (cavernTiles) {
            // Cavernas: o cristal brilha. Áreas contaminadas e os cristais dos inimigos emitem luz violeta fraca,
            // o que também deixa os perigos e as criaturas escuras legíveis no escuro.
            // Custo medido na 1.4.1 (andar 30): cada luz recorta a máscara de iluminação pixel a pixel. A onda de
            // choque crescia como um disco de luz de até ~300 px de raio (10–19 ms por quadro só nisso) e a varredura
            // do Axioma somava ~190 luzes. A onda (um anel, já desenhada clara) e a varredura não acendem luz; as
            // demais luzes de perigos têm raio e quantidade limitados — as áreas continuam desenhadas normalmente.
            int hazardLights = 0;
            for (Hazard h : room.getHazards()) {
                if (!h.isWarning() && !h.isSweep() && h.getKind() != Hazard.Kind.SHOCKWAVE
                        && hazardLights < MAX_HAZARD_LIGHTS) {
                    lights.add(new LightSource(h.getX(), h.getY(), Math.min(MAX_HAZARD_LIGHT_RADIUS,
                            h.getRadius() * 1.5), 0.5));
                    hazardLights++;
                }
            }
            for (Enemy e : room.getEnemies()) {
                if (e.isAlive()) {
                    double radius = e.isBoss() ? 110 : e.isStructure() ? 60 : 46;
                    lights.add(new LightSource(e.getCenterX(), e.getCenterY() - (e.isBoss() ? 30 : 10), radius,
                            e.isBoss() ? 0.6 : 0.4));
                }
            }
        }
        if (!cavernTiles && !room.isSafeZone()) {
            // Criptas e Fundição (1.3): um brilho fraco nos inimigos, para nunca lutar contra uma silhueta invisível.
            for (Enemy e : room.getEnemies()) {
                if (e.isAlive()) {
                    lights.add(new LightSource(e.getCenterX(), e.getCenterY() - 8, e.isBoss() ? 90 : 38,
                            e.isBoss() ? 0.45 : 0.3));
                }
            }
        }
        lights.addAll(ArenaRenderer.lights(room, cachedFloor, time)); // 1.4.3: luzes das estruturas da arena
        int shotLights = 0; // 1.4.3: projéteis inimigos acendem uma luz pequena (limitada a 12 por quadro)
        for (Projectile shot : room.getProjectiles()) {
            if (shot.isAlive() && shot.getOwner() != null && shotLights++ < MAX_PROJECTILE_LIGHTS) {
                lights.add(new LightSource(shot.getCenterX(), shot.getCenterY(), PROJECTILE_LIGHT_RADIUS, 0.45));
            }
        }
        if (room.isSafeZone()) { // iluminação quente do Santuário: os balcões ficam sempre visíveis
            for (Merchant merchant : room.getMerchants()) {
                lights.add(new LightSource(merchant.getCenterX(), merchant.getAnchorY() - 30, 170, 0.8));
            }
            lights.add(new LightSource(room.getWidthPx() / 2.0, 13 * T, 260, 0.75));
        }
        lighting.render(g, lights, room.getWidthPx(), room.getHeightPx(),
                room.isSafeZone() ? Palette.SANCTUARY_DARKNESS
                        : VisualComfort.darkness(ArenaRenderer.darkness(room, cachedFloor,
                        cachedBiome == Biome.FOUNDRY ? Palette.FOUNDRY_DARKNESS
                        : cavernTiles ? Palette.CAVERN_DARKNESS : Palette.AMBIENT_DARKNESS)));
        for (Decoration decoration : room.getDecorations()) {
            Decoration.Light light = decoration.getLight();
            if (light != null && light.glowRgb() != 0) {
                Color c = new Color(light.glowRgb());
                lighting.renderGlow(g, decoration.getX() + light.offsetX(), decoration.getY() + light.offsetY(),
                        light.radius() * 0.45, new Color(c.getRed(), c.getGreen(), c.getBlue(), 55));
            }
        }
        // 1.4.4: brilho colorido das peças da arena (velas frias, braseiros, cogumelos, cristais), sobre a escuridão
        for (ArenaRenderer.Glow glow : ArenaRenderer.glows(room, cachedFloor, time)) {
            lighting.renderGlow(g, glow.x(), glow.y(), glow.radius(), glow.color());
        }
        for (ItemDrop drop : room.getItems()) {
            lighting.renderGlow(g, drop.getCenterX(), drop.getCenterY(), 26 + drop.getGlow() * 6,
                    HUDColors.withAlpha(HUDColors.of(drop.getItem().getRarity()), 70));
        }
        if (fountain != null && !fountain.isUsed()) {
            lighting.renderGlow(g, fountain.getCol() * T + T / 2.0, fountain.getRow() * T + T / 2.0, 50,
                    HUDColors.withAlpha(Palette.RES_BLUE, 60));
        }
        for (Point p : room.getTorchTiles()) {
            double pulse = 110 + Math.sin(time * 11 + p.x) * 6;
            lighting.renderGlow(g, p.x * T + T / 2.0, p.y * T + 10, pulse, Palette.TORCH_GLOW);
        }
        for (Point s : stairs) {
            lighting.renderGlow(g, s.x * T + T / 2.0, s.y * T + T / 2.0, 70,
                    exitUnlocked ? Palette.EXIT_GLOW : Palette.SEAL_GLOW);
        }
    }

    private static List<Point> stairsTiles(Room room) {
        List<Point> result = new ArrayList<>();
        for (int row = 0; row < room.getRows(); row++) {
            for (int col = 0; col < room.getCols(); col++) {
                if (room.getTile(col, row) == Tile.STAIRS) {
                    result.add(new Point(col, row));
                }
            }
        }
        return result;
    }

    // ---------- Imagem estática da sala ----------

    /** Desenha piso, paredes (face ou topo), pilares, passagens e sombras de contato em uma imagem. */
    private BufferedImage buildRoomImage(Room room) {
        // 1.4: reaproveita a imagem da sala anterior (mesmo tamanho). Uma imagem nova a cada porta era um objeto
        // "humongous" (2,3 MB) para o G1 e disparava coletas de 25 ms justamente na troca de sala (DESEMPENHO.md).
        BufferedImage img = roomImage;
        if (img == null || img.getWidth() != room.getWidthPx() || img.getHeight() != room.getHeightPx()) {
            img = new BufferedImage(room.getWidthPx(), room.getHeightPx(), BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            for (int row = 0; row < room.getRows(); row++) {
                for (int col = 0; col < room.getCols(); col++) {
                    drawTile(g, room, col, row);
                }
            }
            ArenaRenderer.paintFloor(g, room, cachedBiome, cachedFloor); // 1.4.2: arena gravada no piso
            ArenaRenderer.paintGrade(g, room, cachedFloor); // 1.4.3: paleta da arena
            ArenaRenderer.paintArchitecture(g, room, cachedFloor); // 1.4.3: composição própria de cada arena
            for (int row = 0; row < room.getRows(); row++) {
                for (int col = 0; col < room.getCols(); col++) {
                    drawContactShadows(g, room, col, row);
                    drawObstacleEdges(g, room, col, row);
                }
            }
            for (Direction side : room.getDoors().keySet()) {
                drawPassageDarkness(g, side);
            }
            // Decorações estáticas do chão e da parede entram na imagem da sala (desenhadas uma vez).
            for (Decoration.Layer layer : new Decoration.Layer[]{Decoration.Layer.FLOOR, Decoration.Layer.WALL}) {
                for (Decoration decoration : room.getDecorations()) {
                    if (decoration.getLayer() == layer && decoration.getFrames() == 1) {
                        g.drawImage(assets.get(decoration.getSpriteKey()), (int) Math.round(decoration.getX()),
                                (int) Math.round(decoration.getY()), null);
                    }
                }
            }
            ArenaRenderer.paintVignette(g, room, cachedFloor);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Prefixo das texturas do bioma da sala em cache ("" nas Criptas, "cave_" nas Cavernas). */
    private String tilePrefix() {
        return cachedBiome.getTilePrefix();
    }

    private void drawTile(Graphics2D g, Room room, int col, int row) {
        Tile tile = room.getTile(col, row);
        int x = col * T;
        int y = row * T;
        if (!tile.isWall()) {
            g.drawImage(assets.get(tilePrefix() + "floor_" + floorVariant(col, row)), x, y, null);
            if (tile == Tile.MOLTEN) {
                g.drawImage(assets.get("foundry_molten_" + ((col + row) % 2)), x, y, null);
            } else if (tile == Tile.PILLAR) {
                // 1.4: obstáculo com a arte do bioma (coluna/estátua/sarcófago, cristal/rocha/raiz, máquina/prensa/canos)
                g.drawImage(assets.get(dungeonzero.dungeon.BiomeDecor.pillarKey(cachedBiome, col, row)), x, y, null);
            } else if (tile == Tile.STAIRS) {
                g.drawImage(assets.get("stairs"), x, y, null);
            }
            return;
        }
        boolean faceVisible = !room.getTile(col, row + 1).isWall();
        if (faceVisible) {
            g.drawImage(assets.get(tilePrefix() + "wall_face"), x, y, null);
            return;
        }
        g.drawImage(assets.get(tilePrefix() + "wall_top"), x, y, null);
        g.setColor(Palette.WALL_RIM);
        int rim = GameConfig.PIXEL_SCALE;
        if (!room.getTile(col - 1, row).isWall() && col > 0) {
            g.fillRect(x, y, rim, T);
        }
        if (!room.getTile(col + 1, row).isWall() && col < room.getCols() - 1) {
            g.fillRect(x + T - rim, y, rim, T);
        }
        if (!room.getTile(col, row - 1).isWall() && row > 0) {
            g.fillRect(x, y, T, rim);
        }
    }

    /** Escurece a passagem da porta em direção ao lado de fora, sugerindo o corredor. */
    private static void drawPassageDarkness(Graphics2D g, Direction side) {
        Color dark = new Color(6, 4, 10, 255);
        Color clear = new Color(6, 4, 10, 40);
        List<Point> tiles = Door.tilesFor(side);
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = 0;
        int maxY = 0;
        for (Point p : tiles) {
            minX = Math.min(minX, p.x * T);
            minY = Math.min(minY, p.y * T);
            maxX = Math.max(maxX, p.x * T + T);
            maxY = Math.max(maxY, p.y * T + T);
        }
        GradientPaint paint = switch (side) {
            case UP -> new GradientPaint(0, minY, dark, 0, maxY, clear);
            case DOWN -> new GradientPaint(0, maxY, dark, 0, minY, clear);
            case LEFT -> new GradientPaint(minX, 0, dark, maxX, 0, clear);
            case RIGHT -> new GradientPaint(maxX, 0, dark, minX, 0, clear);
        };
        g.setPaint(paint);
        g.fillRect(minX, minY, maxX - minX, maxY - minY);
    }

    private void drawContactShadows(Graphics2D g, Room room, int col, int row) {
        if (room.getTile(col, row).isWall()) {
            return;
        }
        int x = col * T;
        int y = row * T;
        if (room.getTile(col, row - 1).isWall()) {
            g.setPaint(new GradientPaint(x, y, new Color(0, 0, 0, 120), x, y + 12, new Color(0, 0, 0, 0)));
            g.fillRect(x, y, T, 12);
        }
        if (room.getTile(col - 1, row).isWall()) {
            g.setPaint(new GradientPaint(x, y, new Color(0, 0, 0, 80), x + 6, y, new Color(0, 0, 0, 0)));
            g.fillRect(x, y, 6, T);
        }
        if (room.getTile(col, row - 1) == Tile.PILLAR) {
            g.setColor(new Color(0, 0, 0, 70));
            g.fillRect(x + 6, y, T - 12, 6);
        }
    }

    /**
     * 1.4.3: separação dos obstáculos sólidos (pilares e blocos no meio da sala): aresta de cima clara e base escura
     * onde encostam no chão — lê como volume que bloqueia, não como desenho do piso.
     */
    private void drawObstacleEdges(Graphics2D g, Room room, int col, int row) {
        Tile t = room.getTile(col, row);
        if (t != Tile.PILLAR && t != Tile.BLOCKED) {
            return;
        }
        int x = col * T;
        int y = row * T;
        if (!room.getTile(col, row - 1).isWall()) {
            g.setColor(OBSTACLE_RIM);
            g.fillRect(x + 1, y, T - 2, 1);
        }
        if (!room.getTile(col, row + 1).isWall()) {
            g.setColor(OBSTACLE_BASE);
            g.fillRect(x, y + T - 2, T, 2);
            g.setColor(new Color(0, 0, 0, 60));
            g.fillRect(x + 2, y + T, T - 4, 3);
        }
    }

    static final Color OBSTACLE_RIM = new Color(255, 236, 210, 70);
    static final Color OBSTACLE_BASE = new Color(0, 0, 0, 130);

    /** Variante de piso determinística por posição (maioria lisa, algumas rachadas ou com ossos). */
    private static int floorVariant(int col, int row) {
        int h = (col * 73856093) ^ (row * 19349663);
        h = Math.floorMod(h, 40);
        if (h < 36) {
            return h % 2;
        }
        return h < 39 ? 2 : 3;
    }
}
