package dungeonzero.entities;

import dungeonzero.items.Attribute;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.Wallet;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Rectangle2D;

/**
 * Personagem controlado pelo jogador: atributos, vida, intenção de movimento, orientação,
 * estados de ataque, esquiva e bloqueio, invulnerabilidade, ouro, inventário e animação.
 * Ataque, defesa e vida máxima efetivos = valores base + bônus dos itens equipados.
 * As regras (colisão, dano, validação de esquiva e bloqueio) ficam nos sistemas; aqui fica o estado.
 */
public class Player extends Entity {

    public static final int HITBOX_WIDTH = 20;
    public static final int HITBOX_HEIGHT = 14;

    private static final double FRAME_DURATION = 0.14;
    /** Ciclo de caminhada: passo A, parado, passo B, parado. */
    private static final int[] WALK_CYCLE = {1, 0, 2, 0};

    private final PlayerAttributes attributes;
    private final PlayerProgress progress = new PlayerProgress();
    private final PlayerCorruption corruption = new PlayerCorruption();
    /** Dano total recebido na partida (desafio "sala sem dano"). */
    private long damageTaken;
    private int hp;
    private final Wallet wallet = new Wallet();
    private final PlayerBuffs buffs = new PlayerBuffs();
    private boolean leftHandStrike;
    private final Inventory inventory = new Inventory();

    private Direction facing = Direction.DOWN;
    private boolean moving;
    private double velocityX;
    private double velocityY;
    private double animationTime;

    private double attackTimer;
    /** Preparação do golpe atual (armas pesadas): o golpe só acerta depois dela. */
    private double attackWindup;
    private double attackCooldown;
    private Direction attackDirection = Direction.DOWN;
    private boolean specialAttack;
    private double invulnerabilityTimer;

    private double dodgeRemaining;
    private double dodgeElapsed;
    private double dodgeCooldown;
    private double dodgeDirX;
    private double dodgeDirY;
    private Rectangle2D.Double dodgeOrigin;
    private boolean perfectDodgeAwarded;
    private boolean specialDodge;

    private boolean blocking;
    private Direction blockDirection = Direction.DOWN;

    public Player(double x, double y) {
        super(x, y, HITBOX_WIDTH, HITBOX_HEIGHT);
        this.attributes = new PlayerAttributes(inventory, buffs);
        this.attributes.setCorruption(corruption);
        this.hp = attributes.maxHp();
    }

    /** Cria o jogador centralizado no tile indicado. */
    public static Player atTile(int col, int row) {
        int t = GameConfig.TILE_SIZE;
        return new Player(col * t + (t - HITBOX_WIDTH) / 2.0, row * t + (t - HITBOX_HEIGHT) / 2.0);
    }

    /**
     * Define a intenção de movimento a partir da entrada (-1, 0 ou 1 por eixo).
     * O vetor é normalizado para que a diagonal não seja mais rápida.
     */
    public void setMoveInput(double inputX, double inputY) {
        double length = Math.hypot(inputX, inputY);
        if (length == 0) {
            moving = false;
            velocityX = 0;
            velocityY = 0;
            return;
        }
        moving = true;
        double currentSpeed = getCurrentSpeed();
        velocityX = inputX / length * currentSpeed;
        velocityY = inputY / length * currentSpeed;
        if (!blocking) {
            facing = Direction.fromInput(inputX, inputY, facing);
        }
    }

    /** Velocidade de caminhada atual (reduzida durante o bloqueio). */
    public double getCurrentSpeed() {
        double base = attributes.value(Attribute.MOVE_SPEED)
                * (getWeapon() == null ? 1 : getWeapon().getWeaponCategory().getMoveSpeedFactor());
        if (snareTimer > 0) {
            base *= 1 - SNARE_SLOW;
        }
        return blocking ? base * (1 - GameConfig.BLOCK_SPEED_PENALTY) : base;
    }

    // ---------- Correntes (Tecelão de Correntes) ----------

    /** Lentidão dentro de uma armadilha de correntes: nunca imobiliza. */
    public static final double SNARE_SLOW = 0.45;
    /** Tempo máximo seguido sob correntes; depois o jogador fica imune por {@link #SNARE_IMMUNITY} s. */
    public static final double SNARE_MAX_HOLD = 1.2;
    public static final double SNARE_IMMUNITY = 1.6;
    private double snareTimer;
    private double snareHeld;
    private double snareImmunity;

    /**
     * Atualiza o efeito das correntes. Dentro de uma armadilha ativa o jogador fica mais lento; depois de
     * {@link #SNARE_MAX_HOLD} s seguidos ele se solta e fica imune por alguns segundos (sem controle contínuo).
     *
     * @return verdadeiro se o jogador acabou de se soltar
     */
    public boolean updateSnare(double dt, boolean inside) {
        snareImmunity = Math.max(0, snareImmunity - dt);
        snareTimer = Math.max(0, snareTimer - dt);
        if (!inside || snareImmunity > 0 || isDodgeInvulnerable()) {
            snareHeld = inside ? snareHeld : 0;
            return false;
        }
        snareTimer = 0.2;
        snareHeld += dt;
        if (snareHeld >= (wears(dungeonzero.items.ItemCatalog.SLAG_ARMOR) ? SNARE_MAX_HOLD / 2 : SNARE_MAX_HOLD)) {
            snareHeld = 0;
            snareTimer = 0;
            snareImmunity = SNARE_IMMUNITY;
            return true;
        }
        return false;
    }

    public boolean isSnared() {
        return snareTimer > 0;
    }

    public boolean isSnareImmune() {
        return snareImmunity > 0;
    }

    @Override
    public void update(double deltaSeconds) {
        if (moving) {
            animationTime += deltaSeconds;
        } else {
            animationTime = 0;
        }
        attackTimer = Math.max(0, attackTimer - deltaSeconds);
        attackCooldown = Math.max(0, attackCooldown - deltaSeconds);
        invulnerabilityTimer = Math.max(0, invulnerabilityTimer - deltaSeconds);
        dodgeCooldown = Math.max(0, dodgeCooldown - deltaSeconds);
        if (dodgeRemaining > 0) {
            dodgeElapsed += deltaSeconds;
            dodgeRemaining = Math.max(0, dodgeRemaining - deltaSeconds);
            if (dodgeRemaining == 0) {
                momentumTimer = MOMENTUM_WINDOW; // saiu da esquiva: o próximo golpe ganha impulso
            }
        } else {
            momentumTimer = Math.max(0, momentumTimer - deltaSeconds);
        }
    }

    // ---------- Ímpeto de esquiva (1.2) ----------

    /** Janela, depois de uma esquiva, em que o golpe ganha impulso. */
    public static final double MOMENTUM_WINDOW = 0.8;
    /** Bônus base do golpe com impulso e o máximo (a velocidade acima da base soma 1% a cada ponto). */
    public static final double MOMENTUM_BASE = 0.15;
    public static final double MOMENTUM_MAX = 0.45;
    private double momentumTimer;
    private boolean momentumStrike;

    /**
     * Multiplicador do golpe atual pelo ímpeto de esquiva: atacar logo depois de esquivar dá +15%, e cada ponto de
     * velocidade de movimento acima da base soma 1% (até +45%) — recompensa as builds de mobilidade.
     */
    public double momentumMultiplier() {
        if (!momentumStrike) {
            return 1.0;
        }
        double base = attributes.base(Attribute.MOVE_SPEED);
        double extra = Math.max(0, attributes.value(Attribute.MOVE_SPEED) - base) / 100.0;
        return 1 + Math.min(MOMENTUM_MAX, MOMENTUM_BASE + extra);
    }

    public boolean isMomentumStrike() {
        return momentumStrike;
    }

    // ---------- Combate ----------

    /** Verdadeiro se o jogador pode golpear: intervalo cumprido, sem bloquear e sem esquivar. */
    public boolean canAttack() {
        return isAlive() && attackCooldown <= 0 && !blocking && !isDodging();
    }

    /**
     * Inicia um golpe na direção atual, se permitido.
     *
     * @param special verdadeiro para golpes de habilidade especial (sem efeito visual de golpe comum)
     * @return verdadeiro se o golpe começou
     */
    public boolean beginAttack(boolean special) {
        if (!canAttack()) {
            return false;
        }
        attackDirection = facing;
        attackWindup = getWeaponCategory().getWindupSeconds();
        attackTimer = attackWindup + getAttackDuration();
        attackCooldown = getAttackCooldownSeconds();
        specialAttack = special;
        leftHandStrike = !leftHandStrike;
        momentumStrike = momentumTimer > 0 && !special;
        momentumTimer = 0;
        return true;
    }

    // ---------- Arma equipada ----------

    /** Está usando o equipamento com o id dado (arma, armadura ou acessório). */
    public boolean wears(String itemId) {
        for (dungeonzero.items.EquipmentSlot slot : dungeonzero.items.EquipmentSlot.values()) {
            dungeonzero.items.Equipment e = inventory.getEquipped(slot);
            if (e != null && e.getId().equals(itemId)) {
                return true;
            }
        }
        return false;
    }

    /** Arma equipada, ou null (mãos nuas). */
    public Weapon getWeapon() {
        return inventory.getEquipped(EquipmentSlot.WEAPON) instanceof Weapon weapon ? weapon : null;
    }

    /** Categoria do golpe (mãos nuas usam o golpe de espada com os valores padrão). */
    public WeaponCategory getWeaponCategory() {
        Weapon weapon = getWeapon();
        return weapon == null ? WeaponCategory.SWORD : weapon.getWeaponCategory();
    }

    /** Intervalo entre golpes da arma equipada. */
    public double getAttackCooldownSeconds() {
        Weapon weapon = getWeapon();
        double cooldown = weapon == null ? GameConfig.PLAYER_ATTACK_COOLDOWN : weapon.getCooldown();
        return cooldown / attributes.value(Attribute.ATTACK_SPEED);
    }

    /** Janela de acerto do golpe (depende da categoria). */
    public double getAttackDuration() {
        Weapon weapon = getWeapon();
        return weapon == null ? GameConfig.PLAYER_ATTACK_DURATION : weapon.getWeaponCategory().getSwingSeconds();
    }

    /** Alcance do golpe (px). */
    public double getAttackReach() {
        Weapon weapon = getWeapon();
        return weapon == null ? GameConfig.PLAYER_ATTACK_RANGE : weapon.getReach();
    }

    /** Lâminas duplas alternam o lado a cada golpe. */
    public boolean isLeftHandStrike() {
        return leftHandStrike;
    }

    /** Efeitos temporários (poções). */
    public PlayerBuffs getBuffs() {
        return buffs;
    }

    /** Inicia um golpe comum. */
    public boolean beginAttack() {
        return beginAttack(false);
    }

    /** Golpe em andamento (preparação ou acerto): o jogador está comprometido com ele. */
    public boolean isAttacking() {
        return attackTimer > 0;
    }

    /** Preparando o golpe (ainda não acerta). */
    public boolean isAttackWindingUp() {
        return attackTimer > getAttackDuration();
    }

    /** Janela em que o golpe acerta (depois da preparação). */
    public boolean isStrikeActive() {
        return attackTimer > 0 && !isAttackWindingUp();
    }

    /** Progresso da preparação (0 a 1); 1 fora dela. */
    public double getWindupProgress() {
        if (!isAttackWindingUp() || attackWindup <= 0) {
            return 1;
        }
        return 1 - (attackTimer - getAttackDuration()) / attackWindup;
    }

    public boolean isSpecialAttack() {
        return specialAttack;
    }

    // ---------- Esquiva ----------

    /** Pode esquivar: vivo, fora do intervalo de recarga, sem bloquear, sem golpear e sem esquiva em curso. */
    public boolean canDodge() {
        return isAlive() && dodgeCooldown <= 0 && !blocking && !isAttacking() && !isDodging();
    }

    /**
     * Inicia a esquiva na direção (já normalizada) indicada. Guarda a caixa de colisão de origem, usada para
     * verificar se um ataque teria atingido o jogador caso ele não tivesse esquivado.
     *
     * @param special verdadeiro quando a esquiva dispara uma habilidade (não gera Ressonância)
     */
    public void startDodge(double dirX, double dirY, boolean special) {
        dodgeDirX = dirX;
        dodgeDirY = dirY;
        dodgeRemaining = GameConfig.DODGE_DURATION;
        dodgeElapsed = 0;
        dodgeCooldown = attributes.value(Attribute.DODGE_RECOVERY);
        dodgeOrigin = getBounds();
        perfectDodgeAwarded = false;
        specialDodge = special;
    }

    public boolean isDodging() {
        return dodgeRemaining > 0;
    }

    /** Invulnerável na parte inicial da esquiva. */
    public boolean isDodgeInvulnerable() {
        return isDodging() && dodgeElapsed < GameConfig.DODGE_INVULNERABILITY;
    }

    public double getDodgeElapsed() {
        return dodgeElapsed;
    }

    public double getDodgeRemaining() {
        return dodgeRemaining;
    }

    public double getDodgeCooldown() {
        return dodgeCooldown;
    }

    public double getDodgeDirX() {
        return dodgeDirX;
    }

    public double getDodgeDirY() {
        return dodgeDirY;
    }

    /** Caixa de colisão no instante em que a esquiva começou (ou null se nunca esquivou). */
    public Rectangle2D.Double getDodgeOrigin() {
        return dodgeOrigin == null ? null : new Rectangle2D.Double(dodgeOrigin.x, dodgeOrigin.y,
                dodgeOrigin.width, dodgeOrigin.height);
    }

    public boolean isSpecialDodge() {
        return specialDodge;
    }

    /**
     * Registra a esquiva perfeita da esquiva atual.
     *
     * @return verdadeiro apenas na primeira vez por esquiva
     */
    public boolean markPerfectDodge() {
        if (perfectDodgeAwarded || !isDodging()) {
            return false;
        }
        perfectDodgeAwarded = true;
        return true;
    }

    // ---------- Bloqueio ----------

    /** Pode iniciar o bloqueio: vivo, sem esquivar e sem golpe em andamento. */
    public boolean canStartBlock() {
        return isAlive() && !isDodging() && !isAttacking();
    }

    /** Entra ou sai da postura defensiva. A direção de defesa fica travada na orientação atual. */
    public void setBlocking(boolean value) {
        if (value && !blocking) {
            blockDirection = facing;
        }
        blocking = value && isAlive();
    }

    public boolean isBlocking() {
        return blocking;
    }

    public Direction getBlockDirection() {
        return blockDirection;
    }

    /** Progresso do golpe atual, de 0 (início) a 1 (fim). */
    /** Progresso da janela de acerto (0 a 1); 0 durante a preparação. */
    public double getAttackProgress() {
        return Math.max(0, Math.min(1, 1 - attackTimer / getAttackDuration()));
    }

    public Direction getAttackDirection() {
        return attackDirection;
    }

    /**
     * Aplica dano já calculado. Ignorado durante a invulnerabilidade.
     *
     * @return dano efetivamente aplicado (0 se ignorado)
     */
    public int takeDamage(int amount) {
        if (amount <= 0 || isInvulnerable() || !isAlive()) {
            return 0;
        }
        int applied = Math.min(amount, hp);
        hp -= applied;
        damageTaken += applied;
        invulnerabilityTimer = GameConfig.PLAYER_INVULNERABILITY;
        if (hp == 0) {
            blocking = false;
        }
        return applied;
    }

    /**
     * Aplica dano reduzido por bloqueio. Não concede invulnerabilidade: vários inimigos podem desgastar a defesa.
     *
     * @return dano efetivamente aplicado
     */
    public int takeBlockedDamage(int amount) {
        if (amount <= 0 || !isAlive()) {
            return 0;
        }
        int applied = Math.min(amount, hp);
        hp -= applied;
        damageTaken += applied;
        if (hp == 0) {
            blocking = false;
        }
        return applied;
    }

    /** Invulnerável após sofrer dano (não inclui a esquiva). */
    public boolean isInvulnerable() {
        return invulnerabilityTimer > 0;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    // ---------- Ouro ----------

    /** Ouro coletado na exploração (moedas, baús e recompensas). */
    public void addGold(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Quantidade de ouro negativa");
        }
        wallet.collect(amount);
    }

    /** Ouro disponível para gastar. */
    public int getGold() {
        return wallet.getAvailable();
    }

    /** Carteira com o saldo e as estatísticas de ouro da partida. */
    public Wallet getWallet() {
        return wallet;
    }

    // ---------- Animação e consultas ----------

    /** Quadro de animação atual: 0 parado, 1 e 2 passos da caminhada. */
    public int getAnimationFrame() {
        if (!moving) {
            return 0;
        }
        int phase = (int) (animationTime / FRAME_DURATION) % WALK_CYCLE.length;
        return WALK_CYCLE[phase];
    }

    public double getVelocityX() {
        return velocityX;
    }

    public double getVelocityY() {
        return velocityY;
    }

    public boolean isMoving() {
        return moving;
    }

    public Direction getFacing() {
        return facing;
    }

    public int getHp() {
        return hp;
    }

    public PlayerProgress getProgress() {
        return progress;
    }

    /** Dano total recebido na partida (inclui o que passa pelo bloqueio). */
    public long getDamageTaken() {
        return damageTaken;
    }

    /** Atributos calculados num lugar só (base, evolução, equipamentos, efeitos). */
    public PlayerAttributes getAttributes() {
        return attributes;
    }

    /** Vida máxima efetiva. */
    public int getMaxHp() {
        return attributes.maxHp();
    }

    /**
     * Ataque efetivo: (base + evolução + equipamentos) × poções. A Ressonância multiplica este valor nas habilidades.
     */
    public int getAttack() {
        return attributes.attack();
    }

    /** Defesa efetiva: (base + evolução + armadura + acessório) × poções. Usada no dano recebido. */
    public int getDefense() {
        return attributes.defense();
    }

    /** Ataque sem efeitos de poções. */
    public int getEquipmentAttack() {
        return attributes.equipmentAttack();
    }

    public int getBaseAttack() {
        return (int) Math.round(attributes.base(Attribute.ATTACK));
    }

    public int getBaseDefense() {
        return (int) Math.round(attributes.base(Attribute.DEFENSE));
    }

    public int getBaseMaxHp() {
        return (int) Math.round(attributes.base(Attribute.MAX_HP));
    }

    public Inventory getInventory() {
        return inventory;
    }

    /**
     * Recupera vida sem ultrapassar o máximo.
     *
     * @return quanto foi recuperado
     */
    public int heal(int amount) {
        if (amount <= 0 || !isAlive()) {
            return 0;
        }
        amount = Math.max(1, (int) Math.round(amount * corruption.healingMultiplier()));
        int healed = Math.min(amount, getMaxHp() - hp);
        hp += healed;
        return healed;
    }

    /** Corrupção cristalina acumulada (Cavernas). */
    public PlayerCorruption getCorruption() {
        return corruption;
    }

    /** Restaura a vida e o dano total recebido gravados no ponto de salvamento. */
    public void restoreHealth(int savedHp, long savedDamageTaken) {
        hp = Math.max(1, Math.min(getMaxHp(), savedHp));
        damageTaken = Math.max(0, savedDamageTaken);
    }

    /** Ajusta a vida depois de trocar equipamentos (a vida nunca fica acima do novo máximo). */
    public void onEquipmentChanged() {
        hp = Math.min(hp, getMaxHp());
    }

    /** Velocidade de movimento (atributo, já com efeitos). */
    public double getSpeed() {
        return attributes.value(Attribute.MOVE_SPEED);
    }
}
