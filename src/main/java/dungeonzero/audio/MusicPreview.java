package dungeonzero.audio;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Ferramenta de desenvolvimento: grava prévias WAV das trilhas (sintetizadas pelo próprio jogo) e mede o custo da
 * síntese. Uso: {@code java -cp DungeonZero.jar dungeonzero.audio.MusicPreview <pasta> [segundos]}.
 */
public final class MusicPreview {

    private MusicPreview() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--sfx")) { // 1.3: efeitos sonoros do jogo, um WAV por som
            File dir = new File(args.length > 1 ? args[1] : "previas-efeitos");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("Não foi possível criar " + dir);
            }
            AudioFormat format = new AudioFormat(dungeonzero.systems.SoundSystem.SAMPLE_RATE, 16, 1, true, false);
            for (dungeonzero.systems.SoundSystem.Sound sound : dungeonzero.systems.SoundSystem.Sound.values()) {
                byte[] pcm = dungeonzero.systems.SoundSystem.synthesize(sound);
                try (AudioInputStream in = new AudioInputStream(new ByteArrayInputStream(pcm), format,
                        pcm.length / 2)) {
                    AudioSystem.write(in, AudioFileFormat.Type.WAVE,
                            new File(dir, sound.name().toLowerCase(Locale.ROOT) + ".wav"));
                }
            }
            System.out.println(dungeonzero.systems.SoundSystem.Sound.values().length + " efeitos em " + dir);
            return;
        }
        File dir = new File(args.length > 0 ? args[0] : "previas-musica");
        double seconds = args.length > 1 ? Double.parseDouble(args[1]) : 120; // 1.4: prévias longas
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Não foi possível criar " + dir);
        }
        for (BiomeMusicProfile p : BiomeMusicProfile.all()) {
            AudioMixer mixer = new AudioMixer(MusicManager.SAMPLE_RATE);
            mixer.setVolume(100);
            mixer.setLayers(MusicManager.layersFor(p.loops() ? MusicState.COMBAT : MusicState.VICTORY));
            mixer.setTrack(new MusicTrack(p, MusicManager.SAMPLE_RATE));
            double length = Math.min(seconds, p.lengthSeconds());
            int n = (int) (length * MusicManager.SAMPLE_RATE);
            mixer.setAmbienceVolume(70);
            float[] outL = new float[n];
            float[] outR = new float[n];
            long t0 = System.nanoTime();
            float[] bl = new float[1024];
            float[] br = new float[1024];
            for (int i = 0; i < n; i += 1024) {
                int len = Math.min(1024, n - i);
                mixer.render(bl, br, len);
                System.arraycopy(bl, 0, outL, i, len);
                System.arraycopy(br, 0, outR, i, len);
            }
            double ms = (System.nanoTime() - t0) / 1e6;
            byte[] pcm = new byte[n * 4];
            for (int i = 0; i < n; i++) {
                int l = Math.round(outL[i] * 32000);
                int r = Math.round(outR[i] * 32000);
                pcm[i * 4] = (byte) l;
                pcm[i * 4 + 1] = (byte) (l >> 8);
                pcm[i * 4 + 2] = (byte) r;
                pcm[i * 4 + 3] = (byte) (r >> 8);
            }
            // 1.4: estéreo, 44,1 kHz, 16 bits
            AudioFormat format = new AudioFormat(MusicManager.SAMPLE_RATE, 16, 2, true, false);
            String name = java.text.Normalizer.normalize(p.name(), java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                    .replaceAll("^-|-$", ""); // 1.4.1: sem perder letras acentuadas no nome do arquivo
            File wav = new File(dir, name + ".wav");
            try (AudioInputStream in = new AudioInputStream(new ByteArrayInputStream(pcm), format, n)) {
                AudioSystem.write(in, AudioFileFormat.Type.WAVE, wav);
            }
            System.out.printf(Locale.ROOT, "%-32s composição %5.1f s | prévia %5.1f s | síntese %6.1f ms "
                            + "(%.1f%% do tempo real) | pico %.2f%n", p.name(), p.lengthSeconds(), length, ms,
                    ms / 10.0 / length, mixer.getPeak());
        }
    }
}
