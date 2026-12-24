package dungeonzero.audio;

import java.util.Locale;

/**
 * Ferramenta de desenvolvimento (1.4.1): mede a intensidade de cada trilha inteira, sintetizada pelo próprio jogo,
 * com as camadas do estado em que ela toca (exploração e combate nas regiões, chefe nos chefes). Serve para equilibrar
 * a mixagem ({@link BiomeMusicProfile#mixGain()}) sem tirar a sensação de intensidade dos confrontos.
 * Uso: {@code java -cp DungeonZero.jar dungeonzero.audio.MusicLoudness}.
 */
public final class MusicLoudness {

    private MusicLoudness() {
    }

    /** RMS em dBFS e pico de uma trilha tocada inteira (ou até {@code maxSeconds}) com as camadas do estado. */
    public static double[] measure(BiomeMusicProfile p, MusicState state, double maxSeconds) {
        AudioMixer mixer = new AudioMixer(MusicManager.SAMPLE_RATE);
        mixer.setVolume(100);
        mixer.setAmbienceVolume(70);
        mixer.setLayers(MusicManager.layersFor(state));
        mixer.setTrack(new MusicTrack(p, MusicManager.SAMPLE_RATE));
        int n = (int) (Math.min(maxSeconds, p.lengthSeconds()) * MusicManager.SAMPLE_RATE);
        float[] bl = new float[1024];
        float[] br = new float[1024];
        double sum = 0;
        double peak = 0;
        long count = 0;
        int skip = (int) (2 * MusicManager.SAMPLE_RATE); // o primeiro segundo é a entrada da trilha (crossfade)
        for (int i = 0; i < n; i += 1024) {
            int len = Math.min(1024, n - i);
            java.util.Arrays.fill(bl, 0f);
            java.util.Arrays.fill(br, 0f);
            mixer.render(bl, br, len);
            if (i < skip) {
                continue;
            }
            for (int k = 0; k < len; k++) {
                double m = (bl[k] + br[k]) * 0.5;
                sum += m * m;
                peak = Math.max(peak, Math.max(Math.abs(bl[k]), Math.abs(br[k])));
                count++;
            }
        }
        double rms = Math.sqrt(sum / Math.max(1, count));
        return new double[]{20 * Math.log10(Math.max(1e-9, rms)), peak};
    }

    /** Estado em que a trilha toca no jogo. */
    public static MusicState stateOf(BiomeMusicProfile p) {
        if (p == BiomeMusicProfile.VICTORY || p == BiomeMusicProfile.DEFEAT) {
            return MusicState.VICTORY;
        }
        if (p == BiomeMusicProfile.SANCTUARY) {
            return MusicState.SAFE;
        }
        if (p == BiomeMusicProfile.MENU) {
            return MusicState.MENU;
        }
        if (p == BiomeMusicProfile.CRYPTS || p == BiomeMusicProfile.CAVERNS || p == BiomeMusicProfile.FOUNDRY) {
            return MusicState.COMBAT;
        }
        return MusicState.BOSS;
    }

    public static void main(String[] args) {
        double max = args.length > 0 ? Double.parseDouble(args[0]) : 1e9;
        for (BiomeMusicProfile p : BiomeMusicProfile.all()) {
            MusicState s = stateOf(p);
            double[] m = measure(p, s, max);
            String extra = "";
            if (s == MusicState.COMBAT) {
                double[] e = measure(p, MusicState.EXPLORATION, max);
                extra = String.format(Locale.ROOT, " | exploração %6.1f dB", e[0]);
            }
            System.out.printf(Locale.ROOT, "%-38s %-11s %6.1f dB  pico %.2f  ganho %.2f%s%n", p.name(), s, m[0], m[1],
                    p.mixGain(), extra);
        }
    }
}
