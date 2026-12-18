package dungeonzero.core;

import dungeonzero.combat.CombatAction;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.dungeon.Decoration;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.npc.MerchantProfile;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SI02, SI05, SI06, SI09: integração com IA, geração, chefe e assets. */
class SanctuaryRegressionTest {

    private static final double DT = 1 / 60.0;

    @Test
    @DisplayName("SI02 — A IA observa apenas as consequências reais (dano e uso da habilidade modificada)")
    void aiObservesRealConsequences() {
        InputHandler input = new InputHandler();
        GameManager game = new GameManager(input);
        game.newGame(9);
        Room room = game.getFloor().getRooms().stream().filter(r -> r.getType() == RoomType.COMBAT)
                .findFirst().orElseThrow();
        Player player = game.getPlayer();
        game.placePlayer(room, 200, 300);
        room.getEnemies().clear();
        Enemy target = new dungeonzero.entities.Skeleton(0, 0, dungeonzero.entities.Difficulty.NORMAL);
        target.setPosition(player.getCenterX() + 50, player.getCenterY() - 14);
        room.addEnemy(target);
        game.update(DT);
        game.getPlayer().addGold(200);
        game.getWeaving().buy(ResonanceModifier.RUPTURE_VORACIOUS, 1, player.getWallet());
        game.getWeaving().equip(ResonanceModifier.RUPTURE_VORACIOUS);
        for (int i = 0; i < 3; i++) {
            game.getResonance().onValidAttack();
        }
        game.getResonance().onPerfectDodge();
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, game.getResonanceState().getPrepared());
        assertEquals(ResonanceModifier.RUPTURE_VORACIOUS, game.getResonanceState().getPreparedModifier());
        player.setMoveInput(1, 0);
        player.setMoveInput(0, 0);
        int hp = target.getHp();
        int specials = game.getAI().getTracker().getSpecials();
        input.keyPressed(KeyEvent.VK_SPACE);
        game.update(DT);
        input.keyReleased(KeyEvent.VK_SPACE);
        game.update(DT);
        assertTrue(target.getHp() < hp || !target.isAlive(), "a habilidade modificada causou dano real");
        assertEquals(specials + 1, game.getAI().getTracker().getSpecials(), "a IA viu o uso da habilidade");
        assertEquals(1, game.getStatistics().getModifierUses(ResonanceModifier.RUPTURE_VORACIOUS));
        assertTrue(game.getResonanceState().getActiveTypes().isEmpty(), "a habilidade não gerou frequências");
        assertEquals(null, game.getResonance().consumePrepared(CombatAction.ATTACK), "habilidade consumida");
    }

    @Test
    @DisplayName("SI05 — Geração procedural continua funcional em todos os andares (com o Santuário)")
    void procedural() {
        for (long seed = 0; seed < 25; seed++) {
            InputHandler input = new InputHandler();
            GameManager game = new GameManager(input);
            game.newGame(seed);
            for (int floor = 1; floor <= 5; floor++) {
                assertEquals(floor, game.getFloorNumber());
                assertNotNull(game.getFloor().getSafeZone());
                assertTrue(game.getFloor().getCombatRoomCount() >= 1);
                if (floor < 5) {
                    game.advanceFloor();
                }
            }
            assertNotNull(game.getFloor().getBossRoom());
        }
    }

    @Test
    @DisplayName("SI06 — O Dungeon Keeper continua no andar 5; derrotá-lo abre a escadaria (a campanha vai até o 20)")
    void keeperStillWorks() {
        InputHandler input = new InputHandler();
        GameManager game = new GameManager(input);
        game.newGame(4);
        for (int i = 1; i < 5; i++) {
            game.advanceFloor();
        }
        Room boss = game.getFloor().getBossRoom();
        DungeonKeeper keeper = (DungeonKeeper) boss.getEnemies().stream().filter(e -> e instanceof DungeonKeeper)
                .findFirst().orElseThrow();
        game.placePlayer(boss, 15 * 32, 16 * 32);
        game.update(DT);
        keeper.takeDamage(keeper.getHp());
        for (int i = 0; i < 120; i++) {
            game.update(DT);
        }
        assertTrue(game.getState() != GameState.VICTORY);
        assertTrue(boss.isCleared());
        assertEquals(boss, game.getFloor().getExitRoom(), "a arena do Guardião tem a escadaria");
    }

    @Test
    @DisplayName("SI09 — Todos os assets novos carregam do classpath (PNG empacotados)")
    void assetsLoad() {
        AssetManager assets = new AssetManager();
        for (String id : ItemCatalog.ids()) {
            assertTrue(assets.has(id), "ícone do item " + id);
        }
        for (ResonanceModifier m : ResonanceModifier.values()) {
            assertTrue(assets.has(m.getIconKey()));
        }
        for (dungeonzero.combat.ResonanceEnchantment e : dungeonzero.combat.ResonanceEnchantment.values()) {
            assertTrue(assets.has(e.getIconKey()));
        }
        InputHandler input = new InputHandler();
        GameManager game = new GameManager(input);
        game.newGame(1);
        Room sz = game.getFloor().getSafeZone();
        for (Decoration d : sz.getDecorations()) {
            for (int f = 0; f < d.getFrames(); f++) {
                String key = d.getFrames() == 1 ? d.getSpriteKey() : d.getSpriteKey() + "_" + f;
                assertTrue(assets.has(key), "decoração " + key);
            }
        }
        for (MerchantProfile profile : MerchantProfile.values()) {
            for (String anim : new String[]{"idle", "talk", profile.getGestures().get(0), profile.getGestures().get(1),
                    profile.getGestures().get(2)}) {
                for (int f = 0; f < MerchantProfile.FRAMES; f++) {
                    assertTrue(assets.has(profile.getSpritePrefix() + "_" + anim + "_" + f));
                }
            }
            assertTrue(assets.has(profile.getSpritePrefix() + "_react_0"));
            // Todos os quadros de um mercador têm o mesmo tamanho (nada "pula" entre quadros).
            var reference = assets.original(profile.getSpritePrefix() + "_idle_0");
            for (String anim : profile.getGestures()) {
                for (int f = 0; f < MerchantProfile.FRAMES; f++) {
                    var frame = assets.original(profile.getSpritePrefix() + "_" + anim + "_" + f);
                    assertEquals(reference.getWidth(), frame.getWidth());
                    assertEquals(reference.getHeight(), frame.getHeight());
                }
            }
            // Retratos das imagens individuais: base, piscada e fala.
            for (String suffix : new String[]{"", "_blink", "_talk"}) {
                assertTrue(assets.has("portrait_" + profile.getSpritePrefix() + suffix));
            }
        }
        for (Merchant m : sz.getMerchants()) {
            for (int i = 0; i < 600; i++) {
                m.update(DT);
                assertTrue(assets.has(m.getSpriteKey()), m.getSpriteKey());
            }
            m.react();
            assertTrue(assets.has(m.getSpriteKey()));
        }
        var pet = sz.getPet();
        for (int i = 0; i < 6000; i++) {
            pet.update(DT, 900, 260 + (i / 600 % 2) * 300);
            assertTrue(assets.has(pet.getSpriteKey()), pet.getSpriteKey());
        }
    }
}
