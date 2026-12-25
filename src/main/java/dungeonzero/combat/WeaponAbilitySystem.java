package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.ComboSystem;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.WeaponAbility;
import dungeonzero.items.WeaponCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * Executa as habilidades de arma (1.3) e os virotes da besta. Uma única estrutura para as 14 habilidades: golpes
 * cronometrados ({@link WeaponAbility.Strike}) resolvidos pela mesma regra de dano do golpe comum
 * ({@link CombatSystem#applyStrike}), avanço do corpo com colisão e guarda de aparo.
 * <p>
 * Sem threads nem temporizadores próprios: tudo avança no {@link #update} do quadro, com o delta de tempo.
 */
public final class WeaponAbilitySystem {

    /** Alcance e velocidade dos virotes; além de {@link #BOLT_FALLOFF} px o dano cai (corredores longos). */
    public static final double BOLT_SPEED = 640; // 1.4: era 560 (virote mais difícil de evitar andando)
    public static final double BOLT_FALLOFF = 200; // 1.4: era 170 (punia a distância segura da besta)
    public static final double BOLT_FALLOFF_FACTOR = 0.7;

    private final CombatSystem combat;
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<StrikeFx> recent = new ArrayList<>();
    private WeaponAbility running;
    private int nextStrike;
    private double dashLeft;
    private double dashPerSecond;
    private Direction direction = Direction.DOWN;
    private int uses;
    private int parries;
    private int boltsFired;
    /** Virotes que acertaram alguém (1.4: taxa de acerto da besta nas medições). */
    private int boltHits;

    public WeaponAbilitySystem(CombatSystem combat) {
        this.combat = combat;
    }

    /**
     * Tenta usar a habilidade da arma equipada.
     *
     * @return a habilidade iniciada, ou null (recarga, outra ação em curso ou sem arma)
     */
    public WeaponAbility tryActivate(Player player) {
        if (player.getWeapon() == null) {
            return null;
        }
        WeaponAbility ability = WeaponAbility.of(player.getWeaponCategory());
        if (!player.beginAbility(ability)) {
            return null;
        }
        running = ability;
        nextStrike = 0;
        direction = player.getAttackDirection();
        dashLeft = Math.abs(ability.getDash());
        dashPerSecond = ability.getDashSeconds() > 0 ? dashLeft / ability.getDashSeconds() : 0;
        uses++;
        return ability;
    }

    /** Avança a habilidade em curso, os virotes e os efeitos visuais. */
    public void update(double dt, Player player, Room room, CombatListener listener) {
        for (int i = recent.size() - 1; i >= 0; i--) {
            StrikeFx fx = recent.get(i);
            fx.life -= dt;
            if (fx.life <= 0) {
                recent.remove(i);
            }
        }
        updateBolts(dt, player, room, listener);
        if (running == null) {
            return;
        }
        if (!player.isUsingAbility() || !player.isAlive()) {
            running = null;
            return;
        }
        if (dashLeft > 0) {
            double step = Math.min(dashLeft, dashPerSecond * dt);
            double sign = running.getDash() < 0 ? -1 : 1;
            combat.getCollision().move(player, direction.getDx() * step * sign, direction.getDy() * step * sign,
                    room);
            dashLeft -= step;
        }
        double elapsed = player.getAbilityElapsed();
        List<WeaponAbility.Strike> strikes = running.getStrikes();
        while (nextStrike < strikes.size() && elapsed >= strikes.get(nextStrike).delay()) {
            fire(strikes.get(nextStrike), player, room, listener, nextStrike == strikes.size() - 1);
            nextStrike++;
        }
    }

    private void fire(WeaponAbility.Strike strike, Player player, Room room, CombatListener listener,
                      boolean last) {
        WeaponCategory category = player.getWeaponCategory();
        double reach = player.getAttackReach() * strike.reach();
        Attack attack = abilityAttack(direction, category, reach, strike.shape(), strike.width(), strike.maxTargets());
        combat.applyStrike(player, room, listener, attack, new CombatSystem.StrikeMods(strike.damage(),
                strike.posture(), strike.knockback(), strike.ignoreGuard(), strike.execute(), true, last));
        recent.add(new StrikeFx(player.getCenterX(), player.getCenterY() - Attack.BODY_OFFSET_Y, direction,
                strike.shape(), reach + player.getWidth() / 2.0, strike.width(), category, 0.28));
    }

    /** Golpe com forma e abertura explícitas (habilidades e resposta do aparo). */
    static Attack abilityAttack(Direction direction, WeaponCategory category, double reach, HitboxShape shape,
                                double width, int maxTargets) {
        ComboSystem.ComboStep step = new ComboSystem.ComboStep("habilidade", 1, 1, 1, shape, 0, 1, 1, 1, 1, 0,
                maxTargets <= 0 ? Integer.MAX_VALUE : maxTargets);
        return new Attack(direction, category, reach, false, step, width);
    }

    /**
     * Guarda de aparo (Rapier): o golpe frontal é anulado e respondido com uma estocada no atacante.
     *
     * @return verdadeiro se aparou
     */
    public boolean tryParry(Player player, Room room, double sourceX, double sourceY, CombatListener listener) {
        if (!player.isParrying()) {
            return false;
        }
        double dx = sourceX - player.getCenterX();
        double dy = sourceY - player.getCenterY();
        Direction d = player.getAttackDirection();
        double len = Math.hypot(dx, dy);
        if (len > 1e-6 && (dx * d.getDx() + dy * d.getDy()) / len < 0.2) {
            return false; // pelas costas ou de lado: o aparo não cobre
        }
        player.endParry();
        parries++;
        Enemy target = null;
        double best = Double.MAX_VALUE;
        for (Enemy e : room.getEnemies()) {
            double dist = Math.hypot(e.getCenterX() - sourceX, e.getCenterY() - sourceY);
            if (e.isAlive() && dist < best) {
                best = dist;
                target = e;
            }
        }
        if (target != null && best < 80) {
            WeaponAbility rip = WeaponAbility.of(player.getWeaponCategory());
            Attack attack = abilityAttack(direction, player.getWeaponCategory(), player.getAttackReach() * 1.4,
                    HitboxShape.LINE, 16, 1);
            target.addPosture(target.getMaxPosture() * 0.6); // o aparo desequilibra o atacante
            combat.damageTargets(player, room, listener, attack, new CombatSystem.StrikeMods(
                    rip.getRiposteMultiplier(), 2.0, 1.2, true, 0, true), List.of(target), player.getCenterX(),
                    player.getCenterY());
            recent.add(new StrikeFx(player.getCenterX(), player.getCenterY() - Attack.BODY_OFFSET_Y, direction,
                    HitboxShape.LINE, player.getAttackReach() * 1.4, 16, player.getWeaponCategory(), 0.3));
        }
        return true;
    }

    // ---------- virotes ----------

    /**
     * Golpe comum da besta: dispara um virote (gasta munição). Sem corpo a corpo: na recarga, o jogador depende de
     * esquiva e bloqueio — a besta não substitui as armas de perto.
     *
     * @return verdadeiro se disparou
     */
    public boolean fireBolt(Player player, Room room) {
        if (!player.getWeaponCategory().isRanged() || !player.consumeBolt()) {
            return false;
        }
        Direction d = player.getAttackDirection();
        double x = player.getCenterX() + d.getDx() * 12;
        double y = player.getCenterY() - Attack.BODY_OFFSET_Y + d.getDy() * 12;
        Bolt bolt = new Bolt(x, y, d, player.getAttackReach());
        double[] aim = aim(x, y, d, player.getAttackReach(), room);
        bolt.vx = aim[0];
        bolt.vy = aim[1];
        bolt.piercing = player.getWeapon() != null
                && player.getWeapon().getEffect() == dungeonzero.items.WeaponEffect.PIERCE;
        bolts.add(bolt);
        boltsFired++;
        return true;
    }

    /**
     * Dano do virote sobre o ataque (1.3, medido no bot): sem combo, com pente e recarga, a besta precisa de mais
     * dano por acerto para acompanhar as armas de perto.
     */
    public static final double BOLT_DAMAGE = 1.7; // 1.4: era 1,35 (arena de armas)

    // ---------- coronhada (1.4) ----------

    /** Alcance da coronhada (px à frente do corpo) e o que ela faz: pouco dano, muito empurrão e postura. */
    public static final double BASH_REACH = 30;
    public static final double BASH_DAMAGE = 0.6;
    public static final double BASH_POSTURE = 1.8;
    public static final double BASH_KNOCKBACK = 2.6;
    private int bashes;
    /** Recarga da coronhada: ferramenta de defesa, não o golpe principal da besta. */
    public static final double BASH_COOLDOWN = 1.1;
    private double bashCooldown;

    public boolean isBashReady() {
        return bashCooldown <= 0;
    }

    void startBashCooldown() {
        bashCooldown = BASH_COOLDOWN;
    }

    /** Há um inimigo vivo colado à frente do herói (a besta troca o disparo pela coronhada). */
    public boolean enemyInBashRange(Player player, Room room) {
        if (room == null) {
            return false;
        }
        Attack probe = abilityAttack(player.getFacing(), WeaponCategory.CROSSBOW, BASH_REACH, HitboxShape.FRONT, 34, 2);
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive() && !e.isStructure() && probe.touches(player, e.getHurtBounds())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Coronhada: golpe curto com a coronha da besta (até 2 alvos), sem gastar virote — inclusive recarregando.
     * Afasta quem chegou perto demais; não substitui uma arma de perto (60% do dano).
     */
    public void bash(Player player, Room room, CombatListener listener) {
        Attack attack = abilityAttack(player.getFacing(), WeaponCategory.CROSSBOW, BASH_REACH, HitboxShape.FRONT, 34,
                2);
        combat.applyStrike(player, room, listener, attack, new CombatSystem.StrikeMods(BASH_DAMAGE, BASH_POSTURE,
                BASH_KNOCKBACK, false, 0, true));
        recent.add(new StrikeFx(player.getCenterX(), player.getCenterY() - Attack.BODY_OFFSET_Y, player.getFacing(),
                HitboxShape.FRONT, BASH_REACH + 8, 34, WeaponCategory.CROSSBOW, 0.18));
        bashes++;
    }

    public int getBashes() {
        return bashes;
    }

    /** Mira assistida: meio-ângulo do cone (graus) em volta da direção do golpe. */
    public static final double AIM_CONE = 46; // > 45°: toda direção cabe no cone da direção mais próxima

    /**
     * O herói olha em 4 direções, mas os inimigos andam em qualquer ângulo: o virote vai para o inimigo vivo mais
     * próximo dentro do cone de {@link #AIM_CONE}° em volta da direção do disparo e com linha de visão; sem nenhum,
     * segue reto. Assim a besta acerta o que o jogador está mirando sem virar arma "teleguiada" (o virote não curva).
     */
    double[] aim(double x, double y, Direction d, double range, Room room) {
        double best = Double.MAX_VALUE;
        double[] dir = {d.getDx(), d.getDy()};
        if (room == null) {
            return dir; // antes do primeiro quadro da sala: reto
        }
        double cos = Math.cos(Math.toRadians(AIM_CONE));
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive() || e.isStructure()) {
                continue;
            }
            double ex = e.getCenterX() - x;
            double ey = e.getCenterY() - y;
            double dist = Math.hypot(ex, ey);
            if (dist < 1 || dist > range || (ex * d.getDx() + ey * d.getDy()) / dist < cos) {
                continue;
            }
            if (dist < best && dungeonzero.systems.LineOfSight.isClear(room, x, y, e.getCenterX(), e.getCenterY())) {
                best = dist;
                // 1.4: mira no ponto de encontro (posição + velocidade medida × tempo de voo, duas iterações). O
                // virote continua reto; só sai na direção em que um atirador experiente atiraria. Sem isso, a 150 px
                // qualquer inimigo andando de lado saía da frente do virote (acerto medido: ~30%).
                double px = ex;
                double py = ey;
                for (int k = 0; k < 2; k++) {
                    double t = Math.hypot(px, py) / BOLT_SPEED;
                    px = ex + e.getVelocityX() * t;
                    py = ey + e.getVelocityY() * t;
                }
                double lead = Math.hypot(px, py);
                dir = lead < 1 ? new double[]{ex / dist, ey / dist} : new double[]{px / lead, py / lead};
            }
        }
        return dir;
    }

    private void updateBolts(double dt, Player player, Room room, CombatListener listener) {
        bashCooldown = Math.max(0, bashCooldown - dt);
        for (int i = bolts.size() - 1; i >= 0; i--) {
            Bolt b = bolts.get(i);
            double step = BOLT_SPEED * dt;
            b.x += b.vx * step;
            b.y += b.vy * step;
            b.travelled += step;
            boolean done = b.travelled >= b.range
                    || combat.getCollision().overlapsSolid(b.x - 3, b.y - 3, 6, 6, room);
            if (!done) {
                for (Enemy e : room.getEnemies()) {
                    if (e.isAlive() && !b.attack.hasHit(e) && e.getHurtBounds().intersects(b.x - 4, b.y - 4, 8, 8)) {
                        double falloff = b.travelled > BOLT_FALLOFF ? BOLT_FALLOFF_FACTOR : 1.0;
                        double pierced = b.hits > 0 ? dungeonzero.items.WeaponEffect.PIERCE_DAMAGE : 1.0;
                        combat.damageTargets(player, room, listener, b.attack, new CombatSystem.StrikeMods(
                                falloff * pierced * BOLT_DAMAGE, 1, 1, false, 0, b.hits == 0), List.of(e),
                                b.x - b.vx * 40, b.y - b.vy * 40);
                        if (b.hits == 0) {
                            boltHits++;
                        }
                        b.hits++;
                        done = b.hits >= (b.piercing ? 2 : 1);
                        break;
                    }
                }
            }
            if (done) {
                bolts.remove(i);
            }
        }
    }

    /** Descarta habilidade, virotes e efeitos (troca de sala, nova partida, derrota). */
    public void reset() {
        running = null;
        bolts.clear();
        recent.clear();
        dashLeft = 0;
    }

    public List<Bolt> getBolts() {
        return bolts;
    }

    public List<StrikeFx> getRecentStrikes() {
        return recent;
    }

    public int getUses() {
        return uses;
    }

    public int getParries() {
        return parries;
    }

    public int getBoltsFired() {
        return boltsFired;
    }

    public int getBoltHits() {
        return boltHits;
    }

    /** Virote em voo. */
    public static final class Bolt {
        private double x;
        private double y;
        private final Direction direction;
        private final double range;
        private double travelled;
        private final Attack attack;
        private int hits;
        private boolean piercing;
        /** Direção do voo (unitária; mira assistida). */
        private double vx;
        private double vy;

        Bolt(double x, double y, Direction direction, double range) {
            this.x = x;
            this.y = y;
            this.vx = direction.getDx();
            this.vy = direction.getDy();
            this.direction = direction;
            this.range = range;
            this.attack = abilityAttack(direction, WeaponCategory.CROSSBOW, range, HitboxShape.LINE, 12, 2);
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public Direction getDirection() {
            return direction;
        }

        public double getVx() {
            return vx;
        }

        public double getVy() {
            return vy;
        }
    }

    /** Desenho de um golpe de habilidade que acabou de acontecer (forma, posição e tempo de vida). */
    public static final class StrikeFx {
        private final double x;
        private final double y;
        private final Direction direction;
        private final HitboxShape shape;
        private final double radius;
        private final double width;
        private final WeaponCategory category;
        private final double total;
        private double life;

        StrikeFx(double x, double y, Direction direction, HitboxShape shape, double radius, double width,
                 WeaponCategory category, double life) {
            this.x = x;
            this.y = y;
            this.direction = direction;
            this.shape = shape;
            this.radius = radius;
            this.width = width;
            this.category = category;
            this.total = life;
            this.life = life;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public Direction getDirection() {
            return direction;
        }

        public HitboxShape getShape() {
            return shape;
        }

        public double getRadius() {
            return radius;
        }

        public double getWidth() {
            return width;
        }

        public WeaponCategory getCategory() {
            return category;
        }

        /** 1 recém-criado → 0 sumindo. */
        public double getLifeFraction() {
            return Math.max(0, life / total);
        }
    }
}
