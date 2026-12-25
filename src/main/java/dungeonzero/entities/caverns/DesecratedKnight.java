package dungeonzero.entities.caverns;

import java.util.Random;

/**
 * Cavaleiro Profanado — chefe principal do 10º andar. Antigo cavaleiro do Abismo corrompido por cristais profanos.
 * Três fases (100–70%, 70–35%, abaixo de 35%); os ataques são os da folha oficial: horizontal, pesado, investida
 * e ataque de corrupção (cristais que brotam do chão). Sprites e animações recortados da folha.
 */
public class DesecratedKnight extends CavernBoss {

    public static final int BASE_HP = 1800;
    public static final int BASE_ATTACK = 30;
    public static final int DEFENSE = 6;
    /** Baluarte: fração do dano que atravessa o escudo pela frente. */
    public static final double BULWARK_FRONT_FACTOR = 0.35;
    /** Cosseno do cone frontal coberto pelo escudo (~70° para cada lado). */
    public static final double BULWARK_FRONT_COS = 0.35;
    /** Duração da troca de postura (aviso visível; o cavaleiro fica aberto durante a troca). */
    public static final double STANCE_SHIFT_SECONDS = 0.7;

    /** Posturas de combate. Cada uma muda o que o jogador deve fazer. */
    public enum Stance {
        /** Golpes rápidos e investidas; sem proteção frontal: punir depois de cada golpe. */
        VANGUARD("Vanguarda", 1.1),
        /** Escudo à frente: reduz o dano frontal e contra-ataca quem insiste de frente; lento e aberto pelos lados. */
        BULWARK("Baluarte", 0.6),
        /** Fase final: golpes pesados com preparação longa e cristais; sem escudo, postura exposta depois dos golpes. */
        RUIN("Ruína", 0.9);

        private final String displayName;
        private final double speedFactor;

        Stance(String displayName, double speedFactor) {
            this.displayName = displayName;
            this.speedFactor = speedFactor;
        }

        public String getDisplayName() {
            return displayName;
        }

        public double getSpeedFactor() {
            return speedFactor;
        }
    }

    private Stance stance = Stance.VANGUARD;
    private Stance pendingStance;
    private double shiftTimer;
    private int frontalBlocks;
    private int stanceChanges;

    public DesecratedKnight(double x, double y) {
        super(x, y, 30, 20, BASE_HP, BASE_ATTACK, 84, 1.2, 0.55, 28, 0.70, 0.35);
        setVisualHeight(82); // 1.4.3: corpo desenhado atingível (getHurtBounds)
        useAnimation("boss_dknight"); // 1.4.3: folha articulada (repouso, passos, dano, fase, derrota...)
    }

    @Override
    public String getPhaseName(int phase) {
        return switch (phase) {
            case 1 -> "O Juramento Quebrado";
            case 2 -> "Profanação";
            default -> "Lâmina do Abismo";
        };
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        if (shiftTimer > 0) {
            shiftTimer = Math.max(0, shiftTimer - deltaSeconds);
            if (shiftTimer == 0 && pendingStance != null) {
                stance = pendingStance;
                pendingStance = null;
                stanceChanges++;
            }
        }
    }

    /**
     * Começa a troca de postura: {@link #STANCE_SHIFT_SECONDS} de aviso com a guarda aberta.
     *
     * @return falso se já está nessa postura ou trocando
     */
    public boolean beginStanceShift(Stance next) {
        if (next == stance || shiftTimer > 0 || !isAlive()) {
            return false;
        }
        pendingStance = next;
        shiftTimer = STANCE_SHIFT_SECONDS;
        exposePosture(STANCE_SHIFT_SECONDS);
        return true;
    }

    public boolean isShiftingStance() {
        return shiftTimer > 0;
    }

    public Stance getStance() {
        return stance;
    }

    /** Postura para a qual está trocando (ou null). */
    public Stance getPendingStance() {
        return pendingStance;
    }

    public int getStanceChanges() {
        return stanceChanges;
    }

    /** Golpe vindo de (x, y) acerta o escudo (Baluarte, pela frente, sem a guarda quebrada nem em troca). */
    public boolean shieldCovers(double sourceX, double sourceY) {
        if (stance != Stance.BULWARK || isPostureBroken() || shiftTimer > 0) {
            return false;
        }
        double dx = sourceX - getCenterX();
        double dy = sourceY - getCenterY();
        double len = Math.hypot(dx, dy);
        return len < 1 || (dx * getFacingX() + dy * getFacingY()) / len >= BULWARK_FRONT_COS;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (shieldCovers(sourceX, sourceY)) {
            frontalBlocks++;
            return base * BULWARK_FRONT_FACTOR;
        }
        return base;
    }

    /** Golpes frontais aparados pelo escudo desde a última consulta (a IA responde com contra-ataque). */
    public int consumeFrontalBlocks() {
        int n = frontalBlocks;
        frontalBlocks = 0;
        return n;
    }

    @Override
    public double getEffectiveSpeed() {
        return super.getEffectiveSpeed() * (shiftTimer > 0 ? 0.3 : stance.getSpeedFactor());
    }

    @Override
    public String getStatusLabel() {
        if (pendingStance != null) {
            return "trocando para " + pendingStance.getDisplayName();
        }
        return "Postura: " + stance.getDisplayName();
    }

    @Override
    public boolean isMainBoss() {
        return true;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public String getName() {
        return "Cavaleiro Profanado";
    }

    /** Quadros da investida (preparação e avanço) e da conjuração (1.4.4, tools/art/boss144.py). */
    public static final int CHARGE_WINDUP_FRAMES = 6;
    public static final int CHARGE_FRAMES = 4;
    public static final double CHARGE_FRAME_SECONDS = 0.06;
    public static final int CAST_FRAMES = 6;

    /** Quadro de um clipe de n quadros pelo progresso 0..1 da ação (o último só no fim). */
    static int frameOf(double progress, int n) {
        return Math.max(0, Math.min(n - 1, (int) Math.floor(progress * n)));
    }

    /** Quadro conforme a ação: investida, conjuração, golpe pesado ou normal (preparação e impacto) e caminhada. */
    @Override
    public String poseSpriteOverride() {
        // golpes, investida e conjuração continuam com as poses desenhadas à mão; o resto vem da folha
        if (getPose() == Pose.CHARGE_WINDUP || getPose() == Pose.CHARGING || getPose() == Pose.CAST || isWindingUp()
                || isShowingStrike()) {
            return getSpriteKey();
        }
        return null;
    }

    @Override
    public String getSpriteKey() {
        switch (getPose()) {
            case CHARGE_WINDUP:
                // 1.4.4: 6 quadros pelo progresso real da preparação (a espada recua, a energia acende)
                return "boss_knight_chw_" + frameOf(getPoseProgress(), CHARGE_WINDUP_FRAMES);
            case CHARGING: {
                // avanço em laço de 4 quadros (o rastro pulsa); o dano de contato vale o avanço inteiro. 1.4.4: na
                // investida vertical, vista de frente (para baixo) ou de costas (para cima) — o rastro de perfil
                // apontava para o lado; o rastro na direção real vem do renderizador
                int f = (int) (getAnimationTime() / CHARGE_FRAME_SECONDS) % CHARGE_FRAMES;
                if (isVerticalCharge()) {
                    return (getChargeDirY() > 0 ? "boss_knight_chv_dn_" : "boss_knight_chv_up_") + f;
                }
                return "boss_knight_chg_" + f;
            }
            case CAST:
                // 6 quadros pelo progresso real da conjuração: o último é o pico, logo antes dos cristais
                return "boss_knight_cast_" + frameOf(getPoseProgress(), CAST_FRAMES);
            default:
                break;
        }
        if (isWindingUp()) {
            boolean heavy = getWindupKind() == StrikeKind.HEAVY || getWindupKind() == StrikeKind.SLAM;
            return (heavy ? "boss_knight_hv_" : "boss_knight_hz_") + (getWindupProgress() < 0.5 ? 0 : 1);
        }
        if (isShowingStrike()) {
            return "boss_knight_hz_2";
        }
        if (getFacingY() < -0.6) {
            return "boss_knight_back";
        }
        if (isMoving()) {
            return "boss_knight_walk_" + ((int) (getAnimationTime() / 0.18) % 3);
        }
        return "boss_knight_front";
    }

    @Override
    public int rollGold(Random random) {
        return 120 + random.nextInt(60);
    }
}
