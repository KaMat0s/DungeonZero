package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemStack;
import dungeonzero.items.BuffPotion;
import dungeonzero.items.Potion;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.ItemSystem;

/**
 * Navegação e ações da tela de inventário (estado INVENTORY, mundo congelado).
 * <p>
 * Seleção: 0–11 são os espaços da grade (4 colunas × 3 linhas); 12, 13 e 14 são os espaços equipados
 * (arma, armadura, acessório), na coluna à esquerda da grade.
 * Enter / Espaço / E: equipar, beber ou desequipar. X: descartar. R: poção rápida. I ou ESC: fechar.
 */
final class InventoryController {

    static final int COLUMNS = 4;
    static final int ROWS = Inventory.SIZE / COLUMNS;
    static final int FIRST_EQUIPMENT = Inventory.SIZE;
    private static final EquipmentSlot[] EQUIPMENT_ORDER = EquipmentSlot.values();

    /** Efeito de uma ação, para o jogo transformar em retorno visual ou eventos. */
    enum Outcome { NONE, CLOSE, EQUIPPED, UNEQUIPPED, DRANK, BUFFED, DISCARDED, REFUSED }

    private final InputHandler input;
    private final ItemSystem items;
    private int selection;
    private BuffPotion lastBuff;
    private String feedback = "";
    private int lastHealed;

    InventoryController(InputHandler input, ItemSystem items) {
        this.input = input;
        this.items = items;
    }

    /** Ao abrir: seleção no primeiro espaço e sem mensagem antiga. */
    void open() {
        selection = 0;
        feedback = "";
    }

    Outcome update(Player player, Room room) {
        if (input.wasPressed(GameAction.INVENTORY) || input.wasPressed(GameAction.PAUSE)) {
            return Outcome.CLOSE;
        }
        navigate();
        if (input.wasPressed(GameAction.CONFIRM) || input.wasPressed(GameAction.ATTACK)
                || input.wasPressed(GameAction.INTERACT)) {
            return primaryAction(player);
        }
        if (input.wasPressed(GameAction.DISCARD)) {
            return discard(player, room);
        }
        if (input.wasPressed(GameAction.USE_POTION)) {
            return drink(player, items.quickPotion(player));
        }
        return Outcome.NONE;
    }

    private void navigate() {
        if (input.wasPressed(GameAction.MOVE_LEFT)) {
            move(-1, 0);
        } else if (input.wasPressed(GameAction.MOVE_RIGHT)) {
            move(1, 0);
        } else if (input.wasPressed(GameAction.MOVE_UP)) {
            move(0, -1);
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            move(0, 1);
        }
    }

    /** Move a seleção na grade; a coluna de equipamentos fica à esquerda da coluna 0. */
    void move(int dx, int dy) {
        if (isEquipmentSelected()) {
            int row = selection - FIRST_EQUIPMENT;
            if (dx > 0) {
                selection = row * COLUMNS;
            } else if (dy != 0) {
                selection = FIRST_EQUIPMENT + Math.floorMod(row + dy, EQUIPMENT_ORDER.length);
            }
            return;
        }
        int col = selection % COLUMNS;
        int row = selection / COLUMNS;
        if (dx < 0 && col == 0) {
            selection = FIRST_EQUIPMENT + Math.min(row, EQUIPMENT_ORDER.length - 1);
            return;
        }
        col = Math.floorMod(col + dx, COLUMNS);
        row = Math.floorMod(row + dy, ROWS);
        selection = row * COLUMNS + col;
    }

    private Outcome primaryAction(Player player) {
        if (isEquipmentSelected()) {
            EquipmentSlot slot = getSelectedEquipmentSlot();
            Equipment current = player.getInventory().getEquipped(slot);
            return switch (items.unequip(player, slot)) {
                case DONE -> say(Outcome.UNEQUIPPED, "Guardado no inventário: " + current.getName() + ".");
                case INVENTORY_FULL -> say(Outcome.REFUSED, "Inventário cheio: libere um espaço para desequipar.");
                default -> say(Outcome.REFUSED, "Nenhum item equipado em " + slot.getDisplayName().toLowerCase() + ".");
            };
        }
        ItemStack stack = player.getInventory().get(selection);
        if (stack == null) {
            return say(Outcome.REFUSED, "Espaço vazio.");
        }
        Item item = stack.getItem();
        if (item instanceof Potion) {
            return drink(player, items.usePotion(player, selection));
        }
        if (item instanceof BuffPotion) {
            ItemSystem.BuffUse use = items.useBuffPotion(player, selection);
            lastBuff = use.potion();
            return switch (use.result()) {
                case APPLIED -> say(Outcome.BUFFED, use.potion().getName() + ": "
                        + use.potion().getBuff().getShortDescription() + " por "
                        + Math.round(use.potion().getDurationSeconds()) + " s.");
                case RENEWED -> say(Outcome.BUFFED, use.potion().getName() + ": efeito renovado ("
                        + Math.round(use.potion().getDurationSeconds()) + " s).");
                case COOLDOWN -> say(Outcome.REFUSED, "Espere um instante antes de beber outra poção.");
                case NO_POTION -> say(Outcome.REFUSED, "Nenhuma poção neste espaço.");
                case DEAD -> Outcome.NONE;
            };
        }
        Equipment previous = player.getInventory().getEquipped(((Equipment) item).getSlot());
        items.equip(player, selection);
        return say(Outcome.EQUIPPED, "Equipado: " + item.getName()
                + (previous == null ? "." : " (" + previous.getName() + " voltou para a mochila)."));
    }

    /** Última poção de efeito bebida (para os efeitos visuais). */
    BuffPotion getLastBuff() {
        return lastBuff;
    }

    private Outcome drink(Player player, ItemSystem.PotionUse use) {
        lastHealed = use.healed();
        return switch (use.result()) {
            case HEALED -> say(Outcome.DRANK, use.potion().getName() + ": +" + use.healed() + " de vida.");
            case FULL_HP -> say(Outcome.REFUSED, "A vida já está cheia. A poção foi guardada.");
            case COOLDOWN -> say(Outcome.REFUSED, "Espere um instante antes de beber outra poção.");
            case NO_POTION -> say(Outcome.REFUSED, "Nenhuma poção no inventário.");
            case DEAD -> Outcome.NONE;
        };
    }

    private Outcome discard(Player player, Room room) {
        if (isEquipmentSelected()) {
            return say(Outcome.REFUSED, "Desequipe o item antes de descartá-lo.");
        }
        ItemStack stack = player.getInventory().get(selection);
        if (stack == null) {
            return say(Outcome.REFUSED, "Espaço vazio.");
        }
        String name = stack.getItem().getName();
        items.discard(player, selection, room);
        return say(Outcome.DISCARDED, "Largado no chão: " + name + ".");
    }

    private Outcome say(Outcome outcome, String text) {
        feedback = text;
        return outcome;
    }

    boolean isEquipmentSelected() {
        return selection >= FIRST_EQUIPMENT;
    }

    EquipmentSlot getSelectedEquipmentSlot() {
        return isEquipmentSelected() ? EQUIPMENT_ORDER[selection - FIRST_EQUIPMENT] : null;
    }

    int getSelection() {
        return selection;
    }

    void setSelection(int selection) {
        if (selection < 0 || selection >= FIRST_EQUIPMENT + EQUIPMENT_ORDER.length) {
            throw new IllegalArgumentException("Seleção inválida: " + selection);
        }
        this.selection = selection;
    }

    String getFeedback() {
        return feedback;
    }

    int getLastHealed() {
        return lastHealed;
    }
}
