package dungeonzero.combat;

import dungeonzero.items.WeaponCategory;

import java.util.EnumSet;
import java.util.Set;

/**
 * Como cada combinação de frequências se manifesta com a arma em mãos (1.3). As três combinações originais
 * continuam as mesmas — Vermelha+Azul perfura, Azul+Cinza controla, Vermelha+Cinza explode em área — mas a forma
 * muda com a categoria: comprimento e largura do feixe, raio e potência da onda, avanço do corpo, segunda onda,
 * tamanho e força do véu. Uma tabela só; as habilidades leem estes números (sem uma implementação por arma).
 */
public enum ResonanceForm {

    // ---------- Vermelha + Azul: perfuração (Ruptura Carmesim) ----------
    PIERCING_CUT(ResonanceCombination.CRIMSON_RUPTURE, "Corte perfurante",
            "O feixe original: a referência das outras formas.", cats(WeaponCategory.SWORD, WeaponCategory.SABER),
            1.0, 1.0, 1.0, 1.0, 0, 1.0, 0, 0, 1.0, 0),
    DASH_SEQUENCE(ResonanceCombination.CRIMSON_RUPTURE, "Sequência de investidas",
            "Avança pelo feixe e corta duas vezes no caminho.", cats(WeaponCategory.DAGGER,
            WeaponCategory.DUAL_BLADES), 0.8, 1.0, 1.0, 0.7, 6, 1.0, 70, 0, 1.0, 0),
    EXTENDED_THRUST(ResonanceCombination.CRIMSON_RUPTURE, "Estocada ampliada",
            "Feixe longo e estreito: alcança o fundo da sala.", cats(WeaponCategory.SPEAR, WeaponCategory.HALBERD,
            WeaponCategory.RAPIER), 1.5, 0.7, 1.0, 1.1, 8, 1.0, 0, 0, 1.0, 0),
    CLEAVING_CUT(ResonanceCombination.CRIMSON_RUPTURE, "Corte que atravessa",
            "Feixe curto e largo que corta tudo no caminho.", cats(WeaponCategory.GREATSWORD, WeaponCategory.AXE),
            0.8, 1.7, 1.0, 1.15, 12, 1.0, 0, 0, 1.0, 0),
    PIERCING_BOLT(ResonanceCombination.CRIMSON_RUPTURE, "Virote perfurante",
            "Um virote de energia muito longo e fino.", cats(WeaponCategory.CROSSBOW), 1.9, 0.6, 1.0, 1.0, 6, 1.0,
            0, 0, 1.0, 0),
    ADVANCE_IMPACT(ResonanceCombination.CRIMSON_RUPTURE, "Avanço com impacto",
            "Avança e explode num impacto curto em volta.", cats(WeaponCategory.GAUNTLETS, WeaponCategory.HAMMER,
            WeaponCategory.FLAIL), 0.6, 1.0, 0.7, 1.1, 18, 1.4, 56, 0, 1.0, 0),
    REAPING_PIERCE(ResonanceCombination.CRIMSON_RUPTURE, "Ceifa perfurante",
            "Feixe com a largura da lâmina curva.", cats(WeaponCategory.SCYTHE), 1.0, 1.3, 1.0, 1.05, 8, 1.0, 0, 0,
            1.0, 0),

    // ---------- Vermelha + Cinza: dano em área (Colapso Titânico) ----------
    IMPACT_WAVE(ResonanceCombination.TITANIC_COLLAPSE, "Onda de impacto",
            "Duas ondas: a segunda vai mais longe.", cats(WeaponCategory.HAMMER), 1.0, 1.0, 1.0, 1.0, 0, 1.0, 0, 1.5,
            1.0, 0),
    RUPTURE_BLOW(ResonanceCombination.TITANIC_COLLAPSE, "Golpe de ruptura",
            "Raio menor, muito mais dano e postura.", cats(WeaponCategory.AXE, WeaponCategory.GREATSWORD,
            WeaponCategory.GAUNTLETS), 1.0, 1.0, 0.75, 1.4, 20, 1.0, 0, 0, 1.0, 0),
    COLLAPSE(ResonanceCombination.TITANIC_COLLAPSE, "Colapso",
            "A onda original: a referência das outras formas.", cats(WeaponCategory.SWORD, WeaponCategory.SABER),
            1.0, 1.0, 1.0, 1.0, 0, 1.0, 0, 0, 1.0, 0),
    CIRCULAR_SWEEP(ResonanceCombination.TITANIC_COLLAPSE, "Varredura circular",
            "Um pouco maior, atinge tudo em volta.", cats(WeaponCategory.SCYTHE, WeaponCategory.DAGGER,
            WeaponCategory.DUAL_BLADES), 1.0, 1.0, 1.1, 1.0, 0, 1.0, 0, 0, 1.0, 0),
    WIDE_CONTROL(ResonanceCombination.TITANIC_COLLAPSE, "Controle amplo",
            "Raio grande e empurrão forte, menos dano.", cats(WeaponCategory.HALBERD, WeaponCategory.SPEAR,
            WeaponCategory.RAPIER, WeaponCategory.CROSSBOW), 1.0, 1.0, 1.25, 0.9, 0, 1.8, 0, 0, 1.0, 0),
    SPIN_EXPANSION(ResonanceCombination.TITANIC_COLLAPSE, "Expansão do giro",
            "Começa curta e se abre numa segunda onda larga.", cats(WeaponCategory.FLAIL), 1.0, 1.0, 0.8, 1.0, 0,
            1.0, 0, 1.45, 1.0, 0),

    // ---------- Azul + Cinza: controle e lentidão (Véu Glacial) ----------
    VEIL(ResonanceCombination.GLACIAL_VEIL, "Véu",
            "O véu original: a referência das outras formas.", cats(WeaponCategory.SWORD), 1.0, 1.0, 1.0, 1.0, 0,
            1.0, 0, 0, 1.0, 0),
    STEP_VEIL(ResonanceCombination.GLACIAL_VEIL, "Véu de passos",
            "Véu menor que dura mais: para quem não para de se mexer.", cats(WeaponCategory.DAGGER,
            WeaponCategory.DUAL_BLADES, WeaponCategory.RAPIER, WeaponCategory.SABER), 1.0, 1.0,
            0.8, 1.0, 0, 1.0, 0, 0, 1.4, 0),
    HEAVY_VEIL(ResonanceCombination.GLACIAL_VEIL, "Véu pesado",
            "Pequeno, mas quase paralisa quem entra.", cats(WeaponCategory.HAMMER, WeaponCategory.FLAIL,
            WeaponCategory.GAUNTLETS, WeaponCategory.AXE, WeaponCategory.GREATSWORD), 1.0, 1.0, 0.85, 1.0, 0, 1.0,
            0, 0, 1.0, 0.15),
    DISTANCE_VEIL(ResonanceCombination.GLACIAL_VEIL, "Véu de distância",
            "Grande e mais leve: segura a linha de quem ataca de longe.", cats(WeaponCategory.SPEAR,
            WeaponCategory.HALBERD, WeaponCategory.CROSSBOW, WeaponCategory.SCYTHE), 1.0, 1.0, 1.35, 1.0, 0, 1.0,
            0, 0, 1.0, -0.08);

    private final ResonanceCombination combination;
    private final String displayName;
    private final String description;
    private final Set<WeaponCategory> categories;
    private final double length;
    private final double width;
    private final double radius;
    private final double damage;
    private final double posture;
    private final double knockback;
    private final double dash;
    private final double secondWave;
    private final double veilDuration;
    private final double veilSlow;

    ResonanceForm(ResonanceCombination combination, String displayName, String description,
                  Set<WeaponCategory> categories, double length, double width, double radius, double damage,
                  double posture, double knockback, double dash, double secondWave, double veilDuration,
                  double veilSlow) {
        this.combination = combination;
        this.displayName = displayName;
        this.description = description;
        this.categories = categories;
        this.length = length;
        this.width = width;
        this.radius = radius;
        this.damage = damage;
        this.posture = posture;
        this.knockback = knockback;
        this.dash = dash;
        this.secondWave = secondWave;
        this.veilDuration = veilDuration;
        this.veilSlow = veilSlow;
    }

    private static Set<WeaponCategory> cats(WeaponCategory first, WeaponCategory... rest) {
        return EnumSet.of(first, rest);
    }

    /** Forma da combinação para a categoria (toda categoria tem uma forma em cada combinação). */
    public static ResonanceForm of(ResonanceCombination combination, WeaponCategory category) {
        WeaponCategory c = category == null ? WeaponCategory.SWORD : category;
        for (ResonanceForm f : values()) {
            if (f.combination == combination && f.categories.contains(c)) {
                return f;
            }
        }
        throw new IllegalStateException("Sem forma para " + combination + " com " + c);
    }

    public ResonanceCombination getCombination() {
        return combination;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /** Comprimento do feixe (×). */
    public double getLength() {
        return length;
    }

    /** Largura do feixe (×). */
    public double getWidth() {
        return width;
    }

    /** Raio da onda ou do véu (×). */
    public double getRadius() {
        return radius;
    }

    /** Dano (×). */
    public double getDamage() {
        return damage;
    }

    /** Postura extra aplicada a cada inimigo atingido. */
    public double getPosture() {
        return posture;
    }

    /** Empurrão (×). */
    public double getKnockback() {
        return knockback;
    }

    /** Avanço do corpo (px) antes do golpe. */
    public double getDash() {
        return dash;
    }

    /** Raio da segunda onda (× raio; 0 = sem segunda onda). */
    public double getSecondWave() {
        return secondWave;
    }

    /** Duração do véu (×). */
    public double getVeilDuration() {
        return veilDuration;
    }

    /** Lentidão extra do véu (soma; pode ser negativa). */
    public double getVeilSlow() {
        return veilSlow;
    }
}
