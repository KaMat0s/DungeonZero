package dungeonzero.combat;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Ecos de Combate — sistema compartilhado pelo Espelho de Mercúrio e por Axioma.
 * <p>
 * Registra uma sequência curta de ações <b>já concluídas</b> pelo jogador (golpe, esquiva, bloqueio) observando o
 * estado do personagem a cada quadro, e as transforma em ecos: golpes anunciados no chão, no mesmo lugar e na mesma
 * ordem em que aconteceram. Regras:
 * <ul>
 *   <li>Só o passado: nenhuma ação com menos de {@link #MIN_AGE} s entra num eco; nada lê a entrada atual ou futura.</li>
 *   <li>Atraso e aviso: cada eco aparece no chão pelo menos {@link #MIN_WARNING} s antes de ferir.</li>
 *   <li>Frequência limitada: no máximo um eco a cada {@link #MIN_INTERVAL} s na sala, para todos os inimigos juntos,
 *       e no máximo {@link #MAX_HAZARDS} áreas por eco.</li>
 *   <li>Força própria: o dano vem de quem reproduz (Espelho ou Axioma), nunca do ataque, itens ou atributos do
 *       jogador.</li>
 * </ul>
 */
public final class CombatEchoSystem {

    public enum Kind { ATTACK, DODGE, BLOCK }

    /** Ação concluída: (x, y) é o ponto da ação; (x2, y2) o fim da trajetória da esquiva. */
    public record Action(Kind kind, double time, double x, double y, double x2, double y2) {
    }

    public static final int MAX_ACTIONS = 6;
    public static final double MIN_AGE = 0.8;
    public static final double MAX_AGE = 8.0;
    public static final double MIN_INTERVAL = 2.5;
    public static final double MIN_WARNING = 0.7;
    public static final double STEP = 0.25;
    public static final int MAX_HAZARDS = 5;
    public static final double ATTACK_RADIUS = 26;
    public static final double DODGE_RADIUS = 18;
    public static final double BLOCK_RADIUS = 34;

    private final Deque<Action> recent = new ArrayDeque<>();
    private boolean wasAttacking;
    private boolean wasDodging;
    private boolean wasBlocking;
    private double dodgeX;
    private double dodgeY;
    private double lastEcho = Double.NEGATIVE_INFINITY;
    private int echoes;
    private int hazards;

    /** Observa o estado do jogador e registra as ações que acabaram de começar ou terminar. */
    public void observe(Player player, double time) {
        if (player == null || !player.isAlive()) {
            return;
        }
        boolean attacking = player.isAttacking();
        boolean dodging = player.isDodging();
        boolean blocking = player.isBlocking();
        if (attacking && !wasAttacking) {
            Direction d = player.getFacing();
            record(new Action(Kind.ATTACK, time, player.getCenterX() + d.getDx() * 22,
                    player.getCenterY() + d.getDy() * 22, 0, 0));
        }
        if (dodging && !wasDodging) {
            dodgeX = player.getCenterX();
            dodgeY = player.getCenterY();
        }
        if (!dodging && wasDodging) {
            record(new Action(Kind.DODGE, time, dodgeX, dodgeY, player.getCenterX(), player.getCenterY()));
        }
        if (blocking && !wasBlocking) {
            record(new Action(Kind.BLOCK, time, player.getCenterX(), player.getCenterY(), 0, 0));
        }
        wasAttacking = attacking;
        wasDodging = dodging;
        wasBlocking = blocking;
        while (!recent.isEmpty() && time - recent.peekFirst().time() > MAX_AGE) {
            recent.removeFirst();
        }
    }

    private void record(Action action) {
        recent.addLast(action);
        while (recent.size() > MAX_ACTIONS) {
            recent.removeFirst();
        }
    }

    /** Ações elegíveis para um eco: concluídas há pelo menos {@link #MIN_AGE} s, da mais antiga para a mais nova. */
    public List<Action> recall(double now) {
        List<Action> out = new ArrayList<>();
        for (Action a : recent) {
            double age = now - a.time();
            if (age >= MIN_AGE && age <= MAX_AGE) {
                out.add(a);
            }
        }
        return out;
    }

    /** Há o que reproduzir e o limite de frequência permite. */
    public boolean canEcho(double now) {
        return now - lastEcho >= MIN_INTERVAL && !recall(now).isEmpty();
    }

    /**
     * Reproduz as ações registradas como golpes anunciados, na ordem em que aconteceram.
     *
     * @param damage  dano de cada área (força de quem reproduz)
     * @param warning aviso da primeira área (nunca abaixo de {@link #MIN_WARNING} s); as seguintes vêm em sequência
     * @return áreas criadas (0 se o limite de frequência ou a falta de ações impediu)
     */
    public int replay(Room room, double now, int damage, double warning) {
        if (!canEcho(now)) {
            return 0;
        }
        double w = Math.max(MIN_WARNING, warning);
        int made = 0;
        for (Action a : recall(now)) {
            if (made >= MAX_HAZARDS) {
                break;
            }
            switch (a.kind()) {
                case ATTACK -> {
                    room.getHazards().add(Hazard.echo(a.x(), a.y(), ATTACK_RADIUS, w + made * STEP, damage));
                    made++;
                }
                case BLOCK -> {
                    room.getHazards().add(Hazard.echo(a.x(), a.y(), BLOCK_RADIUS, w + made * STEP, damage));
                    made++;
                }
                case DODGE -> { // a trajetória atravessada: início, meio e fim
                    for (int k = 0; k <= 2 && made < MAX_HAZARDS; k++) {
                        double t = k / 2.0;
                        room.getHazards().add(Hazard.echo(a.x() + (a.x2() - a.x()) * t, a.y() + (a.y2() - a.y()) * t,
                                DODGE_RADIUS, w + made * STEP, damage));
                        made++;
                    }
                }
            }
        }
        if (made > 0) {
            lastEcho = now;
            echoes++;
            hazards += made;
        }
        return made;
    }

    /** Sala nova: esquece as ações (ecos não atravessam portas) e libera o limite de frequência. */
    public void reset() {
        recent.clear();
        wasAttacking = false;
        wasDodging = false;
        wasBlocking = false;
        lastEcho = Double.NEGATIVE_INFINITY;
    }

    public int recordedCount() {
        return recent.size();
    }

    public int getEchoes() {
        return echoes;
    }

    public int getHazards() {
        return hazards;
    }
}
