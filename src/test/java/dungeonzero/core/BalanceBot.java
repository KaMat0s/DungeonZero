package dungeonzero.core;

import dungeonzero.items.Chest;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.items.Accessory;
import dungeonzero.items.Armor;
import dungeonzero.items.ArmorClass;
import dungeonzero.items.Attribute;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.shop.ForgeSystem;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.Upgrade;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Bot de balanceamento: joga o jogo de verdade (GameManager, combate, IA, XP, loot, corrupção e chefes reais)
 * apertando teclas pelo InputHandler, com 8 perfis de jogador do documento da expansão.
 * <p>
 * Simplificações, todas declaradas no relatório: a navegação entre salas é feita colocando o jogador na entrada
 * de cada sala (não anda pelos corredores); as compras são feitas direto nos sistemas (forja da Chloe e poções do
 * Luke) em vez de pela interface; a coleta de itens é automática ao fim da sala. O bot reage a ataques
 * anunciados com uma probabilidade (habilidade do perfil) e não lê nada que o jogador real não veja.
 * <p>
 * Uso: {@code java -cp <classes de teste e main> dungeonzero.core.BalanceBot <saida.md> [seeds] [andarFinal]}
 */
public final class BalanceBot {

    private static final double DT = 1 / 60.0;
    private static final double ROOM_TIMEOUT = 180;

    /**
     * Os 9 perfis da etapa 9. Todos com a mesma habilidade de reação (0,70): só a estratégia muda.
     * <ul>
     *   <li>STARTER_RAW: espada inicial, sem forja e sem trocar equipamento;</li>
     *   <li>STARTER_FORGED: espada inicial aprimorada na forja (sem trocar equipamento);</li>
     *   <li>BALANCED, OFFENSIVE, DEFENSIVE, MOBILITY: troca equipamento pelo critério do perfil e forja a arma;</li>
     *   <li>RESONANT: além disso, gera frequências de propósito (bloqueia para o cinza, esquiva para o azul) e guarda
     *       a habilidade preparada para o momento certo (vários inimigos no raio, chefe ou cristal);</li>
     *   <li>POOR: dos achados, só equipamento comum; caminho de recuperação pela loja da Chloe e pela forja;</li>
     *   <li>HIGH_RARITY: recebe o melhor equipamento raro/épico/lendário do andar, forja a arma.</li>
     * </ul>
     * Todos sobem de nível igual (a progressão de nível independe da de equipamento) e compram poções do Luke.
     */
    enum Profile {
        STARTER_RAW("Espada inicial sem forja", 0.70),
        STARTER_FORGED("Espada inicial com forja", 0.70),
        BALANCED("Evolução equilibrada", 0.70),
        OFFENSIVE("Build ofensiva", 0.70),
        DEFENSIVE("Build defensiva", 0.70),
        MOBILITY("Build de mobilidade", 0.70),
        RESONANT("Ressonâncias intencionais", 0.70),
        POOR("Recompensas desfavoráveis", 0.70),
        HIGH_RARITY("Raridade elevada", 0.70);

        final String label;
        final double skill;

        Profile(String label, double skill) {
            this.label = label;
            this.skill = skill;
        }
    }

    /** Medidas de um andar. */
    static final class FloorStats {
        int floor;
        double combatSeconds;
        int rooms;
        int damageTaken;
        int potionsUsed;
        int enemiesKilled;
        double bossSeconds = -1;
        int bossDamage;
        int bossPotions;
        int level;
        int attack;
        int defense;
        int maxHp;
        String weapon;
        boolean died;
        boolean timeout;
        String deathRoom = "";
        String weaponCategory = "-";
        int postureBreaks;
        int abilities;
        int goldCollected;
        int goldSpent;
        int forgeSpent;
    }

    /** Resultado de uma partida. */
    static final class RunResult {
        Profile profile;
        long seed;
        final List<FloorStats> floors = new ArrayList<>();
        boolean victory;
        int deathFloor;
        String note = "";
        /** Expedição com checkpoints (retomadas) ou clássica (morte permanente). */
        boolean checkpoints;
        /** Retomadas de checkpoint usadas (0 = vitória limpa). */
        int resumes;
        int relaysUsed;
        int eventsChosen;
        int trialsWon;
        /** Andares em que morreu antes de retomar (uma entrada por derrota). */
        final List<Integer> deathFloors = new ArrayList<>();
        int weaponAbilities;
        int perfectBlocks;
        int perfectDodges;
        int counters;
        int cadencePulses;
        int salvaged;
    }

    /** Retomadas máximas por expedição no modo com checkpoints (a simulação desiste depois disso). */
    static final int MAX_RESUMES = 6;

    private final Profile profile;
    private final double skill;
    private final long seed;
    private final InputHandler input = new InputHandler();
    private final GameManager game;
    private final Random rnd;
    private final Set<Integer> held = new HashSet<>();
    private final Set<Long> reacted = new HashSet<>();
    private double unstuckTimer;
    private double unstuckX;
    private double unstuckY;
    private double lastX;
    private double lastY;
    private double stillTime;
    private double dodgeHold;
    private int potionsUsed;
    private final NavigationSystem nav = new NavigationSystem(1);
    /** Chamado depois de cada quadro de combate (medições de desempenho); null = nada. */
    java.util.function.Consumer<GameManager> frameHook;
    private NavigationPath path;
    private double repath;

    BalanceBot(Profile profile, long seed) {
        this(profile, seed, profile.skill);
    }

    BalanceBot(Profile profile, long seed, double skill) {
        this(profile, seed, skill, false);
    }

    private final boolean checkpoints;
    /** Arena de armas (1.4): a arma equipada não é trocada pelo que o bot achar no andar. */
    boolean lockWeapon;

    /** Bot com uma pasta de salvamento própria (arena de armas e de chefes: grava e recarrega o mesmo ponto). */
    BalanceBot(Profile profile, long seed, java.nio.file.Path dir) {
        this(profile, seed, dir, profile.skill, resonanceConfig());
    }

    /** Arena de ressonância (1.4.4): pasta própria, habilidade e configuração da ressonância escolhidas. */
    BalanceBot(Profile profile, long seed, java.nio.file.Path dir, double skill,
               dungeonzero.combat.ResonanceConfig config) {
        this.skill = skill;
        this.profile = profile;
        this.seed = seed;
        this.checkpoints = true;
        this.game = new GameManager(input, config,
                new dungeonzero.systems.OptionsStore(dir.resolve("options.properties")));
        this.rnd = new Random(seed * 31 + profile.ordinal());
    }

    /** Chamado no começo de cada andar da partida (arena de ressonância: grava o ponto de partida); null = nada. */
    java.util.function.Consumer<BalanceBot> floorStartHook;

    GameManager game() {
        return game;
    }

    /** Entrada que o gerenciador usa (a ferramenta de diagnóstico passa o teclado da janela para ela). */
    InputHandler input() {
        return input;
    }

    /** Joga só o andar atual (arena). */
    FloorStats playCurrentFloor() {
        useEvents();
        return playFloor();
    }

    /**
     * @param checkpoints expedição com checkpoints (precisa de disco: usa uma pasta temporária) ou clássica
     */
    BalanceBot(Profile profile, long seed, double skill, boolean checkpoints) {
        this.skill = skill;
        this.profile = profile;
        this.seed = seed;
        this.checkpoints = checkpoints;
        dungeonzero.systems.OptionsStore store;
        try {
            store = checkpoints ? new dungeonzero.systems.OptionsStore(java.nio.file.Files
                    .createTempDirectory("dz-bot").resolve("options.properties"))
                    : new dungeonzero.systems.OptionsStore(null);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        this.game = new GameManager(input, resonanceConfig(), store);
        this.rnd = new Random(seed * 31 + profile.ordinal());
    }

    // ---------- teclado ----------

    private void hold(int key, boolean on) {
        if (on && held.add(key)) {
            input.keyPressed(key);
        } else if (!on && held.remove(key)) {
            input.keyReleased(key);
        }
    }

    private void tap(int key) {
        input.keyPressed(key);
        input.keyReleased(key);
    }

    private void move(double dx, double dy) {
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            hold(KeyEvent.VK_D, false);
            hold(KeyEvent.VK_A, false);
            hold(KeyEvent.VK_W, false);
            hold(KeyEvent.VK_S, false);
            return;
        }
        dx /= len;
        dy /= len;
        hold(KeyEvent.VK_D, dx > 0.38);
        hold(KeyEvent.VK_A, dx < -0.38);
        hold(KeyEvent.VK_S, dy > 0.38);
        hold(KeyEvent.VK_W, dy < -0.38);
    }

    /** 1.4.3 (medição de quadros): quem avança o jogo é o loop da janela; o bot só decide as teclas. */
    private boolean externalUpdate;

    /** Decide as teclas de um quadro na sala atual sem avançar o jogo (usado com o loop real da janela). */
    void drive() {
        externalUpdate = true;
        Room room = game.getCurrentRoom();
        if (room != null && (game.getState() == GameState.PLAYING || game.getState() == GameState.LEVEL_UP)) {
            step(room);
        }
    }

    void releaseAll() {
        for (Integer k : new ArrayList<>(held)) {
            hold(k, false);
        }
    }

    // ---------- partida ----------

    RunResult play(int lastFloor) {
        RunResult result = new RunResult();
        result.profile = profile;
        result.seed = seed;
        result.checkpoints = checkpoints;
        if (checkpoints) {
            game.newGame(ExpeditionMode.EXPEDITION);
        }
        game.newGame(seed);
        game.forceState(GameState.PLAYING);
        try {
            return playFloors(result, lastFloor);
        } finally {
            result.weaponAbilities = game.getStatistics().getWeaponAbilityUses();
            result.perfectBlocks = game.getStatistics().getPerfectBlocks();
            result.perfectDodges = game.getStatistics().getPerfectDodges();
            result.counters = game.getStatistics().getCounterAttacks();
            result.cadencePulses = game.getStatistics().getCadencePulses();
            result.salvaged = salvaged;
            result.relaysUsed = game.getFoundryActivations();
            result.eventsChosen = game.getEventsChosen();
            result.trialsWon = game.getTrialsWon();
        }
    }

    private RunResult playFloors(RunResult result, int lastFloor) {
        while (true) {
            int floor = game.getFloorNumber();
            if (floorStartHook != null) {
                floorStartHook.accept(this);
            }
            useEvents();
            FloorStats fs = playFloor();
            result.floors.add(fs);
            if (fs.died && checkpoints && result.resumes < MAX_RESUMES && game.hasCheckpoint()) {
                // Retoma do checkpoint: a linha do tempo volta ao andar do checkpoint (os andares refeitos substituem
                // os da tentativa perdida, para cada andar ter uma linha só).
                releaseAll();
                if (game.resumeFromCheckpoint()) {
                    result.resumes++;
                    result.deathFloors.add(floor);
                    game.forceState(GameState.PLAYING);
                    while (result.floors.size() >= game.getFloorNumber()) {
                        result.floors.remove(result.floors.size() - 1);
                    }
                    continue;
                }
            }
            if (fs.died) {
                result.deathFloor = floor;
                return result;
            }
            if (game.getState() == GameState.VICTORY) {
                result.victory = true;
                return result;
            }
            if (fs.timeout) {
                result.note = "tempo esgotado numa sala do andar " + floor;
                result.deathFloor = floor;
                return result;
            }
            int spentBeforeShop = game.getPlayer().getWallet().getSpent();
            forgeSpentInShop = 0;
            shop();
            // As compras acontecem depois do andar: entram na economia do andar que acabou.
            fs.goldSpent += game.getPlayer().getWallet().getSpent() - spentBeforeShop;
            fs.forgeSpent += forgeSpentInShop;
            if (floor < lastFloor) {
                game.advanceFloor();
                game.forceState(GameState.PLAYING);
                if (profile == Profile.HIGH_RARITY) {
                    equipBestOfRarity(game.getFloorNumber());
                }
                if (FORCED_CATEGORY != null) {
                    equipCategory(game.getFloorNumber());
                }
            } else {
                break;
            }
        }
        return result;
    }

    /**
     * Eventos de decisão (Fundição): o bot vai ao pedestal da opção do seu perfil e aperta [E]. Escolhas fixas por
     * perfil (a simulação mede o efeito de cada estilo, não o melhor palpite).
     */
    private void useEvents() {
        for (Room room : game.getFloor().getRooms()) {
            dungeonzero.dungeon.DecisionEvent ev = room.getEvent();
            if (ev == null || ev.isChosen()) {
                continue;
            }
            int pick = switch (ev.getType()) {
                case UNSTABLE_RELAY -> profile == Profile.OFFENSIVE ? 0 : profile == Profile.MOBILITY ? 1 : 2;
                case EXCHANGE -> profile == Profile.POOR || profile == Profile.STARTER_RAW ? 2 : 1;
                case TRIAL -> 0;
                case OVERLOAD_TREASURE -> profile == Profile.OFFENSIVE || profile == Profile.HIGH_RARITY ? 0
                        : profile == Profile.DEFENSIVE ? 2 : 1;
            };
            java.awt.Point ped = ev.getOptions().get(pick).pedestal();
            Player at = Player.atTile(ped.x, ped.y + 1);
            game.placePlayer(room, at.getX(), at.getY());
            game.forceState(GameState.PLAYING);
            tap(KeyEvent.VK_E);
            game.update(DT);
            settle();
        }
    }

    /**
     * Relé ao alcance de uso: pronto, circuito estável, e o jogador tem a frequência dele ativa (ou, no perfil de
     * ressonâncias, uma habilidade preparada para a sobrecarga). Null se não vale a pena agora.
     */
    private dungeonzero.dungeon.ResonanceRelay usefulRelay(Room room) {
        dungeonzero.dungeon.ResonanceCircuit c = room.getCircuit();
        if (c == null || c.isLocked()) {
            return null;
        }
        boolean overload = resOn("overload") && game.getResonanceState().getPrepared() != null;
        dungeonzero.dungeon.ResonanceRelay best = null;
        double bestD = 260;
        Player p = game.getPlayer();
        for (dungeonzero.dungeon.ResonanceRelay r : c.getRelays()) {
            if (!r.isReady() || r.isJammed()) {
                continue;
            }
            boolean freq = game.getResonanceState().isActive(switch (r.getFrequency()) {
                case OFFENSIVE -> dungeonzero.combat.ResonanceType.RED;
                case DODGE -> dungeonzero.combat.ResonanceType.BLUE;
                case DEFENSIVE -> dungeonzero.combat.ResonanceType.GRAY;
            });
            if (!freq && !overload) {
                continue;
            }
            double d = Math.hypot(r.getCenterX() - p.getCenterX(), r.getCenterY() - p.getCenterY());
            if (d < bestD) {
                bestD = d;
                best = r;
            }
        }
        return best;
    }

    private FloorStats playFloor() {
        FloorStats fs = new FloorStats();
        fs.floor = game.getFloorNumber();
        int killsBefore = game.getEnemiesDefeated();
        int potionsBefore = potionsUsed;
        int breaksBefore = game.getStatistics().getPostureBreaks();
        int abilitiesBefore = abilityUses();
        int collectedBefore = game.getPlayer().getWallet().getCollected() + game.getPlayer().getWallet().getSalesIncome();
        int spentBefore = game.getPlayer().getWallet().getSpent();
        int forgeBefore = game.getTradeStatistics().getGoldSpentOnForge();
        List<Room> order = orderRooms();
        for (Room room : order) {
            if (!room.getType().isHostile() || room.isCleared()) {
                continue;
            }
            Player at = Player.atTile(room.getSpawnTile().x, room.getSpawnTile().y);
            game.placePlayer(room, at.getX(), at.getY());
            reacted.clear();
            double t = 0;
            int hpTrack = game.getPlayer().getHp();
            boolean boss = room.getType() == RoomType.BOSS;
            int potionsAtStart = potionsUsed;
            int damageAtStart = fs.damageTaken;
            while (!room.isCleared() && game.getState() != GameState.VICTORY) {
                if (game.getState() == GameState.GAME_OVER) {
                    fs.died = true;
                    StringBuilder who = new StringBuilder(room.getType().name())
                            .append(room.getLayoutName().isEmpty() ? "" : "[" + room.getLayoutName() + "]").append(':');
                    for (Enemy e : room.getEnemies()) {
                        if (e.isAlive()) {
                            who.append(' ').append(e.getName());
                        }
                    }
                    fs.deathRoom = who.toString();
                    break;
                }
                step(room);
                if (frameHook != null) {
                    frameHook.accept(game);
                }
                if ("2".equals(System.getProperty("bot.debug")) && t > ROOM_TIMEOUT - 40 && ((int) (t * 60)) % 20 == 0) {
                    Player pl = game.getPlayer();
                    System.out.println("t=" + (int) t + " hp=" + pl.getHp() + "/" + pl.getMaxHp() + " pots=" + pl.getInventory().count(dungeonzero.items.ItemCatalog.POTION_SMALL) + " p=" + (int) pl.getX() + "," + (int) pl.getY() + " can="
                            + pl.canAttack() + " atk=" + pl.isAttacking() + " face=" + pl.getFacing() + " held="
                            + held + " state=" + game.getState() + " enemies="
                            + room.getEnemies().stream().map(e -> (int) e.getX() + "," + (int) e.getY() + ":" + e.getHp()
                                    + (e.isPostureImmune() ? "P" : "") + (e.isStunned() ? "S" : ""))
                                    .collect(java.util.stream.Collectors.joining(" ")));
                }
                int hp = game.getPlayer().getHp();
                if (hp < hpTrack) {
                    fs.damageTaken += hpTrack - hp;
                }
                hpTrack = hp;
                t += DT;
                if (t > ROOM_TIMEOUT) {
                    fs.timeout = true;
                    if (System.getProperty("bot.debug") != null) {
                        Player pl = game.getPlayer();
                        System.out.println("TIMEOUT player=" + (int) pl.getX() + "," + (int) pl.getY() + " room="
                                + room.getType() + " layout=" + room.getLayoutName());
                        for (Enemy e : room.getEnemies()) {
                            System.out.println("  " + e.getName() + " " + (int) e.getX() + "," + (int) e.getY()
                                    + " hp=" + e.getHp() + " alive=" + e.isAlive() + " struct=" + e.isStructure() + " los=" + dungeonzero.systems.LineOfSight.isClear(room,
                                    pl.getCenterX(), pl.getCenterY(), e.getCenterX(), e.getCenterY())
                                    + " pc=" + (int) pl.getCenterX() + "," + (int) pl.getCenterY() + " ec="
                                    + (int) e.getCenterX() + "," + (int) e.getCenterY());
                        }
                    }
                    break;
                }
            }
            releaseAll();
            fs.combatSeconds += t;
            fs.rooms++;
            if (boss) {
                fs.bossSeconds = t;
                fs.bossDamage = fs.damageTaken - damageAtStart;
                fs.bossPotions = potionsUsed - potionsAtStart;
            }
            if (fs.died || fs.timeout || game.getState() == GameState.VICTORY) {
                break;
            }
            settle();
            loot(room);
        }
        fs.enemiesKilled = game.getEnemiesDefeated() - killsBefore;
        fs.potionsUsed = potionsUsed - potionsBefore;
        Player p = game.getPlayer();
        fs.level = p.getProgress().getLevel();
        fs.attack = p.getAttack();
        fs.defense = p.getDefense();
        fs.maxHp = p.getMaxHp();
        fs.weapon = p.getWeapon() == null ? "-" : p.getWeapon().getName();
        fs.weaponCategory = p.getWeapon() == null ? "-" : p.getWeapon().getWeaponCategory().name();
        fs.postureBreaks = game.getStatistics().getPostureBreaks() - breaksBefore;
        fs.abilities = abilityUses() - abilitiesBefore;
        fs.goldCollected = p.getWallet().getCollected() + p.getWallet().getSalesIncome() - collectedBefore;
        fs.goldSpent = p.getWallet().getSpent() - spentBefore;
        fs.forgeSpent = game.getTradeStatistics().getGoldSpentOnForge() - forgeBefore;
        return fs;
    }

    private int abilityUses() {
        int n = 0;
        for (int v : game.getStatistics().getAbilityUses().values()) {
            n += v;
        }
        return n;
    }

    /** Salas em ordem de visita (largura a partir da inicial); a arena do chefe por último. */
    private List<Room> orderRooms() {
        List<Room> out = new ArrayList<>();
        Deque<Room> queue = new ArrayDeque<>();
        Set<Room> seen = new HashSet<>();
        Room start = game.getFloor().getStartRoom();
        queue.add(start);
        seen.add(start);
        Room boss = null;
        while (!queue.isEmpty()) {
            Room r = queue.poll();
            if (r.getType() == RoomType.BOSS) {
                boss = r;
            } else {
                out.add(r);
            }
            for (var door : r.getDoors().values()) {
                if (seen.add(door.getTarget())) {
                    queue.add(door.getTarget());
                }
            }
        }
        if (boss != null) {
            out.add(boss);
        }
        return out;
    }

    /** Resolve telas de subida de nível pendentes e deixa o jogo em andamento. */
    private void settle() {
        for (int i = 0; i < 60 * 30 && game.getState() != GameState.PLAYING; i++) {
            if (game.getState() == GameState.LEVEL_UP) {
                chooseLevelUp();
            }
            game.update(DT);
            if (game.getState() == GameState.GAME_OVER || game.getState() == GameState.VICTORY) {
                return;
            }
        }
    }

    // ---------- um quadro de combate ----------

    private void step(Room room) {
        if (game.getState() == GameState.LEVEL_UP) {
            releaseAll();
            chooseLevelUp();
            if (!externalUpdate) {
                game.update(DT);
            }
            return;
        }
        Player p = game.getPlayer();
        Enemy target = target(room, p);
        double px = p.getCenterX();
        double py = p.getCenterY();
        double mx = 0;
        double my = 0;
        boolean attack = false;
        kiteFire = false;
        boolean ability = false;
        boolean block = false;
        boolean dodge = false;
        boolean inDanger = false;
        double patchX = 0;
        double patchY = 0;

        // 1) Perigos no chão: sair (áreas anunciadas, cristais, explosões, corrupção).
        for (Hazard h : room.getHazards()) {
            double feetY = p.getY() + p.getHeight() - 2;
            boolean danger = h.getKind() != Hazard.Kind.SHOCKWAVE
                    && Math.hypot(px - h.getX(), (feetY - h.getY()) * 1.35) < h.getRadius() + 14;
            if (danger && h.getKind() == Hazard.Kind.CRYSTAL_PATCH) {
                // Cristal fixo do cenário: contorna pela lateral em vez de recuar (recuar trava atrás dele).
                if (target != null) {
                    double tx = target.getCenterX() - px;
                    double ty = target.getCenterY() - py;
                    double tl = Math.max(1, Math.hypot(tx, ty));
                    double ox = px - h.getX();
                    double oy = feetY - h.getY();
                    double side = Math.signum(-ty * ox + tx * oy);
                    side = side == 0 ? 1 : side;
                    patchX += tx / tl + (-ty / tl) * side * 1.3;
                    patchY += ty / tl + (tx / tl) * side * 1.3;
                }
            } else if (danger) {
                inDanger = true;
            }
            if (h.getKind() == Hazard.Kind.SHOCKWAVE && h.isActive()) {
                double d = Math.hypot(px - h.getX(), (feetY - h.getY()) * 1.35);
                double gap = d - h.getRadius();
                if (gap > 0 && gap < WAVE_HOLD_FIRE && react(System.identityHashCode(h))) {
                    // 1.4.1: anel chegando — não começa golpe novo (o golpe em andamento impede a esquiva); um
                    // jogador vê o anel vindo e segura o tiro. Sem isso a besta, atirando sem parar com a mira
                    // travada, estava no meio de um disparo em 55% das vezes em que precisava esquivar.
                    waveSoon = true;
                }
                if (d > h.getRadius() - 4 && d < h.getRadius() + 26 && react(System.identityHashCode(h))) {
                    dodge = true; // atravessa a onda esquivando
                    // 1.4.1: esquiva PARA DENTRO do anel (em direção ao centro). Antes o bot esquivava para onde já
                    // andava; recuando (besta, lança), acompanhava a onda e terminava a invulnerabilidade dentro dela.
                    waveDodgeX = h.getX() - px;
                    waveDodgeY = h.getY() - feetY;
                    waveDodge = true;
                }
            }
        }
        if (inDanger) {
            // Escolhe, entre 16 direções, a que sai mais rápido de todas as áreas (anéis de cogumelos não se
            // anulam como numa soma de vetores) e não bate em parede.
            double feetY = p.getY() + p.getHeight() - 2;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                double cost = 0;
                for (int k = 1; k <= 3; k++) {
                    double qx = px + Math.cos(a) * 45 * k;
                    double qy = feetY + Math.sin(a) * 45 * k;
                    if (room.isSolid((int) Math.floor(qx / 32), (int) Math.floor(qy / 32))) {
                        cost += 50;
                        continue;
                    }
                    for (Hazard h : room.getHazards()) {
                        if (h.getKind() == Hazard.Kind.SHOCKWAVE) {
                            continue;
                        }
                        double d = Math.hypot(qx - h.getX(), (qy - h.getY()) * 1.35);
                        if (d < h.getRadius() + 14) {
                            cost += (h.getRadius() + 14 - d) / k;
                        }
                    }
                }
                if (cost < best) {
                    best = cost;
                    mx = Math.cos(a);
                    my = Math.sin(a);
                }
            }
        }
        // 2) Golpes anunciados e projéteis.
        Enemy threat = null;
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive() || !e.isWindingUp()) {
                continue;
            }
            double d = Math.hypot(e.getCenterX() - px, e.getCenterY() - py);
            double reach = e.getWindupKind() == Enemy.StrikeKind.SLAM ? e.getSlamRadius() + 20
                    : e.getStrikeReach() + 40;
            if (d < reach && e.getWindupProgress() > 0.5) {
                threat = e;
                break;
            }
        }
        boolean preferBlock = resOn("preferblock") && threat != null
                && threat.getWindupKind() == Enemy.StrikeKind.NORMAL && p.getHp() > p.getMaxHp() * 0.6
                && game.getResonanceState().isActive(dungeonzero.combat.ResonanceType.RED)
                && !game.getResonanceState().isActive(dungeonzero.combat.ResonanceType.GRAY);
        boolean perfectBlocker = resOn("perfectwait") || profile == Profile.DEFENSIVE;
        boolean waitingBlock = false;
        boolean blockable = threat != null && threat.getWindupKind() != Enemy.StrikeKind.SLAM;
        if (perfectBlocker && blockable && threat.getWindupRemaining() > Player.PERFECT_BLOCK_WINDOW * 0.7
                && (preferBlock || !p.canDodge())) {
            // 1.3: espera o golpe chegar para bloquear na janela perfeita (sem dano, cinza estável, contra-ataque);
            // não começa golpe nenhum enquanto espera (golpeando não dá para bloquear)
            threat = null;
            mx = 0;
            my = 0;
            waitingBlock = true;
        } else if (perfectBlocker && blockable && threat.getWindupRemaining() > 0 && react(threat.getStrikeId())
                && (preferBlock || !p.canDodge())) {
            block = true;
            threat = null;
        }
        if (threat != null && react(threat.getStrikeId())) {
            if (preferBlock) {
                block = true; // de propósito: o bloqueio gera o cinza e prepara o Colapso Titânico
            } else if (p.canDodge()) {
                dodge = true;
                mx += px - threat.getCenterX();
                my += py - threat.getCenterY();
            } else {
                block = threat.getWindupKind() != Enemy.StrikeKind.SLAM;
            }
        }
        for (Projectile pr : room.getProjectiles()) {
            if (!pr.isAlive() || pr.getOwner() == null) {
                continue;
            }
            double dx = px - pr.getCenterX();
            double dy = py - pr.getCenterY();
            double d = Math.hypot(dx, dy);
            if (d < 80 && react(pr.getAttackId())) {
                double vx = Math.cos(pr.getAngle());
                double vy = Math.sin(pr.getAngle());
                if ((dx * vx + dy * vy) / Math.max(1, d) > 0.6) {
                    if (p.canDodge()) {
                        dodge = true;
                        mx += -vy;
                        my += vx;
                    } else {
                        block = true;
                    }
                }
            }
        }
        // 3) Ataque: aproximar do alvo e golpear no alcance.
        if (target != null && !dodge && !waitingBlock && Math.hypot(mx, my) < 0.1) {
            double dx = target.getCenterX() - px;
            double dy = target.getCenterY() - py;
            double d = Math.hypot(dx, dy);
            boolean ranged = p.getWeaponCategory().isRanged();
            double reach = ranged ? RANGED_REACH : Math.max(28, p.getAttackReach() * 0.85);
            boolean los = !ranged || dungeonzero.systems.LineOfSight.isClear(room, px, py, target.getCenterX(),
                    target.getCenterY());
            if (ranged && d < RANGED_REACH * 0.7 && d >= BASH_RANGE && los && !p.isReloading() && p.getBolts() > 0
                    && facesTarget(p, dx, dy)) {
                // 1.4: já mirando o alvo e ele chegando perto: recua segurando o golpe (mira travada) e atira
                mx = -dx;
                my = -dy;
                double bx = px - dx / Math.max(1, d) * 40;
                double by = py - dy / Math.max(1, d) * 40;
                if (room.isSolid((int) Math.floor(bx / 32), (int) Math.floor(by / 32))) {
                    mx = -dy;
                    my = dx;
                }
                kiteFire = true;
            } else if (ranged && d < RANGED_KITE && los && !p.isReloading() && p.getBolts() > 0) {
                // besta: perto demais, atira mesmo assim (recua só recarregando)
                mx = dx * 0.01;
                my = dy * 0.01;
                attack = p.canAttack();
                ability = useAbility(p, d);
            } else if (ranged && d < BASH_RANGE && (p.isReloading() || p.getBolts() == 0) && p.canAttack()
                    && game.getCombat().getWeaponAbilities().isBashReady()) {
                // 1.4: colado e sem virote: coronhada (empurra) antes de abrir distância
                mx = dx * 0.01;
                my = dy * 0.01;
                attack = true;
            } else if (ranged && d < RANGED_REACH * 0.75 && (p.isReloading() || p.getBolts() == 0)) {
                // recarregando: abre distância (de lado quando a parede está atrás)
                mx = -dx;
                my = -dy;
                double bx = px - dx / Math.max(1, d) * 40;
                double by = py - dy / Math.max(1, d) * 40;
                if (room.isSolid((int) Math.floor(bx / 32), (int) Math.floor(by / 32))) {
                    mx = -dy;
                    my = dx;
                }
            } else if (d > reach || !los) {
                boolean clear = dungeonzero.systems.LineOfSight.isClear(room, px, py, target.getCenterX(),
                        target.getCenterY());
                if (clear) {
                    mx = dx;
                    my = dy;
                    path = null;
                } else {
                    repath -= DT;
                    if (path == null || path.isFinished() || repath <= 0) {
                        nav.beginFrame();
                        path = nav.findPath(room, px, py, target.getCenterX(), target.getCenterY(), null);
                        repath = 0.5;
                    }
                    if (path != null && !path.isFinished()) {
                        path.advanceIfReached(px, py, 10);
                        if (!path.isFinished()) {
                            mx = path.current().x - px;
                            my = path.current().y - py;
                        }
                    }
                    if (Math.hypot(mx, my) < 0.1) {
                        mx = dx;
                        my = dy;
                    }
                }
            } else {
                // de frente para o alvo: um toque na direção dele vira o personagem
                mx = dx * 0.01;
                my = dy * 0.01;
                attack = p.canAttack() && !holdAbility(room, p, target);
                ability = !attack && useAbility(p, d);
            }
        }
        if (Math.hypot(patchX, patchY) > 0.1 && !dodge && Math.hypot(mx, my) < 0.1 && !attack) {
            mx = patchX;
            my = patchY;
        }
        // 4) Relés da Fundição: sem ameaça imediata, vai até um relé útil e o aciona.
        boolean useRelay = false;
        if (!dodge && !inDanger && threat == null) {
            dungeonzero.dungeon.ResonanceRelay relay = usefulRelay(room);
            boolean close = target != null && Math.hypot(target.getCenterX() - px, target.getCenterY() - py) < 70;
            if (relay != null && !close) {
                double rx = relay.getCenterX() - px;
                double ry = relay.getCenterY() + 20 - py;
                if (Math.hypot(relay.getCenterX() - px, relay.getCenterY() - py)
                        < dungeonzero.combat.FoundrySystem.RELAY_REACH - 6) {
                    useRelay = true;
                    mx = 0;
                    my = 0;
                    attack = false;
                } else {
                    mx = rx;
                    my = ry;
                    attack = false;
                }
            }
        }
        // Desencalhar: se não sai do lugar tentando andar, anda de lado um pouco.
        if (unstuckTimer > 0) {
            unstuckTimer -= DT;
            mx = unstuckX;
            my = unstuckY;
        } else if (Math.hypot(mx, my) > 0.5) {
            double moved = Math.hypot(p.getX() - lastX, p.getY() - lastY);
            stillTime = moved < 0.2 ? stillTime + DT : 0;
            if (stillTime > 0.6) {
                double a = rnd.nextDouble() * Math.PI * 2;
                unstuckX = Math.cos(a);
                unstuckY = Math.sin(a);
                unstuckTimer = 0.5;
                stillTime = 0;
            }
        }
        lastX = p.getX();
        lastY = p.getY();
        if ("3".equals(System.getProperty("bot.debug")) && rnd.nextInt(40) == 0) {
            System.out.printf(Locale.ROOT, "p=%.0f,%.0f m=%.2f,%.2f tgt=%s dodge=%b block=%b atk=%b haz=%d%n",
                    px, py, mx, my, target == null ? "-" : target.getName() + "@" + (int) target.getCenterX() + ","
                            + (int) target.getCenterY(), dodge, block, attack, room.getHazards().size());
        }
        if (dodgeHold > 0) {
            dodgeHold -= DT;
        }
        if (waveSoon) {
            attack = false;
            ability = false;
            kiteFire = false;
        }
        waveSoon = false;
        if (waveDodge && dodge) {
            mx = waveDodgeX;
            my = waveDodgeY;
        }
        waveDodge = false;
        move(mx, my);
        hold(KeyEvent.VK_Q, block);
        if (dodge && dodgeHold <= 0) {
            tap(KeyEvent.VK_SHIFT);
            dodgeHold = 0.2;
        }
        if (kiteFire) {
            hold(KeyEvent.VK_SPACE, true); // besta: mira travada, recua atirando
        } else {
            hold(KeyEvent.VK_SPACE, false);
            if (attack) {
                tap(KeyEvent.VK_SPACE);
            }
        }
        if (ability) {
            tap(KeyEvent.VK_F);
            weaponAbilities++;
        }
        if (useRelay) {
            tap(KeyEvent.VK_E);
        }
        if (p.getHp() < p.getMaxHp() * 0.35 && p.getInventory().countPotions() > 0
                && game.getItems().getPotionCooldown() <= 0) {
            tap(KeyEvent.VK_R);
            potionsUsed++;
        }
        if (!externalUpdate) {
            game.update(DT);
        }
    }

    /** Alcance de tiro da besta e distância em que o bot prefere recuar enquanto recarrega. */
    static final double RANGED_REACH = 190;
    static final double RANGED_KITE = 60;
    private boolean kiteFire;
    private boolean waveDodge;
    private boolean waveSoon;
    /** Distância (px) do anel da onda de choque a partir da qual o bot não começa golpe novo. */
    static final double WAVE_HOLD_FIRE = 110;
    private double waveDodgeX;
    private double waveDodgeY;

    /** O alvo está no cone da direção em que o herói olha (a mira assistida pega). */
    private static boolean facesTarget(Player p, double dx, double dy) {
        double len = Math.hypot(dx, dy);
        return len > 0 && (dx * p.getFacing().getDx() + dy * p.getFacing().getDy()) / len > 0.72;
    }
    /** Distância (centro a centro) em que o bot usa a coronhada da besta (1.4). */
    static final double BASH_RANGE = 40;
    private int weaponAbilities;

    /** Habilidade da arma [F]: pronta e com o alvo no alcance dela (a besta usa o disparo carregado de longe). */
    private boolean useAbility(Player p, double distance) {
        if (!p.canUseAbility() || p.isAttacking()) {
            return false;
        }
        double reach = p.getWeaponCategory().isRanged() ? RANGED_REACH : Math.max(40, p.getAttackReach() * 1.4);
        return distance <= reach;
    }

    private double abilityHold;
    private int forgeSpentInShop;

    /**
     * Perfil de ressonâncias: com uma habilidade de ataque preparada, segura o golpe (até 0,8 s, e só se houver outro inimigo na sala) enquanto o momento
     * não compensa — o Colapso quer dois ou mais inimigos no raio, ou um chefe/cristal/elite; a Ruptura quer um alvo
     * forte ou dois inimigos por perto. Os outros perfis só disparam o que sair das próprias ações.
     */
    private boolean holdAbility(Room room, Player p, Enemy target) {
        if (!resOn("hold")) {
            return false;
        }
        dungeonzero.combat.ResonanceCombination prepared = game.getResonanceState().getPrepared();
        if (prepared == null || prepared.getTrigger() != dungeonzero.combat.CombatAction.ATTACK) {
            abilityHold = 0;
            return false;
        }
        boolean strong = target.isBoss() || target.isElite() || target instanceof CorruptionCrystal
                || target.getMaxHp() >= 150;
        double radius = prepared == dungeonzero.combat.ResonanceCombination.TITANIC_COLLAPSE
                ? dungeonzero.combat.ResonanceConfig.DEFAULT.collapseRadius() : 160;
        int near = 0;
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive() && Math.hypot(e.getCenterX() - p.getCenterX(), e.getCenterY() - p.getCenterY()) < radius) {
                near++;
            }
        }
        long alive = room.getEnemies().stream().filter(e -> e.isAlive() && !e.isStructure()).count();
        if (strong || near >= 2 || alive < 2 || abilityHold > 0.8) {
            abilityHold = 0;
            return false;
        }
        abilityHold += DT;
        return true;
    }

    /** Reação a uma ameaça: decidida uma vez por ataque, com a probabilidade da habilidade do perfil. */
    private boolean react(long id) {
        long key = id * 2 + 1;
        if (reacted.contains(key)) {
            return reacted.contains(key * 7919);
        }
        reacted.add(key);
        boolean ok = rnd.nextDouble() < skill;
        if (ok) {
            reacted.add(key * 7919);
        }
        return ok;
    }

    private Enemy target(Room room, Player p) {
        Enemy best = null;
        double bestD = Double.MAX_VALUE;
        boolean crystals = false;
        for (Enemy e : room.getEnemies()) {
            if (e instanceof Malakar m && m.getEmpoweringCrystals() > 0) {
                crystals = true;
            }
        }
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive()) {
                continue;
            }
            if (crystals && !(e instanceof CorruptionCrystal)) {
                continue; // contra Malakar fortalecido, quebra os cristais primeiro
            }
            double d = Math.hypot(e.getCenterX() - p.getCenterX(), e.getCenterY() - p.getCenterY());
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    // ---------- evolução ----------

    private List<String> preference() {
        return switch (profile) {
            case OFFENSIVE -> List.of("might", "wrath", "ferocity", "precision", "haste", "vitality");
            case DEFENSIVE -> List.of("vitality", "guard", "titan", "bulwark", "purity", "might");
            case MOBILITY -> List.of("swift", "reflex", "haste", "might", "vitality", "precision");
            case RESONANT -> resOn("levelups") ? List.of("harmony", "precision", "might", "vitality", "reflex", "guard")
                    : List.of("vitality", "might", "guard", "haste", "precision", "reflex", "titan", "wrath");
            default -> List.of("vitality", "might", "guard", "haste", "precision", "reflex", "titan", "wrath");
        };
    }

    private void chooseLevelUp() {
        List<Upgrade> choices = game.getLevelUp().getChoices();
        if (choices.isEmpty()) {
            tap(KeyEvent.VK_ENTER);
            return;
        }
        int want = 0;
        int bestRank = Integer.MAX_VALUE;
        List<String> pref = preference();
        for (int i = 0; i < choices.size(); i++) {
            int rank = pref.indexOf(choices.get(i).id());
            rank = rank < 0 ? 100 : rank;
            if (rank < bestRank) {
                bestRank = rank;
                want = i;
            }
        }
        if (game.getLevelUp().getOpenSeconds() < 0.4) {
            return;
        }
        if (game.getLevelUp().getSelected() < want) {
            tap(KeyEvent.VK_RIGHT);
        } else if (game.getLevelUp().getSelected() > want) {
            tap(KeyEvent.VK_LEFT);
        } else {
            tap(KeyEvent.VK_ENTER);
        }
    }

    // ---------- loot e lojas ----------

    private void loot(Room room) {
        Player p = game.getPlayer();
        for (GoldCoin c : room.getCoins()) {
            if (!c.isCollected()) {
                p.addGold(c.collect());
            }
        }
        room.getCoins().clear();
        for (Chest chest : room.getChests()) {
            game.getItems().openChest(chest, p, room);
        }
        for (ItemDrop drop : room.getItems()) {
            if (!drop.isCollected() && p.getInventory().canAdd(drop.getItem())) {
                p.getInventory().add(drop.collect());
            }
        }
        room.getItems().removeIf(ItemDrop::isCollected);
        manageBag();
    }

    /** Equipa o que o perfil considera melhor e vende o resto do equipamento (40% do valor, como na Chloe). */
    private void manageBag() {
        Player p = game.getPlayer();
        for (int slot = 0; slot < 12; slot++) {
            ItemStack stack = p.getInventory().get(slot);
            if (stack == null || !(stack.getItem() instanceof Equipment eq)) {
                continue;
            }
            Equipment current = p.getInventory().getEquipped(eq.getSlot());
            boolean allowed = profile != Profile.STARTER_RAW && profile != Profile.STARTER_FORGED
                    && profile != Profile.HIGH_RARITY
                    && !(profile == Profile.POOR && eq.getRarity().getTier() > Rarity.COMMON.getTier())
                    && !(lockWeapon && eq instanceof Weapon); // arena de armas (1.4): a arma testada fica
            if (allowed && score(eq) > (current == null ? -1 : score(current))) {
                p.getInventory().equip(slot);
                p.onEquipmentChanged();
                slot = -1; // a bolsa mudou: recomeça
                continue;
            }
            p.getInventory().takeOne(slot);
            int credit = ForgeSystem.salvageValue(eq);
            if (profile != Profile.STARTER_RAW && credit > 0
                    && p.getWallet().getForgeCredit() + credit <= dungeonzero.items.Wallet.MAX_FORGE_CREDIT) {
                p.getWallet().addForgeCredit(credit); // 1.3: fundir rende 60% em crédito da forja
                salvaged++;
            } else {
                p.addGold((int) Math.round(eq.getBasePrice() * 0.4));
            }
        }
    }

    private double score(Equipment e) {
        double atk = e.getAttackBonus();
        double def = e.getDefenseBonus();
        double hp = e.getMaxHpBonus();
        double s = switch (profile) {
            case OFFENSIVE -> atk * 2.2 + def * 0.6 + hp * 0.2 + e.getAttributeBonus(Attribute.CRIT_CHANCE) * 120;
            case DEFENSIVE -> atk * 0.8 + def * 2.2 + hp * 0.5
                    + (e instanceof Armor a && a.getArmorClass() == ArmorClass.HEAVY ? 6 : 0);
            case MOBILITY -> atk + def + hp * 0.3 + e.getAttributeBonus(Attribute.MOVE_SPEED) * 0.4
                    - e.getAttributeBonus(Attribute.DODGE_RECOVERY) * 30
                    + (e instanceof Weapon w && (w.getWeaponCategory() == WeaponCategory.DUAL_BLADES
                    || w.getWeaponCategory() == WeaponCategory.DAGGER) ? 4 : 0);
            case RESONANT -> resOn("equip") ? atk + def * 1.2 + hp * 0.3
                    + (e instanceof Accessory acc && !acc.getResonanceBonus().describe().isEmpty() ? 12 : 0)
                    : atk * 1.2 + def * 1.5 + hp * 0.3;
            default -> atk * 1.2 + def * 1.5 + hp * 0.3;
        };
        return s + e.getRarity().getTier() * 0.5;
    }

    /**
     * Experimento por categoria de arma ({@code -Dbot.category=HAMMER}): a cada andar, a melhor arma da categoria
     * até a raridade da arma que a partida já teria (nunca acima de rara antes do andar 11 nem épica antes do 21),
     * para comparar categorias com a mesma progressão.
     */
    /**
     * Ablação do perfil de ressonâncias (1.4.2), para separar o que pesa na taxa de vitória dele:
     * {@code -Dbot.res.off=levelups,equip,preferblock,perfectwait,hold,overload} (lista separada por vírgula) troca
     * cada comportamento próprio do perfil pelo da evolução equilibrada.
     */
    static final java.util.Set<String> RES_OFF = new java.util.HashSet<>(java.util.Arrays.asList(
            System.getProperty("bot.res.off", "").split(",")));

    /**
     * 1.4.4 — experimento de maestria: {@code -Dbot.skill=0.85} troca a habilidade de reação de todos os perfis
     * (probabilidade de reagir a cada golpe anunciado; padrão 0,70), para medir se a ressonância rende mais nas mãos de
     * quem executa melhor.
     */
    static final double SKILL_OVERRIDE = Double.parseDouble(System.getProperty("bot.skill", "0"));
    /** 1.4.4: {@code -Dbot.seed0=1040} usa as seeds 1041… (réplica com outras partidas; padrão 1000 → 1001…). */
    static final long SEED_BASE = Long.getLong("bot.seed0", 1000L);

    /** {@code -Dbot.res.combat=true}: os comportamentos de combate do perfil de ressonâncias em qualquer perfil. */
    static final boolean RES_COMBAT_ALL = Boolean.getBoolean("bot.res.combat");

    private boolean resOn(String behavior) {
        boolean combat = !behavior.equals("levelups") && !behavior.equals("equip");
        return (profile == Profile.RESONANT || (RES_COMBAT_ALL && combat)) && !RES_OFF.contains(behavior);
    }

    /**
     * Configuração da Ressonância usada pelo bot: a do jogo, ou (experimento) com os multiplicadores de dano das
     * habilidades trocados por {@code -Dbot.res.rupture=2.5 -Dbot.res.collapse=2.2}.
     */
    static dungeonzero.combat.ResonanceConfig resonanceConfig() {
        dungeonzero.combat.ResonanceConfig d = dungeonzero.combat.ResonanceConfig.DEFAULT;
        String r = System.getProperty("bot.res.rupture");
        String c = System.getProperty("bot.res.collapse");
        if (r == null && c == null) {
            return d;
        }
        return d.withAbilityDamage(r == null ? d.ruptureDamageMultiplier() : Double.parseDouble(r),
                c == null ? d.collapseDamageMultiplier() : Double.parseDouble(c));
    }

    static final WeaponCategory FORCED_CATEGORY = System.getProperty("bot.category") == null ? null
            : WeaponCategory.valueOf(System.getProperty("bot.category"));

    private void equipCategory(int floor) {
        Player p = game.getPlayer();
        Rarity cap = floor <= 5 ? Rarity.UNCOMMON : floor <= 10 ? Rarity.RARE : floor <= 20 ? Rarity.EPIC
                : Rarity.LEGENDARY;
        Weapon best = null;
        for (Rarity r : Rarity.values()) {
            if (r.ordinal() > cap.ordinal()) {
                break;
            }
            for (String id : ItemCatalog.equipmentIds(r, floor)) {
                if (ItemCatalog.create(id) instanceof Weapon w && w.getWeaponCategory() == FORCED_CATEGORY
                        && (best == null || w.getAttackBonus() > best.getAttackBonus())) {
                    best = w;
                }
            }
        }
        Weapon current = p.getWeapon();
        if (best != null && (current == null || current.getWeaponCategory() != FORCED_CATEGORY
                || !current.getId().equals(best.getId()))) {
            p.getInventory().forceEquip(best);
            p.onEquipmentChanged();
        }
    }

    private void equipBestOfRarity(int floor) {
        Player p = game.getPlayer();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Equipment best = null;
            for (Rarity r : new Rarity[]{Rarity.LEGENDARY, Rarity.EPIC, Rarity.RARE}) {
                for (String id : ItemCatalog.equipmentIds(r, floor)) {
                    Equipment e = ItemCatalog.equipment(id);
                    if (e.getSlot() == slot && (best == null || score(e) > score(best))) {
                        best = e;
                    }
                }
                if (best != null) {
                    break;
                }
            }
            if (best != null) {
                p.getInventory().forceEquip(best);
            }
        }
        p.onEquipmentChanged();
    }

    /** Fim do andar: forja da Chloe na arma equipada e poções do Luke com o ouro que sobrar. */
    private void shop() {
        Player p = game.getPlayer();
        int floor = game.getFloorNumber();
        if (profile == Profile.POOR) {
            buyFromChloe(p, floor);
        }
        int beforeForge = p.getWallet().getSpent();
        if (profile != Profile.STARTER_RAW) {
            salvageBackpack(p); // 1.3: equipamento sem uso vira crédito da forja (Chloe)
        }
        if (profile != Profile.STARTER_RAW && p.getWeapon() != null) {
            while (ForgeSystem.upgrade(p.getWeapon(), floor, p.getWallet()) == ForgeSystem.Result.UPGRADED) {
                p.onEquipmentChanged();
            }
        }
        forgeSpentInShop += p.getWallet().getSpent() - beforeForge;
        String potion = floor >= 6 ? ItemCatalog.POTION_GREATER : ItemCatalog.POTION_MEDIUM;
        Item sample = ItemCatalog.create(potion);
        int price = (int) Math.round(sample.getBasePrice() * 1.0);
        while (p.getInventory().countPotions() < 6 && p.getWallet().canAfford(price)
                && p.getInventory().canAdd(sample)) {
            p.getWallet().spend(price);
            p.getInventory().add(ItemCatalog.create(potion));
        }
        if (floor >= 6 && p.getInventory().count(ItemCatalog.POTION_PURITY) == 0) {
            Item purity = ItemCatalog.create(ItemCatalog.POTION_PURITY);
            if (p.getWallet().canAfford(purity.getBasePrice()) && p.getInventory().canAdd(purity)) {
                p.getWallet().spend(purity.getBasePrice());
                p.getInventory().add(purity);
            }
        }
    }

    /** Funde na Chloe o equipamento da mochila que não é melhor que o equipado. */
    private void salvageBackpack(Player p) {
        for (int slot = 0; slot < 12; slot++) {
            ItemStack st = p.getInventory().get(slot);
            if (st == null || !(st.getItem() instanceof Equipment eq)) {
                continue;
            }
            Equipment current = p.getInventory().getEquipped(eq.getSlot());
            int value = ForgeSystem.salvageValue(eq);
            if (current != null && score(eq) <= score(current) && value > 0
                    && p.getWallet().getForgeCredit() + value <= dungeonzero.items.Wallet.MAX_FORGE_CREDIT) {
                p.getInventory().takeOne(slot);
                p.getWallet().addForgeCredit(value);
                salvaged++;
            }
        }
    }

    private int salvaged;

    /**
     * Recompensas desfavoráveis: sem achados melhores que comuns, o caminho de recuperação é a loja da Chloe
     * (compra a melhor arma ou armadura que o ouro alcança, se for melhor que a atual).
     */
    private void buyFromChloe(Player p, int floor) {
        dungeonzero.shop.ShopInventory stock = game.getShops().peekStock(dungeonzero.shop.MerchantId.CHLOE, floor);
        if (stock == null) {
            return;
        }
        for (int i = 0; i < stock.size(); i++) {
            dungeonzero.shop.ShopItem offer = stock.get(i);
            if (offer.isSoldOut() || !(offer.getItem() instanceof Equipment eq)
                    || !p.getWallet().canAfford(offer.getPrice())) {
                continue;
            }
            Equipment current = p.getInventory().getEquipped(eq.getSlot());
            if (current != null && score(eq) <= score(current)) {
                continue;
            }
            dungeonzero.shop.ShopTransaction t = game.getShops().buy(dungeonzero.shop.MerchantId.CHLOE, floor, i, 1,
                    p.getInventory(), p.getWallet());
            if (t.status() == dungeonzero.shop.ShopTransaction.Status.BOUGHT) {
                for (int slot = 0; slot < 12; slot++) {
                    ItemStack st = p.getInventory().get(slot);
                    if (st != null && st.getItem() instanceof Equipment e2 && e2.getId().equals(eq.getId())) {
                        p.getInventory().equip(slot);
                        p.onEquipmentChanged();
                        break;
                    }
                }
            }
        }
    }

    // ---------- relatório ----------

    /**
     * Uso: {@code BalanceBot <saida.md> [seeds por perfil] [andar final] [perfis separados por vírgula | ALL]}.
     * Grava {@code <saida>.md} e {@code <saida>.csv} (uma linha por partida e andar). Cada processo roda em uma
     * thread (o jogo usa contadores globais, então partidas em threads paralelas deixariam de ser reproduzíveis);
     * para usar mais núcleos, rode um processo por grupo de perfis e junte com
     * {@code BalanceBot --merge <saida.md> <seeds> <andar final> <a.csv> <b.csv> ...}.
     */
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--merge")) {
            Path out = Path.of(args[1]);
            int seeds = Integer.parseInt(args[2]);
            int last = Integer.parseInt(args[3]);
            List<RunResult> results = new ArrayList<>();
            for (int i = 4; i < args.length; i++) {
                results.addAll(parseCsv(Files.readAllLines(Path.of(args[i]), StandardCharsets.UTF_8)));
            }
            results.sort(java.util.Comparator.comparing((RunResult r) -> r.profile).thenComparingLong(r -> r.seed));
            Files.writeString(out, report(results, last, seeds), StandardCharsets.UTF_8);
            return;
        }
        Path out = Path.of(args.length > 0 ? args[0] : "BALANCEAMENTO.md");
        int seeds = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        int last = args.length > 2 ? Integer.parseInt(args[2]) : 20;
        List<Profile> profiles = new ArrayList<>();
        if (args.length > 3 && !args[3].equals("ALL")) {
            for (String name : args[3].split(",")) {
                profiles.add(Profile.valueOf(name.strip()));
            }
        } else {
            profiles.addAll(List.of(Profile.values()));
        }
        boolean withCheckpoints = args.length > 4 && args[4].equals("--checkpoints");
        int firstSeed = args.length > 5 ? Integer.parseInt(args[5]) : 1; // 1.3: dividir as seeds entre processos
        long t0 = System.nanoTime();
        List<RunResult> results = new ArrayList<>();
        for (Profile profile : profiles) {
            for (int s = firstSeed; s < firstSeed + seeds; s++) {
                results.add(new BalanceBot(profile, SEED_BASE + s, SKILL_OVERRIDE > 0 ? SKILL_OVERRIDE : profile.skill,
                        withCheckpoints).play(last));
            }
            System.out.printf(Locale.ROOT, "%s: %d partidas (%.0f s acumulados)%n", profile.label, seeds,
                    (System.nanoTime() - t0) / 1e9);
        }
        Files.writeString(out, report(results, last, seeds), StandardCharsets.UTF_8);
        Files.writeString(Path.of(out.toString().replaceAll("\\.md$", "") + ".csv"), csv(results),
                StandardCharsets.UTF_8);
    }

    /** Reconstrói as partidas a partir do CSV (para juntar processos). */
    static List<RunResult> parseCsv(List<String> lines) {
        List<RunResult> out = new ArrayList<>();
        RunResult current = null;
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            List<String> c = new ArrayList<>();
            StringBuilder cell = new StringBuilder();
            boolean quoted = false;
            for (char ch : line.toCharArray()) {
                if (ch == '"') {
                    quoted = !quoted;
                } else if (ch == ',' && !quoted) {
                    c.add(cell.toString());
                    cell.setLength(0);
                } else {
                    cell.append(ch);
                }
            }
            c.add(cell.toString());
            Profile profile = Profile.valueOf(c.get(0));
            long seed = Long.parseLong(c.get(1));
            if (current == null || current.profile != profile || current.seed != seed) {
                current = new RunResult();
                current.profile = profile;
                current.seed = seed;
                out.add(current);
            }
            current.victory = Boolean.parseBoolean(c.get(2));
            FloorStats f = new FloorStats();
            f.floor = Integer.parseInt(c.get(3));
            f.died = Boolean.parseBoolean(c.get(4));
            f.timeout = Boolean.parseBoolean(c.get(5));
            f.deathRoom = c.get(6);
            f.level = Integer.parseInt(c.get(7));
            f.attack = Integer.parseInt(c.get(8));
            f.defense = Integer.parseInt(c.get(9));
            f.maxHp = Integer.parseInt(c.get(10));
            f.weapon = c.get(11);
            f.weaponCategory = c.get(12);
            f.combatSeconds = Double.parseDouble(c.get(13));
            f.rooms = Integer.parseInt(c.get(14));
            f.enemiesKilled = Integer.parseInt(c.get(15));
            f.damageTaken = Integer.parseInt(c.get(16));
            f.potionsUsed = Integer.parseInt(c.get(17));
            f.bossSeconds = Double.parseDouble(c.get(18));
            f.bossDamage = Integer.parseInt(c.get(19));
            f.postureBreaks = Integer.parseInt(c.get(20));
            f.abilities = Integer.parseInt(c.get(21));
            f.goldCollected = Integer.parseInt(c.get(22));
            f.goldSpent = Integer.parseInt(c.get(23));
            f.forgeSpent = Integer.parseInt(c.get(24));
            if (c.size() > 29) {
                current.checkpoints = "checkpoints".equals(c.get(25));
                current.resumes = Integer.parseInt(c.get(26));
                current.relaysUsed = Integer.parseInt(c.get(27));
                current.eventsChosen = Integer.parseInt(c.get(28));
                current.trialsWon = Integer.parseInt(c.get(29));
            }
            if (c.size() > 37) {
                current.weaponAbilities = Integer.parseInt(c.get(30));
                current.perfectBlocks = Integer.parseInt(c.get(31));
                current.perfectDodges = Integer.parseInt(c.get(32));
                current.counters = Integer.parseInt(c.get(33));
                current.cadencePulses = Integer.parseInt(c.get(34));
                current.salvaged = Integer.parseInt(c.get(35));
                current.deathFloors.clear();
                for (String d : c.get(36).split(";")) {
                    if (!d.isBlank()) {
                        current.deathFloors.add(Integer.parseInt(d));
                    }
                }
            }
            current.floors.add(f);
            if (f.died || f.timeout) {
                current.deathFloor = f.floor;
            }
        }
        return out;
    }

    static String csv(List<RunResult> results) {
        StringBuilder sb = new StringBuilder("profile,seed,victory,floor,died,timeout,death_room,level,attack,defense,"
                + "max_hp,weapon,category,combat_s,rooms,kills,damage,potions,boss_s,boss_damage,posture_breaks,"
                + "abilities,gold_in,gold_spent,forge_spent,mode,resumes,relays,events,trials,weapon_abilities,"
                + "perfect_blocks,perfect_dodges,counters,cadence_pulses,salvaged,death_floors,forced_category\n");
        for (RunResult r : results) {
            for (FloorStats f : r.floors) {
                sb.append(String.format(Locale.ROOT, "%s,%d,%b,%d,%b,%b,\"%s\",%d,%d,%d,%d,\"%s\",%s,%.1f,%d,%d,%d,%d,%.1f,%d,%d,%d,%d,%d,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%s,%s%n",
                        r.profile.name(), r.seed, r.victory, f.floor, f.died, f.timeout, f.deathRoom.replace('"', '\''),
                        f.level, f.attack, f.defense, f.maxHp, f.weapon, f.weaponCategory, f.combatSeconds, f.rooms,
                        f.enemiesKilled, f.damageTaken, f.potionsUsed, f.bossSeconds, f.bossDamage, f.postureBreaks,
                        f.abilities, f.goldCollected, f.goldSpent, f.forgeSpent,
                        r.checkpoints ? "checkpoints" : "classica", r.resumes, r.relaysUsed, r.eventsChosen,
                        r.trialsWon, r.weaponAbilities, r.perfectBlocks, r.perfectDodges, r.counters,
                        r.cadencePulses, r.salvaged,
                        r.deathFloors.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(";")),
                        FORCED_CATEGORY == null ? "-" : FORCED_CATEGORY.name()));
            }
        }
        return sb.toString();
    }

    private static double median(List<Double> v) {
        if (v.isEmpty()) {
            return Double.NaN;
        }
        List<Double> c = new ArrayList<>(v);
        java.util.Collections.sort(c);
        int n = c.size();
        return n % 2 == 1 ? c.get(n / 2) : (c.get(n / 2 - 1) + c.get(n / 2)) / 2;
    }

    private static String fmt(double v) {
        return Double.isNaN(v) ? "-" : String.format(Locale.ROOT, "%.0f", v);
    }

    private static String fmt1(double v) {
        return Double.isNaN(v) ? "-" : String.format(Locale.ROOT, "%.1f", v);
    }

    /** Causa resumida da derrota: o chefe, ou "sala comum (andares X–Y)". */
    static String cause(RunResult r) {
        if (r.victory) {
            return "-";
        }
        FloorStats f = r.floors.get(r.floors.size() - 1);
        String room = f.deathRoom;
        if (f.timeout) {
            return "tempo esgotado";
        }
        if (room.startsWith("BOSS:")) {
            return room.substring(5).strip().split("  ")[0].replaceAll(" (Cristal de Corrupção|Esporângio|Corrupted Slime).*", "");
        }
        return f.floor <= 5 ? "sala comum (1–5)" : f.floor <= 10 ? "sala comum (6–10)"
                : f.floor <= 15 ? "sala comum (11–15)" : f.floor <= 20 ? "sala comum (16–20)"
                : f.floor <= 25 ? "sala comum (21–25)" : "sala comum (26–30)";
    }

    static String report(List<RunResult> results, int last, int seeds) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Relatório de balanceamento — simulação com bot\n\n");
        sb.append("**Isto é uma simulação, não sessões reais de jogo.** O bot `BalanceBot` joga o jogo real (mesmo ")
                .append("combate, IA, XP, loot, corrupção e chefes) apertando teclas, com simplificações:\n\n")
                .append("- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);\n")
                .append("- compra direto nos sistemas, no fim de cada andar (forja da Chloe e poções do Luke);\n")
                .append("- coleta itens e ouro automaticamente quando a sala acaba;\n")
                .append("- reage aos ataques anunciados com a mesma probabilidade (0,70) em todos os perfis;\n")
                .append("- só o perfil de ressonâncias gera frequências e guarda habilidades de propósito.\n\n")
                .append(String.format(Locale.ROOT, "Partidas: %d seeds por perfil (1001–%d), andares 1–%d, mesmas ",
                        seeds, 1000 + seeds, last))
                .append("seeds e condições iniciais em todos os perfis.\n\n");
        sb.append("## Recursos de cada perfil\n\n| Perfil | Troca equipamento | Forja | Raridade | Ressonâncias |\n")
                .append("|---|---|---|---|---|\n")
                .append("| Espada inicial sem forja | não | não | — | incidentais |\n")
                .append("| Espada inicial com forja | não | sim | — | incidentais |\n")
                .append("| Evolução equilibrada | sim (ATK/DEF/vida) | sim | o que achar | incidentais |\n")
                .append("| Build ofensiva | sim (ATK, crítico) | sim | o que achar | incidentais |\n")
                .append("| Build defensiva | sim (DEF, armadura pesada) | sim | o que achar | incidentais |\n")
                .append("| Build de mobilidade | sim (velocidade, adagas) | sim | o que achar | incidentais |\n")
                .append("| Ressonâncias intencionais | sim (acessórios de ressonância) | sim | o que achar | ")
                .append("de propósito |\n")
                .append("| Recompensas desfavoráveis | só comuns dos achados; compra na Chloe | sim | comum nos achados | incidentais |\n")
                .append("| Raridade elevada | recebe o melhor raro/épico/lendário | sim | alta | incidentais |\n\n")
                .append("Todos sobem de nível do mesmo jeito: progressão de nível e de equipamento são medidas separadas ")
                .append("(ATK/DEF/vida abaixo incluem as duas).\n\n");
        boolean anyCheckpoint = results.stream().anyMatch(r -> r.checkpoints);
        sb.append(anyCheckpoint ? "**Modo: Expedição com checkpoints.** Vitórias limpas e vitórias depois de retomadas são "
                + "contadas separadamente (tabela abaixo) e nunca somadas na mesma coluna.\n\n"
                : "**Modo: Expedição Clássica (sem checkpoints).**\n\n");
        if (anyCheckpoint) {
            sb.append("## Checkpoints\n\n| Perfil | Vitórias limpas | Vitórias com retomada | Sem vitória | ")
                    .append("Retomadas médias | Retomadas nas vitórias |\n|---|---|---|---|---|---|\n");
            for (Profile profile : Profile.values()) {
                List<RunResult> rs = results.stream().filter(r -> r.profile == profile).toList();
                if (rs.isEmpty()) {
                    continue;
                }
                long clean = rs.stream().filter(r -> r.victory && r.resumes == 0).count();
                long withResume = rs.stream().filter(r -> r.victory && r.resumes > 0).count();
                double avg = rs.stream().mapToInt(r -> r.resumes).average().orElse(0);
                double avgWin = rs.stream().filter(r -> r.victory).mapToInt(r -> r.resumes).average().orElse(0);
                sb.append(String.format(Locale.ROOT, "| %s | %d | %d | %d | %.1f | %.1f |%n", profile.label, clean,
                        withResume, rs.size() - clean - withResume, avg, avgWin));
            }
            sb.append('\n');
        }
        sb.append("## Fundição: relés e eventos (média por partida)\n\n| Perfil | Relés usados | Eventos escolhidos | ")
                .append("Provas cumpridas |\n|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            List<RunResult> rs = results.stream().filter(r -> r.profile == profile).toList();
            if (!rs.isEmpty()) {
                sb.append(String.format(Locale.ROOT, "| %s | %.1f | %.1f | %.1f |%n", profile.label,
                        rs.stream().mapToInt(r -> r.relaysUsed).average().orElse(0),
                        rs.stream().mapToInt(r -> r.eventsChosen).average().orElse(0),
                        rs.stream().mapToInt(r -> r.trialsWon).average().orElse(0)));
            }
        }
        sb.append('\n');
        sb.append("## Resultados por perfil\n\n| Perfil | Vitórias | Andar médio | Keeper (5) vencido | ")
                .append("Cavaleiro (10) vencido | Malakar (20) vencido | Varkos (25) vencido | s/inimigo comum | ")
                .append("Dano/andar | Poções/partida | Quebras de postura/partida ")
                .append("| Habilidades/partida |\n|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            List<RunResult> rs = results.stream().filter(r -> r.profile == profile).toList();
            if (rs.isEmpty()) {
                continue;
            }
            int wins = 0;
            int k5 = 0;
            int k10 = 0;
            int k20 = 0;
            int k25 = 0;
            double floors = 0;
            double sec = 0;
            int kills = 0;
            double dmg = 0;
            int nf = 0;
            double pots = 0;
            double breaks = 0;
            double abil = 0;
            for (RunResult r : rs) {
                wins += r.victory ? 1 : 0;
                k5 += r.floors.size() > 5 || r.victory ? 1 : 0;
                k10 += r.floors.size() > 10 || r.victory ? 1 : 0;
                k20 += r.floors.size() > 20 || r.victory ? 1 : 0;
                k25 += r.floors.size() > 25 || r.victory ? 1 : 0;
                floors += r.floors.size();
                for (FloorStats f : r.floors) {
                    sec += f.combatSeconds - Math.max(0, f.bossSeconds);
                    kills += f.enemiesKilled - (f.bossSeconds >= 0 ? 1 : 0);
                    dmg += f.damageTaken;
                    nf++;
                    pots += f.potionsUsed;
                    breaks += f.postureBreaks;
                    abil += f.abilities;
                }
            }
            int n = rs.size();
            sb.append(String.format(Locale.ROOT, "| %s | %d/%d (%.0f%%) | %.1f | %.0f%% | %.0f%% | %.0f%% | %.0f%% | %.1f | %.0f | %.1f | %.1f | %.1f |%n",
                    profile.label, wins, n, 100.0 * wins / n, floors / n, 100.0 * k5 / n, 100.0 * k10 / n,
                    100.0 * k20 / n, 100.0 * k25 / n,
                    kills == 0 ? 0 : sec / kills, nf == 0 ? 0 : dmg / nf, pots / n, breaks / n, abil / n));
        }
        sb.append("\n## Causa das derrotas\n\n| Perfil | Causas (partidas) |\n|---|---|\n");
        for (Profile profile : Profile.values()) {
            java.util.Map<String, Integer> causes = new java.util.TreeMap<>();
            for (RunResult r : results) {
                if (r.profile == profile && !r.victory) {
                    causes.merge(cause(r), 1, Integer::sum);
                }
            }
            StringBuilder c = new StringBuilder();
            causes.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue())
                    .forEach(e -> c.append(c.length() == 0 ? "" : "; ").append(e.getKey()).append(" (")
                            .append(e.getValue()).append(')'));
            sb.append("| ").append(profile.label).append(" | ").append(c.length() == 0 ? "nenhuma" : c).append(" |\n");
        }
        sb.append("\n## Chefes: duração e dano recebido (mediana das lutas vencidas e perdidas)\n\n| Perfil | ")
                .append("Keeper (5) s | Keeper dano | Cavaleiro (10) s | Cavaleiro dano | Mantenedor (15) s | ")
                .append("Mantenedor dano | Malakar (20) s | Malakar dano | Varkos (25) s | Varkos dano | Axioma (30) s | ")
                .append("Axioma dano |\n|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            StringBuilder row = new StringBuilder("| " + profile.label);
            for (int bf : new int[]{5, 10, 15, 20, 25, 30}) {
                List<Double> secs = new ArrayList<>();
                List<Double> dmg = new ArrayList<>();
                for (RunResult r : results) {
                    if (r.profile == profile && r.floors.size() >= bf && r.floors.get(bf - 1).bossSeconds >= 0) {
                        secs.add(r.floors.get(bf - 1).bossSeconds);
                        dmg.add((double) r.floors.get(bf - 1).bossDamage);
                    }
                }
                row.append(" | ").append(fmt(median(secs))).append(" | ").append(fmt(median(dmg)));
            }
            sb.append(row).append(" |\n");
        }
        sb.append("\n## Evolução de atributos (média ao fim do andar; inclui nível e equipamento)\n\n| Perfil | ")
                .append("ATK 5 | ATK 10 | ATK 20 | ATK 25 | ATK 30 | DEF 5 | DEF 10 | DEF 20 | DEF 25 | DEF 30 | Vida 10 | ")
                .append("Vida 20 | Vida 30 | Nível 10 | Nível 30 |\n")
                .append("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            StringBuilder row = new StringBuilder("| " + profile.label);
            for (String what : new String[]{"atk", "def", "hp", "lvl"}) {
                int[] at = what.equals("hp") ? new int[]{10, 20, 30} : what.equals("lvl") ? new int[]{10, 30}
                        : new int[]{5, 10, 20, 25, 30};
                for (int fl : at) {
                    double sum = 0;
                    int n = 0;
                    for (RunResult r : results) {
                        if (r.profile == profile && r.floors.size() >= fl) {
                            FloorStats f = r.floors.get(fl - 1);
                            sum += switch (what) {
                                case "atk" -> f.attack;
                                case "def" -> f.defense;
                                case "hp" -> f.maxHp;
                                default -> f.level;
                            };
                            n++;
                        }
                    }
                    row.append(" | ").append(n == 0 ? "-" : fmt(sum / n));
                }
            }
            sb.append(row).append(" |\n");
        }
        sb.append("\n## Economia (média por partida)\n\n| Perfil | Ouro obtido (coleta + vendas) | Ouro gasto | ")
                .append("Gasto na forja | Ouro por inimigo derrotado |\n|---|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            double in = 0;
            double out = 0;
            double forge = 0;
            int kills = 0;
            int n = 0;
            for (RunResult r : results) {
                if (r.profile != profile) {
                    continue;
                }
                n++;
                for (FloorStats f : r.floors) {
                    in += f.goldCollected;
                    out += f.goldSpent;
                    forge += f.forgeSpent;
                    kills += f.enemiesKilled;
                }
            }
            if (n > 0) {
                sb.append(String.format(Locale.ROOT, "| %s | %.0f | %.0f | %.0f | %.1f |%n", profile.label, in / n,
                        out / n, forge / n, kills == 0 ? 0 : in / kills));
            }
        }
        sb.append("\n## Equipamento final e desempenho por categoria de arma\n\n| Categoria (arma ao fim) | Partidas | ")
                .append("Vitórias | Andar médio |\n|---|---|---|---|\n");
        java.util.Map<String, double[]> cat = new java.util.TreeMap<>();
        for (RunResult r : results) {
            FloorStats f = r.floors.get(r.floors.size() - 1);
            double[] v = cat.computeIfAbsent(f.weaponCategory, k -> new double[3]);
            v[0]++;
            v[1] += r.victory ? 1 : 0;
            v[2] += r.floors.size();
        }
        for (var e : cat.entrySet()) {
            sb.append(String.format(Locale.ROOT, "| %s | %.0f | %.0f (%.0f%%) | %.1f |%n", e.getKey(), e.getValue()[0],
                    e.getValue()[1], 100 * e.getValue()[1] / e.getValue()[0], e.getValue()[2] / e.getValue()[0]));
        }
        sb.append("\n## Por andar (todas as partidas que chegaram ao andar)\n\n| Andar | Partidas | s/sala | ")
                .append("s/inimigo | Dano recebido | Poções | Derrotas aqui |\n|---|---|---|---|---|---|---|\n");
        for (int floor = 1; floor <= last; floor++) {
            int n = 0;
            int deathsHere = 0;
            double sec = 0;
            double dmg = 0;
            double pots = 0;
            double fightSec = 0;
            int kills = 0;
            for (RunResult r : results) {
                if (r.floors.size() < floor) {
                    continue;
                }
                FloorStats f = r.floors.get(floor - 1);
                n++;
                sec += f.rooms == 0 ? 0 : f.combatSeconds / f.rooms;
                fightSec += f.combatSeconds - Math.max(0, f.bossSeconds);
                kills += f.enemiesKilled - (f.bossSeconds >= 0 ? 1 : 0);
                dmg += f.damageTaken;
                pots += f.potionsUsed;
                deathsHere += f.died || f.timeout ? 1 : 0;
            }
            if (n > 0) {
                sb.append(String.format(Locale.ROOT, "| %d | %d | %.1f | %.1f | %.0f | %.1f | %d |%n", floor, n,
                        sec / n, kills == 0 ? 0 : fightSec / kills, dmg / n, pots / n, deathsHere));
            }
        }
        return sb.toString();
    }
}
