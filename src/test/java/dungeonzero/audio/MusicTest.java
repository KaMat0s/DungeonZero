package dungeonzero.audio;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MU01–MU08: trilhas originais sintetizadas, música adaptativa e mistura (sem saída de áudio). */
class MusicTest {

    private static final double SR = MusicManager.SAMPLE_RATE;

    private static float[] render(BiomeMusicProfile p, MusicState s, double seconds) {
        AudioMixer m = new AudioMixer(SR);
        m.setVolume(100);
        m.setLayers(MusicManager.layersFor(s));
        m.setTrack(new MusicTrack(p, SR));
        int n = (int) (seconds * SR);
        float[] out = new float[n];
        float[] block = new float[1024];
        for (int i = 0; i < n; i += 1024) {
            int len = Math.min(1024, n - i);
            m.render(block, len);
            System.arraycopy(block, 0, out, i, len);
        }
        return out;
    }

    private static double rms(float[] a, int from, int to) {
        double s = 0;
        for (int i = from; i < to; i++) {
            s += a[i] * a[i];
        }
        return Math.sqrt(s / Math.max(1, to - from));
    }

    @Test
    @DisplayName("MU01 — Composições longas com seções variadas (regiões de 4 a 6+ min); vinhetas não repetem")
    void longCompositions() {
        for (BiomeMusicProfile p : new BiomeMusicProfile[]{BiomeMusicProfile.CRYPTS, BiomeMusicProfile.CAVERNS,
                BiomeMusicProfile.FOUNDRY}) {
            assertTrue(p.lengthSeconds() >= 240, p.name() + ": " + p.lengthSeconds());
            Set<Integer> progressions = new HashSet<>();
            for (BiomeMusicProfile.Section s : p.sections()) {
                progressions.add(s.progression());
            }
            assertTrue(p.sections().size() >= 8 && progressions.size() >= 4, "seções variadas: " + p.name());
            assertTrue(p.loops());
        }
        assertTrue(BiomeMusicProfile.VARKOS.lengthSeconds() >= 150);
        assertTrue(BiomeMusicProfile.AXIOMA.lengthSeconds() >= 150);
        assertFalse(BiomeMusicProfile.VICTORY.loops());
        MusicTrack v = new MusicTrack(BiomeMusicProfile.VICTORY, SR);
        float[] buf = new float[(int) (SR * 25)];
        v.render(buf, 0, buf.length, new double[]{1, 1, 1, 1, 1}, 1);
        assertTrue(v.isFinished(), "a vinheta de vitória termina");
    }

    @Test
    @DisplayName("MU02 — Síntese determinística: a mesma trilha gera as mesmas amostras")
    void deterministic() {
        float[] a = render(BiomeMusicProfile.FOUNDRY, MusicState.COMBAT, 6);
        float[] b = render(BiomeMusicProfile.FOUNDRY, MusicState.COMBAT, 6);
        assertEquals(a.length, b.length);
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i], b[i], 0.0f, "amostra " + i);
        }
    }

    @Test
    @DisplayName("MU03 — Sem NaN, sem saturação e audível (todas as trilhas, camadas no máximo)")
    void clean() {
        for (BiomeMusicProfile p : BiomeMusicProfile.all()) {
            float[] a = render(p, MusicState.BOSS_PHASE, 12);
            double peak = 0;
            for (float v : a) {
                assertFalse(Float.isNaN(v), p.name());
                peak = Math.max(peak, Math.abs(v));
            }
            assertTrue(peak < 0.99, p.name() + " pico " + peak);
            assertTrue(rms(a, 0, a.length) > 0.02, p.name() + " audível");
        }
    }

    @Test
    @DisplayName("MU04 — Camadas seguem o estado: exploração < combate ≤ intenso; volume 0 é silêncio")
    void layersFollowState() {
        double expl = 0;
        double comb = 0;
        double intense = 0;
        for (BiomeMusicProfile p : new BiomeMusicProfile[]{BiomeMusicProfile.CRYPTS, BiomeMusicProfile.FOUNDRY}) {
            int from = (int) (SR * 30);
            float[] e = render(p, MusicState.EXPLORATION, 60);
            float[] c = render(p, MusicState.COMBAT, 60);
            float[] i = render(p, MusicState.INTENSE, 60);
            expl += rms(e, from, e.length);
            comb += rms(c, from, c.length);
            intense += rms(i, from, i.length);
        }
        assertTrue(comb > expl * 1.1, comb + " > " + expl);
        assertTrue(intense >= comb, intense + " >= " + comb);
        AudioMixer m = new AudioMixer(SR);
        m.setVolume(0);
        m.setLayers(MusicManager.layersFor(MusicState.COMBAT));
        m.setTrack(new MusicTrack(BiomeMusicProfile.FOUNDRY, SR));
        float[] out = new float[22050];
        m.render(out, out.length);
        assertEquals(0, rms(out, 0, out.length), 1e-9);
    }

    @Test
    @DisplayName("MU05 — Transição entre trilhas sem estalos (crossfade) e sem reiniciar ao alternar exploração/combate")
    void transitions() {
        MusicManager mm = new MusicManager(false);
        mm.update(0.016, MusicState.EXPLORATION, MusicManager.Theme.FOUNDRY);
        int changes = mm.getChanges();
        float[] warm = new float[(int) SR * 3];
        mm.getMixer().render(warm, warm.length);
        MusicTrack track = mm.getMixer().getCurrent();
        mm.update(0.016, MusicState.COMBAT, MusicManager.Theme.FOUNDRY);
        assertEquals(changes, mm.getChanges(), "mesma composição, só as camadas mudam");
        float[] steady = new float[(int) SR * 3];
        mm.getMixer().render(steady, steady.length);
        assertSame(track, mm.getMixer().getCurrent());
        double maxSteady = maxJump(steady);
        mm.update(0.016, MusicState.BOSS, MusicManager.Theme.VARKOS);
        assertEquals(changes + 1, mm.getChanges());
        float[] fade = new float[(int) SR * 3];
        mm.getMixer().render(fade, fade.length);
        assertTrue(maxJump(fade) <= Math.max(0.35, maxSteady * 1.5), "sem degrau: " + maxJump(fade) + " vs "
                + maxSteady);
        assertSame(BiomeMusicProfile.VARKOS, mm.getProfile());
        assertFalse(mm.isPlaying(), "sem saída de áudio pedida, nenhuma linha é aberta");
    }

    private static double maxJump(float[] a) {
        double m = 0;
        for (int i = 1; i < a.length; i++) {
            m = Math.max(m, Math.abs(a[i] - a[i - 1]));
        }
        return m;
    }

    @Test
    @DisplayName("MU06 — Troca de fase do chefe dura alguns segundos e volta ao tema do chefe")
    void bossPhase() {
        MusicManager mm = new MusicManager(false);
        mm.update(0.016, MusicState.BOSS, MusicManager.Theme.AXIOMA);
        mm.update(0.016, MusicState.BOSS_PHASE, MusicManager.Theme.AXIOMA);
        assertEquals(MusicState.BOSS_PHASE, mm.getState());
        for (int i = 0; i < 60 * 3; i++) {
            mm.update(1 / 60.0, MusicState.BOSS, MusicManager.Theme.AXIOMA);
        }
        assertEquals(MusicState.BOSS_PHASE, mm.getState(), "ainda na marca da fase");
        for (int i = 0; i < 60 * 4; i++) {
            mm.update(1 / 60.0, MusicState.BOSS, MusicManager.Theme.AXIOMA);
        }
        assertEquals(MusicState.BOSS, mm.getState());
        assertSame(BiomeMusicProfile.AXIOMA, mm.getProfile());
    }

    @Test
    @DisplayName("MU07 — Identidades distintas: andamento, escala e timbre diferem entre regiões e chefes")
    void identities() {
        assertNotEquals(BiomeMusicProfile.CRYPTS.bpm(), BiomeMusicProfile.FOUNDRY.bpm());
        assertNotEquals(BiomeMusicProfile.VARKOS.bpm(), BiomeMusicProfile.AXIOMA.bpm());
        double cCrypt = centroid(render(BiomeMusicProfile.CRYPTS, MusicState.COMBAT, 20));
        double cFoundry = centroid(render(BiomeMusicProfile.FOUNDRY, MusicState.COMBAT, 20));
        double cAxioma = centroid(render(BiomeMusicProfile.AXIOMA, MusicState.BOSS, 20));
        double cVarkos = centroid(render(BiomeMusicProfile.VARKOS, MusicState.BOSS, 20));
        // 1.4: a medida (diferença entre amostras vizinhas) cai pela metade em 44,1 kHz para o mesmo som; o limiar
        // de 0,01 foi calibrado em 22 050 Hz e acompanha a taxa
        double min = 0.01 * 22_050 / MusicManager.SAMPLE_RATE;
        assertTrue(Math.abs(cCrypt - cFoundry) > min, cCrypt + " vs " + cFoundry);
        assertTrue(Math.abs(cAxioma - cVarkos) > min, cAxioma + " vs " + cVarkos);
    }

    /** Brilho aproximado: energia da diferença entre amostras sobre a energia do sinal. */
    private static double centroid(float[] a) {
        double d = 0;
        double s = 0;
        for (int i = 1; i < a.length; i++) {
            d += (a[i] - a[i - 1]) * (a[i] - a[i - 1]);
            s += a[i] * a[i];
        }
        return Math.sqrt(d / Math.max(1e-12, s));
    }

    @Test
    @DisplayName("MU08 — Custo da síntese bem abaixo do tempo real (medido aqui, sem saída de áudio)")
    void cost() {
        long t0 = System.nanoTime();
        render(BiomeMusicProfile.AXIOMA, MusicState.BOSS_PHASE, 20);
        double seconds = (System.nanoTime() - t0) / 1e9;
        assertTrue(seconds < 20 * 0.25, "20 s de música em " + seconds + " s");
    }
}
