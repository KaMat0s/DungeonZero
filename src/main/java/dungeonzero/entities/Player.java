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
        if (!blocking && !aimLock) {
            facing = Direction.fromInput(inputX, inputY, facing);
        }
    }

    /** Mira travada da besta (1.4): com o golpe seguro, andar não vira o herói. */
    private boolean aimLock;

    public void setAimLock(boolean lock) {
        aimLock = lock;
    }

    public boolean isAimLocked() {
        return aimLock;
    }

    /**
     * Vira o herói para a direção segurada antes de golpear (1.4): quem segura uma direção e aperta o golpe no mesmo
     * quadro golpeia para onde está apontando, não para onde olhava no quadro anterior. Não vira bloqueando nem já
     * comprometido com um golpe, esquiva ou habilidade.
     */
    public void aimFromInput(double inputX, double inputY) {
        if ((inputX != 0 || inputY != 0) && !blocking && !aimLock && !isAttacking() && !isDodging()
                && abilityTimer <= 0) {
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
        comboWindow = Math.max(0, comboWindow - deltaSeconds);
        abilityCooldown = Math.max(0, abilityCooldown - deltaSeconds);
        sinceBlockStart += deltaSeconds;
        abilityTimer = Math.max(0, abilityTimer - deltaSeconds);
        parryTimer = Math.max(0, parryTimer - deltaSeconds);
        abilityInvulnerability = Math.max(0, abilityInvulnerability - deltaSeconds);
        updateCrossbow(deltaSeconds);
        invulnerabilityTimer = Math.max(0, invulnerabilityTimer - deltaSeconds);
        hurtTimer = Math.max(0, hurtTimer - deltaSeconds);
        potionPoseTimer = Math.max(0, potionPoseTimer - deltaSeconds);
        castPoseTimer = Math.max(0, castPoseTimer - deltaSeconds);
        parryPoseTimer = Math.max(0, parryPoseTimer - deltaSeconds);
        counterReadyTimer = Math.max(0, counterReadyTimer - deltaSeconds);
        boolean swinging = attackTimer > 0;
        sinceStrikeEnd = wasSwinging && !swinging ? 0 : sinceStrikeEnd + deltaSeconds;
        wasSwinging = swinging;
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
        if (buffs.has(dungeonzero.items.BuffType.IMPULSE)) {
            extra += dungeonzero.items.BuffType.IMPULSE_MOMENTUM; // Poção de Impulso
        }
        return 1 + Math.min(MOMENTUM_MAX, MOMENTUM_BASE + extra);
    }

    public boolean isMomentumStrike() {
        return momentumStrike;
    }

    // ---------- Combate ----------

    /** Verdadeiro se o jogador pode golpear: intervalo cumprido, sem bloquear e sem esquivar. */
    public boolean canAttack() {
        // 1.4: a besta vazia ainda golpeia (coronhada); só o virote depende da munição
        return isAlive() && attackCooldown <= 0 && !blocking && !isDodging() && abilityTimer <= 0;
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
        WeaponCategory category = getWeaponCategory();
        comboIndex = special ? 0 : dungeonzero.items.ComboSystem.nextIndex(category, comboIndex, comboWindow > 0);
        comboStep = dungeonzero.items.ComboSystem.moveset(category).get(comboIndex);
        attackWindup = category.getWindupSeconds() + comboStep.extraWindup();
        swingDuration = getAttackDuration() * comboStep.duration();
        attackTimer = attackWindup + swingDuration;
        attackCooldown = getAttackCooldownSeconds() * comboStep.recovery();
        comboWindow = attackCooldown + dungeonzero.items.ComboSystem.WINDOW;
        specialAttack = special;
        leftHandStrike = !leftHandStrike;
        momentumStrike = momentumTimer > 0 && !special;
        momentumTimer = 0;
        counterStrike = counterReadyTimer > 0 && !special;
        counterReadyTimer = 0;
        return true;
    }

    // ---------- 1.4.1: quadros do bloqueio perfeito e do contra-ataque ----------

    public static final double PARRY_POSE_SECONDS = 0.3;
    private double parryPoseTimer;
    private double counterReadyTimer;
    private boolean counterStrike;

    /** Bloqueio perfeito: quadro do desvio e o próximo golpe (dentro da janela) vira o contra-ataque. */
    public void playParryPose(double counterWindow) {
        parryPoseTimer = PARRY_POSE_SECONDS;
        counterReadyTimer = Math.max(counterReadyTimer, counterWindow);
    }

    public boolean isParryPose() {
        return parryPoseTimer > 0;
    }

    public double getParryPoseProgress() {
        return 1 - parryPoseTimer / PARRY_POSE_SECONDS;
    }

    /** O golpe atual começou dentro da janela aberta pelo bloqueio perfeito (quadros do contra-ataque). */
    public boolean isCounterStrike() {
        return counterStrike && isSwinging();
    }

    /** Tempo de bloqueio contínuo (quadro de erguer a guarda, depois o de segurar). */
    public double getBlockTime() {
        return blocking ? sinceBlockStart : 0;
    }

    /** Progresso do quadro de recuperação depois do golpe (0 a 1). */
    public double getRecoveryProgress() {
        return Math.min(1, sinceStrikeEnd / RECOVERY_POSE_SECONDS);
    }

    public double getPotionPoseProgress() {
        return 1 - potionPoseTimer / POTION_POSE_SECONDS;
    }

    public double getCastPoseProgress() {
        return 1 - castPoseTimer / CAST_POSE_SECONDS;
    }

    public double getHurtPoseProgress() {
        return 1 - hurtTimer / HURT_POSE_SECONDS;
    }

    /** Tempo de caminhada contínua (quadros da caminhada/corrida). */
    public double getAnimationTime() {
        return animationTime;
    }

    /** Velocidade atual sobre a velocidade base (corrida a partir de 1,15). */
    public double getSpeedRatio() {
        double base = attributes.base(Attribute.MOVE_SPEED);
        return base <= 0 ? 1 : attributes.value(Attribute.MOVE_SPEED) / base;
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

    // ---------- Habilidade da arma (1.3) ----------

    private double abilityCooldown;
    private double abilityTimer;
    private double abilityDuration;
    private double parryTimer;
    private double abilityInvulnerability;
    private dungeonzero.items.WeaponAbility activeAbility;

    /** Pode usar a habilidade da arma: vivo, recarga cumprida, sem golpe, esquiva, bloqueio ou outra habilidade. */
    public boolean canUseAbility() {
        return isAlive() && abilityCooldown <= 0 && abilityTimer <= 0 && !isAttacking() && !isDodging() && !blocking;
    }

    /** Começa a habilidade (o sistema de combate executa os golpes). @return falso se não pode agora */
    public boolean beginAbility(dungeonzero.items.WeaponAbility ability) {
        if (!canUseAbility()) {
            return false;
        }
        activeAbility = ability;
        attackDirection = facing;
        abilityTimer = ability.getDuration();
        abilityDuration = ability.getDuration();
        abilityCooldown = ability.getCooldown() * cooldownScale;
        parryTimer = ability.getParryWindow();
        abilityInvulnerability = ability.isDashInvulnerable() ? ability.getDashSeconds() : 0;
        resetCombo();
        return true;
    }

    /** Fator de recarga das habilidades (sinergias e modificações; 1 = normal). */
    private double cooldownScale = 1.0;

    public void setAbilityCooldownScale(double scale) {
        cooldownScale = Math.max(0.5, Math.min(1.5, scale));
    }

    /** Habilidade em andamento (o jogador fica comprometido com ela). */
    public boolean isUsingAbility() {
        return abilityTimer > 0;
    }

    public dungeonzero.items.WeaponAbility getActiveAbility() {
        return abilityTimer > 0 ? activeAbility : null;
    }

    /** Segundos desde o começo da habilidade em andamento. */
    public double getAbilityElapsed() {
        return abilityDuration - abilityTimer;
    }

    public double getAbilityCooldown() {
        return abilityCooldown;
    }

    /** Restaura a recarga (salvamento). */
    public void restoreAbilityCooldown(double seconds) {
        abilityCooldown = Math.max(0, seconds);
    }

    /** Guarda de aparo ativa (Rapier). */
    public boolean isParrying() {
        return parryTimer > 0;
    }

    /** O aparo aconteceu: encerra a guarda. */
    public void endParry() {
        parryTimer = 0;
    }

    /** Interrompe a habilidade (troca de sala, derrota). */
    public void cancelAbility() {
        abilityTimer = 0;
        parryTimer = 0;
        abilityInvulnerability = 0;
        activeAbility = null;
    }

    // ---------- Besta: virotes e recarga (1.3) ----------

    /** Virotes por carga e tempos de recarga (vazia; parcial depois de um tempo sem disparar). */
    public static final int CROSSBOW_MAGAZINE = 4; // 1.4: era 3 (arena de armas)
    public static final double CROSSBOW_RELOAD = 1.1; // 1.4: era 1,5
    public static final double CROSSBOW_IDLE_RELOAD = 1.2;
    private int bolts = CROSSBOW_MAGAZINE;
    private double reloadTimer;
    private double sinceShot;

    private void updateCrossbow(double dt) {
        sinceShot += dt;
        if (reloadTimer > 0) {
            reloadTimer = Math.max(0, reloadTimer - dt);
            if (reloadTimer == 0) {
                bolts = getMagazine();
            }
        } else if (bolts < getMagazine() && sinceShot >= CROSSBOW_IDLE_RELOAD) {
            reloadTimer = getReloadSeconds() * 0.6; // completa a carga parcial sem precisar esvaziar
        } else if (bolts > getMagazine()) {
            bolts = getMagazine(); // trocou para uma besta de carga menor
        }
    }

    /** Gasta um virote; vazia, começa a recarga. @return falso sem virote */
    public boolean consumeBolt() {
        if (bolts <= 0) {
            return false;
        }
        bolts--;
        sinceShot = 0;
        reloadTimer = 0;
        if (bolts == 0) {
            reloadTimer = getReloadSeconds();
        }
        return true;
    }

    private boolean drum() {
        Weapon w = getWeapon();
        return w != null && w.getEffect() == dungeonzero.items.WeaponEffect.DRUM;
    }

    /** Virotes por carga da besta equipada (Besta de Bronze: 5). */
    public int getMagazine() {
        return drum() ? dungeonzero.items.WeaponEffect.DRUM_MAGAZINE : CROSSBOW_MAGAZINE;
    }

    /** Recarga completa da besta equipada. */
    public double getReloadSeconds() {
        return CROSSBOW_RELOAD * (drum() ? dungeonzero.items.WeaponEffect.DRUM_RELOAD : 1.0);
    }

    public int getBolts() {
        return bolts;
    }

    /** Recarregando a besta (janela que os inimigos aprendem a explorar). */
    public boolean isReloading() {
        return reloadTimer > 0;
    }

    public double getReloadTimer() {
        return reloadTimer;
    }

    // ---------- Sequências de golpes (1.3) ----------

    private int comboIndex = -1;
    private double comboWindow;
    private dungeonzero.items.ComboSystem.ComboStep comboStep =
            dungeonzero.items.ComboSystem.moveset(WeaponCategory.SWORD).get(0);
    private double swingDuration = GameConfig.PLAYER_ATTACK_DURATION;

    /** Golpe da sequência em andamento (ou o último dado). */
    public dungeonzero.items.ComboSystem.ComboStep getComboStep() {
        return comboStep;
    }

    /** Índice do golpe atual na sequência (0 = primeiro). */
    public int getComboIndex() {
        return Math.max(0, comboIndex);
    }

    /** Ainda dá para emendar o próximo golpe da sequência. */
    public boolean isComboWindowOpen() {
        return comboWindow > 0;
    }

    /** Recomeça a sequência (esquiva, bloqueio, dano recebido, troca de arma ou de sala). */
    public void resetCombo() {
        comboIndex = -1;
        comboWindow = 0;
    }

    /** Alcance do golpe atual (arma × golpe da sequência). */
    public double getStepReach() {
        return getAttackReach() * comboStep.reach();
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
        return attackTimer > 0 || abilityTimer > 0;
    }

    /** Golpe comum em andamento (preparação ou acerto), sem contar habilidades de arma. */
    public boolean isSwinging() {
        return attackTimer > 0;
    }

    /** Preparando o golpe (ainda não acerta). */
    public boolean isAttackWindingUp() {
        return attackTimer > swingDuration;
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
        return 1 - (attackTimer - swingDuration) / attackWindup;
    }

    public boolean isSpecialAttack() {
        return specialAttack;
    }

    // ---------- Esquiva ----------

    /** Pode esquivar: vivo, fora do intervalo de recarga, sem bloquear, sem golpear e sem esquiva em curso. */
    public boolean canDodge() {
        return isAlive() && dodgeCooldown <= 0 && !blocking && !isAttacking() && !isDodging() && abilityTimer <= 0;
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
        resetCombo();
        dodgeElapsed = 0;
        dodgeCooldown = attributes.value(Attribute.DODGE_RECOVERY) * dodgeRecoveryScale;
        dodgeOrigin = getBounds();
        perfectDodgeAwarded = false;
        specialDodge = special;
    }

    public boolean isDodging() {
        return dodgeRemaining > 0;
    }

    /** Invulnerável na parte inicial da esquiva (ou no avanço de uma habilidade que atravessa inimigos). */
    public boolean isDodgeInvulnerable() {
        return (isDodging() && dodgeElapsed < GameConfig.DODGE_INVULNERABILITY) || abilityInvulnerability > 0;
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
        return isAlive() && !isDodging() && !isAttacking() && abilityTimer <= 0;
    }

    /** Entra ou sai da postura defensiva. A direção de defesa fica travada na orientação atual. */
    public void setBlocking(boolean value) {
        if (value && !blocking) {
            blockDirection = facing;
            resetCombo();
            // erguer a guarda de novo logo depois não vale como bloqueio perfeito (sem "metralhar" a tecla)
            perfectBlockAllowed = sinceBlockStart >= PERFECT_BLOCK_REARM;
            sinceBlockStart = 0;
        }
        blocking = value && isAlive();
    }

    public boolean isBlocking() {
        return blocking;
    }

    /** Bloqueio perfeito (1.3): guarda erguida no máximo este tempo antes do golpe. */
    public static final double PERFECT_BLOCK_WINDOW = 0.20;
    /** Tempo mínimo entre duas guardas para a segunda poder ser perfeita. */
    public static final double PERFECT_BLOCK_REARM = 0.60;
    private double sinceBlockStart = 10;
    private boolean perfectBlockAllowed = true;

    /** A guarda foi erguida agora há pouco: o golpe que chegar é um bloqueio perfeito. */
    public boolean isPerfectBlockTiming() {
        return blocking && perfectBlockAllowed && sinceBlockStart <= getPerfectBlockWindow();
    }

    /** Janela do bloqueio perfeito com poção e encantamento (1.3). */
    public double getPerfectBlockWindow() {
        return PERFECT_BLOCK_WINDOW + perfectBlockBonus
                + (buffs.has(dungeonzero.items.BuffType.STABILITY) ? dungeonzero.items.BuffType.STABILITY_PERFECT_WINDOW
                : 0);
    }

    private double perfectBlockBonus;
    /** Recarga da esquiva (×) vinda do Passo Exato (1.3). */
    private double dodgeRecoveryScale = 1.0;

    public void setDodgeRecoveryScale(double scale) {
        dodgeRecoveryScale = Math.max(0.5, Math.min(1.5, scale));
    }

    /** Janela extra do bloqueio perfeito vinda da Guarda Exata (encantamento da Chrys). */
    public void setPerfectBlockBonus(double seconds) {
        perfectBlockBonus = Math.max(0, Math.min(0.2, seconds));
    }

    public Direction getBlockDirection() {
        return blockDirection;
    }

    /** Progresso do golpe atual, de 0 (início) a 1 (fim). */
    /** Progresso da janela de acerto (0 a 1); 0 durante a preparação. */
    public double getAttackProgress() {
        return Math.max(0, Math.min(1, 1 - attackTimer / swingDuration));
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
        hurtTimer = HURT_POSE_SECONDS;
        resetCombo(); // apanhar quebra a sequência
        if (hp == 0) {
            blocking = false;
            killedBy = damageSource;
        }
        return applied;
    }

    /** Recuo visível depois de apanhar (só animação). */
    public static final double HURT_POSE_SECONDS = 0.18;
    private double hurtTimer;

    // ---------- poses curtas (1.4, só animação) ----------

    public static final double POTION_POSE_SECONDS = 0.45;
    public static final double CAST_POSE_SECONDS = 0.35;
    /** Recuperação visível depois do acerto (quadro de recuperação). */
    public static final double RECOVERY_POSE_SECONDS = 0.16;
    private double potionPoseTimer;
    private double castPoseTimer;
    private double sinceStrikeEnd = 10;
    private boolean wasSwinging;

    /** Bebeu uma poção (quadro com o frasco na boca). */
    public void playPotionPose() {
        potionPoseTimer = POTION_POSE_SECONDS;
    }

    /** Liberou uma habilidade de Ressonância (quadro com as mãos acesas). */
    public void playCastPose() {
        castPoseTimer = CAST_POSE_SECONDS;
    }

    public boolean isPotionPose() {
        return potionPoseTimer > 0;
    }

    public boolean isCastPose() {
        return castPoseTimer > 0;
    }

    /** Logo depois do acerto do golpe comum (quadro de recuperação). */
    public boolean isRecoveryPose() {
        return isAlive() && !isSwinging() && sinceStrikeEnd < RECOVERY_POSE_SECONDS;
    }

    public boolean isHurtPose() {
        return hurtTimer > 0;
    }

    /** Quem está causando o dano que vai ser aplicado agora (null = não identificado). */
    private String damageSource;
    /** Causa da derrota, quando identificável (tela de derrota). */
    private String killedBy;

    /** Anota a origem do próximo dano (nome do inimigo ou do perigo); null limpa. */
    public void setDamageSource(String source) {
        damageSource = source;
    }

    /** Inimigo ou perigo que causou a derrota, ou null se não foi possível identificar. */
    public String getKilledBy() {
        return killedBy;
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
            killedBy = damageSource;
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
    /**
     * Golpe derradeiro (1.4): o chefe caiu no mesmo quadro em que o herói cairia — o herói fica de pé com 1 de vida.
     * Só vale com a vida em zero; não cura quem está vivo.
     */
    public void surviveLastBlow() {
        if (hp <= 0) {
            hp = 1;
            killedBy = null;
        }
    }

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
