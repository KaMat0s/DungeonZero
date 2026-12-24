package dungeonzero.items;

import java.util.List;

/**
 * Habilidade característica de cada categoria de arma (1.3), usada com a tecla de habilidade (F).
 * <p>
 * Todas são montadas com as mesmas peças — golpes cronometrados ({@link Strike}), avanço do corpo, postura de aparo —
 * e executadas por um único sistema (combate). Cada uma tem recarga, preparação e recuperação: não dá para repetir
 * sem parar, e o jogador fica comprometido enquanto ela dura.
 */
public enum WeaponAbility {

    OPENING_CUT(WeaponCategory.SWORD, "Corte de abertura",
            "Avança e corta abrindo a guarda: muita postura no alvo.", 6.0, 0.10, 0.45, 46, 0.12, false, 0, 0,
            List.of(new Strike(0.12, HitboxShape.FRONT, 1.1, 40, 1.6, 2.4, 1.4, 2, false, 0))),
    DEVASTATING_ARC(WeaponCategory.GREATSWORD, "Golpe devastador",
            "Preparação longa e um arco enorme que derruba a postura de todos à frente.", 9.0, 0.45, 0.85, 0, 0,
            false, 0, 0,
            List.of(new Strike(0.45, HitboxShape.ARC, 1.35, 210, 2.2, 2.6, 2.0, 0, false, 0))),
    SHADOW_DASH(WeaponCategory.DAGGER, "Investida entre inimigos",
            "Atravessa os inimigos à frente, ferindo cada um, sem receber dano no caminho.", 7.0, 0.0, 0.40, 120,
            0.22, true, 0, 0,
            List.of(new Strike(0.0, HitboxShape.LINE, 4.4, 28, 1.3, 1.2, 0.4, 4, false, 0))),
    BLADE_FLURRY(WeaponCategory.DUAL_BLADES, "Sequência de lâminas",
            "Cinco cortes seguidos à frente em meio segundo.", 7.0, 0.0, 0.62, 0, 0, false, 0, 0,
            List.of(new Strike(0.05, HitboxShape.FRONT, 1.1, 30, 0.55, 0.6, 0.3, 2, false, 0),
                    new Strike(0.15, HitboxShape.FRONT, 1.1, 30, 0.55, 0.6, 0.3, 2, false, 0),
                    new Strike(0.25, HitboxShape.FRONT, 1.1, 30, 0.55, 0.6, 0.3, 2, false, 0),
                    new Strike(0.35, HitboxShape.FRONT, 1.1, 30, 0.55, 0.6, 0.3, 2, false, 0),
                    new Strike(0.47, HitboxShape.FRONT, 1.2, 40, 0.9, 1.2, 1.2, 3, false, 0))),
    RETREATING_SLASH(WeaponCategory.SABER, "Corte em retirada",
            "Recua um passo cortando em arco: abre distância e pune quem avança.", 6.0, 0.0, 0.40, -40, 0.14,
            false, 0, 0,
            List.of(new Strike(0.10, HitboxShape.ARC, 1.3, 150, 1.2, 1.4, 1.6, 3, false, 0))), // 1.4: dano 1,4 → 1,2
    EXECUTION(WeaponCategory.AXE, "Golpe de execução",
            "Machadada pesada; contra inimigos com pouca vida ou postura quebrada, dano muito maior.", 8.0, 0.30,
            0.70, 10, 0.08, false, 0, 0,
            List.of(new Strike(0.30, HitboxShape.FRONT, 1.1, 34, 2.0, 1.8, 1.6, 1, false, 1.75))),
    SEISMIC_IMPACT(WeaponCategory.HAMMER, "Impacto sísmico",
            "Martelo no chão: onda em volta que interrompe e derruba a postura de todos por perto.", 10.0, 0.35,
            0.75, 0, 0, false, 0, 0,
            List.of(new Strike(0.35, HitboxShape.ARC, 2.2, 360, 1.4, 2.2, 2.4, 0, false, 0))),
    PIERCING_THRUST(WeaponCategory.SPEAR, "Estocada penetrante",
            "Estocada longa que atravessa a fila inteira e ignora a guarda frontal.", 7.0, 0.20, 0.55, 18, 0.10,
            false, 0, 0,
            List.of(new Strike(0.20, HitboxShape.LINE, 1.75, 16, 1.7, 1.4, 1.2, 0, true, 0))),
    REAPING_CIRCLE(WeaponCategory.SCYTHE, "Corte circular",
            "Giro completo da foice: atinge tudo em volta.", 8.0, 0.18, 0.60, 0, 0, false, 0, 0,
            List.of(new Strike(0.18, HitboxShape.ARC, 1.15, 360, 1.3, 1.3, 1.4, 0, false, 0))),
    RIPOSTE(WeaponCategory.RAPIER, "Contra-ataque preciso",
            "Guarda de aparo por 0,6 s: o primeiro golpe frontal é aparado e respondido com uma estocada.", 7.0,
            0.0, 0.65, 0, 0, false, 0.60, 2.6, List.of()),
    SWEEP_AND_THRUST(WeaponCategory.HALBERD, "Varredura e estocada",
            "Varre em arco empurrando e, em seguida, estoca longe quem ficou na linha.", 7.0, 0.12, 0.80, 0, 0,
            false, 0, 0,
            List.of(new Strike(0.12, HitboxShape.ARC, 1.1, 180, 1.2, 1.2, 2.0, 0, false, 0),
                    new Strike(0.52, HitboxShape.LINE, 1.6, 16, 1.6, 1.4, 1.2, 3, false, 0))),
    WIDENING_SPIN(WeaponCategory.FLAIL, "Giro crescente",
            "A corrente se solta a cada volta: três giros com alcance cada vez maior.", 9.0, 0.10, 1.05, 0, 0,
            false, 0, 0,
            List.of(new Strike(0.15, HitboxShape.ARC, 0.85, 360, 0.75, 0.8, 1.0, 0, false, 0),
                    new Strike(0.50, HitboxShape.ARC, 1.15, 360, 0.75, 0.8, 1.2, 0, false, 0),
                    new Strike(0.85, HitboxShape.ARC, 1.45, 360, 0.95, 1.2, 1.8, 0, false, 0))),
    PRESSURE_BARRAGE(WeaponCategory.GAUNTLETS, "Sequência de impactos",
            "Quatro socos rápidos e um gancho que quebra a postura.", 7.0, 0.0, 0.72, 14, 0.30, false, 0, 0,
            List.of(new Strike(0.05, HitboxShape.FRONT, 1.1, 26, 0.6, 0.8, 0.2, 1, false, 0),
                    new Strike(0.15, HitboxShape.FRONT, 1.1, 26, 0.6, 0.8, 0.2, 1, false, 0),
                    new Strike(0.25, HitboxShape.FRONT, 1.1, 26, 0.6, 0.8, 0.2, 1, false, 0),
                    new Strike(0.35, HitboxShape.FRONT, 1.1, 26, 0.6, 0.8, 0.2, 1, false, 0),
                    new Strike(0.52, HitboxShape.FRONT, 1.25, 32, 1.5, 3.0, 2.2, 2, false, 0))),
    CHARGED_BOLT(WeaponCategory.CROSSBOW, "Disparo carregado",
            "Carrega 0,6 s e dispara um virote que atravessa todos os inimigos da linha.", 8.0, 0.60, 0.85, 0, 0,
            false, 0, 0,
            List.of(new Strike(0.60, HitboxShape.LINE, 1.0, 14, 2.4, 1.6, 1.0, 0, true, 0)));

    private final WeaponCategory category;
    private final String displayName;
    private final String description;
    private final double cooldown;
    private final double windup;
    private final double duration;
    private final double dash;
    private final double dashSeconds;
    private final boolean dashInvulnerable;
    private final double parryWindow;
    private final double riposteMultiplier;
    private final List<Strike> strikes;

    WeaponAbility(WeaponCategory category, String displayName, String description, double cooldown, double windup,
                  double duration, double dash, double dashSeconds, boolean dashInvulnerable, double parryWindow,
                  double riposteMultiplier, List<Strike> strikes) {
        this.category = category;
        this.displayName = displayName;
        this.description = description;
        this.cooldown = cooldown;
        this.windup = windup;
        this.duration = duration;
        this.dash = dash;
        this.dashSeconds = dashSeconds;
        this.dashInvulnerable = dashInvulnerable;
        this.parryWindow = parryWindow;
        this.riposteMultiplier = riposteMultiplier;
        this.strikes = strikes;
    }

    /** Habilidade da categoria (toda categoria tem uma). */
    public static WeaponAbility of(WeaponCategory category) {
        for (WeaponAbility a : values()) {
            if (a.category == category) {
                return a;
            }
        }
        throw new IllegalArgumentException("Categoria sem habilidade: " + category);
    }

    public WeaponCategory getCategory() {
        return category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /** Recarga (s) depois de usar. */
    public double getCooldown() {
        return cooldown;
    }

    /** Preparação visível antes do primeiro golpe (s). */
    public double getWindup() {
        return windup;
    }

    /** Tempo total em que o jogador fica comprometido (s). */
    public double getDuration() {
        return duration;
    }

    /** Avanço do corpo (px; negativo = recuo). */
    public double getDash() {
        return dash;
    }

    public double getDashSeconds() {
        return dashSeconds;
    }

    /** Sem dano recebido durante o avanço. */
    public boolean isDashInvulnerable() {
        return dashInvulnerable;
    }

    /** Janela da guarda de aparo (s; 0 = sem aparo). */
    public double getParryWindow() {
        return parryWindow;
    }

    /** Dano da resposta ao aparo (× ataque). */
    public double getRiposteMultiplier() {
        return riposteMultiplier;
    }

    public List<Strike> getStrikes() {
        return strikes;
    }

    /**
     * Um golpe cronometrado da habilidade.
     *
     * @param delay       segundos desde o início da habilidade
     * @param reach       alcance (× alcance da arma)
     * @param width       abertura (graus no arco; pixels nas demais formas)
     * @param damage      dano (× golpe comum)
     * @param posture     postura (× postura da categoria)
     * @param knockback   empurrão (× empurrão da categoria)
     * @param maxTargets  alvos (0 = todos na área)
     * @param ignoreGuard atravessa a guarda frontal
     * @param execute     dano extra (fração) contra alvos com até 30% de vida ou postura quebrada
     */
    public record Strike(double delay, HitboxShape shape, double reach, double width, double damage, double posture,
                         double knockback, int maxTargets, boolean ignoreGuard, double execute) {
    }
}
