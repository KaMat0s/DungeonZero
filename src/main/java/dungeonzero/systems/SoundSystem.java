package dungeonzero.systems;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Efeitos sonoros originais, sintetizados no próprio jogo (nenhum arquivo de áudio externo).
 * Se o sistema não tiver saída de áudio, o jogo continua normalmente em silêncio.
 */
public final class SoundSystem {

    /** Sons disponíveis. */
    public enum Sound {
        /** Mudança de fase do Guardião: estrondo grave, tom descendente e eco metálico. */
        KEEPER_PHASE,
        /** Aviso discreto de aprendizado da masmorra: duas notas suaves. */
        AI_NOTICE,
        /** Entrada no Santuário: tema calmo curto (acorde suave com arpejo), cerca de 6 s. */
        SANCTUARY_THEME,
        /** Forja da Chloe: duas marteladas na bigorna. */
        FORGE,
        /** Caldeirão do Luke: borbulhas e o tilintar de frascos. */
        CAULDRON,
        /** Ateliê da Chrys: cristais e páginas. */
        CRYSTALS,
        /** Compra concluída: moedas. */
        COINS,
        /** Dragão-de-komodo: sopro grave e curto. */
        KOMODO,
        /** Subida de nível: arpejo ascendente brilhante. */
        LEVEL_UP,
        /** Quebra de postura: estalo seco e grave com rachadura. */
        POSTURE_BREAK,
        // 1.3 — combate, por material da arma
        /** Lâmina leve cortando o ar (espada, sabre, adaga, lâminas duplas). */
        SWING_BLADE,
        /** Estocada curta e aguda (lança, rapier). */
        SWING_THRUST,
        /** Arma pesada: sopro grave e lento (martelo, machado, espadão, alabarda, foice). */
        SWING_HEAVY,
        /** Corrente do mangual chacoalhando. */
        SWING_CHAIN,
        /** Soco das manoplas: baque curto. */
        SWING_FIST,
        /** Disparo da besta: corda estalando. */
        CROSSBOW_SHOT,
        /** Acerto em carne/osso: baque abafado. */
        HIT_FLESH,
        /** Acerto em metal: clangor curto. */
        HIT_METAL,
        /** Bloqueio do jogador: metal contra metal. */
        BLOCK,
        /** Bloqueio perfeito: anel brilhante. */
        PERFECT_BLOCK,
        /** Esquiva perfeita: sino suave subindo. */
        PERFECT_DODGE,
        // 1.4.1 — revisão dos efeitos (todos sintetizados aqui, originais)
        /** Impacto de arma pesada: estrondo grave, estalo e lascas. */
        HIT_HEAVY,
        /** Perfuração (lança, rapier, virote): estalo agudo e rasgo curto descendo. */
        HIT_PIERCE,
        /** Criaturas de carne (golem, espreitador, cavaleiro): rosnado grave. */
        CREATURE_BEAST,
        /** Esqueletos: ossos chacoalhando. */
        CREATURE_BONE,
        /** Insetos e rastejadores de cristal: estalidos rápidos. */
        CREATURE_CHITIN,
        /** Slimes: chapinhar com afinação torta. */
        CREATURE_SLIME,
        /** Autômatos da Fundição: servo zunindo e chiado. */
        CREATURE_MACHINE,
        /** Passo do herói: baque baixo e curto. */
        FOOTSTEP,
        /** Rolamento da esquiva: sopro grave. */
        DODGE_ROLL,
        /** Fúria despertada: serra grave subindo com chiado. */
        RESONANCE_RED,
        /** Reflexo perfeito: sino FM claro. */
        RESONANCE_BLUE,
        /** Fortaleza ativada: gongo grave. */
        RESONANCE_GRAY,
        /** Combinação liberada: acorde que cresce com brilho. */
        RESONANCE_RELEASE,
        /** Prensa da Fundição: clangor, golpe grave e chiado. */
        FOUNDRY_PRESS,
        /** Respiradouro da Fundição: chiado de vapor. */
        FOUNDRY_STEAM,
        /** Cristais das Cavernas brotando: tilintar vítreo com estalos. */
        CAVE_CRYSTAL,
        /** Axioma (exclusivo): varredura FM descendo com tique-taque. */
        AXIOMA_SWEEP,
        /** Axioma (exclusivo): acorde dissonante modulado (Síntese). */
        AXIOMA_SYNTH
    }

    /** Intervalo mínimo entre dois toques do mesmo som (evita metralhar em acertos múltiplos). */
    public static final long REPEAT_NANOS = 55_000_000L;
    /** Vozes do mixer de efeitos (avisos roubam a vez dos golpes; ver {@link SfxMixer}). */
    public static final int MAX_VOICES = SfxMixer.MAX_VOICES;

    /** 1.4: efeitos sintetizados em 44,1 kHz (antes 22 050 Hz) e tocados pelo {@link SfxMixer} em estéreo. */
    public static final float SAMPLE_RATE = SfxMixer.RATE;

    private final Map<Sound, Long> lastPlayed = new EnumMap<>(Sound.class);
    private int throttled;

    public static boolean isCombat(Sound sound) {
        return sound.ordinal() >= Sound.SWING_BLADE.ordinal() && !isCue(sound);
    }

    /** Sons de aviso e de identidade (1.4.1): não variam de afinação e não seguem o limite dos golpes. */
    public static boolean isCue(Sound sound) {
        return switch (sound) {
            case RESONANCE_RED, RESONANCE_BLUE, RESONANCE_GRAY, RESONANCE_RELEASE, AXIOMA_SWEEP, AXIOMA_SYNTH -> true;
            default -> false;
        };
    }

    /** Impacto pelo material da arma (1.4.1): pesadas e perfurantes têm som próprio; o resto, pelo alvo. */
    public static Sound impactFor(dungeonzero.items.WeaponCategory category, boolean metallicTarget) {
        if (category != null) {
            switch (category) {
                case HAMMER, AXE, GREATSWORD, HALBERD, SCYTHE, FLAIL -> {
                    return Sound.HIT_HEAVY;
                }
                case SPEAR, RAPIER, CROSSBOW -> {
                    return Sound.HIT_PIERCE;
                }
                default -> {
                }
            }
        }
        return metallicTarget ? Sound.HIT_METAL : Sound.HIT_FLESH;
    }

    /** Voz da criatura pela espécie (1.4.1). */
    public static Sound creatureFor(dungeonzero.entities.Enemy enemy) {
        String n = enemy.getClass().getSimpleName();
        if (enemy.isMetallic() || enemy.getClass().getPackageName().endsWith("foundry")) {
            return Sound.CREATURE_MACHINE;
        }
        if (n.contains("Skeleton") || n.contains("Keeper") && !n.contains("Fungal")) {
            return Sound.CREATURE_BONE;
        }
        if (n.contains("Bug") || n.contains("Crawler") || n.contains("Sentinel")) {
            return Sound.CREATURE_CHITIN;
        }
        if (n.contains("Slime") || n.contains("Fungal") || n.contains("Spore")) {
            return Sound.CREATURE_SLIME;
        }
        return Sound.CREATURE_BEAST;
    }

    /** Pedidos de som de combate descartados pelo limite de repetição ou de vozes. */
    public int getThrottled() {
        return throttled;
    }

    /** Som do golpe pelo material da arma. */
    public static Sound swingFor(dungeonzero.items.WeaponCategory category) {
        if (category == null) {
            return Sound.SWING_FIST;
        }
        return switch (category) {
            case SWORD, SABER, DAGGER, DUAL_BLADES -> Sound.SWING_BLADE;
            case SPEAR, RAPIER -> Sound.SWING_THRUST;
            case HAMMER, AXE, GREATSWORD, HALBERD, SCYTHE -> Sound.SWING_HEAVY;
            case FLAIL -> Sound.SWING_CHAIN;
            case GAUNTLETS -> Sound.SWING_FIST;
            case CROSSBOW -> Sound.CROSSBOW_SHOT;
        };
    }

    private final Map<Sound, byte[]> samples = new EnumMap<>(Sound.class);
    /** As mesmas amostras em ponto flutuante (o mixer lê direto, sem converter a cada toque). */
    private final Map<Sound, float[]> floats = new EnumMap<>(Sound.class);
    private final SfxMixer mixer = new SfxMixer();
    private final java.util.Random variation = new java.util.Random(0x5EED);
    /** Variação dos golpes e acertos (1.4): ±4% de afinação e ±8% de volume a cada toque. */
    public static final double PITCH_VARIATION = 0.04;
    public static final double GAIN_VARIATION = 0.08;
    private boolean enabled;
    private int requested;
    /** Sons que de fato começaram a tocar (1.4: os de combate só contam depois que a linha abriu). */
    private final java.util.concurrent.atomic.AtomicInteger played = new java.util.concurrent.atomic.AtomicInteger();
    /** Sons de combate entregues à thread de áudio (podem ainda falhar ao abrir a linha). */
    private int dispatched;
    private int musicVolume = GameOptions.DEFAULT_MUSIC;
    private int effectsVolume = GameOptions.DEFAULT_EFFECTS;

    /**
     * @param enabled falso para nunca tocar (testes e ambientes sem áudio); os pedidos continuam contados
     */
    public SoundSystem(boolean enabled) {
        this.enabled = enabled;
        for (Sound sound : Sound.values()) {
            byte[] pcm = synthesize(sound);
            samples.put(sound, pcm);
            float[] f = new float[pcm.length / 2];
            for (int i = 0; i < f.length; i++) {
                f[i] = (short) ((pcm[i * 2] & 0xFF) | (pcm[i * 2 + 1] << 8)) / 32768f;
            }
            floats.put(sound, f);
        }
    }

    /**
     * Toca o som em segundo plano (a reprodução não bloqueia o laço do jogo).
     *
     * @return verdadeiro se o som foi enviado à saída de áudio
     */
    private SoundCaptions captions;

    /** Legendas dos sons importantes (recebem o pedido mesmo sem saída de áudio). */
    public void setCaptions(SoundCaptions captions) {
        this.captions = captions;
    }

    private final java.util.EnumMap<Sound, Integer> requestedBySound = new java.util.EnumMap<>(Sound.class);

    /** Pedidos deste som desde o início (telemetria e testes, mesmo sem saída de áudio). */
    public int requestedOf(Sound sound) {
        return requestedBySound.getOrDefault(sound, 0);
    }

    public boolean play(Sound sound) {
        requested++;
        requestedBySound.merge(sound, 1, Integer::sum);
        if (captions != null) {
            captions.onSound(sound);
        }
        int volume = volumeFor(sound);
        if (!enabled || volume <= 0) {
            return false;
        }
        if (isCombat(sound)) {
            long now = System.nanoTime();
            Long last = lastPlayed.get(sound);
            if (last != null && now - last < REPEAT_NANOS) {
                throttled++;
                return false;
            }
            lastPlayed.put(sound, now);
        }
        if (!mixer.isRunning() && !mixer.start()) {
            enabled = false; // sem saída de áudio: desativa para não tentar a cada evento
            return false;
        }
        double gain = Math.pow(volume / (double) GameOptions.MAX_VOLUME, 2);
        double pitch = 1;
        if (sound == Sound.FOOTSTEP) {
            gain *= 0.45; // passos: presentes, mas nunca por cima dos avisos
        }
        if (isCombat(sound)) {
            // golpes e acertos variam um pouco a cada toque: a mesma espada não soa igual 30 vezes seguidas
            pitch += (variation.nextDouble() * 2 - 1) * PITCH_VARIATION;
            gain *= 1 + (variation.nextDouble() * 2 - 1) * GAIN_VARIATION;
        }
        mixer.submit(floats.get(sound), gain, 0, pitch, priorityOf(sound));
        dispatched++;
        played.incrementAndGet();
        return true;
    }

    /** Prioridade no mixer: avisos acima de defesa/interface, acima de golpes e acertos. */
    public static int priorityOf(Sound sound) {
        return switch (sound) {
            case KEEPER_PHASE, AI_NOTICE, POSTURE_BREAK, LEVEL_UP, AXIOMA_SWEEP, AXIOMA_SYNTH, FOUNDRY_PRESS,
                 RESONANCE_RELEASE -> SfxMixer.HIGH;
            case BLOCK, PERFECT_BLOCK, PERFECT_DODGE, SANCTUARY_THEME, FORGE, CAULDRON, CRYSTALS, COINS, KOMODO,
                 RESONANCE_RED, RESONANCE_BLUE, RESONANCE_GRAY, CAVE_CRYSTAL, FOUNDRY_STEAM -> SfxMixer.MID;
            default -> SfxMixer.LOW;
        };
    }

    public SfxMixer getMixer() {
        return mixer;
    }

    /** Aplica as opções de volume (0–100). */
    public void setVolumes(int music, int effects) {
        musicVolume = GameOptions.clamp(music);
        effectsVolume = GameOptions.clamp(effects);
    }

    /** Volume (0–100) que vale para o som: o tema do Santuário é música; o resto, efeito. */
    public int volumeFor(Sound sound) {
        return sound == Sound.SANCTUARY_THEME ? musicVolume : effectsVolume;
    }

    /**
     * Cópia das amostras com o volume aplicado. Curva quadrática (o ouvido percebe volume de forma logarítmica,
     * então 50% soa como "metade"); 100 devolve as amostras originais.
     */
    public static byte[] scale(byte[] pcm, int volume) {
        if (volume >= GameOptions.MAX_VOLUME) {
            return pcm;
        }
        double gain = Math.pow(Math.max(0, volume) / (double) GameOptions.MAX_VOLUME, 2);
        byte[] out = new byte[pcm.length];
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            int sample = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
            int scaled = (int) Math.round(sample * gain);
            out[i] = (byte) scaled;
            out[i + 1] = (byte) (scaled >> 8);
        }
        return out;
    }

    /** Amostras PCM 16 bits mono (little-endian) do som. */
    public static byte[] synthesize(Sound sound) {
        return switch (sound) {
            case KEEPER_PHASE -> keeperPhase();
            case AI_NOTICE -> notice();
            case SANCTUARY_THEME -> sanctuaryTheme();
            case FORGE -> forge();
            case CAULDRON -> cauldron();
            case CRYSTALS -> crystals();
            case COINS -> coins();
            case KOMODO -> komodo();
            case LEVEL_UP -> levelUp();
            case POSTURE_BREAK -> postureBreak();
            case SWING_BLADE -> bladeSwing();
            case SWING_THRUST -> whoosh(0.10, 3400, 1800, 0.3, 13);
            case SWING_HEAVY -> whoosh(0.34, 700, 220, 0.5, 17);
            case SWING_CHAIN -> chain();
            case SWING_FIST -> thud(0.12, 140, 0.5, 19);
            case CROSSBOW_SHOT -> crossbow();
            case HIT_FLESH -> thud(0.14, 95, 0.55, 23);
            case HIT_METAL -> metal(0.22, new double[]{1180, 1730, 2650}, 0.4);
            case BLOCK -> block();
            case PERFECT_BLOCK -> metal(0.6, new double[]{1568, 2349, 3136}, 0.4);
            case PERFECT_DODGE -> rising();
            case HIT_HEAVY -> heavyImpact();
            case HIT_PIERCE -> pierce();
            case CREATURE_BEAST -> growl();
            case CREATURE_BONE -> rattle();
            case CREATURE_CHITIN -> chitter();
            case CREATURE_SLIME -> squelch();
            case CREATURE_MACHINE -> servo();
            case FOOTSTEP -> thud(0.06, 120, 0.24, 61);
            case DODGE_ROLL -> whoosh(0.22, 900, 300, 0.32, 67);
            case RESONANCE_RED -> fury();
            case RESONANCE_BLUE -> reflex();
            case RESONANCE_GRAY -> fortress();
            case RESONANCE_RELEASE -> release();
            case FOUNDRY_PRESS -> press();
            case FOUNDRY_STEAM -> steam();
            case CAVE_CRYSTAL -> caveCrystal();
            case AXIOMA_SWEEP -> axiomaSweep();
            case AXIOMA_SYNTH -> axiomaSynth();
        };
    }

    // ---------- 1.4.1: efeitos revistos e novos ----------

    /** Golpe leve de lâmina: ar cortado + brilho metálico curto (a lâmina "canta"). */
    private static byte[] bladeSwing() {
        int n = (int) (SAMPLE_RATE * 0.17);
        double[] wave = new double[n];
        Random noise = new Random(11);
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double cutoff = 2800 - 1800 * t;
            double a = Math.min(1, 2 * Math.PI * cutoff / SAMPLE_RATE);
            lp += ((noise.nextDouble() * 2 - 1) - lp) * a;
            double sec = i / SAMPLE_RATE;
            double ring = Math.sin(2 * Math.PI * 5200 * sec) * Math.exp(-sec * 38) * 0.18;
            wave[i] = lp * Math.sin(Math.PI * Math.pow(t, 0.6)) + ring * Math.min(1, t * 20);
        }
        return toPcm(wave, 0.36);
    }

    /** Bloqueio: clangor com corpo grave (o escudo segura o peso do golpe). */
    private static byte[] block() {
        int n = (int) (SAMPLE_RATE * 0.3);
        double[] wave = new double[n];
        double[] partials = {880, 1320, 2210};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < partials.length; k++) {
                v += Math.sin(2 * Math.PI * partials[k] * t) * Math.exp(-t * (9 + k * 6)) / (k + 1);
            }
            double body = Math.sin(2 * Math.PI * (130 - 50 * t) * t) * Math.exp(-t * 22) * 0.9;
            wave[i] = (v + body) * Math.min(1, t * 400);
        }
        return toPcm(wave, 0.5);
    }

    /** Arma pesada: estrondo grave (bumbo caindo), estalo filtrado e lascas espalhadas. */
    private static byte[] heavyImpact() {
        int n = (int) (SAMPLE_RATE * 0.45);
        double[] wave = new double[n];
        Random noise = new Random(71);
        double lp = 0;
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * (58 * (1 + 1.8 * Math.exp(-t * 30))) / SAMPLE_RATE;
            double boom = Math.sin(phase) * Math.exp(-t * 7);
            lp += ((noise.nextDouble() * 2 - 1) - lp) * 0.25;
            double crunch = lp * Math.exp(-t * 26) * 0.9;
            double debris = t > 0.05 && noise.nextDouble() < 0.004 ? (noise.nextDouble() * 2 - 1) * Math.exp(-t * 6) : 0;
            wave[i] = boom + crunch + debris * 0.8;
        }
        return toPcm(wave, 0.62);
    }

    /** Perfuração: estalo agudo e rasgo curto descendo. */
    private static byte[] pierce() {
        int n = (int) (SAMPLE_RATE * 0.18);
        double[] wave = new double[n];
        Random noise = new Random(73);
        double hp = 0;
        double prev = 0;
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double x = noise.nextDouble() * 2 - 1;
            hp = 0.85 * (hp + x - prev);
            prev = x;
            double click = hp * Math.exp(-t * 160);
            phase += 2 * Math.PI * (620 - 420 * t / 0.18) / SAMPLE_RATE;
            double tear = Math.sin(phase) * Math.exp(-t * 24) * 0.6;
            wave[i] = click + tear;
        }
        return toPcm(wave, 0.42);
    }

    /** Rosnado: ruído grave modulado com fundamental vibrando. */
    private static byte[] growl() {
        int n = (int) (SAMPLE_RATE * 0.42);
        double[] wave = new double[n];
        Random noise = new Random(79);
        double lp = 0;
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            lp += ((noise.nextDouble() * 2 - 1) - lp) * 0.05;
            phase += 2 * Math.PI * (85 + 12 * Math.sin(2 * Math.PI * 23 * t)) / SAMPLE_RATE;
            double env = Math.sin(Math.PI * t / 0.42);
            wave[i] = (lp * 2.2 + Math.sin(phase) * 0.5 * (0.6 + 0.4 * Math.sin(2 * Math.PI * 31 * t))) * env;
        }
        return toPcm(wave, 0.34);
    }

    /** Ossos: estalos secos em sequência irregular. */
    private static byte[] rattle() {
        int n = (int) (SAMPLE_RATE * 0.3);
        double[] wave = new double[n];
        Random random = new Random(83);
        double[] at = {0, 0.04, 0.07, 0.12, 0.16, 0.21};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < at.length; k++) {
                double ct = t - at[k];
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * (900 + k * 140) * ct) * Math.exp(-ct * 120);
                }
            }
            wave[i] = v + (random.nextDouble() * 2 - 1) * 0.05 * Math.exp(-t * 10);
        }
        return toPcm(wave, 0.3);
    }

    /** Quitina: estalidos agudos e rápidos. */
    private static byte[] chitter() {
        int n = (int) (SAMPLE_RATE * 0.26);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double gate = (t * 38) % 1 < 0.35 ? 1 : 0;
            wave[i] = Math.sin(2 * Math.PI * (3300 + 500 * Math.sin(t * 40)) * t) * gate * Math.exp(-t * 6);
        }
        return toPcm(wave, 0.24);
    }

    /** Slime: chapinhar grave com afinação torta. */
    private static byte[] squelch() {
        int n = (int) (SAMPLE_RATE * 0.3);
        double[] wave = new double[n];
        Random noise = new Random(89);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * (140 + 90 * Math.sin(2 * Math.PI * 9 * t)) / SAMPLE_RATE;
            wave[i] = Math.sin(phase) * Math.exp(-t * 9) + (noise.nextDouble() * 2 - 1) * 0.15 * Math.exp(-t * 30);
        }
        return toPcm(wave, 0.32);
    }

    /** Autômato: servo zunindo (quadrada filtrada subindo) e chiado curto. */
    private static byte[] servo() {
        int n = (int) (SAMPLE_RATE * 0.35);
        double[] wave = new double[n];
        Random noise = new Random(97);
        double lp = 0;
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += (220 + 140 * t / 0.35) / SAMPLE_RATE;
            double sq = (phase % 1) < 0.5 ? 1 : -1;
            lp += (sq - lp) * 0.12;
            double hiss = (noise.nextDouble() * 2 - 1) * 0.25 * Math.max(0, t - 0.2) / 0.15;
            wave[i] = (lp * 0.6 + hiss) * Math.sin(Math.PI * t / 0.35);
        }
        return toPcm(wave, 0.3);
    }

    /** Fúria: serra grave subindo, com chiado. */
    private static byte[] fury() {
        int n = (int) (SAMPLE_RATE * 0.5);
        double[] wave = new double[n];
        Random noise = new Random(101);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += (110 * Math.pow(2, t / 0.5)) / SAMPLE_RATE;
            double saw = 2 * (phase % 1) - 1;
            double drive = Math.tanh(saw * 2.5);
            wave[i] = (drive * 0.7 + (noise.nextDouble() * 2 - 1) * 0.2) * Math.min(1, t * 30) * Math.exp(-Math.max(0, t - 0.3) * 8);
        }
        return toPcm(wave, 0.38);
    }

    /** Reflexo: sino FM claro. */
    private static byte[] reflex() {
        int n = (int) (SAMPLE_RATE * 0.7);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double mod = Math.sin(2 * Math.PI * 988 * 3.5 * t) * 2.5 * Math.exp(-t * 5);
            wave[i] = Math.sin(2 * Math.PI * 988 * t + mod) * Math.exp(-t * 4.5) * Math.min(1, t * 300);
        }
        return toPcm(wave, 0.34);
    }

    /** Fortaleza: gongo grave de parciais inarmônicas. */
    private static byte[] fortress() {
        int n = (int) (SAMPLE_RATE * 0.9);
        double[] wave = new double[n];
        double[] ratios = {1, 1.47, 2.09, 2.56};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < ratios.length; k++) {
                v += Math.sin(2 * Math.PI * 98 * ratios[k] * t) * Math.exp(-t * (2.5 + k * 1.5)) / (k + 1);
            }
            wave[i] = v * Math.min(1, t * 120);
        }
        return toPcm(wave, 0.42);
    }

    /** Combinação: acorde (fundamental, quinta, oitava) que cresce, com brilho agudo. */
    private static byte[] release() {
        int n = (int) (SAMPLE_RATE * 0.8);
        double[] wave = new double[n];
        double[] notes = {220, 330, 440, 660};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.min(1, t / 0.25) * Math.exp(-Math.max(0, t - 0.3) * 5);
            double v = 0;
            for (double f : notes) {
                v += Math.sin(2 * Math.PI * f * t) * 0.25;
            }
            v += Math.sin(2 * Math.PI * 1760 * t) * 0.12 * Math.exp(-t * 6);
            wave[i] = v * env;
        }
        return toPcm(wave, 0.42);
    }

    /** Prensa: clangor, golpe grave e chiado do pistão. */
    private static byte[] press() {
        int n = (int) (SAMPLE_RATE * 0.6);
        double[] wave = new double[n];
        Random noise = new Random(103);
        double hp = 0;
        double prev = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double clank = (Math.sin(2 * Math.PI * 300 * t) + 0.6 * Math.sin(2 * Math.PI * 740 * t)
                    + 0.4 * Math.sin(2 * Math.PI * 1250 * t)) * Math.exp(-t * 14);
            double slam = Math.sin(2 * Math.PI * (52 * (1 + Math.exp(-t * 25))) * t) * Math.exp(-t * 8);
            double x = noise.nextDouble() * 2 - 1;
            hp = 0.9 * (hp + x - prev);
            prev = x;
            double hiss = t > 0.18 ? hp * 0.25 * Math.exp(-(t - 0.18) * 6) : 0;
            wave[i] = clank * 0.5 + slam + hiss;
        }
        return toPcm(wave, 0.6);
    }

    /** Vapor: chiado agudo com entrada rápida. */
    private static byte[] steam() {
        int n = (int) (SAMPLE_RATE * 0.7);
        double[] wave = new double[n];
        Random noise = new Random(107);
        double hp = 0;
        double prev = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double x = noise.nextDouble() * 2 - 1;
            hp = 0.95 * (hp + x - prev);
            prev = x;
            wave[i] = hp * Math.min(1, t * 25) * Math.exp(-t * 3.5);
        }
        return toPcm(wave, 0.28);
    }

    /** Cristal brotando: tilintar vítreo com estalos. */
    private static byte[] caveCrystal() {
        int n = (int) (SAMPLE_RATE * 0.4);
        double[] wave = new double[n];
        Random random = new Random(109);
        double[] notes = {2093, 2637, 3322, 3951};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < notes.length; k++) {
                double ct = t - k * 0.025;
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * notes[k] * ct) * Math.exp(-ct * 14) * 0.3;
                }
            }
            double crackle = random.nextDouble() < 0.01 ? (random.nextDouble() * 2 - 1) * 0.6 * Math.exp(-t * 8) : 0;
            wave[i] = v + crackle;
        }
        return toPcm(wave, 0.3);
    }

    /** Axioma — varredura: FM descendo com tiques regulares (um por coluna da varredura). */
    private static byte[] axiomaSweep() {
        int n = (int) (SAMPLE_RATE * 1.2);
        double[] wave = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double f = 1200 * Math.pow(0.25, t / 1.2);
            phase += 2 * Math.PI * f / SAMPLE_RATE;
            double fm = Math.sin(phase + Math.sin(phase * 1.5) * 1.8);
            double tick = (t * 12.5) % 1 < 0.06 ? Math.sin(2 * Math.PI * 2400 * t) * 0.5 : 0;
            wave[i] = (fm * 0.6 + tick) * Math.min(1, t * 40) * Math.min(1, (1.2 - t) * 6);
        }
        return toPcm(wave, 0.5);
    }

    /** Axioma — Síntese: acorde dissonante com modulação em anel. */
    private static byte[] axiomaSynth() {
        int n = (int) (SAMPLE_RATE * 1.0);
        double[] wave = new double[n];
        double[] notes = {196, 277.2, 415.3};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (double f : notes) {
                v += Math.sin(2 * Math.PI * f * t);
            }
            double ring = Math.sin(2 * Math.PI * 61 * t);
            wave[i] = v * (0.6 + 0.4 * ring) * Math.min(1, t * 10) * Math.exp(-Math.max(0, t - 0.4) * 4);
        }
        return toPcm(wave, 0.45);
    }

    /** Ar cortado: ruído com filtro que varre do agudo ao grave. */
    private static byte[] whoosh(double seconds, double fromHz, double toHz, double volume, long seed) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        Random noise = new Random(seed);
        double lp = 0;
        double hp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double cutoff = fromHz + (toHz - fromHz) * t;
            double a = Math.min(1, 2 * Math.PI * cutoff / SAMPLE_RATE);
            double x = noise.nextDouble() * 2 - 1;
            lp += (x - lp) * a;
            hp = lp - hp * 0.2;
            wave[i] = hp * Math.sin(Math.PI * Math.pow(t, 0.6));
        }
        return toPcm(wave, volume);
    }

    /** Baque abafado: seno grave caindo e um toque de ruído. */
    private static byte[] thud(double seconds, double hz, double volume, long seed) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        Random noise = new Random(seed);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * hz * (1 - 0.5 * t / seconds) / SAMPLE_RATE;
            wave[i] = Math.sin(phase) * Math.exp(-t * 26) + (noise.nextDouble() * 2 - 1) * Math.exp(-t * 90) * 0.4;
        }
        return toPcm(wave, volume);
    }

    /** Clangor: parciais inarmônicas com decaimento rápido. */
    private static byte[] metal(double seconds, double[] partials, double volume) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < partials.length; k++) {
                v += Math.sin(2 * Math.PI * partials[k] * t) * Math.exp(-t * (9 + k * 6)) / (k + 1);
            }
            wave[i] = v * Math.min(1, t * 400);
        }
        return toPcm(wave, volume);
    }

    private static byte[] chain() {
        int n = (int) (SAMPLE_RATE * 0.3);
        double[] wave = new double[n];
        Random random = new Random(29);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < 6; k++) {
                double ct = t - k * 0.045;
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * (2200 + k * 170) * ct) * Math.exp(-ct * 60) * 0.5;
                }
            }
            wave[i] = v + (random.nextDouble() * 2 - 1) * 0.08 * Math.sin(Math.PI * t / 0.3);
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] crossbow() {
        int n = (int) (SAMPLE_RATE * 0.25);
        double[] wave = new double[n];
        Random noise = new Random(41);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double twang = Math.sin(2 * Math.PI * (330 - 120 * t) * t) * Math.exp(-t * 14);
            double snap = (noise.nextDouble() * 2 - 1) * Math.exp(-t * 120);
            wave[i] = twang * 0.7 + snap * 0.5;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] rising() {
        int n = (int) (SAMPLE_RATE * 0.35);
        double[] wave = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * (880 + 900 * t) / SAMPLE_RATE;
            wave[i] = Math.sin(phase) * Math.exp(-t * 7) * Math.min(1, t * 200);
        }
        return toPcm(wave, 0.3);
    }

    private static byte[] keeperPhase() {
        int n = (int) (SAMPLE_RATE * 1.2);
        double[] wave = new double[n];
        Random noise = new Random(7);
        double rumblePhase = 0;
        double tonePhase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double rumbleEnv = Math.exp(-t * 3.0) * Math.min(1, t * 40);
            rumblePhase += 2 * Math.PI * (52 - 12 * t) / SAMPLE_RATE;
            double rumble = (Math.sin(rumblePhase) + 0.35 * Math.sin(rumblePhase * 2.01)) * 0.55
                    + (noise.nextDouble() * 2 - 1) * 0.12;
            double toneFreq = 240 * Math.pow(0.5, t / 0.9) * (1 + 0.012 * Math.sin(t * 2 * Math.PI * 6));
            tonePhase += 2 * Math.PI * toneFreq / SAMPLE_RATE;
            double toneEnv = Math.exp(-t * 2.2) * Math.min(1, t * 20);
            double tone = Math.signum(Math.sin(tonePhase)) * 0.12 + Math.sin(tonePhase) * 0.25;
            double chimeEnv = t > 0.05 ? Math.exp(-(t - 0.05) * 4.5) : 0;
            double chime = (Math.sin(2 * Math.PI * 659 * t) + 0.6 * Math.sin(2 * Math.PI * 987 * t)) * 0.14;
            wave[i] = rumble * rumbleEnv + tone * toneEnv + chime * chimeEnv;
        }
        return toPcm(wave, 0.8);
    }

    /** Quebra de postura (1.4.1): estalo, baque grave e estilhaços vítreos espalhados (a guarda "se parte"). */
    private static byte[] postureBreak() {
        int n = (int) (SAMPLE_RATE * 0.55);
        double[] wave = new double[n];
        Random noise = new Random(31);
        double[] shardAt = new double[9];
        double[] shardHz = new double[9];
        for (int k = 0; k < shardAt.length; k++) {
            shardAt[k] = 0.02 + noise.nextDouble() * 0.3;
            shardHz[k] = 2200 + noise.nextDouble() * 3600;
        }
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double crack = noise.nextDouble() * 2 - 1;
            double thump = Math.sin(2 * Math.PI * (110 - 60 * t) * t);
            double shards = 0;
            for (int k = 0; k < shardAt.length; k++) {
                double st = t - shardAt[k];
                if (st > 0) {
                    shards += Math.sin(2 * Math.PI * shardHz[k] * st) * Math.exp(-st * 40) * 0.25;
                }
            }
            wave[i] = (crack * Math.exp(-t * 30) * 0.7 + thump * Math.exp(-t * 7)) * 0.6 + shards;
        }
        return toPcm(wave, 0.72);
    }

    private static byte[] levelUp() {
        int n = (int) (SAMPLE_RATE * 0.7);
        double[] wave = new double[n];
        double[] notes = {523.25, 659.25, 783.99, 1046.50};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < notes.length; k++) {
                double tk = t - k * 0.09;
                if (tk > 0) {
                    v += Math.sin(2 * Math.PI * notes[k] * tk) * Math.exp(-tk * 5) * Math.min(1, tk * 120);
                }
            }
            wave[i] = v * 0.35;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] notice() {
        int n = (int) (SAMPLE_RATE * 0.42);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double first = t < 0.16 ? Math.sin(2 * Math.PI * 523.25 * t) * Math.exp(-t * 14) : 0;
            double t2 = t - 0.14;
            double second = t2 > 0 ? Math.sin(2 * Math.PI * 783.99 * t2) * Math.exp(-t2 * 9) * Math.min(1, t2 * 80) : 0;
            wave[i] = (first + second) * 0.5;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] sanctuaryTheme() {
        int n = (int) (SAMPLE_RATE * 6.0);
        double[] wave = new double[n];
        double[] pad = {220.00, 261.63, 329.63};          // Lá menor
        double[] arp = {440.00, 523.25, 659.25, 587.33, 523.25, 493.88, 440.00};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.min(1, t / 1.5) * Math.min(1, (6.0 - t) / 2.0);
            double v = 0;
            for (double f : pad) {
                v += Math.sin(2 * Math.PI * f * t) * 0.22 + Math.sin(2 * Math.PI * f * 2.003 * t) * 0.04;
            }
            int note = (int) (t / 0.6);
            if (note < arp.length) {
                double nt = t - note * 0.6;
                v += Math.sin(2 * Math.PI * arp[note] * t) * Math.exp(-nt * 3.5) * 0.35;
            }
            wave[i] = v * env;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] forge() {
        int n = (int) (SAMPLE_RATE * 0.9);
        double[] wave = new double[n];
        double[] partials = {820, 1340, 2110, 2950};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (double hit : new double[]{0, 0.38}) {
                double ht = t - hit;
                if (ht < 0) {
                    continue;
                }
                for (int k = 0; k < partials.length; k++) {
                    v += Math.sin(2 * Math.PI * partials[k] * ht) * Math.exp(-ht * (6 + k * 3)) / (k + 1);
                }
            }
            wave[i] = v;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] cauldron() {
        int n = (int) (SAMPLE_RATE * 0.9);
        double[] wave = new double[n];
        Random random = new Random(3);
        double[] starts = new double[7];
        double[] freqs = new double[7];
        for (int k = 0; k < starts.length; k++) {
            starts[k] = random.nextDouble() * 0.6;
            freqs[k] = 180 + random.nextDouble() * 220;
        }
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < starts.length; k++) {
                double bt = t - starts[k];
                if (bt > 0 && bt < 0.09) {
                    v += Math.sin(2 * Math.PI * freqs[k] * (1 + bt * 9) * bt) * Math.sin(Math.PI * bt / 0.09);
                }
            }
            double clink = t > 0.62 ? Math.sin(2 * Math.PI * 2637 * t) * Math.exp(-(t - 0.62) * 18) * 0.5 : 0;
            wave[i] = v * 0.6 + clink;
        }
        return toPcm(wave, 0.4);
    }

    private static byte[] crystals() {
        int n = (int) (SAMPLE_RATE * 1.1);
        double[] wave = new double[n];
        double[] notes = {1318.5, 1567.98, 1975.53};
        Random random = new Random(11);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < notes.length; k++) {
                double nt = t - k * 0.11;
                if (nt > 0) {
                    v += Math.sin(2 * Math.PI * notes[k] * nt) * Math.exp(-nt * 4) * 0.4;
                }
            }
            double page = t > 0.5 && t < 0.75 ? (random.nextDouble() * 2 - 1) * 0.12 * Math.sin(Math.PI * (t - 0.5) / 0.25)
                    : 0;
            wave[i] = v + page;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] coins() {
        int n = (int) (SAMPLE_RATE * 0.45);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (double[] c : new double[][]{{0, 2093}, {0.07, 2637}, {0.15, 3136}}) {
                double ct = t - c[0];
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * c[1] * ct) * Math.exp(-ct * 22);
                }
            }
            wave[i] = v;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] komodo() {
        int n = (int) (SAMPLE_RATE * 0.6);
        double[] wave = new double[n];
        Random random = new Random(5);
        double low = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            low += ((random.nextDouble() * 2 - 1) - low) * 0.08; // ruído filtrado: sopro grave
            wave[i] = low * Math.sin(Math.PI * t / 0.6) + Math.sin(2 * Math.PI * 70 * t) * 0.05 * Math.sin(Math.PI * t / 0.6);
        }
        return toPcm(wave, 0.3);
    }

    /** Normaliza para o volume pedido, com entrada e saída suaves (sem estalos). */
    private static byte[] toPcm(double[] wave, double volume) {
        double peak = 1e-9;
        for (double v : wave) {
            peak = Math.max(peak, Math.abs(v));
        }
        int fade = (int) (SAMPLE_RATE * 0.01);
        byte[] out = new byte[wave.length * 2];
        for (int i = 0; i < wave.length; i++) {
            double edge = Math.min(1, Math.min(i, wave.length - 1 - i) / (double) fade);
            int value = (int) Math.round(wave[i] / peak * volume * edge * Short.MAX_VALUE);
            out[i * 2] = (byte) value;
            out[i * 2 + 1] = (byte) (value >> 8);
        }
        return out;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getRequested() {
        return requested;
    }

    public int getPlayed() {
        return played.get();
    }

    public int getDispatched() {
        return dispatched;
    }
}
