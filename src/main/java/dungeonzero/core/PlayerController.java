package dungeonzero.core;

import dungeonzero.combat.BlockSystem;
import dungeonzero.combat.CombatAction;
import dungeonzero.combat.CombatSystem;
import dungeonzero.combat.DodgeSystem;
import dungeonzero.combat.ResonanceAbilities;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.utils.Palette;

/**
 * Traduz a entrada do jogador em ações, na ordem: bloqueio → esquiva → ataque → movimento.
 * Decide quando uma ação dispara a habilidade preparada (o golpe vira Ruptura/Colapso; a esquiva cria o Véu).
 */
final class PlayerController {

    /** Intervalo entre imagens residuais durante a esquiva. */
    private static final double AFTERIMAGE_INTERVAL = 0.035;

    private final InputHandler input;
    private final CollisionSystem collision;
    private final CombatSystem combat;
    private final DodgeSystem dodge;
    private final BlockSystem block;
    private final ResonanceSystem resonance;
    private final ResonanceAbilities abilities;
    private final AreaEffectSystem areas;
    private final EffectSystem effects;
    private final ParticleSystem particles;
    private final CombatEventHandler events;
    private double afterimageTimer;
    /** Reações do cenário às combinações (1.3). */
    private final dungeonzero.combat.EnvironmentalResonance environment =
            new dungeonzero.combat.EnvironmentalResonance();

    dungeonzero.combat.EnvironmentalResonance getEnvironment() {
        return environment;
    }

    private void showReactions(java.util.List<dungeonzero.combat.EnvironmentalResonance.Reaction> reactions) {
        for (dungeonzero.combat.EnvironmentalResonance.Reaction r : reactions) {
            effects.spawn(r.text(), r.x(), r.y() - 18, dungeonzero.systems.EffectSystem.Kind.PERFECT);
            particles.burst(r.x(), r.y(), 16, 50, 160, 0.5, 2, Palette.FX_SILVER, 30);
        }
    }
    /** Véu Estilhaçado: a segunda área nasce no fim da esquiva, com a mesma modificação. */
    private boolean pendingShatteredVeil;
    private double pendingVeilExtra;

    PlayerController(InputHandler input, CollisionSystem collision, CombatSystem combat, DodgeSystem dodge,
                     BlockSystem block, ResonanceSystem resonance, ResonanceAbilities abilities,
                     AreaEffectSystem areas, EffectSystem effects, ParticleSystem particles,
                     CombatEventHandler events) {
        this.input = input;
        this.collision = collision;
        this.combat = combat;
        this.dodge = dodge;
        this.block = block;
        this.resonance = resonance;
        this.abilities = abilities;
        this.areas = areas;
        this.effects = effects;
        this.particles = particles;
        this.events = events;
    }

    void update(double dt, Player player, Room room) {
        update(dt, player, room, true);
    }

    /**
     * @param combatAllowed falso em salas seguras: só há movimento (sem golpes, esquiva, bloqueio nem habilidades)
     */
    void update(double dt, Player player, Room room, boolean combatAllowed) {
        block.update(player, combatAllowed && input.isHeld(GameAction.BLOCK));
        if (combatAllowed && input.wasPressed(GameAction.DODGE)) {
            tryDodge(player, room);
        }
        // 1.4 — besta: segurar o golpe trava a mira (anda de costas atirando para a frente) e dispara quando pronta
        boolean rangedHold = combatAllowed && player.getWeaponCategory().isRanged() && input.isHeld(GameAction.ATTACK);
        player.setAimLock(rangedHold);
        if (combatAllowed && input.wasPressed(GameAction.ATTACK)) {
            player.aimFromInput(input.getMoveX(), input.getMoveY());
            tryAttack(player, room);
        } else if (rangedHold && player.canAttack() && player.getBolts() > 0) {
            tryAttack(player, room);
        }
        if (combatAllowed && input.wasPressed(GameAction.WEAPON_SKILL)) {
            player.aimFromInput(input.getMoveX(), input.getMoveY());
            dungeonzero.items.WeaponAbility used = combat.getWeaponAbilities().tryActivate(player);
            if (used != null) {
                events.onWeaponAbility(player, used);
            }
        }
        if (player.isUsingAbility()) {
            player.setMoveInput(0, 0); // comprometido com a habilidade (o avanço, se houver, é do próprio golpe)
        } else if (player.isDodging()) {
            player.setMoveInput(0, 0);
            dodge.move(player, dt, room);
            emitAfterimages(dt, player);
            if (!player.isDodging() && pendingShatteredVeil) {
                castSecondVeil(player);
            }
        } else {
            if (pendingShatteredVeil) {
                castSecondVeil(player);
            }
            player.setMoveInput(input.getMoveX(), input.getMoveY());
            collision.move(player, player.getVelocityX() * dt, player.getVelocityY() * dt, room);
        }
        player.update(dt);
    }

    private void tryDodge(Player player, Room room) {
        boolean special = player.canDodge() && resonance.peek(CombatAction.DODGE) != null;
        double originX = player.getCenterX();
        double originY = player.getCenterY();
        if (!dodge.tryStart(player, input.getMoveX(), input.getMoveY(), special)) {
            return;
        }
        afterimageTimer = 0;
        particles.burst(originX, originY + 4, 6, 20, 60, 0.3, 2, Palette.FX_DUST, 0);
        if (special) {
            ResonanceSystem.PreparedAbility used = resonance.consumePrepared(CombatAction.DODGE);
            if (used != null && used.combination() == ResonanceCombination.GLACIAL_VEIL) {
                double extra = player.getInventory().getResonanceBonus().veilSeconds();
                AreaEffectSystem.AreaEffect veil = abilities.castGlacialVeil(originX, originY, areas, extra,
                        used.modifier(), ResonanceAbilities.veilForm(player));
                events.onResonanceForm(player, abilities.getLastForm());
                particles.burst(originX, originY, 30, 30, 120, 0.9, 2, Palette.FX_MIST, -10);
                effects.spawnShockwave(originX, originY, veil.getRadius());
                showReactions(environment.onVeil(room, originX, originY, veil.getRadius()));
                events.onModifierUsed(used.modifier());
                if (used.modifier() == ResonanceModifier.VEIL_SHATTERED) {
                    pendingShatteredVeil = true;
                    pendingVeilExtra = extra;
                }
            }
        }
    }

    private void castSecondVeil(Player player) {
        pendingShatteredVeil = false;
        AreaEffectSystem.AreaEffect veil = abilities.castGlacialVeil(player.getCenterX(), player.getCenterY(), areas,
                pendingVeilExtra, ResonanceModifier.VEIL_SHATTERED, ResonanceAbilities.veilForm(player));
        particles.burst(veil.getX(), veil.getY(), 20, 30, 120, 0.8, 2, Palette.FX_MIST, -10);
        effects.spawnShockwave(veil.getX(), veil.getY(), veil.getRadius());
    }

    /** Descarta a segunda área pendente (troca de sala ou nova partida). */
    void reset() {
        pendingShatteredVeil = false;
    }

    private void tryAttack(Player player, Room room) {
        ResonanceCombination prepared = resonance.peek(CombatAction.ATTACK);
        if (prepared == null || !player.canAttack()) {
            if (combat.tryPlayerAttack(player)) {
                events.onWeaponSwing(player);
            }
            return;
        }
        player.beginAttack(true);
        ResonanceSystem.PreparedAbility used = resonance.consumePrepared(CombatAction.ATTACK);
        ResonanceModifier modifier = used.modifier();
        events.onModifierUsed(modifier);
        ResonanceAbilities.Result result;
        if (prepared == ResonanceCombination.CRIMSON_RUPTURE) {
            result = abilities.castCrimsonRupture(player, room, modifier);
            dungeonzero.combat.ResonanceForm form = abilities.getLastForm();
            if (form == dungeonzero.combat.ResonanceForm.ADVANCE_IMPACT) {
                effects.spawnShockwave(result.startX(), result.startY(), resonance.getConfig().collapseRadius()
                        * form.getRadius());
                effects.shake(4, 0.2);
            } else {
                effects.spawnRuptureBeam(result.startX(), result.startY(), result.endX(), result.endY(),
                        resonance.getConfig().ruptureWidth() * form.getWidth());
            }
            particles.burst(result.endX(), result.endY(), 14, 60, 180, 0.45, 2, Palette.FX_RED, 0);
            particles.burst(result.endX(), result.endY(), 14, 60, 180, 0.45, 2, Palette.FX_BLUE, 0);
            events.onResonanceForm(player, form);
            int power = ResonanceAbilities.abilityPower(player, resonance.getConfig().ruptureDamageMultiplier());
            if (form == dungeonzero.combat.ResonanceForm.ADVANCE_IMPACT) {
                showReactions(environment.onCollapse(room, result.startX(), result.startY(),
                        resonance.getConfig().collapseRadius() * form.getRadius(), power, events));
            } else {
                showReactions(environment.onRupture(player, room, result.startX(), result.startY(), result.endX(),
                        result.endY(), power, events));
            }
        } else {
            result = abilities.castTitanicCollapse(player, room, modifier);
            double radius = abilities.collapseRadius(modifier) * abilities.getLastForm().getRadius();
            events.onResonanceForm(player, abilities.getLastForm());
            effects.spawnShockwave(result.startX(), result.startY(), radius);
            effects.spawnCracks(result.startX(), result.startY() + 4, radius * 0.75);
            showReactions(environment.onCollapse(room, result.startX(), result.startY(), radius,
                    ResonanceAbilities.abilityPower(player, resonance.getConfig().collapseDamageMultiplier()), events));
            effects.shake(5, 0.3);
            particles.burst(result.startX(), result.startY(), 26, 80, 220, 0.6, 3, Palette.FX_RED, 60);
            particles.burst(result.startX(), result.startY(), 20, 60, 200, 0.6, 2, Palette.FX_SILVER, 60);
        }
        if (used.harmonized()) {
            harmonize(result, player);
        }
        events.onAbilityResult(result);
    }

    /**
     * 1.4.4 (§7): habilidade harmonizada (preparada com uma frequência estável) abre a guarda de cada inimigo
     * atingido — postura exposta por {@link dungeonzero.combat.ResonanceConfig#harmonyExposure()} segundos: os golpes seguintes
     * pressionam a postura em dobro (a mesma janela de quebra dos chefes). Nenhum dano a mais.
     */
    private void harmonize(ResonanceAbilities.Result result, Player player) {
        double seconds = resonance.getConfig().harmonyExposure();
        if (seconds <= 0) {
            return;
        }
        int opened = 0;
        for (ResonanceAbilities.Hit hit : result.hits()) {
            if (hit.enemy().isAlive() && hit.enemy().hasPosture()) {
                hit.enemy().exposePosture(seconds);
                opened++;
                particles.burst(hit.enemy().getCenterX(), hit.enemy().getCenterY() - 10, 10, 40, 120, 0.5, 2,
                        Palette.FX_GOLD, 0);
            }
        }
        if (opened > 0) {
            harmonizedOpenings++;
            events.onHarmonizedOpening(player, opened);
        }
    }

    private int harmonizedOpenings;

    /** Aberturas de guarda por habilidades harmonizadas nesta partida (medição e testes). */
    public int getHarmonizedOpenings() {
        return harmonizedOpenings;
    }

    private void emitAfterimages(double dt, Player player) {
        afterimageTimer -= dt;
        if (afterimageTimer > 0) {
            return;
        }
        afterimageTimer = AFTERIMAGE_INTERVAL;
        String key = "hero_ghost_" + player.getFacing().getSpriteKey();
        effects.spawnAfterimage(key, player.getX(), player.getY());
        particles.emit(player.getCenterX(), player.getCenterY() - 6,
                -player.getDodgeDirX() * 40, -player.getDodgeDirY() * 40, 0, 0.3, 2, Palette.FX_BLUE);
    }
}
