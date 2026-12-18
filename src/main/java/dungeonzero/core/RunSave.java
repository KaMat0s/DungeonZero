package dungeonzero.core;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerBuffs;
import dungeonzero.items.BuffType;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Weapon;
import dungeonzero.items.Wallet;
import dungeonzero.shop.TradeStatistics;
import dungeonzero.systems.LevelUpSystem;
import dungeonzero.systems.Upgrade;
import dungeonzero.utils.GameConfig;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;

/**
 * Ponto de salvamento da partida, gravado no começo de cada andar (arquivo {@code run.properties}, na mesma pasta
 * das opções). Fechar o jogo não perde a partida: "Continuar" no menu volta ao começo do andar em que ela estava,
 * com o personagem como estava ao chegar nele (vida, nível, melhorias, itens, forja, ouro, Tecelagem, efeitos e
 * corrupção).
 * <p>
 * O andar é o mesmo: guarda-se o estado do sorteador da masmorra de antes da geração do andar, e a geração é
 * refeita igual. Por ser no começo do andar, sair e voltar não repete salas para ganhar ouro ou experiência. A
 * memória coletiva da IA não é gravada (recomeça ao carregar).
 * <p>
 * Formato de texto (chave=valor). Sorteadores e estatísticas vão serializados em Base64, lidos com um filtro que
 * só aceita as classes esperadas.
 */
final class RunSave {

    static final int FORMAT = 1;
    static final String FILE_NAME = "run.properties";

    private static final String FILTER = "java.util.Random;java.util.EnumMap;java.util.LinkedHashMap;"
            + "java.util.HashMap;java.lang.Integer;java.lang.Number;java.lang.Enum;"
            + "dungeonzero.combat.CombatStatistics;dungeonzero.combat.ResonanceType;"
            + "dungeonzero.combat.ResonanceCombination;dungeonzero.combat.ResonanceModifier;"
            + "dungeonzero.shop.TradeStatistics;dungeonzero.shop.MerchantId;maxdepth=12;maxrefs=4000;!*";

    private RunSave() {
    }

    /** Dados da partida no começo do andar. */
    record Snapshot(long seed, int floor, String dungeonRandom, int luckStreak, int luckProtected,
                    Random progressRandom, Player player, CombatStatistics statistics, TradeStatistics trade,
                    ResonanceLoadout loadout, double playTimeSeconds, int sanctuaryVisits) {
    }

    static Properties capture(Snapshot s) {
        Properties p = new Properties();
        p.setProperty("format", String.valueOf(FORMAT));
        p.setProperty("version", GameConfig.VERSION);
        p.setProperty("seed", String.valueOf(s.seed()));
        p.setProperty("floor", String.valueOf(s.floor()));
        p.setProperty("rng.dungeon", s.dungeonRandom());
        p.setProperty("rng.progress", encode(s.progressRandom()));
        p.setProperty("luck", s.luckStreak() + ";" + s.luckProtected());
        p.setProperty("playTime", String.valueOf(s.playTimeSeconds()));
        p.setProperty("sanctuaryVisits", String.valueOf(s.sanctuaryVisits()));
        p.setProperty("stats.combat", encode(s.statistics()));
        p.setProperty("stats.trade", encode(s.trade()));

        Player player = s.player();
        p.setProperty("player.hp", String.valueOf(player.getHp()));
        p.setProperty("player.damageTaken", String.valueOf(player.getDamageTaken()));
        p.setProperty("player.level", String.valueOf(player.getProgress().getLevel()));
        p.setProperty("player.xp", String.valueOf(player.getProgress().getXp()));
        p.setProperty("player.totalXp", String.valueOf(player.getProgress().getTotalXp()));
        p.setProperty("player.pendingLevels", String.valueOf(player.getProgress().getPendingLevelUps()));
        p.setProperty("player.upgrades", joinMap(player.getProgress().getUpgradeStacks()));
        p.setProperty("player.corruption", String.valueOf(player.getCorruption().getValue()));
        Wallet w = player.getWallet();
        p.setProperty("wallet", w.getAvailable() + ";" + w.getCollected() + ";" + w.getSalesIncome() + ";"
                + w.getSpent());
        Inventory inv = player.getInventory();
        for (int i = 0; i < Inventory.SIZE; i++) {
            ItemStack stack = inv.get(i);
            if (stack != null) {
                p.setProperty("inv." + i, stack.getItem().getId() + ";" + stack.getCount() + ";"
                        + upgradeOf(stack.getItem()));
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Equipment e = inv.getEquipped(slot);
            if (e != null) {
                p.setProperty("equip." + slot.name(), e.getId() + ";" + upgradeOf(e));
            }
        }
        for (Map.Entry<BuffType, PlayerBuffs.Active> b : player.getBuffs().getActive().entrySet()) {
            p.setProperty("buff." + b.getKey().name(), b.getValue().getRemaining() + ";" + b.getValue().getDuration());
        }
        ResonanceLoadout l = s.loadout();
        p.setProperty("weave.modifiers", joinNames(l.getOwnedModifiers()));
        p.setProperty("weave.enchantments", joinNames(l.getOwnedEnchantments()));
        p.setProperty("weave.equipped", joinNames(l.getEquippedModifiers()));
        p.setProperty("weave.enchantment", l.getEnchantment() == null ? "" : l.getEnchantment().name());
        return p;
    }

    /** Recoloca no personagem recém-criado o que foi gravado (itens, progresso, melhorias, carteira…). */
    static void restorePlayer(Properties p, Player player, LevelUpSystem levelUps) {
        Map<String, Integer> stacks = parseMap(p.getProperty("player.upgrades", ""));
        player.getProgress().restore(integer(p, "player.level"), integer(p, "player.xp"),
                Long.parseLong(required(p, "player.totalXp")), integer(p, "player.pendingLevels"), stacks);
        for (Upgrade u : levelUps.getCatalog()) {
            int count = stacks.getOrDefault(u.id(), 0);
            if (count > 0) {
                player.getAttributes().addLevelBonus(u.attribute(), u.flat() * count, u.percent() * count);
            }
        }
        Inventory inv = player.getInventory();
        inv.clear();
        for (int i = 0; i < Inventory.SIZE; i++) {
            String v = p.getProperty("inv." + i);
            if (v != null) {
                String[] f = v.split(";");
                Item item = withUpgrade(ItemCatalog.create(f[0]), Integer.parseInt(f[2]));
                inv.restoreSlot(i, item, Integer.parseInt(f[1]));
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            String v = p.getProperty("equip." + slot.name());
            if (v != null) {
                String[] f = v.split(";");
                inv.forceEquip((Equipment) withUpgrade(ItemCatalog.equipment(f[0]), Integer.parseInt(f[1])));
            }
        }
        String[] w = required(p, "wallet").split(";");
        player.getWallet().restore(Integer.parseInt(w[0]), Integer.parseInt(w[1]), Integer.parseInt(w[2]),
                Integer.parseInt(w[3]));
        player.getBuffs().clear();
        for (BuffType type : BuffType.values()) {
            String v = p.getProperty("buff." + type.name());
            if (v != null) {
                String[] f = v.split(";");
                player.getBuffs().restore(type, Double.parseDouble(f[0]), Double.parseDouble(f[1]));
            }
        }
        player.getCorruption().restore(Double.parseDouble(p.getProperty("player.corruption", "0")));
        player.onEquipmentChanged();
        player.restoreHealth(integer(p, "player.hp"), Long.parseLong(p.getProperty("player.damageTaken", "0")));
    }

    static void restoreLoadout(Properties p, ResonanceLoadout loadout) {
        List<ResonanceModifier> owned = parseEnums(p.getProperty("weave.modifiers", ""), ResonanceModifier.class);
        List<ResonanceEnchantment> enchants = parseEnums(p.getProperty("weave.enchantments", ""),
                ResonanceEnchantment.class);
        List<ResonanceModifier> equipped = parseEnums(p.getProperty("weave.equipped", ""), ResonanceModifier.class);
        String active = p.getProperty("weave.enchantment", "");
        loadout.restore(owned, enchants, equipped, active.isEmpty() ? null : ResonanceEnchantment.valueOf(active));
    }

    // ---------- arquivo ----------

    /** Grava de forma atômica (arquivo temporário e troca), para um desligamento no meio não corromper o salvo. */
    static boolean write(Path file, Properties p) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                p.store(out, "Dungeon Zero - partida salva (comeco do andar)");
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicNotSupported) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    /** @return as propriedades gravadas, ou null se não houver arquivo legível no formato atual */
    static Properties read(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            return null;
        }
        return String.valueOf(FORMAT).equals(p.getProperty("format")) ? p : null;
    }

    static void delete(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException | SecurityException ignored) {
            // Sem permissão: o próximo ponto de salvamento sobrescreve o arquivo.
        }
    }

    // ---------- serialização dos sorteadores e estatísticas ----------

    static String encode(Serializable value) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(value);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao gravar " + value.getClass().getSimpleName(), e);
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    static <T> T decode(String text, Class<T> type) {
        if (text == null) {
            throw new IllegalArgumentException("Campo ausente: " + type.getSimpleName());
        }
        byte[] data = Base64.getDecoder().decode(text);
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(data))) {
            in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTER));
            return type.cast(in.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new IllegalArgumentException("Dados inválidos: " + type.getSimpleName(), e);
        }
    }

    // ---------- utilidades ----------

    private static int upgradeOf(Item item) {
        return item instanceof Weapon weapon ? weapon.getUpgradeLevel() : 0;
    }

    private static Item withUpgrade(Item item, int level) {
        if (item instanceof Weapon weapon && level > 0) {
            weapon.restoreUpgradeLevel(level);
        }
        return item;
    }

    private static String required(Properties p, String key) {
        String v = p.getProperty(key);
        if (v == null) {
            throw new IllegalArgumentException("Campo ausente: " + key);
        }
        return v;
    }

    private static int integer(Properties p, String key) {
        return Integer.parseInt(required(p, key));
    }

    private static String joinMap(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder();
        map.forEach((k, v) -> sb.append(sb.length() == 0 ? "" : ",").append(k).append(':').append(v));
        return sb.toString();
    }

    private static Map<String, Integer> parseMap(String text) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) {
                String[] kv = part.split(":");
                out.put(kv[0], Integer.parseInt(kv[1]));
            }
        }
        return out;
    }

    private static String joinNames(Iterable<? extends Enum<?>> values) {
        StringBuilder sb = new StringBuilder();
        for (Enum<?> e : values) {
            sb.append(sb.length() == 0 ? "" : ",").append(e.name());
        }
        return sb.toString();
    }

    private static <E extends Enum<E>> List<E> parseEnums(String text, Class<E> type) {
        List<E> out = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) {
                out.add(Enum.valueOf(type, part.trim()));
            }
        }
        return out;
    }
}
