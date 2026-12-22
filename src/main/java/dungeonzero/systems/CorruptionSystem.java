package dungeonzero.systems;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerCorruption;
import dungeonzero.items.Attribute;
import dungeonzero.utils.Balance;

import java.util.Iterator;

/**
 * Perigos do chão e corrupção do jogador. A cada quadro: avança os perigos da sala (remove os expirados), soma
 * a corrupção das áreas em que o jogador está (reduzida pela resistência a efeitos) e aplica os pulsos de dano
 * das áreas do vazio ativas. Esquiva (invulnerabilidade) evita o dano do pulso, não a corrupção: a resposta é
 * sair da área.
 */
public final class CorruptionSystem {

    /** O que aconteceu no quadro (para efeitos visuais, sons e mensagens). */
    public record Result(boolean corruptedNow, int voidDamage, boolean insideHazard) {
        public static final Result NONE = new Result(false, 0, false);
    }

    private final double gainPatch;
    private final double gainPool;
    private final double gainVoid;
    private final double voidPulse;
    private double pulseTimer;

    public CorruptionSystem() {
        Balance b = Balance.get();
        gainPatch = b.number("corruption.gain.patch");
        gainPool = b.number("corruption.gain.pool");
        gainVoid = b.number("corruption.gain.void");
        voidPulse = b.number("corruption.voidPulse");
    }

    public void reset() {
        pulseTimer = 0;
    }

    public Result update(double dt, Room room, Player player) {
        Iterator<Hazard> it = room.getHazards().iterator();
        while (it.hasNext()) {
            Hazard h = it.next();
            h.update(dt);
            if (h.isExpired()) {
                it.remove();
            }
        }
        PlayerCorruption corruption = player.getCorruption();
        if (!player.isAlive()) {
            corruption.update(dt);
            return Result.NONE;
        }
        double resist = player.getAttributes().value(Attribute.STATUS_RESIST);
        double gain = 0;
        int voidDamage = 0;
        boolean inVoid = false;
        boolean inside = false;
        double px = player.getCenterX();
        double py = player.getY() + player.getHeight() - 2; // os pés
        int single = 0;
        boolean snared = false;
        for (Hazard h : room.getHazards()) {
            if (!h.isActive() || !h.contains(px, py)) {
                continue;
            }
            if (h.isSingleHit()) {
                if (h.canHitOnce() && !player.isInvulnerable()) {
                    h.markHit();
                    single = Math.max(single, h.getDamage());
                }
                continue;
            }
            inside = true;
            switch (h.getKind()) {
                case CRYSTAL_PATCH -> gain = Math.max(gain, gainPatch);
                case POOL -> gain = Math.max(gain, gainPool);
                case VOID_ZONE -> {
                    gain = Math.max(gain, gainVoid);
                    inVoid = true;
                    voidDamage = Math.max(voidDamage, h.getDamage());
                }
                case HEAT -> { // calor da Fundição: dano por pulso, sem corrupção (metade com a Armadura de Escória)
                    inVoid = true;
                    int heat = player.wears(dungeonzero.items.ItemCatalog.SLAG_ARMOR)
                            ? Math.max(1, h.getDamage() / 2) : h.getDamage();
                    voidDamage = Math.max(voidDamage, heat);
                }
                case SNARE -> snared = true; // correntes: só lentidão, com limite de tempo seguido
                default -> {
                }
            }
        }
        player.updateSnare(dt, snared);
        boolean corruptedNow = gain > 0 && corruption.gain(gain * (1 - resist) * dt);
        int dealt = 0;
        if (inVoid) {
            pulseTimer -= dt;
            if (pulseTimer <= 0) {
                pulseTimer = voidPulse;
                if (!player.isInvulnerable()) {
                    dealt = player.takeDamage(voidDamage);
                }
            }
        } else {
            pulseTimer = 0; // primeiro pulso logo ao entrar
        }
        if (single > 0) {
            dealt += player.takeDamage(single);
        }
        corruption.update(dt);
        return new Result(corruptedNow, dealt, inside);
    }
}
