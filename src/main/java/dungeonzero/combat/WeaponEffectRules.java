package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.WeaponEffect;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Regras dos efeitos das armas novas (1.3), num só lugar: modificadores de dano e postura, efeitos depois do acerto
 * (corrosão, queimadura, estilhaço, arco elétrico, onda de prensa) e reações a esquiva perfeita, bloqueio e abate.
 * Tudo avança no quadro do jogo ({@link #update}); nada acumula sem limite.
 */
public final class WeaponEffectRules {

    private double time;
    private double lastBlock = -100;
    private final double[] kills = new double[8];
    private int killIndex;
    private boolean guaranteedCrit;
    private int chargeHits;
    private int coreStrikes;
    private final Map<Enemy, Double> corroded = new IdentityHashMap<>();
    private final Map<Enemy, double[]> burning = new IdentityHashMap<>();
    private BooleanSupplier frequencyActive = () -> false;
    private int procs;

    public WeaponEffectRules() {
        java.util.Arrays.fill(kills, -100);
    }

    /** De onde vem a informação "há uma frequência ativa" (Alabarda de Sobrecarga). */
    public void setFrequencySource(BooleanSupplier source) {
        this.frequencyActive = source == null ? () -> false : source;
    }

    static WeaponEffect effect(Player player) {
        return player.getWeapon() == null ? WeaponEffect.NONE : player.getWeapon().getEffect();
    }

    // ---------- modificadores ----------

    /** Multiplicador de dano do efeito da arma sobre um alvo (antes da defesa e da guarda). */
    double damageFactor(Player player, Enemy enemy, int hitIndex, double fromX, double fromY) {
        double f = corroded.containsKey(enemy) ? WeaponEffect.CORRODE_DAMAGE : 1.0;
        switch (effect(player)) {
            case SENTINEL -> f *= time - lastBlock <= WeaponEffect.SENTINEL_WINDOW ? WeaponEffect.SENTINEL_DAMAGE : 1;
            case SILENT -> f *= !enemy.isAggro() || enemy.isStunned() || enemy.isPostureBroken()
                    ? WeaponEffect.SILENT_DAMAGE : 1;
            case GRAVE -> f *= 1 + Math.min(WeaponEffect.GRAVE_MAX, recentKills() * WeaponEffect.GRAVE_PER_KILL);
            case WATCH -> f *= Math.hypot(enemy.getCenterX() - fromX, enemy.getCenterY() - fromY)
                    > WeaponEffect.WATCH_DISTANCE ? WeaponEffect.WATCH_DAMAGE : 1;
            case CROWD -> f *= 1 + Math.min(WeaponEffect.CROWD_MAX, hitIndex * WeaponEffect.CROWD_PER_TARGET);
            case OVERCHARGE -> f *= frequencyActive.getAsBoolean() ? WeaponEffect.OVERCHARGE_ON
                    : WeaponEffect.OVERCHARGE_OFF;
            default -> {
            }
        }
        return f;
    }

    /** Multiplicador de postura do efeito da arma. */
    double postureFactor(Player player, boolean guarded) {
        return switch (effect(player)) {
            case SENTINEL -> time - lastBlock <= WeaponEffect.SENTINEL_WINDOW ? WeaponEffect.SENTINEL_POSTURE : 1;
            case GUARDBREAK -> guarded ? 2.0 : 1.0;
            default -> 1.0;
        };
    }

    /** Fração do dano que atravessa a guarda frontal de um inimigo. */
    double guardPass(Player player) {
        return effect(player) == WeaponEffect.GUARDBREAK ? WeaponEffect.GUARDBREAK_PASS : CombatSystem.ENEMY_GUARD_PASS;
    }

    /** Crítico garantido pendente (Rapier do Juramento; Estilete de Cobre logo depois da esquiva): consumido no golpe. */
    boolean consumeGuaranteedCrit(Player player) {
        if (guaranteedCrit && effect(player) == WeaponEffect.OATH) {
            guaranteedCrit = false;
            return true;
        }
        if (effect(player) == WeaponEffect.AMBUSH && ambushUntil >= time) {
            ambushUntil = -1; // uma vez por esquiva
            procs++;
            return true;
        }
        return false;
    }

    // ---------- 1.4: adagas ----------

    /** Fim da janela da emboscada (Estilete de Cobre). */
    private double ambushUntil = -1;
    private boolean wasDodging;
    /** O golpe que está sendo aplicado veio pelo flanco (decidido pelo CombatSystem antes de {@link #afterHit}). */
    private boolean flankStrike;

    void setFlankStrike(boolean flank) {
        this.flankStrike = flank;
    }

    /** Janela da emboscada aberta (HUD/testes). */
    public boolean isAmbushReady() {
        return ambushUntil >= time;
    }

    // ---------- reações ----------

    void onBlock() {
        lastBlock = time;
    }

    void onPerfectDodge(Player player) {
        switch (effect(player)) {
            case OATH -> guaranteedCrit = true;
            case MERCURY -> player.restoreAbilityCooldown(player.getAbilityCooldown() - WeaponEffect.MERCURY_SECONDS);
            default -> {
            }
        }
    }

    void onKill() {
        kills[killIndex] = time;
        killIndex = (killIndex + 1) % kills.length;
    }

    private int recentKills() {
        int n = 0;
        for (double k : kills) {
            if (time - k <= WeaponEffect.GRAVE_WINDOW) {
                n++;
            }
        }
        return n;
    }

    /** Depois de um acerto: marcas, queimadura, interrupção e contagem da carga. */
    void afterHit(Player player, Enemy enemy, boolean wasWindingUp, CombatListener listener) {
        switch (effect(player)) {
            case CORRODE -> corroded.put(enemy, time + WeaponEffect.CORRODE_SECONDS);
            case IGNITE -> burning.putIfAbsent(enemy, new double[]{time + 1, 3});
            case OBSIDIAN -> {
                if (wasWindingUp && enemy.isAlive() && !enemy.isBoss() && enemy.interrupt(0.5)) {
                    listener.onEnemyInterrupted(enemy);
                    procs++;
                }
            }
            case CHARGE -> chargeHits++;
            case LACERATE -> {
                if (flankStrike) {
                    bleeding.put(enemy, new double[]{time + 1, 3}); // renova o corte
                    procs++;
                }
            }
            default -> {
            }
        }
    }

    /** Cortes da Adaga de Cristal Partido: inimigo → {próximo pulso, pulsos restantes}. */
    private final Map<Enemy, double[]> bleeding = new java.util.HashMap<>();

    /**
     * Depois de um golpe inteiro: estilhaço (fim da sequência), arco elétrico (carga cheia) e onda de prensa.
     *
     * @param finisher golpe final da sequência ou habilidade
     */
    void afterStrike(CombatSystem combat, Player player, Room room, CombatListener listener, List<Enemy> hit,
                     int lastDamage, boolean finisher) {
        if (hit.isEmpty()) {
            return;
        }
        Enemy first = hit.get(0);
        switch (effect(player)) {
            case SHARD -> {
                if (finisher) {
                    splash(room, listener, first, hit, Math.max(1, (int) Math.round(lastDamage
                            * WeaponEffect.SHARD_DAMAGE)), WeaponEffect.SHARD_RANGE, 1);
                }
            }
            case CHARGE -> {
                if (chargeHits >= WeaponEffect.CHARGE_HITS) {
                    chargeHits = 0;
                    splash(room, listener, first, hit, Math.max(1, (int) Math.round(player.getAttack()
                            * WeaponEffect.CHARGE_DAMAGE)), WeaponEffect.CHARGE_RANGE, 3);
                }
            }
            case CORE_PULSE -> {
                if (++coreStrikes >= WeaponEffect.CORE_PULSE_HITS) {
                    coreStrikes = 0;
                    splash(room, listener, first, hit, Math.max(1, (int) Math.round(player.getAttack()
                            * WeaponEffect.CORE_PULSE_DAMAGE)), WeaponEffect.CORE_PULSE_RANGE, 4);
                    for (Enemy e : room.getEnemies()) {
                        if (e.isAlive() && (hit.contains(e) || Math.hypot(e.getCenterX() - first.getCenterX(),
                                e.getCenterY() - first.getCenterY()) <= WeaponEffect.CORE_PULSE_RANGE)) {
                            corroded.put(e, time + WeaponEffect.CORRODE_SECONDS);
                        }
                    }
                }
            }
            case PRESS_WAVE -> {
                if (finisher) {
                    int dmg = Math.max(1, (int) Math.round(player.getAttack() * WeaponEffect.PRESS_WAVE_DAMAGE));
                    for (Enemy e : room.getEnemies()) {
                        if (e.isAlive() && !hit.contains(e) && !e.isStructure() && Math.hypot(e.getCenterX()
                                - player.getCenterX(), e.getCenterY() - player.getCenterY())
                                <= WeaponEffect.PRESS_WAVE_RADIUS) {
                            deal(e, dmg, listener);
                        }
                    }
                    procs++;
                }
            }
            default -> {
            }
        }
    }

    /** Quebra de postura com o Espadão das Esporas: atordoa quem está perto do alvo. */
    void onPostureBroken(Player player, Enemy target, Room room) {
        if (effect(player) != WeaponEffect.SPORES) {
            return;
        }
        for (Enemy e : room.getEnemies()) {
            if (e != target && e.isAlive() && !e.isBoss() && Math.hypot(e.getCenterX() - target.getCenterX(),
                    e.getCenterY() - target.getCenterY()) <= WeaponEffect.SPORES_RADIUS) {
                e.stun(WeaponEffect.SPORES_STUN);
            }
        }
        procs++;
    }

    private void splash(Room room, CombatListener listener, Enemy origin, List<Enemy> exclude, int damage,
                        double range, int count) {
        List<Enemy> near = new java.util.ArrayList<>();
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive() && !exclude.contains(e) && !e.isStructure() && Math.hypot(e.getCenterX()
                    - origin.getCenterX(), e.getCenterY() - origin.getCenterY()) <= range) {
                near.add(e);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(e -> Math.hypot(e.getCenterX() - origin.getCenterX(),
                e.getCenterY() - origin.getCenterY())));
        for (int i = 0; i < Math.min(count, near.size()); i++) {
            deal(near.get(i), damage, listener);
        }
        if (!near.isEmpty()) {
            procs++;
        }
    }

    /** Dano secundário (estilhaço, arco, onda, queimadura, pulso) contra chefes: metade (1.3). */
    public static final double BOSS_SECONDARY = 0.5;

    private void deal(Enemy e, int damage, CombatListener listener) {
        int dealt = e.takeDamage(e.isBoss() ? Math.max(1, (int) Math.round(damage * BOSS_SECONDARY)) : damage);
        if (dealt > 0) {
            listener.onEnemyDamaged(e, dealt);
            if (!e.isAlive()) {
                listener.onEnemyKilled(e);
                onKill();
            }
        }
    }

    /** Relógio, fim das marcas e pulsos de queimadura. */
    public void update(double dt, Player player, CombatListener listener) {
        time += dt;
        boolean dodging = player.isDodging();
        if (wasDodging && !dodging && effect(player) == WeaponEffect.AMBUSH) {
            ambushUntil = time + WeaponEffect.AMBUSH_WINDOW; // a janela conta a partir do fim da esquiva
        }
        wasDodging = dodging;
        if (!bleeding.isEmpty()) {
            tick(bleeding, player, WeaponEffect.LACERATE_TICK, listener);
        }
        if (!corroded.isEmpty()) { // sem marcas, nada a percorrer (evita iteradores por quadro)
            corroded.values().removeIf(until -> until < time);
        }
        if (burning.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<Enemy, double[]>> it = burning.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, double[]> e = it.next();
            Enemy enemy = e.getKey();
            double[] state = e.getValue();
            if (!enemy.isAlive()) {
                it.remove();
                continue;
            }
            if (time >= state[0]) {
                deal(enemy, Math.max(1, (int) Math.round(player.getAttack() * WeaponEffect.IGNITE_TICK)), listener);
                state[0] += 1;
                state[1]--;
                if (state[1] <= 0) {
                    it.remove();
                }
            }
        }
    }

    private void tick(Map<Enemy, double[]> marks, Player player, double fraction, CombatListener listener) {
        Iterator<Map.Entry<Enemy, double[]>> it = marks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, double[]> e = it.next();
            Enemy enemy = e.getKey();
            double[] state = e.getValue();
            if (!enemy.isAlive()) {
                it.remove();
                continue;
            }
            if (time >= state[0]) {
                deal(enemy, Math.max(1, (int) Math.round(player.getAttack() * fraction)), listener);
                state[0] += 1;
                state[1]--;
                if (state[1] <= 0) {
                    it.remove();
                }
            }
        }
    }

    /** Troca de sala ou nova partida: marcas e queimaduras não seguem o jogador. */
    public void reset() {
        corroded.clear();
        burning.clear();
        bleeding.clear();
        ambushUntil = -1;
        chargeHits = 0;
        coreStrikes = 0;
    }

    public boolean isCorroded(Enemy enemy) {
        return corroded.containsKey(enemy);
    }

    public boolean isBurning(Enemy enemy) {
        return burning.containsKey(enemy);
    }

    public boolean hasGuaranteedCrit() {
        return guaranteedCrit;
    }

    public int getCoreStrikes() {
        return coreStrikes;
    }

    public int getChargeHits() {
        return chargeHits;
    }

    /** Quantas vezes efeitos de arma dispararam (estatísticas e bot). */
    public int getProcs() {
        return procs;
    }
}
