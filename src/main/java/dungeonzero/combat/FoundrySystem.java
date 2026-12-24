package dungeonzero.combat;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * Circuito de Ressonância da Fundição (mecânica central dos andares 21–30), atualizado no laço do jogo.
 * <ul>
 *   <li><b>Relés</b>: perto de um relé, [E] entrega a frequência que ele aceita — só a que o jogador gerou em
 *       combate de verdade (golpe válido, esquiva perfeita, bloqueio), então atacar o vazio não alimenta nada.
 *       Ofensiva (triângulo): onda de impacto e proteções metálicas cedem. Esquiva (círculo): máquinas em cadência
 *       lenta e o calor é redirecionado (áreas de calor e correntes somem). Defensiva (quadrado): prensas e
 *       respiradouros param e os inimigos perto do relé ficam com a guarda aberta.</li>
 *   <li><b>Sobrecarga</b>: com uma habilidade de Ressonância preparada, [E] num relé a consome e dobra o efeito, mas
 *       agenda uma consequência anunciada (onda de calor, máquinas aceleradas ou circuito instável).</li>
 *   <li><b>Alternativas sem ressonância</b>: as prensas e respiradouros têm aviso e se evitam por posição e tempo;
 *       ficar 1,5 s numa placa de pressão estabiliza o circuito por metade do tempo do relé defensivo; as prensas
 *       também esmagam inimigos atraídos para baixo delas.</li>
 * </ul>
 */
public final class FoundrySystem {

    public static final double RELAY_REACH = 46;
    public static final double OFFENSIVE_SECONDS = 6;
    public static final double CADENCE_SECONDS = 8;
    public static final double STABILIZE_SECONDS = 6;
    public static final double WAVE_RADIUS = 150;
    public static final double EXPOSE_RADIUS = 160;
    /** Enfraquecimento: dano extra recebido por inimigos metálicos / demais durante o efeito ofensivo. */
    public static final double METAL_WEAKNESS = 1.30;
    public static final double OTHER_WEAKNESS = 1.15;
    public static final double PRESS_WARNING = 0.9;
    public static final double PRESS_RADIUS = 30;
    public static final double VENT_INTERVAL = 5.5;
    public static final double VENT_WARNING = 1.0;
    public static final double VENT_SECONDS = 2.6;
    public static final double PLATE_HOLD = 1.5;
    public static final double PLATE_COOLDOWN = 12;
    /** Atraso entre o benefício da sobrecarga e a consequência (anunciada). */
    public static final double OVERLOAD_DELAY = 5;

    /** Resultado de um quadro: mensagens para o jogador e o que aconteceu (efeitos visuais e sons). */
    public record Events(List<String> messages, List<double[]> waves, int pressHits, boolean relayUsed,
                         boolean overload) {
    }

    private final int floor;

    /** @param floor andar (escala o dano das máquinas como o restante do andar) */
    public FoundrySystem(int floor) {
        this.floor = floor;
    }

    /** Dano das prensas e do calor no andar. */
    public int pressDamage() {
        return 14 + (floor - 21) * 2;
    }

    public int heatDamage() {
        return 5 + (floor - 21) / 2;
    }

    public int waveDamage() {
        return 18 + (floor - 21) * 3;
    }

    /**
     * Atualiza o circuito da sala.
     *
     * @param interact o jogador apertou [E] neste quadro (já descontado se outra interação o usou)
     */
    /** Fator da recarga do relé usado agora (Poção de Condução). */
    private double relayScale = 1.0;

    public Events update(double dt, Room room, Player player, ResonanceState state, boolean interact) {
        List<String> messages = new ArrayList<>();
        List<double[]> waves = new ArrayList<>();
        ResonanceCircuit c = room.getCircuit();
        if (c == null) {
            return new Events(messages, waves, 0, false, false);
        }
        tickTimers(c, dt);
        for (ResonanceRelay relay : c.getRelays()) {
            relay.update(dt);
        }
        int hits = updatePresses(c, room, dt);
        updateVents(c, room, dt);
        updatePlates(c, room, player, dt, messages);
        updateOverload(c, room, dt, messages);
        boolean used = false;
        boolean overload = false;
        if (interact && player.isAlive()) {
            ResonanceRelay relay = nearestRelay(c, player);
            if (relay != null) {
                relayScale = player.getBuffs().has(dungeonzero.items.BuffType.CONDUCTION)
                        ? dungeonzero.items.BuffType.CONDUCTION_RELAY : 1.0; // Poção de Condução
                int result = activate(c, room, relay, state, messages, waves,
                        player.wears(dungeonzero.items.ItemCatalog.RELAY_AMULET),
                        player.wears(dungeonzero.items.ItemCatalog.SLAG_ARMOR));
                relayScale = 1.0;
                used = result > 0;
                overload = result == 2;
            }
        }
        return new Events(messages, waves, hits, used, overload);
    }

    /** Relé ao alcance do jogador, ou null. */
    public static ResonanceRelay nearestRelay(ResonanceCircuit c, Player player) {
        ResonanceRelay best = null;
        double bestD = RELAY_REACH;
        for (ResonanceRelay r : c.getRelays()) {
            double d = Math.hypot(r.getCenterX() - player.getCenterX(), r.getCenterY() - player.getCenterY());
            if (d < bestD) {
                bestD = d;
                best = r;
            }
        }
        return best;
    }

    static ResonanceType typeOf(ResonanceRelay.Frequency f) {
        return switch (f) {
            case OFFENSIVE -> ResonanceType.RED;
            case DODGE -> ResonanceType.BLUE;
            case DEFENSIVE -> ResonanceType.GRAY;
        };
    }

    /** @return 0 nada, 1 ativou, 2 ativou em sobrecarga */
    int activate(ResonanceCircuit c, Room room, ResonanceRelay relay, ResonanceState state, List<String> messages,
                 List<double[]> waves) {
        return activate(c, room, relay, state, messages, waves, false, false);
    }

    /**
     * @param tuner     Amuleto do Relé: aceita qualquer frequência ativa e recarrega 30% mais rápido
     * @param stable    Armadura de Escória: a consequência instável da sobrecarga dura metade
     */
    int activate(ResonanceCircuit c, Room room, ResonanceRelay relay, ResonanceState state, List<String> messages,
                 List<double[]> waves, boolean tuner, boolean stable) {
        ResonanceType type = typeOf(relay.getFrequency());
        if (tuner && !state.isActive(type) && !state.getActiveTypes().isEmpty()) {
            type = state.getActiveTypes().iterator().next(); // o amuleto afina o relé na frequência que houver
        }
        if (c.isLocked()) {
            messages.add("Circuito instável: os relés não respondem por alguns segundos.");
            return 0;
        }
        if (relay.isJammed()) {
            messages.add("Relé abafado pelo Sino Rachado.");
            return 0;
        }
        if (!relay.isReady()) {
            messages.add(String.format(java.util.Locale.ROOT, "Relé recarregando (%.0f s).", relay.getCooldown()));
            return 0;
        }
        boolean overload = state.getPrepared() != null;
        if (!overload && !state.isActive(type)) {
            messages.add("Este relé (" + relay.getFrequency().getSymbol() + ") pede a frequência "
                    + relay.getFrequency().getDisplayName() + ".");
            return 0;
        }
        if (overload) {
            state.clearPrepared(); // a habilidade preparada alimenta a sobrecarga
        } else {
            state.remove(type);
        }
        double power = overload ? 2 : 1;
        relay.trigger(ResonanceRelay.COOLDOWN * (tuner ? 0.7 : 1.0) * relayScale);
        c.countActivation();
        switch (relay.getFrequency()) {
            case OFFENSIVE -> {
                c.setOffensiveTimer(OFFENSIVE_SECONDS * power);
                waves.add(new double[]{relay.getCenterX(), relay.getCenterY(), WAVE_RADIUS * (overload ? 1.3 : 1)});
                for (Enemy e : room.getEnemies()) {
                    if (e.isAlive() && Math.hypot(e.getCenterX() - relay.getCenterX(),
                            e.getCenterY() - relay.getCenterY()) <= WAVE_RADIUS * (overload ? 1.3 : 1)) {
                        e.takeDamage((int) Math.round(waveDamage() * power * e.abilityDamageFactor()));
                    }
                }
                messages.add(overload ? "SOBRECARGA ofensiva: onda dupla — onda de calor em 5 s!"
                        : "Relé ofensivo: onda de impacto; as proteções metálicas cedem.");
                if (overload) {
                    c.scheduleOverload(ResonanceCircuit.Overload.HEAT_BURST, OVERLOAD_DELAY);
                }
            }
            case DODGE -> {
                c.setCadenceTimer(CADENCE_SECONDS * power);
                for (Hazard h : room.getHazards()) {
                    if (h.getKind() == Hazard.Kind.HEAT || h.getKind() == Hazard.Kind.SNARE) {
                        h.extinguish(); // calor redirecionado, correntes soltas: rota segura
                    }
                }
                messages.add(overload ? "SOBRECARGA de esquiva: máquinas quase paradas — depois aceleram!"
                        : "Relé de esquiva: máquinas em cadência lenta; o calor foi desviado.");
                if (overload) {
                    c.scheduleOverload(ResonanceCircuit.Overload.FAST_MACHINES, CADENCE_SECONDS * power);
                }
            }
            case DEFENSIVE -> {
                c.setStabilizedTimer(STABILIZE_SECONDS * power);
                for (Hazard h : room.getHazards()) {
                    if (h.getKind() == Hazard.Kind.HEAT || h.getKind() == Hazard.Kind.PRESS) {
                        h.extinguish();
                    }
                }
                double radius = overload ? 10_000 : EXPOSE_RADIUS;
                for (Enemy e : room.getEnemies()) {
                    if (e.isAlive() && !e.isStructure() && Math.hypot(e.getCenterX() - relay.getCenterX(),
                            e.getCenterY() - relay.getCenterY()) <= radius) {
                        e.exposePosture(overload ? 2.0 : 1.5);
                    }
                }
                messages.add(overload ? "SOBRECARGA defensiva: tudo parado e guardas abertas — circuito instável depois!"
                        : "Relé defensivo: prensas paradas; guarda dos inimigos próximos aberta.");
                if (overload) {
                    c.scheduleOverload(ResonanceCircuit.Overload.INSTABILITY, STABILIZE_SECONDS * power);
                    c.setStableOverload(stable);
                }
            }
        }
        return overload ? 2 : 1;
    }

    private static void tickTimers(ResonanceCircuit c, double dt) {
        c.setOffensiveTimer(c.getOffensiveTimer() - dt);
        c.setCadenceTimer(c.getCadenceTimer() - dt);
        c.setStabilizedTimer(c.getStabilizedTimer() - dt);
        c.setFastTimer(c.getFastTimer() - dt);
        c.setLockTimer(c.getLockTimer() - dt);
        c.setPlateCooldown(c.getPlateCooldown() - dt);
    }

    /** Prensas: aviso de {@link #PRESS_WARNING} s antes do impacto; esmagam também os inimigos embaixo. */
    private int updatePresses(ResonanceCircuit c, Room room, double dt) {
        double cadence = c.cadence();
        int hits = 0;
        for (ResonanceCircuit.Press p : c.getPresses()) {
            if (cadence <= 0) {
                continue;
            }
            double t = p.getTimer() + dt * cadence;
            double warnAt = p.getPeriod() - PRESS_WARNING;
            if (!p.isWarned() && t >= warnAt) {
                p.setWarned(true);
                room.getHazards().add(Hazard.press(p.centerX(), p.centerY(), PRESS_RADIUS, PRESS_WARNING / cadence,
                        pressDamage()));
            }
            if (t >= p.getPeriod()) {
                t -= p.getPeriod();
                p.setWarned(false);
                for (Enemy e : room.getEnemies()) {
                    if (e.isAlive() && !e.isBoss() && Math.hypot(e.getCenterX() - p.centerX(),
                            (e.getY() + e.getHeight() - p.centerY()) * 1.35) <= PRESS_RADIUS) {
                        e.takeDamage(pressDamage() * 2);
                        hits++;
                    }
                }
            }
            p.setTimer(t);
        }
        return hits;
    }

    private void updateVents(ResonanceCircuit c, Room room, double dt) {
        if (c.getVents().isEmpty() || c.cadence() <= 0) {
            return;
        }
        c.setVentTimer(c.getVentTimer() + dt * c.cadence());
        if (c.getVentTimer() >= VENT_INTERVAL) {
            c.setVentTimer(0);
            for (Point v : c.getVents()) {
                room.getHazards().add(Hazard.heat(v.x * 32 + 16, v.y * 32 + 16, 34, VENT_WARNING, VENT_SECONDS,
                        heatDamage()));
            }
        }
    }

    /** Placa de pressão: alternativa por posição (sem frequência), metade do efeito defensivo. */
    private void updatePlates(ResonanceCircuit c, Room room, Player player, double dt, List<String> messages) {
        if (c.getPlates().isEmpty() || c.getPlateCooldown() > 0) {
            c.setPlateHold(0);
            return;
        }
        int col = (int) Math.floor(player.getCenterX() / 32);
        int row = (int) Math.floor((player.getY() + player.getHeight() - 2) / 32);
        boolean on = false;
        for (Point p : c.getPlates()) {
            on |= p.x == col && p.y == row;
        }
        c.setPlateHold(on ? c.getPlateHold() + dt : 0);
        if (c.getPlateHold() >= PLATE_HOLD) {
            c.setPlateHold(0);
            c.setPlateCooldown(PLATE_COOLDOWN);
            c.setStabilizedTimer(Math.max(c.getStabilizedTimer(), STABILIZE_SECONDS / 2));
            for (Hazard h : room.getHazards()) {
                if (h.getKind() == Hazard.Kind.PRESS) {
                    h.extinguish();
                }
            }
            messages.add("Placa de pressão: prensas paradas por alguns segundos.");
        }
    }

    /** Consequência da sobrecarga, sempre anunciada antes. */
    private void updateOverload(ResonanceCircuit c, Room room, double dt, List<String> messages) {
        if (c.getPendingOverload() == ResonanceCircuit.Overload.NONE) {
            return;
        }
        c.setOverloadDelay(c.getOverloadDelay() - dt);
        if (c.getOverloadDelay() > 0) {
            return;
        }
        switch (c.getPendingOverload()) {
            case HEAT_BURST -> {
                for (ResonanceRelay r : c.getRelays()) {
                    if (r.getFrequency() == ResonanceRelay.Frequency.OFFENSIVE) {
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3;
                            room.getHazards().add(Hazard.heat(r.getCenterX() + Math.cos(a) * 70,
                                    r.getCenterY() + Math.sin(a) * 50, 30, 1.2, VENT_SECONDS, heatDamage()));
                        }
                    }
                }
                messages.add("A sobrecarga libera uma onda de calor em volta do relé!");
            }
            case FAST_MACHINES -> {
                c.setFastTimer(5);
                messages.add("A sobrecarga acelera as máquinas por 5 s!");
            }
            case INSTABILITY -> {
                c.setLockTimer(c.isStableOverload() ? 6 : 12); // Armadura de Escória: metade
                messages.add("Circuito instável: relés sem resposta por " + (int) c.getLockTimer() + " s.");
            }
            default -> {
            }
        }
        c.clearOverload();
    }

    /**
     * Dano extra recebido por um inimigo com o efeito ofensivo do circuito (metálicos cedem mais). 1 sem efeito.
     */
    public static double weaknessFor(Room room, Enemy enemy) {
        ResonanceCircuit c = room == null ? null : room.getCircuit();
        if (c == null || c.getOffensiveTimer() <= 0) {
            return 1;
        }
        return enemy.isMetallic() ? METAL_WEAKNESS : OTHER_WEAKNESS;
    }
}
