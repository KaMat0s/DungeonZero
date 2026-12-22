package dungeonzero.animation;

import java.util.Map;

/**
 * Um clipe da folha: linha, número de quadros, duração de cada quadro, se repete e eventos por quadro.
 *
 * @param name         nome (ex.: "attack_up")
 * @param row          linha na folha
 * @param frames       quantidade de quadros (colunas usadas)
 * @param frameSeconds duração de cada quadro
 * @param loop         repete ao terminar
 * @param events       evento disparado quando o quadro começa (índice do quadro -> evento)
 */
public record AnimationClip(String name, int row, int frames, double frameSeconds, boolean loop,
                            Map<Integer, AnimationEvent> events) {

    public AnimationClip {
        if (frames <= 0 || frameSeconds <= 0 || row < 0) {
            throw new IllegalArgumentException("Clipe inválido: " + name);
        }
        events = Map.copyOf(events);
    }

    public double duration() {
        return frames * frameSeconds;
    }

    /** Quadro para o tempo dado (repete ou para no último). */
    public int frameAt(double time) {
        int f = (int) Math.floor(Math.max(0, time) / frameSeconds);
        return loop ? f % frames : Math.min(frames - 1, f);
    }

    /** Quadro para um progresso de 0 a 1 (usado na preparação, que segue o tempo real do golpe). */
    public int frameAtProgress(double progress) {
        return Math.max(0, Math.min(frames - 1, (int) Math.floor(progress * frames)));
    }

    public boolean finished(double time) {
        return !loop && time >= duration();
    }

    public AnimationEvent eventAt(int frame) {
        return events.get(frame);
    }
}
