package dungeonzero.items;

/** Efeito especial de uma arma. */
public enum WeaponEffect {
    NONE("Nenhum", ResonanceBonus.NONE),
    /** Espada da Ressonância: +15% de dano nas habilidades especiais. Não gera frequências. */
    RESONANCE_FOCUS("Habilidades de Ressonância: +15% de dano", new ResonanceBonus(0, 0.15, 0)),
    /** Martelo Titânico: recompensa quem quebra a postura primeiro. */
    SHATTER("+35% de dano em inimigos com a postura quebrada ou atordoados", ResonanceBonus.NONE),
    /** Foice Espectral: sustento pela quebra de postura (troca dano por recuperação). */
    REAPER("Quebrar a postura de um inimigo cura 8% da vida máxima", ResonanceBonus.NONE),
    /** Lâmina do Abismo: pressão de postura muito maior. */
    SUNDER("+50% de pressão na postura dos inimigos", ResonanceBonus.NONE),
    /** Malho de Prensa (Fundição): a quebra de postura solta um impacto em volta do alvo. */
    AFTERSHOCK("Quebrar a postura solta um impacto em volta do alvo (40% do ataque)", ResonanceBonus.NONE),
    /** Lâminas de Relé (Fundição): golpes em metal recarregam os relés da sala. */
    RELAY_CHARGE("Golpes em inimigos metálicos recarregam os relés da sala (-0,8 s por golpe)", ResonanceBonus.NONE),
    /** Lança de Cobre (Fundição): conduz contra metal. */
    CONDUCTOR("+25% de dano em inimigos metálicos", ResonanceBonus.NONE),
    // ---------- 1.3: armas novas ----------
    /** Espada do Sentinela: contra-ataque depois do bloqueio. */
    SENTINEL("Até 1,2 s depois de bloquear um golpe: +30% de dano e +50% de postura", ResonanceBonus.NONE),
    /** Adagas do Silêncio: golpes em quem não está lutando ou está desequilibrado. */
    SILENT("+40% de dano em inimigos que ainda não te viram ou estão atordoados", ResonanceBonus.NONE),
    /** Machado Sepulcral: pressão ofensiva a cada abate. */
    GRAVE("Cada inimigo derrotado nos últimos 4 s: +10% de dano (até +30%)", ResonanceBonus.NONE),
    /** Rapier do Juramento: precisão premiada. */
    OATH("Esquiva perfeita: o próximo golpe é crítico garantido", ResonanceBonus.NONE),
    /** Lança do Vigia: ponta da lança. */
    WATCH("+20% de dano em inimigos a mais de 60 px (golpe com a ponta)", ResonanceBonus.NONE),
    /** Lâmina do Cristal Partilhado: estilhaço no fim da sequência. */
    SHARD("O último golpe da sequência lança um estilhaço noutro inimigo próximo (50% do dano)", ResonanceBonus.NONE),
    /** Garras da Corrupção: corrosão. */
    CORRODE("Golpes corroem: o alvo recebe +15% de dano de todas as fontes por 3 s", ResonanceBonus.NONE),
    /** Foice do Abismo Cristalino: quanto mais alvos, mais fundo o corte. */
    CROWD("Cada inimigo além do primeiro no mesmo golpe: +12% de dano (até +36%)", ResonanceBonus.NONE),
    /** Martelo de Obsidiana: interrupção garantida. */
    OBSIDIAN("Interrompe qualquer preparação de inimigos comuns (ignora a resistência; chefes não)",
            ResonanceBonus.NONE),
    /** Alabarda Profanada: empurrar contra a parede. */
    PIN("Inimigo empurrado contra parede ou pilar fica atordoado por 0,6 s", ResonanceBonus.NONE),
    /** Besta do Vazio: virotes perfurantes. */
    PIERCE("Virotes atravessam o primeiro inimigo e atingem o seguinte (60% do dano)", ResonanceBonus.NONE),
    /** Espadão das Esporas: esporos na quebra de postura. */
    SPORES("Quebrar a postura solta esporos: inimigos a até 70 px ficam atordoados 0,5 s", ResonanceBonus.NONE),
    /** Espada Condutora: carga elétrica. */
    CHARGE("A cada 4 acertos, o próximo golpe solta um arco em até 3 inimigos próximos (50%)", ResonanceBonus.NONE),
    /** Manoplas de Pressão: quebra-guarda. */
    GUARDBREAK("Golpes em guarda erguida passam 70% do dano (em vez de 40%) e dobram a postura",
            ResonanceBonus.NONE),
    /** Mangual de Escória: queimadura. */
    IGNITE("Golpes queimam: 3 pulsos de 15% do ataque em 3 s (não acumula)", ResonanceBonus.NONE),
    /** Rapier de Mercúrio: mobilidade que recarrega a habilidade. */
    MERCURY("Esquiva perfeita recarrega 2 s da habilidade da arma", ResonanceBonus.NONE),
    /** Alabarda de Sobrecarga: arma das frequências. */
    OVERCHARGE("Com uma frequência ativa: +35% de dano; sem nenhuma: -10%", ResonanceBonus.NONE),
    /** Besta de Bronze: carga maior. */
    DRUM("Carga de 5 virotes; a recarga completa leva 20% a mais", ResonanceBonus.NONE),
    /** Martelo de Varkos (lendário): onda de prensa. */
    PRESS_WAVE("O golpe final da sequência e a habilidade soltam uma onda de prensa: 60% do dano em 80 px",
            ResonanceBonus.NONE),
    /** Martelo do Núcleo (lendário): pulso de cristal a cada três golpes que acertam. */
    CORE_PULSE("A cada 3 golpes que acertam, o núcleo pulsa: 40% do dano em até 4 inimigos a 70 px e"
            + " os atingidos ficam corroídos", ResonanceBonus.NONE),
    // ---------- 1.4 ----------
    /** Adaga de Cristal Partido: o flanco abre um corte. */
    LACERATE("Golpe pelo flanco abre um corte: 3 pulsos de 12% do ataque em 3 s (renova)", ResonanceBonus.NONE),
    /** Estilete de Cobre: golpe logo depois de esquivar. */
    AMBUSH("Golpe até 0,6 s depois de uma esquiva: crítico garantido (uma vez por esquiva)", ResonanceBonus.NONE);

    public static final double LACERATE_TICK = 0.12;
    public static final double AMBUSH_WINDOW = 0.6;

    public static final int CORE_PULSE_HITS = 3;
    public static final double CORE_PULSE_DAMAGE = 0.4;
    public static final double CORE_PULSE_RANGE = 70;

    public static final double AFTERSHOCK_RADIUS = 70;
    public static final double AFTERSHOCK_DAMAGE = 0.4;
    public static final double RELAY_CHARGE_SECONDS = 0.8;
    public static final double CONDUCTOR_MULTIPLIER = 1.25;
    public static final double SHATTER_MULTIPLIER = 1.35;
    public static final double REAPER_HEAL = 0.08;
    public static final double SUNDER_MULTIPLIER = 1.5;
    public static final double SENTINEL_WINDOW = 1.2;
    public static final double SENTINEL_DAMAGE = 1.30;
    public static final double SENTINEL_POSTURE = 1.5;
    public static final double SILENT_DAMAGE = 1.40;
    public static final double GRAVE_PER_KILL = 0.10;
    public static final double GRAVE_MAX = 0.30;
    public static final double GRAVE_WINDOW = 4.0;
    public static final double WATCH_DISTANCE = 60;
    public static final double WATCH_DAMAGE = 1.20;
    public static final double SHARD_DAMAGE = 0.5;
    public static final double SHARD_RANGE = 110;
    public static final double CORRODE_DAMAGE = 1.15;
    public static final double CORRODE_SECONDS = 3.0;
    public static final double CROWD_PER_TARGET = 0.12;
    public static final double CROWD_MAX = 0.36;
    public static final double PIN_STUN = 0.6;
    public static final double PIERCE_DAMAGE = 0.6;
    public static final double SPORES_RADIUS = 70;
    public static final double SPORES_STUN = 0.5;
    public static final int CHARGE_HITS = 4;
    public static final double CHARGE_DAMAGE = 0.5;
    public static final double CHARGE_RANGE = 120;
    public static final double GUARDBREAK_PASS = 0.7;
    public static final double IGNITE_TICK = 0.15;
    public static final double MERCURY_SECONDS = 2.0;
    public static final double OVERCHARGE_ON = 1.35;
    public static final double OVERCHARGE_OFF = 0.90;
    public static final int DRUM_MAGAZINE = 5;
    public static final double DRUM_RELOAD = 1.2;
    public static final double PRESS_WAVE_DAMAGE = 0.6;
    public static final double PRESS_WAVE_RADIUS = 80;

    private final String description;
    private final ResonanceBonus resonanceBonus;

    WeaponEffect(String description, ResonanceBonus resonanceBonus) {
        this.description = description;
        this.resonanceBonus = resonanceBonus;
    }

    public String getDescription() {
        return description;
    }

    public ResonanceBonus getResonanceBonus() {
        return resonanceBonus;
    }
}
