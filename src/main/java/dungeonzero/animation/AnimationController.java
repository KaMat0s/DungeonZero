package dungeonzero.animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Máquina de estados de animação de um inimigo, atualizada pelo tempo do quadro (delta time) dentro do laço único
 * do jogo: sem threads nem timers próprios.
 *
 * <p>A animação segue a lógica de combate, nunca a adianta: a preparação avança pelo progresso real do golpe
 * ({@link AnimationInput#windupProgress()}), e o clipe de ataque começa no quadro em que a preparação termina, que é
 * o mesmo em que o combate resolve o golpe. Assim o quadro 0 do ataque ({@link AnimationEvent#IMPACT}) é sempre o
 * quadro do dano.</p>
 *
 * <p>Prioridades: morte &gt; desequilíbrio (quebra de postura e depois atordoamento) &gt; preparação &gt; ataque e recuperação em andamento &gt; dano &gt;
 * guarda &gt; corrida &gt; caminhada &gt; repouso. O dano não interrompe preparação nem ataque (o golpe anunciado
 * continua legível); nesses casos o renderizador usa o clarão de dano por cima.</p>
 */
public final class AnimationController {

    /** Fração de |facingY| sobre |facingX| a partir da qual o ataque usa a variante para cima ou para baixo. */
    private static final double VERTICAL_BIAS = 1.2;
    /** Quadro mantido durante a guarda (pico do clipe especial). */
    private static final int GUARD_HOLD_FRAME = 2;

    private final AnimationSet set;
    private final List<AnimationEvent> fired = new ArrayList<>(4);
    private AnimationState state = AnimationState.IDLE;
    private AnimationClip clip;
    private double time;
    private int frame;
    private boolean wasWindingUp;
    private boolean lastWindupFeint;
    private String direction = "";
    /**
     * 1.4.4: habilidade/clipe pedido durante o quadro de impacto de um ataque. Na 1.4.3 o pedido substituía o ataque
     * no mesmo quadro (ex.: Varkos começava a descarga no quadro em que o martelo acertava) e o impacto nunca aparecia
     * na tela; agora o pedido espera o ataque passar do impacto ({@link #IMPACT_HOLD_FRAMES} quadros).
     */
    private String pendingClip;
    /** Quadros do ataque que nunca são cortados por outro clipe: o impacto (0) e o seguimento (1). */
    public static final int IMPACT_HOLD_FRAMES = 2;

    public AnimationController(AnimationSet set) {
        this.set = set;
        this.clip = set.clip(AnimationState.IDLE.clipName());
    }

    /** Avança a animação e decide o estado. Os eventos do quadro ficam em {@link #events()} até a próxima chamada. */
    public void update(double deltaSeconds, AnimationInput in) {
        fired.clear();
        double dt = Math.max(0, deltaSeconds);
        if (pendingClip != null && (!in.alive() || in.staggered())) {
            pendingClip = null;
        }
        boolean strikeReleased = wasWindingUp && !in.windingUp() && !lastWindupFeint && !in.staggered()
                && in.alive();
        boolean feintEnded = wasWindingUp && !in.windingUp() && lastWindupFeint && in.alive();
        wasWindingUp = in.windingUp();
        if (in.windingUp()) {
            lastWindupFeint = in.feint();
        }

        if (!in.alive()) {
            advanceOrEnter(AnimationState.DEATH, "", dt);
        } else if (in.staggered()) {
            // 1.4.1: quebra de postura (tranco, uma vez) e depois o atordoamento em laço
            if (state == AnimationState.POSTURE && !clip.finished(time + dt)) {
                advance(dt);
            } else if (state == AnimationState.POSTURE || state == AnimationState.STAGGER) {
                advanceOrEnter(AnimationState.STAGGER, "", dt);
            } else if (in.postureBroken() && set.has(AnimationState.POSTURE.clipName())) {
                enter(AnimationState.POSTURE, "");
            } else {
                enter(AnimationState.STAGGER, "");
            }
        } else if (in.windingUp()) {
            if (state != AnimationState.WINDUP) {
                pendingClip = null; // um golpe novo vale mais que a habilidade pedida no impacto anterior
                enter(AnimationState.WINDUP, directionOf(in));
            }
            setFrame(clip.frameAtProgress(in.windupProgress()));
        } else if (strikeReleased) {
            enter(AnimationState.ATTACK, direction);
        } else if (feintEnded) {
            enter(AnimationState.RECOVERY, "");
        } else if (state == AnimationState.ATTACK && pendingClip != null && frame >= IMPACT_HOLD_FRAMES - 1
                && (time + dt) >= clip.frameSeconds() * IMPACT_HOLD_FRAMES) {
            String next = pendingClip;
            pendingClip = null;
            if (next.isEmpty() || !set.has(next)) {
                enter(AnimationState.SPECIAL, "");
            } else {
                startClip(next);
            }
        } else if (state == AnimationState.ATTACK && !clip.finished(time + dt)) {
            advance(dt);
        } else if (state == AnimationState.ATTACK) {
            enter(AnimationState.RECOVERY, "");
        } else if (state == AnimationState.RECOVERY && !clip.finished(time + dt)) {
            advance(dt);
        } else if (in.hurt()) {
            enter(AnimationState.HURT, "");
        } else if (state == AnimationState.HURT && !clip.finished(time + dt)) {
            advance(dt);
        } else if (state == AnimationState.SPECIAL && !in.guarding() && !clip.finished(time + dt)) {
            advance(dt); // habilidade tocada uma vez (playSpecial) vai até o fim
        } else if (in.guarding()) {
            if (state != AnimationState.SPECIAL) {
                enter(AnimationState.SPECIAL, "");
            } else if (frame < GUARD_HOLD_FRAME) {
                advance(dt);
            }
        } else if (in.running()) {
            advanceOrEnter(AnimationState.RUN, "", dt * in.gait());
        } else if (in.moving()) {
            advanceOrEnter(AnimationState.WALK, "", dt * in.gait());
        } else {
            advanceOrEnter(AnimationState.IDLE, "", dt);
        }
    }

    /** Toca a habilidade característica uma vez (ex.: pulso do Sentinela, pisão do Golem). */
    public void playSpecial() {
        if (holdingImpact()) {
            pendingClip = "";
            return;
        }
        enter(AnimationState.SPECIAL, "");
    }

    /** O ataque ainda está no impacto ou no seguimento: outro clipe espera (1.4.4). */
    private boolean holdingImpact() {
        return state == AnimationState.ATTACK && time < clip.frameSeconds() * IMPACT_HOLD_FRAMES;
    }

    /**
     * Toca uma vez um clipe nomeado da folha (entrada, transição de fase, vulnerabilidade dos chefes) no lugar do
     * clipe especial; sem esse clipe na folha, toca o especial.
     */
    public void playClip(String name) {
        if (!set.has(name)) {
            playSpecial();
            return;
        }
        if (holdingImpact()) {
            pendingClip = name;
            return;
        }
        startClip(name);
    }

    private void startClip(String name) {
        state = AnimationState.SPECIAL;
        direction = "";
        clip = set.clip(name);
        time = 0;
        frame = -1;
        setFrame(0);
    }

    private void advanceOrEnter(AnimationState target, String dir, double dt) {
        if (state == target) {
            advance(dt);
        } else {
            enter(target, dir);
        }
    }

    private void enter(AnimationState target, String dir) {
        String name = target.clipName() + dir;
        if (!set.has(name)) {
            name = target.clipName();
            dir = "";
        }
        state = target;
        direction = dir;
        clip = set.clip(name);
        time = 0;
        frame = -1;
        setFrame(0);
    }

    private void advance(double dt) {
        time += dt;
        setFrame(clip.frameAt(time));
    }

    /** Muda o quadro disparando os eventos de todos os quadros atravessados (nenhum se perde em quadros longos). */
    private void setFrame(int target) {
        if (target == frame) {
            return;
        }
        if (frame < 0 || target < frame) { // entrada no clipe ou volta do laço
            if (frame >= 0) {
                for (int f = frame + 1; f < clip.frames(); f++) {
                    fire(f);
                }
            }
            for (int f = 0; f <= target; f++) {
                fire(f);
            }
        } else {
            for (int f = frame + 1; f <= target; f++) {
                fire(f);
            }
        }
        frame = target;
    }

    private void fire(int f) {
        AnimationEvent e = clip.eventAt(f);
        if (e != null) {
            fired.add(e);
        }
    }

    private static String directionOf(AnimationInput in) {
        double ax = Math.abs(in.facingX());
        double ay = Math.abs(in.facingY());
        if (ay > ax * VERTICAL_BIAS) {
            return in.facingY() < 0 ? "_up" : "_down";
        }
        return "";
    }

    public AnimationSet getSet() {
        return set;
    }

    public AnimationState getState() {
        return state;
    }

    public AnimationClip getClip() {
        return clip;
    }

    public int getFrame() {
        return frame;
    }

    public double getTime() {
        return time;
    }

    /** Eventos disparados na última atualização (lista somente leitura, reaproveitada a cada quadro). */
    public List<AnimationEvent> events() {
        return Collections.unmodifiableList(fired);
    }
}
