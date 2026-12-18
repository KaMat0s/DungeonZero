package dungeonzero.core;

import dungeonzero.items.Chest;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.items.Accessory;
import dungeonzero.items.Armor;
import dungeonzero.items.ArmorClass;
import dungeonzero.items.Attribute;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.shop.ForgeSystem;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.Upgrade;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Bot de balanceamento: joga o jogo de verdade (GameManager, combate, IA, XP, loot, corrupção e chefes reais)
 * apertando teclas pelo InputHandler, com 8 perfis de jogador do documento da expansão.
 * <p>
 * Simplificações, todas declaradas no relatório: a navegação entre salas é feita colocando o jogador na entrada
 * de cada sala (não anda pelos corredores); as compras são feitas direto nos sistemas (forja da Chloe e poções do
 * Luke) em vez de pela interface; a coleta de itens é automática ao fim da sala. O bot reage a ataques
 * anunciados com uma probabilidade (habilidade do perfil) e não lê nada que o jogador real não veja.
 * <p>
 * Uso: {@code java -cp <classes de teste e main> dungeonzero.core.BalanceBot <saida.md> [seeds] [andarFinal]}
 */
public final class BalanceBot {

    private static final double DT = 1 / 60.0;
    private static final double ROOM_TIMEOUT = 180;

    /** Os 8 perfis da seção 31 do documento. */
    enum Profile {
        STARTER("Equipamento inicial", 0.70),
        BALANCED("Evolução equilibrada", 0.70),
        OFFENSIVE("Build ofensiva", 0.65),
        DEFENSIVE("Build defensiva", 0.70),
        MOBILITY("Build de mobilidade", 0.78),
        RESONANT("Especialista em ressonâncias", 0.70),
        POOR("Poucas recompensas úteis", 0.70),
        HIGH_RARITY("Raridade elevada", 0.70);

        final String label;
        final double skill;

        Profile(String label, double skill) {
            this.label = label;
            this.skill = skill;
        }
    }

    /** Medidas de um andar. */
    static final class FloorStats {
        int floor;
        double combatSeconds;
        int rooms;
        int damageTaken;
        int potionsUsed;
        int enemiesKilled;
        double bossSeconds = -1;
        int bossDamage;
        int bossPotions;
        int level;
        int attack;
        int defense;
        int maxHp;
        String weapon;
        boolean died;
        boolean timeout;
        String deathRoom = "";
    }

    /** Resultado de uma partida. */
    static final class RunResult {
        Profile profile;
        long seed;
        final List<FloorStats> floors = new ArrayList<>();
        boolean victory;
        int deathFloor;
        String note = "";
    }

    private final Profile profile;
    private final double skill;
    private final long seed;
    private final InputHandler input = new InputHandler();
    private final GameManager game;
    private final Random rnd;
    private final Set<Integer> held = new HashSet<>();
    private final Set<Long> reacted = new HashSet<>();
    private double unstuckTimer;
    private double unstuckX;
    private double unstuckY;
    private double lastX;
    private double lastY;
    private double stillTime;
    private double dodgeHold;
    private int potionsUsed;
    private final NavigationSystem nav = new NavigationSystem(1);
    /** Chamado depois de cada quadro de combate (medições de desempenho); null = nada. */
    java.util.function.Consumer<GameManager> frameHook;
    private NavigationPath path;
    private double repath;

    BalanceBot(Profile profile, long seed) {
        this(profile, seed, profile.skill);
    }

    BalanceBot(Profile profile, long seed, double skill) {
        this.skill = skill;
        this.profile = profile;
        this.seed = seed;
        this.game = new GameManager(input);
        this.rnd = new Random(seed * 31 + profile.ordinal());
    }

    // ---------- teclado ----------

    private void hold(int key, boolean on) {
        if (on && held.add(key)) {
            input.keyPressed(key);
        } else if (!on && held.remove(key)) {
            input.keyReleased(key);
        }
    }

    private void tap(int key) {
        input.keyPressed(key);
        input.keyReleased(key);
    }

    private void move(double dx, double dy) {
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            hold(KeyEvent.VK_D, false);
            hold(KeyEvent.VK_A, false);
            hold(KeyEvent.VK_W, false);
            hold(KeyEvent.VK_S, false);
            return;
        }
        dx /= len;
        dy /= len;
        hold(KeyEvent.VK_D, dx > 0.38);
        hold(KeyEvent.VK_A, dx < -0.38);
        hold(KeyEvent.VK_S, dy > 0.38);
        hold(KeyEvent.VK_W, dy < -0.38);
    }

    private void releaseAll() {
        for (Integer k : new ArrayList<>(held)) {
            hold(k, false);
        }
    }

    // ---------- partida ----------

    RunResult play(int lastFloor) {
        RunResult result = new RunResult();
        result.profile = profile;
        result.seed = seed;
        game.newGame(seed);
        game.forceState(GameState.PLAYING);
        for (int floor = 1; floor <= lastFloor; floor++) {
            FloorStats fs = playFloor();
            result.floors.add(fs);
            if (fs.died) {
                result.deathFloor = floor;
                return result;
            }
            if (game.getState() == GameState.VICTORY) {
                result.victory = true;
                return result;
            }
            if (fs.timeout) {
                result.note = "tempo esgotado numa sala do andar " + floor;
                result.deathFloor = floor;
                return result;
            }
            shop();
            if (floor < lastFloor) {
                game.advanceFloor();
                game.forceState(GameState.PLAYING);
                if (profile == Profile.HIGH_RARITY) {
                    equipBestOfRarity(game.getFloorNumber());
                }
            }
        }
        return result;
    }

    private FloorStats playFloor() {
        FloorStats fs = new FloorStats();
        fs.floor = game.getFloorNumber();
        int killsBefore = game.getEnemiesDefeated();
        int potionsBefore = potionsUsed;
        List<Room> order = orderRooms();
        for (Room room : order) {
            if (!room.getType().isHostile() || room.isCleared()) {
                continue;
            }
            Player at = Player.atTile(room.getSpawnTile().x, room.getSpawnTile().y);
            game.placePlayer(room, at.getX(), at.getY());
            reacted.clear();
            double t = 0;
            int hpTrack = game.getPlayer().getHp();
            boolean boss = room.getType() == RoomType.BOSS;
            int potionsAtStart = potionsUsed;
            int damageAtStart = fs.damageTaken;
            while (!room.isCleared() && game.getState() != GameState.VICTORY) {
                if (game.getState() == GameState.GAME_OVER) {
                    fs.died = true;
                    StringBuilder who = new StringBuilder(room.getType().name()).append(':');
                    for (Enemy e : room.getEnemies()) {
                        if (e.isAlive()) {
                            who.append(' ').append(e.getName());
                        }
                    }
                    fs.deathRoom = who.toString();
                    break;
                }
                step(room);
                if (frameHook != null) {
                    frameHook.accept(game);
                }
                if ("2".equals(System.getProperty("bot.debug")) && t > ROOM_TIMEOUT - 2 && ((int) (t * 60)) % 10 == 0) {
                    Player pl = game.getPlayer();
                    System.out.println("t=" + (int) t + " p=" + (int) pl.getX() + "," + (int) pl.getY() + " can="
                            + pl.canAttack() + " atk=" + pl.isAttacking() + " face=" + pl.getFacing() + " held="
                            + held + " state=" + game.getState());
                }
                int hp = game.getPlayer().getHp();
                if (hp < hpTrack) {
                    fs.damageTaken += hpTrack - hp;
                }
                hpTrack = hp;
                t += DT;
                if (t > ROOM_TIMEOUT) {
                    fs.timeout = true;
                    if (System.getProperty("bot.debug") != null) {
                        Player pl = game.getPlayer();
                        System.out.println("TIMEOUT player=" + (int) pl.getX() + "," + (int) pl.getY() + " room="
                                + room.getType());
                        for (Enemy e : room.getEnemies()) {
                            System.out.println("  " + e.getName() + " " + (int) e.getX() + "," + (int) e.getY()
                                    + " hp=" + e.getHp() + " alive=" + e.isAlive() + " struct=" + e.isStructure() + " los=" + dungeonzero.systems.LineOfSight.isClear(room,
                                    pl.getCenterX(), pl.getCenterY(), e.getCenterX(), e.getCenterY())
                                    + " pc=" + (int) pl.getCenterX() + "," + (int) pl.getCenterY() + " ec="
                                    + (int) e.getCenterX() + "," + (int) e.getCenterY());
                        }
                    }
                    break;
                }
            }
            releaseAll();
            fs.combatSeconds += t;
            fs.rooms++;
            if (boss) {
                fs.bossSeconds = t;
                fs.bossDamage = fs.damageTaken - damageAtStart;
                fs.bossPotions = potionsUsed - potionsAtStart;
            }
            if (fs.died || fs.timeout || game.getState() == GameState.VICTORY) {
                break;
            }
            settle();
            loot(room);
        }
        fs.enemiesKilled = game.getEnemiesDefeated() - killsBefore;
        fs.potionsUsed = potionsUsed - potionsBefore;
        Player p = game.getPlayer();
        fs.level = p.getProgress().getLevel();
        fs.attack = p.getAttack();
        fs.defense = p.getDefense();
        fs.maxHp = p.getMaxHp();
        fs.weapon = p.getWeapon() == null ? "-" : p.getWeapon().getName();
        return fs;
    }

    /** Salas em ordem de visita (largura a partir da inicial); a arena do chefe por último. */
    private List<Room> orderRooms() {
        List<Room> out = new ArrayList<>();
        Deque<Room> queue = new ArrayDeque<>();
        Set<Room> seen = new HashSet<>();
        Room start = game.getFloor().getStartRoom();
        queue.add(start);
        seen.add(start);
        Room boss = null;
        while (!queue.isEmpty()) {
            Room r = queue.poll();
            if (r.getType() == RoomType.BOSS) {
                boss = r;
            } else {
                out.add(r);
            }
            for (var door : r.getDoors().values()) {
                if (seen.add(door.getTarget())) {
                    queue.add(door.getTarget());
                }
            }
        }
        if (boss != null) {
            out.add(boss);
        }
        return out;
    }

    /** Resolve telas de subida de nível pendentes e deixa o jogo em andamento. */
    private void settle() {
        for (int i = 0; i < 60 * 30 && game.getState() != GameState.PLAYING; i++) {
            if (game.getState() == GameState.LEVEL_UP) {
                chooseLevelUp();
            }
            game.update(DT);
            if (game.getState() == GameState.GAME_OVER || game.getState() == GameState.VICTORY) {
                return;
            }
        }
    }

    // ---------- um quadro de combate ----------

    private void step(Room room) {
        if (game.getState() == GameState.LEVEL_UP) {
            releaseAll();
            chooseLevelUp();
            game.update(DT);
            return;
        }
        Player p = game.getPlayer();
        Enemy target = target(room, p);
        double px = p.getCenterX();
        double py = p.getCenterY();
        double mx = 0;
        double my = 0;
        boolean attack = false;
        boolean block = false;
        boolean dodge = false;
        boolean inDanger = false;
        double patchX = 0;
        double patchY = 0;

        // 1) Perigos no chão: sair (áreas anunciadas, cristais, explosões, corrupção).
        for (Hazard h : room.getHazards()) {
            double feetY = p.getY() + p.getHeight() - 2;
            boolean danger = h.getKind() != Hazard.Kind.SHOCKWAVE
                    && Math.hypot(px - h.getX(), (feetY - h.getY()) * 1.35) < h.getRadius() + 14;
            if (danger && h.getKind() == Hazard.Kind.CRYSTAL_PATCH) {
                // Cristal fixo do cenário: contorna pela lateral em vez de recuar (recuar trava atrás dele).
                if (target != null) {
                    double tx = target.getCenterX() - px;
                    double ty = target.getCenterY() - py;
                    double tl = Math.max(1, Math.hypot(tx, ty));
                    double ox = px - h.getX();
                    double oy = feetY - h.getY();
                    double side = Math.signum(-ty * ox + tx * oy);
                    side = side == 0 ? 1 : side;
                    patchX += tx / tl + (-ty / tl) * side * 1.3;
                    patchY += ty / tl + (tx / tl) * side * 1.3;
                }
            } else if (danger) {
                inDanger = true;
            }
            if (h.getKind() == Hazard.Kind.SHOCKWAVE && h.isActive()) {
                double d = Math.hypot(px - h.getX(), (feetY - h.getY()) * 1.35);
                if (d > h.getRadius() - 4 && d < h.getRadius() + 26 && react(System.identityHashCode(h))) {
                    dodge = true; // atravessa a onda esquivando
                }
            }
        }
        if (inDanger) {
            // Escolhe, entre 16 direções, a que sai mais rápido de todas as áreas (anéis de cogumelos não se
            // anulam como numa soma de vetores) e não bate em parede.
            double feetY = p.getY() + p.getHeight() - 2;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                double cost = 0;
                for (int k = 1; k <= 3; k++) {
                    double qx = px + Math.cos(a) * 45 * k;
                    double qy = feetY + Math.sin(a) * 45 * k;
                    if (room.isSolid((int) Math.floor(qx / 32), (int) Math.floor(qy / 32))) {
                        cost += 50;
                        continue;
                    }
                    for (Hazard h : room.getHazards()) {
                        if (h.getKind() == Hazard.Kind.SHOCKWAVE) {
                            continue;
                        }
                        double d = Math.hypot(qx - h.getX(), (qy - h.getY()) * 1.35);
                        if (d < h.getRadius() + 14) {
                            cost += (h.getRadius() + 14 - d) / k;
                        }
                    }
                }
                if (cost < best) {
                    best = cost;
                    mx = Math.cos(a);
                    my = Math.sin(a);
                }
            }
        }
        // 2) Golpes anunciados e projéteis.
        Enemy threat = null;
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive() || !e.isWindingUp()) {
                continue;
            }
            double d = Math.hypot(e.getCenterX() - px, e.getCenterY() - py);
            double reach = e.getWindupKind() == Enemy.StrikeKind.SLAM ? e.getSlamRadius() + 20
                    : e.getStrikeReach() + 40;
            if (d < reach && e.getWindupProgress() > 0.5) {
                threat = e;
                break;
            }
        }
        if (threat != null && react(threat.getStrikeId())) {
            if (p.canDodge()) {
                dodge = true;
                mx += px - threat.getCenterX();
                my += py - threat.getCenterY();
            } else {
                block = threat.getWindupKind() != Enemy.StrikeKind.SLAM;
            }
        }
        for (Projectile pr : room.getProjectiles()) {
            if (!pr.isAlive() || pr.getOwner() == null) {
                continue;
            }
            double dx = px - pr.getCenterX();
            double dy = py - pr.getCenterY();
            double d = Math.hypot(dx, dy);
            if (d < 80 && react(pr.getAttackId())) {
                double vx = Math.cos(pr.getAngle());
                double vy = Math.sin(pr.getAngle());
                if ((dx * vx + dy * vy) / Math.max(1, d) > 0.6) {
                    if (p.canDodge()) {
                        dodge = true;
                        mx += -vy;
                        my += vx;
                    } else {
                        block = true;
                    }
                }
            }
        }
        // 3) Ataque: aproximar do alvo e golpear no alcance.
        if (target != null && !dodge && Math.hypot(mx, my) < 0.1) {
            double dx = target.getCenterX() - px;
            double dy = target.getCenterY() - py;
            double d = Math.hypot(dx, dy);
            double reach = Math.max(28, p.getAttackReach() * 0.85);
            if (d > reach) {
                boolean clear = dungeonzero.systems.LineOfSight.isClear(room, px, py, target.getCenterX(),
                        target.getCenterY());
                if (clear) {
                    mx = dx;
                    my = dy;
                    path = null;
                } else {
                    repath -= DT;
                    if (path == null || path.isFinished() || repath <= 0) {
                        nav.beginFrame();
                        path = nav.findPath(room, px, py, target.getCenterX(), target.getCenterY(), null);
                        repath = 0.5;
                    }
                    if (path != null && !path.isFinished()) {
                        path.advanceIfReached(px, py, 10);
                        if (!path.isFinished()) {
                            mx = path.current().x - px;
                            my = path.current().y - py;
                        }
                    }
                    if (Math.hypot(mx, my) < 0.1) {
                        mx = dx;
                        my = dy;
                    }
                }
            } else {
                // de frente para o alvo: um toque na direção dele vira o personagem
                mx = dx * 0.01;
                my = dy * 0.01;
                attack = p.canAttack();
            }
        }
        if (Math.hypot(patchX, patchY) > 0.1 && !dodge && Math.hypot(mx, my) < 0.1 && !attack) {
            mx = patchX;
            my = patchY;
        }
        // Desencalhar: se não sai do lugar tentando andar, anda de lado um pouco.
        if (unstuckTimer > 0) {
            unstuckTimer -= DT;
            mx = unstuckX;
            my = unstuckY;
        } else if (Math.hypot(mx, my) > 0.5) {
            double moved = Math.hypot(p.getX() - lastX, p.getY() - lastY);
            stillTime = moved < 0.2 ? stillTime + DT : 0;
            if (stillTime > 0.6) {
                double a = rnd.nextDouble() * Math.PI * 2;
                unstuckX = Math.cos(a);
                unstuckY = Math.sin(a);
                unstuckTimer = 0.5;
                stillTime = 0;
            }
        }
        lastX = p.getX();
        lastY = p.getY();
        if ("3".equals(System.getProperty("bot.debug")) && rnd.nextInt(40) == 0) {
            System.out.printf(Locale.ROOT, "p=%.0f,%.0f m=%.2f,%.2f tgt=%s dodge=%b block=%b atk=%b haz=%d%n",
                    px, py, mx, my, target == null ? "-" : target.getName() + "@" + (int) target.getCenterX() + ","
                            + (int) target.getCenterY(), dodge, block, attack, room.getHazards().size());
        }
        if (dodgeHold > 0) {
            dodgeHold -= DT;
        }
        move(mx, my);
        hold(KeyEvent.VK_Q, block);
        if (dodge && dodgeHold <= 0) {
            tap(KeyEvent.VK_SHIFT);
            dodgeHold = 0.2;
        }
        if (attack) {
            tap(KeyEvent.VK_SPACE);
        }
        if (p.getHp() < p.getMaxHp() * 0.35 && p.getInventory().countPotions() > 0
                && game.getItems().getPotionCooldown() <= 0) {
            tap(KeyEvent.VK_R);
            potionsUsed++;
        }
        game.update(DT);
    }

    /** Reação a uma ameaça: decidida uma vez por ataque, com a probabilidade da habilidade do perfil. */
    private boolean react(long id) {
        long key = id * 2 + 1;
        if (reacted.contains(key)) {
            return reacted.contains(key * 7919);
        }
        reacted.add(key);
        boolean ok = rnd.nextDouble() < skill;
        if (ok) {
            reacted.add(key * 7919);
        }
        return ok;
    }

    private Enemy target(Room room, Player p) {
        Enemy best = null;
        double bestD = Double.MAX_VALUE;
        boolean crystals = false;
        for (Enemy e : room.getEnemies()) {
            if (e instanceof Malakar m && m.getEmpoweringCrystals() > 0) {
                crystals = true;
            }
        }
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive()) {
                continue;
            }
            if (crystals && !(e instanceof CorruptionCrystal)) {
                continue; // contra Malakar fortalecido, quebra os cristais primeiro
            }
            double d = Math.hypot(e.getCenterX() - p.getCenterX(), e.getCenterY() - p.getCenterY());
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    // ---------- evolução ----------

    private List<String> preference() {
        return switch (profile) {
            case OFFENSIVE -> List.of("might", "wrath", "ferocity", "precision", "haste", "vitality");
            case DEFENSIVE -> List.of("vitality", "guard", "titan", "bulwark", "purity", "might");
            case MOBILITY -> List.of("swift", "reflex", "haste", "might", "vitality", "precision");
            case RESONANT -> List.of("harmony", "precision", "might", "vitality", "reflex", "guard");
            default -> List.of("vitality", "might", "guard", "haste", "precision", "reflex", "titan", "wrath");
        };
    }

    private void chooseLevelUp() {
        List<Upgrade> choices = game.getLevelUp().getChoices();
        if (choices.isEmpty()) {
            tap(KeyEvent.VK_ENTER);
            return;
        }
        int want = 0;
        int bestRank = Integer.MAX_VALUE;
        List<String> pref = preference();
        for (int i = 0; i < choices.size(); i++) {
            int rank = pref.indexOf(choices.get(i).id());
            rank = rank < 0 ? 100 : rank;
            if (rank < bestRank) {
                bestRank = rank;
                want = i;
            }
        }
        if (game.getLevelUp().getOpenSeconds() < 0.4) {
            return;
        }
        if (game.getLevelUp().getSelected() < want) {
            tap(KeyEvent.VK_RIGHT);
        } else if (game.getLevelUp().getSelected() > want) {
            tap(KeyEvent.VK_LEFT);
        } else {
            tap(KeyEvent.VK_ENTER);
        }
    }

    // ---------- loot e lojas ----------

    private void loot(Room room) {
        Player p = game.getPlayer();
        for (GoldCoin c : room.getCoins()) {
            if (!c.isCollected()) {
                p.addGold(c.collect());
            }
        }
        room.getCoins().clear();
        for (Chest chest : room.getChests()) {
            game.getItems().openChest(chest, p, room);
        }
        for (ItemDrop drop : room.getItems()) {
            if (!drop.isCollected() && p.getInventory().canAdd(drop.getItem())) {
                p.getInventory().add(drop.collect());
            }
        }
        room.getItems().removeIf(ItemDrop::isCollected);
        manageBag();
    }

    /** Equipa o que o perfil considera melhor e vende o resto do equipamento (40% do valor, como na Chloe). */
    private void manageBag() {
        Player p = game.getPlayer();
        for (int slot = 0; slot < 12; slot++) {
            ItemStack stack = p.getInventory().get(slot);
            if (stack == null || !(stack.getItem() instanceof Equipment eq)) {
                continue;
            }
            Equipment current = p.getInventory().getEquipped(eq.getSlot());
            boolean allowed = profile != Profile.STARTER && profile != Profile.HIGH_RARITY
                    && !(profile == Profile.POOR && eq.getRarity().getTier() > Rarity.COMMON.getTier());
            if (allowed && score(eq) > (current == null ? -1 : score(current))) {
                p.getInventory().equip(slot);
                p.onEquipmentChanged();
                slot = -1; // a bolsa mudou: recomeça
                continue;
            }
            p.getInventory().takeOne(slot);
            p.addGold((int) Math.round(eq.getBasePrice() * 0.4));
        }
    }

    private double score(Equipment e) {
        double atk = e.getAttackBonus();
        double def = e.getDefenseBonus();
        double hp = e.getMaxHpBonus();
        double s = switch (profile) {
            case OFFENSIVE -> atk * 2.2 + def * 0.6 + hp * 0.2 + e.getAttributeBonus(Attribute.CRIT_CHANCE) * 120;
            case DEFENSIVE -> atk * 0.8 + def * 2.2 + hp * 0.5
                    + (e instanceof Armor a && a.getArmorClass() == ArmorClass.HEAVY ? 6 : 0);
            case MOBILITY -> atk + def + hp * 0.3 + e.getAttributeBonus(Attribute.MOVE_SPEED) * 0.4
                    - e.getAttributeBonus(Attribute.DODGE_RECOVERY) * 30
                    + (e instanceof Weapon w && (w.getWeaponCategory() == WeaponCategory.DUAL_BLADES
                    || w.getWeaponCategory() == WeaponCategory.DAGGER) ? 4 : 0);
            case RESONANT -> atk + def * 1.2 + hp * 0.3
                    + (e instanceof Accessory acc && !acc.getResonanceBonus().describe().isEmpty() ? 12 : 0);
            default -> atk * 1.2 + def * 1.5 + hp * 0.3;
        };
        return s + e.getRarity().getTier() * 0.5;
    }

    private void equipBestOfRarity(int floor) {
        Player p = game.getPlayer();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Equipment best = null;
            for (Rarity r : new Rarity[]{Rarity.LEGENDARY, Rarity.EPIC, Rarity.RARE}) {
                for (String id : ItemCatalog.equipmentIds(r, floor)) {
                    Equipment e = ItemCatalog.equipment(id);
                    if (e.getSlot() == slot && (best == null || score(e) > score(best))) {
                        best = e;
                    }
                }
                if (best != null) {
                    break;
                }
            }
            if (best != null) {
                p.getInventory().forceEquip(best);
            }
        }
        p.onEquipmentChanged();
    }

    /** Fim do andar: forja da Chloe na arma equipada e poções do Luke com o ouro que sobrar. */
    private void shop() {
        Player p = game.getPlayer();
        int floor = game.getFloorNumber();
        if (profile != Profile.POOR && p.getWeapon() != null) {
            while (ForgeSystem.upgrade(p.getWeapon(), floor, p.getWallet()) == ForgeSystem.Result.UPGRADED) {
                p.onEquipmentChanged();
            }
        }
        String potion = floor >= 6 ? ItemCatalog.POTION_GREATER : ItemCatalog.POTION_MEDIUM;
        Item sample = ItemCatalog.create(potion);
        int price = (int) Math.round(sample.getBasePrice() * 1.0);
        while (p.getInventory().countPotions() < 6 && p.getWallet().canAfford(price)
                && p.getInventory().canAdd(sample)) {
            p.getWallet().spend(price);
            p.getInventory().add(ItemCatalog.create(potion));
        }
        if (floor >= 6 && p.getInventory().count(ItemCatalog.POTION_PURITY) == 0) {
            Item purity = ItemCatalog.create(ItemCatalog.POTION_PURITY);
            if (p.getWallet().canAfford(purity.getBasePrice()) && p.getInventory().canAdd(purity)) {
                p.getWallet().spend(purity.getBasePrice());
                p.getInventory().add(purity);
            }
        }
    }

    // ---------- relatório ----------

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "BALANCEAMENTO.md");
        int seeds = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        int last = args.length > 2 ? Integer.parseInt(args[2]) : 20;
        List<RunResult> results = new ArrayList<>();
        for (Profile profile : Profile.values()) {
            for (int s = 1; s <= seeds; s++) {
                long t0 = System.nanoTime();
                RunResult r = new BalanceBot(profile, 1000L + s).play(last);
                results.add(r);
                System.out.printf(Locale.ROOT, "%-22s seed %d: %s (%.0f s)%n", profile.label, 1000L + s,
                        r.victory ? "vitória" : "parou no andar " + r.deathFloor + " " + r.note + " "
                                + r.floors.get(r.floors.size() - 1).deathRoom,
                        (System.nanoTime() - t0) / 1e9);
            }
        }
        Files.writeString(out, report(results, last), StandardCharsets.UTF_8);
    }

    static String report(List<RunResult> results, int last) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Relatório de balanceamento — simulação com bot\n\n");
        sb.append("**Isto é uma simulação, não sessões reais de jogo.** O bot `BalanceBot` joga o jogo real (mesmo ")
                .append("combate, IA, XP, loot, corrupção e chefes) apertando teclas, mas com simplificações:\n\n")
                .append("- vai de sala em sala sendo colocado na entrada (não anda pelos corredores);\n")
                .append("- compra direto nos sistemas, no fim de cada andar (forja da Chloe e poções do Luke);\n")
                .append("- coleta itens e ouro automaticamente quando a sala acaba;\n")
                .append("- reage aos ataques anunciados com a probabilidade do perfil (\"habilidade\"); não usa ")
                .append("as habilidades de Ressonância de propósito (só as que saem das próprias ações).\n\n")
                .append("Um jogador humano anda, explora, erra e acerta de outro jeito: os números servem para ")
                .append("comparar perfis e andares entre si, não como tempo real de partida.\n\n");
        sb.append("## Resumo por perfil\n\n| Perfil | Partida (seed) | Resultado | Andar alcançado | Nível final | ")
                .append("Arma final |\n|---|---|---|---|---|---|\n");
        for (RunResult r : results) {
            FloorStats lastF = r.floors.isEmpty() ? null : r.floors.get(r.floors.size() - 1);
            sb.append(String.format(Locale.ROOT, "| %s | %d | %s | %d | %d | %s |%n", r.profile.label, r.seed,
                    r.victory ? "vitória" : (lastF != null && lastF.died ? "morreu" : "parou") + (r.note.isEmpty()
                            ? "" : " (" + r.note + ")"),
                    lastF == null ? 0 : lastF.floor, lastF == null ? 0 : lastF.level,
                    lastF == null ? "-" : lastF.weapon));
        }
        sb.append("\n## Por perfil (média das partidas)\n\nEficiência do equipamento: ATK, DEF e vida máxima médios ")
                .append("ao fim do andar 10 e tempo médio por inimigo comum nos andares 6–10.\n\n| Perfil | Vitórias | ")
                .append("Andar médio alcançado | Andares onde parou | ATK (and. 10) | DEF (and. 10) | Vida (and. 10) | ")
                .append("s/inimigo (6–10) |\n|---|---|---|---|---|---|---|---|\n");
        for (Profile profile : Profile.values()) {
            int runs = 0;
            int wins = 0;
            double floorSum = 0;
            StringBuilder deaths = new StringBuilder();
            double atk = 0;
            double def = 0;
            double hp = 0;
            int at10 = 0;
            double sec = 0;
            int kills = 0;
            for (RunResult r : results) {
                if (r.profile != profile) {
                    continue;
                }
                runs++;
                if (r.floors.size() >= 10) {
                    FloorStats f10 = r.floors.get(9);
                    at10++;
                    atk += f10.attack;
                    def += f10.defense;
                    hp += f10.maxHp;
                }
                for (FloorStats f : r.floors) {
                    if (f.floor >= 6 && f.floor <= 10) {
                        sec += f.combatSeconds - Math.max(0, f.bossSeconds);
                        kills += f.enemiesKilled - (f.bossSeconds >= 0 ? 1 : 0);
                    }
                }
                wins += r.victory ? 1 : 0;
                floorSum += r.floors.size();
                if (!r.victory) {
                    deaths.append(deaths.length() == 0 ? "" : ", ").append(r.floors.size());
                }
            }
            if (runs > 0) {
                sb.append(String.format(Locale.ROOT, "| %s | %d/%d | %.1f | %s | %.0f | %.0f | %.0f | %.1f |%n",
                        profile.label, wins, runs, floorSum / runs, deaths.length() == 0 ? "-" : deaths,
                        at10 == 0 ? 0 : atk / at10, at10 == 0 ? 0 : def / at10, at10 == 0 ? 0 : hp / at10,
                        kills == 0 ? 0 : sec / kills));
            }
        }
        sb.append("\n## Por andar (todas as partidas que chegaram ao andar)\n\n| Andar | Partidas | s/sala | ")
                .append("s/inimigo | Dano recebido | Poções | Mortes | Chefe: duração (s) | Chefe: dano recebido |\n")
                .append("|---|---|---|---|---|---|---|---|---|\n");
        for (int floor = 1; floor <= last; floor++) {
            int n = 0;
            int deathsHere = 0;
            int bossN = 0;
            double sec = 0;
            double dmg = 0;
            double pots = 0;
            double bossSec = 0;
            double bossDmg = 0;
            double fightSec = 0;
            int kills = 0;
            for (RunResult r : results) {
                if (r.floors.size() < floor) {
                    continue;
                }
                FloorStats f = r.floors.get(floor - 1);
                n++;
                sec += f.rooms == 0 ? 0 : f.combatSeconds / f.rooms;
                fightSec += f.combatSeconds - Math.max(0, f.bossSeconds);
                kills += f.enemiesKilled - (f.bossSeconds >= 0 ? 1 : 0);
                dmg += f.damageTaken;
                pots += f.potionsUsed;
                deathsHere += f.died || f.timeout ? 1 : 0;
                if (f.bossSeconds >= 0) {
                    bossN++;
                    bossSec += f.bossSeconds;
                    bossDmg += f.bossDamage;
                }
            }
            if (n == 0) {
                continue;
            }
            sb.append(String.format(Locale.ROOT, "| %d | %d | %.1f | %.1f | %.0f | %.1f | %d | %s | %s |%n", floor,
                    n, sec / n, kills == 0 ? 0 : fightSec / kills, dmg / n, pots / n, deathsHere,
                    bossN == 0 ? "-" : String.format(Locale.ROOT, "%.0f", bossSec / bossN),
                    bossN == 0 ? "-" : String.format(Locale.ROOT, "%.0f", bossDmg / bossN)));
        }
        sb.append("\n## Detalhe por andar\n\nTempo médio por sala = tempo de combate do andar / salas hostis. ")
                .append("Dano = vida perdida (antes das curas).\n\n");
        for (RunResult r : results) {
            sb.append("### ").append(r.profile.label).append(" — seed ").append(r.seed).append("\n\n")
                    .append("| Andar | Salas | s/sala | Dano recebido | Poções | Inimigos | Chefe (s) | Dano no chefe | ")
                    .append("Poções no chefe | Nível | ATK | DEF | Vida máx. |\n|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");
            for (FloorStats f : r.floors) {
                boolean b = f.bossSeconds >= 0;
                sb.append(String.format(Locale.ROOT,
                        "| %d | %d | %.1f | %d | %d | %d | %s | %s | %s | %d | %d | %d | %d |%n",
                        f.floor, f.rooms, f.rooms == 0 ? 0 : f.combatSeconds / f.rooms, f.damageTaken,
                        f.potionsUsed, f.enemiesKilled,
                        b ? String.format(Locale.ROOT, "%.0f", f.bossSeconds) : "-",
                        b ? String.valueOf(f.bossDamage) : "-", b ? String.valueOf(f.bossPotions) : "-", f.level,
                        f.attack, f.defense, f.maxHp));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
