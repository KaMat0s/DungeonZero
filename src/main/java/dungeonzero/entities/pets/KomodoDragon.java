package dungeonzero.entities.pets;

import dungeonzero.entities.Entity;

import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Dragão-de-komodo da Chrys: companheiro decorativo do Ateliê. Não ataca, não pode ser atacado, não é sólido
 * para o jogador (nunca bloqueia passagens) e fica sempre dentro da sua área perto do Ateliê.
 * <p>
 * Máquina de estados simples, atualizada pelo GameLoop: descansa (respirando, piscando, mexendo a cauda),
 * às vezes dorme, passeia pela área, olha para a Chrys, observa o jogador que se aproxima e volta ao tapete.
 */
public class KomodoDragon extends Entity {

    public static final int HITBOX_WIDTH = 64;
    public static final int HITBOX_HEIGHT = 12;
    public static final double WALK_SPEED = 26;
    public static final double WATCH_DISTANCE = 72;
    public static final double WAKE_DISTANCE = 40;
    public static final double REACTION_SECONDS = 1.6;
    public static final double CHRYS_REACTION_SECONDS = 2.2;

    private final Rectangle2D.Double area;
    private final double homeX;
    private final double homeY;
    private final Random random;

    private PetState state = PetState.RESTING;
    private double stateTime;
    private double stateDuration;
    private double targetX;
    private double targetY;
    private boolean facingLeft = true;
    private double clock;
    private int interactions;

    /**
     * @param area  região permitida para a caixa de colisão (px)
     * @param homeX posição de descanso no tapete (canto da caixa de colisão, dentro da área)
     * @param seed  sorteios de comportamento (reprodutível)
     */
    public KomodoDragon(Rectangle2D.Double area, double homeX, double homeY, long seed) {
        super(homeX, homeY, HITBOX_WIDTH, HITBOX_HEIGHT);
        if (!area.contains(homeX, homeY) || !area.contains(homeX + HITBOX_WIDTH, homeY + HITBOX_HEIGHT)) {
            throw new IllegalArgumentException("Posição inicial fora da área do animal");
        }
        this.area = area;
        this.homeX = homeX;
        this.homeY = homeY;
        this.random = new Random(seed);
        this.stateDuration = 3 + random.nextDouble() * 3;
    }

    /** Atualiza sem jogador por perto. */
    @Override
    public void update(double deltaSeconds) {
        update(deltaSeconds, Double.NaN, Double.NaN);
    }

    /**
     * Atualiza o comportamento.
     *
     * @param playerX centro do jogador (px), ou NaN se não houver jogador na sala
     */
    public void update(double deltaSeconds, double playerX, double playerY) {
        clock += deltaSeconds;
        stateTime += deltaSeconds;
        double playerDistance = Double.isNaN(playerX) ? Double.POSITIVE_INFINITY
                : Math.hypot(playerX - getCenterX(), playerY - getCenterY());
        switch (state) {
            case RESTING -> {
                if (playerDistance < WATCH_DISTANCE) {
                    enter(PetState.WATCHING, 0);
                } else if (stateTime >= stateDuration) {
                    chooseNextIdle();
                }
            }
            case SLEEPING -> {
                if (playerDistance < WAKE_DISTANCE) {
                    enter(PetState.WATCHING, 0);
                } else if (stateTime >= stateDuration) {
                    enter(PetState.RESTING, 3 + random.nextDouble() * 4);
                }
            }
            case WATCHING -> {
                if (!Double.isNaN(playerX)) {
                    facingLeft = playerX < getCenterX();
                }
                if (playerDistance > WATCH_DISTANCE * 1.3) {
                    enter(PetState.RESTING, 2 + random.nextDouble() * 3);
                }
            }
            case WALKING, RETURNING -> {
                if (walkTowardTarget(deltaSeconds)) {
                    enter(PetState.RESTING, 3 + random.nextDouble() * 4);
                }
            }
            case REACTING_TO_CHRYS -> {
                if (stateTime >= CHRYS_REACTION_SECONDS) {
                    enter(PetState.RESTING, 3 + random.nextDouble() * 3);
                }
            }
            case REACTING_TO_PLAYER -> {
                if (stateTime >= REACTION_SECONDS) {
                    if (atHome()) {
                        enter(PetState.RESTING, 3);
                    } else {
                        targetX = homeX;
                        targetY = homeY;
                        enter(PetState.RETURNING, 0);
                    }
                }
            }
        }
        clampToArea();
    }

    /** Interação do jogador: curiosidade (língua e cabeça erguida). Sem recompensas. */
    public PetInteraction interact(double playerX) {
        if (state == PetState.REACTING_TO_PLAYER) {
            return new PetInteraction(false);
        }
        facingLeft = playerX < getCenterX();
        enter(PetState.REACTING_TO_PLAYER, REACTION_SECONDS);
        interactions++;
        return new PetInteraction(true);
    }

    private void chooseNextIdle() {
        double roll = random.nextDouble();
        if (!atHome() && roll < 0.5) {
            targetX = homeX;
            targetY = homeY;
            enter(PetState.RETURNING, 0);
        } else if (roll < 0.30) {
            enter(PetState.SLEEPING, 6 + random.nextDouble() * 6);
        } else if (roll < 0.65) {
            targetX = area.x + random.nextDouble() * (area.width - HITBOX_WIDTH);
            targetY = area.y + random.nextDouble() * (area.height - HITBOX_HEIGHT);
            enter(PetState.WALKING, 0);
        } else {
            facingLeft = true; // a Chrys fica à esquerda da área
            enter(PetState.REACTING_TO_CHRYS, CHRYS_REACTION_SECONDS);
        }
    }

    /** Anda até o alvo. Retorna verdadeiro ao chegar. */
    private boolean walkTowardTarget(double dt) {
        double dx = targetX - x;
        double dy = targetY - y;
        double distance = Math.hypot(dx, dy);
        double step = WALK_SPEED * dt;
        if (distance <= step) {
            x = targetX;
            y = targetY;
            return true;
        }
        if (Math.abs(dx) > 0.5) {
            facingLeft = dx < 0;
        }
        x += dx / distance * step;
        y += dy / distance * step;
        return false;
    }

    private void clampToArea() {
        x = Math.max(area.x, Math.min(area.x + area.width - HITBOX_WIDTH, x));
        y = Math.max(area.y, Math.min(area.y + area.height - HITBOX_HEIGHT, y));
    }

    private boolean atHome() {
        return Math.abs(x - homeX) < 1 && Math.abs(y - homeY) < 1;
    }

    private void enter(PetState next, double duration) {
        state = next;
        stateTime = 0;
        stateDuration = duration;
    }

    /**
     * Chave do sprite: caminhada (4 quadros), sono, língua (reações), cabeça erguida (observando) e descanso
     * com respiração, piscadas e cauda.
     */
    public String getSpriteKey() {
        return switch (state) {
            case WALKING, RETURNING -> "komodo_walk_" + ((int) (clock * 6) % 4);
            case SLEEPING -> "komodo_sleep_" + ((int) (clock / 1.2) % 2);
            case REACTING_TO_PLAYER, REACTING_TO_CHRYS -> "komodo_tongue_" + TONGUE[(int) (stateTime * 6) % TONGUE.length];
            case WATCHING -> "komodo_look_" + ((int) (clock / 0.9) % 2);
            case RESTING -> restingFrame();
        };
    }

    /** Língua: recolhida, para fora, comprida, para fora (1.4.1: três quadros, ida e volta). */
    private static final int[] TONGUE = {0, 2, 1, 2};

    /**
     * Respiração em quatro tempos, piscada breve a cada ~4 s, cauda balançando (a ponta sobe mais) e, de vez em
     * quando, a língua para sentir o ar (1.4.1).
     */
    private String restingFrame() {
        double blinkPhase = clock % 4.3;
        if (blinkPhase < 0.15) {
            return "komodo_blink";
        }
        double tailPhase = clock % 7.0;
        if (tailPhase < 1.2) {
            return "komodo_tail_" + ((int) (tailPhase / 0.3) % 4);
        }
        double tonguePhase = clock % 9.7;
        if (tonguePhase < 0.67) {
            return "komodo_tongue_" + TONGUE[(int) (tonguePhase * 6) % TONGUE.length];
        }
        return "komodo_rest_" + ((int) (clock / 0.55) % 4);
    }

    public PetState getState() {
        return state;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public Rectangle2D.Double getArea() {
        return new Rectangle2D.Double(area.x, area.y, area.width, area.height);
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public int getInteractionCount() {
        return interactions;
    }

    /** O animal nunca recebe dano. */
    public boolean isDamageable() {
        return false;
    }

    /** O animal não é sólido: o jogador nunca fica preso por ele. */
    public boolean isSolid() {
        return false;
    }
}
