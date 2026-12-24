package dungeonzero.systems;

import java.util.ArrayList;
import java.util.List;

/**
 * Legendas dos sons importantes (1.4, acessibilidade): quem joga sem som, ou não ouve bem, vê na tela o aviso que o
 * som daria — rugido do chefe, aprendizado da masmorra, quebra de postura, bloqueio e esquiva perfeitos. Só texto
 * curto, no canto inferior, com o mesmo tempo de vida de uma mensagem; nada no centro da tela.
 */
public final class SoundCaptions {

    public static final double SECONDS = 2.2;
    public static final int MAX = 3;

    /** Uma legenda e o tempo que falta. */
    public record Caption(String text, double remaining) {
    }

    private final List<Caption> captions = new ArrayList<>();
    private boolean enabled;

    public void setEnabled(boolean on) {
        enabled = on;
        if (!on) {
            captions.clear();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Texto da legenda do som, ou null (sons sem legenda: golpes e acertos comuns). */
    public static String textFor(SoundSystem.Sound sound) {
        return switch (sound) {
            case KEEPER_PHASE -> "Rugido do Guardião";
            case AI_NOTICE -> "A masmorra aprendeu algo";
            case POSTURE_BREAK -> "Postura quebrada";
            case LEVEL_UP -> "Subiu de nível";
            case PERFECT_BLOCK -> "Bloqueio perfeito";
            case PERFECT_DODGE -> "Esquiva perfeita";
            case BLOCK -> "Golpe bloqueado";
            case RESONANCE_RED -> "Fúria despertada";
            case RESONANCE_BLUE -> "Reflexo despertado";
            case RESONANCE_GRAY -> "Fortaleza despertada";
            case RESONANCE_RELEASE -> "Ressonância liberada";
            case FOUNDRY_PRESS -> "Prensa descendo";
            case AXIOMA_SWEEP -> "Varredura do Axioma";
            case AXIOMA_SYNTH -> "Síntese do Axioma";
            default -> null;
        };
    }

    public void onSound(SoundSystem.Sound sound) {
        String text = textFor(sound);
        if (!enabled || text == null) {
            return;
        }
        captions.removeIf(c -> c.text().equals(text));
        captions.add(new Caption(text, SECONDS));
        while (captions.size() > MAX) {
            captions.remove(0);
        }
    }

    public void update(double dt) {
        if (captions.isEmpty()) {
            return;
        }
        captions.replaceAll(c -> new Caption(c.text(), c.remaining() - dt));
        captions.removeIf(c -> c.remaining() <= 0);
    }

    public List<Caption> getCaptions() {
        return List.copyOf(captions);
    }
}
