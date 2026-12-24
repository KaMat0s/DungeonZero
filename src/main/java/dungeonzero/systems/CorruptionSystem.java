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
        boolean resistant = player.getBuffs().has(dungeonzero.items.BuffType.RESISTANCE); // Poção de Resistência
        double resist = Math.min(0.9, player.getAttributes().value(Attribute.STATUS_RESIST)
                + (resistant ? dungeonzero.items.BuffType.RESISTANCE_BONUS : 0));
        double gain = 0;
        int voidDamage = 0;
        boolean inVoid = false;
        boolean inside = false;
        double px = player.getCenterX();
        double py = player.getY() + player.getHeight() - 2; // os pés
        int single = 0;
        String singleSource = null;
        String pulseSource = null;
        boolean snared = false;
        for (Hazard h : room.getHazards()) {
            if (!h.isActive() || !h.contains(px, py) || h.isFrozen()) {
                continue;
            }
            if (h.isSingleHit()) {
                // 1.4.1: a invulnerabilidade da esquiva vale também para os golpes únicos do chão (onda de choque,
                // cristais, explosões, prensas, ecos) — o que os textos do jogo sempre prometeram ("esquivar no
                // momento certo atravessa a onda"). Antes só a proteção depois de apanhar contava; a esquiva não
                // salvava de nada aqui. O perigo continua valendo: se a esquiva acabar dentro dele, ele acerta.
                if (h.canHitOnce() && !player.isInvulnerable() && !player.isDodgeInvulnerable()) {
                    h.markHit();
                    if (h.getDamage() > single) {
                        singleSource = hazardSource(h, room);
                    }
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
                    pulseSource = "Zona do Vazio";
                }
                case HEAT -> { // calor da Fundição: dano por pulso, sem corrupção (metade com a Armadura de Escória)
                    inVoid = true;
                    int heat = player.wears(dungeonzero.items.ItemCatalog.SLAG_ARMOR)
                            ? Math.max(1, h.getDamage() / 2) : h.getDamage();
                    if (resistant) {
                        heat = Math.max(1, (int) Math.round(heat * (1 - dungeonzero.items.BuffType.RESISTANCE_BONUS)));
                    }
                    voidDamage = Math.max(voidDamage, heat);
                    pulseSource = "Calor da Fundição";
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
                    player.setDamageSource(pulseSource);
                    dealt = player.takeDamage(voidDamage);
                    player.setDamageSource(null);
                }
            }
        } else {
            pulseTimer = 0; // primeiro pulso logo ao entrar
        }
        if (single > 0) {
            player.setDamageSource(singleSource);
            dealt += player.takeDamage(single);
            player.setDamageSource(null);
        }
        corruption.update(dt);
        return new Result(corruptedNow, dealt, inside);
    }

    /** Nome do que causou o dano de um perigo: o chefe da sala, se houver um vivo, ou o próprio perigo. */
    static String hazardSource(Hazard h, Room room) {
        String what = switch (h.getKind()) {
            case SPIKE -> "Espinhos";
            case BLAST -> h.isSlag() ? "Escória do Fole" : "Explosão de esporos";
            case SHOCKWAVE -> "Onda de choque";
            case PRESS -> "Prensa";
            case ECHO -> "Eco de combate";
            default -> "Perigo do cenário";
        };
        for (dungeonzero.entities.Enemy e : room.getEnemies()) {
            if (e.isAlive() && e.isBoss()) {
                return e.getDisplayName() + " (" + what.toLowerCase(java.util.Locale.ROOT) + ")";
            }
        }
        return what;
    }
}
