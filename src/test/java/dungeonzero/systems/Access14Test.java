package dungeonzero.systems;

import dungeonzero.systems.gamepad.PadState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AC01–AC08 (1.4): mixer de efeitos (prioridade, limitador, variação), legendas de sons, opções novas gravadas,
 * leitura do XInput (conversão pura, sem hardware) e dicas com os botões do controle.
 */
class Access14Test {

    private static float[] tone(int n, float amp) {
        float[] d = new float[n];
        for (int i = 0; i < n; i++) {
            d[i] = (float) (Math.sin(i * 0.05) * amp);
        }
        return d;
    }

    @Test
    @DisplayName("AC01 — Mixer: soma várias vozes sem passar de ±1 (limitador suave) e em estéreo")
    void limiter() {
        SfxMixer m = new SfxMixer();
        for (int i = 0; i < 8; i++) {
            m.submit(tone(4000, 0.9f), 1.0, i % 2 == 0 ? -0.8 : 0.8, 1.0, SfxMixer.LOW);
        }
        float[] l = new float[512];
        float[] r = new float[512];
        m.mix(l, r, 512);
        assertEquals(8, m.getActive());
        assertTrue(m.getPeak() < 1.0f, "pico " + m.getPeak());
        assertTrue(m.getPeak() > 0.7f, "soma alta passou pelo limitador");
        float maxL = 0;
        for (float v : l) {
            maxL = Math.max(maxL, Math.abs(v));
        }
        assertTrue(maxL > 0, "canal esquerdo com som");
        assertEquals(0.7f, SfxMixer.soft(0.7f), 1e-6);
        assertTrue(SfxMixer.soft(5f) < 1f);
    }

    @Test
    @DisplayName("AC02 — Mixer cheio: aviso toma o lugar de um golpe; golpe não toma o lugar de aviso")
    void priority() {
        SfxMixer m = new SfxMixer();
        for (int i = 0; i < SfxMixer.MAX_VOICES; i++) {
            m.submit(tone(44_100, 0.1f), 1.0, 0, 1.0, SfxMixer.HIGH);
        }
        float[] l = new float[64];
        float[] r = new float[64];
        m.mix(l, r, 64);
        m.submit(tone(44_100, 0.1f), 1.0, 0, 1.0, SfxMixer.LOW);
        m.mix(l, r, 64);
        assertEquals(1, m.getDropped(), "golpe descartado com todos os avisos tocando");
        SfxMixer m2 = new SfxMixer();
        for (int i = 0; i < SfxMixer.MAX_VOICES; i++) {
            m2.submit(tone(44_100, 0.1f), 1.0, 0, 1.0, SfxMixer.LOW);
        }
        m2.mix(l, r, 64);
        m2.submit(tone(44_100, 0.1f), 1.0, 0, 1.0, SfxMixer.HIGH);
        m2.mix(l, r, 64);
        assertEquals(1, m2.getStolen(), "aviso roubou a vez de um golpe");
        assertEquals(SfxMixer.HIGH, SoundSystem.priorityOf(SoundSystem.Sound.KEEPER_PHASE));
        assertEquals(SfxMixer.LOW, SoundSystem.priorityOf(SoundSystem.Sound.SWING_BLADE));
    }

    @Test
    @DisplayName("AC03 — Efeitos sintetizados em 44,1 kHz (não reamostrados): energia acima de 11 kHz nos chiados")
    void sampleRate() {
        assertEquals(44_100f, SoundSystem.SAMPLE_RATE);
        byte[] pcm = SoundSystem.synthesize(SoundSystem.Sound.SWING_THRUST);
        // diferença entre amostras vizinhas: com conteúdo acima de 11 kHz ela é grande em relação ao sinal
        double diff = 0;
        double sum = 0;
        short prev = 0;
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            short s = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
            diff += Math.abs(s - prev);
            sum += Math.abs(s);
            prev = s;
        }
        assertTrue(diff / sum > 0.3, "conteúdo agudo real: " + diff / sum);
    }

    @Test
    @DisplayName("AC04 — Legendas: só sons importantes, no máximo 3, somem sozinhas; desligadas, nada")
    void captions() {
        SoundCaptions c = new SoundCaptions();
        c.onSound(SoundSystem.Sound.KEEPER_PHASE);
        assertTrue(c.getCaptions().isEmpty(), "desligadas");
        c.setEnabled(true);
        c.onSound(SoundSystem.Sound.SWING_BLADE);
        assertTrue(c.getCaptions().isEmpty(), "golpe comum não tem legenda");
        assertNull(SoundCaptions.textFor(SoundSystem.Sound.HIT_FLESH));
        for (SoundSystem.Sound s : new SoundSystem.Sound[]{SoundSystem.Sound.KEEPER_PHASE, SoundSystem.Sound.AI_NOTICE,
                SoundSystem.Sound.POSTURE_BREAK, SoundSystem.Sound.PERFECT_BLOCK}) {
            c.onSound(s);
        }
        assertEquals(SoundCaptions.MAX, c.getCaptions().size());
        c.update(SoundCaptions.SECONDS + 0.1);
        assertTrue(c.getCaptions().isEmpty());
        SoundSystem sound = new SoundSystem(false);
        sound.setCaptions(c);
        sound.play(SoundSystem.Sound.LEVEL_UP);
        assertEquals("Subiu de nível", c.getCaptions().get(0).text(), "legenda mesmo sem saída de áudio");
    }

    @Test
    @DisplayName("AC05 — Opções novas (ambiente, tamanho do texto, legendas) gravam e voltam")
    void optionsPersist() throws Exception {
        Path dir = Files.createTempDirectory("dz-ac05");
        OptionsStore store = new OptionsStore(dir.resolve("options.properties"));
        GameOptions o = store.load();
        assertEquals(GameOptions.DEFAULT_AMBIENCE, o.getAmbienceVolume());
        assertEquals(0, o.getTextSize());
        assertFalse(o.isSoundCaptions());
        o.setAmbienceVolume(30);
        o.setTextSize(2);
        o.setSoundCaptions(true);
        o.setMasterVolume(50);
        assertTrue(store.save(o));
        GameOptions back = new OptionsStore(dir.resolve("options.properties")).load();
        assertEquals(30, back.getAmbienceVolume());
        assertEquals(15, back.effectiveAmbience());
        assertEquals(2, back.getTextSize());
        assertTrue(back.isSoundCaptions());
        back.setTextSize(9);
        assertEquals(GameOptions.TEXT_SIZES.length - 1, back.getTextSize());
    }

    @Test
    @DisplayName("AC06 — XInput: botões, gatilhos e eixos convertidos (Y do XInput para cima vira Y do jogo para baixo)")
    void xinputDecode() throws Exception {
        java.lang.reflect.Method decode = Class.forName("dungeonzero.systems.gamepad.XInputBackend")
                .getDeclaredMethod("decode", int.class, int.class, int.class, short.class, short.class);
        decode.setAccessible(true);
        PadState s = (PadState) decode.invoke(null, 0x1000 | 0x0100 | 0x0010 | 0x0002, 255, 0, (short) 32767,
                (short) -32768);
        assertTrue(s.has(PadState.Button.A));
        assertTrue(s.has(PadState.Button.LB));
        assertTrue(s.has(PadState.Button.START));
        assertTrue(s.has(PadState.Button.DPAD_DOWN));
        assertFalse(s.has(PadState.Button.B));
        assertEquals(1.0, s.lt(), 1e-9);
        assertEquals(0.0, s.rt(), 1e-9);
        assertEquals(1.0, s.lx(), 1e-4);
        assertEquals(1.0, s.ly(), 1e-4, "analógico para baixo = y positivo no jogo");
    }

    @Test
    @DisplayName("AC07 — Fora do Windows (ou sem XInput) o jogo segue no teclado, sem erro")
    void noGamepadOffWindows() {
        String os = System.getProperty("os.name");
        try {
            System.setProperty("os.name", "Linux");
            assertEquals(dungeonzero.systems.gamepad.GamepadBackend.NONE, dungeonzero.systems.gamepad.Gamepads.detect());
        } finally {
            System.setProperty("os.name", os);
        }
    }

    @Test
    @DisplayName("AC08 — Dicas: com o controle, teclas viram botões; com o teclado, o texto fica igual")
    void prompts() {
        String tip = "ESPAÇO ataca • SHIFT esquiva • Q (segurar) bloqueia • ESC pausa e instruções";
        assertEquals(tip, dungeonzero.ui.ControlPrompts.adapt(tip, false));
        assertEquals("A ataca • B esquiva • LB (segurar) bloqueia • START pausa e instruções",
                dungeonzero.ui.ControlPrompts.adapt(tip, true));
        assertEquals("[X] Corte", dungeonzero.ui.ControlPrompts.adapt("[F] Corte", true));
        assertEquals("[Y] beber", dungeonzero.ui.ControlPrompts.adapt("[R] beber", true));
        assertEquals("Quebra a postura", dungeonzero.ui.ControlPrompts.adapt("Quebra a postura", true));
    }
}
