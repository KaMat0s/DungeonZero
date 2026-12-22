package dungeonzero.core;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.dungeon.DecisionEvent;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Potion;
import dungeonzero.shop.PriceCalculator;
import dungeonzero.utils.GameConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Executa os eventos de decisão da Fundição: escolha no pedestal, efeito na próxima sala, desafios (provas) e riscos
 * temporários. Todo o estado fica aqui e entra no salvamento (e no checkpoint) por {@link #capture}/{@link #restore}.
 * Nada roda em thread ou timer próprio: as mudanças acontecem ao escolher, ao entrar e ao limpar uma sala.
 */
final class DecisionEventSystem {

    /** Reação do jogo a um passo do evento (mensagens para o jogador). */
    record Outcome(boolean consumed, String message) {
    }

    private static final double REACH = 44;

    private DecisionEvent.Effect pendingNext;
    private DecisionEvent.Effect trial;
    private int trialGoal;
    private int trialBaseline;
    private String trialItem;
    private boolean trialActive;
    private DecisionEvent.Effect risk;
    private int riskRooms;
    private int chosenCount;
    private int trialsWon;

    void reset() {
        pendingNext = null;
        trial = null;
        trialActive = false;
        trialItem = null;
        risk = null;
        riskRooms = 0;
    }

    /** Opção cujo pedestal está ao alcance, ou -1. */
    static int optionInReach(Room room, Player player) {
        DecisionEvent e = room.getEvent();
        if (e == null || e.isChosen()) {
            return -1;
        }
        int t = GameConfig.TILE_SIZE;
        int best = -1;
        double bestD = REACH;
        for (int i = 0; i < e.getOptions().size(); i++) {
            DecisionEvent.Option o = e.getOptions().get(i);
            double d = Math.hypot(o.pedestal().x * t + t / 2.0 - player.getCenterX(),
                    o.pedestal().y * t + t / 2.0 - player.getCenterY());
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    /** Texto do pedestal ao alcance (condições e recompensa por extenso). */
    static String hint(Room room, Player player) {
        int i = optionInReach(room, player);
        if (i < 0) {
            return null;
        }
        DecisionEvent.Option o = room.getEvent().getOptions().get(i);
        return "[E] " + o.title() + " — " + o.terms();
    }

    /** Escolhe a opção ao alcance. Custos que o jogador não pode pagar não consomem o evento. */
    Outcome choose(Room room, Player player, CombatStatistics stats) {
        int i = optionInReach(room, player);
        if (i < 0) {
            return new Outcome(false, null);
        }
        DecisionEvent event = room.getEvent();
        DecisionEvent.Option o = event.getOptions().get(i);
        Inventory inv = player.getInventory();
        String msg;
        switch (o.effect()) {
            case NEXT_EXPOSED, NEXT_SLOW, NEXT_STABLE -> {
                pendingNext = o.effect();
                msg = "Relé afinado: " + o.terms();
            }
            case GOLD_FOR_ITEM -> {
                if (!player.getWallet().spend(o.amount())) {
                    return new Outcome(false, "Ouro insuficiente: a troca pede " + o.amount() + ".");
                }
                drop(room, player, ItemCatalog.create(o.itemId()));
                msg = "Troca feita: " + ItemCatalog.create(o.itemId()).getName() + ".";
            }
            case POTIONS_FOR_ELIXIRS -> {
                List<Integer> slots = potionSlots(inv);
                int have = 0;
                for (int s : slots) {
                    have += inv.get(s).getCount();
                }
                if (have < o.amount()) {
                    return new Outcome(false, "São necessárias " + o.amount() + " poções de cura.");
                }
                int left = o.amount();
                for (int s : slots) {
                    while (left > 0 && !inv.isEmpty(s)) {
                        inv.takeOne(s);
                        left--;
                    }
                }
                drop(room, player, ItemCatalog.create(ItemCatalog.ELIXIR_VITAL));
                drop(room, player, ItemCatalog.create(ItemCatalog.ELIXIR_RESONANCE));
                msg = "Troca feita: Elixir Vital e Elixir de Ressonância.";
            }
            case GEAR_FOR_GOLD -> {
                int slot = bestStoredGear(inv);
                if (slot < 0) {
                    return new Outcome(false, "Nenhum equipamento guardado na mochila para trocar.");
                }
                Item gear = inv.takeOne(slot);
                int gold = PriceCalculator.resalePrice(gear) * 2;
                player.getWallet().receiveSale(gold);
                msg = "Troca feita: " + gear.getName() + " por " + gold + " de ouro.";
            }
            case TRIAL_BLOCKS, TRIAL_DODGES, TRIAL_BREAKS, TRIAL_COMBOS -> {
                trial = o.effect();
                trialGoal = o.amount();
                trialItem = o.itemId();
                trialActive = false;
                msg = "Prova aceita: " + o.terms();
            }
            case TREASURE_FURY, TREASURE_LOCK -> {
                drop(room, player, ItemCatalog.create(o.itemId()));
                risk = o.effect();
                riskRooms = o.amount();
                msg = "Tesouro tomado. " + o.terms().substring(o.terms().indexOf("Risco"));
            }
            case SAFE_GOLD -> {
                player.addGold(o.amount());
                msg = "+" + o.amount() + " de ouro.";
            }
            default -> msg = "";
        }
        event.choose(i);
        chosenCount++;
        return new Outcome(true, msg);
    }

    private static List<Integer> potionSlots(Inventory inv) {
        List<Integer> out = new ArrayList<>();
        for (int s = 0; s < Inventory.SIZE; s++) {
            ItemStack st = inv.get(s);
            if (st != null && st.getItem() instanceof Potion) {
                out.add(s);
            }
        }
        return out;
    }

    /** Equipamento guardado (não equipado) de maior valor, ou -1. */
    private static int bestStoredGear(Inventory inv) {
        int best = -1;
        int value = -1;
        for (int s = 0; s < Inventory.SIZE; s++) {
            ItemStack st = inv.get(s);
            if (st != null && st.getItem() instanceof Equipment eq && !isEquipped(inv, eq)
                    && eq.getBasePrice() > value) {
                value = eq.getBasePrice();
                best = s;
            }
        }
        return best;
    }

    private static boolean isEquipped(Inventory inv, Equipment eq) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (inv.getEquipped(slot) == eq) {
                return true;
            }
        }
        return false;
    }

    private static void drop(Room room, Player player, Item item) {
        room.getItems().add(new ItemDrop(player.getCenterX() + 14, player.getCenterY() + 6, item));
    }

    /**
     * Entrada numa sala de combate ainda fechada: aplica o efeito pendente do relé, começa a prova e o risco.
     *
     * @return mensagens para o jogador
     */
    List<String> onCombatRoomEntered(Room room, CombatStatistics stats) {
        List<String> out = new ArrayList<>();
        ResonanceCircuit c = room.getCircuit();
        if (pendingNext == DecisionEvent.Effect.NEXT_EXPOSED) {
            for (Enemy e : room.getEnemies()) {
                e.exposePosture(DecisionEvent.EXPOSED_SECONDS);
            }
            out.add("Frequência ofensiva: guardas abertas por " + (int) DecisionEvent.EXPOSED_SECONDS + " s!");
            pendingNext = null;
        } else if (pendingNext != null && c != null) {
            if (pendingNext == DecisionEvent.Effect.NEXT_SLOW) {
                c.setCadenceTimer(Math.max(c.getCadenceTimer(), DecisionEvent.SLOW_SECONDS));
                out.add("Frequência de esquiva: máquinas a meia velocidade.");
            } else {
                c.setStabilizedTimer(Math.max(c.getStabilizedTimer(), DecisionEvent.STABLE_SECONDS));
                out.add("Frequência defensiva: máquinas paradas.");
            }
            pendingNext = null;
        }
        if (trial != null && !trialActive) {
            trialActive = true;
            trialBaseline = counter(stats, trial);
            out.add("Prova de domínio: " + goalText());
        }
        if (risk != null && riskRooms > 0) {
            if (risk == DecisionEvent.Effect.TREASURE_FURY) {
                for (Enemy e : room.getEnemies()) {
                    e.setOutgoingMultiplier(DecisionEvent.RISK_DAMAGE);
                }
                out.add("Risco do tesouro: inimigos +25% de dano (" + riskRooms + " sala(s)).");
            } else if (c != null) {
                c.setLockTimer(Math.max(c.getLockTimer(), 20));
                c.setFastTimer(Math.max(c.getFastTimer(), 20));
                out.add("Risco do tesouro: relés travados e máquinas aceleradas (" + riskRooms + " sala(s)).");
            } else {
                out.add("Risco do tesouro: esta sala não tem máquinas (" + riskRooms + " sala(s)).");
            }
        }
        return out;
    }

    /** Sala de combate limpa: conclui a prova (recompensa se cumprida) e desconta o risco. */
    List<String> onCombatRoomCleared(Room room, Player player, CombatStatistics stats) {
        List<String> out = new ArrayList<>();
        if (trial != null && trialActive) {
            int done = counter(stats, trial) - trialBaseline;
            if (done >= trialGoal) {
                drop(room, player, ItemCatalog.create(trialItem));
                player.addGold(DecisionEvent.TRIAL_GOLD);
                trialsWon++;
                out.add("Prova cumprida (" + done + "/" + trialGoal + ")! Recompensa ao seu lado.");
            } else {
                out.add("Prova não cumprida (" + done + "/" + trialGoal + "). Nada foi perdido.");
            }
            trial = null;
            trialActive = false;
            trialItem = null;
        }
        if (risk != null && riskRooms > 0) {
            riskRooms--;
            if (riskRooms == 0) {
                risk = null;
                out.add("O risco do tesouro passou.");
            }
        }
        return out;
    }

    private static int counter(CombatStatistics s, DecisionEvent.Effect e) {
        return switch (e) {
            case TRIAL_BLOCKS -> s.getBlockedAttacks();
            case TRIAL_DODGES -> s.getPerfectDodges();
            case TRIAL_BREAKS -> s.getPostureBreaks();
            default -> s.getCombinations();
        };
    }

    private String goalText() {
        return switch (trial) {
            case TRIAL_BLOCKS -> "bloqueie " + trialGoal + " golpes nesta sala";
            case TRIAL_DODGES -> trialGoal + " esquivas perfeitas nesta sala";
            case TRIAL_BREAKS -> "quebre " + trialGoal + " posturas nesta sala";
            default -> trialGoal + " combinações de ressonância nesta sala";
        };
    }

    /** Linha de estado para o HUD (efeito pendente, prova ou risco), ou null. */
    String statusLine(CombatStatistics stats) {
        if (trial != null) {
            int done = trialActive ? counter(stats, trial) - trialBaseline : 0;
            return "Prova: " + goalText().replace(" nesta sala", "") + (trialActive ? " (" + done + "/" + trialGoal + ")"
                    : " — na próxima sala");
        }
        if (risk != null) {
            return (risk == DecisionEvent.Effect.TREASURE_FURY ? "Risco: inimigos +25% de dano"
                    : "Risco: relés travados") + " (" + riskRooms + " sala(s))";
        }
        if (pendingNext != null) {
            return switch (pendingNext) {
                case NEXT_EXPOSED -> "Próxima sala: guardas abertas";
                case NEXT_SLOW -> "Próxima sala com máquinas: meia velocidade";
                default -> "Próxima sala com máquinas: paradas";
            };
        }
        return null;
    }

    void capture(Properties p) {
        p.setProperty("event.state", (pendingNext == null ? "-" : pendingNext.name()) + ";"
                + (trial == null ? "-" : trial.name()) + ";" + trialGoal + ";" + trialBaseline + ";"
                + (trialItem == null ? "-" : trialItem) + ";" + (trialActive ? 1 : 0) + ";"
                + (risk == null ? "-" : risk.name()) + ";" + riskRooms + ";" + chosenCount + ";" + trialsWon);
    }

    void restore(Properties p) {
        reset();
        String raw = p.getProperty("event.state");
        if (raw == null) {
            return;
        }
        String[] f = raw.split(";");
        try {
            pendingNext = "-".equals(f[0]) ? null : DecisionEvent.Effect.valueOf(f[0]);
            trial = "-".equals(f[1]) ? null : DecisionEvent.Effect.valueOf(f[1]);
            trialGoal = Integer.parseInt(f[2]);
            trialBaseline = Integer.parseInt(f[3]);
            trialItem = "-".equals(f[4]) ? null : f[4];
            trialActive = "1".equals(f[5]);
            risk = "-".equals(f[6]) ? null : DecisionEvent.Effect.valueOf(f[6]);
            riskRooms = Integer.parseInt(f[7]);
            chosenCount = Integer.parseInt(f[8]);
            trialsWon = Integer.parseInt(f[9]);
        } catch (RuntimeException e) {
            reset();
        }
    }

    int getChosenCount() {
        return chosenCount;
    }

    int getTrialsWon() {
        return trialsWon;
    }

    boolean hasRisk() {
        return risk != null && riskRooms > 0;
    }
}
