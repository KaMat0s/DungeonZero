package dungeonzero.systems;

import dungeonzero.dungeon.Fountain;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.items.Chest;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.BuffPotion;
import dungeonzero.items.BuffType;
import dungeonzero.items.ItemStack;
import dungeonzero.items.LootLuck;
import dungeonzero.items.LootTable;
import dungeonzero.items.Potion;
import dungeonzero.utils.GameConfig;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Regras dos itens no mundo e no inventário: coleta de itens caídos, baús, fonte de cura, poções,
 * equipar, desequipar e descartar. Não desenha nada e não mostra mensagens: devolve resultados que o jogo
 * transforma em retorno visual.
 */
public class ItemSystem {

    /** Distância máxima (centro do jogador → centro do tile) para interagir com baús e fontes. */
    public static final double INTERACT_REACH = 46;
    /** Intervalo mínimo entre duas poções. */
    public static final double POTION_COOLDOWN = 0.5;

    /** Resultado do uso de uma poção. */
    public enum PotionResult { HEALED, FULL_HP, NO_POTION, COOLDOWN, DEAD }

    /** Resultado de equipar, desequipar ou descartar. */
    public enum ActionResult { DONE, EMPTY, NOT_EQUIPMENT, INVENTORY_FULL, NOT_USABLE }

    /** Item recolhido do chão, ou item que não coube (inventário cheio). */
    public record Pickup(Item item, double x, double y, boolean collected) {
    }

    /** Uso de poção: resultado, poção usada e vida recuperada. */
    public record PotionUse(PotionResult result, Potion potion, int healed) {
    }

    /** Abertura de baú: itens guardados, itens que caíram no chão por falta de espaço e ouro. */
    public record ChestOpening(Chest chest, List<Item> stored, List<Item> dropped, int gold) {
    }

    private double potionCooldown;

    public void update(double deltaSeconds) {
        potionCooldown = Math.max(0, potionCooldown - deltaSeconds);
    }

    public void reset() {
        potionCooldown = 0;
        guarantee.reset();
    }

    // =====================================================================================
    // Itens no chão
    // =====================================================================================

    /**
     * Atualiza os itens caídos e recolhe os que o jogador tocar. Cada item é recolhido uma única vez.
     *
     * @return itens recolhidos e avisos de inventário cheio (um por contato)
     */
    public List<Pickup> updateDrops(double deltaSeconds, Room room, Player player) {
        List<Pickup> out = new ArrayList<>();
        Iterator<ItemDrop> it = room.getItems().iterator();
        while (it.hasNext()) {
            ItemDrop drop = it.next();
            drop.update(deltaSeconds);
            if (!player.isAlive()) {
                continue;
            }
            boolean touching = drop.intersects(player);
            if (drop.canBeCollectedBy(player)) {
                Inventory inventory = player.getInventory();
                if (inventory.canAdd(drop.getItem())) {
                    Item item = drop.collect();
                    inventory.add(item);
                    out.add(new Pickup(item, drop.getCenterX(), drop.getY(), true));
                } else if (drop.consumeFullWarning(true)) {
                    out.add(new Pickup(drop.getItem(), drop.getCenterX(), drop.getY(), false));
                }
            } else if (!touching) {
                drop.consumeFullWarning(false);
            }
            if (drop.isCollected()) {
                it.remove();
            }
        }
        return out;
    }

    private LootLuck luck;
    /** Proteção contra recompensas inúteis (1.3) e o andar atual (para escolher a arma substituta). */
    private final dungeonzero.items.RewardGuarantee guarantee = new dungeonzero.items.RewardGuarantee();
    private java.util.function.IntSupplier floor = () -> 1;

    public void setFloorSupplier(java.util.function.IntSupplier supplier) {
        this.floor = supplier == null ? () -> 1 : supplier;
    }

    /** Arma em uso na última atualização (os inimigos derrotados passam a recompensa pela garantia). */
    private dungeonzero.items.Weapon lastPlayerWeapon;

    public void notePlayerWeapon(dungeonzero.items.Weapon weapon) {
        lastPlayerWeapon = weapon;
    }

    public dungeonzero.items.RewardGuarantee getGuarantee() {
        return guarantee;
    }

    /** Proteção contra azar da partida (a mesma dos baús). */
    public void setLuck(LootLuck luck) {
        this.luck = luck;
    }

    /** Recompensa extra de um inimigo derrotado (poção ou, raramente, equipamento). */
    public Item dropEnemyLoot(Enemy enemy, Room room, int floor, Random random) {
        Item item = LootTable.rollEnemyDrop(floor, random, luck);
        if (item instanceof dungeonzero.items.Weapon) {
            item = guarantee.attune(item, lastPlayerWeapon, floor);
        }
        if (item != null) {
            room.getItems().add(new ItemDrop(enemy.getCenterX() + 8, enemy.getCenterY() + 4, item));
        }
        return item;
    }

    // =====================================================================================
    // Baús e fonte
    // =====================================================================================

    /** Baú fechado ao alcance do jogador, ou null. */
    public Chest chestInReach(Player player, Room room) {
        Chest best = null;
        double bestDistance = INTERACT_REACH;
        for (Chest chest : room.getChests()) {
            double d = distanceToTile(player, chest.getCol(), chest.getRow());
            if (!chest.isOpened() && d <= bestDistance) {
                best = chest;
                bestDistance = d;
            }
        }
        return best;
    }

    /** Fonte ao alcance do jogador (usada ou não), ou null. */
    public Fountain fountainInReach(Player player, Room room) {
        Fountain fountain = room.getFountain();
        if (fountain == null || distanceToTile(player, fountain.getCol(), fountain.getRow()) > INTERACT_REACH) {
            return null;
        }
        return fountain;
    }

    /**
     * Abre o baú: guarda o que couber no inventário e deixa o resto no chão, ao lado do baú.
     * O baú só entrega o conteúdo uma vez.
     */
    public ChestOpening openChest(Chest chest, Player player, Room room) {
        List<Item> stored = new ArrayList<>();
        List<Item> dropped = new ArrayList<>();
        if (chest.isOpened()) {
            return new ChestOpening(chest, stored, dropped, 0);
        }
        List<Item> contents = chest.open();
        int gold = chest.takeGold();
        player.addGold(gold);
        double cx = chest.getCol() * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE / 2.0;
        double cy = (chest.getRow() + 1) * GameConfig.TILE_SIZE + 10;
        for (Item raw : contents) {
            Item item = guarantee.attune(raw, player.getWeapon(), floor.getAsInt());
            if (player.getInventory().add(item) >= 0) {
                stored.add(item);
            } else {
                double offset = (dropped.size() - 0.5) * 22;
                room.getItems().add(new ItemDrop(cx + offset, cy, item));
                dropped.add(item);
            }
        }
        return new ChestOpening(chest, stored, dropped, gold);
    }

    /**
     * Bebe da fonte: cura uma única vez. Com a vida cheia a fonte não é gasta.
     *
     * @return vida recuperada (0 se nada aconteceu)
     */
    public int useFountain(Fountain fountain, Player player) {
        if (fountain.isUsed() || !player.isAlive() || player.getHp() >= player.getMaxHp()) {
            return 0;
        }
        int healed = player.heal(fountain.healAmountFor(player.getMaxHp()));
        fountain.markUsed();
        return healed;
    }

    // =====================================================================================
    // Inventário
    // =====================================================================================

    /**
     * Usa a poção do espaço. A poção só é consumida se a cura for aplicada (vida abaixo do máximo).
     */
    public PotionUse usePotion(Player player, int slot) {
        if (!player.isAlive()) {
            return new PotionUse(PotionResult.DEAD, null, 0);
        }
        ItemStack stack = player.getInventory().get(slot);
        if (stack == null || !(stack.getItem() instanceof Potion potion)) {
            return new PotionUse(PotionResult.NO_POTION, null, 0);
        }
        if (player.getHp() >= player.getMaxHp()) {
            return new PotionUse(PotionResult.FULL_HP, potion, 0);
        }
        if (potionCooldown > 0) {
            return new PotionUse(PotionResult.COOLDOWN, potion, 0);
        }
        player.getInventory().takeOne(slot);
        int healed = player.heal(potion.healFor(player.getMaxHp()));
        potionCooldown = POTION_COOLDOWN;
        player.playPotionPose();
        return new PotionUse(PotionResult.HEALED, potion, healed);
    }

    /** Resultado de beber uma poção de efeito temporário. */
    public enum BuffResult { APPLIED, RENEWED, NO_POTION, COOLDOWN, DEAD }

    public record BuffUse(BuffResult result, BuffPotion potion) {
    }

    /**
     * Bebe uma poção de efeito temporário. Efeito igual já ativo é apenas renovado (não acumula).
     * Divide a recarga de 0,5 s com as poções de cura.
     */
    public BuffUse useBuffPotion(Player player, int slot) {
        if (!player.isAlive()) {
            return new BuffUse(BuffResult.DEAD, null);
        }
        ItemStack stack = player.getInventory().get(slot);
        if (stack == null || !(stack.getItem() instanceof BuffPotion potion)) {
            return new BuffUse(BuffResult.NO_POTION, null);
        }
        if (potionCooldown > 0) {
            return new BuffUse(BuffResult.COOLDOWN, potion);
        }
        player.getInventory().takeOne(slot);
        boolean renewed = player.getBuffs().apply(potion.getBuff(), potion.getDurationSeconds());
        if (potion.getBuff() == BuffType.PURITY) {
            player.getCorruption().purify(potion.getDurationSeconds());
        }
        player.onEquipmentChanged();
        potionCooldown = POTION_COOLDOWN;
        player.playPotionPose();
        return new BuffUse(renewed ? BuffResult.RENEWED : BuffResult.APPLIED, potion);
    }

    /** Poção rápida (tecla R): escolhe a poção que melhor cobre a vida que falta. */
    public PotionUse quickPotion(Player player) {
        int slot = player.getInventory().bestPotionSlot(player.getMaxHp() - player.getHp(), player.getMaxHp());
        if (slot < 0) {
            return new PotionUse(PotionResult.NO_POTION, null, 0);
        }
        return usePotion(player, slot);
    }

    /** Equipa o item do espaço (troca com o equipado) e atualiza os atributos do jogador. */
    public ActionResult equip(Player player, int slot) {
        return switch (player.getInventory().equip(slot)) {
            case EQUIPPED -> {
                player.onEquipmentChanged();
                yield ActionResult.DONE;
            }
            case EMPTY_SLOT -> ActionResult.EMPTY;
            case NOT_EQUIPMENT -> ActionResult.NOT_EQUIPMENT;
        };
    }

    /** Desequipa (precisa de um espaço livre) e atualiza os atributos. */
    public ActionResult unequip(Player player, EquipmentSlot slot) {
        Inventory inventory = player.getInventory();
        if (inventory.getEquipped(slot) == null) {
            return ActionResult.EMPTY;
        }
        if (!inventory.unequip(slot)) {
            return ActionResult.INVENTORY_FULL;
        }
        player.onEquipmentChanged();
        return ActionResult.DONE;
    }

    /** Descarta uma unidade do espaço: o item cai no chão aos pés do jogador. */
    public ActionResult discard(Player player, int slot, Room room) {
        Item item = player.getInventory().takeOne(slot);
        if (item == null) {
            return ActionResult.EMPTY;
        }
        room.getItems().add(ItemDrop.discarded(player.getCenterX(), player.getCenterY() + 6, item));
        return ActionResult.DONE;
    }

    /** Restaura a recarga da poção gravada na partida salva. */
    public void restorePotionCooldown(double seconds) {
        potionCooldown = Math.max(0, seconds);
    }

    public double getPotionCooldown() {
        return potionCooldown;
    }

    private static double distanceToTile(Player player, int col, int row) {
        double tx = col * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE / 2.0;
        double ty = row * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE / 2.0;
        return Math.hypot(player.getCenterX() - tx, player.getCenterY() - ty);
    }
}
