package dungeonzero.systems;

import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Sons ligados ao que acontece no mundo (1.4.1), lidos a cada quadro do estado das entidades — sem timer nem thread
 * por inimigo, perigo ou animação:
 * <ul>
 *   <li>voz da criatura quando ela começa a preparar um golpe (o aviso também se ouve);</li>
 *   <li>passos do herói pela distância andada e o rolamento quando a esquiva começa;</li>
 *   <li>prensa descendo, vapor dos respiradouros e cristais brotando quando o perigo sai do aviso.</li>
 * </ul>
 * O limite de repetição e de vozes do {@link SoundSystem} evita metralhar quando muitos agem juntos.
 */
public final class SoundCues {

    /** Distância andada entre dois passos (px). */
    public static final double STRIDE = 30;

    private final Map<Enemy, Boolean> winding = new IdentityHashMap<>();
    private final Set<Hazard> active = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Hazard> seen = Collections.newSetFromMap(new IdentityHashMap<>());
    private Room room;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private double walked;
    private boolean dodging;
    private boolean playerWinding;
    private int cues;
    private final Map<Enemy, Integer> synthesis = new IdentityHashMap<>();

    /** Lê o quadro e toca o que começou agora. */
    public void update(SoundSystem sound, Room current, Player player, Biome biome) {
        if (current != room) {
            room = current;
            winding.clear();
            synthesis.clear();
            active.clear();
            seen.clear();
            lastX = Double.NaN;
        }
        if (current == null || player == null) {
            return;
        }
        for (Enemy e : current.getEnemies()) {
            boolean w = e.isAlive() && e.isWindingUp();
            Boolean before = winding.put(e, w);
            if (w && !Boolean.TRUE.equals(before) && !e.isStructure()) {
                play(sound, SoundSystem.creatureFor(e));
            }
        }
        winding.keySet().removeIf(e -> !e.isAlive());
        for (Enemy e : current.getEnemies()) {
            if (e instanceof dungeonzero.entities.foundry.Axioma ax) {
                Integer before = synthesis.put(e, ax.getSynthesisSignals());
                if (before != null && ax.getSynthesisSignals() > before) {
                    play(sound, SoundSystem.Sound.AXIOMA_SYNTH);
                }
            }
        }
        // Passos e rolamento
        if (!Double.isNaN(lastX) && player.isAlive() && !player.isDodging()) {
            walked += Math.hypot(player.getCenterX() - lastX, player.getCenterY() - lastY);
            if (walked >= STRIDE) {
                walked = 0;
                play(sound, SoundSystem.Sound.FOOTSTEP);
            }
        }
        boolean d = player.isDodging();
        if (d && !dodging) {
            play(sound, SoundSystem.Sound.DODGE_ROLL);
        }
        // 1.4.4 (§8): golpe com preparação soa no quadro em que a arma desce (fim da preparação)
        boolean winding = player.isAttackWindingUp();
        if (playerWinding && !winding && player.isStrikeActive() && player.isAlive()) {
            dungeonzero.items.Weapon weapon = player.getWeapon();
            play(sound, SoundSystem.swingFor(weapon == null ? null : weapon.getWeaponCategory()));
        }
        playerWinding = winding;
        dodging = d;
        lastX = player.getCenterX();
        lastY = player.getCenterY();
        // Perigos: prensa e cristal quando saem do aviso; vapor quando aparece
        boolean steamed = false;
        boolean swept = false;
        for (Hazard h : current.getHazards()) {
            if (h.isSweep() && !swept && seen.add(h)) {
                // uma varredura nova (as células nascem no mesmo quadro): um som só
                play(sound, SoundSystem.Sound.AXIOMA_SWEEP);
                swept = true;
                for (Hazard o : current.getHazards()) {
                    if (o.isSweep()) {
                        seen.add(o);
                    }
                }
            }
            if (h.getKind() == Hazard.Kind.HEAT && !steamed && seen.add(h)) {
                play(sound, SoundSystem.Sound.FOUNDRY_STEAM);
                steamed = true;
            }
            if (h.isWarning() || !active.add(h)) {
                continue;
            }
            if (h.getKind() == Hazard.Kind.PRESS) {
                play(sound, SoundSystem.Sound.FOUNDRY_PRESS);
            } else if (h.getKind() == Hazard.Kind.SPIKE && biome != Biome.FOUNDRY) {
                play(sound, SoundSystem.Sound.CAVE_CRYSTAL);
            }
        }
        if (active.size() > 512) {
            active.retainAll(java.util.Set.copyOf(current.getHazards()));
            seen.retainAll(java.util.Set.copyOf(current.getHazards()));
        }
    }

    private void play(SoundSystem sound, SoundSystem.Sound s) {
        cues++;
        sound.play(s);
    }

    /** Sons pedidos por este leitor (testes). */
    public int getCues() {
        return cues;
    }
}
