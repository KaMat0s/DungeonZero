package dungeonzero.systems;

import dungeonzero.items.WeaponCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CS01–CS03: sons de combate da 1.3, sintetizados no jogo (originais, sem arquivo externo). */
class CombatSoundTest {

    @Test
    @DisplayName("CS01 — Cada som de combate existe, é curto, não satura e é diferente dos outros")
    void synthesized() {
        Set<Integer> hashes = new HashSet<>();
        for (SoundSystem.Sound s : SoundSystem.Sound.values()) {
            if (!SoundSystem.isCombat(s)) {
                continue;
            }
            byte[] pcm = SoundSystem.synthesize(s);
            double seconds = pcm.length / 2.0 / SoundSystem.SAMPLE_RATE;
            assertTrue(seconds > 0.05 && seconds <= 0.7, s + ": " + seconds + " s");
            int peak = 0;
            for (int i = 0; i + 1 < pcm.length; i += 2) {
                peak = Math.max(peak, Math.abs((short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8))));
            }
            assertTrue(peak > 3000 && peak < 32767, s + " pico " + peak);
            assertTrue(hashes.add(Arrays.hashCode(pcm)), s + " repetido");
        }
        // 1.3: 11 sons de combate; 1.4.1: +12 (impactos pesado e perfurante, cinco criaturas, passo, rolamento,
        // prensa, vapor e cristal). Os avisos de identidade (ressonâncias, Axioma) não contam como combate.
        assertEquals(23, hashes.size());
    }

    @Test
    @DisplayName("CS02 — Todo golpe tem som pelo material da arma")
    void swingByMaterial() {
        for (WeaponCategory c : WeaponCategory.values()) {
            assertTrue(SoundSystem.isCombat(SoundSystem.swingFor(c)), c.name());
        }
        assertEquals(SoundSystem.Sound.SWING_HEAVY, SoundSystem.swingFor(WeaponCategory.HAMMER));
        assertEquals(SoundSystem.Sound.SWING_CHAIN, SoundSystem.swingFor(WeaponCategory.FLAIL));
        assertEquals(SoundSystem.Sound.CROSSBOW_SHOT, SoundSystem.swingFor(WeaponCategory.CROSSBOW));
        assertEquals(SoundSystem.Sound.SWING_THRUST, SoundSystem.swingFor(WeaponCategory.RAPIER));
    }

    @Test
    @DisplayName("CS03 — Sem saída de áudio o jogo segue em silêncio; os pedidos são contados")
    void silentWithoutAudio() {
        SoundSystem off = new SoundSystem(false);
        for (int i = 0; i < 20; i++) {
            off.play(SoundSystem.Sound.HIT_FLESH);
        }
        assertEquals(20, off.getRequested());
        assertEquals(0, off.getPlayed());
    }
}
