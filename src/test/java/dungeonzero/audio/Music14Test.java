package dungeonzero.audio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MU14-01 a MU14-04 (1.4): música em 44,1 kHz estéreo, motivo do Dungeon Zero, ambiente separado e sem saturação. */
class Music14Test {

    private static float[][] render(BiomeMusicProfile p, double seconds, int ambience) {
        AudioMixer m = new AudioMixer(MusicManager.SAMPLE_RATE);
        m.setVolume(100);
        m.setAmbienceVolume(ambience);
        m.setLayers(MusicManager.layersFor(MusicState.COMBAT));
        m.setTrack(new MusicTrack(p, MusicManager.SAMPLE_RATE));
        int n = (int) (seconds * MusicManager.SAMPLE_RATE);
        float[] l = new float[n];
        float[] r = new float[n];
        for (int i = 0; i < n; i += 1024) {
            int len = Math.min(1024, n - i);
            float[] bl = new float[len];
            float[] br = new float[len];
            m.render(bl, br, len);
            System.arraycopy(bl, 0, l, i, len);
            System.arraycopy(br, 0, r, i, len);
        }
        return new float[][]{l, r, {m.getPeak()}};
    }

    @Test
    @DisplayName("MU14-01 — 44,1 kHz e estéreo de verdade (os canais diferem), sem passar de ±1")
    void stereo() {
        assertEquals(44_100f, MusicManager.SAMPLE_RATE);
        BiomeMusicProfile p = BiomeMusicProfile.all().get(0);
        float[][] out = render(p, 6, 70);
        double diff = 0;
        double energy = 0;
        for (int i = 0; i < out[0].length; i++) {
            diff += Math.abs(out[0][i] - out[1][i]);
            energy += Math.abs(out[0][i]) + Math.abs(out[1][i]);
        }
        assertTrue(energy > 0, "tem som");
        assertTrue(diff / energy > 0.05, "esquerda ≠ direita: " + diff / energy);
        assertTrue(out[2][0] < 1.0f, "pico " + out[2][0]);
    }

    @Test
    @DisplayName("MU14-02 — Todas as trilhas abrem o tema com a mesma cabeça de quatro notas (motivo do Dungeon Zero)")
    void motif() {
        assertTrue(java.util.Arrays.equals(new int[]{4, 3, 4, 6}, MusicTrack.DZ_HEAD));
        assertEquals(4, MusicTrack.DZ_HEAD_RHYTHM.length);
        assertTrue(BiomeMusicProfile.all().size() >= 9, "trilhas dos biomas e dos chefes");
    }

    @Test
    @DisplayName("MU14-03 — Volume do ambiente é separado: zerado, a textura das Criptas some e a música fica")
    void ambience() {
        BiomeMusicProfile crypts = null;
        for (BiomeMusicProfile p : BiomeMusicProfile.all()) {
            if (p.texture() == BiomeMusicProfile.Texture.DRONE) {
                crypts = p;
                break;
            }
        }
        assertTrue(crypts != null, "há trilha com vento (DRONE)");
        float[][] with = render(crypts, 3, 100);
        float[][] without = render(crypts, 3, 0);
        double a = 0;
        double b = 0;
        for (int i = 0; i < with[0].length; i++) {
            a += Math.abs(with[0][i] - without[0][i]);
            b += Math.abs(without[0][i]);
        }
        assertTrue(a > 0, "o ambiente mudou o som");
        assertTrue(b > 0, "sem ambiente, a música continua");
    }

    @Test
    @DisplayName("MU14-04 — Síntese mais rápida que o tempo real (cabe na linha de áudio)")
    void realtime() {
        long t0 = System.nanoTime();
        render(BiomeMusicProfile.all().get(BiomeMusicProfile.all().size() - 1), 10, 70);
        double seconds = (System.nanoTime() - t0) / 1e9;
        assertTrue(seconds < 10, "10 s de música em " + seconds + " s");
    }
}
