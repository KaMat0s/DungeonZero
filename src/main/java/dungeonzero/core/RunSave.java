package dungeonzero.core;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerBuffs;
import dungeonzero.items.BuffType;
import dungeonzero.items.Chest;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Weapon;
import dungeonzero.items.Wallet;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopInventory;
import dungeonzero.shop.ShopSystem;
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
 * Partida salva (arquivo {@code run.properties}, na mesma pasta das opções). Gravada automaticamente a cada
 * {@link GameManager#AUTOSAVE_SECONDS} s de jogo, ao limpar uma sala, ao pausar, ao descer de andar e ao fechar o
 * jogo. "Continuar" no menu volta ao ponto exato: mesma sala e posição, com vida, nível, melhorias, itens, forja,
 * ouro, Tecelagem, efeitos e corrupção.
 * <p>
 * O andar é refeito igual (estado do sorteador da masmorra de antes da geração) e, sobre ele, aplicam-se as
 * mudanças gravadas: salas visitadas e limpas, inimigos derrotados ou feridos (vida e posição), baús abertos, fonte
 * usada, itens e moedas no chão e estoque das lojas. Sorteadores continuam do ponto em que estavam. A memória da IA
 * sobre o estilo do jogador não é gravada (recomeça ao carregar).
 * <p>
 * Formato de texto (chave=valor). Sorteadores e estatísticas vão serializados em Base64, lidos com um filtro que
 * só aceita as classes esperadas.
 */
final class RunSave {

    static final int FORMAT = 3;
    /** Formato antigo (1.0.3: só o começo do andar) continua sendo lido. */
    static final int OLDEST_FORMAT = 1;
    static final String FILE_NAME = "run.properties";

    private static final String FILTER = "java.util.Random;java.util.EnumMap;java.util.LinkedHashMap;"
            + "java.util.HashMap;java.util.Map$Entry;java.lang.Integer;java.lang.Number;java.lang.Enum;"
            + "dungeonzero.combat.CombatStatistics;dungeonzero.combat.ResonanceType;"
            + "dungeonzero.combat.ResonanceCombination;dungeonzero.combat.ResonanceModifier;"
            + "dungeonzero.items.WeaponAbility;dungeonzero.combat.ResonanceForm;"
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
        p.setProperty("savedAt", String.valueOf(System.currentTimeMillis()));
        p.setProperty("seed", String.valueOf(s.seed()));
        p.setProperty("floor", String.valueOf(s.floor()));
        p.setProperty("rng.dungeon", s.dungeonRandom());
        p.setProperty("rng.progress", encode(s.progressRandom()));
        p.setProperty("luck", s.luckStreak() + ";" + s.luckProtected());
        p.setProperty("playTime", String.valueOf(s.playTimeSeconds()));
        p.setProperty("sanctuaryVisits", String.valueOf(s.sanctuaryVisits()));
        // Estatísticas como texto (estado lógico), sem serialização de objetos.
        dungeonzero.utils.FieldState.export(s.statistics(), "cs.", p);
        dungeonzero.utils.FieldState.export(s.trade(), "ts.", p);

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
        p.setProperty("wallet.forgeCredit", String.valueOf(w.getForgeCredit()));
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
        player.getWallet().restoreForgeCredit(Integer.parseInt(p.getProperty("wallet.forgeCredit", "0")));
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

    // ---------- estado do andar (o que mudou desde a geração) ----------

    /**
     * Grava o andar atual: sala e posição do jogador, sorteadores no ponto atual e, por sala, visitada/limpa,
     * inimigos gerados que continuam vivos (vida e posição), baús abertos, fonte usada, itens e moedas no chão; e o
     * estoque das lojas já abertas neste andar.
     *
     * @param generated inimigos de cada sala logo depois da geração (mesma ordem de {@code floor.getRooms()})
     */
    static void captureFloor(Properties p, Floor floor, Room current, List<List<Enemy>> generated,
                             double playerX, double playerY, String currentRandom, int luckStreak, int luckProtected,
                             ShopSystem shops, int floorNumber) {
        List<Room> rooms = floor.getRooms();
        p.setProperty("rng.current", currentRandom);
        p.setProperty("luck.current", luckStreak + ";" + luckProtected);
        p.setProperty("room.current", String.valueOf(rooms.indexOf(current)));
        p.setProperty("player.x", String.valueOf(playerX));
        p.setProperty("player.y", String.valueOf(playerY));
        p.setProperty("rooms", String.valueOf(rooms.size()));
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            String key = "room." + i;
            p.setProperty(key, (room.isVisited() ? "1" : "0") + ";" + (room.isCleared() ? "1" : "0"));
            StringBuilder alive = new StringBuilder();
            List<Enemy> original = i < generated.size() ? generated.get(i) : List.of();
            for (int j = 0; j < original.size(); j++) {
                Enemy e = original.get(j);
                if (e.isAlive() && containsSame(room.getEnemies(), e)) {
                    alive.append(alive.length() == 0 ? "" : ",").append(j).append(':').append(e.getHp())
                            .append(':').append(e.getX()).append(':').append(e.getY());
                }
            }
            p.setProperty(key + ".enemies", alive.toString());
            StringBuilder chests = new StringBuilder();
            for (Chest chest : room.getChests()) {
                chests.append(chest.isOpened() ? '1' : '0');
            }
            p.setProperty(key + ".chests", chests.toString());
            if (!room.getSeals().isEmpty()) {
                StringBuilder seals = new StringBuilder();
                for (dungeonzero.dungeon.CryptSeal seal : room.getSeals()) {
                    seals.append(seal.isUsed() ? '1' : '0');
                }
                p.setProperty(key + ".seals", seals.toString());
            }
            if (room.getFountain() != null) {
                p.setProperty(key + ".fountain", room.getFountain().isUsed() ? "1" : "0");
            }
            if (room.getEvent() != null) {
                p.setProperty(key + ".event", String.valueOf(room.getEvent().getChosen()));
            }
            StringBuilder drops = new StringBuilder();
            for (ItemDrop drop : room.getItems()) {
                if (!drop.isCollected()) {
                    drops.append(drops.length() == 0 ? "" : ",").append(drop.getItem().getId()).append(':')
                            .append(upgradeOf(drop.getItem())).append(':').append(drop.getCenterX()).append(':')
                            .append(drop.getCenterY());
                }
            }
            p.setProperty(key + ".items", drops.toString());
            StringBuilder coins = new StringBuilder();
            for (GoldCoin coin : room.getCoins()) {
                if (!coin.isCollected()) {
                    coins.append(coins.length() == 0 ? "" : ",").append(coin.getAmount()).append(':')
                            .append(coin.getCenterX()).append(':').append(coin.getCenterY());
                }
            }
            p.setProperty(key + ".coins", coins.toString());
        }
        for (MerchantId merchant : MerchantId.values()) {
            ShopInventory stock = shops.peekStock(merchant, floorNumber);
            if (stock != null) {
                StringBuilder counts = new StringBuilder();
                for (int k = 0; k < stock.size(); k++) {
                    counts.append(k == 0 ? "" : ",").append(stock.get(k).getStock());
                }
                p.setProperty("shop." + merchant.name(), counts.toString());
            }
        }
    }

    /** Verdadeiro se a partida salva traz o estado do andar (formato 2); o formato 1 só tem o começo do andar. */
    static boolean hasFloorState(Properties p) {
        return p.getProperty("room.current") != null;
    }

    /**
     * Aplica sobre o andar recém-gerado (igual ao original) as mudanças gravadas. Inimigos que surgiram durante a
     * luta (cristais, invocados) não são recriados.
     *
     * @return a sala em que o jogador estava
     */
    static Room restoreFloor(Properties p, Floor floor, List<List<Enemy>> generated, ShopSystem shops,
                             int floorNumber) {
        List<Room> rooms = floor.getRooms();
        if (Integer.parseInt(required(p, "rooms")) != rooms.size()) {
            throw new IllegalArgumentException("O andar gerado não confere com o salvo");
        }
        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            String key = "room." + i;
            String[] flags = required(p, key).split(";");
            if ("1".equals(flags[0])) {
                room.markVisited();
            }
            List<Enemy> original = i < generated.size() ? generated.get(i) : List.of();
            Map<Integer, String[]> alive = new LinkedHashMap<>();
            for (String part : p.getProperty(key + ".enemies", "").split(",")) {
                if (!part.isBlank()) {
                    String[] f = part.split(":");
                    alive.put(Integer.parseInt(f[0]), f);
                }
            }
            for (int j = 0; j < original.size(); j++) {
                Enemy e = original.get(j);
                String[] f = alive.get(j);
                if (f == null) {
                    removeSame(room.getEnemies(), e);
                } else {
                    e.restoreHp(Integer.parseInt(f[1]));
                    e.setPosition(Double.parseDouble(f[2]), Double.parseDouble(f[3]));
                }
            }
            if ("1".equals(flags[1])) {
                room.updateClearedState();
            }
            String chests = p.getProperty(key + ".chests", "");
            for (int c = 0; c < room.getChests().size() && c < chests.length(); c++) {
                if (chests.charAt(c) == '1') {
                    Chest chest = room.getChests().get(c);
                    chest.open();
                    chest.takeGold();
                }
            }
            if ("1".equals(p.getProperty(key + ".fountain")) && room.getFountain() != null) {
                room.getFountain().markUsed();
            }
            String seals = p.getProperty(key + ".seals", "");
            for (int si = 0; si < room.getSeals().size() && si < seals.length(); si++) {
                room.getSeals().get(si).restoreUsed(seals.charAt(si) == '1');
            }
            if (room.getEvent() != null) {
                room.getEvent().choose(Integer.parseInt(p.getProperty(key + ".event", "-1")));
            }
            room.getItems().clear();
            for (String part : p.getProperty(key + ".items", "").split(",")) {
                if (!part.isBlank()) {
                    String[] f = part.split(":");
                    Item item = withUpgrade(ItemCatalog.create(f[0]), Integer.parseInt(f[1]));
                    room.getItems().add(new ItemDrop(Double.parseDouble(f[2]), Double.parseDouble(f[3]), item));
                }
            }
            room.getCoins().clear();
            for (String part : p.getProperty(key + ".coins", "").split(",")) {
                if (!part.isBlank()) {
                    String[] f = part.split(":");
                    room.getCoins().add(new GoldCoin(Double.parseDouble(f[1]), Double.parseDouble(f[2]),
                            Integer.parseInt(f[0])));
                }
            }
        }
        for (MerchantId merchant : MerchantId.values()) {
            String counts = p.getProperty("shop." + merchant.name());
            if (counts != null) {
                ShopInventory stock = shops.stockFor(merchant, floorNumber);
                String[] f = counts.split(",");
                for (int k = 0; k < stock.size() && k < f.length; k++) {
                    stock.get(k).restoreStock(Integer.parseInt(f[k]));
                }
            }
        }
        int current = Integer.parseInt(required(p, "room.current"));
        return current >= 0 && current < rooms.size() ? rooms.get(current) : floor.getStartRoom();
    }

    private static boolean containsSame(List<Enemy> list, Enemy e) {
        for (Enemy x : list) {
            if (x == e) {
                return true;
            }
        }
        return false;
    }

    private static void removeSame(List<Enemy> list, Enemy e) {
        list.removeIf(x -> x == e);
    }

    // ---------- arquivo ----------

    /**
     * Grava com segurança: arquivo temporário, cópia de reserva do salvo anterior ({@code run.properties.bak}) e
     * troca. Se a troca atômica falhar (disco, antivírus, permissão), tenta trocar sem atomicidade e, por último,
     * copiar. Cada gravação fica registrada em {@code save.log} (diagnóstico).
     */
    static boolean write(Path file, Properties p) {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            p.setProperty("checksum", checksum(p));
            try (java.nio.channels.FileChannel channel = java.nio.channels.FileChannel.open(tmp,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE,
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
                 OutputStream out = java.nio.channels.Channels.newOutputStream(channel)) {
                p.store(out, "Dungeon Zero - partida salva");
                out.flush();
                channel.force(true); // 1.4: dados no disco antes da troca (queda de energia não deixa arquivo vazio)
            }
            // Confere o que foi para o disco antes de trocar o salvo anterior.
            if (readOne(tmp) == null) {
                throw new IOException("o arquivo gravado não confere (disco cheio ou corrompido)");
            }
            // 1.4: a reserva só recebe um salvo que confere — um principal danificado não apaga a reserva boa.
            if (Files.isRegularFile(file) && readOne(file) != null) {
                try {
                    Files.copy(file, backupOf(file), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException | SecurityException ignored) {
                    // Sem reserva desta vez; o salvo novo continua sendo gravado.
                }
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException moveFailed) {
                    Files.copy(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                    Files.deleteIfExists(tmp);
                }
            }
            log(file, "salvo: andar " + p.getProperty("floor") + ", tempo " + p.getProperty("playTime", "?")
                    + " s, posição " + p.getProperty("player.x", "-") + "," + p.getProperty("player.y", "-"));
            return true;
        } catch (IOException | SecurityException | UnsupportedOperationException e) {
            log(file, "FALHA ao salvar em " + file + ": " + e);
            return false;
        }
    }

    /** @return as propriedades gravadas (ou as da cópia de reserva), ou null se nenhuma for legível */
    static Properties read(Path file) {
        if (file == null) {
            return null;
        }
        Properties main = readOne(file);
        if (main != null) {
            return main;
        }
        Properties backup = readOne(backupOf(file));
        if (backup != null) {
            log(file, "salvo principal ilegível ou ausente; usando a cópia de reserva");
        }
        return backup;
    }

    /** Há um salvo (principal ou reserva) no disco. */
    static boolean exists(Path file) {
        return file != null && (Files.isRegularFile(file) || Files.isRegularFile(backupOf(file)));
    }

    private static Properties readOne(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            return null;
        }
        try {
            int format = Integer.parseInt(p.getProperty("format", "0"));
            if (format < OLDEST_FORMAT || format > FORMAT) {
                return null;
            }
            // Formato 3 em diante: a soma tem de conferir (arquivo truncado ou editado vai para a reserva).
            if (format >= 3 && !checksum(p).equals(p.getProperty("checksum"))) {
                return null;
            }
            return p;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Apaga o salvo, a reserva e o temporário (partida terminada), registrando o motivo. */
    static void delete(Path file, String reason) {
        if (file == null) {
            return;
        }
        for (Path f : new Path[]{file, backupOf(file), file.resolveSibling(file.getFileName() + ".tmp")}) {
            try {
                Files.deleteIfExists(f);
            } catch (IOException | SecurityException ignored) {
                // Sem permissão: o próximo salvamento sobrescreve.
            }
        }
        log(file, "partida salva apagada: " + reason);
    }

    /**
     * Guarda de lado um salvo que não pôde ser carregado ({@code run.falhou-<data>.properties}), em vez de apagar:
     * a partida pode ser recuperada por uma versão corrigida.
     */
    static void quarantine(Path file, String reason) {
        if (file == null) {
            return;
        }
        String stamp = java.time.LocalDateTime.now().withNano(0).toString().replace(':', '-');
        for (Path f : new Path[]{file, backupOf(file)}) {
            if (Files.isRegularFile(f)) {
                try {
                    Files.move(f, f.resolveSibling(quarantineName(file, stamp, !f.equals(file))),
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException | SecurityException ignored) {
                    // Fica onde está; o próximo salvamento sobrescreve.
                }
            }
        }
        log(file, "salvo guardado de lado (não carregou): " + reason);
    }

    /**
     * Nome do arquivo guardado de lado: {@code run.falhou-<data>.properties}, {@code checkpoint.falhou-<data>.bak.properties}
     * (1.4: vale para qualquer arquivo, não só o {@code run.properties}).
     */
    static String quarantineName(Path file, String stamp, boolean backup) {
        String name = file.getFileName().toString();
        String base = name.endsWith(".properties") ? name.substring(0, name.length() - ".properties".length()) : name;
        return base + ".falhou-" + stamp + (backup ? ".bak" : "") + ".properties";
    }

    static Path backupOf(Path file) {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    /** Registro curto das gravações ({@code save.log}, últimas ~200 linhas) para diagnosticar problemas. */
    static synchronized void log(Path file, String message) {
        if (file == null || file.getParent() == null) {
            return;
        }
        Path logFile = file.resolveSibling("save.log");
        String line = java.time.LocalDateTime.now().withNano(0) + "  v" + GameConfig.VERSION + "  " + message
                + System.lineSeparator();
        try {
            Files.createDirectories(logFile.getParent());
            if (Files.isRegularFile(logFile) && Files.size(logFile) > 32_000) {
                List<String> lines = Files.readAllLines(logFile, java.nio.charset.StandardCharsets.UTF_8);
                Files.write(logFile, lines.subList(lines.size() / 2, lines.size()),
                        java.nio.charset.StandardCharsets.UTF_8);
            }
            Files.writeString(logFile, line, java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException | SecurityException | java.io.UncheckedIOException ignored) {
            // O registro é só diagnóstico.
        }
    }

    /** Texto do menu: "Partida salva: Andar 3 · 18/12 03:41". */
    static String describe(Properties p) {
        if (p == null) {
            return "";
        }
        String when = "";
        try {
            long at = Long.parseLong(p.getProperty("savedAt", "0"));
            if (at > 0) {
                when = " · " + java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm")
                        .format(java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()));
            }
        } catch (NumberFormatException ignored) {
            // Sem data.
        }
        return "Partida salva: Andar " + p.getProperty("floor", "?") + when;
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

    /** Estatísticas de combate gravadas (texto no formato 3; serializadas nos formatos 1 e 2). */
    static CombatStatistics readCombatStatistics(Properties p) {
        if (p.getProperty("stats.combat") != null) {
            return decode(p.getProperty("stats.combat"), CombatStatistics.class);
        }
        CombatStatistics stats = new CombatStatistics();
        dungeonzero.utils.FieldState.restore(stats, "cs.", p);
        return stats;
    }

    static TradeStatistics readTradeStatistics(Properties p) {
        if (p.getProperty("stats.trade") != null) {
            return decode(p.getProperty("stats.trade"), TradeStatistics.class);
        }
        TradeStatistics stats = new TradeStatistics();
        dungeonzero.utils.FieldState.restore(stats, "ts.", p);
        return stats;
    }

    // ---------- verificação de integridade ----------

    /** Soma SHA-256 de todas as chaves e valores (em ordem), exceto a própria soma. */
    static String checksum(Properties p) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            for (String k : new java.util.TreeSet<>(p.stringPropertyNames())) {
                if (!k.equals("checksum")) {
                    md.update((k + "=" + p.getProperty(k) + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            return java.util.HexFormat.of().formatHex(md.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            return "";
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
