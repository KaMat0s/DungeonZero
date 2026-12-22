package dungeonzero.ai;

import java.util.EnumSet;
import java.util.Set;

/**
 * Mensagens ocasionais sobre o aprendizado da masmorra. Limita a frequência para não poluir a tela:
 * no máximo uma mensagem a cada {@link #GLOBAL_INTERVAL} segundos e cada tipo uma vez por andar.
 * A mensagem de fase do Guardião ignora o limite (é um marco do combate).
 */
public final class AINotices {

    /** Intervalo mínimo entre mensagens comuns (segundos de partida). */
    public static final double GLOBAL_INTERVAL = 18.0;

    /** Tipos de mensagem e seus textos. */
    public enum Notice {
        LEARNING("A MASMORRA ESTÁ APRENDENDO"),
        OBSERVED("SEUS MOVIMENTOS FORAM OBSERVADOS"),
        PATTERN("O INIMIGO RECONHECEU SEU PADRÃO"),
        KEEPER("O GUARDIÃO ESTÁ SE ADAPTANDO"),
        BOSS("O CHEFE MUDA DE FASE"),
        MECHANIC("O CHEFE MUDA DE TÁTICA"),
        CHANGE("MUDE SUA ESTRATÉGIA");

        private final String text;

        Notice(String text) {
            this.text = text;
        }

        public String getText() {
            return text;
        }
    }

    /** Destino das mensagens (faixa na tela). */
    @FunctionalInterface
    public interface Sink {
        void show(Notice notice, String subtitle);
    }

    private final Set<Notice> shownThisFloor = EnumSet.noneOf(Notice.class);
    private double lastShown = Double.NEGATIVE_INFINITY;
    private Sink sink;
    private int shownCount;

    public void setSink(Sink sink) {
        this.sink = sink;
    }

    /**
     * Tenta mostrar uma mensagem.
     *
     * @return verdadeiro se ela foi mostrada
     */
    public boolean request(Notice notice, String subtitle, double now) {
        boolean bypass = notice == Notice.KEEPER || notice == Notice.BOSS || notice == Notice.MECHANIC;
        if (!bypass && (shownThisFloor.contains(notice) || now - lastShown < GLOBAL_INTERVAL)) {
            return false;
        }
        shownThisFloor.add(notice);
        lastShown = now;
        shownCount++;
        if (sink != null) {
            sink.show(notice, subtitle);
        }
        return true;
    }

    /** Novo andar: cada tipo pode voltar a aparecer uma vez. */
    public void newFloor() {
        shownThisFloor.clear();
    }

    public void reset() {
        shownThisFloor.clear();
        lastShown = Double.NEGATIVE_INFINITY;
        shownCount = 0;
    }

    public int getShownCount() {
        return shownCount;
    }

    public boolean wasShownThisFloor(Notice notice) {
        return shownThisFloor.contains(notice);
    }
}
