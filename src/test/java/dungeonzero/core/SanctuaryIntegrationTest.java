package dungeonzero.core;

import dungeonzero.combat.ResonanceType;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.items.BuffType;
import dungeonzero.items.ItemCatalog;
import dungeonzero.shop.MerchantId;
import dungeonzero.systems.DialogueSystem;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.InteractionSystem;
import dungeonzero.ui.ShopScreen;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S06–S09, N01–N08, N10, N12, P08 e SI03/SI04/SI07/SI08: regras do Santuário, interação e lojas no jogo. */
class SanctuaryIntegrationTest {

    private static final double DT = 1 / 60.0;
    private InputHandler input;
    private GameManager game;
    private Room sanctuary;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        game = new GameManager(input);
        game.newGame(77);
        sanctuary = game.getFloor().getSafeZone();
    }

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) {
            game.update(DT);
        }
    }

    private void press(int key) {
        input.keyPressed(key);
        game.update(DT);
        input.keyReleased(key);
        game.update(DT);
    }

    /** Limpar a sala dá experiência: escolhe as melhorias pendentes e desfaz o efeito delas (o teste mede outra
     * coisa). */
    private void resolveLevelUps() {
        for (int i = 0; i < 2000; i++) {
            boolean open = game.getState() == GameState.LEVEL_UP;
            if (!open && game.getPlayer().getProgress().getPendingLevelUps() == 0) {
                // Os testes daqui medem outros sistemas: a melhoria sorteada não pode mudar os números.
                game.getPlayer().getAttributes().resetProgress();
                game.getPlayer().onEquipmentChanged();
                return;
            }
            if (open && game.getLevelUp().getOpenSeconds() > 0.4) {
                input.keyPressed(KeyEvent.VK_ENTER);
                game.update(DT);
                input.keyReleased(KeyEvent.VK_ENTER);
            } else {
                game.update(DT);
            }
        }
        throw new AssertionError("Escolha de nível não terminou");
    }

    /** Coloca o jogador com o centro no ponto informado. */
    private void standAt(Room room, double cx, double cy) {
        Player p = game.getPlayer();
        game.placePlayer(room, cx - p.getWidth() / 2.0, cy - p.getHeight() / 2.0);
    }

    private void standAtCounter(MerchantId id) {
        Merchant m = sanctuary.getMerchant(id);
        standAt(sanctuary, m.getInteractionX(), m.getInteractionY() + 10);
    }

    private Room combatRoom() {
        return game.getFloor().getRooms().stream().filter(r -> r.getType() == RoomType.COMBAT).findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("S06 — Projéteis hostis não existem no Santuário")
    void noProjectiles() {
        standAt(sanctuary, 480, 500);
        sanctuary.getProjectiles().add(new Projectile(400, 500, 480, 500, 120, 10, 99L));
        game.update(DT);
        assertTrue(sanctuary.getProjectiles().isEmpty());
        assertEquals(game.getPlayer().getMaxHp(), game.getPlayer().getHp());
    }

    @Test
    @DisplayName("S07 — Jogador não recebe dano no Santuário (20 s simulados, nada hostil)")
    void noPlayerDamage() {
        standAt(sanctuary, 480, 500);
        int hp = game.getPlayer().getHp();
        run(20);
        assertEquals(hp, game.getPlayer().getHp());
        assertEquals(GameState.PLAYING, game.getState());
    }

    @Test
    @DisplayName("S08 / N10 — Golpes ficam desativados: mercadores e o animal nunca são atingidos")
    void npcsNotDamaged() {
        KomodoDragon pet = sanctuary.getPet();
        standAt(sanctuary, pet.getCenterX() - 30, pet.getCenterY());
        press(KeyEvent.VK_SPACE);
        assertFalse(game.getPlayer().isAttacking());
        assertNull(game.getActiveAttackHitbox());
        for (Merchant m : sanctuary.getMerchants()) {
            assertFalse(m.isDamageable());
        }
        assertFalse(pet.isDamageable());
        assertTrue(sanctuary.getEnemies().isEmpty());
    }

    @Test
    @DisplayName("S09 — Sem Ressonância no Santuário: nada é gerado e as frequências ficam congeladas")
    void noResonance() {
        game.getResonance().onPerfectDodge();
        double before = game.getResonanceState().getRemaining(ResonanceType.BLUE);
        int generated = game.getStatistics().getGenerated(ResonanceType.RED)
                + game.getStatistics().getGenerated(ResonanceType.BLUE)
                + game.getStatistics().getGenerated(ResonanceType.GRAY);
        assertTrue(before > 0);
        standAt(sanctuary, 480, 500);
        for (int i = 0; i < 10; i++) {
            press(KeyEvent.VK_SPACE);
            press(KeyEvent.VK_SHIFT);
            press(KeyEvent.VK_Q);
        }
        run(6);
        assertEquals(before, game.getResonanceState().getRemaining(ResonanceType.BLUE), 1e-9);
        assertEquals(0, game.getStatistics().getValidAttacks());
        assertEquals(0, game.getResonance().getTracker().getAttackStreak());
        assertEquals(generated, game.getStatistics().getGenerated(ResonanceType.RED)
                + game.getStatistics().getGenerated(ResonanceType.BLUE)
                + game.getStatistics().getGenerated(ResonanceType.GRAY));
    }

    @Test
    @DisplayName("P08 — Efeitos de poções congelam no Santuário, na loja, no inventário e na pausa")
    void buffTimersFreeze() {
        game.getPlayer().getBuffs().apply(BuffType.FURY, 20);
        standAt(combatRoom(), 200, 300);
        combatRoom().getEnemies().clear();
        game.update(DT);
        resolveLevelUps();
        game.getPlayer().getBuffs().apply(BuffType.FURY, 20);
        run(2);
        double running = game.getPlayer().getBuffs().remaining(BuffType.FURY);
        assertEquals(18, running, 0.05);
        standAt(sanctuary, 480, 500);
        run(5);
        assertEquals(running, game.getPlayer().getBuffs().remaining(BuffType.FURY), 1e-9);
        standAtCounter(MerchantId.LUKE);
        press(KeyEvent.VK_E);
        assertEquals(GameState.SHOP, game.getState());
        run(5);
        assertEquals(running, game.getPlayer().getBuffs().remaining(BuffType.FURY), 1e-9);
        press(KeyEvent.VK_ESCAPE);
        press(KeyEvent.VK_I);
        assertEquals(GameState.INVENTORY, game.getState());
        run(3);
        press(KeyEvent.VK_I);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PAUSED, game.getState());
        run(3);
        assertEquals(running, game.getPlayer().getBuffs().remaining(BuffType.FURY), 1e-9);
    }

    @Test
    @DisplayName("N01 — Interação exige proximidade do balcão")
    void proximity() {
        standAt(sanctuary, 480, 520);
        assertNull(game.getInteractionHint());
        press(KeyEvent.VK_E);
        assertEquals(GameState.PLAYING, game.getState());
        standAtCounter(MerchantId.CHLOE);
        assertEquals("[E] Conversar com Chloe", game.getInteractionHint());
    }

    @Test
    @DisplayName("N02 — Interação não atravessa paredes")
    void obstacles() {
        String[] layout = {
                "##########",
                "#........#",
                "#........#",
                "#....#...#",
                "#........#",
                "##########"};
        Room room = Room.fromLayout(RoomType.SAFE_ZONE, layout);
        // Ponto de atendimento logo à direita da parede (coluna 5); jogador do outro lado, a 46 px.
        room.addMerchant(new Merchant(MerchantId.LUKE, 6 * 32 + 16, 3 * 32, 196, 112, 0, 1));
        InteractionSystem interactions = new InteractionSystem();
        Player blocked = at(150, 112);
        assertTrue(Math.hypot(196 - blocked.getCenterX(), 112 - blocked.getCenterY()) < 52);
        assertNull(interactions.find(blocked, room), "a parede bloqueia a interação");
        assertNotNull(interactions.find(at(196, 144), room));
        assertNull(interactions.find(at(150, 48), room), "longe demais");
    }

    private static Player at(double cx, double cy) {
        Player p = new Player(0, 0);
        p.setPosition(cx - p.getWidth() / 2.0, cy - p.getHeight() / 2.0);
        return p;
    }

    @Test
    @DisplayName("N03 — O mercador mais próximo é o selecionado")
    void correctNpc() {
        for (MerchantId id : MerchantId.values()) {
            standAtCounter(id);
            InteractionSystem.Target target = new InteractionSystem().find(game.getPlayer(), sanctuary);
            assertNotNull(target);
            if (target.isMerchant()) {
                assertEquals(id, target.merchant().getId());
            } else {
                // Perto da Chrys o animal pode estar mais perto: ainda assim, é o alvo mais próximo.
                assertEquals(MerchantId.CHRYS, id);
            }
        }
    }

    @Test
    @DisplayName("N04 / N05 — A loja abre com [E] e o ESC fecha (submenu volta ao menu)")
    void openAndClose() {
        standAtCounter(MerchantId.CHLOE);
        press(KeyEvent.VK_E);
        assertEquals(GameState.SHOP, game.getState());
        assertEquals(MerchantId.CHLOE, game.getShopSession().getMerchant());
        assertEquals(ShopScreen.MENU, game.getShopSession().getScreen());
        assertFalse(game.getShopSession().getSpeech().isEmpty());
        press(KeyEvent.VK_ENTER);
        assertEquals(ShopScreen.BUY, game.getShopSession().getScreen());
        press(KeyEvent.VK_ESCAPE);
        assertEquals(ShopScreen.MENU, game.getShopSession().getScreen());
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState());
        assertFalse(game.getShopSession().isOpen());
        assertTrue(game.getMessages().getText().startsWith("Chloe:"), "fala de despedida");
    }

    @Test
    @DisplayName("N06 — Movimento e combate bloqueados com a loja aberta; o tempo da partida para")
    void movementBlocked() {
        standAtCounter(MerchantId.LUKE);
        press(KeyEvent.VK_E);
        double x = game.getPlayer().getX();
        double y = game.getPlayer().getY();
        double time = game.getPlayTimeSeconds();
        input.keyPressed(KeyEvent.VK_A);
        run(1);
        input.keyReleased(KeyEvent.VK_A);
        assertEquals(x, game.getPlayer().getX(), 1e-9);
        assertEquals(y, game.getPlayer().getY(), 1e-9);
        assertEquals(time, game.getPlayTimeSeconds(), 1e-9);
        assertTrue(game.getAnimationTime() > 0, "animações ambientais continuam");
    }

    @Test
    @DisplayName("N07 — Abrir e fechar repetidamente não quebra o estado nem repete ações")
    void repeatedInput() {
        standAtCounter(MerchantId.LUKE);
        input.keyPressed(KeyEvent.VK_E);
        game.update(DT);
        input.keyPressed(KeyEvent.VK_E); // repetição automática do SO enquanto a tecla está presa
        game.update(DT);
        game.update(DT);
        assertEquals(GameState.SHOP, game.getState());
        assertEquals(ShopScreen.MENU, game.getShopSession().getScreen(), "tecla presa não confirma o menu");
        input.keyReleased(KeyEvent.VK_E);
        press(KeyEvent.VK_ESCAPE);
        for (int i = 0; i < 40; i++) {
            press(KeyEvent.VK_E);
            press(KeyEvent.VK_ESCAPE);
        }
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(41, game.getTradeStatistics().getVisits(MerchantId.LUKE));
        assertEquals(0, game.getTradeStatistics().getPurchases());
    }

    @Test
    @DisplayName("N08 — Falas variam: apresentação no 1º encontro e nunca a mesma fala duas vezes seguidas")
    void dialogueVaries() {
        DialogueSystem dialogue = new DialogueSystem();
        dialogue.newGame(3);
        String first = dialogue.greet(MerchantId.LUKE, false);
        assertTrue(DialogueSystem.linesOf(MerchantId.LUKE, DialogueSystem.Context.FIRST_MEETING).contains(first));
        assertTrue(DialogueSystem.linesOf(MerchantId.LUKE, DialogueSystem.Context.LOW_HP)
                .contains(dialogue.greet(MerchantId.LUKE, true)));
        for (MerchantId id : MerchantId.values()) {
            String previous = null;
            for (int i = 0; i < 30; i++) {
                String line = dialogue.line(id, DialogueSystem.Context.CONVERSATION);
                assertNotEquals(previous, line);
                previous = line;
            }
        }
        assertTrue(DialogueSystem.linesOf(MerchantId.CHLOE, DialogueSystem.Context.OPENING)
                .contains("Não vendo milagres. Vendo aço."));
        assertTrue(DialogueSystem.linesOf(MerchantId.CHRYS, DialogueSystem.Context.PET)
                .contains("Ele julga as pessoas melhor do que eu."));
    }

    @Test
    @DisplayName("N12 — Interagir com o dragão-de-komodo não dá ouro, itens nem efeitos")
    void petGivesNothing() {
        KomodoDragon pet = sanctuary.getPet();
        int gold = game.getPlayer().getGold();
        int items = game.getPlayer().getInventory().usedSlots();
        int hp = game.getPlayer().getHp();
        for (int i = 0; i < 25; i++) {
            standAt(sanctuary, pet.getCenterX() - 30, pet.getCenterY());
            if (game.getInteractionHint() != null && game.getInteractionHint().contains("dragão")) {
                press(KeyEvent.VK_E);
            }
            run(0.3);
        }
        assertTrue(pet.getInteractionCount() > 0);
        assertEquals(gold, game.getPlayer().getGold());
        assertEquals(items, game.getPlayer().getInventory().usedSlots());
        assertEquals(hp, game.getPlayer().getHp());
        assertTrue(game.getPlayer().getBuffs().getActive().isEmpty());
        assertEquals(GameState.PLAYING, game.getState());
    }

    @Test
    @DisplayName("SI03 — Pausa continua funcionando; na loja o ESC fecha em vez de pausar")
    void pauseStillWorks() {
        standAt(sanctuary, 480, 500);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PAUSED, game.getState());
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState());
        standAtCounter(MerchantId.CHLOE);
        press(KeyEvent.VK_E);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState());
    }

    @Test
    @DisplayName("SI04 — Comprar na Chloe e equipar pelo inventário continua funcionando")
    void buyAndEquip() {
        game.getPlayer().addGold(200);
        standAtCounter(MerchantId.CHLOE);
        press(KeyEvent.VK_E);
        press(KeyEvent.VK_ENTER);                 // Comprar armas
        press(KeyEvent.VK_DOWN);                  // Espada de Ferro (2ª do andar 1)
        press(KeyEvent.VK_ENTER);                 // compra
        assertEquals(135, game.getPlayer().getGold());
        assertEquals(1, game.getPlayer().getInventory().count(ItemCatalog.IRON_SWORD));
        press(KeyEvent.VK_ESCAPE);
        press(KeyEvent.VK_ESCAPE);
        int slot = -1;
        for (int i = 0; i < 12; i++) {
            if (game.getPlayer().getInventory().get(i) != null
                    && game.getPlayer().getInventory().get(i).getItem().getId().equals(ItemCatalog.IRON_SWORD)) {
                slot = i;
            }
        }
        press(KeyEvent.VK_I);
        game.selectInventorySlot(slot);
        press(KeyEvent.VK_ENTER);
        assertEquals(ItemCatalog.IRON_SWORD, game.getPlayer().getWeapon().getId());
        assertEquals(17, game.getPlayer().getAttack());
    }

    @Test
    @DisplayName("SI07 — Estatísticas de comércio vêm de ações reais")
    void realStatistics() {
        game.getPlayer().addGold(100);
        standAt(sanctuary, 480, 500);
        standAt(combatRoom(), 200, 300);
        standAt(sanctuary, 480, 500);
        assertEquals(1, game.getSanctuaryVisits(), "reentrar no mesmo andar não conta de novo");
        standAtCounter(MerchantId.LUKE);
        press(KeyEvent.VK_E);
        press(KeyEvent.VK_ENTER);                 // Comprar poções
        press(KeyEvent.VK_RIGHT);                 // quantidade 2
        press(KeyEvent.VK_ENTER);
        assertEquals(1, game.getTradeStatistics().getPurchases());
        assertEquals(2, game.getTradeStatistics().getPotionsBought());
        assertEquals(50, game.getPlayer().getWallet().getSpent());
        assertEquals(100, game.getPlayer().getWallet().getCollected());
        assertEquals(MerchantId.LUKE, game.getTradeStatistics().mostVisited().orElseThrow());
    }

    @Test
    @DisplayName("SI08 — Nova partida não mantém compras, estoques, modificações, efeitos nem visitas")
    void newGameResets() {
        game.getPlayer().addGold(500);
        game.getPlayer().getBuffs().apply(BuffType.AGILITY, 20);
        game.getWeaving().buy(dungeonzero.combat.ResonanceModifier.RUPTURE_VORACIOUS, 1,
                game.getPlayer().getWallet());
        standAtCounter(MerchantId.LUKE);
        press(KeyEvent.VK_E);
        press(KeyEvent.VK_ENTER);
        press(KeyEvent.VK_ENTER);
        game.newGame(77);
        assertEquals(0, game.getPlayer().getGold());
        assertTrue(game.getPlayer().getBuffs().getActive().isEmpty());
        assertTrue(game.getResonanceLoadout().getOwnedModifiers().isEmpty());
        assertEquals(0, game.getTradeStatistics().getPurchases());
        assertEquals(0, game.getSanctuaryVisits());
        var offer = game.getShops().stockFor(MerchantId.LUKE, 1).get(0);
        assertEquals(offer.getInitialStock(), offer.getStock());
    }
}
