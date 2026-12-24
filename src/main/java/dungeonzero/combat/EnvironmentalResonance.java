package dungeonzero.combat;

import dungeonzero.dungeon.CryptSeal;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;

import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Ressonância ambiental (1.3): o cenário de cada bioma reage às três combinações. Tudo é bônus — nenhuma sala
 * depende de uma combinação específica para ser vencida.
 * <ul>
 *   <li><b>Criptas</b> — selos antigos: a Ruptura solta lanças de osso, o Colapso ecoa uma segunda onda a partir do
 *       selo, o Véu prende os inimigos por perto. Cada selo funciona uma vez.</li>
 *   <li><b>Cavernas</b> — trechos de corrupção: a Ruptura refrata (o trecho explode e some), o Colapso estilhaça os
 *       trechos no raio (dano e atordoamento em quem está neles), o Véu congela o trecho (não corrompe por 6 s).</li>
 *   <li><b>Fundição</b> — a Ruptura carrega os relés que atravessa, o Colapso dispara as prensas próximas (com aviso
 *       completo) e dissipa ecos de combate, o Véu apaga o calor.</li>
 * </ul>
 */
public final class EnvironmentalResonance {

    public static final double SEAL_SPIKE_RADIUS = 70;
    public static final double SEAL_SPIKE_POWER = 0.6;
    public static final double SEAL_ECHO_RADIUS = 1.5;
    public static final double SEAL_ECHO_POWER = 0.6;
    public static final double SEAL_PRISON_RADIUS = 90;
    public static final double SEAL_PRISON_STUN = 1.2;
    public static final double PATCH_BURST_POWER = 0.45;
    public static final double PATCH_SHATTER_POWER = 0.5;
    public static final double PATCH_SHATTER_STUN = 0.4;
    public static final double PATCH_FREEZE_SECONDS = 6.0;
    public static final double RELAY_CHARGE_SECONDS = 3.0;

    private int reactions;
    /** Dano das reações (×; Sintonia do Cenário). */
    private double damageScale = 1.0;

    public void setDamageScale(double scale) {
        damageScale = Math.max(0.1, scale);
    }

    /** O que aconteceu no cenário (para mensagens e estatísticas). */
    public record Reaction(String text, double x, double y) {
    }

    /** Ruptura: o feixe entre os dois pontos. */
    public List<Reaction> onRupture(Player player, Room room, double x1, double y1, double x2, double y2, int power,
                                    CombatListener listener) {
        List<Reaction> out = new ArrayList<>();
        Line2D.Double beam = new Line2D.Double(x1, y1, x2, y2);
        for (CryptSeal seal : room.getSeals()) {
            if (!seal.isUsed() && beam.ptSegDist(seal.centerX(), seal.centerY()) <= 20) {
                seal.use();
                burst(room, seal.centerX(), seal.centerY(), SEAL_SPIKE_RADIUS, (int) Math.round(power
                        * SEAL_SPIKE_POWER), 0, listener);
                out.add(new Reaction("LANÇAS DE OSSO", seal.centerX(), seal.centerY()));
            }
        }
        Iterator<Hazard> it = room.getHazards().iterator();
        List<double[]> bursts = new ArrayList<>();
        while (it.hasNext()) {
            Hazard h = it.next();
            if (h.getKind() == Hazard.Kind.CRYSTAL_PATCH && beam.ptSegDist(h.getX(), h.getY()) <= h.getRadius()) {
                bursts.add(new double[]{h.getX(), h.getY(), h.getRadius()});
                it.remove();
            }
        }
        for (double[] b : bursts) {
            burst(room, b[0], b[1], b[2] + 20, (int) Math.round(power * PATCH_BURST_POWER), 0, listener);
            out.add(new Reaction("REFRAÇÃO", b[0], b[1]));
        }
        ResonanceCircuit circuit = room.getCircuit();
        if (circuit != null) {
            for (ResonanceRelay relay : circuit.getRelays()) {
                if (beam.ptSegDist(relay.getCenterX(), relay.getCenterY()) <= 24 && !relay.isReady()) {
                    relay.reduceCooldown(RELAY_CHARGE_SECONDS);
                    out.add(new Reaction("RELÉ CARREGADO", relay.getCenterX(), relay.getCenterY()));
                }
            }
        }
        reactions += out.size();
        return out;
    }

    /** Colapso: onda em volta do ponto. */
    public List<Reaction> onCollapse(Room room, double cx, double cy, double radius, int power,
                                     CombatListener listener) {
        List<Reaction> out = new ArrayList<>();
        for (CryptSeal seal : room.getSeals()) {
            if (!seal.isUsed() && Math.hypot(seal.centerX() - cx, seal.centerY() - cy) <= radius) {
                seal.use();
                burst(room, seal.centerX(), seal.centerY(), radius * SEAL_ECHO_RADIUS, (int) Math.round(power
                        * SEAL_ECHO_POWER), 0, listener);
                out.add(new Reaction("ECO DO SELO", seal.centerX(), seal.centerY()));
            }
        }
        List<double[]> shattered = new ArrayList<>();
        Iterator<Hazard> it = room.getHazards().iterator();
        while (it.hasNext()) {
            Hazard h = it.next();
            double d = Math.hypot(h.getX() - cx, h.getY() - cy);
            if (h.getKind() == Hazard.Kind.CRYSTAL_PATCH && d <= radius + h.getRadius()) {
                shattered.add(new double[]{h.getX(), h.getY(), h.getRadius()});
                it.remove();
            } else if (h.getKind() == Hazard.Kind.ECHO && d <= radius + h.getRadius()) {
                h.extinguish(); // eco de combate dissipado
                out.add(new Reaction("ECO DISSIPADO", h.getX(), h.getY()));
            }
        }
        for (double[] s : shattered) {
            burst(room, s[0], s[1], s[2] + 30, (int) Math.round(power * PATCH_SHATTER_POWER), PATCH_SHATTER_STUN,
                    listener);
            out.add(new Reaction("ESTILHAÇO", s[0], s[1]));
        }
        ResonanceCircuit circuit = room.getCircuit();
        if (circuit != null && circuit.cadence() > 0) {
            for (ResonanceCircuit.Press p : circuit.getPresses()) {
                if (Math.hypot(p.centerX() - cx, p.centerY() - cy) <= radius + 32 && !p.isWarned()) {
                    // a prensa adianta o ciclo: o aviso começa agora, completo
                    p.setTimer(Math.max(p.getTimer(), p.getPeriod() - FoundrySystem.PRESS_WARNING - 1e-6));
                    out.add(new Reaction("PRENSA DISPARADA", p.centerX(), p.centerY()));
                }
            }
        }
        reactions += out.size();
        return out;
    }

    /** Véu: área de lentidão no ponto. */
    public List<Reaction> onVeil(Room room, double x, double y, double radius) {
        List<Reaction> out = new ArrayList<>();
        for (CryptSeal seal : room.getSeals()) {
            if (!seal.isUsed() && Math.hypot(seal.centerX() - x, seal.centerY() - y) <= radius + 16) {
                seal.use();
                for (Enemy e : room.getEnemies()) {
                    if (e.isAlive() && !e.isBoss() && !e.isStructure() && Math.hypot(e.getCenterX() - seal.centerX(),
                            e.getCenterY() - seal.centerY()) <= SEAL_PRISON_RADIUS) {
                        e.stun(SEAL_PRISON_STUN);
                    }
                }
                out.add(new Reaction("PRISÃO DE OSSOS", seal.centerX(), seal.centerY()));
            }
        }
        for (Hazard h : room.getHazards()) {
            double d = Math.hypot(h.getX() - x, h.getY() - y);
            if (h.getKind() == Hazard.Kind.CRYSTAL_PATCH && d <= radius + h.getRadius() && !h.isFrozen()) {
                h.freeze(PATCH_FREEZE_SECONDS);
                out.add(new Reaction("CORRUPÇÃO CONGELADA", h.getX(), h.getY()));
            } else if (h.getKind() == Hazard.Kind.HEAT && d <= radius + h.getRadius() && h.isActive()) {
                h.extinguish();
                out.add(new Reaction("CALOR APAGADO", h.getX(), h.getY()));
            }
        }
        reactions += out.size();
        return out;
    }

    private void burst(Room room, double x, double y, double radius, int basePower, double stun,
                       CombatListener listener) {
        int power = (int) Math.round(basePower * damageScale);
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive() || e.isStructure() || Math.hypot(e.getCenterX() - x, e.getCenterY() - y) > radius) {
                continue;
            }
            int dealt = e.takeDamage(Math.max(1, (int) Math.round(DamageCalculator.damage(power, e.getTotalDefense())
                    * e.abilityDamageFactor())));
            if (dealt > 0 && listener != null) {
                listener.onEnemyDamaged(e, dealt);
                if (!e.isAlive()) {
                    listener.onEnemyKilled(e);
                }
            }
            if (stun > 0 && e.isAlive() && !e.isBoss()) {
                e.stun(stun);
            }
        }
    }

    /** Reações do cenário nesta partida (estatísticas e bot). */
    public int getReactions() {
        return reactions;
    }
}
