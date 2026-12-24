package dungeonzero.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Música adaptativa. O jogo informa o estado ({@link #update}) a cada quadro; o gerenciador escolhe a trilha (região,
 * Santuário, chefe, vitória, derrota) e o ganho de cada camada, e a {@link AudioMixer} faz a transição.
 * <p>
 * Uma única linha de áudio (daemon) escreve na saída; o laço do jogo nunca espera por ela — {@link #update} só troca
 * alvos. Sem saída de áudio (servidor, testes, linha indisponível) nada é aberto e o estado continua sendo seguido,
 * o que permite testar a lógica sem som.
 */
public final class MusicManager {

    /** 1.4: 44,1 kHz estéreo (a síntese roda nessa taxa; não é reamostragem da trilha de 22 kHz). */
    public static final float SAMPLE_RATE = 44_100f;
    private static final int BLOCK = 1024;

    /** Região/chefe que define a trilha. */
    public enum Theme { MENU, CRYPTS, CAVERNS, FOUNDRY, SANCTUARY, CRYPT_BOSS, KNIGHT, FUNGAL, CAVERN_BOSS, VARKOS, AXIOMA }

    private final AudioMixer mixer = new AudioMixer(SAMPLE_RATE);
    private final boolean outputWanted;
    private volatile boolean running;
    private Thread thread;
    private SourceDataLine line;
    private MusicState state = MusicState.SILENCE;
    private Theme theme = Theme.MENU;
    private BiomeMusicProfile currentProfile;
    private int changes;
    private double phaseBoost;

    /**
     * @param outputWanted falso para nunca abrir a saída de áudio (testes e ambientes sem som)
     */
    public MusicManager(boolean outputWanted) {
        this.outputWanted = outputWanted;
    }

    /** Ganhos das camadas (base, pulso, percussão, tema, fase) por estado. */
    static double[] layersFor(MusicState s) {
        return switch (s) {
            case SILENCE -> new double[]{0, 0, 0, 0, 0};
            case MENU, SAFE -> new double[]{1, 0.6, 0.5, 1, 0};
            case EXPLORATION -> new double[]{1, 0.35, 0.25, 0.7, 0};
            case COMBAT -> new double[]{1, 0.9, 0.9, 0.7, 0};
            case INTENSE -> new double[]{1, 1, 1, 0.9, 0.7};
            case MINIBOSS, BOSS -> new double[]{1, 1, 1, 1, 0};
            case BOSS_PHASE -> new double[]{1, 1, 1, 1, 1};
            case VICTORY, DEFEAT -> new double[]{1, 1, 1, 1, 0};
        };
    }

    /** Trilha para o estado e o tema. */
    static BiomeMusicProfile profileFor(MusicState s, Theme t) {
        return switch (s) {
            case SILENCE -> null;
            case VICTORY -> BiomeMusicProfile.VICTORY;
            case DEFEAT -> BiomeMusicProfile.DEFEAT;
            case SAFE -> BiomeMusicProfile.SANCTUARY;
            case MENU -> BiomeMusicProfile.MENU;
            default -> switch (t) {
                case MENU -> BiomeMusicProfile.MENU;
                case CRYPTS -> BiomeMusicProfile.CRYPTS;
                case CAVERNS -> BiomeMusicProfile.CAVERNS;
                case FOUNDRY -> BiomeMusicProfile.FOUNDRY;
                case SANCTUARY -> BiomeMusicProfile.SANCTUARY;
                case CRYPT_BOSS -> BiomeMusicProfile.CRYPT_BOSS;
                case KNIGHT -> BiomeMusicProfile.KNIGHT;
                case FUNGAL -> BiomeMusicProfile.FUNGAL;
                case CAVERN_BOSS -> BiomeMusicProfile.CAVERN_BOSS;
                case VARKOS -> BiomeMusicProfile.VARKOS;
                case AXIOMA -> BiomeMusicProfile.AXIOMA;
            };
        };
    }

    /**
     * Estado pedido pelo jogo neste quadro. Troca de trilha só quando o perfil muda (a composição continua de onde
     * estava ao alternar exploração e combate na mesma região: só as camadas mudam).
     */
    public void update(double dt, MusicState next, Theme nextTheme) {
        if (next == MusicState.BOSS_PHASE) {
            phaseBoost = 6.0; // a transição de fase dura alguns segundos e volta ao tema do chefe
        }
        phaseBoost = Math.max(0, phaseBoost - dt);
        MusicState effective = next == MusicState.BOSS_PHASE || phaseBoost > 0 && (next == MusicState.BOSS
                || next == MusicState.MINIBOSS) ? MusicState.BOSS_PHASE : next;
        BiomeMusicProfile profile = profileFor(effective, nextTheme);
        if (profile != currentProfile) {
            currentProfile = profile;
            mixer.setTrack(profile == null ? null : new MusicTrack(profile, SAMPLE_RATE));
            changes++;
            if (profile != null) {
                start();
            }
        }
        if (effective != state) {
            mixer.setLayers(layersFor(effective));
            // 1.4.1: da exploração para o combate na mesma trilha, um rufo curto marca a entrada
            if (state == MusicState.EXPLORATION && (effective == MusicState.COMBAT || effective == MusicState.INTENSE)
                    && mixer.getLatestTrack() != null) {
                mixer.getLatestTrack().requestStinger();
                stingers++;
            }
        }
        state = effective;
        theme = nextTheme;
    }

    public void setVolume(int volume) {
        mixer.setVolume(volume);
    }

    /** Volume do ambiente (0–100), separado da música (1.4). */
    public void setAmbienceVolume(int volume) {
        mixer.setAmbienceVolume(volume);
    }

    public MusicState getState() {
        return state;
    }

    public Theme getTheme() {
        return theme;
    }

    public BiomeMusicProfile getProfile() {
        return currentProfile;
    }

    private int stingers;

    /** Entradas em combate marcadas com rufo (testes). */
    public int getStingers() {
        return stingers;
    }

    /** Trocas de trilha (testes). */
    public int getChanges() {
        return changes;
    }

    public AudioMixer getMixer() {
        return mixer;
    }

    public boolean isPlaying() {
        return running;
    }

    /** Abre a saída e começa a linha de áudio (uma vez); sem saída, não faz nada. */
    private synchronized void start() {
        if (running || !outputWanted) {
            return;
        }
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(format);
            line.open(format, BLOCK * 4 * 8);
            line.start();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            line = null;
            return; // sem música: o jogo segue normalmente
        }
        running = true;
        thread = new Thread(this::loop, "dungeon-zero-musica");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY + 1);
        thread.start();
    }

    private void loop() {
        float[] left = new float[BLOCK];
        float[] right = new float[BLOCK];
        byte[] pcm = new byte[BLOCK * 4];
        try {
            while (running) {
                mixer.render(left, right, BLOCK);
                for (int i = 0; i < BLOCK; i++) {
                    int l = Math.round(left[i] * 32000);
                    int r = Math.round(right[i] * 32000);
                    pcm[i * 4] = (byte) l;
                    pcm[i * 4 + 1] = (byte) (l >> 8);
                    pcm[i * 4 + 2] = (byte) r;
                    pcm[i * 4 + 3] = (byte) (r >> 8);
                }
                line.write(pcm, 0, pcm.length); // bloqueia só esta linha, no ritmo da saída
            }
        } catch (RuntimeException e) {
            running = false; // falha de áudio: silencia sem afetar o jogo
        }
    }

    /** Para a música e fecha a saída (ao sair do jogo). */
    public synchronized void stop() {
        running = false;
        if (line != null) {
            line.stop();
            line.close();
            line = null;
        }
    }
}
