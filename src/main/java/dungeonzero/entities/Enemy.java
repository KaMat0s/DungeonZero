package dungeonzero.entities;

import dungeonzero.animation.AnimationController;
import dungeonzero.animation.AnimationInput;
import dungeonzero.animation.AnimationLibrary;
import dungeonzero.utils.Balance;

import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Atributos e estado físico/de combate comuns dos inimigos. As decisões ficam no pacote ai;
 * aqui ficam apenas as capacidades e seus temporizadores (preparação, guarda, atordoamento, lentidão).
 * <p>
 * Todo golpe é anunciado: preparação visível ({@link #isWindingUp()}) com duração mínima de
 * {@link #MIN_WINDUP_SECONDS}, seguida do golpe com identificador único. Variações:
 * <ul>
 *   <li>{@link StrikeKind#NORMAL}: área ao redor da caixa de colisão;</li>
 *   <li>{@link StrikeKind#HEAVY}: preparação longa, alcance e dano maiores (indicador "!!");</li>
 *   <li>{@link StrikeKind#FEINT}: preparação curta que não golpeia (finta);</li>
 *   <li>{@link StrikeKind#SLAM}: área circular ao redor do inimigo (chefe).</li>
 * </ul>
 */
public abstract class Enemy extends Entity {

    /** Menor preparação permitida para qualquer golpe (justiça: sempre há tempo de reação). */
    public static final double MIN_WINDUP_SECONDS = 0.30;
    public static final double HEAVY_DAMAGE_MULTIPLIER = 1.5;
    private static final double HURT_FLASH_SECONDS = 0.15;
    private static final AtomicLong NEXT_ATTACK_ID = new AtomicLong(1);

    /** Tipos de golpe anunciado. */
    public enum StrikeKind { NORMAL, HEAVY, FEINT, SLAM }

    private int maxHp;
    private int hp;
    private int attack;
    private double speed;
    private final double detectionRange;
    private double attackInterval;
    private double windupSeconds;
    private final double strikeReach;

    private double attackCooldown;
    private double hurtTimer;
    private double animationTime;
    private boolean aggro;
    private boolean facingLeft;
    private double facingX = 1;
    private double facingY;

    private double windupTimer;
    private double windupTotal;
    private StrikeKind windupKind = StrikeKind.NORMAL;
    private boolean strikeReady;
    private boolean feintCompleted;
    private StrikeKind strikeKind = StrikeKind.NORMAL;
    private long strikeId;
    private double slamRadius;

    private double guardTimer;
    private double guardCooldown;
    private double guardDirX = 1;
    private double guardDirY;

    private double stunTimer;
    private double slowFactor;

    private EliteModifier elite;
    private boolean commanded;
    private double wardTimer;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private boolean moving;

    private double maxPosture;
    private double posture;
    private double postureIdle;
    private double brokenTimer;
    private double postureImmunity;
    private boolean breakEvent;
    private double postureExposure;
    private final int interruptResistance;

    private boolean contactAttackActive;
    private boolean contactAttackResolved;
    private long contactAttackId;
    private double contactMultiplier = 1;

    /** Animação por estados (só as espécies com folha de animação); estado visual, fora do salvamento. */
    private AnimationController animation;
    /** Dano recebido desde a última atualização (sinal para a animação de dano). */
    private boolean hurtSignal;
    /** Velocidade medida no último quadro (px/s), para distinguir caminhada de corrida. */
    private double measuredSpeed;

    protected Enemy(double x, double y, int width, int height, int maxHp, int attack,
                    double speed, double detectionRange, double attackInterval,
                    double windupSeconds, double strikeReach) {
        super(x, y, width, height);
        if (maxHp <= 0 || attack <= 0) {
            throw new IllegalArgumentException("Inimigo com atributos inválidos");
        }
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.attack = attack;
        this.speed = speed;
        this.detectionRange = detectionRange;
        this.attackInterval = attackInterval;
        this.windupSeconds = windupSeconds;
        this.strikeReach = strikeReach;
        String type = getClass().getSimpleName();
        Balance balance = Balance.get();
        this.maxPosture = balance.numberOr("posture.enemy." + type, 0);
        this.interruptResistance = (int) balance.numberOr("interrupt.enemy." + type, 1);
    }

    /** Gera um identificador único para um ataque inimigo (golpe ou projétil). */
    public static long nextAttackId() {
        return NEXT_ATTACK_ID.getAndIncrement();
    }

    /** Nome exibido. */
    public abstract String getName();

    /** Chave do sprite (sem sufixos de direção/flash) para o quadro atual. */
    public abstract String getSpriteKey();

    /** Ouro deixado ao morrer. */
    public abstract int rollGold(Random random);

    /** Inimigos à distância mantêm distância e disparam projéteis em vez de golpear. */
    public boolean isRanged() {
        return false;
    }

    /** Pode assumir postura de guarda (defesa frontal limitada). */
    public boolean canGuardAbility() {
        return false;
    }

    /** Defesa contra golpes do jogador. */
    public int getDefense() {
        return 0;
    }

    /** Lentidão máxima que o inimigo aceita (1 = sem resistência). O chefe sobrescreve. */
    public double getMaxSlow() {
        return 1.0;
    }

    /** Imune a efeitos de repulsão (empurrão). O chefe sobrescreve. */
    public boolean isKnockbackImmune() {
        return false;
    }

    private double velocityX;
    private double velocityY;

    /** Velocidade medida (px/s, suavizada). */
    public double getVelocityX() {
        return velocityX;
    }

    public double getVelocityY() {
        return velocityY;
    }

    @Override
    public void update(double deltaSeconds) {
        animationTime += deltaSeconds;
        moving = Math.abs(getX() - lastX) + Math.abs(getY() - lastY) > 0.05;
        measuredSpeed = deltaSeconds > 0 && !Double.isNaN(lastX)
                ? Math.hypot(getX() - lastX, getY() - lastY) / deltaSeconds : 0;
        if (deltaSeconds > 0 && !Double.isNaN(lastX)) {
            // velocidade medida, suavizada (1.4: mira da besta e leitura de movimento); empurrões contam
            double k = Math.min(1, deltaSeconds * 12);
            velocityX += ((getX() - lastX) / deltaSeconds - velocityX) * k;
            velocityY += ((getY() - lastY) / deltaSeconds - velocityY) * k;
        }
        lastX = getX();
        lastY = getY();
        attackCooldown = Math.max(0, attackCooldown - deltaSeconds * (empowerTimer > 0 ? EMPOWER_RATE : 1));
        empowerTimer = Math.max(0, empowerTimer - deltaSeconds);
        hurtTimer = Math.max(0, hurtTimer - deltaSeconds);
        guardCooldown = Math.max(0, guardCooldown - deltaSeconds);
        stunTimer = Math.max(0, stunTimer - deltaSeconds);
        wardTimer = Math.max(0, wardTimer - deltaSeconds);
        updatePosture(deltaSeconds);
        if (guardTimer > 0) {
            guardTimer = Math.max(0, guardTimer - deltaSeconds);
        }
        if (windupTimer > 0) {
            windupTimer -= deltaSeconds;
            if (windupTimer <= 0) {
                windupTimer = 0;
                if (windupKind == StrikeKind.FEINT) {
                    feintCompleted = true;
                } else {
                    strikeReady = true;
                    strikeKind = windupKind;
                    strikeId = nextAttackId();
                }
            }
        }
        updateAnimation(deltaSeconds);
    }

    // ---------- Animação ----------

    /** Ativa a animação por estados com a folha indicada ({@link AnimationLibrary}). */
    protected final void useAnimation(String setName) {
        animation = new AnimationController(AnimationLibrary.get(setName));
    }

    /**
     * 1.4.3: pose desenhada à mão que substitui a folha de animação neste quadro (golpes do Cavaleiro e do
     * Mantenedor); null = usa a folha.
     */
    public String poseSpriteOverride() {
        return null;
    }

    /** Controlador de animação, ou null para inimigos que usam só as poses fixas. */
    public AnimationController getAnimation() {
        return animation;
    }

    /** Toca a animação da habilidade característica (sem efeito em inimigos sem folha de animação). */
    public void playSpecialAnimation() {
        if (animation != null && isAlive()) {
            animation.playSpecial();
        }
    }

    /** Toca uma vez um clipe nomeado (entrada, fase, vulnerabilidade); sem folha de animação não faz nada. */
    public void playClipAnimation(String clipName) {
        if (animation != null && isAlive()) {
            animation.playClip(clipName);
        }
    }

    /** Em guarda ou sustentando a habilidade característica (pose do clipe especial). */
    protected boolean isHoldingSpecialPose() {
        return isGuarding();
    }

    private void updateAnimation(double deltaSeconds) {
        if (animation == null) {
            hurtSignal = false;
            return;
        }
        boolean running = isContactAttackActive() || (moving && measuredSpeed > speed * 1.35 && speed > 0);
        double nominal = running ? speed * 1.6 : speed;
        double gait = nominal > 0 && moving && !isContactAttackActive() ? measuredSpeed / nominal : 1.0;
        animation.update(deltaSeconds, new AnimationInput(isAlive(), moving, running, isWindingUp(),
                getWindupProgress(), windupKind == StrikeKind.FEINT, hurtSignal, isStunned() || isPostureBroken(),
                isHoldingSpecialPose(), facingX, facingY, gait, isPostureBroken()));
        hurtSignal = false;
    }

    /**
     * Aplica dano já calculado. Atacar um inimigo o coloca em perseguição. Inimigos mortos não recebem dano.
     *
     * @return dano efetivamente aplicado
     */
    public int takeDamage(int amount) {
        if (amount <= 0 || !isAlive()) {
            return 0;
        }
        int applied = Math.min(amount, hp);
        hp -= applied;
        hurtTimer = HURT_FLASH_SECONDS;
        hurtSignal = true;
        aggro = true;
        if (hp == 0) {
            windupTimer = 0;
            strikeReady = false;
            guardTimer = 0;
            contactAttackActive = false;
        }
        return applied;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Unidade frágil que os aliados corpo a corpo protegem (atiradores e conjuradores). */
    public boolean isFragileSupport() {
        return isRanged();
    }

    /** Pode iniciar um ataque: vivo, fora da recarga, sem preparar, sem guarda e sem atordoamento. */
    public boolean canAttack() {
        return isAlive() && attackCooldown <= 0 && !isWindingUp() && !strikeReady && !isGuarding() && !isStunned();
    }

    public void resetAttackCooldown() {
        attackCooldown = commanded ? attackInterval * EliteModifier.COMMAND_INTERVAL : attackInterval;
    }

    /** Define a recarga do próximo ataque (variação de ritmo). */
    public void setAttackCooldown(double seconds) {
        attackCooldown = Math.max(0, seconds);
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public double getAttackInterval() {
        return attackInterval;
    }

    // ---------- Golpe anunciado ----------

    /** Golpe normal com a preparação padrão. */
    public boolean beginWindup() {
        return beginWindup(StrikeKind.NORMAL, windupSeconds);
    }

    /**
     * Começa a preparar um golpe. A preparação nunca é menor que {@link #MIN_WINDUP_SECONDS}
     * (exceto a finta, que não golpeia).
     */
    public boolean beginWindup(StrikeKind kind, double seconds) {
        if (!canAttack()) {
            return false;
        }
        double duration = kind == StrikeKind.FEINT ? Math.max(0.2, seconds) : Math.max(MIN_WINDUP_SECONDS, seconds);
        windupKind = kind;
        windupTimer = duration;
        windupTotal = duration;
        feintCompleted = false;
        resetAttackCooldown();
        if (kind == StrikeKind.FEINT) {
            attackCooldown = Math.min(attackCooldown, duration + 0.1);
        }
        return true;
    }

    /**
     * Continuação de uma sequência (chefes, 1.3): prepara o próximo golpe logo depois do anterior, sem esperar a
     * recarga normal. O aviso continua valendo (mínimo de {@link #MIN_WINDUP_SECONDS}).
     */
    public boolean chainWindup(StrikeKind kind, double seconds) {
        if (!isAlive() || isWindingUp() || isGuarding() || isStunned() || kind == StrikeKind.FEINT) {
            return false;
        }
        double duration = Math.max(MIN_WINDUP_SECONDS, seconds);
        windupKind = kind;
        windupTimer = duration;
        windupTotal = duration;
        feintCompleted = false;
        resetAttackCooldown();
        return true;
    }

    public boolean isWindingUp() {
        return windupTimer > 0;
    }

    /** Segundos até o golpe anunciado sair (0 fora da preparação). */
    public double getWindupRemaining() {
        return windupTimer;
    }

    public StrikeKind getWindupKind() {
        return windupKind;
    }

    /** Progresso da preparação (0 a 1). */
    public double getWindupProgress() {
        return windupTotal <= 0 ? 0 : 1 - windupTimer / windupTotal;
    }

    public double getDefaultWindup() {
        return windupSeconds;
    }

    /** Retorna verdadeiro uma única vez quando a preparação termina e o golpe deve ser resolvido. */
    public boolean consumeStrike() {
        if (!strikeReady) {
            return false;
        }
        strikeReady = false;
        return true;
    }

    /** Retorna verdadeiro uma única vez quando uma finta termina. */
    public boolean consumeFeint() {
        if (!feintCompleted) {
            return false;
        }
        feintCompleted = false;
        return true;
    }

    public StrikeKind getStrikeKind() {
        return strikeKind;
    }

    public long getStrikeId() {
        return strikeId;
    }

    /** Ataque do golpe liberado (golpe pesado e investida causam mais dano, de forma explícita e sinalizada). */
    public int getStrikeAttack() {
        double multiplier = strikeKind == StrikeKind.HEAVY ? HEAVY_DAMAGE_MULTIPLIER
                : strikeKind == StrikeKind.SLAM ? 1.3 : 1.0;
        return (int) Math.round(attack * multiplier * commandFactor());
    }

    /** Define o raio do golpe circular (SLAM). */
    public void setSlamRadius(double radius) {
        this.slamRadius = radius;
    }

    public double getSlamRadius() {
        return slamRadius;
    }

    /** Área do golpe atual (ou do que está sendo preparado). */
    public Shape getStrikeArea() {
        StrikeKind kind = isWindingUp() ? windupKind : strikeKind;
        if (kind == StrikeKind.SLAM) {
            return new Ellipse2D.Double(getCenterX() - slamRadius, getCenterY() - slamRadius,
                    slamRadius * 2, slamRadius * 2);
        }
        double reach = kind == StrikeKind.HEAVY ? strikeReach * 1.6 : strikeReach;
        return frontArea(reach);
    }

    /**
     * 1.4.3: o golpe corpo a corpo cobre a FRENTE do inimigo (a direção travada no começo da preparação), não mais um
     * quadrado em volta dele: quem está atrás não é atingido por um golpe que visualmente vai para o outro lado. A
     * área cobre a caixa do inimigo, o alcance à frente, os lados com 85% do alcance e uma sobra de até 6 px atrás
     * (encostado no corpo).
     */
    Rectangle2D.Double frontArea(double reach) {
        double back = Math.min(STRIKE_BACK, reach * 0.3);
        double side = reach * STRIKE_SIDE;
        if (Math.abs(facingX) >= Math.abs(facingY)) {
            double x0 = facingX >= 0 ? x - back : x - reach;
            double x1 = facingX >= 0 ? x + width + reach : x + width + back;
            return new Rectangle2D.Double(x0, y - side, x1 - x0, height + side * 2);
        }
        double y0 = facingY >= 0 ? y - back : y - reach;
        double y1 = facingY >= 0 ? y + height + reach : y + height + back;
        return new Rectangle2D.Double(x - side, y0, width + side * 2, y1 - y0);
    }

    /** Sobra atrás do corpo (px) e fração do alcance nos lados do golpe frontal (1.4.3). */
    static final double STRIKE_BACK = 6;
    static final double STRIKE_SIDE = 0.85;

    /** Altura do desenho (px) para a área atingível; 0 = calculada (folha de animação ou 1,6 x a caixa). */
    private double visualHeight;

    /** Define a altura do desenho de inimigos sem folha de animação (chefes com poses fixas). */
    protected final void setVisualHeight(double h) {
        this.visualHeight = h;
    }

    public double getVisualHeight() {
        if (visualHeight > 0) {
            return visualHeight;
        }
        if (animation != null) {
            return animation.getSet().getSourceHeight();
        }
        return height * 1.6;
    }

    /**
     * Área atingível pelos golpes do jogador (1.4.3): a caixa dos pés mais o corpo desenhado acima dela (85% da
     * altura do desenho), na largura da caixa. Antes só os pés contavam: num chefe alto (Keeper com ~88 px), acertar
     * o tronco por cima não causava dano. A colisão com paredes e o movimento continuam usando só a caixa dos pés.
     */
    public Rectangle2D.Double getHurtBounds() {
        double top = Math.min(y, y + height - getVisualHeight() * 0.85);
        return new Rectangle2D.Double(x, top, width, y + height - top);
    }

    public double getStrikeReach() {
        return strikeReach;
    }

    // ---------- Guarda ----------

    /**
     * Entra em guarda voltada para o ponto indicado. Duração e recarga limitadas; protege só a frente.
     *
     * @return verdadeiro se a guarda começou
     */
    public boolean startGuard(double towardX, double towardY, double duration, double cooldown) {
        if (!canGuardAbility() || !isAlive() || isGuarding() || guardCooldown > 0 || isWindingUp() || isStunned()) {
            return false;
        }
        double dx = towardX - getCenterX();
        double dy = towardY - getCenterY();
        double length = Math.hypot(dx, dy);
        guardDirX = length < 1e-6 ? (facingLeft ? -1 : 1) : dx / length;
        guardDirY = length < 1e-6 ? 0 : dy / length;
        guardTimer = duration;
        guardCooldown = duration + cooldown;
        return true;
    }

    /** Preparação concluída: o golpe será resolvido pelo sistema de combate neste quadro. */
    public boolean isStrikeReady() {
        return strikeReady;
    }

    public boolean isGuarding() {
        return guardTimer > 0;
    }

    public double getGuardCooldown() {
        return guardCooldown;
    }

    /** Verdadeiro se um golpe vindo do ponto indicado está dentro do arco frontal de 120° da guarda. */
    public boolean guardCovers(double fromX, double fromY) {
        if (!isGuarding()) {
            return false;
        }
        double dx = fromX - getCenterX();
        double dy = fromY - getCenterY();
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            return false;
        }
        return (dx * guardDirX + dy * guardDirY) / length >= Math.cos(Math.toRadians(60)) - 1e-9;
    }

    public double getGuardDirX() {
        return guardDirX;
    }

    public double getGuardDirY() {
        return guardDirY;
    }

    // ---------- Elite ----------

    /** Transforma o inimigo em elite (uma vez, logo depois de criado). Vida cheia com o novo máximo. */
    public void makeElite(EliteModifier modifier) {
        if (modifier == null || elite != null) {
            throw new IllegalStateException("Elite inválido ou já aplicado");
        }
        elite = modifier;
        maxHp = Math.max(1, (int) Math.round(maxHp * modifier.hpMultiplier()));
        hp = maxHp;
        attack = Math.max(1, (int) Math.round(attack * modifier.damageMultiplier()));
        speed *= modifier.speedMultiplier();
        attackInterval *= modifier.attackIntervalMultiplier();
        windupSeconds = Math.max(MIN_WINDUP_SECONDS, windupSeconds * modifier.windupMultiplier());
        maxPosture *= modifier.postureMultiplier();
    }

    /** Modificador de elite, ou null para inimigos comuns. */
    public EliteModifier getElite() {
        return elite;
    }

    public boolean isElite() {
        return elite != null;
    }

    /** Sob a aura de um Comandante vivo e próximo (atualizado pelo jogo a cada quadro). */
    public void setCommanded(boolean commanded) {
        this.commanded = commanded && elite != EliteModifier.COMMANDER;
    }

    public boolean isCommanded() {
        return commanded;
    }

    /** Dano de um disparo (sem multiplicador de golpe), com a aura de comando. */
    public int getRangedAttack() {
        return (int) Math.round(attack * commandFactor());
    }

    /** Mudou de posição desde a última atualização (escolha de quadros de caminhada). */
    public boolean isMoving() {
        return moving;
    }

    /** Estrutura parada (cristais de chefe): não recebe inteligência nem se move. */
    public boolean isStructure() {
        return false;
    }

    // ---------- Proteções e golpes situacionais ----------

    /** Fração do dano recebida pela proteção de cristal de um Crystal Sentinel. */
    public static final double WARD_DAMAGE = 0.5;

    /** Protege o inimigo por alguns segundos (Crystal Sentinel): recebe metade do dano. */
    public void ward(double seconds) {
        wardTimer = Math.max(wardTimer, seconds);
    }

    public boolean isWarded() {
        return wardTimer > 0;
    }

    /**
     * Fator aplicado ao dano de um golpe do jogador vindo de ({@code sourceX}, {@code sourceY}). Padrão: proteção
     * de cristal ativa ou não. Espécies com resistência frontal sobrescrevem (chamando esta versão).
     */
    public double incomingDamageFactor(double sourceX, double sourceY) {
        return wardTimer > 0 ? WARD_DAMAGE : 1.0;
    }

    /**
     * Multiplicador do golpe liberado contra o jogador na posição e direção dadas (ex.: ataque pelas costas do
     * Corrupted Stalker). Padrão 1.
     */
    public double strikeMultiplier(double playerX, double playerY, double facingX, double facingY) {
        return 1.0;
    }

    /** Multiplicador de dano da aura de comando. */
    private double commandFactor() {
        return (commanded ? EliteModifier.COMMAND_DAMAGE : 1.0) * (empowerTimer > 0 ? EMPOWER_DAMAGE : 1.0)
                * outgoingMultiplier;
    }

    private double outgoingMultiplier = 1.0;

    /** Multiplicador fixo do dano causado (risco do Tesouro de sobrecarga); 1 = normal. */
    public void setOutgoingMultiplier(double multiplier) {
        outgoingMultiplier = Math.max(0.1, multiplier);
    }

    public double getOutgoingMultiplier() {
        return outgoingMultiplier;
    }

    // ---------- Reforço de ressonância (Sino Rachado) ----------

    /** Dano extra e ritmo de ataque sob o reforço do Sino Rachado. Não acumula: vários sinos só renovam o tempo. */
    public static final double EMPOWER_DAMAGE = 1.2;
    public static final double EMPOWER_RATE = 1.2;
    /** Duração máxima do reforço (renovar nunca passa disso). */
    public static final double EMPOWER_MAX_SECONDS = 5.0;
    private double empowerTimer;

    /** Reforça o inimigo por alguns segundos (limitado a {@link #EMPOWER_MAX_SECONDS}; não acumula). */
    public void empower(double seconds) {
        empowerTimer = Math.min(EMPOWER_MAX_SECONDS, Math.max(empowerTimer, seconds));
    }

    public boolean isEmpowered() {
        return empowerTimer > 0;
    }

    public double getEmpowerTimer() {
        return empowerTimer;
    }

    /** Fração da eficiência do bloqueio do jogador que o golpe anula (Prensador de Ferro). Padrão 0. */
    public double guardBreak() {
        return 0;
    }

    /** Prefere o papel de protetor de aliados frágeis (Vigia de Bronze). */
    public boolean isGuardian() {
        return false;
    }

    /**
     * Resultado de um projétil deste inimigo (Arpoador de Cobre: errar o arpão abre uma janela de vulnerabilidade).
     *
     * @param hit verdadeiro se acertou o jogador (sem esquiva nem bloqueio)
     */
    public void onProjectileResolved(boolean hit) {
    }

    /** Defesa total contra golpes do jogador: a da espécie mais a do elite. */
    public final int getTotalDefense() {
        return getDefense() + (elite == null ? 0 : elite.defenseBonus());
    }

    /** Corpo de metal (inimigos da Fundição): o relé ofensivo enfraquece mais as proteções metálicas. */
    public boolean isMetallic() {
        return false;
    }

    /** Fração do dano de habilidades de Ressonância que o inimigo recebe. */
    public double abilityDamageFactor() {
        return elite == EliteModifier.RESONANT ? EliteModifier.RESONANT_ABILITY_DAMAGE : 1.0;
    }

    /** Nome com o título de elite. */
    public String getDisplayName() {
        return elite == null ? getName() : getName() + " " + elite.getDisplayName();
    }

    // ---------- Postura ----------

    /** Escala a postura base pela coluna "posture" do andar (chamado pela geração). */
    public void scalePosture(double multiplier) {
        maxPosture *= multiplier;
    }

    public boolean hasPosture() {
        return maxPosture > 0;
    }

    public double getMaxPosture() {
        return maxPosture;
    }

    public double getPosture() {
        return posture;
    }

    /** Postura quebrada: atordoado e recebendo dano extra. */
    public boolean isPostureBroken() {
        return brokenTimer > 0;
    }

    /** Chefe recém-quebrado: a postura não acumula por alguns segundos (sem quebras em sequência). */
    public boolean isPostureImmune() {
        return postureImmunity > 0;
    }

    /** Chefes têm quebra mais curta e imunidade depois dela. */
    public boolean isBoss() {
        return false;
    }

    /**
     * Pressão sobre a postura.
     *
     * @return verdadeiro se a postura quebrou com este golpe
     */
    public boolean addPosture(double amount) {
        if (!hasPosture() || !isAlive() || amount <= 0 || isPostureBroken() || isPostureImmune()) {
            return false;
        }
        posture += amount * (postureExposure > 0 ? EXPOSED_POSTURE_MULTIPLIER : 1);
        postureIdle = 0;
        if (posture < maxPosture) {
            return false;
        }
        Balance b = Balance.get();
        double seconds = isBoss() ? b.number("posture.bossBreakSeconds") : b.number("posture.breakSeconds");
        posture = 0;
        brokenTimer = seconds;
        breakEvent = true;
        if (isBoss()) {
            postureImmunity = seconds + b.number("posture.bossImmunitySeconds");
        }
        stun(seconds);
        return true;
    }

    /** Multiplicador da pressão de postura enquanto o inimigo está exposto (comprometido num combo). */
    public static final double EXPOSED_POSTURE_MULTIPLIER = 2.0;

    /** Expõe a postura por alguns segundos: golpes pressionam em dobro (janela de quebra dos chefes). */
    public void exposePosture(double seconds) {
        postureExposure = Math.max(postureExposure, seconds);
    }

    public boolean isPostureExposed() {
        return postureExposure > 0;
    }

    private void updatePosture(double dt) {
        postureExposure = Math.max(0, postureExposure - dt);
        brokenTimer = Math.max(0, brokenTimer - dt);
        postureImmunity = Math.max(0, postureImmunity - dt);
        if (posture <= 0) {
            return;
        }
        postureIdle += dt;
        Balance b = Balance.get();
        if (postureIdle >= b.number("posture.regenDelay")) {
            posture = Math.max(0, posture - maxPosture * b.number("posture.regenPerSecond") * dt);
        }
    }

    /** Quebra de postura ainda não anunciada (efeitos visuais e sonoros); lê e limpa. */
    public boolean consumeBreakEvent() {
        boolean had = breakEvent;
        breakEvent = false;
        return had;
    }

    /** Força necessária para interromper a preparação deste inimigo. */
    public int getInterruptResistance() {
        return interruptResistance;
    }

    /**
     * Interrompe a preparação em andamento (golpe forte no momento certo). Breve cambaleio, sem quebrar a postura.
     *
     * @return verdadeiro se havia preparação para interromper
     */
    public boolean interrupt(double staggerSeconds) {
        if (!isAlive() || !isWindingUp()) {
            return false;
        }
        stun(staggerSeconds);
        return true;
    }

    // ---------- Atordoamento ----------

    /** Atordoa por um curto período: interrompe preparação, guarda e ataques em andamento. */
    public void stun(double seconds) {
        if (!isAlive()) {
            return;
        }
        stunTimer = Math.max(stunTimer, seconds);
        windupTimer = 0;
        strikeReady = false;
        guardTimer = 0;
        contactAttackActive = false;
    }

    public boolean isStunned() {
        return stunTimer > 0;
    }

    // ---------- Ataque por contato (investida) ----------

    /** Ativa um ataque por contato que acerta no máximo uma vez (ex.: investida do chefe). */
    public void startContactAttack(double damageMultiplier) {
        contactAttackActive = true;
        contactAttackResolved = false;
        contactAttackId = nextAttackId();
        contactMultiplier = damageMultiplier;
    }

    public void endContactAttack() {
        contactAttackActive = false;
    }

    public boolean isContactAttackActive() {
        return contactAttackActive;
    }

    public boolean isContactAttackResolved() {
        return contactAttackResolved;
    }

    public void markContactAttackResolved() {
        contactAttackResolved = true;
    }

    public long getContactAttackId() {
        return contactAttackId;
    }

    public int getContactAttack() {
        return (int) Math.round(attack * contactMultiplier * commandFactor());
    }

    // ---------- Lentidão ----------

    /** Define a lentidão atual (0 a 1), limitada pela resistência do inimigo. Não acumula: substitui. */
    public void setSlowFactor(double slow) {
        double cap = elite == EliteModifier.RESONANT ? Math.min(getMaxSlow(), EliteModifier.RESONANT_MAX_SLOW)
                : getMaxSlow();
        this.slowFactor = Math.max(0, Math.min(slow, cap));
    }

    public double getSlowFactor() {
        return slowFactor;
    }

    public boolean isSlowed() {
        return slowFactor > 0;
    }

    /** Velocidade considerando a lentidão atual. */
    public double getEffectiveSpeed() {
        return speed * (1 - slowFactor);
    }

    // ---------- Orientação ----------

    /** Vira o inimigo para o ponto indicado (usado na percepção e na guarda). */
    public void faceToward(double px, double py) {
        double dx = px - getCenterX();
        double dy = py - getCenterY();
        double length = Math.hypot(dx, dy);
        if (length > 1e-6) {
            facingX = dx / length;
            facingY = dy / length;
            facingLeft = dx < 0;
        }
    }

    public double getFacingX() {
        return facingX;
    }

    public double getFacingY() {
        return facingY;
    }

    // ---------- Consultas ----------

    public boolean isHurtFlashing() {
        return hurtTimer > 0;
    }

    public double getAnimationTime() {
        return animationTime;
    }

    public int getHp() {
        return hp;
    }

    /** Vida gravada na partida salva (o inimigo continua vivo: 1 até o máximo). */
    public void restoreHp(int saved) {
        hp = Math.max(1, Math.min(maxHp, saved));
    }

    public int getMaxHp() {
        return maxHp;
    }

    public double getHpRatio() {
        return hp / (double) maxHp;
    }

    public int getAttack() {
        return attack;
    }

    public double getSpeed() {
        return speed;
    }

    public double getDetectionRange() {
        return detectionRange;
    }

    public boolean isAggro() {
        return aggro;
    }

    public void setAggro(boolean aggro) {
        if (aggro && !this.aggro && !isStructure()) {
            playSpecialAnimation(); // reação ao avistar o jogador: o clipe característico da espécie
        }
        this.aggro = aggro;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public void setFacingLeft(boolean facingLeft) {
        this.facingLeft = facingLeft;
        this.facingX = facingLeft ? -1 : 1;
        this.facingY = 0;
    }
}
