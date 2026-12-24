package dungeonzero.systems;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundSystemTest {

    @Test
    @DisplayName("Sons originais são sintetizados (PCM 16 bits, duração e volume dentro do limite)")
    void synthesized() {
        for (SoundSystem.Sound sound : SoundSystem.Sound.values()) {
            byte[] pcm = SoundSystem.synthesize(sound);
            // sons de combate (1.3) são curtos de propósito; a duração deles é verificada no CombatSoundTest
            double minimum = SoundSystem.isCombat(sound) ? 0.05 : 0.3;
            assertTrue(pcm.length > SoundSystem.SAMPLE_RATE * 2 * minimum, sound + " curto demais");
            assertEquals(0, pcm.length % 2);
            int peak = 0;
            for (int i = 0; i < pcm.length; i += 2) {
                int value = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
                peak = Math.max(peak, Math.abs(value));
            }
            assertTrue(peak > 5000 && peak < Short.MAX_VALUE, sound + " pico " + peak);
            assertEquals(0, (short) ((pcm[0] & 0xFF) | (pcm[1] << 8)), "Começa em silêncio (sem estalo)");
        }
    }

    @Test
    @DisplayName("Sem saída de áudio o jogo segue em silêncio, contando os pedidos")
    void disabledIsSilent() {
        SoundSystem sound = new SoundSystem(false);
        assertFalse(sound.play(SoundSystem.Sound.KEEPER_PHASE));
        assertEquals(1, sound.getRequested());
        assertEquals(0, sound.getPlayed());
    }
}
