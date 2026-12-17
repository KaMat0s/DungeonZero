package dungeonzero.ui;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.utils.GameConfig;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;

/**
 * Sobreposição de depuração (F3): FPS, seed, posição, caixas de colisão, área do golpe
 * e tiles sólidos próximos ao jogador.
 */
public class DebugOverlay {

    private static final Font FONT = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Color HITBOX = new Color(80, 255, 120);
    private static final Color ENEMY_HITBOX = new Color(255, 170, 60);
    private static final Color ATTACK = new Color(90, 200, 255);
    private static final Color SOLID = new Color(255, 70, 70, 160);
    private static final Color BACKGROUND = new Color(0, 0, 0, 170);
    private static final int NEARBY_TILES = 2;

    public void render(Graphics2D g, GameView view, int fps) {
        Player player = view.getPlayer();
        Room room = view.getCurrentRoom();
        int t = GameConfig.TILE_SIZE;
        int playerCol = (int) Math.floor(player.getCenterX() / t);
        int playerRow = (int) Math.floor(player.getCenterY() / t);

        g.setColor(SOLID);
        for (int row = playerRow - NEARBY_TILES; row <= playerRow + NEARBY_TILES; row++) {
            for (int col = playerCol - NEARBY_TILES; col <= playerCol + NEARBY_TILES; col++) {
                if (room.isSolid(col, row)) {
                    g.drawRect(col * t, row * t, t - 1, t - 1);
                }
            }
        }
        outline(g, player.getBounds(), HITBOX);
        for (Enemy enemy : room.getEnemies()) {
            outline(g, enemy.getBounds(), ENEMY_HITBOX);
        }
        Rectangle2D.Double attack = view.getActiveAttackHitbox();
        if (attack != null) {
            outline(g, attack, ATTACK);
        }

        String[] lines = {
                "FPS " + fps + "  estado " + view.getStateName() + "  seed " + view.getSeed(),
                String.format("pos %.1f, %.1f  tile %d,%d  sala %d,%d", player.getX(), player.getY(),
                        playerCol, playerRow, room.getGridX(), room.getGridY()),
                "dir " + player.getFacing() + "  inimigos " + room.getEnemies().size()
                        + "  trancada " + room.isLocked() + "  partículas " + view.getParticles().size()
        };
        // Canto inferior direito, para não cobrir o painel de Ressonância.
        int boxW = 470;
        int boxX = GameConfig.SCREEN_WIDTH - boxW - 8;
        int boxY = GameConfig.SCREEN_HEIGHT - 16 * lines.length - 14;
        g.setColor(BACKGROUND);
        g.fillRect(boxX, boxY, boxW, 16 * lines.length + 8);
        g.setFont(FONT);
        g.setColor(Color.WHITE);
        for (int i = 0; i < lines.length; i++) {
            g.drawString(lines[i], boxX + 6, boxY + 16 + i * 16);
        }
    }

    private static void outline(Graphics2D g, Rectangle2D.Double r, Color color) {
        g.setColor(color);
        g.drawRect((int) Math.round(r.x), (int) Math.round(r.y),
                (int) Math.round(r.width) - 1, (int) Math.round(r.height) - 1);
    }
}
