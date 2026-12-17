package dungeonzero.systems;

import dungeonzero.combat.BlockSystem;
import dungeonzero.combat.CombatListener;
import dungeonzero.combat.CombatSystem;
import dungeonzero.combat.DodgeSystem;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.Chest;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** T07, T08, T09 e I09–I17: regras dos itens aplicadas ao jogador e ao mundo. */
class ItemSystemTest {

    private static final double DT = 1 / 60.0;
    private final ItemSystem items = new ItemSystem();

    private static Room openRoom() {
        return Room.fromLayout(RoomType.START, RoomLayouts.START_HALL);
    }

    /** Ouvinte mínimo para o combate real. */
    private static final class Silent implements CombatListener {
        int damageToEnemy;
        int damageToPlayer;
        int events;

        @Override
        public void onValidPlayerAttack() {
            events++;
        }

        @Override
        public void onEnemyDamaged(Enemy enemy, int damage) {
            damageToEnemy += damage;
        }

        @Override
        public void onEnemyKilled(Enemy enemy) {
            events++;
        }

        @Override
        public void onPlayerDamaged(int damage, double x, double y) {
            damageToPlayer += damage;
        }

        @Override
        public void onAttackBlocked(long attackId, int damage, double x, double y) {
            damageToPlayer += damage;
        }

        @Override
        public void onPerfectDodge(boolean special, double x, double y) {
            events++;
        }

        @Override
        public void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome) {
            events++;
        }

        @Override
        public void onEnemyGuarded(Enemy enemy, int damage) {
            damageToEnemy += damage;
        }
    }

    /** Dano real de um golpe do jogador em um Skeleton à sua direita. */
    private static int strikeDamage(Player player) {
        Room room = openRoom();
        Skeleton target = new Skeleton(player.getX() + player.getWidth() + 2, player.getY(), Difficulty.NORMAL);
        target.setFacingLeft(true);
        room.addEnemy(target);
        CollisionSystem collision = new CollisionSystem();
        CombatSystem combat = new CombatSystem(collision, new DodgeSystem(collision), new BlockSystem(),
                ResonanceConfig.DEFAULT);
        player.setMoveInput(1, 0);
        player.setMoveInput(0, 0);
        Silent listener = new Silent();
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 20; i++) {
            combat.update(DT, player, room, listener);
            player.update(DT);
        }
        return target.getMaxHp() - target.getHp();
    }

    @Test
    @DisplayName("T07 — Coletar item: aparece no inventário e não pode ser coletado de novo")
    void collectItem() {
        Room room = openRoom();
        Player player = new Player(200, 200);
        ItemDrop drop = new ItemDrop(player.getCenterX(), player.getCenterY(), ItemCatalog.create(ItemCatalog.IRON_SWORD));
        room.getItems().add(drop);
        List<ItemSystem.Pickup> picked = items.updateDrops(DT, room, player);
        assertEquals(1, picked.size());
        assertTrue(picked.get(0).collected());
        assertEquals(1, player.getInventory().count(ItemCatalog.IRON_SWORD));
        assertTrue(room.getItems().isEmpty());
        assertNull(drop.collect(), "Já coletado");
        assertTrue(items.updateDrops(DT, room, player).isEmpty());
        assertEquals(1, player.getInventory().count(ItemCatalog.IRON_SWORD));
    }

    @Test
    @DisplayName("T08 — Equipar arma atualiza o ataque efetivo e o dano real")
    void equipWeapon() {
        Player player = new Player(200, 200);
        ItemCatalog.giveStartingKit(player.getInventory());
        int before = strikeDamage(new Player(200, 200));
        assertEquals(10, player.getAttack());
        int slot = player.getInventory().add(ItemCatalog.create(ItemCatalog.IRON_SWORD));
        assertEquals(ItemSystem.ActionResult.DONE, items.equip(player, slot));
        assertEquals(17, player.getAttack());
        assertEquals(10, player.getBaseAttack());
        assertEquals(ItemCatalog.RUSTY_SWORD, player.getInventory().get(slot).getItem().getId());
        Player armed = new Player(200, 200);
        armed.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_SWORD));
        assertEquals(before + 7, strikeDamage(armed), "Dano no Skeleton (defesa 0) sobe 7");
    }

    @Test
    @DisplayName("I09 — Armadura reduz o dano real recebido")
    void armorReducesDamage() {
        Player plain = new Player(200, 200);
        Player armored = new Player(200, 200);
        armored.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_ARMOR));
        assertEquals(9, armored.getDefense());
        assertEquals(dungeonzero.combat.DamageCalculator.damage(10, 2),
                plain.getMaxHp() - hpAfterSkeletonHit(plain));
        assertEquals(dungeonzero.combat.DamageCalculator.damage(10, 9),
                armored.getMaxHp() - hpAfterSkeletonHit(armored));
    }

    private static int hpAfterSkeletonHit(Player player) {
        Room room = openRoom();
        Skeleton skeleton = new Skeleton(player.getX() + player.getWidth() + 2, player.getY(), Difficulty.NORMAL);
        skeleton.faceToward(player.getCenterX(), player.getCenterY());
        room.addEnemy(skeleton);
        CollisionSystem collision = new CollisionSystem();
        CombatSystem combat = new CombatSystem(collision, new DodgeSystem(collision), new BlockSystem(),
                ResonanceConfig.DEFAULT);
        assertTrue(skeleton.beginWindup());
        Silent listener = new Silent();
        for (int i = 0; i < 60; i++) {
            skeleton.update(DT);
            combat.update(DT, player, room, listener);
        }
        return player.getHp();
    }

    @Test
    @DisplayName("I10 — Vida máxima de acessório; ao desequipar, a vida não passa do novo máximo")
    void maxHpAccessory() {
        Player player = new Player(200, 200);
        int slot = player.getInventory().add(ItemCatalog.create(ItemCatalog.ABYSS_HEART));
        items.equip(player, slot);
        assertEquals(120, player.getMaxHp());
        assertEquals(100, player.getHp(), "Equipar não cura");
        assertEquals(20, player.heal(50));
        assertEquals(120, player.getHp());
        assertEquals(ItemSystem.ActionResult.DONE, items.unequip(player, EquipmentSlot.ACCESSORY));
        assertEquals(100, player.getMaxHp());
        assertEquals(100, player.getHp());
    }

    @Test
    @DisplayName("T09 — Usar poção recupera vida sem ultrapassar o máximo e consome uma unidade")
    void usePotion() {
        Player player = new Player(200, 200);
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_MEDIUM));
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_MEDIUM));
        player.takeDamage(30);
        ItemSystem.PotionUse use = items.usePotion(player, 0);
        assertEquals(ItemSystem.PotionResult.HEALED, use.result());
        assertEquals(30, use.healed());
        assertEquals(100, player.getHp());
        assertEquals(1, player.getInventory().countPotions());
    }

    @Test
    @DisplayName("I11 — Poção com vida cheia não é consumida; espaço sem poção é recusado")
    void potionAtFullHp() {
        Player player = new Player(200, 200);
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        assertEquals(ItemSystem.PotionResult.FULL_HP, items.usePotion(player, 0).result());
        assertEquals(1, player.getInventory().countPotions());
        assertEquals(ItemSystem.PotionResult.FULL_HP, items.quickPotion(player).result());
        assertEquals(1, player.getInventory().countPotions());
        player.getInventory().add(ItemCatalog.create(ItemCatalog.IRON_SWORD));
        player.takeDamage(10);
        assertEquals(ItemSystem.PotionResult.NO_POTION, items.usePotion(player, 1).result());
        assertEquals(ItemSystem.PotionResult.NO_POTION, items.usePotion(player, 5).result());
    }

    @Test
    @DisplayName("I12 — Poção rápida respeita recarga de 0,5 s e escolhe a poção adequada")
    void quickPotionCooldown() {
        Player player = new Player(200, 200);
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_LARGE));
        player.takeDamage(20);
        ItemSystem.PotionUse first = items.quickPotion(player);
        assertEquals(ItemCatalog.POTION_SMALL, first.potion().getId(), "A pequena já cura os 20");
        player.update(1.0);
        player.takeDamage(60);
        assertEquals(ItemSystem.PotionResult.COOLDOWN, items.quickPotion(player).result());
        items.update(ItemSystem.POTION_COOLDOWN);
        ItemSystem.PotionUse second = items.quickPotion(player);
        assertEquals(ItemSystem.PotionResult.HEALED, second.result());
        assertEquals(ItemCatalog.POTION_LARGE, second.potion().getId());
        assertEquals(0, player.getInventory().countPotions());
    }

    @Test
    @DisplayName("I13 — Inventário cheio: o item fica no chão e o aviso aparece uma vez por contato")
    void fullInventoryPickup() {
        Room room = openRoom();
        Player player = new Player(200, 200);
        while (player.getInventory().freeSlots() > 0) {
            player.getInventory().add(ItemCatalog.create(ItemCatalog.BONE_CHARM));
        }
        room.getItems().add(new ItemDrop(player.getCenterX(), player.getCenterY(), ItemCatalog.create(ItemCatalog.IRON_SWORD)));
        List<ItemSystem.Pickup> first = items.updateDrops(DT, room, player);
        assertEquals(1, first.size());
        assertFalse(first.get(0).collected());
        assertTrue(items.updateDrops(DT, room, player).isEmpty(), "Sem repetir o aviso");
        assertEquals(1, room.getItems().size());
        player.setPosition(500, 400);
        items.updateDrops(DT, room, player);
        player.setPosition(200, 200);
        assertEquals(1, items.updateDrops(DT, room, player).size(), "Novo contato, novo aviso");
        player.getInventory().takeOne(0);
        List<ItemSystem.Pickup> later = items.updateDrops(DT, room, player);
        assertTrue(later.get(0).collected());
        assertTrue(room.getItems().isEmpty());
    }

    @Test
    @DisplayName("I14 — Descartar larga o item no chão; só volta depois que o jogador se afasta")
    void discard() {
        Room room = openRoom();
        Player player = new Player(200, 200);
        player.getInventory().add(ItemCatalog.create(ItemCatalog.LEATHER_ARMOR));
        assertEquals(ItemSystem.ActionResult.DONE, items.discard(player, 0, room));
        assertTrue(player.getInventory().isEmpty(0));
        assertEquals(1, room.getItems().size());
        assertTrue(items.updateDrops(DT, room, player).isEmpty(), "Não volta na hora");
        assertEquals(ItemSystem.ActionResult.EMPTY, items.discard(player, 0, room));
        player.setPosition(500, 400);
        items.updateDrops(DT, room, player);
        player.setPosition(200, 200);
        assertEquals(1, items.updateDrops(DT, room, player).size());
        assertEquals(1, player.getInventory().count(ItemCatalog.LEATHER_ARMOR));
    }

    @Test
    @DisplayName("I15 — Baú: abre uma vez, guarda o que cabe, o excedente cai no chão e o ouro é somado")
    void openChest() {
        Room room = Room.fromLayout(RoomType.TREASURE, RoomLayouts.TREASURE_VAULT);
        Chest chest = room.getChests().get(0);
        chest.fill(List.of(ItemCatalog.create(ItemCatalog.IRON_SWORD), ItemCatalog.create(ItemCatalog.POTION_SMALL),
                ItemCatalog.create(ItemCatalog.LEATHER_ARMOR)), 17);
        assertTrue(room.isSolid(chest.getCol(), chest.getRow()), "O baú é sólido");
        Player player = Player.atTile(chest.getCol(), chest.getRow() + 1);
        assertNotNull(items.chestInReach(player, room));
        Player far = Player.atTile(chest.getCol() + 4, chest.getRow() + 4);
        assertNull(items.chestInReach(far, room));

        while (player.getInventory().freeSlots() > 1) {
            player.getInventory().add(ItemCatalog.create(ItemCatalog.BONE_CHARM));
        }
        ItemSystem.ChestOpening opening = items.openChest(chest, player, room);
        assertEquals(1, opening.stored().size());
        assertEquals(2, opening.dropped().size());
        assertEquals(2, room.getItems().size());
        assertEquals(17, player.getGold());
        assertNull(items.chestInReach(player, room), "Baú aberto não é mais interativo");
        ItemSystem.ChestOpening again = items.openChest(chest, player, room);
        assertTrue(again.stored().isEmpty() && again.dropped().isEmpty());
        assertEquals(17, player.getGold());
        for (ItemDrop drop : room.getItems()) {
            int col = (int) Math.floor(drop.getCenterX() / GameConfig.TILE_SIZE);
            int row = (int) Math.floor(drop.getCenterY() / GameConfig.TILE_SIZE);
            assertFalse(room.isSolid(col, row), "Excedente cai em piso livre");
        }
    }

    @Test
    @DisplayName("I16 — Fonte de cura: 50% da vida máxima, uma vez; com vida cheia não é gasta")
    void fountain() {
        Room room = Room.fromLayout(RoomType.SPECIAL, RoomLayouts.SPECIAL_SHRINE);
        Fountain fountain = room.getFountain();
        assertNotNull(fountain);
        Player player = Player.atTile(fountain.getCol(), fountain.getRow() + 1);
        assertNotNull(items.fountainInReach(player, room));
        assertEquals(0, items.useFountain(fountain, player));
        assertFalse(fountain.isUsed());
        player.takeDamage(80);
        assertEquals(50, items.useFountain(fountain, player));
        assertEquals(70, player.getHp());
        assertTrue(fountain.isUsed());
        player.update(1);
        player.takeDamage(10);
        assertEquals(0, items.useFountain(fountain, player), "Seca depois de usada");
    }

    @Test
    @DisplayName("I17 — Inimigos derrotados podem deixar poções ou equipamentos (sorteio pela seed)")
    void enemyLoot() {
        Room room = openRoom();
        int dropped = 0;
        Random random = new Random(12);
        for (int i = 0; i < 500; i++) {
            Skeleton enemy = new Skeleton(200, 200, Difficulty.NORMAL);
            Item item = items.dropEnemyLoot(enemy, room, 1, random);
            if (item != null) {
                dropped++;
            }
        }
        assertEquals(dropped, room.getItems().size());
        assertTrue(dropped > 40 && dropped < 110, "≈15% de 500: " + dropped);
        Random a = new Random(3);
        Random b = new Random(3);
        for (int i = 0; i < 50; i++) {
            Item x = items.dropEnemyLoot(new Skeleton(0, 0, Difficulty.NORMAL), openRoom(), 2, a);
            Item y = items.dropEnemyLoot(new Skeleton(0, 0, Difficulty.NORMAL), openRoom(), 2, b);
            assertEquals(x == null, y == null);
            if (x != null) {
                assertEquals(x.getId(), y.getId());
            }
        }
    }
}
