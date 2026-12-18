package dungeonzero.combat;

import dungeonzero.entities.Player;
import dungeonzero.items.WeaponCategory;
import dungeonzero.entities.Direction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** C23–C24 — Inimigo colado no corpo do jogador é atingido em qualquer direção (achado do bot de balanceamento). */
class OverlapHitTest {

    @Test
    @DisplayName("C23 — Inimigo sobreposto ao jogador é atingido mesmo com o golpe virado para o outro lado")
    void overlappingEnemyIsHit() {
        Player player = new Player(200, 200);
        Rectangle2D.Double enemy = new Rectangle2D.Double(player.getX() + 1, player.getY() + 2, 18, 14);
        for (Direction d : Direction.values()) {
            for (WeaponCategory c : WeaponCategory.values()) {
                assertTrue(new Attack(d, c, 30, false).touches(player, enemy), d + " " + c);
            }
        }
    }

    @Test
    @DisplayName("C24 — Inimigo atrás do jogador (sem encostar no centro) continua fora do golpe")
    void enemyBehindIsMissed() {
        Player player = new Player(200, 200);
        Rectangle2D.Double behind = new Rectangle2D.Double(player.getX() - 40, player.getY(), 18, 14);
        assertFalse(new Attack(Direction.RIGHT, WeaponCategory.SPEAR, 40, false).touches(player, behind));
    }
}
