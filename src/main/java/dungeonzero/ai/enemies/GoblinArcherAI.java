package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Point2D;

/**
 * Goblin Archer — inteligência espacial. Mantém distância, procura linha de visão alternativa e posições
 * com saída (não fica encurralado), usa cobertura e dispara com previsão limitada do movimento.
 * <p>
 * A flecha segue em linha reta: a previsão é calculada uma vez no disparo (velocidade atual do jogador ×
 * tempo de voo, limitada a {@code maxLeadPixels}, mais um desvio para o lado em que o jogador costuma
 * esquivar quando essa tendência foi observada). Nenhum projétil persegue o jogador.
 */
public class GoblinArcherAI implements dungeonzero.ai.control.EnemyBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.SHOOT, Strategy.LEAD_SHOT, Strategy.CHASE, Strategy.RETREAT, Strategy.REPOSITION,
            Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.45, 0.35, 0.6, 0.65, 0.4, 0.4, 0.6);
    private static final int T = GameConfig.TILE_SIZE;

    private Strategy shotStrategy;
    private boolean shooting;
    private double lastLeadOffset;
    /** Vontade de trocar de posição logo depois de disparar (atiradores que se reposicionam). */
    private double repositionUrge;
    /** Distâncias do atirador controlado (atualizadas ao decidir). */
    private double minDistance = GoblinArcher.MIN_DISTANCE;
    private double maxDistance = GoblinArcher.MAX_DISTANCE;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public boolean isAvailable(Strategy strategy, AIContext c) {
        return switch (strategy) {
            case SHOOT, LEAD_SHOT -> c.playerVisible() && c.canAttack() && c.distance() <= maxDistance + T;
            case CHASE -> !c.playerVisible() || c.distance() > maxDistance;
            case RETREAT -> c.playerVisible() && !c.noEscape() && c.distance() < maxDistance;
            case REPOSITION, WAIT -> c.playerVisible() || c.hasLastKnown();
            case AVOID_AREA -> c.insideSlowArea();
            default -> false;
        };
    }

    @Override
    public double baseUtility(Strategy strategy, AIContext c) {
        boolean tooClose = c.distance() < minDistance;
        return switch (strategy) {
            // De perto só atira se estiver encurralado.
            case SHOOT -> tooClose ? (c.noEscape() ? 0.75 : 0.15) : 0.7;
            case LEAD_SHOT -> tooClose ? 0.05 : 0.3;
            case CHASE -> !c.playerVisible() ? 0.55 : 0.5;
            case RETREAT -> tooClose ? 0.8 : 0.05;
            case REPOSITION -> (!c.playerVisible() ? 0.6 : 0.15 + (c.alliesNear() > 0 ? 0.1 : 0))
                    + (repositionUrge > 0 ? 0.65 : 0);
            case WAIT -> c.canAttack() ? 0.05 : 0.35;
            case AVOID_AREA -> 0.9;
            default -> 0;
        };
    }

    @Override
    public double adaptiveUtility(Strategy strategy, AIContext c) {
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        return switch (strategy) {
            // Jogador que esquiva ou se move muito: previsão do movimento.
            case LEAD_SHOT -> conf * p.evasion() * 0.9 + Math.min(0.5, c.dodgedByPlayer() * 0.15)
                    + c.predictionConfidence() * 0.4;
            case SHOOT -> -Math.min(0.4, c.dodgedByPlayer() * 0.1) - (c.playerBlockingTowardMe() ? 0.4 : 0);
            // Jogador que bloqueia de frente ou avança: trocar de ângulo e recuar mais cedo.
            case REPOSITION -> conf * p.defense() * 0.7 + (c.playerBlockingTowardMe() ? 0.4 : 0)
                    + (c.sawRupture() && c.alignedWithAlly() ? 0.8 : 0);
            case RETREAT -> conf * p.aggression() * 0.5;
            default -> 0;
        };
    }

    @Override
    public double personalityBias(Strategy strategy, Personality t) {
        return switch (strategy) {
            case SHOOT -> (t.aggression() - 0.5) * 2;
            case LEAD_SHOT -> (t.precision() - 0.5) * 2;
            case RETREAT, REPOSITION -> (0.5 - t.courage()) * 2;
            case WAIT -> (t.patience() - 0.5) * 2;
            default -> 0;
        };
    }

    @Override
    public boolean isEmergency(Strategy strategy, AIContext c) {
        return strategy == Strategy.AVOID_AREA && c.insideSlowArea();
    }

    @Override
    public double windupSeconds(Strategy strategy, AIController controller) {
        // Mira variável (0,35–0,8 s): o ritmo muda com a adaptação, sem ficar abaixo do mínimo.
        double spread = controller.getAppliedAdaptation();
        double base = GoblinArcher.AIM_SECONDS;
        double offset = (controller.getRandom().nextDouble() * 2 - 1) * spread;
        double value = offset >= 0 ? base + offset * (0.8 - base) : base + offset * (base - 0.35);
        if (strategy == Strategy.LEAD_SHOT) {
            value += 0.1;
        }
        return Math.max(Enemy.MIN_WINDUP_SECONDS, Math.min(0.9, value));
    }

    @Override
    public double recoverySeconds(Strategy strategy) {
        return 0.3;
    }

    @Override
    public double turnRateDegrees() {
        return 270;
    }

    // ---------- disparo ----------

    @Override
    public boolean startSpecial(Strategy strategy, AIController ctl, AIWorld w) {
        if (strategy != Strategy.SHOOT && strategy != Strategy.LEAD_SHOT) {
            return false;
        }
        GoblinArcher archer = (GoblinArcher) ctl.getEnemy();
        if (!archer.beginAim(windupSeconds(strategy, ctl))) {
            return false;
        }
        shotStrategy = strategy;
        shooting = true;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(strategy);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        repositionUrge = Math.max(0, repositionUrge - dt);
        GoblinArcher shooter = (GoblinArcher) ctl.getEnemy();
        minDistance = shooter.getMinDistance();
        maxDistance = shooter.getMaxDistance();
        if (!shooting) {
            return false;
        }
        GoblinArcher archer = shooter;
        Player player = w.player();
        boolean sight = player.isAlive() && LineOfSight.isClear(w.room(), archer.getCenterX(), archer.getCenterY(),
                player.getCenterX(), player.getCenterY());
        if (archer.isAiming()) {
            if (!sight || archer.isStunned()) {
                archer.cancelAim();
                shooting = false;
                ctl.setState(AIState.CHASE);
                ctl.requestDecision();
                return false;
            }
            archer.faceToward(player.getCenterX(), player.getCenterY());
            return true;
        }
        if (archer.consumeShot()) {
            shooting = false;
            if (sight) {
                Point2D.Double target = aimPoint(ctl, w, shotStrategy == Strategy.LEAD_SHOT);
                Projectile shot = new Projectile(archer.getCenterX(), archer.getCenterY() - 8,
                        target.x, target.y - 6, archer.getProjectileSpeed(), archer.getRangedAttack(),
                        Enemy.nextAttackId(), archer);
                if (archer.firesHarpoon()) {
                    shot.markHarpoon();
                } else if (archer.firesChain()) {
                    shot.markChain();
                }
                w.room().getProjectiles().add(archer.firesCrystal() ? shot.markCrystal() : shot);
                if (shotStrategy == Strategy.LEAD_SHOT) {
                    w.events().onLeadShot(ctl);
                }
            }
            // Intervalo entre disparos também varia (ritmo menos previsível).
            double factor = 0.8 + ctl.getRandom().nextDouble() * 0.45 * (0.5 + ctl.getAppliedAdaptation());
            archer.setAttackCooldown(archer.getAttackInterval() * factor);
            if (archer.repositionsAfterShot()) {
                repositionUrge = 1.6;
                archer.playSpecialAnimation(); // recuo ágil depois do disparo
            } else if (archer.firesHarpoon() || archer.firesChain()) {
                archer.playSpecialAnimation(); // arremesso do arpão / das correntes
            }
            ctl.enterRecovery(shotStrategy, w);
            return false;
        }
        shooting = false;
        return false;
    }

    /**
     * Ponto de mira. Disparo comum: posição atual. Disparo antecipado: posição prevista pela velocidade atual
     * (fator limitado pela adaptação), com deslocamento máximo de {@code maxLeadPixels}, mais um desvio para
     * a direção de esquiva preferida quando ela foi observada.
     */
    public Point2D.Double aimPoint(AIController ctl, AIWorld w, boolean lead) {
        Player player = w.player();
        double px = player.getCenterX();
        double py = player.getCenterY();
        if (!lead) {
            lastLeadOffset = 0;
            return new Point2D.Double(px, py);
        }
        Enemy archer = ctl.getEnemy();
        double speed = archer instanceof GoblinArcher g ? g.getProjectileSpeed() : GoblinArcher.ARROW_SPEED;
        double flight = Math.hypot(px - archer.getCenterX(), py - archer.getCenterY()) / speed;
        double factor = 0.5 + 0.5 * Math.min(1, ctl.getAppliedAdaptation() / 0.7);
        double ox = player.getVelocityX() * flight * factor;
        double oy = player.getVelocityY() * flight * factor;
        PlayerBehaviorTracker.DirectionTendency tendency = ctl.getWitness().dodgeTendency();
        if (tendency != null && !player.isMoving()) {
            double bias = 22 * tendency.share() * ctl.getAppliedAdaptation() / 0.7;
            ox += tendency.direction().getDx() * bias;
            oy += tendency.direction().getDy() * bias;
        }
        double length = Math.hypot(ox, oy);
        double max = w.config().maxLeadPixels();
        if (length > max) {
            ox = ox / length * max;
            oy = oy / length * max;
        }
        lastLeadOffset = Math.min(length, max);
        return new Point2D.Double(px + ox, py + oy);
    }

    /** Deslocamento usado no último disparo antecipado (diagnóstico e testes). */
    public double getLastLeadOffset() {
        return lastLeadOffset;
    }

    // ---------- reposicionamento ----------

    @Override
    public Point2D.Double repositionTarget(AIController ctl, AIWorld w) {
        Room room = w.room();
        Player player = w.player();
        Enemy self = ctl.getEnemy();
        double px = ctl.isVisible() ? player.getCenterX() : ctl.getMemory().getLastKnownX();
        double py = ctl.isVisible() ? player.getCenterY() : ctl.getMemory().getLastKnownY();
        double fx = player.isBlocking() ? player.getBlockDirection().getDx() : player.getFacing().getDx();
        double fy = player.isBlocking() ? player.getBlockDirection().getDy() : player.getFacing().getDy();
        Point2D.Double best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        int col0 = (int) Math.floor(self.getCenterX() / T);
        int row0 = (int) Math.floor(self.getCenterY() / T);
        for (int r = row0 - 6; r <= row0 + 6; r++) {
            for (int c = col0 - 6; c <= col0 + 6; c++) {
                if (room.isSolid(c, r)) {
                    continue;
                }
                double x = c * T + T / 2.0;
                double y = r * T + T / 2.0;
                double d = Math.hypot(x - px, y - py);
                if (d < minDistance || d > maxDistance) {
                    continue;
                }
                if (!LineOfSight.isClear(room, x, y, px, py) || insideArea(w.areas(), x, y)) {
                    continue;
                }
                int free = freeNeighbors(room, c, r);
                if (free < 3) {
                    continue; // evita cantos sem saída
                }
                double score = -Math.hypot(x - self.getCenterX(), y - self.getCenterY()) * 0.6;
                score += free * 4;
                if (free < 8) {
                    score += 10; // junto a uma parede ou pilar: cobertura parcial
                }
                double toX = (x - px) / d;
                double toY = (y - py) / d;
                double frontDot = toX * fx + toY * fy;
                score -= frontDot * 30 * ctl.getAppliedAdaptation() / 0.7; // fora da frente do escudo
                for (Enemy other : room.getEnemies()) {
                    if (other == self || !other.isAlive()) {
                        continue;
                    }
                    double od = Math.hypot(x - other.getCenterX(), y - other.getCenterY());
                    if (od < 48) {
                        score -= 40;
                    }
                    if (ctl.getMemory().sawRupture() && alignedBehind(px, py, other, x, y)) {
                        score -= 60; // não ficar atrás de um aliado na linha da Ruptura
                    }
                }
                if (score > bestScore) {
                    bestScore = score;
                    best = new Point2D.Double(x, y);
                }
            }
        }
        return best;
    }

    private static boolean alignedBehind(double px, double py, Enemy ally, double x, double y) {
        double ax = ally.getCenterX() - px;
        double ay = ally.getCenterY() - py;
        double bx = x - px;
        double by = y - py;
        double lb = Math.hypot(bx, by);
        if (lb < 1) {
            return false;
        }
        double cross = Math.abs(ax * by - ay * bx) / lb;
        return cross < 24 && (ax * bx + ay * by) > 0;
    }

    private static int freeNeighbors(Room room, int c, int r) {
        int free = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && !room.isSolid(c + dx, r + dy)) {
                    free++;
                }
            }
        }
        return free;
    }

    private static boolean insideArea(AreaEffectSystem areas, double x, double y) {
        if (areas == null) {
            return false;
        }
        for (AreaEffectSystem.AreaEffect a : areas.getAreas()) {
            if (Math.hypot(x - a.getX(), y - a.getY()) <= a.getRadius()) {
                return true;
            }
        }
        return false;
    }
}
