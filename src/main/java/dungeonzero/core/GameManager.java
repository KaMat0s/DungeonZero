package dungeonzero.core;

import dungeonzero.ai.AINotices;
import dungeonzero.ai.AISystem;
import dungeonzero.combat.BlockSystem;
import dungeonzero.combat.CombatActionTracker;
import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.CombatSystem;
import dungeonzero.combat.EliteSystem;
import dungeonzero.combat.DodgeSystem;
import dungeonzero.combat.ResonanceAbilities;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceState;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.dungeon.BossSchedule;
import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Dungeon;
import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.items.Attribute;
import dungeonzero.items.Chest;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Item;
import dungeonzero.items.LootTable;
import dungeonzero.items.LootLuck;
import dungeonzero.shop.ShopSystem;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.systems.DialogueSystem;
import dungeonzero.combat.ResonanceWeavingSystem;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.systems.InteractionSystem;
import dungeonzero.ui.MerchantSessionView;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.CorruptionSystem;
import dungeonzero.systems.ExperienceSystem;
import dungeonzero.systems.LevelUpSystem;
import dungeonzero.systems.Upgrade;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.ItemSystem;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.RunRecords;
import dungeonzero.systems.SoundSystem;
import dungeonzero.systems.LevelSystem;
import dungeonzero.systems.MessageSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.systems.PickupSystem;
import dungeonzero.systems.StatusEffectSystem;
import dungeonzero.systems.TutorialSystem;
import dungeonzero.ui.GameView;
import dungeonzero.utils.GameConfig;

import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Coordena a partida: estado global, andar e sala atuais, jogador e a ordem de atualização dos sistemas.
 * A entrada do jogador fica no {@link PlayerController}; as consequências dos eventos de combate no
 * {@link CombatEventHandler}. Não desenha nada; expõe o estado aos renderizadores por meio de {@link GameView}.
 */
public class GameManager implements GameView {

    private static final double FLOOR_TRANSITION_SECONDS = 0.6;
    private static final double SANCTUARY_BANNER_SECONDS = 3.0;

    private final InputHandler input;
    private final ResonanceConfig resonanceConfig;
    private final CollisionSystem collision = new CollisionSystem();
    private final DodgeSystem dodge = new DodgeSystem(collision);
    private final BlockSystem block = new BlockSystem();
    private final EliteSystem elites = new EliteSystem();
    private final CorruptionSystem corruptionSystem = new CorruptionSystem();
    private LootLuck lootLuck = new LootLuck();
    private final CombatSystem combat;
    private final AISystem ai = new AISystem(0L, collision);
    private final SoundSystem sound = new SoundSystem(!GraphicsEnvironment.isHeadless());
    /** Música adaptativa (sem saída de áudio em ambiente sem tela: o estado continua sendo seguido). */
    private final dungeonzero.audio.MusicManager music =
            new dungeonzero.audio.MusicManager(!GraphicsEnvironment.isHeadless());
    private boolean musicPhasePending;
    private final PickupSystem pickups = new PickupSystem();
    private final ItemSystem items = new ItemSystem();
    private final ShopSystem shops = new ShopSystem(0L);
    private final DialogueSystem dialogue = new DialogueSystem();
    private final ResonanceWeavingSystem weaving = new ResonanceWeavingSystem();
    private final InteractionSystem interactions = new InteractionSystem();
    private final LevelSystem levels = new LevelSystem();
    private final DungeonGenerator generator = new DungeonGenerator();
    /** Eventos de decisão da Fundição (escolhas, provas e riscos). */
    private final DecisionEventSystem decisions = new DecisionEventSystem();
    /** Legado do Zero: desbloqueios permanentes (valem a partir da expedição seguinte). */
    private final dungeonzero.systems.LegacyProgression legacy;
    /** Itens bloqueados nesta expedição (fixados no começo dela; gravados no salvamento). */
    private java.util.Set<String> expeditionLocked = java.util.Set.of();
    /** Pesos de evento usados ao gerar o andar atual (gravados para a regeneração ser idêntica ao carregar). */
    private double[] floorEventBias;
    private double[] pendingEventBias;
    /** Plano do diretor de encontros para o andar atual (gravado) e o pendente de um carregamento. */
    private dungeonzero.dungeon.EncounterDirector.Plan floorPlan = dungeonzero.dungeon.EncounterDirector.Plan.neutral();
    private dungeonzero.dungeon.EncounterDirector.Plan pendingPlan;
    private final EffectSystem effects = new EffectSystem();
    private final MessageSystem messages = new MessageSystem();
    private final ParticleSystem particles = new ParticleSystem();
    private final AreaEffectSystem areas = new AreaEffectSystem();
    private final StatusEffectSystem statusEffects = new StatusEffectSystem();
    private final TutorialSystem tutorial = new TutorialSystem();
    private final CombatEventHandler events;
    private final ResonanceSystem resonance;
    private final PlayerController controller;
    private final InventoryController inventoryController;
    private final ItemEventHandler itemEvents;
    private final MerchantController merchantController;
    private final ResonanceAbilities abilities;
    private final MenuController menu;
    private final ExperienceSystem experience = new ExperienceSystem();
    private final LevelUpSystem levelUps = new LevelUpSystem();
    private final LevelUpController levelUp;
    /** Sorteio das melhorias de nível (gerador próprio, derivado da seed). */
    private Random progressRandom = new Random(1);
    /** Dano total recebido ao entrar na sala atual (desafio "sala sem dano"). */
    private long roomDamageMark;
    private final OptionsStore optionsStore;
    private final RunRecords records;
    /** Estatísticas da Expedição Clássica (separadas: sem comparações injustas com a de checkpoints). */
    private final RunRecords classicRecords;
    static final String CLASSIC_PREFIX = "classic.";
    private final CheckpointManager checkpoints;
    /** Modo, identificador e derrotas da expedição atual (as derrotas atravessam as retomadas de checkpoint). */
    private ExpeditionMode mode = ExpeditionMode.EXPEDITION;
    private String expeditionId = "";
    private int expeditionDeaths;
    private boolean checkpointFailedShown;
    private boolean gameOverDetail;
    private dungeonzero.combat.FoundrySystem foundry = new dungeonzero.combat.FoundrySystem(21);
    private boolean relayInteractPending;
    private int foundryActivations;
    private int foundryOverloads;
    /** Há uma partida em andamento (pode ser continuada pelo menu inicial). */
    private boolean activeRun;
    /** Arquivo do ponto de salvamento (null = não grava: testes sem pasta de opções). */
    private final java.nio.file.Path savePath;
    /** Sorteador da masmorra e proteção contra azar de antes da geração do andar atual (para refazê-lo igual). */
    private String floorRandomState;
    private int floorLuckStreak;
    private int floorLuckProtected;
    private boolean saveWarningShown;
    /** Grava fora da thread do jogo (null = não grava). */
    private final SaveWriter saveWriter;
    /** Inimigos de cada sala logo depois da geração do andar (identificam quem morreu na partida salva). */
    private List<List<Enemy>> floorEnemies = List.of();
    /** Salvamento automático: segundos de jogo desde a última gravação. */
    private double autosaveTimer;
    /** Aviso "Jogo salvo" no HUD (segundos restantes). */
    private double saveIndicator;
    /** Pedido de gravação no próximo quadro (ao pausar). */
    private volatile boolean saveRequested;
    /** Intervalo máximo entre gravações automáticas (o jogo também grava ao limpar sala, pausar, descer e fechar). */
    public static final double AUTOSAVE_SECONDS = 15.0;
    private Runnable exitHandler = () -> { };
    private java.util.function.Consumer<Boolean> displayHandler;

    private GameState state = GameState.MENU;
    private Dungeon dungeon;
    private Room currentRoom;
    private Player player;
    private CombatStatistics statistics = new CombatStatistics();
    private double playTimeSeconds;
    /** Relógio das animações ambientais (continua com lojas e inventário abertos; para na pausa). */
    private double animationTime;
    private int sanctuaryVisits;
    /** Fim de partida: [I] alterna entre o relatório da IA e o de comércio. */
    private boolean commerceReportVisible;
    private boolean debugVisible;
    private boolean aiOverlayVisible = true;
    private double transitionTimer;
    private double transitionDuration = GameConfig.ROOM_TRANSITION_SECONDS;

    public GameManager(InputHandler input) {
        this(input, ResonanceConfig.DEFAULT);
    }

    public GameManager(InputHandler input, ResonanceConfig resonanceConfig) {
        this(input, resonanceConfig, new OptionsStore(null));
    }

    /**
     * @param optionsStore onde ler e gravar as opções (o jogo usa {@link OptionsStore#forCurrentUser()}; os testes,
     *                     um arquivo temporário ou nenhum)
     */
    public GameManager(InputHandler input, ResonanceConfig resonanceConfig, OptionsStore optionsStore) {
        this.input = input;
        this.resonanceConfig = resonanceConfig;
        this.combat = new CombatSystem(collision, dodge, block, resonanceConfig);
        this.events = new CombatEventHandler(effects, particles, messages, tutorial,
                () -> statistics, () -> player, this::getFloorNumber);
        this.resonance = new ResonanceSystem(resonanceConfig, events);
        events.attach(resonance);
        events.attach(ai);
        events.attach(sound);
        ai.setNoticeSink((notice, subtitle) -> events.showAINotice(notice.getText(), subtitle,
                notice == AINotices.Notice.KEEPER));
        ai.setPhaseListener((keeper, phase) -> {
            events.onKeeperPhase(keeper, phase);
            musicPhasePending = true; // a música marca a troca de fase
        });
        this.abilities = new ResonanceAbilities(resonanceConfig, combat);
        this.controller = new PlayerController(input, collision, combat, dodge, block, resonance, abilities,
                areas, effects, particles, events);
        this.inventoryController = new InventoryController(input, items);
        this.itemEvents = new ItemEventHandler(effects, particles, messages, () -> statistics, ai);
        this.merchantController = new MerchantController(input, shops, dialogue, weaving);
        this.resonance.setLoadout(weaving.getLoadout());
        this.optionsStore = optionsStore;
        this.savePath = optionsStore.getFile() == null ? null
                : optionsStore.getFile().resolveSibling(RunSave.FILE_NAME);
        this.saveWriter = savePath == null ? null : new SaveWriter(savePath);
        this.legacy = new dungeonzero.systems.LegacyProgression(
                savePath == null ? null : savePath.resolveSibling("legacy.properties"));
        this.checkpoints = new CheckpointManager(savePath == null ? null : savePath.resolveSibling("checkpoint.properties"));
        this.levelUp = new LevelUpController(input);
        this.records = optionsStore.loadRecords();
        this.classicRecords = optionsStore.loadRecords(CLASSIC_PREFIX);
        this.menu = new MenuController(input, optionsStore.load(), optionsStore, this::applyOptions,
                () -> isRunInProgress() || hasSavedRun(), () -> records);
        this.menu.setClassicRecords(() -> classicRecords);
        this.menu.setLegacyLine(() -> {
            StringBuilder b = new StringBuilder("Legado do Zero: ");
            int n = 0;
            for (dungeonzero.systems.LegacyProgression.Unlock u : dungeonzero.systems.LegacyProgression.Unlock.values()) {
                if (legacy.isUnlocked(u)) {
                    b.append(n++ == 0 ? "" : ", ").append(u.getItemName());
                }
            }
            return n == 0 ? "Legado do Zero: nenhuma conquista ainda (Varkos, Axioma, 15 relés numa expedição)"
                    : b.append(" (" + n + "/" + dungeonzero.systems.LegacyProgression.Unlock.values().length + ")")
                    .toString();
        });
        applyOptions(menu.getOptions());
        menu.setSavedRunInfo(() -> isRunInProgress() || !hasSavedRun() ? "" : RunSave.describe(RunSave.read(savePath)));
    }

    /** Aplica tela cheia (true) ou janela (false); o Game troca o modo da janela. Null = sem janela (testes). */
    public void setDisplayHandler(java.util.function.Consumer<Boolean> displayHandler) {
        this.displayHandler = displayHandler;
        if (displayHandler != null && menu != null) {
            displayHandler.accept(menu.getOptions().isFullscreen());
        }
    }

    /** O que fazer quando o jogador escolhe "Sair" no menu (o Game fecha a janela). */
    public void setExitHandler(Runnable exitHandler) {
        this.exitHandler = exitHandler;
    }

    /** Aplica volume e dicas na hora (chamado ao mudar uma opção). */
    private void applyOptions(GameOptions options) {
        sound.setVolumes(options.getMusicVolume(), options.getEffectsVolume());
        music.setVolume(options.getMusicVolume());
        dungeonzero.ui.VisualComfort.setReduceFlashes(options.isReduceFlashes());
        tutorial.setEnabled(options.isTutorialEnabled());
        effects.setShakeScale(options.isReduceShake() ? 0.25 : 1.0);
        if (displayHandler != null) {
            displayHandler.accept(options.isFullscreen());
        }
    }

    /** HUD compacta (tecla H): minimapa e efeitos temporários recolhidos. */
    public boolean isHudCompact() {
        return menu != null && menu.getOptions().isHudCompact();
    }

    /** Escala da interface escolhida nas opções (1,0 = 100%). */
    public double getUiScale() {
        return menu == null ? 1.0 : menu.getOptions().getUiScale() / 100.0;
    }

    /** Inicia uma partida com seed aleatória. */
    public void newGame() {
        newGame(System.nanoTime());
    }

    /** Nova expedição no modo indicado. */
    public void newGame(ExpeditionMode chosen) {
        mode = chosen;
        newGame(System.nanoTime());
    }

    /** Inicia uma partida do zero com a seed indicada, recriando todo o estado (modo atual). */
    public void newGame(long seed) {
        resetRun(seed);
        decisions.reset();
        expeditionLocked = legacy.lockedItems();
        ItemCatalog.setLegacyLocked(expeditionLocked);
        expeditionId = java.util.UUID.randomUUID().toString();
        expeditionDeaths = 0;
        checkpoints.clear("nova expedição");
        Floor floor = generateFloor(1);
        Point spawn = floor.getStartRoom().getSpawnTile();
        player = Player.atTile(spawn.x, spawn.y);
        ItemCatalog.giveStartingKit(player.getInventory());
        enterRoom(floor.getStartRoom());
        startTransition(FLOOR_TRANSITION_SECONDS);
        state = GameState.PLAYING;
        announceFloor();
        tutorial.trigger(TutorialSystem.Tip.CONTROLS, 1);
        saveNow(false);
        recordCheckpoint();
    }

    /** Recria todos os sistemas para uma partida com a seed dada (sem gerar andar nem jogador). */
    private void resetRun(long seed) {
        dungeon = new Dungeon(seed);
        progressRandom = new Random(seed ^ 0x5EED_1E7EL);
        lootLuck = new LootLuck();
        corruptionSystem.reset();
        generator.setLuck(lootLuck);
        items.setLuck(lootLuck);
        combat.setCritRandom(new Random(seed ^ 0xC217_1CA1L));
        statistics = new CombatStatistics();
        resonance.reset();
        combat.reset();
        effects.clear();
        messages.clear();
        particles.clear();
        areas.clear();
        tutorial.resetForNewGame();
        ai.newGame(seed);
        items.reset();
        shops.newGame(seed);
        dialogue.newGame(seed);
        weaving.newGame();
        abilities.cancelPending();
        merchantController.close();
        playTimeSeconds = 0;
        animationTime = 0;
        sanctuaryVisits = 0;
        commerceReportVisible = false;
        activeRun = true;
    }

    // ---------- ponto de salvamento (começo de cada andar) ----------

    /** Há uma partida gravada em disco que pode ser continuada. */
    public boolean hasSavedRun() {
        return RunSave.exists(savePath);
    }

    /**
     * Grava a partida no ponto exato (sala, posição, inimigos, baús, itens no chão…).
     *
     * @param sync verdadeiro para gravar já, nesta thread (ao fechar o jogo); falso agenda na thread de gravação
     * @return falso se não há como gravar ou se a gravação síncrona falhou
     */
    private boolean saveNow(boolean sync) {
        if (saveWriter == null || player == null || !player.isAlive() || floorRandomState == null
                || dungeon == null || getFloor() == null || !activeRun) {
            return false;
        }
        java.util.Properties data = captureRun();
        autosaveTimer = 0;
        if (!saveWriter.isLastWriteOk() && !saveWarningShown) {
            saveWarningShown = true;
            messages.show("Não foi possível salvar a partida no disco; ela vale até fechar o jogo.");
        }
        if (sync) {
            return saveWriter.writeNow(data);
        }
        saveWriter.submit(data);
        saveIndicator = 1.6;
        return true;
    }

    /** Tipos que podem surgir durante a luta e precisam ser recriados ao carregar (invocações, cristais). */
    private Enemy createSummon(String type, double x, double y) {
        dungeonzero.entities.Difficulty d = levels.difficultyFor(getFloorNumber());
        return switch (type) {
            case "CorruptionCrystal" -> new dungeonzero.entities.caverns.CorruptionCrystal(x, y);
            case "SporePod" -> new dungeonzero.entities.caverns.SporePod(x, y);
            case "CrystalBug" -> new dungeonzero.entities.caverns.CrystalBug(x, y, d);
            case "CorruptedSlime" -> new dungeonzero.entities.caverns.CorruptedSlime(x, y, d);
            case "CorruptedSkeleton" -> new dungeonzero.entities.caverns.CorruptedSkeleton(x, y, d);
            case "CorruptedGoblin" -> new dungeonzero.entities.caverns.CorruptedGoblin(x, y, d);
            default -> null;
        };
    }

    /**
     * Estado de combate além do mapa: memória adaptativa da IA, estado completo de cada inimigo vivo (gerado ou
     * invocado: vida, postura, preparação, recargas, fase vista do chefe), recargas do jogador e da poção,
     * ressonâncias acumuladas e o efeito de corrupção em andamento.
     */
    private void captureCombatState(java.util.Properties data) {
        ai.exportMemory(data);
        List<Room> rooms = getFloor().getRooms();
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            List<Enemy> generated = i < floorEnemies.size() ? floorEnemies.get(i) : List.of();
            int spawned = 0;
            for (Enemy e : room.getEnemies()) {
                if (!e.isAlive()) {
                    continue;
                }
                int index = indexOfSame(generated, e);
                if (index >= 0) {
                    ai.exportEnemy(e, "en." + i + "." + index + ".", data);
                } else {
                    String prefix = "sp." + i + "." + spawned + ".";
                    data.setProperty(prefix + "type", e.getClass().getSimpleName());
                    ai.exportEnemy(e, prefix, data);
                    spawned++;
                }
            }
            data.setProperty("sp." + i, String.valueOf(spawned));
        }
        dungeonzero.utils.FieldState.exportNamed(player, "pc.", data, "attackCooldown", "dodgeCooldown",
                "invulnerabilityTimer");
        data.setProperty("potionCooldown", String.valueOf(items.getPotionCooldown()));
        dungeonzero.utils.FieldState.export(resonance, "res.", data, RESONANCE_PARTS);
        dungeonzero.utils.FieldState.export(player.getCorruption(), "cor.", data);
    }

    private static final java.util.Set<Class<?>> RESONANCE_PARTS = java.util.Set.of(
            dungeonzero.combat.ResonanceState.class, dungeonzero.combat.CombatActionTracker.class);

    /** Restaura o que {@link #captureCombatState} gravou (formato 3; salvos antigos não têm estas chaves). */
    private void restoreCombatState(java.util.Properties data) {
        ai.importMemory(data);
        ai.resumeRoom(currentRoom);
        List<Room> rooms = getFloor().getRooms();
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            boolean here = room == currentRoom;
            List<Enemy> generated = i < floorEnemies.size() ? floorEnemies.get(i) : List.of();
            for (int j = 0; j < generated.size(); j++) {
                Enemy e = generated.get(j);
                if (indexOfSame(room.getEnemies(), e) >= 0) {
                    ai.importEnemy(e, "en." + i + "." + j + ".", data, here);
                }
            }
            int spawned = Integer.parseInt(data.getProperty("sp." + i, "0"));
            for (int k = 0; k < spawned; k++) {
                String prefix = "sp." + i + "." + k + ".";
                Enemy summon = createSummon(data.getProperty(prefix + "type", ""),
                        Double.parseDouble(data.getProperty(prefix + "x", "0")),
                        Double.parseDouble(data.getProperty(prefix + "y", "0")));
                if (summon != null) {
                    room.getEnemies().add(summon);
                    ai.importEnemy(summon, prefix, data, here);
                } else {
                    RunSave.log(savePath, "criatura invocada de tipo desconhecido ignorada: "
                            + data.getProperty(prefix + "type"));
                }
            }
        }
        dungeonzero.utils.FieldState.restore(player, "pc.", data);
        items.restorePotionCooldown(Double.parseDouble(data.getProperty("potionCooldown", "0")));
        dungeonzero.utils.FieldState.restore(resonance, "res.", data, RESONANCE_PARTS);
        dungeonzero.utils.FieldState.restore(player.getCorruption(), "cor.", data);
    }

    private static int indexOfSame(List<Enemy> list, Enemy e) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == e) {
                return i;
            }
        }
        return -1;
    }

    /** Espera as gravações agendadas terminarem (testes e antes de ler o arquivo). */
    void flushSaves() {
        if (saveWriter != null) {
            saveWriter.flush();
        }
    }

    /** Estado completo da partida no formato do salvamento (também usado pelos checkpoints). */
    private java.util.Properties captureRun() {
        java.util.Properties data = RunSave.capture(new RunSave.Snapshot(dungeon.getSeed(), getFloorNumber(),
                floorRandomState, floorLuckStreak, floorLuckProtected, progressRandom, player, statistics,
                shops.getStatistics(), weaving.getLoadout(), playTimeSeconds, sanctuaryVisits));
        RunSave.captureFloor(data, getFloor(), currentRoom, floorEnemies, player.getX(), player.getY(),
                RunSave.encode(dungeon.getRandom()), lootLuck.getStreak(), lootLuck.getProtectedRolls(), shops,
                getFloorNumber());
        captureCombatState(data);
        data.setProperty("expedition.id", expeditionId);
        decisions.capture(data);
        data.setProperty("legacy.locked", String.join(",", expeditionLocked));
        data.setProperty("encounter.plan", floorPlan.encode());
        if (floorEventBias != null) {
            StringBuilder b = new StringBuilder();
            for (double v : floorEventBias) {
                b.append(b.length() == 0 ? "" : ";").append(v);
            }
            data.setProperty("event.bias", b.toString());
        }
        data.setProperty("expedition.mode", mode.name());
        data.setProperty("expedition.deaths", String.valueOf(expeditionDeaths));
        return data;
    }

    /**
     * Registra o checkpoint se o andar atual é um marco (entrada depois do chefe anterior), no modo Expedição.
     * Chamado na sala de entrada, antes de qualquer combate, compra ou coleta do andar.
     */
    private void recordCheckpoint() {
        if (!mode.usesCheckpoints() || player == null || !player.isAlive()
                || !CheckpointManager.isCheckpointFloor(getFloorNumber())) {
            return;
        }
        boolean ok = checkpoints.record(captureRun(), expeditionId, getFloorNumber());
        if (ok && getFloorNumber() > 1) {
            messages.show("Checkpoint registrado: andar " + getFloorNumber());
        } else if (!ok && checkpoints.getFile() != null && !checkpointFailedShown) {
            checkpointFailedShown = true;
            messages.show("Não foi possível gravar o checkpoint no disco.");
        }
    }

    /** Há checkpoint desta expedição para retomar depois de uma derrota. */
    public boolean hasCheckpoint() {
        return mode.usesCheckpoints() && checkpoints.summary(expeditionId) != null;
    }

    /** Resumo do checkpoint desta expedição (andar, nível, ouro, itens), ou null. */
    public CheckpointManager.Summary getCheckpointSummary() {
        return mode.usesCheckpoints() ? checkpoints.summary(expeditionId) : null;
    }

    public ExpeditionMode getExpeditionMode() {
        return mode;
    }

    public String getExpeditionId() {
        return expeditionId;
    }

    @Override
    public String[] getCheckpointLines() {
        CheckpointManager.Summary c = getCheckpointSummary();
        if (c == null) {
            return null;
        }
        return new String[]{"Checkpoint: andar " + c.floor() + " (" + GameConfig.floorName(c.floor()) + ")",
                "Restaura: nível " + c.level() + ", " + c.gold() + " de ouro, inventário e equipamentos daquele momento",
                "O progresso feito depois do checkpoint não é mantido."};
    }

    @Override
    public boolean isGameOverDetail() {
        return gameOverDetail;
    }

    @Override
    public String getExpeditionModeName() {
        return mode.getDisplayName();
    }

    @Override
    public String getCircuitStatus() {
        if (currentRoom == null || currentRoom.getCircuit() == null || state != GameState.PLAYING) {
            return null;
        }
        dungeonzero.dungeon.ResonanceCircuit c = currentRoom.getCircuit();
        if (c.getPendingOverload() != dungeonzero.dungeon.ResonanceCircuit.Overload.NONE) {
            String what = switch (c.getPendingOverload()) {
                case HEAT_BURST -> "calor";
                case FAST_MACHINES -> "máquinas aceleradas";
                default -> "relés instáveis";
            };
            return String.format(java.util.Locale.ROOT, "Sobrecarga em %.0f s: %s", Math.ceil(c.getOverloadDelay()),
                    what);
        }
        if (c.getLockTimer() > 0) {
            return String.format(java.util.Locale.ROOT, "Relés sem resposta: %.0f s", Math.ceil(c.getLockTimer()));
        }
        if (c.getStabilizedTimer() > 0) {
            return String.format(java.util.Locale.ROOT, "Máquinas paradas: %.0f s", Math.ceil(c.getStabilizedTimer()));
        }
        if (c.getFastTimer() > 0) {
            return String.format(java.util.Locale.ROOT, "Máquinas aceleradas: %.0f s", Math.ceil(c.getFastTimer()));
        }
        if (c.getCadenceTimer() > 0) {
            return String.format(java.util.Locale.ROOT, "Máquinas lentas: %.0f s", Math.ceil(c.getCadenceTimer()));
        }
        if (c.getOffensiveTimer() > 0) {
            return String.format(java.util.Locale.ROOT, "Metal enfraquecido: %.0f s", Math.ceil(c.getOffensiveTimer()));
        }
        return null;
    }

    @Override
    public String getEventStatus() {
        return statistics == null ? null : decisions.statusLine(statistics);
    }

    /** Registra uma conquista do Legado do Zero (só a primeira vez vale; anuncia o que muda nas próximas). */
    private void grantLegacy(dungeonzero.systems.LegacyProgression.Unlock u) {
        if (legacy.unlock(u)) {
            messages.showBanner("LEGADO DO ZERO: " + u.getTitle().toUpperCase(),
                    u.getItemName() + " aparece nas próximas expedições", MessageSystem.Tone.AI, 4.0);
        }
    }

    public dungeonzero.systems.LegacyProgression getLegacy() {
        return legacy;
    }

    /** Eventos de decisão escolhidos e provas cumpridas (bot e relatórios). */
    public int getEventsChosen() {
        return decisions.getChosenCount();
    }

    public int getTrialsWon() {
        return decisions.getTrialsWon();
    }

    /** Relés usados e sobrecargas nesta partida (relatórios e bot). */
    public int getFoundryActivations() {
        return foundryActivations;
    }

    public int getFoundryOverloads() {
        return foundryOverloads;
    }

    /** Derrotas desta expedição (retomadas de checkpoint). */
    @Override
    public int getExpeditionDeaths() {
        return expeditionDeaths;
    }

    /**
     * Retoma do último checkpoint desta expedição depois de uma derrota: restaura exatamente o estado gravado nele
     * (o progresso feito depois se perde) e conta mais uma derrota da expedição.
     *
     * @return falso se não há checkpoint válido desta expedição
     */
    public boolean resumeFromCheckpoint() {
        if (state != GameState.GAME_OVER || !mode.usesCheckpoints()) {
            return false;
        }
        java.util.Properties data = checkpoints.read(expeditionId);
        if (data == null) {
            return false;
        }
        int deaths = expeditionDeaths + 1;
        if (!loadRun(data, checkpoints.getFile())) {
            return false;
        }
        expeditionDeaths = deaths;
        recordsFor(mode).recordCheckpointResume();
        saveRecords();
        RunSave.log(checkpoints.getFile(), "retomado: andar " + getFloorNumber() + ", derrota " + deaths);
        messages.show("Retomado do checkpoint do andar " + getFloorNumber());
        saveNow(false);
        return true;
    }

    private RunRecords recordsFor(ExpeditionMode m) {
        return m == ExpeditionMode.CLASSIC ? classicRecords : records;
    }

    private void saveRecords() {
        optionsStore.saveRecords(records);
        optionsStore.saveRecords(classicRecords, CLASSIC_PREFIX);
    }

    public RunRecords getClassicRecords() {
        return classicRecords;
    }

    /** Segundos restantes do aviso "Jogo salvo" no HUD. */
    @Override
    public double getSaveIndicator() {
        return saveIndicator;
    }

    /** Salvamento automático: no máximo {@link #AUTOSAVE_SECONDS} s de jogo entre gravações. */
    private void updateAutosave(double deltaSeconds) {
        saveIndicator = Math.max(0, saveIndicator - deltaSeconds);
        if (!activeRun || player == null || !player.isAlive() || state == GameState.MENU
                || state == GameState.GAME_OVER || state == GameState.VICTORY) {
            return;
        }
        autosaveTimer += deltaSeconds;
        if (saveRequested) {
            saveRequested = false;
            saveNow(false);
            return;
        }
        // Grava jogando, fora da troca de sala; em menus a gravação já acontece ao pausar.
        if (autosaveTimer >= AUTOSAVE_SECONDS && state == GameState.PLAYING && transitionTimer <= 0) {
            saveNow(false);
        }
    }

    /**
     * Continua a partida gravada: o mesmo andar, refeito igual, com o personagem como estava ao chegar nele.
     *
     * @return falso se o arquivo não existe ou está danificado (nesse caso ele é apagado)
     */
    boolean loadSavedRun() {
        flushSaves();
        java.util.Properties data = RunSave.read(savePath);
        if (data == null) {
            RunSave.quarantine(savePath, "arquivo ilegível ao continuar");
            return false;
        }
        return loadRun(data, savePath);
    }

    /** Recria a partida a partir de um estado gravado (salvamento normal ou checkpoint). */
    private static double[] parseBias(String raw) {
        if (raw == null || raw.isBlank()) {
            return new double[]{1, 1, 1, 1}; // salvos antigos: sem viés
        }
        String[] f = raw.split(";");
        double[] out = new double[f.length];
        for (int i = 0; i < f.length; i++) {
            out[i] = Double.parseDouble(f[i]);
        }
        return out;
    }

    private boolean loadRun(java.util.Properties data, java.nio.file.Path source) {
        try {
            long seed = Long.parseLong(data.getProperty("seed"));
            int floorNumber = Integer.parseInt(data.getProperty("floor"));
            if (floorNumber < 1 || floorNumber > GameConfig.FINAL_FLOOR) {
                throw new IllegalArgumentException("Andar inválido: " + floorNumber);
            }
            resetRun(seed);
            mode = ExpeditionMode.parse(data.getProperty("expedition.mode"));
            expeditionId = data.getProperty("expedition.id", "legado-" + seed); // salvos da 1.1.0 ganham um id
            expeditionDeaths = Integer.parseInt(data.getProperty("expedition.deaths", "0"));
            dungeon = new Dungeon(seed, RunSave.decode(data.getProperty("rng.dungeon"), Random.class));
            String[] luck = data.getProperty("luck", "0;0").split(";");
            lootLuck.restore(Integer.parseInt(luck[0]), Integer.parseInt(luck[1]));
            progressRandom = RunSave.decode(data.getProperty("rng.progress"), Random.class);
            combat.setCritRandom(new Random(seed ^ 0xC217_1CA1L ^ floorNumber * 0x9E37_79B9L));
            statistics = RunSave.readCombatStatistics(data);
            shops.restoreStatistics(RunSave.readTradeStatistics(data));
            RunSave.restoreLoadout(data, weaving.getLoadout());
            playTimeSeconds = Double.parseDouble(data.getProperty("playTime", "0"));
            sanctuaryVisits = Integer.parseInt(data.getProperty("sanctuaryVisits", "0"));
            pendingEventBias = parseBias(data.getProperty("event.bias"));
            pendingPlan = dungeonzero.dungeon.EncounterDirector.Plan.decode(data.getProperty("encounter.plan"));
            expeditionLocked = new java.util.LinkedHashSet<>();
            for (String id : data.getProperty("legacy.locked", "").split(",")) {
                if (!id.isBlank()) {
                    expeditionLocked.add(id.strip());
                }
            }
            ItemCatalog.setLegacyLocked(expeditionLocked);
            decisions.restore(data);
            Floor floor = generateFloor(floorNumber);
            ai.setFloor(floorNumber);
            Room room = floor.getStartRoom();
            if (RunSave.hasFloorState(data)) {
                room = RunSave.restoreFloor(data, floor, floorEnemies, shops, floorNumber);
                dungeon = new Dungeon(seed, RunSave.decode(data.getProperty("rng.current"), Random.class));
                dungeon.setCurrentFloor(floor);
                String[] now = data.getProperty("luck.current", "0;0").split(";");
                lootLuck.restore(Integer.parseInt(now[0]), Integer.parseInt(now[1]));
            }
            Point spawn = floor.getStartRoom().getSpawnTile();
            player = Player.atTile(spawn.x, spawn.y);
            RunSave.restorePlayer(data, player, levelUps);
            if (data.getProperty("player.x") != null) {
                player.setPosition(Double.parseDouble(data.getProperty("player.x")),
                        Double.parseDouble(data.getProperty("player.y")));
            }
            RunSave.log(source, "carregado: andar " + floorNumber + ", tempo " + data.getProperty("playTime"));
            enterRoom(room);
            if (data.getProperty("ai.floor") != null) {
                restoreCombatState(data); // depois de entrar na sala: a IA retoma a luta nela
            }
            // Política de retomada: no meio de uma luta, a partida volta pausada (o jogador escolhe quando seguir).
            boolean fighting = false;
            for (Enemy e : room.getEnemies()) {
                fighting |= e.isAlive() && !e.isStructure();
            }
            if (fighting && room.getType().isHostile()) {
                startTransition(FLOOR_TRANSITION_SECONDS);
                state = GameState.PAUSED;
                menu.openPause();
                announceFloor();
                return true;
            }
            startTransition(FLOOR_TRANSITION_SECONDS);
            state = GameState.PLAYING;
            announceFloor();
            return true;
        } catch (RuntimeException e) {
            RunSave.log(source, "FALHA ao carregar: " + e);
            discardRun();
            state = GameState.MENU;
            RunSave.quarantine(source, String.valueOf(e));
            return false;
        }
    }

    /**
     * Ao fechar o jogo: com a partida gravada no começo do andar, nada a fazer (ela continua no próximo "Continuar").
     * Sem como gravar, a partida conta como abandonada, como antes.
     */
    public void prepareExit() {
        music.stop();
        if (!isRunInProgress()) {
            return;
        }
        boolean saved = player.isAlive() && state != GameState.GAME_OVER && state != GameState.VICTORY
                && saveNow(true);
        if (!saved && !hasSavedRun()) {
            recordAbandonIfActive();
        }
    }

    // ---------- verificação do salvamento com a janela real (--save-check, workflow do Windows) ----------

    /** Pedidos da verificação, executados pela thread do jogo no próximo quadro (1 = novo jogo, 2 = continuar). */
    private volatile int checkRequest;
    private volatile boolean checkContinued;

    /** Pede um novo jogo (como no menu); executado na thread do jogo. */
    void requestCheckNewGame() {
        checkRequest = 1;
    }

    /** Pede "Continuar" (como no menu); executado na thread do jogo. */
    void requestCheckContinue() {
        checkRequest = 2;
    }

    boolean isCheckContinued() {
        return checkContinued;
    }

    private void runCheckRequest() {
        int request = checkRequest;
        checkRequest = 0;
        if (request == 1) {
            startNewGameFromMenu();
        } else if (request == 2) {
            checkContinued = isRunInProgress() || loadSavedRun();
        }
    }

    String describeForCheck() {
        if (player == null) {
            return "sem partida";
        }
        return String.format(java.util.Locale.ROOT, "andar %d, tempo %.1f s, posição %.0f,%.0f, arquivo %s",
                getFloorNumber(), playTimeSeconds, player.getX(), player.getY(), savePath);
    }

    /** "Novo Jogo" no menu: a partida anterior (desta sessão ou gravada) conta como abandonada. */
    void startNewGameFromMenu() {
        recordAbandonIfActive();
        abandonSavedRun();
        input.suppressHeld();
        newGame(menu.getChosenMode());
    }

    /** Novo jogo por cima de uma partida gravada (não carregada nesta sessão): ela conta como abandonada. */
    private void abandonSavedRun() {
        if (isRunInProgress() || !hasSavedRun()) {
            return;
        }
        java.util.Properties data = RunSave.read(savePath);
        if (data != null) {
            try {
                CombatStatistics saved = RunSave.readCombatStatistics(data);
                int collected = Integer.parseInt(data.getProperty("wallet", "0;0").split(";")[1]);
                recordsFor(ExpeditionMode.parse(data.getProperty("expedition.mode"))).record(
                        RunRecords.Outcome.ABANDONED, Integer.parseInt(data.getProperty("floor")),
                        saved.getEnemiesDefeated(), collected, Double.parseDouble(data.getProperty("playTime", "0")));
                saveRecords();
            } catch (RuntimeException ignored) {
                // Arquivo danificado: só é descartado.
            }
        }
        RunSave.delete(savePath, "novo jogo por cima da partida salva");
    }

    /** Um passo da simulação. Chamado pelo GameLoop a cada quadro. */
    public void update(double deltaSeconds) {
        input.beginFrame();
        updateMusic(deltaSeconds);
        if (checkRequest != 0) {
            runCheckRequest();
        }
        if (input.wasPressed(GameAction.TOGGLE_DEBUG)) {
            debugVisible = !debugVisible;
        }
        if (input.wasPressed(GameAction.TOGGLE_AI_OVERLAY) && debugVisible) {
            aiOverlayVisible = !aiOverlayVisible;
        }
        if (input.wasPressed(GameAction.TOGGLE_HUD) && state != GameState.MENU) {
            boolean saved = menu.toggleHudCompact();
            messages.show(isHudCompact() ? "HUD compacta: minimapa e efeitos recolhidos (H para mostrar)"
                    : "HUD completa (H para recolher)");
            if (!saved) {
                messages.show("Não foi possível salvar a opção do HUD; ela vale até fechar o jogo.");
            }
        }
        if (input.wasPressed(GameAction.TOGGLE_FULLSCREEN) && !menu.toggleFullscreen()) {
            messages.show("Não foi possível salvar a opção de tela cheia; ela vale até fechar o jogo.");
        }
        if (state == GameState.PLAYING || state == GameState.INVENTORY || state == GameState.SHOP
                || state == GameState.DIALOGUE) {
            animationTime += deltaSeconds;
            updateSanctuaryLife(deltaSeconds);
        }
        updateAutosave(deltaSeconds);
        switch (state) {
            case MENU -> {
                switch (menu.update(deltaSeconds)) {
                    case NEW_GAME -> startNewGameFromMenu();
                    case CONTINUE -> {
                        input.suppressHeld();
                        if (isRunInProgress()) {
                            state = GameState.PLAYING;
                        } else if (!loadSavedRun()) {
                            menu.showFeedback("A partida salva não pôde ser carregada; o arquivo foi guardado em run.falhou-*.");
                        }
                    }
                    case QUIT -> {
                        prepareExit();
                        exitHandler.run();
                    }
                    default -> {
                        // Navegação dentro do menu.
                    }
                }
            }
            case PLAYING -> {
                if (input.wasPressed(GameAction.PAUSE)) {
                    pause();
                } else if (input.wasPressed(GameAction.INVENTORY)) {
                    openInventory();
                } else {
                    updatePlaying(effects.worldDelta(deltaSeconds)); // hitstop: mundo quase parado por um instante
                }
            }
            case INVENTORY -> updateInventory();
            case LEVEL_UP -> updateLevelUp(deltaSeconds);
            case SHOP, DIALOGUE -> updateShop();
            case PAUSED -> {
                switch (menu.update(deltaSeconds)) {
                    case RESUME -> {
                        input.suppressHeld();
                        state = GameState.PLAYING;
                    }
                    case TO_MENU -> returnToMenu();
                    default -> {
                        // Navegação dentro do menu de pausa.
                    }
                }
            }
            case GAME_OVER, VICTORY -> {
                if (input.wasPressed(GameAction.CONFIRM)) {
                    if (state != GameState.GAME_OVER || !resumeFromCheckpoint()) {
                        newGame();
                    }
                } else if (input.wasPressed(GameAction.NEW_RUN)) {
                    newGame();
                } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
                    gameOverDetail = !gameOverDetail; // [S] estatísticas da tentativa
                    commerceReportVisible = false;
                } else if (input.wasPressed(GameAction.PAUSE)) {
                    discardRun();
                    returnToMenu();
                } else if (input.wasPressed(GameAction.INVENTORY)) {
                    commerceReportVisible = !commerceReportVisible;
                }
            }
        }
    }

    /** Pausa a partida se ela estiver em andamento (ex.: janela perdeu o foco). */
    public void pauseIfPlaying() {
        if (state == GameState.PLAYING) {
            pause();
        }
    }

    private void pause() {
        state = GameState.PAUSED;
        menu.openPause();
        // Pode vir da thread do Swing (janela perdeu o foco): a gravação é feita no próximo quadro, na thread do jogo.
        saveRequested = true;
    }

    /**
     * Vai ao menu inicial. Uma partida em andamento fica guardada em memória e volta com "Continuar" (não há
     * gravação da partida em disco: fechar o jogo a encerra).
     */
    public void returnToMenu() {
        input.suppressHeld();
        state = GameState.MENU;
        menu.openMain();
    }

    /** Descarta a partida atual (após registrar o resultado ou ao começar outra). */
    private void discardRun() {
        activeRun = false;
        abilities.cancelPending();
        merchantController.close();
        effects.clear();
        messages.clear();
        particles.clear();
        areas.clear();
        tutorial.resetForNewGame();
        player = null;
        currentRoom = null;
        dungeon = null;
    }

    public boolean isRunInProgress() {
        return activeRun && player != null;
    }

    /** Partida interrompida (novo jogo por cima ou o jogo foi fechado): conta como abandonada. */
    public void recordAbandonIfActive() {
        if (isRunInProgress()) {
            recordRun(RunRecords.Outcome.ABANDONED);
        }
    }

    private void recordRun(RunRecords.Outcome outcome) {
        activeRun = false;
        if (saveWriter != null) {
            saveWriter.cancelPending();
        }
        RunSave.delete(savePath, "partida terminada: " + outcome); // nada para continuar
        RunRecords target = recordsFor(mode);
        target.record(outcome, getFloorNumber(), getEnemiesDefeated(), player.getWallet().getCollected(),
                playTimeSeconds);
        if (outcome == RunRecords.Outcome.VICTORY) {
            target.recordVictoryKind(expeditionDeaths == 0);
        }
        if (outcome != RunRecords.Outcome.DEATH || !mode.usesCheckpoints()) {
            checkpoints.clear("expedição encerrada: " + outcome); // sem retomada depois de vitória ou abandono
        }
        saveRecords();
    }

    public RunRecords getRecords() {
        return records;
    }

    public MenuController getMenu() {
        return menu;
    }

    /** Abre o inventário: o mundo, a IA e os temporizadores da Ressonância ficam congelados. */
    private void openInventory() {
        inventoryController.open();
        input.suppressHeld();
        state = GameState.INVENTORY;
    }

    private void updateInventory() {
        InventoryController.Outcome outcome = inventoryController.update(player, currentRoom);
        switch (outcome) {
            case CLOSE -> {
                input.suppressHeld();
                state = GameState.PLAYING;
            }
            case DRANK -> itemEvents.onPotionDrunk(inventoryController.getLastHealed(), player);
            case BUFFED -> {
                itemEvents.onBuffDrunk(inventoryController.getLastBuff(), player);
                applyEquipmentBonuses();
            }
            case EQUIPPED, UNEQUIPPED -> applyEquipmentBonuses();
            default -> {
                // Descartar ou ação recusada: a própria tela mostra o retorno.
            }
        }
    }

    /** Bônus que valem para as próximas frequências: equipamentos (segundos) e poções (fração). */
    private void applyEquipmentBonuses() {
        resonance.setFrequencyBonus(player.getInventory().getResonanceBonus().frequencySeconds());
        resonance.setWeaponCategory(player.getWeapon() == null ? null : player.getWeapon().getWeaponCategory());
        resonance.setPotionFrequencyBonus(player.getBuffs().frequencyBonus());
        resonance.setEfficiency(player.getAttributes().value(Attribute.RESONANCE_EFFICIENCY)
                - player.getCorruption().resonanceInstability());
    }

    private void updatePlaying(double dt) {
        playTimeSeconds += dt;
        transitionTimer = Math.max(0, transitionTimer - dt);
        items.update(dt);
        applyEquipmentBonuses();
        // Santuário: sem combate, sem IA e com frequências, habilidade preparada e efeitos congelados.
        boolean safe = currentRoom.isSafeZone();

        if (input.wasPressed(GameAction.INTERACT) && interact()) {
            return;
        }
        if (state != GameState.PLAYING) {
            return; // a interação abriu uma loja
        }
        if (input.wasPressed(GameAction.USE_POTION)) {
            itemEvents.onQuickPotion(items.quickPotion(player), player);
        }
        controller.update(dt, player, currentRoom, !safe);
        if (checkRoomTransition()) {
            return;
        }

        if (safe) {
            currentRoom.getProjectiles().clear(); // nada hostil existe no Santuário
        } else {
            statusEffects.update(currentRoom.getEnemies(), areas);
            elites.updateAuras(currentRoom);
            CorruptionSystem.Result corrupted = corruptionSystem.update(dt, currentRoom, player);
            events.onCorruption(corrupted, player);
            updateFoundry(dt);
            ai.update(dt, currentRoom, player, areas);
            combat.update(dt, player, currentRoom, events);
            if (removeDefeatedEnemies()) {
                return;
            }
        }
        pickups.update(dt, currentRoom, player, effects);
        List<ItemSystem.Pickup> picked = items.updateDrops(dt, currentRoom, player);
        if (!picked.isEmpty()) {
            itemEvents.onPickups(picked);
            tutorial.trigger(TutorialSystem.Tip.ITEMS, getFloorNumber());
        }
        if (!safe) {
            resonance.update(dt);
            areas.update(dt);
            int regen = player.getBuffs().update(dt);
            if (regen > 0) {
                itemEvents.onRegeneration(player, player.heal(regen));
            }
            for (ResonanceAbilities.Result wave : abilities.update(dt, currentRoom)) {
                events.onEchoWave(wave);
            }
            for (Enemy e : currentRoom.getEnemies()) {
                if (e.consumeBreakEvent()) {
                    events.onPostureBreak(e); // quebras causadas por habilidades e ondas
                }
            }
        }
        events.updateAmbient(dt, player, resonance.getState());
        particles.update(dt);
        effects.update(dt);
        messages.update(dt);
        tutorial.update(dt);

        if (!player.isAlive()) {
            state = GameState.GAME_OVER;
            gameOverDetail = false;
            commerceReportVisible = false;
            recordRun(RunRecords.Outcome.DEATH);
            ai.endRun();
            abilities.cancelPending();
            messages.clear();
            resonance.reset();
            return;
        }
        maybeOpenLevelUp();
    }

    // ---------- Salas e andares ----------

    private Floor generateFloor(int floorNumber) {
        floorRandomState = RunSave.encode(dungeon.getRandom());
        floorLuckStreak = lootLuck.getStreak();
        floorLuckProtected = lootLuck.getProtectedRolls();
        floorEventBias = pendingEventBias != null ? pendingEventBias : ai.getDungeonMemory().eventBias();
        pendingEventBias = null;
        generator.setEventBias(floorEventBias);
        if (pendingPlan != null) {
            floorPlan = pendingPlan;
        } else if (dungeonzero.dungeon.Biome.of(floorNumber) == dungeonzero.dungeon.Biome.FOUNDRY) {
            dungeonzero.ai.behavior.PlayerBehaviorProfile prof = ai.getDungeonMemory().getProfile();
            floorPlan = prof == null ? dungeonzero.dungeon.EncounterDirector.Plan.neutral()
                    : dungeonzero.dungeon.EncounterDirector.plan(prof.aggression(), prof.defense(), prof.evasion(),
                    prof.caution(), prof.confidence(), ai.getDungeonMemory().getCombatsObserved());
        } else {
            floorPlan = dungeonzero.dungeon.EncounterDirector.Plan.neutral();
        }
        pendingPlan = null;
        generator.setSpeciesBias(floorPlan.isNeutral() ? null : floorPlan.species());
        Floor floor = generator.generate(floorNumber, dungeon.getRandom(), levels.difficultyFor(floorNumber));
        foundry = new dungeonzero.combat.FoundrySystem(floorNumber);
        dungeon.setCurrentFloor(floor);
        List<List<Enemy>> generated = new ArrayList<>();
        for (Room room : floor.getRooms()) {
            generated.add(new ArrayList<>(room.getEnemies()));
        }
        floorEnemies = generated;
        return floor;
    }

    private boolean checkRoomTransition() {
        for (Door door : currentRoom.getDoors().values()) {
            if (Door.isCrossing(door.getSide(), player)) {
                moveThrough(door);
                return true;
            }
        }
        return false;
    }

    private void moveThrough(Door door) {
        leaveCurrentRoom();
        Direction entrySide = door.getSide().opposite();
        Point2D.Double entry = Door.entryPosition(entrySide);
        player.setPosition(entry.x, entry.y);
        enterRoom(door.getTarget());
        startTransition(GameConfig.ROOM_TRANSITION_SECONDS);
    }

    /** Limpa o que pertence à sala que fica para trás. A Ressonância do jogador é mantida. */
    private void leaveCurrentRoom() {
        currentRoom.getProjectiles().clear();
        statusEffects.clear(currentRoom.getEnemies());
        areas.clear();
        particles.clear();
        effects.clear();
        combat.reset();
        abilities.cancelPending(); // a segunda onda do Colapso Ecoante não segue o jogador
        controller.reset();
    }

    private void enterRoom(Room room) {
        currentRoom = room;
        boolean firstVisit = !room.isVisited();
        room.markVisited();
        if (room.isSafeZone()) {
            if (firstVisit) {
                sanctuaryVisits++;
            }
            messages.showBanner("SANTUÁRIO DO ABISMO", "Você está em segurança.", MessageSystem.Tone.SANCTUARY,
                    SANCTUARY_BANNER_SECONDS);
            if (!music.isPlaying()) {
                sound.play(SoundSystem.Sound.SANCTUARY_THEME); // sem música contínua, o tema curto antigo
            }
            return;
        }
        if (firstVisit && room.getEvent() != null && !room.getEvent().isChosen()) {
            messages.showBanner(room.getEvent().getType().getTitle().toUpperCase(),
                    room.getEvent().getType().getSubtitle(), MessageSystem.Tone.AI, 3.6);
        }
        if (!room.getType().isHostile() || room.isCleared()) {
            return;
        }
        List<String> eventNotes = firstVisit && room.getType() == RoomType.COMBAT
                ? decisions.onCombatRoomEntered(room, statistics) : List.of();
        roomDamageMark = player.getDamageTaken();
        if (room.updateClearedState()) {
            onRoomCleared();
        } else if (firstVisit && room.getType() == RoomType.BOSS) {
            events.onBossIntro(room.getEnemies().isEmpty() ? null : room.getEnemies().get(0), getFloorNumber());
        } else if (firstVisit) {
            messages.show("As portas se fecham! Derrote os inimigos.");
            tutorial.trigger(TutorialSystem.Tip.DODGE, getFloorNumber());
        }
        if (!eventNotes.isEmpty()) {
            messages.show("As portas se fecham! " + String.join(" · ", eventNotes), 4.0);
        }
    }

    /**
     * E: usa a escadaria, abre um baú ou bebe da fonte (nessa ordem de prioridade).
     * Retorna verdadeiro se trocou de andar.
     */
    /** Circuito da Fundição: relés, prensas, calor, placas e sobrecarga (só em salas com circuito). */
    private void updateFoundry(double dt) {
        boolean pressed = relayInteractPending;
        relayInteractPending = false;
        if (currentRoom.getCircuit() == null) {
            return;
        }
        dungeonzero.combat.FoundrySystem.Events ev = foundry.update(dt, currentRoom, player, resonance.getState(),
                pressed);
        for (String m : ev.messages()) {
            messages.show(m);
        }
        for (double[] w : ev.waves()) {
            effects.spawnShockwave(w[0], w[1], w[2]);
            effects.shake(5, 0.25);
        }
        if (ev.relayUsed()) {
            foundryActivations++;
            if (foundryActivations >= dungeonzero.systems.LegacyProgression.CIRCUIT_GOAL) {
                grantLegacy(dungeonzero.systems.LegacyProgression.Unlock.CIRCUIT_MASTER);
            }
            if (ev.overload()) {
                foundryOverloads++;
            }
            ai.recordCircuitUse(ev.overload());
        }
    }

    private boolean interact() {
        if (currentRoom.getEvent() != null && DecisionEventSystem.optionInReach(currentRoom, player) >= 0) {
            DecisionEventSystem.Outcome out = decisions.choose(currentRoom, player, statistics);
            if (out.message() != null) {
                messages.show(out.message(), 3.4);
            }
            if (out.consumed()) {
                sound.play(SoundSystem.Sound.COINS);
                saveNow(false);
            }
            return false;
        }
        if (currentRoom.getCircuit() != null
                && dungeonzero.combat.FoundrySystem.nearestRelay(currentRoom.getCircuit(), player) != null) {
            relayInteractPending = true; // o circuito decide no mesmo quadro
            return false;
        }
        InteractionSystem.Target target = interactions.find(player, currentRoom);
        if (target != null) {
            if (target.isMerchant()) {
                openShop(target.merchant());
            } else {
                petInteraction(target.pet());
            }
            return false;
        }
        if (!isOnStairs()) {
            Chest chest = items.chestInReach(player, currentRoom);
            if (chest != null) {
                itemEvents.onChestOpened(items.openChest(chest, player, currentRoom));
                tutorial.trigger(TutorialSystem.Tip.ITEMS, getFloorNumber());
                return false;
            }
            Fountain fountain = items.fountainInReach(player, currentRoom);
            if (fountain != null) {
                boolean used = fountain.isUsed();
                itemEvents.onFountain(items.useFountain(fountain, player), used, player);
            }
            return false;
        }
        Floor floor = getFloor();
        if (!levels.canDescend(floor)) {
            messages.show("A escadaria está selada: limpe todas as salas ("
                    + floor.getClearedCombatRoomCount() + "/" + floor.getCombatRoomCount() + ").");
            return false;
        }
        descend();
        return true;
    }

    private void descend() {
        leaveCurrentRoom();
        resonance.reset();
        Floor floor = generateFloor(getFloorNumber() + 1);
        ai.setFloor(floor.getNumber());
        Point spawn = floor.getStartRoom().getSpawnTile();
        Player placed = Player.atTile(spawn.x, spawn.y);
        player.setPosition(placed.getX(), placed.getY());
        enterRoom(floor.getStartRoom());
        startTransition(FLOOR_TRANSITION_SECONDS);
        announceFloor();
        saveNow(false);
        recordCheckpoint();
    }

    // ---------- Santuário ----------

    /** Animações dos mercadores e do dragão-de-komodo (atualização central, sem threads ou timers próprios). */
    private void updateSanctuaryLife(double dt) {
        if (currentRoom == null || !currentRoom.isSafeZone()) {
            return;
        }
        for (Merchant merchant : currentRoom.getMerchants()) {
            merchant.update(dt);
        }
        KomodoDragon pet = currentRoom.getPet();
        if (pet != null) {
            pet.update(dt, player.getCenterX(), player.getCenterY());
        }
    }

    private void openShop(Merchant merchant) {
        merchantController.open(merchant, player, getFloorNumber());
        sound.play(switch (merchant.getId()) {
            case CHLOE -> SoundSystem.Sound.FORGE;
            case LUKE -> SoundSystem.Sound.CAULDRON;
            case CHRYS -> SoundSystem.Sound.CRYSTALS;
        });
        input.suppressHeld();
        state = GameState.SHOP;
    }

    private void updateShop() {
        int spentBefore = player.getWallet().getSpent();
        int salesBefore = player.getWallet().getSalesIncome();
        MerchantController.Outcome outcome = merchantController.update(player);
        if (player.getWallet().getSpent() != spentBefore || player.getWallet().getSalesIncome() != salesBefore) {
            sound.play(SoundSystem.Sound.COINS);
        }
        if (outcome == MerchantController.Outcome.CLOSE) {
            String farewell = merchantController.getFarewell();
            merchantController.close();
            input.suppressHeld();
            state = GameState.PLAYING;
            if (!farewell.isEmpty()) {
                messages.show(farewell, 3.0);
            }
            return;
        }
        if (outcome == MerchantController.Outcome.CHANGED) {
            applyEquipmentBonuses();
        }
        state = merchantController.isTalking() ? GameState.DIALOGUE : GameState.SHOP;
    }

    /** Interação com o dragão-de-komodo: animação e uma fala da Chrys. Nada é concedido. */
    private void petInteraction(KomodoDragon pet) {
        if (pet.interact(player.getCenterX()).accepted()) {
            sound.play(SoundSystem.Sound.KOMODO);
            messages.show("Chrys: \u201C" + dialogue.line(dungeonzero.shop.MerchantId.CHRYS,
                    DialogueSystem.Context.PET) + "\u201D", 3.4);
        }
    }

    /** Verdadeiro se a caixa de colisão do jogador toca um tile de escadaria. */
    public boolean isOnStairs() {
        int t = GameConfig.TILE_SIZE;
        int c0 = (int) Math.floor(player.getX() / t);
        int c1 = (int) Math.floor((player.getX() + player.getWidth() - 1) / t);
        int r0 = (int) Math.floor(player.getY() / t);
        int r1 = (int) Math.floor((player.getY() + player.getHeight() - 1) / t);
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (currentRoom.getTile(c, r) == Tile.STAIRS) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Remove os inimigos derrotados. Chefe derrotado: recompensa garantida; no último andar da campanha, vitória
     * (retorna verdadeiro). Cristais de chefe somem junto com o chefe.
     */
    private boolean removeDefeatedEnemies() {
        boolean finalBossDefeated = false;
        Enemy bossDefeated = null;
        Iterator<Enemy> it = currentRoom.getEnemies().iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (!enemy.isAlive()) {
                if (enemy.getAnimation() != null) { // a morte da espécie toca depois que o inimigo sai da sala
                    dungeonzero.animation.AnimationSet set = enemy.getAnimation().getSet();
                    effects.spawnCorpse(set.getName(), enemy.isFacingLeft(), Math.round(enemy.getCenterX()),
                            Math.round(enemy.getY()) + enemy.getHeight() + 1, set.clip("death").duration());
                }
                int gold = enemy.rollGold(dungeon.getRandom());
                if (enemy instanceof CorruptedSlime) {
                    currentRoom.getHazards().add(Hazard.pool(enemy.getCenterX(), enemy.getY() + enemy.getHeight(),
                            CorruptedSlime.POOL_RADIUS, CorruptedSlime.POOL_SECONDS));
                }
                if (enemy.isElite()) {
                    gold = (int) Math.round(gold * EliteModifier.GOLD_MULTIPLIER);
                    events.onEliteDeath(enemy, elites.onDeath(enemy, currentRoom));
                }
                if (gold > 0) {
                    currentRoom.getCoins().add(new GoldCoin(enemy.getCenterX(), enemy.getCenterY(), gold));
                }
                if (!enemy.isBoss() && !enemy.isStructure()
                        && items.dropEnemyLoot(enemy, currentRoom, getFloorNumber(), dungeon.getRandom()) != null) {
                    itemEvents.onEnemyLoot(enemy.getCenterX(), enemy.getCenterY());
                }
                int xp;
                if (enemy.isBoss()) {
                    bossDefeated = enemy;
                    finalBossDefeated |= getFloorNumber() >= GameConfig.FINAL_FLOOR;
                    xp = experience.forBoss(BossSchedule.rankOf(getFloorNumber()).orElse(BossSchedule.Rank.MINIBOSS),
                            getFloorNumber());
                } else {
                    xp = enemy.isStructure() ? 0 : experience.forEnemy(enemy, getFloorNumber(), enemy.isElite());
                }
                grantXp(xp, enemy.getCenterX(), enemy.getY() - 8);
                it.remove();
            }
        }
        if (bossDefeated != null) {
            currentRoom.getEnemies().removeIf(Enemy::isStructure); // cristais do chefe se desfazem
            currentRoom.getHazards().removeIf(h -> h.getKind() != Hazard.Kind.CRYSTAL_PATCH);
            currentRoom.getProjectiles().clear();
            events.onBossDefeated(bossDefeated);
            if (bossDefeated instanceof dungeonzero.entities.foundry.Varkos) {
                grantLegacy(dungeonzero.systems.LegacyProgression.Unlock.PRESS_FORGE);
            } else if (bossDefeated instanceof dungeonzero.entities.foundry.Axioma) {
                grantLegacy(dungeonzero.systems.LegacyProgression.Unlock.RELAY_COIL);
            }
            if (!finalBossDefeated) {
                dropBossReward(bossDefeated);
            }
        }
        if (currentRoom.getType().isHostile() && currentRoom.updateClearedState()) {
            onRoomCleared();
        }
        if (finalBossDefeated) {
            state = GameState.VICTORY;
            recordRun(RunRecords.Outcome.VICTORY);
            ai.endRun();
            abilities.cancelPending();
            messages.clear();
            resonance.reset();
            return true;
        }
        return false;
    }

    /** Recompensa garantida de chefe: equipamento de raridade alta (dois nos chefes principais) e uma poção. */
    private void dropBossReward(Enemy boss) {
        boolean main = BossSchedule.rankOf(getFloorNumber()).orElse(BossSchedule.Rank.MINIBOSS)
                == BossSchedule.Rank.MAIN;
        List<Item> reward = LootTable.bossReward(getFloorNumber(), main, dungeon.getRandom());
        for (int i = 0; i < reward.size(); i++) {
            double x = boss.getCenterX() - 24 + i * 24;
            currentRoom.getItems().add(new ItemDrop(x, boss.getCenterY() + 10, reward.get(i)));
        }
        itemEvents.onEnemyLoot(boss.getCenterX(), boss.getCenterY());
        messages.show(boss.getName() + " caiu! A escadaria para o próximo andar se abre quando o andar estiver limpo.",
                3.4);
    }

    /** Soma experiência; subir de nível fica pendente até não haver inimigos na sala. */
    private void grantXp(int amount, double x, double y) {
        if (amount <= 0) {
            return;
        }
        effects.spawn("+" + amount + " XP", x, y, EffectSystem.Kind.XP);
        int gained = experience.grant(player.getProgress(), amount);
        if (gained > 0) {
            int level = player.getProgress().getLevel();
            messages.show("NÍVEL " + level + "! Escolha uma melhoria quando a sala estiver segura.", 2.6);
            sound.play(SoundSystem.Sound.LEVEL_UP);
            particles.burst(player.getCenterX(), player.getCenterY(), 24, 50, 150, 0.6, 2, 0xFF96C4FF, -40);
        }
    }

    /** Abre a escolha de melhoria se houver nível pendente e nenhum inimigo vivo na sala. */
    private void maybeOpenLevelUp() {
        if (state != GameState.PLAYING || player.getProgress().getPendingLevelUps() <= 0 || transitionTimer > 0
                || !player.isAlive()) {
            return;
        }
        for (Enemy e : currentRoom.getEnemies()) {
            if (e.isAlive()) {
                return;
            }
        }
        List<Upgrade> choices = levelUps.offer(player.getProgress(), getFloorNumber(), progressRandom);
        if (choices.isEmpty()) {
            levelUps.skip(player);
            messages.show("Nível " + player.getProgress().getLevel() + ": todas as melhorias no máximo. Vida recuperada.");
            return;
        }
        input.suppressHeld();
        levelUp.open(choices);
        state = GameState.LEVEL_UP;
    }

    private void updateLevelUp(double deltaSeconds) {
        int pick = levelUp.update(deltaSeconds);
        if (pick < 0) {
            return;
        }
        Upgrade upgrade = levelUp.getChoices().get(pick);
        int healed = levelUps.apply(player, upgrade);
        applyEquipmentBonuses();
        if (healed > 0) {
            effects.spawn("+" + healed, player.getCenterX(), player.getY() - 24, EffectSystem.Kind.HEAL);
        }
        messages.show(upgrade.name() + ": " + upgrade.description());
        sound.play(SoundSystem.Sound.LEVEL_UP);
        state = GameState.PLAYING;
        input.suppressHeld();
        maybeOpenLevelUp();
    }

    public LevelUpController getLevelUp() {
        return levelUp;
    }

    public ExperienceSystem getExperience() {
        return experience;
    }

    @Override
    public int getXpToNext() {
        if (player == null || player.getProgress().getLevel() >= experience.getMaxLevel()) {
            return 0;
        }
        return experience.xpToNext(player.getProgress().getLevel());
    }

    private void onRoomCleared() {
        int floorNumber = getFloorNumber();
        if (currentRoom.getType() == RoomType.COMBAT) {
            List<String> notes = decisions.onCombatRoomCleared(currentRoom, player, statistics);
            if (!notes.isEmpty()) {
                messages.show(String.join(" · ", notes), 3.6);
            }
        }
        grantXp(experience.forRoomClear(floorNumber), player.getCenterX(), player.getY() - 30);
        if (player.getDamageTaken() == roomDamageMark) {
            int bonus = experience.forNoDamageChallenge(floorNumber);
            grantXp(bonus, player.getCenterX(), player.getY() - 46);
            messages.show("Desafio: sala sem dano! +" + bonus + " XP");
        }
        Floor floor = getFloor();
        if (!floor.isCleared()) {
            messages.show("Sala limpa! As portas se abrem.");
        } else if (floor.hasExit()) {
            messages.show("Andar limpo! A escadaria de descida foi liberada.", 3.2);
        } else {
            messages.show("Todas as salas do andar foram limpas.", 3.2);
        }
        saveNow(false);
    }

    private void announceFloor() {
        int n = getFloorNumber();
        messages.show("Andar " + n + " — " + GameConfig.floorName(n), 3.0);
        if (floorPlan != null && !floorPlan.isNeutral()) {
            // diretor de encontros: o ajuste é sempre anunciado (faixa própria, não apaga o nome do andar)
            messages.showBanner("A FUNDIÇÃO SE AJUSTA", floorPlan.notice(), MessageSystem.Tone.AI, 4.5);
        }
    }

    /**
     * Estado musical do quadro: menu, região, Santuário, combate (intenso com pouca vida, muitos inimigos ou elite),
     * chefe (tema próprio de Varkos e Axioma), troca de fase, vitória e derrota. Só troca alvos (não bloqueia).
     */
    private void updateMusic(double dt) {
        dungeonzero.audio.MusicState s;
        dungeonzero.audio.MusicManager.Theme theme = dungeonzero.audio.MusicManager.Theme.MENU;
        if (state == GameState.MENU || player == null || currentRoom == null) {
            s = dungeonzero.audio.MusicState.MENU;
        } else if (state == GameState.VICTORY) {
            s = dungeonzero.audio.MusicState.VICTORY;
        } else if (state == GameState.GAME_OVER) {
            s = dungeonzero.audio.MusicState.DEFEAT;
        } else {
            dungeonzero.dungeon.Biome biome = dungeonzero.dungeon.Biome.of(getFloorNumber());
            theme = switch (biome) {
                case CRYPTS -> dungeonzero.audio.MusicManager.Theme.CRYPTS;
                case CAVERNS -> dungeonzero.audio.MusicManager.Theme.CAVERNS;
                case FOUNDRY -> dungeonzero.audio.MusicManager.Theme.FOUNDRY;
            };
            Enemy boss = null;
            int alive = 0;
            boolean elite = false;
            for (Enemy e : currentRoom.getEnemies()) {
                if (e.isAlive() && !e.isStructure()) {
                    alive++;
                    elite |= e.isElite();
                    if (e.isBoss()) {
                        boss = e;
                    }
                }
            }
            if (currentRoom.isSafeZone()) {
                s = dungeonzero.audio.MusicState.SAFE;
            } else if (boss != null) {
                theme = boss instanceof dungeonzero.entities.foundry.Varkos ? dungeonzero.audio.MusicManager.Theme.VARKOS
                        : boss instanceof dungeonzero.entities.foundry.Axioma ? dungeonzero.audio.MusicManager.Theme.AXIOMA
                        : biome == dungeonzero.dungeon.Biome.CRYPTS ? dungeonzero.audio.MusicManager.Theme.CRYPT_BOSS
                        : dungeonzero.audio.MusicManager.Theme.CAVERN_BOSS;
                boolean main = BossSchedule.rankOf(getFloorNumber()).orElse(BossSchedule.Rank.MINIBOSS)
                        == BossSchedule.Rank.MAIN;
                s = musicPhasePending ? dungeonzero.audio.MusicState.BOSS_PHASE
                        : main ? dungeonzero.audio.MusicState.BOSS : dungeonzero.audio.MusicState.MINIBOSS;
            } else if (alive > 0 && currentRoom.isLocked()) {
                boolean intense = alive >= 6 || elite || player.getHp() < player.getMaxHp() * 0.35;
                s = intense ? dungeonzero.audio.MusicState.INTENSE : dungeonzero.audio.MusicState.COMBAT;
            } else {
                s = dungeonzero.audio.MusicState.EXPLORATION;
            }
        }
        musicPhasePending = false;
        music.update(dt, s, theme);
    }

    public dungeonzero.audio.MusicManager getMusic() {
        return music;
    }

    /** Plano do diretor de encontros do andar atual. */
    public dungeonzero.dungeon.EncounterDirector.Plan getEncounterPlan() {
        return floorPlan;
    }

    private void startTransition(double seconds) {
        transitionDuration = seconds;
        transitionTimer = seconds;
    }

    // ---------- Estado e consultas ----------

    public GameState getState() {
        return state;
    }

    public void setState(GameState state) {
        if (state != GameState.MENU && player == null) {
            throw new IllegalStateException("Nenhuma partida iniciada para o estado " + state);
        }
        this.state = state;
        if (state == GameState.PAUSED) {
            menu.openPause();
        } else if (state == GameState.MENU) {
            menu.openMain();
        }
    }

    @Override
    public Room getCurrentRoom() {
        return currentRoom;
    }

    @Override
    public Player getPlayer() {
        return player;
    }

    @Override
    public Floor getFloor() {
        return dungeon == null ? null : dungeon.getCurrentFloor();
    }

    @Override
    public int getFloorNumber() {
        return dungeon == null ? 0 : dungeon.getFloorNumber();
    }

    /** Tempo de partida, contado somente no estado PLAYING. */
    @Override
    public double getPlayTimeSeconds() {
        return playTimeSeconds;
    }

    @Override
    public int getEnemiesDefeated() {
        return statistics.getEnemiesDefeated();
    }

    @Override
    public boolean isExitUnlocked() {
        return getFloor() != null && levels.canDescend(getFloor());
    }

    @Override
    public EffectSystem getEffects() {
        return effects;
    }

    @Override
    public MessageSystem getMessages() {
        return messages;
    }

    @Override
    public ParticleSystem getParticles() {
        return particles;
    }

    @Override
    public AreaEffectSystem getAreaEffects() {
        return areas;
    }

    @Override
    public TutorialSystem getTutorial() {
        return tutorial;
    }

    @Override
    public ResonanceState getResonanceState() {
        return resonance.getState();
    }

    @Override
    public CombatActionTracker getActionTracker() {
        return resonance.getTracker();
    }

    @Override
    public ResonanceConfig getResonanceConfig() {
        return resonanceConfig;
    }

    @Override
    public CombatStatistics getStatistics() {
        return statistics;
    }

    /** Sistema de Ressonância (usado por testes de integração e pela depuração). */
    public ResonanceSystem getResonance() {
        return resonance;
    }

    @Override
    public Rectangle2D.Double getActiveAttackHitbox() {
        return player == null ? null : combat.getActiveAttackHitbox(player);
    }

    @Override
    public double getTransitionAlpha() {
        return transitionDuration <= 0 ? 0 : transitionTimer / transitionDuration;
    }

    @Override
    public String getStateName() {
        return state.name();
    }

    @Override
    public long getSeed() {
        return dungeon == null ? 0 : dungeon.getSeed();
    }

    @Override
    public AISystem getAI() {
        return ai;
    }

    @Override
    public int getInventorySelection() {
        return inventoryController.getSelection();
    }

    @Override
    public String getInventoryFeedback() {
        return inventoryController.getFeedback();
    }

    /** Dica de interação próxima ("[E] Abrir baú"…), ou null. */
    @Override
    public String getInteractionHint() {
        if (player == null || currentRoom == null || state != GameState.PLAYING) {
            return null;
        }
        InteractionSystem.Target target = interactions.find(player, currentRoom);
        if (target != null) {
            return target.hint();
        }
        if (isOnStairs()) {
            return levels.canDescend(getFloor()) ? "[E] Descer a escadaria" : "Escadaria selada";
        }
        if (items.chestInReach(player, currentRoom) != null) {
            return "[E] Abrir baú";
        }
        Fountain fountain = items.fountainInReach(player, currentRoom);
        if (fountain != null) {
            return fountain.isUsed() ? "A fonte secou" : "[E] Beber da fonte";
        }
        String eventHint = currentRoom.getEvent() == null ? null : DecisionEventSystem.hint(currentRoom, player);
        if (eventHint != null) {
            return eventHint;
        }
        if (currentRoom.getCircuit() != null) {
            dungeonzero.dungeon.ResonanceRelay relay = dungeonzero.combat.FoundrySystem.nearestRelay(
                    currentRoom.getCircuit(), player);
            if (relay != null) {
                String name = "Relé " + relay.getFrequency().getDisplayName() + " (" + relay.getFrequency().getSymbol() + ")";
                if (!relay.isReady() || currentRoom.getCircuit().isLocked()) {
                    return name + " — sem resposta agora";
                }
                return resonance.getState().getPrepared() != null ? "[E] " + name + " — SOBRECARGA (gasta a habilidade)"
                        : "[E] " + name + " — gasta a frequência " + relay.getFrequency().getDisplayName();
            }
        }
        return null;
    }

    public ItemSystem getItems() {
        return items;
    }

    /** Lojas da partida (estoques por andar e estatísticas comerciais). */
    public ShopSystem getShops() {
        return shops;
    }

    @Override
    public MerchantSessionView getShopSession() {
        return merchantController;
    }

    /** Modificações e encantamento da Tecelagem (HUD e estatísticas). */
    @Override
    public ResonanceLoadout getResonanceLoadout() {
        return weaving.getLoadout();
    }

    @Override
    public dungeonzero.shop.TradeStatistics getTradeStatistics() {
        return shops.getStatistics();
    }

    public ResonanceWeavingSystem getWeaving() {
        return weaving;
    }

    @Override
    public double getAnimationTime() {
        return animationTime;
    }

    /** Santuários visitados na partida (primeira entrada em cada andar). */
    @Override
    public int getSanctuaryVisits() {
        return sanctuaryVisits;
    }

    @Override
    public boolean isCommerceReportVisible() {
        return commerceReportVisible;
    }

    public DialogueSystem getDialogue() {
        return dialogue;
    }

    /** Seleção do inventário (testes de integração). */
    void selectInventorySlot(int selection) {
        inventoryController.setSelection(selection);
    }

    /** Visualizações da IA no diagnóstico (F4 alterna enquanto o F3 estiver aberto). */
    public boolean isAIOverlayVisible() {
        return aiOverlayVisible;
    }

    public SoundSystem getSound() {
        return sound;
    }

    public boolean isDebugVisible() {
        return debugVisible;
    }

    /** Desce para o próximo andar imediatamente. Restrito ao pacote: usado pelos testes de integração. */
    void advanceFloor() {
        descend();
    }

    /** Força um estado (ex.: INVENTORY, que ainda não tem tela). Restrito ao pacote: usado pelos testes. */
    void forceState(GameState newState) {
        state = newState;
    }

    /** Posiciona o jogador em uma sala do andar atual. Restrito ao pacote: usado pelos testes de integração. */
    void placePlayer(Room room, double x, double y) {
        player.setPosition(x, y);
        if (room != currentRoom) {
            leaveCurrentRoom();
        }
        enterRoom(room);
    }
}
