package dungeonzero.ui;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.items.Chest;
import dungeonzero.dungeon.Decoration;
import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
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

    private static final int T = GameConfig.TILE_SIZE;
    private static final double TORCH_FPS = 6.0;
    private static final double TORCH_LIGHT_RADIUS = 230;
    private static final double PLAYER_LIGHT_RADIUS = 190;
    private static final int ENEMY_BAR_WIDTH = 24;

    private final AssetManager assets;
    private final EffectRenderer effectRenderer;
    private final AIIndicatorRenderer aiIndicators;
    private final LightingRenderer lighting = new LightingRenderer();
    private final List<LightSource> lights = new ArrayList<>();
    private final List<Object> drawOrder = new ArrayList<>();
    private double ambientTime;
    private dungeonzero.combat.ResonanceState currentResonance;

    private Room cachedRoom;
    private BufferedImage roomImage;

    public WorldRenderer(AssetManager assets) {
        this.assets = assets;
        this.effectRenderer = new EffectRenderer(assets);
        this.aiIndicators = new AIIndicatorRenderer(assets);
    }

    public void render(Graphics2D g, GameView view) {
        Room room = view.getCurrentRoom();
        Player player = view.getPlayer();
        double time = view.getPlayTimeSeconds();
        if (room != cachedRoom) {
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
        effectRenderer.renderGround(g, view, time);
        aiIndicators.drawTelegraphs(g, room.getEnemies(), view.getAI());
        drawEntities(g, room, player, view, time);
        drawLighting(g, room, player, view.isExitUnlocked(), time);
        effectRenderer.renderEmissive(g, view);
        aiIndicators.drawIndicators(g, room.getEnemies(), view.getAI(), time);
        effectRenderer.renderTexts(g, view.getEffects());
        g.translate(-shakeX, -shakeY);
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

    private void drawPlayer(Graphics2D g, Player player, GameView view, double time) {
        int px = (int) Math.round(player.getX());
        int py = (int) Math.round(player.getY());
        drawShadow(g, player);
        drawPreparedAura(g, player, view, time);
        boolean blinkHidden = player.isAlive() && player.isInvulnerable() && ((int) (time * 16) % 2 == 0);
        if (!blinkHidden) {
            int frame = player.isDodging() ? 1 : player.getAnimationFrame();
            BufferedImage sprite = assets.hero(player.getFacing().getSpriteKey(), frame);
            g.drawImage(sprite, spriteX(px, player.getWidth()), spriteY(py, player.getHeight()), null);
        }
        if (player.isBlocking()) {
            drawGuard(g, player, time);
        }
        if (player.isAttacking() && !player.isSpecialAttack()) {
            drawSlash(g, player);
        }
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
     * Golpe comum com o visual da categoria: corte frontal (sprite), estocada (linha longa) ou arco amplo.
     * A Espada da Ressonância tinge o golpe com a frequência ativa.
     */
    private void drawSlash(Graphics2D g, Player player) {
        Direction dir = player.getAttackDirection();
        WeaponCategory category = player.getWeaponCategory();
        double reach = player.getAttackReach();
        double bodyY = player.getCenterY() - 8;
        Composite old = g.getComposite();
        float alpha = (float) Math.max(0.2, 1 - player.getAttackProgress());
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        Color tint = resonanceTint(player);
        if (category.getShape() == HitboxShape.ARC) {
            double r = reach + player.getWidth() / 2.0;
            double angle = switch (dir) {
                case RIGHT -> 0;
                case UP -> 90;
                case LEFT -> 180;
                case DOWN -> 270;
            };
            double sweep = category.getLateral() * Math.min(1, player.getAttackProgress() * 1.6 + 0.2);
            Stroke stroke = g.getStroke();
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g.setColor(tint == null ? new Color(230, 232, 245) : tint);
            g.draw(new Arc2D.Double(player.getCenterX() - r, bodyY - r, r * 2, r * 2,
                    angle + category.getLateral() / 2 - sweep, sweep, Arc2D.OPEN));
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(255, 255, 255, 180));
            double r2 = r - 6;
            g.draw(new Arc2D.Double(player.getCenterX() - r2, bodyY - r2, r2 * 2, r2 * 2,
                    angle + category.getLateral() / 2 - sweep, sweep, Arc2D.OPEN));
            g.setStroke(stroke);
        } else if (category.getShape() == HitboxShape.LINE) {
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
        drawShadow(g, enemy);
        BufferedImage sprite = assets.enemy(enemy.getSpriteKey(), enemy.isFacingLeft(), enemy.isHurtFlashing());
        int size = sprite.getWidth(); // 32 px nos inimigos comuns, 48 px no Guardião
        int sx = ex + (enemy.getWidth() - size) / 2;
        int sy = ey + enemy.getHeight() - sprite.getHeight() + 1;
        if (enemy.isWindingUp()) {
            sx += (int) Math.round(Math.sin(enemy.getCenterX() + System.nanoTime() / 2.0e7));
        }
        g.drawImage(sprite, sx, sy, null);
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
    }

    private void drawProjectile(Graphics2D g, Projectile projectile) {
        if (AIIndicatorRenderer.isArcane(projectile)) {
            aiIndicators.drawArcaneBolt(g, projectile);
            return;
        }
        BufferedImage arrow = assets.get("arrow");
        AffineTransform old = g.getTransform();
        g.translate(projectile.getCenterX(), projectile.getCenterY());
        g.rotate(projectile.getAngle());
        g.drawImage(arrow, -arrow.getWidth() / 2, -arrow.getHeight() / 2, null);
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

    private void drawShadow(Graphics2D g, Entity entity) {
        g.setColor(Palette.ENTITY_SHADOW);
        g.fillOval((int) Math.round(entity.getX()), (int) Math.round(entity.getY() + entity.getHeight() - 6),
                entity.getWidth(), 8);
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
        if (room.isSafeZone()) { // iluminação quente do Santuário: os balcões ficam sempre visíveis
            for (Merchant merchant : room.getMerchants()) {
                lights.add(new LightSource(merchant.getCenterX(), merchant.getAnchorY() - 30, 170, 0.8));
            }
            lights.add(new LightSource(room.getWidthPx() / 2.0, 13 * T, 260, 0.75));
        }
        lighting.render(g, lights, room.getWidthPx(), room.getHeightPx(),
                room.isSafeZone() ? Palette.SANCTUARY_DARKNESS : Palette.AMBIENT_DARKNESS);
        for (Decoration decoration : room.getDecorations()) {
            Decoration.Light light = decoration.getLight();
            if (light != null && light.glowRgb() != 0) {
                Color c = new Color(light.glowRgb());
                lighting.renderGlow(g, decoration.getX() + light.offsetX(), decoration.getY() + light.offsetY(),
                        light.radius() * 0.45, new Color(c.getRed(), c.getGreen(), c.getBlue(), 55));
            }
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
        BufferedImage img = new BufferedImage(room.getWidthPx(), room.getHeightPx(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            for (int row = 0; row < room.getRows(); row++) {
                for (int col = 0; col < room.getCols(); col++) {
                    drawTile(g, room, col, row);
                }
            }
            for (int row = 0; row < room.getRows(); row++) {
                for (int col = 0; col < room.getCols(); col++) {
                    drawContactShadows(g, room, col, row);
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
        } finally {
            g.dispose();
        }
        return img;
    }

    private void drawTile(Graphics2D g, Room room, int col, int row) {
        Tile tile = room.getTile(col, row);
        int x = col * T;
        int y = row * T;
        if (!tile.isWall()) {
            g.drawImage(assets.get("floor_" + floorVariant(col, row)), x, y, null);
            if (tile == Tile.PILLAR) {
                g.drawImage(assets.get("pillar"), x, y, null);
            } else if (tile == Tile.STAIRS) {
                g.drawImage(assets.get("stairs"), x, y, null);
            }
            return;
        }
        boolean faceVisible = !room.getTile(col, row + 1).isWall();
        if (faceVisible) {
            g.drawImage(assets.get("wall_face"), x, y, null);
            return;
        }
        g.drawImage(assets.get("wall_top"), x, y, null);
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
