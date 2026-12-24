package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.CollisionSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Utilidades compartilhadas pelos testes de combate.
 */
final class CombatTestSupport {

    static final double DT = 1 / 60.0;

    /** Arena aberta 20x8 com um pilar em (8, 3). */
    static final String[] ARENA = {
            "####################",
            "####################",
            "#..................#",
            "#.......O..........#",
            "#..................#",
            "#..................#",
            "#..................#",
            "####################"
    };

    private CombatTestSupport() {
    }

    static Room arena() {
        return Room.fromLayout(RoomType.COMBAT, ARENA);
    }

    /**
     * Configuração de referência dos testes de mecânica das habilidades: os multiplicadores de dano da 1.3–1.4.1
     * (Ruptura 150%, Colapso 130%). Esses testes medem alvos, área, paredes, imunidades e bônus percentuais com
     * números redondos; os valores em vigor desde a 1.4.2 (300% e 260%, docs/BALANCEAMENTO.md) são verificados à
     * parte em ResonanceTuning142Test.
     */
    static final ResonanceConfig REFERENCE = ResonanceConfig.DEFAULT.withAbilityDamage(1.5, 1.3);

    static CombatSystem combat(ResonanceConfig config) {
        CollisionSystem collision = new CollisionSystem();
        return new CombatSystem(collision, new DodgeSystem(collision), new BlockSystem(), config);
    }

    /** Vira o jogador para a direção indicada sem deslocá-lo. */
    static void face(Player player, int dx, int dy) {
        player.setMoveInput(dx, dy);
        player.setMoveInput(0, 0);
    }

    /** Ouvinte que registra todos os eventos recebidos. */
    static class Recorder implements CombatListener {
        int validAttacks;
        final List<Integer> enemyDamage = new ArrayList<>();
        final List<Enemy> killed = new ArrayList<>();
        final List<Integer> playerDamage = new ArrayList<>();
        final List<Long> blockedIds = new ArrayList<>();
        final List<Integer> blockedDamage = new ArrayList<>();
        int perfectDodges;
        int specialPerfectDodges;
        final List<Integer> criticalDamage = new ArrayList<>();
        final List<Enemy> postureBreaks = new ArrayList<>();
        final List<Enemy> interrupted = new ArrayList<>();

        @Override
        public void onPostureBreak(Enemy enemy) {
            postureBreaks.add(enemy);
        }

        @Override
        public void onEnemyInterrupted(Enemy enemy) {
            interrupted.add(enemy);
        }

        @Override
        public void onCriticalHit(Enemy enemy, int damage) {
            criticalDamage.add(damage);
        }

        @Override
        public void onValidPlayerAttack() {
            validAttacks++;
        }

        @Override
        public void onEnemyDamaged(Enemy enemy, int damage) {
            enemyDamage.add(damage);
        }

        @Override
        public void onEnemyKilled(Enemy enemy) {
            killed.add(enemy);
        }

        @Override
        public void onPlayerDamaged(int damage, double x, double y) {
            playerDamage.add(damage);
        }

        @Override
        public void onAttackBlocked(long attackId, int damage, double x, double y) {
            blockedIds.add(attackId);
            blockedDamage.add(damage);
        }

        @Override
        public void onPerfectDodge(boolean special, double x, double y) {
            if (special) {
                specialPerfectDodges++;
            } else {
                perfectDodges++;
            }
        }

        final List<AttackOutcome> outcomes = new ArrayList<>();
        final List<Integer> guarded = new ArrayList<>();

        @Override
        public void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome) {
            outcomes.add(outcome);
        }

        @Override
        public void onEnemyGuarded(Enemy enemy, int damage) {
            guarded.add(damage);
        }
    }

    /** Inimigo de teste com as propriedades previstas para o Dungeon Keeper (resistências). */
    static final class ResistantEnemy extends Enemy {
        ResistantEnemy(double x, double y) {
            super(x, y, 28, 20, 350, 15, 60, 400, 1.5, 0.5, 18);
        }

        @Override
        public double getMaxSlow() {
            return 0.20;
        }

        @Override
        public boolean isKnockbackImmune() {
            return true;
        }

        @Override
        public String getName() {
            return "Resistente";
        }

        @Override
        public String getSpriteKey() {
            return "skeleton_0";
        }

        @Override
        public int rollGold(Random random) {
            return 1;
        }
    }

    static Difficulty normal() {
        return Difficulty.NORMAL;
    }
}
