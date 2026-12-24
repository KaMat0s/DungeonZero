package dungeonzero.systems;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Set;

/**
 * Tutorial contextual do primeiro andar. Cada dica aparece uma única vez por sessão, quando o evento
 * correspondente acontece pela primeira vez, sem pausar o jogo. As dicas ficam em fila para não se sobreporem.
 * As instruções completas ficam na tela de pausa (ESC).
 */
public class TutorialSystem {

    public static final double TIP_SECONDS = 6.5;
    private static final double FADE_SECONDS = 0.5;
    private static final int TUTORIAL_FLOOR = 1;

    /** Dicas na ordem natural de aprendizado. */
    public enum Tip {
        CONTROLS("ESPAÇO ataca  •  SHIFT esquiva  •  Q (segurar) bloqueia  •  ESC pausa e instruções"),
        DODGE("O \"!\" avisa um golpe. Esquive (SHIFT) no instante do golpe: ESQUIVA PERFEITA gera REFLEXO (azul)."),
        FURY("Acerte 3 golpes seguidos, com no máximo 2 s entre eles, para despertar a FÚRIA (vermelha)."),
        FORTRESS("Bloqueie 2 ataques em 5 s para ativar a FORTALEZA (cinza). O bloqueio só protege a frente."),
        COMBINE("Gere uma segunda frequência DIFERENTE em até 8 s: as duas se combinam em uma habilidade."),
        ABILITY("Habilidade preparada! Ative-a com a tecla indicada no painel de Ressonância em até 10 s."),
        ITEMS("Item guardado! [I] abre o inventário para equipar; [R] bebe a poção mais adequada.");

        private final String text;

        Tip(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }
    }

    private final Set<Tip> shown = EnumSet.noneOf(Tip.class);
    private final Deque<Tip> queue = new ArrayDeque<>();
    private Tip current;
    private double remaining;
    private boolean enabled = true;

    /** Solicita uma dica. Só tem efeito no primeiro andar e uma vez por sessão. */
    public void trigger(Tip tip, int floorNumber) {
        if (!enabled || floorNumber != TUTORIAL_FLOOR || shown.contains(tip)) {
            return;
        }
        shown.add(tip);
        queue.add(tip);
    }

    public void update(double deltaSeconds) {
        if (current != null) {
            remaining -= deltaSeconds;
            if (remaining <= 0) {
                current = null;
            }
        }
        if (current == null && !queue.isEmpty()) {
            current = queue.poll();
            remaining = TIP_SECONDS;
        }
    }

    /** Nova partida: descarta dicas pendentes (as já vistas não se repetem na mesma sessão). */
    public void resetForNewGame() {
        queue.clear();
        current = null;
        remaining = 0;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            resetForNewGame();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Até este andar as dicas fixas do HUD (teclas, "combine 2 frequências") aparecem (1.4.2). */
    public static final int HINT_LAST_FLOOR = 3;

    /**
     * Dicas fixas do HUD (1.4.2): só com as dicas ligadas e nos primeiros andares — depois o espaço volta para a
     * arena. A informação (poções, itens, habilidade pronta) continua; some só o lembrete das teclas.
     */
    public boolean showsHints(int floorNumber) {
        return enabled && floorNumber <= HINT_LAST_FLOOR;
    }

    /** Novo andar (1.4.2): as dicas são do primeiro andar; nada que estava na fila atravessa a escada. */
    public void floorChanged(int floorNumber) {
        if (floorNumber != TUTORIAL_FLOOR) {
            queue.clear();
            current = null;
            remaining = 0;
        }
    }

    public boolean wasShown(Tip tip) {
        return shown.contains(tip);
    }

    /** Dica em exibição, ou null. */
    public Tip getCurrent() {
        return current;
    }

    public double getAlpha() {
        if (current == null) {
            return 0;
        }
        double elapsed = TIP_SECONDS - remaining;
        return Math.min(1, Math.min(elapsed / FADE_SECONDS, remaining / FADE_SECONDS));
    }
}
