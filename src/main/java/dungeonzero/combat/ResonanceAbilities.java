package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Execução das habilidades especiais. Cada uma é resolvida em um único instante, o que garante que
 * cada inimigo seja atingido no máximo uma vez. Nenhuma habilidade gera frequências.
 */
public class ResonanceAbilities {

    /** Atordoamento causado pelo Colapso Titânico em inimigos não imunes. */
    public static final double COLLAPSE_STUN_SECONDS = 0.3;

    /** Passo usado para medir até onde o feixe da Ruptura vai antes de encontrar uma parede. */
    private static final double RAY_STEP = 4;

    private final ResonanceConfig config;
    private final CombatSystem combat;

    /** Um acerto da habilidade: inimigo e dano aplicado. */
    public record Hit(Enemy enemy, int damage) {
    }

    /**
     * Resultado de uma habilidade.
     *
     * @param hits       acertos (cada inimigo no máximo uma vez)
     * @param killed     inimigos derrotados pela habilidade
     * @param damage     dano total causado
     * @param startX     início do feixe (Ruptura) ou centro (Colapso)
     * @param startY     início do feixe ou centro
     * @param endX       fim do feixe (onde parou)
     * @param endY       fim do feixe
     */
    public record Result(List<Hit> hits, List<Enemy> killed, int damage,
                         double startX, double startY, double endX, double endY, int healed) {

        public Result(List<Hit> hits, List<Enemy> killed, int damage, double startX, double startY, double endX,
                      double endY) {
            this(hits, killed, damage, startX, startY, endX, endY, 0);
        }
    }

    /** Segunda onda pendente do Colapso Ecoante (vinculada ao local e à sala da primeira). */
    private static final class PendingWave {
        final Room room;
        final double x;
        final double y;
        final double radius;
        final int power;
        double remaining;

        PendingWave(Room room, double x, double y, double radius, int power, double remaining) {
            this.room = room;
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.power = power;
            this.remaining = remaining;
        }
    }

    private final List<PendingWave> pendingWaves = new ArrayList<>();

    public ResonanceAbilities(ResonanceConfig config, CombatSystem combat) {
        this.config = config;
        this.combat = combat;
    }

    /**
     * Ruptura Carmesim: golpe perfurante na direção do jogador, com alcance maior, que atinge todos os inimigos
     * alinhados até a primeira parede. Dano = 150% do ataque, considerando a defesa de cada inimigo.
     */
    public Result castCrimsonRupture(Player player, Room room) {
        return castCrimsonRupture(player, room, null);
    }

    /**
     * Ruptura Carmesim com modificação (null = original). Voraz/Espectral mudam dano e alcance; Vital cura 10% do
     * dano causado a inimigos vivos, até 15% da vida máxima. O feixe nunca atravessa paredes.
     */
    public Result castCrimsonRupture(Player player, Room room, ResonanceModifier modifier) {
        ResonanceForm form = formFor(ResonanceCombination.CRIMSON_RUPTURE, player);
        lastForm = form;
        if (form.getDash() > 0) {
            Direction d = player.getFacing();
            combat.getCollision().move(player, d.getDx() * form.getDash(), d.getDy() * form.getDash(), room);
        }
        if (form == ResonanceForm.ADVANCE_IMPACT) {
            // manoplas, martelo e mangual: o feixe vira um impacto curto em volta do ponto de chegada
            int power = (int) Math.round(abilityPower(player, config.ruptureDamageMultiplier(), modifier)
                    * form.getDamage());
            Result r = collapseWave(room, player.getCenterX(), player.getCenterY(),
                    config.collapseRadius() * form.getRadius(), power, false, form);
            return heal(player, modifier, r);
        }
        Result first = ruptureBeam(player, room, modifier, form);
        if (form == ResonanceForm.DASH_SEQUENCE) {
            // adagas: segundo corte depois do avanço, do novo ponto (inimigos já atingidos recebem de novo)
            Direction d = player.getFacing();
            combat.getCollision().move(player, d.getDx() * form.getDash(), d.getDy() * form.getDash(), room);
            Result second = ruptureBeam(player, room, modifier, form);
            List<Hit> hits = new ArrayList<>(first.hits());
            hits.addAll(second.hits());
            List<Enemy> killed = new ArrayList<>(first.killed());
            killed.addAll(second.killed());
            first = new Result(Collections.unmodifiableList(hits), Collections.unmodifiableList(killed),
                    first.damage() + second.damage(), first.startX(), first.startY(), second.endX(), second.endY(),
                    first.healed() + second.healed());
        }
        return first;
    }

    /** Forma da combinação com a arma em mãos (sem arma: a forma original). */
    static ResonanceForm formFor(ResonanceCombination combination, Player player) {
        return ResonanceForm.of(combination, player.getWeapon() == null ? null : player.getWeaponCategory());
    }

    private ResonanceForm lastForm;
    /** Encantamento e sinergias (1.3): tamanho e duração do véu e dano das combinações. */
    private BuildTuning tuning = BuildTuning.NEUTRAL;

    public void setTuning(BuildTuning tuning) {
        this.tuning = tuning == null ? BuildTuning.NEUTRAL : tuning;
    }

    /** Forma usada na última Ruptura ou no último Colapso (efeitos visuais e estatísticas). */
    public ResonanceForm getLastForm() {
        return lastForm;
    }

    private Result heal(Player player, ResonanceModifier modifier, Result r) {
        if (modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.LIFESTEAL && r.damage() > 0) {
            int cap = (int) Math.floor(player.getMaxHp() * ResonanceModifier.LIFESTEAL_CAP);
            int healed = player.heal(Math.min(cap, (int) Math.round(r.damage() * ResonanceModifier.LIFESTEAL_FRACTION)));
            return new Result(r.hits(), r.killed(), r.damage(), r.startX(), r.startY(), r.endX(), r.endY(), healed);
        }
        return r;
    }

    private Result ruptureBeam(Player player, Room room, ResonanceModifier modifier, ResonanceForm form) {
        Direction dir = player.getFacing();
        double startX = player.getCenterX();
        double startY = player.getCenterY() - Attack.BODY_OFFSET_Y;
        double range = config.ruptureRange() * (modifier == null ? 1 : modifier.getSizeMultiplier())
                * form.getLength();
        double reach = reachUntilWall(room, startX, startY, dir, range);
        double endX = startX + dir.getDx() * reach;
        double endY = startY + dir.getDy() * reach;
        double half = config.ruptureWidth() * form.getWidth() / 2.0;
        Rectangle2D.Double area = new Rectangle2D.Double(
                Math.min(startX, endX) - (dir.getDx() == 0 ? half : 0),
                Math.min(startY, endY) - (dir.getDy() == 0 ? half : 0),
                Math.abs(endX - startX) + (dir.getDx() == 0 ? half * 2 : 0),
                Math.abs(endY - startY) + (dir.getDy() == 0 ? half * 2 : 0));
        int power = (int) Math.round(abilityPower(player, config.ruptureDamageMultiplier(), modifier)
                * form.getDamage() * tuning.comboDamage());
        List<Hit> hit = new ArrayList<>();
        List<Enemy> killed = new ArrayList<>();
        int total = 0;
        for (Enemy enemy : room.getEnemies()) {
            if (!enemy.isAlive() || !area.intersects(enemy.getHurtBounds())
                    || !LineOfSight.isClear(room, startX, startY, enemy.getCenterX(), enemy.getCenterY())) {
                continue;
            }
            int damage = enemy.takeDamage(Math.max(1, (int) Math.round(
                    DamageCalculator.damage(power, enemy.getTotalDefense()) * enemy.abilityDamageFactor())));
            if (damage > 0) {
                hit.add(new Hit(enemy, damage));
                total += damage;
                if (!enemy.isAlive()) {
                    killed.add(enemy);
                } else if (form.getPosture() > 0) {
                    enemy.addPosture(form.getPosture());
                }
            }
        }
        if (modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.RELAY_CHARGE
                && room.getCircuit() != null) {
            int metal = 0;
            for (Hit h : hit) {
                metal += h.enemy().isMetallic() ? 1 : 0;
            }
            for (dungeonzero.dungeon.ResonanceRelay relay : room.getCircuit().getRelays()) {
                relay.reduceCooldown(metal * ResonanceModifier.CONDUCTIVE_SECONDS);
            }
        }
        int healed = 0;
        if (modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.LIFESTEAL && total > 0) {
            int cap = (int) Math.floor(player.getMaxHp() * ResonanceModifier.LIFESTEAL_CAP);
            healed = player.heal(Math.min(cap, (int) Math.round(total * ResonanceModifier.LIFESTEAL_FRACTION)));
        }
        return new Result(Collections.unmodifiableList(hit), Collections.unmodifiableList(killed), total,
                startX, startY, endX, endY, healed);
    }

    /**
     * Colapso Titânico: onda de impacto em volta do jogador. Atinge inimigos no raio que não estejam protegidos
     * por paredes, com 130% do ataque, e os repele e atordoa por {@link #COLLAPSE_STUN_SECONDS} (exceto os imunes).
     */
    public Result castTitanicCollapse(Player player, Room room) {
        return castTitanicCollapse(player, room, null);
    }

    /**
     * Colapso Titânico com modificação (null = original). Brutal: mais dano, raio menor. Gravitacional: atrai em vez
     * de repelir (respeita paredes e imunidades). Ecoante: 60% agora e 40% no mesmo local depois de 0,6 s.
     */
    public Result castTitanicCollapse(Player player, Room room, ResonanceModifier modifier) {
        ResonanceForm form = formFor(ResonanceCombination.TITANIC_COLLAPSE, player);
        lastForm = form;
        double cx = player.getCenterX();
        double cy = player.getCenterY();
        double radius = collapseRadius(modifier) * form.getRadius();
        boolean echo = modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.ECHO;
        int fullPower = (int) Math.round(abilityPower(player, config.collapseDamageMultiplier(), modifier)
                * form.getDamage() * tuning.comboDamage());
        int power = echo ? (int) Math.round(fullPower * ResonanceModifier.ECHO_FIRST) : fullPower;
        boolean pull = modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.PULL;
        Result result = collapseWave(room, cx, cy, radius, power, pull, form);
        if (form.getSecondWave() > 0) {
            // martelo e mangual: segunda onda mais larga logo depois (metade da potência)
            pendingWaves.add(new PendingWave(room, cx, cy, radius * form.getSecondWave(), (int) Math.round(fullPower
                    * 0.5), 0.3));
        }
        if (modifier != null && modifier.getBehavior() == ResonanceModifier.Behavior.STABILIZE) {
            if (room.getCircuit() != null) {
                room.getCircuit().setStabilizedTimer(Math.max(room.getCircuit().getStabilizedTimer(),
                        ResonanceModifier.STABILIZE_SECONDS));
            }
            for (dungeonzero.dungeon.Hazard h : room.getHazards()) {
                if ((h.getKind() == dungeonzero.dungeon.Hazard.Kind.HEAT
                        || h.getKind() == dungeonzero.dungeon.Hazard.Kind.SNARE
                        || h.getKind() == dungeonzero.dungeon.Hazard.Kind.PRESS)
                        && Math.hypot(h.getX() - cx, h.getY() - cy) <= radius + h.getRadius()) {
                    h.extinguish();
                }
            }
        }
        if (echo) {
            pendingWaves.add(new PendingWave(room, cx, cy, radius,
                    (int) Math.round(fullPower * ResonanceModifier.ECHO_SECOND), ResonanceModifier.ECHO_DELAY));
        }
        return result;
    }

    /** Raio do Colapso com a modificação. */
    public double collapseRadius(ResonanceModifier modifier) {
        return config.collapseRadius() * (modifier == null ? 1 : modifier.getSizeMultiplier());
    }

    /** Uma onda do Colapso: cada inimigo no raio (sem parede no caminho) é atingido no máximo uma vez. */
    private Result collapseWave(Room room, double cx, double cy, double radius, int power, boolean pull) {
        return collapseWave(room, cx, cy, radius, power, pull, null);
    }

    private Result collapseWave(Room room, double cx, double cy, double radius, int power, boolean pull,
                                ResonanceForm form) {
        List<Hit> hit = new ArrayList<>();
        List<Enemy> killed = new ArrayList<>();
        List<Enemy> pulled = new ArrayList<>();
        int total = 0;
        for (Enemy enemy : room.getEnemies()) {
            if (!enemy.isAlive() || distanceToBounds(cx, cy, enemy.getBounds()) > radius
                    || !LineOfSight.isClear(room, cx, cy, enemy.getCenterX(), enemy.getCenterY())) {
                continue;
            }
            int damage = enemy.takeDamage(Math.max(1, (int) Math.round(
                    DamageCalculator.damage(power, enemy.getTotalDefense()) * enemy.abilityDamageFactor())));
            if (damage > 0) {
                hit.add(new Hit(enemy, damage));
                total += damage;
                if (!enemy.isAlive()) {
                    killed.add(enemy);
                } else {
                    if (pull) {
                        if (pullToward(enemy, cx, cy, room)) {
                            pulled.add(enemy);
                        }
                    } else {
                        combat.applyKnockback(enemy, cx, cy, config.collapseKnockback()
                                * (form == null ? 1 : form.getKnockback()), room);
                    }
                    if (form != null && form.getPosture() > 0) {
                        enemy.addPosture(form.getPosture());
                    }
                    // Impacto pesado: pressiona a postura (a quebra é anunciada pelo jogo no mesmo quadro).
                    enemy.addPosture(PostureRules.get().collapsePressure());
                    if (!enemy.isKnockbackImmune() && !enemy.isPostureBroken()) {
                        enemy.stun(COLLAPSE_STUN_SECONDS); // atordoamento breve: interrompe preparação e guarda
                    }
                }
            }
        }
        separate(pulled, room);
        return new Result(Collections.unmodifiableList(hit), Collections.unmodifiableList(killed), total,
                cx, cy, cx, cy);
    }

    /** Atrai o inimigo em direção ao ponto, mantendo distância mínima. Imunes não se movem. */
    private boolean pullToward(Enemy enemy, double cx, double cy, Room room) {
        if (enemy.isKnockbackImmune()) {
            return false;
        }
        double dx = cx - enemy.getCenterX();
        double dy = cy - enemy.getCenterY();
        double length = Math.hypot(dx, dy);
        double step = Math.min(ResonanceModifier.PULL_DISTANCE, length - ResonanceModifier.PULL_MIN_DISTANCE);
        if (step <= 0) {
            return true;
        }
        combat.getCollision().move(enemy, dx / length * step, dy / length * step, room);
        return true;
    }

    /** Afasta inimigos atraídos que ficaram sobrepostos (respeitando paredes). */
    private void separate(List<Enemy> enemies, Room room) {
        for (int i = 0; i < enemies.size(); i++) {
            for (int j = i + 1; j < enemies.size(); j++) {
                Enemy a = enemies.get(i);
                Enemy b = enemies.get(j);
                if (!a.getBounds().intersects(b.getBounds())) {
                    continue;
                }
                double dx = b.getCenterX() - a.getCenterX();
                double dy = b.getCenterY() - a.getCenterY();
                double length = Math.hypot(dx, dy);
                if (length < 1e-6) {
                    dx = 1;
                    dy = 0;
                    length = 1;
                }
                double push = (a.getWidth() + b.getWidth()) / 4.0;
                combat.getCollision().move(a, -dx / length * push, -dy / length * push, room);
                combat.getCollision().move(b, dx / length * push, dy / length * push, room);
            }
        }
    }

    /**
     * Avança as segundas ondas do Colapso Ecoante. Ondas de outra sala são descartadas.
     *
     * @return resultados das ondas disparadas neste quadro
     */
    public List<Result> update(double deltaSeconds, Room currentRoom) {
        List<Result> fired = new ArrayList<>();
        java.util.Iterator<PendingWave> it = pendingWaves.iterator();
        while (it.hasNext()) {
            PendingWave wave = it.next();
            if (wave.room != currentRoom) {
                it.remove();
                continue;
            }
            wave.remaining -= deltaSeconds;
            if (wave.remaining <= 0) {
                it.remove();
                fired.add(collapseWave(wave.room, wave.x, wave.y, wave.radius, wave.power, false));
            }
        }
        return fired;
    }

    /** Cancela ondas pendentes (saída da sala, fim ou nova partida). */
    public void cancelPending() {
        pendingWaves.clear();
    }

    public int getPendingWaveCount() {
        return pendingWaves.size();
    }

    /** Véu Glacial: área de lentidão no ponto onde a esquiva começou. */
    public AreaEffectSystem.AreaEffect castGlacialVeil(double x, double y, AreaEffectSystem areas) {
        return castGlacialVeil(x, y, areas, 0);
    }

    /** Véu Glacial com duração extra (bônus de equipamento). */
    public AreaEffectSystem.AreaEffect castGlacialVeil(double x, double y, AreaEffectSystem areas, double extraSeconds) {
        return castGlacialVeil(x, y, areas, extraSeconds, null);
    }

    /**
     * Véu Glacial com modificação. A duração é (base + equipamento) x modificação, limitada a 2x a base.
     * No Véu Estilhaçado esta é a primeira das duas áreas; a segunda vem de {@link #castGlacialVeil} no fim da
     * esquiva, com os mesmos parâmetros.
     */
    public AreaEffectSystem.AreaEffect castGlacialVeil(double x, double y, AreaEffectSystem areas, double extraSeconds,
                                                       ResonanceModifier modifier) {
        return castGlacialVeil(x, y, areas, extraSeconds, modifier, ResonanceForm.VEIL);
    }

    /** Véu Glacial na forma da arma (tamanho, duração e lentidão próprios; os limites de 2x continuam). */
    public AreaEffectSystem.AreaEffect castGlacialVeil(double x, double y, AreaEffectSystem areas, double extraSeconds,
                                                       ResonanceModifier modifier, ResonanceForm form) {
        ResonanceForm f = form == null ? ResonanceForm.VEIL : form;
        lastForm = f;
        double sizeMult = (modifier == null ? 1 : modifier.getSizeMultiplier()) * f.getRadius() * tuning.veilRadius();
        double durationFraction = (modifier == null ? 0 : modifier.getDurationMultiplier() - 1)
                + (f.getVeilDuration() - 1) + (tuning.veilDuration() - 1);
        double duration = WeavingLimits.duration(config.veilDuration(), extraSeconds, durationFraction);
        double slow = Math.min(0.85, Math.max(0.05, config.veilSlow() + (modifier == null ? 0 : modifier.getSlowDelta())
                + f.getVeilSlow()));
        return areas.add(AreaEffectSystem.Kind.GLACIAL_VEIL, x, y, config.veilRadius() * sizeMult, duration, slow);
    }

    /** Forma do véu com a arma do jogador. */
    public static ResonanceForm veilForm(Player player) {
        return formFor(ResonanceCombination.GLACIAL_VEIL, player);
    }

    /**
     * Poder de uma habilidade: ataque efetivo do jogador (com arma e acessório) × multiplicador da habilidade ×
     * (1 + bônus de dano de habilidade dos equipamentos). A defesa do inimigo é aplicada depois.
     */
    public static int abilityPower(Player player, double multiplier) {
        return abilityPower(player, multiplier, null);
    }

    /**
     * Poder com modificação: ataque x multiplicador x (1 + bônus de equipamento) x dano da modificação, com o
     * produto dos bônus de habilidade limitado a {@link WeavingLimits#MAX_ABILITY_DAMAGE_MULTIPLIER}.
     */
    public static int abilityPower(Player player, double multiplier, ResonanceModifier modifier) {
        double bonus = player.getInventory().getResonanceBonus().abilityDamageBonus();
        double abilityMult = WeavingLimits.abilityDamage((1 + bonus) * (modifier == null ? 1
                : modifier.getDamageMultiplier()));
        // 1.2: a eficiência de ressonância acima da base (Harmonia, Elixir de Ressonância) também soma ao dano das
        // habilidades, na mesma proporção — quem investe em ressonância ganha força, não só duração.
        double harmony = 1 + Math.max(0, player.getAttributes().value(dungeonzero.items.Attribute.RESONANCE_EFFICIENCY)
                - 1);
        return (int) Math.round(player.getAttack() * multiplier * abilityMult * harmony);
    }

    /** Distância percorrida a partir do ponto, na direção indicada, até a primeira parede (limitada ao alcance). */
    private static double reachUntilWall(Room room, double x, double y, Direction dir, double maxRange) {
        int t = GameConfig.TILE_SIZE;
        double reach = 0;
        while (reach + RAY_STEP <= maxRange) {
            double nx = x + dir.getDx() * (reach + RAY_STEP);
            double ny = y + dir.getDy() * (reach + RAY_STEP);
            if (room.isSolid((int) Math.floor(nx / t), (int) Math.floor(ny / t))) {
                break;
            }
            reach += RAY_STEP;
        }
        return reach;
    }

    private static double distanceToBounds(double x, double y, Rectangle2D r) {
        double dx = Math.max(Math.max(r.getMinX() - x, 0), x - r.getMaxX());
        double dy = Math.max(Math.max(r.getMinY() - y, 0), y - r.getMaxY());
        return Math.hypot(dx, dy);
    }
}
