package dungeonzero.core;

import dungeonzero.ai.AISystem;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.combat.CombatListener;
import dungeonzero.combat.EliteSystem;
import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceAbilities;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceListener;
import dungeonzero.combat.ResonanceState;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.combat.ResonanceType;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.Player;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.MessageSystem;
import dungeonzero.systems.CorruptionSystem;
import dungeonzero.systems.SoundSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.systems.TutorialSystem;
import dungeonzero.utils.Palette;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Traduz eventos de combate e de Ressonância em consequências: progresso da Ressonância, estatísticas,
 * números flutuantes, partículas, faixas de aviso e dicas do tutorial. Também repassa à IA adaptativa os
 * eventos reais que ela observa. Não contém regras de combate.
 */
final class CombatEventHandler implements CombatListener, ResonanceListener {

    /** Partículas por segundo da aura de cada frequência ativa. */
    private static final double AURA_RATE = 26;

    private final EffectSystem effects;
    private final ParticleSystem particles;
    private final MessageSystem messages;
    private final TutorialSystem tutorial;
    private final Supplier<CombatStatistics> statistics;
    private final Supplier<Player> player;
    private final IntSupplier floorNumber;
    private ResonanceSystem resonance;
    private AISystem ai;
    private SoundSystem sound = new SoundSystem(false);
    private double auraAccumulator;
    /** Cadência de Combate (1.3) e de onde vem "há luta na sala". */
    private final dungeonzero.combat.CadenceSystem cadence = new dungeonzero.combat.CadenceSystem();
    private java.util.function.BooleanSupplier inCombat = () -> true;

    void setCombatSupplier(java.util.function.BooleanSupplier supplier) {
        this.inCombat = supplier == null ? () -> true : supplier;
    }

    dungeonzero.combat.CadenceSystem getCadence() {
        return cadence;
    }

    private void beat(dungeonzero.combat.CadenceSystem.Beat b) {
        Player p = player.get();
        boolean slow = p != null && p.getWeapon() != null && p.getWeapon().getCooldown() >= 0.7;
        cadence.record(b, inCombat.getAsBoolean(), slow);
    }

    /** Avança a Cadência; um pulso pronto vira uma oportunidade extra de ressonância. */
    void updateCadence(double dt, Player p) {
        cadence.update(dt, inCombat.getAsBoolean());
        if (cadence.consumePulse() && resonance != null) {
            dungeonzero.combat.ResonanceType type = cadence.pulseFrequency(resonance.getState().getActiveTypes());
            if (resonance.grantCadencePulse(type)) {
                statistics.get().recordCadencePulse();
                effects.spawn("CADÊNCIA", p.getCenterX(), p.getY() - 44, EffectSystem.Kind.PERFECT);
                particles.burst(p.getCenterX(), p.getCenterY(), 18, 40, 140, 0.5, 2, Palette.FX_SILVER, 0);
            }
        }
    }

    @Override
    public void onPerfectBlock(long attackId, double x, double y) {
        sound.play(SoundSystem.Sound.PERFECT_BLOCK);
        statistics.get().recordBlockedAttack();
        statistics.get().recordPerfectBlock();
        statistics.get().recordStableFrequency();
        resonance.onPerfectBlock(attackId);
        ai.onBlockSuccess(attackId);
        player.get().playParryPose(dungeonzero.combat.CombatSystem.COUNTER_WINDOW); // 1.4.1: quadros do desvio
        effects.spawnBlockFlash(x, y - 8);
        effects.spawnPerfectFlash(x, y - 8);
        effects.spawn("BLOQUEIO PERFEITO", x, y - 30, EffectSystem.Kind.PERFECT);
        particles.burst(x, y - 8, 18, 60, 180, 0.4, 2, Palette.FX_SILVER, 0);
        sound.play(SoundSystem.Sound.POSTURE_BREAK);
        beat(dungeonzero.combat.CadenceSystem.Beat.PERFECT_BLOCK);
        tutorial.trigger(TutorialSystem.Tip.FORTRESS, floorNumber.getAsInt());
    }

    @Override
    public void onPrecisePerfectDodge() {
        resonance.markNextStable();
        statistics.get().recordStableFrequency();
    }

    @Override
    public void onCounterAttack(Enemy enemy) {
        statistics.get().recordCounterAttack();
        effects.spawn("CONTRA-ATAQUE", enemy.getCenterX(), enemy.getY() - 46, EffectSystem.Kind.CRITICAL);
        effects.hitstop(0.05);
        beat(dungeonzero.combat.CadenceSystem.Beat.COUNTER);
    }

    @Override
    public void onComboFinisher() {
        beat(dungeonzero.combat.CadenceSystem.Beat.COMBO_FINISHER);
    }

    CombatEventHandler(EffectSystem effects, ParticleSystem particles, MessageSystem messages,
                       TutorialSystem tutorial, Supplier<CombatStatistics> statistics,
                       Supplier<Player> player, IntSupplier floorNumber) {
        this.effects = effects;
        this.particles = particles;
        this.messages = messages;
        this.tutorial = tutorial;
        this.statistics = statistics;
        this.player = player;
        this.floorNumber = floorNumber;
    }

    /** Ligação feita após a criação do ResonanceSystem (que recebe este objeto como ouvinte). */
    void attach(ResonanceSystem resonanceSystem) {
        this.resonance = resonanceSystem;
    }

    /** Saída dos efeitos sonoros. */
    void attach(SoundSystem soundSystem) {
        this.sound = soundSystem;
    }

    /** Ligação com a IA adaptativa, que passa a receber os eventos de combate. */
    void attach(AISystem aiSystem) {
        this.ai = aiSystem;
    }

    // ---------- CombatListener ----------

    @Override
    public void onValidPlayerAttack() {
        Player p = player.get();
        beat(p != null && p.getWeaponCategory().isRanged() ? dungeonzero.combat.CadenceSystem.Beat.RANGED_HIT
                : dungeonzero.combat.CadenceSystem.Beat.HIT);
        statistics.get().recordValidAttack();
        resonance.onValidAttack();
        tutorial.trigger(TutorialSystem.Tip.FURY, floorNumber.getAsInt());
    }

    @Override
    public void onEnemyDamaged(Enemy enemy, int damage) {
        Player hitter = player.get();
        sound.play(SoundSystem.impactFor(hitter == null || hitter.getWeapon() == null ? null
                : hitter.getWeapon().getWeaponCategory(), enemy.isMetallic())); // 1.4.1: pesada, perfurante ou alvo
        if (ai != null && hitter.getWeapon() != null) {
            ai.recordWeaponHit(hitter.getWeapon().getWeaponCategory().name()); // preferência de arma (memória)
        }
        ai.onPlayerAttackLanded(enemy);
        ai.onEnemyDamaged(enemy, damage);
        effects.hitstop(hitstopFor(hitter)); // peso do impacto pela arma (críticos, quebras e chefes pedem mais)
        effects.spawn(String.valueOf(damage), enemy.getCenterX(), enemy.getY() - 20, EffectSystem.Kind.ENEMY_DAMAGE);
        particles.burst(enemy.getCenterX(), enemy.getCenterY() - 6, 6, 40, 110, 0.3, 2, Palette.FX_IMPACT, 120);
        // Defesas dos chefes: o jogador vê por que o golpe rendeu pouco (e quando rendeu muito).
        if (enemy instanceof dungeonzero.entities.DungeonKeeper k) {
            effects.spawn(k.isOpen() ? "BRECHA!" : "carapaça", enemy.getCenterX(), enemy.getY() - 36,
                    k.isOpen() ? EffectSystem.Kind.CRITICAL : EffectSystem.Kind.BLOCK);
        } else if (enemy instanceof dungeonzero.entities.caverns.DesecratedKnight dk
                && dk.getStance() == dungeonzero.entities.caverns.DesecratedKnight.Stance.BULWARK
                && !dk.isShiftingStance() && !dk.isPostureBroken()) {
            Player p = player.get();
            if (dk.shieldCovers(p.getCenterX(), p.getCenterY())) {
                effects.spawn("ESCUDO", enemy.getCenterX(), enemy.getY() - 36, EffectSystem.Kind.BLOCK);
            }
        }
    }

    /** Corrupção do quadro: efeito "Corrompido" ao atingir o limite e dano das áreas do vazio. */
    void onCorruption(CorruptionSystem.Result result, Player player) {
        if (result.voidDamage() > 0) {
            onPlayerDamaged(result.voidDamage(), player.getCenterX(), player.getCenterY());
        }
        if (result.corruptedNow()) {
            effects.spawn("CORROMPIDO!", player.getCenterX(), player.getY() - 30, EffectSystem.Kind.CRITICAL);
            particles.burst(player.getCenterX(), player.getCenterY() - 6, 22, 50, 140, 0.6, 2, 0xFFB45CFF, -20);
            sound.play(SoundSystem.Sound.POSTURE_BREAK);
            messages.show("Corrompido: defesa e cura reduzidas, Ressonância instável. Saia das áreas violeta.", 3.0);
        }
    }

    /**
     * Entrada na arena: tremor e som nos chefes principais e animação de entrada. O nome, o epíteto e a dica vêm do
     * cartão de apresentação do HUD (1.4.1, {@code BossIntro}) — sem faixa duplicada.
     */
    void onBossIntro(Enemy boss, int floor) {
        if (boss == null) {
            return;
        }
        if (boss instanceof CavernBoss cb) {
            boss.playClipAnimation("entry"); // chefes com folha própria (Fundição) tocam a entrada
            if (cb.isMainBoss()) {
                effects.shake(5, 0.6);
                sound.play(SoundSystem.Sound.KEEPER_PHASE);
            }
        }
    }

    /** Chefe derrotado: explosão de partículas, onda e tremor (animação de derrota). */
    void onBossDefeated(Enemy boss) {
        // 1.4.3: derrota proporcional — chefes de 10/20/30 tremem mais e por mais tempo, com hitstop de encerramento;
        // a animação de derrota própria de cada chefe toca como efeito (folha articulada)
        boolean major = floorNumber.getAsInt() % 10 == 0;
        effects.hitstop(major ? 0.22 : 0.14);
        effects.shake(major ? 8 : 5, major ? 1.1 : 0.7);
        effects.spawnShockwave(boss.getCenterX(), boss.getCenterY(), major ? 220 : 160);
        particles.burst(boss.getCenterX(), boss.getCenterY() - 20, 70, 60, 260, 1.2, 3, 0xFFB45CFF, -30);
        particles.burst(boss.getCenterX(), boss.getCenterY() - 20, 30, 30, 140, 1.4, 2, 0xFFFFE9A0, -60);
        sound.play(SoundSystem.Sound.KEEPER_PHASE);
        effects.spawn("DERROTADO", boss.getCenterX(), boss.getY() - 50, EffectSystem.Kind.CRITICAL);
    }

    /** Morte de um elite: estilhaços do Corrompido ou vacilo dos aliados do Comandante. */
    void onEliteDeath(Enemy enemy, EliteSystem.DeathResult result) {
        int color = enemy.getElite().color();
        particles.burst(enemy.getCenterX(), enemy.getCenterY() - 4, 18, 60, 160, 0.5, 2, color, 40);
        if (result.shards() > 0) {
            effects.spawnShockwave(enemy.getCenterX(), enemy.getCenterY(), 26);
            sound.play(SoundSystem.Sound.POSTURE_BREAK);
        }
        for (Enemy ally : result.staggered()) {
            effects.spawn("VACILA", ally.getCenterX(), ally.getY() - 26, EffectSystem.Kind.BLOCK);
        }
    }

    @Override
    public void onPostureBreak(Enemy enemy) {
        statistics.get().recordPostureBreak();
        beat(dungeonzero.combat.CadenceSystem.Beat.POSTURE_BREAK);
        Player reaper = player.get();
        if (reaper.getWeapon() != null && reaper.getWeapon().getEffect() == dungeonzero.items.WeaponEffect.REAPER
                && reaper.isAlive()) {
            int healed = reaper.heal((int) Math.round(reaper.getMaxHp() * dungeonzero.items.WeaponEffect.REAPER_HEAL));
            if (healed > 0) {
                effects.spawn("+" + healed, reaper.getCenterX(), reaper.getY() - 30, EffectSystem.Kind.HEAL);
            }
        }
        effects.spawn("QUEBRA!", enemy.getCenterX(), enemy.getY() - 40, EffectSystem.Kind.CRITICAL);
        effects.spawnShockwave(enemy.getCenterX(), enemy.getCenterY(), 34);
        effects.shake(3, 0.18);
        particles.burst(enemy.getCenterX(), enemy.getCenterY() - 4, 16, 70, 170, 0.45, 2, 0xFFFFE9A0, 60);
        sound.play(SoundSystem.Sound.POSTURE_BREAK);
    }

    @Override
    public void onEnemyInterrupted(Enemy enemy) {
        effects.spawn("INTERROMPIDO", enemy.getCenterX(), enemy.getY() - 30, EffectSystem.Kind.BLOCK);
    }

    @Override
    public void onCriticalHit(Enemy enemy, int damage) {
        effects.hitstop(CRIT_HITSTOP); // 1.4.3: o crítico "pesa" um pouco mais que o acerto comum (máx. 0,07 s)
        effects.spawn("CRÍTICO!", enemy.getCenterX(), enemy.getY() - 34, EffectSystem.Kind.CRITICAL);
        particles.burst(enemy.getCenterX(), enemy.getCenterY(), 10, 60, 140, 0.35, 2, 0xFFFFD648, 0);
    }

    /** Hitstop do golpe crítico (1.4.3). */
    static final double CRIT_HITSTOP = 0.07;

    /** Hitstop do acerto comum pela categoria (1.4): armas pesadas "param" mais o mundo; rápidas, menos. */
    static double hitstopFor(Player p) {
        if (p == null || p.getWeapon() == null) {
            return 0.03;
        }
        return switch (p.getWeaponCategory()) {
            case HAMMER, GREATSWORD, FLAIL -> 0.05;
            case AXE, HALBERD, SCYTHE -> 0.04;
            case DAGGER, DUAL_BLADES, GAUNTLETS, RAPIER -> 0.02;
            default -> 0.03;
        };
    }

    @Override
    public void onStrikeResisted(Enemy enemy, double factor) {
        if (enemy instanceof dungeonzero.entities.DungeonKeeper
                || enemy instanceof dungeonzero.entities.caverns.DesecratedKnight) {
            return; // esses dois já têm aviso próprio (carapaça/escudo)
        }
        effects.spawn("resistido", enemy.getCenterX(), enemy.getY() - 32, EffectSystem.Kind.BLOCK);
        particles.burst(enemy.getCenterX(), enemy.getCenterY() - 6, 5, 40, 100, 0.25, 2, Palette.FX_SILVER, 140);
    }

    @Override
    public void onFlankStrike(Enemy enemy, int damage) {
        // 1.4: o flanco da adaga tem marca própria (texto curto e lascas claras atrás do inimigo)
        effects.spawn("FLANCO", enemy.getCenterX(), enemy.getY() - 26, EffectSystem.Kind.CRITICAL);
        particles.burst(enemy.getCenterX() - enemy.getFacingX() * 8, enemy.getCenterY() - enemy.getFacingY() * 8, 6,
                50, 120, 0.25, 2, 0xFFE6ECFF, 0);
    }

    @Override
    public void onEnemyKilled(Enemy enemy) {
        statistics.get().recordEnemyDefeated(false);
        deathBurst(enemy);
    }

    @Override
    public void onPlayerDamaged(int damage, double x, double y) {
        ai.onPlayerDamaged(damage);
        sound.play(SoundSystem.Sound.HIT_FLESH); // 1.4.4 (§8): o herói ferido não tinha som — só o número e o sangue
        effects.spawn("-" + damage, x, y - 24, EffectSystem.Kind.PLAYER_DAMAGE);
        particles.burst(x, y + 4, 8, 40, 120, 0.35, 2, Palette.FX_BLOOD, 160);
        resonance.onUnblockedDamage();
    }

    @Override
    public void onAttackBlocked(long attackId, int damage, double x, double y) {
        sound.play(SoundSystem.Sound.BLOCK);
        beat(dungeonzero.combat.CadenceSystem.Beat.BLOCK);
        statistics.get().recordBlockedAttack();
        resonance.onBlock(attackId);
        ai.onBlockSuccess(attackId);
        effects.spawnBlockFlash(x, y - 8);
        effects.spawn(damage > 0 ? "BLOQUEIO -" + damage : "BLOQUEIO", x, y - 30, EffectSystem.Kind.BLOCK);
        particles.burst(x, y - 8, 12, 60, 160, 0.35, 2, Palette.FX_SILVER, 200);
        tutorial.trigger(TutorialSystem.Tip.FORTRESS, floorNumber.getAsInt());
    }

    @Override
    public void onPerfectDodge(boolean special, double x, double y) {
        sound.play(SoundSystem.Sound.PERFECT_DODGE);
        statistics.get().recordPerfectDodge();
        ai.onPerfectDodge();
        effects.spawnPerfectFlash(x, y - 8);
        effects.spawn("PERFEITO", x, y - 34, EffectSystem.Kind.PERFECT);
        particles.burst(x, y - 8, 16, 50, 150, 0.45, 2, Palette.FX_BLUE, 0);
        if (!special) {
            resonance.onPerfectDodge();
            beat(dungeonzero.combat.CadenceSystem.Beat.PERFECT_DODGE);
        }
    }

    @Override
    public void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome) {
        ai.onEnemyAttackResolved(enemy, outcome);
        if (enemy.isBoss() && enemy.getStrikeKind() != null) {
            bossImpact(enemy, enemy.getStrikeKind());
        }
    }

    /**
     * 1.4.3: impacto do golpe de chefe proporcional ao tamanho e à força — onda no chão e tremor sempre que o golpe
     * sai (acertando ou não: o peso é do chefe), maiores nos golpes circulares e pesados e nos chefes de 10/20/30.
     * O tremor respeita "Reduzir tremor" (EffectSystem) e as partículas, a opção de partículas.
     */
    void bossImpact(Enemy boss, Enemy.StrikeKind kind) {
        boolean heavy = kind == Enemy.StrikeKind.SLAM || kind == Enemy.StrikeKind.HEAVY;
        if (heavy) {
            sound.play(SoundSystem.Sound.HIT_HEAVY); // 1.4.4 (§8): o golpe pesado do chefe tremia a tela em silêncio
        }
        double size = Math.min(1.6, boss.getVisualHeight() / 80.0);
        boolean major = floorNumber.getAsInt() % 10 == 0;
        double amp = (heavy ? 3.0 : 1.6) * size * (major ? 1.25 : 1.0);
        effects.shake(amp, heavy ? 0.28 : 0.16);
        double fx = boss.getCenterX() + boss.getFacingX() * (kind == Enemy.StrikeKind.SLAM ? 0 : boss.getStrikeReach());
        double fy = boss.getY() + boss.getHeight() + boss.getFacingY() * (kind == Enemy.StrikeKind.SLAM ? 0 : boss.getStrikeReach());
        effects.spawnShockwave(fx, fy, (heavy ? 46 : 26) * size);
        particles.burst(fx, fy - 2, (int) Math.round((heavy ? 14 : 7) * size), 40, 130, 0.45, 2, 0xFF9C8A7A, 80);
    }

    @Override
    public void onEnemyGuarded(Enemy enemy, int damage) {
        ai.onEnemyGuarded(enemy, damage);
        double gx = enemy.getCenterX() + enemy.getGuardDirX() * 10;
        double gy = enemy.getCenterY() + enemy.getGuardDirY() * 10;
        effects.spawnBlockFlash(gx, gy - 6);
        effects.spawn(damage > 0 ? "GUARDA " + damage : "GUARDA", enemy.getCenterX(), enemy.getY() - 20,
                EffectSystem.Kind.BLOCK);
        particles.burst(gx, gy - 6, 8, 50, 130, 0.3, 2, Palette.FX_SILVER, 160);
    }

    /** O Guardião mudou de fase: onda de choque, partículas violetas e som (o aviso em texto vem da IA). */
    void onKeeperPhase(Enemy keeper, int phase) {
        sound.play(SoundSystem.Sound.KEEPER_PHASE);
        effects.shake(4, 0.35);
        effects.spawnShockwave(keeper.getCenterX(), keeper.getCenterY(), 120);
        particles.burst(keeper.getCenterX(), keeper.getCenterY() - 10, 40, 80, 220, 0.8, 3, Palette.FX_ARCANE, 0);
    }

    /**
     * Mensagem da IA (1.4.2): fase/tática do chefe vai para a barra do chefe; o aprendizado da masmorra vira um aviso
     * curto junto do painel de Ressonância. Nenhuma das duas cobre mais o centro da arena.
     *
     * @param boss verdadeiro para fase ou tática de chefe (inclui o Guardião)
     */
    void showAINotice(String title, String subtitle, boolean keeper, boolean boss) {
        if (boss) {
            messages.showBossNote(bossNoteText(subtitle));
        } else {
            messages.showToast(AI_TOAST_SECONDS, title, subtitle, MessageSystem.Tone.AI);
        }
        if (!keeper) {
            sound.play(SoundSystem.Sound.AI_NOTICE);
        }
    }

    /** Duração do aviso da IA junto do painel de Ressonância (1.4.2). */
    static final double AI_TOAST_SECONDS = 2.6;

    /** "Malakar — o colapso: …" → "o colapso: …" (o nome do chefe já está na barra). */
    static String bossNoteText(String subtitle) {
        if (subtitle == null) {
            return "";
        }
        int dash = subtitle.indexOf(" — ");
        String note = dash >= 0 ? subtitle.substring(dash + 3) : subtitle;
        return note.isEmpty() ? note : Character.toUpperCase(note.charAt(0)) + note.substring(1);
    }

    // ---------- ResonanceListener ----------

    @Override
    public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
        statistics.get().recordGenerated(type);
        ai.onFrequency(type);
        sound.play(switch (type) { // 1.4.1: cada frequência tem o próprio som
            case RED -> SoundSystem.Sound.RESONANCE_RED;
            case BLUE -> SoundSystem.Sound.RESONANCE_BLUE;
            case GRAY -> SoundSystem.Sound.RESONANCE_GRAY;
        });
        messages.showToast(type.getAwakenMessage(), renewed ? "frequência renovada" : type.getDisplayName(),
                toneOf(type), type.getSymbolKey());
        Player p = player.get();
        particles.burst(p.getCenterX(), p.getCenterY() - 10, 22, 60, 170, 0.6, 2, colorOf(type), 0);
        tutorial.trigger(TutorialSystem.Tip.COMBINE, floorNumber.getAsInt());
    }

    @Override
    public void onFrequencyExpired(ResonanceType type) {
        messages.showToast("RESSONÂNCIA DISSIPADA", type.getDisplayName(), MessageSystem.Tone.NEUTRAL,
                type.getSymbolKey());
    }

    @Override
    public void onCombined(ResonanceCombination combination) {
        statistics.get().recordCombination();
        ai.onCombination(combination);
        messages.showToast(combination.getPreparedMessage(), "[" + combination.getTrigger().getKeyLabel() + "] para liberar",
                MessageSystem.Tone.COMBO, combination.getFirst().getSymbolKey(), combination.getSecond().getSymbolKey());
        Player p = player.get();
        particles.burst(p.getCenterX(), p.getCenterY() - 10, 16, 80, 200, 0.7, 3, colorOf(combination.getFirst()), 0);
        particles.burst(p.getCenterX(), p.getCenterY() - 10, 16, 80, 200, 0.7, 3, colorOf(combination.getSecond()), 0);
        tutorial.trigger(TutorialSystem.Tip.ABILITY, floorNumber.getAsInt());
    }

    @Override
    public void onAbilityExpired(ResonanceCombination combination) {
        messages.showToast("RESSONÂNCIA DISSIPADA", combination.getDisplayName(), MessageSystem.Tone.NEUTRAL,
                combination.getFirst().getSymbolKey(), combination.getSecond().getSymbolKey());
    }

    @Override
    public void onAbilityConsumed(ResonanceCombination combination) {
        statistics.get().recordAbilityUse(combination);
        player.get().playCastPose();
        ai.onSpecialUsed(combination);
        messages.showToast(combination.getDisplayName().toUpperCase(), "habilidade liberada", MessageSystem.Tone.COMBO,
                combination.getFirst().getSymbolKey(), combination.getSecond().getSymbolKey());
    }

    // ---------- Resultado das habilidades ----------

    /** Contabiliza e mostra o resultado de uma habilidade de dano (Ruptura ou Colapso). */
    void onAbilityResult(ResonanceAbilities.Result result) {
        CombatStatistics stats = statistics.get();
        stats.recordSpecialDamage(result.damage());
        for (ResonanceAbilities.Hit hit : result.hits()) {
            Enemy enemy = hit.enemy();
            ai.onEnemyDamaged(enemy, hit.damage());
            effects.spawn(String.valueOf(hit.damage()), enemy.getCenterX(), enemy.getY() - 20,
                    EffectSystem.Kind.ENEMY_DAMAGE);
            particles.burst(enemy.getCenterX(), enemy.getCenterY() - 6, 10, 60, 160, 0.4, 2, Palette.FX_IMPACT, 80);
        }
        for (Enemy enemy : result.killed()) {
            stats.recordEnemyDefeated(true);
            deathBurst(enemy);
        }
        if (result.healed() > 0) { // Ruptura Vital: energia carmesim volta ao jogador
            effects.spawn("+" + result.healed(), result.startX(), result.startY() - 34, EffectSystem.Kind.HEAL);
            particles.burst(result.startX(), result.startY() - 6, 12, 30, 90, 0.5, 2, Palette.FX_RED, -20);
        }
    }

    /** Golpe comum iniciado (estatística da arma mais usada). */
    void onWeaponSwing(Player player) {
        dungeonzero.items.Weapon weapon = player.getWeapon();
        // 1.4.4 (§8): golpe com preparação (martelo, machado, espadão, mangual, alabarda, foice, lança, besta, combos)
        // soa quando a arma desce de verdade (SoundCues, fim da preparação); antes o sopro tocava no aperto do botão,
        // 0,10–0,30 s antes do golpe aparecer
        if (!player.isAttackWindingUp()) {
            sound.play(SoundSystem.swingFor(weapon == null ? null : weapon.getWeaponCategory()));
        }
        statistics.get().recordWeaponSwing(weapon == null ? "Mãos nuas" : weapon.getName());
    }

    /** Forma da combinação com a arma (1.3): registrada e mostrada por um instante sobre o personagem. */
    void onResonanceForm(Player player, dungeonzero.combat.ResonanceForm form) {
        if (form == null) {
            return;
        }
        statistics.get().recordResonanceForm(form);
        sound.play(SoundSystem.Sound.RESONANCE_RELEASE); // 1.4.1
        effects.spawn(form.getDisplayName(), player.getCenterX(), player.getY() - 14, EffectSystem.Kind.PERFECT);
    }

    /** Habilidade da arma usada (1.3): estatística e um tremor leve nas pesadas. */
    void onWeaponAbility(Player player, dungeonzero.items.WeaponAbility ability) {
        statistics.get().recordWeaponAbility(ability);
        beat(dungeonzero.combat.CadenceSystem.Beat.ABILITY);
        if (ability.getWindup() >= 0.3) {
            effects.shake(3, 0.2);
        }
        particles.burst(player.getCenterX(), player.getCenterY(), 8, 30, 90, 0.35, 2, Palette.FX_SILVER, 0);
    }

    /** Habilidade disparada (registra a modificação, se houver). */
    /** 1.4.4: habilidade harmonizada abriu a guarda de {@code opened} inimigos (texto curto acima do herói). */
    void onHarmonizedOpening(Player player, int opened) {
        effects.spawn("GUARDA ABERTA", player.getCenterX(), player.getY() - 28, EffectSystem.Kind.PERFECT);
        effects.hitstop(0.04);
    }

    void onModifierUsed(dungeonzero.combat.ResonanceModifier modifier) {
        if (modifier != null) {
            statistics.get().recordModifierUse(modifier);
        }
    }

    /** Segunda onda do Colapso Ecoante (mesmo local da primeira; não gera frequências). */
    void onEchoWave(ResonanceAbilities.Result result) {
        effects.spawnShockwave(result.startX(), result.startY(), 70);
        particles.burst(result.startX(), result.startY(), 16, 60, 180, 0.5, 2, Palette.FX_SILVER, 40);
        onAbilityResult(result);
    }

    /** Aura contínua das frequências ativas e da habilidade preparada. */
    void updateAmbient(double deltaSeconds, Player p, ResonanceState state) {
        auraAccumulator += deltaSeconds * AURA_RATE;
        while (auraAccumulator >= 1) {
            auraAccumulator -= 1;
            for (ResonanceType type : state.getActiveTypes()) {
                switch (type) {
                    case RED -> particles.rise(p.getCenterX(), p.getCenterY() - 6, 12, 40, 0.7, 2, Palette.FX_EMBER);
                    case BLUE -> particles.rise(p.getCenterX(), p.getCenterY() - 10, 14, 25, 0.5, 2, Palette.FX_BLUE);
                    case GRAY -> particles.rise(p.getCenterX(), p.getCenterY() - 4, 12, 15, 0.45, 1, Palette.FX_SILVER);
                }
            }
            ResonanceCombination prepared = state.getPrepared();
            if (prepared != null) {
                ResonanceType pick = particles.nextRandom() < 0.5 ? prepared.getFirst() : prepared.getSecond();
                double angle = particles.nextRandom() * Math.PI * 2;
                particles.emit(p.getCenterX() + Math.cos(angle) * 18, p.getCenterY() - 8 + Math.sin(angle) * 14,
                        -Math.sin(angle) * 30, Math.cos(angle) * 20, 0, 0.5, 2, colorOf(pick));
            }
        }
    }

    private void deathBurst(Enemy enemy) {
        particles.burst(enemy.getCenterX(), enemy.getCenterY() - 4, 18, 30, 120, 0.6, 2, Palette.FX_SMOKE, -20);
    }

    static int colorOf(ResonanceType type) {
        return switch (type) {
            case RED -> Palette.FX_RED;
            case BLUE -> Palette.FX_BLUE;
            case GRAY -> Palette.FX_SILVER;
        };
    }

    static MessageSystem.Tone toneOf(ResonanceType type) {
        return switch (type) {
            case RED -> MessageSystem.Tone.RED;
            case BLUE -> MessageSystem.Tone.BLUE;
            case GRAY -> MessageSystem.Tone.GRAY;
        };
    }
}
