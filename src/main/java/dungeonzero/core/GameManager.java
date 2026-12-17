package dungeonzero.core;

import dungeonzero.ai.AINotices;
import dungeonzero.ai.AISystem;
import dungeonzero.combat.BlockSystem;
import dungeonzero.combat.CombatActionTracker;
import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.CombatSystem;
import dungeonzero.combat.DodgeSystem;
import dungeonzero.combat.ResonanceAbilities;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceState;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Dungeon;
import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.items.Chest;
import dungeonzero.items.ItemCatalog;
import dungeonzero.shop.ShopSystem;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.systems.DialogueSystem;
import dungeonzero.combat.ResonanceWeavingSystem;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.systems.InteractionSystem;
import dungeonzero.ui.MerchantSessionView;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.ItemSystem;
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
import java.util.List;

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
    private final CombatSystem combat;
    private final AISystem ai = new AISystem(0L, collision);
    private final SoundSystem sound = new SoundSystem(!GraphicsEnvironment.isHeadless());
    private final PickupSystem pickups = new PickupSystem();
    private final ItemSystem items = new ItemSystem();
    private final ShopSystem shops = new ShopSystem(0L);
    private final DialogueSystem dialogue = new DialogueSystem();
    private final ResonanceWeavingSystem weaving = new ResonanceWeavingSystem();
    private final InteractionSystem interactions = new InteractionSystem();
    private final LevelSystem levels = new LevelSystem();
    private final DungeonGenerator generator = new DungeonGenerator();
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
        ai.setPhaseListener(events::onKeeperPhase);
        this.abilities = new ResonanceAbilities(resonanceConfig, combat);
        this.controller = new PlayerController(input, collision, combat, dodge, block, resonance, abilities,
                areas, effects, particles, events);
        this.inventoryController = new InventoryController(input, items);
        this.itemEvents = new ItemEventHandler(effects, particles, messages, () -> statistics, ai);
        this.merchantController = new MerchantController(input, shops, dialogue, weaving);
        this.resonance.setLoadout(weaving.getLoadout());
    }

    /** Inicia uma partida com seed aleatória. */
    public void newGame() {
        newGame(System.nanoTime());
    }

    /** Inicia uma partida do zero com a seed indicada, recriando todo o estado. */
    public void newGame(long seed) {
        dungeon = new Dungeon(seed);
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
        Floor floor = generateFloor(1);
        Point spawn = floor.getStartRoom().getSpawnTile();
        player = Player.atTile(spawn.x, spawn.y);
        ItemCatalog.giveStartingKit(player.getInventory());
        enterRoom(floor.getStartRoom());
        startTransition(FLOOR_TRANSITION_SECONDS);
        state = GameState.PLAYING;
        announceFloor();
        tutorial.trigger(TutorialSystem.Tip.CONTROLS, 1);
    }

    /** Um passo da simulação. Chamado pelo GameLoop a cada quadro. */
    public void update(double deltaSeconds) {
        input.beginFrame();
        if (input.wasPressed(GameAction.TOGGLE_DEBUG)) {
            debugVisible = !debugVisible;
        }
        if (input.wasPressed(GameAction.TOGGLE_AI_OVERLAY) && debugVisible) {
            aiOverlayVisible = !aiOverlayVisible;
        }
        if (state == GameState.PLAYING || state == GameState.INVENTORY || state == GameState.SHOP
                || state == GameState.DIALOGUE) {
            animationTime += deltaSeconds;
            updateSanctuaryLife(deltaSeconds);
        }
        switch (state) {
            case PLAYING -> {
                if (input.wasPressed(GameAction.PAUSE)) {
                    state = GameState.PAUSED;
                } else if (input.wasPressed(GameAction.INVENTORY)) {
                    openInventory();
                } else {
                    updatePlaying(deltaSeconds);
                }
            }
            case INVENTORY -> updateInventory();
            case SHOP, DIALOGUE -> updateShop();
            case PAUSED -> {
                if (input.wasPressed(GameAction.PAUSE)) {
                    state = GameState.PLAYING;
                }
            }
            case GAME_OVER, VICTORY -> {
                if (input.wasPressed(GameAction.CONFIRM)) {
                    newGame();
                } else if (input.wasPressed(GameAction.INVENTORY)) {
                    commerceReportVisible = !commerceReportVisible;
                }
            }
            default -> {
                // MENU não simula o mundo. No INVENTORY também nada do mundo avança: só a tela do inventário reage.
            }
        }
    }

    /** Pausa a partida se ela estiver em andamento (ex.: janela perdeu o foco). */
    public void pauseIfPlaying() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        }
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

    /** Bônus de Ressonância dos equipamentos valem a partir das próximas frequências geradas. */
    /** Bônus que valem para as próximas frequências: equipamentos (segundos) e poções (fração). */
    private void applyEquipmentBonuses() {
        resonance.setFrequencyBonus(player.getInventory().getResonanceBonus().frequencySeconds());
        resonance.setPotionFrequencyBonus(player.getBuffs().frequencyBonus());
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
        }
        events.updateAmbient(dt, player, resonance.getState());
        particles.update(dt);
        effects.update(dt);
        messages.update(dt);
        tutorial.update(dt);

        if (!player.isAlive()) {
            state = GameState.GAME_OVER;
            ai.endRun();
            abilities.cancelPending();
            messages.clear();
            resonance.reset();
        }
    }

    // ---------- Salas e andares ----------

    private Floor generateFloor(int floorNumber) {
        Floor floor = generator.generate(floorNumber, dungeon.getRandom(), levels.difficultyFor(floorNumber));
        dungeon.setCurrentFloor(floor);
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
            sound.play(SoundSystem.Sound.SANCTUARY_THEME);
            return;
        }
        if (!room.getType().isHostile() || room.isCleared()) {
            return;
        }
        if (room.updateClearedState()) {
            onRoomCleared();
        } else if (firstVisit && room.getType() == RoomType.BOSS) {
            messages.show("O Guardião da Masmorra desperta. Ele conhece seus passos.", 3.2);
        } else if (firstVisit) {
            messages.show("As portas se fecham! Derrote os inimigos.");
            tutorial.trigger(TutorialSystem.Tip.DODGE, getFloorNumber());
        }
    }

    /**
     * E: usa a escadaria, abre um baú ou bebe da fonte (nessa ordem de prioridade).
     * Retorna verdadeiro se trocou de andar.
     */
    private boolean interact() {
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

    /** Remove os inimigos derrotados. Retorna verdadeiro se o Guardião caiu (vitória). */
    private boolean removeDefeatedEnemies() {
        boolean keeperDefeated = false;
        Iterator<Enemy> it = currentRoom.getEnemies().iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (!enemy.isAlive()) {
                int gold = enemy.rollGold(dungeon.getRandom());
                currentRoom.getCoins().add(new GoldCoin(enemy.getCenterX(), enemy.getCenterY(), gold));
                if (!(enemy instanceof DungeonKeeper)
                        && items.dropEnemyLoot(enemy, currentRoom, getFloorNumber(), dungeon.getRandom()) != null) {
                    itemEvents.onEnemyLoot(enemy.getCenterX(), enemy.getCenterY());
                }
                keeperDefeated |= enemy instanceof DungeonKeeper;
                it.remove();
            }
        }
        if (currentRoom.getType().isHostile() && currentRoom.updateClearedState()) {
            onRoomCleared();
        }
        if (keeperDefeated) {
            state = GameState.VICTORY;
            ai.endRun();
            abilities.cancelPending();
            messages.clear();
            resonance.reset();
            return true;
        }
        return false;
    }

    private void onRoomCleared() {
        Floor floor = getFloor();
        if (!floor.isCleared()) {
            messages.show("Sala limpa! As portas se abrem.");
        } else if (floor.hasExit()) {
            messages.show("Andar limpo! A escadaria de descida foi liberada.", 3.2);
        } else {
            messages.show("Todas as salas do andar foram limpas.", 3.2);
        }
    }

    private void announceFloor() {
        int n = getFloorNumber();
        messages.show("Andar " + n + " — " + GameConfig.floorName(n), 3.0);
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
