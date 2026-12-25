package dungeonzero.ai;

import dungeonzero.combat.AttackOutcome;
import dungeonzero.combat.CombatListener;
import dungeonzero.entities.Projectile;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.entities.foundry.Varkos;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BS01–BS04 (1.4.4, §2) — Sincronia de dano, animação e efeito dos seis chefes, medida no combate real (IA, colisão e
 * resolução de golpes do jogo): todo golpe corpo a corpo é resolvido no quadro do impacto; a investida do Cavaleiro só
 * fere com o quadro de avanço na tela; preparação e conjurações percorrem os quadros na ordem e chegam ao pico antes do
 * efeito.
 */
class BossSync144Test {

    /** Uma luta: o jogador fica a {@code keep} px do chefe sem atacar; registra o que estava na tela a cada resolução. */
    private static final class Fight {
        final List<String> melee = new ArrayList<>();
        final List<String> contact = new ArrayList<>();
        final List<String> keys = new ArrayList<>();
        final List<CavernBoss.Pose> poses = new ArrayList<>();
        int projectiles;
        int hazardsBefore;
        final List<Integer> hazardSteps = new ArrayList<>();
        final List<double[]> positions = new ArrayList<>();
    }

    private static String visible(Enemy b) {
        String pose = b.poseSpriteOverride();
        if (pose != null) {
            return "pose:" + pose;
        }
        return b.getAnimation() == null ? "estatico:" + b.getSpriteKey()
                : b.getAnimation().getClip().name() + "#" + b.getAnimation().getFrame();
    }

    /** Cavaleiro já na 2ª fase (investida e cristais só existem a partir dela). */
    private static DesecratedKnight knightPhase2() {
        DesecratedKnight k = new DesecratedKnight(0, 0);
        k.restoreHp((int) (k.getMaxHp() * 0.6));
        return k;
    }

    private static Fight fight(Enemy b, int floor, String[] layout, long seed, double keep, double seconds) {
        return fight(b, floor, layout, seed, keep, seconds, 6, 8, 11, 8);
    }

    private static Fight fight(Enemy b, int floor, String[] layout, long seed, double keep, double seconds,
                               int playerCol, int playerRow, int bossCol, int bossRow) {
        Player p = new Player(AITestSupport.px(playerCol), AITestSupport.py(playerRow));
        AITestSupport.Arena ar = new AITestSupport.Arena(seed, layout, p).floor(floor);
        b.setPosition(AITestSupport.px(bossCol), AITestSupport.py(bossRow));
        ar.add(b);
        ar.alert(b);
        ar.combatEnabled = false;
        Fight f = new Fight();
        String[] vis = {""};
        Set<Projectile> open = new HashSet<>();
        CombatListener l = new CombatListener() {
            @Override
            public void onValidPlayerAttack() {
            }

            @Override
            public void onEnemyDamaged(Enemy e, int d) {
            }

            @Override
            public void onEnemyKilled(Enemy e) {
            }

            @Override
            public void onPlayerDamaged(int d, double x, double y) {
                ar.listener.onPlayerDamaged(d, x, y);
            }

            @Override
            public void onAttackBlocked(long id, int d, double x, double y) {
            }

            @Override
            public void onPerfectDodge(boolean s, double x, double y) {
            }

            @Override
            public void onEnemyAttackResolved(Enemy e, AttackOutcome o) {
                ar.listener.onEnemyAttackResolved(e, o);
                if (e != b) {
                    return;
                }
                boolean fromProjectile = open.stream().anyMatch(Projectile::isResolved);
                if (fromProjectile) {
                    open.removeIf(Projectile::isResolved);
                    f.projectiles++;
                } else if (b.isContactAttackActive()) {
                    f.contact.add(vis[0]);
                } else {
                    f.melee.add(vis[0]);
                }
            }

            @Override
            public void onEnemyGuarded(Enemy e, int d) {
            }
        };
        for (int step = 0; step < (int) (seconds * 60); step++) {
            int hz = ar.room.getHazards().size();
            ar.step();
            if (ar.room.getHazards().size() > hz) {
                f.hazardSteps.add(step);
            }
            vis[0] = visible(b);
            f.keys.add(b.poseSpriteOverride() != null ? b.poseSpriteOverride() : "");
            f.poses.add(b instanceof CavernBoss cb ? cb.getPose() : CavernBoss.Pose.NONE);
            f.positions.add(new double[]{b.getCenterX(), b.getCenterY()});
            open.clear();
            for (Projectile q : ar.room.getProjectiles()) {
                if (q.getOwner() == b && !q.isResolved()) {
                    open.add(q);
                }
            }
            ar.combat.update(AITestSupport.DT, p, ar.room, l);
            p.heal(100000);
            double dx = b.getCenterX() - p.getCenterX();
            double dy = b.getCenterY() - p.getCenterY();
            double d = Math.hypot(dx, dy);
            double move = d > keep + 8 ? 1 : d < keep - 8 ? -1 : 0;
            // o jogador anda (a 130 px/s, como no jogo) para manter a distância; nas salas de teste quem move é a colisão
            ar.collision.move(p, move * dx / Math.max(1, d) * 130 * AITestSupport.DT,
                    move * dy / Math.max(1, d) * 130 * AITestSupport.DT, ar.room);
        }
        return f;
    }

    private static boolean impactFrame(String v) {
        return v.matches("attack(_up|_down)?#0") || v.equals("pose:boss_knight_hz_2") || v.equals("pose:boss_knight_hv_2")
                || v.equals("pose:boss_fungal_attack");
    }

    @Test
    @DisplayName("BS01 — Os seis chefes: todo golpe corpo a corpo é resolvido com o quadro do impacto na tela (nunca em repouso, andando ou preparando)")
    void meleeOnImpactFrame() {
        Object[][] cases = {
                {new DungeonKeeper(0, 0), 5, RoomLayouts.BOSS_ARENA},
                {new DesecratedKnight(0, 0), 10, RoomLayouts.BOSS_ARENA},
                {new FungalKeeper(0, 0), 15, RoomLayouts.BOSS_ARENA},
                {new Malakar(0, 0), 20, RoomLayouts.BOSS_ARENA},
                {new Varkos(0, 0), 25, RoomLayouts.FOUNDRY_PRESS_ARENA},
                {new Axioma(0, 0), 30, RoomLayouts.FOUNDRY_CORE_ARENA}};
        int total = 0;
        for (int i = 0; i < cases.length; i++) {
            Enemy b = (Enemy) cases[i][0];
            Fight f = fight(b, (int) cases[i][1], (String[]) cases[i][2], 7 + i, 36, 60);
            for (String v : f.melee) {
                assertTrue(impactFrame(v), b.getClass().getSimpleName() + ": golpe resolvido com " + v + " na tela");
            }
            total += f.melee.size();
            assertTrue(f.melee.size() + f.projectiles + f.contact.size() + f.hazardSteps.size() >= 1,
                    b.getClass().getSimpleName() + " não atacou em 60 s");
        }
        assertTrue(total >= 100, "amostra de golpes: " + total);
    }

    @Test
    @DisplayName("BS02 — Investida do Cavaleiro: preparação percorre os 6 quadros em ordem e chega ao último antes do avanço; o contato só fere com o quadro de avanço")
    void knightCharge() {
        boolean sawCharge = false;
        for (long seed = 1; seed <= 6 && !sawCharge; seed++) {
            Fight f = fight(knightPhase2(), 10, RoomLayouts.BOSS_ARENA, seed, 160, 90);
            int last = -1;
            for (int i = 0; i < f.poses.size(); i++) {
                CavernBoss.Pose pose = f.poses.get(i);
                String key = f.keys.get(i);
                if (pose == CavernBoss.Pose.CHARGE_WINDUP) {
                    assertTrue(key.startsWith("boss_knight_chw_"), key);
                    int frame = Integer.parseInt(key.substring(key.lastIndexOf('_') + 1));
                    assertTrue(frame >= last, "preparação voltou de " + last + " para " + frame);
                    last = frame;
                } else if (pose == CavernBoss.Pose.CHARGING) {
                    assertTrue(key.matches("boss_knight_(chg|chv_dn|chv_up)_[0-3]"), key);
                    if (last >= 0) {
                        assertEquals(DesecratedKnight.CHARGE_WINDUP_FRAMES - 1, last, "avançou antes do fim da preparação");
                        sawCharge = true;
                    }
                    last = -1;
                } else {
                    last = -1;
                }
            }
            for (String v : f.contact) {
                assertTrue(v.matches("pose:boss_knight_(chg|chv_dn|chv_up)_[0-3]"), "contato com " + v + " na tela");
            }
        }
        assertTrue(sawCharge, "nenhuma investida em 6 lutas");
    }

    @Test
    @DisplayName("BS03 — Conjurações do Cavaleiro (cristais) e do Mantenedor (invocação): quadros em ordem até o pico; os cristais só brotam depois do pico")
    void casts() {
        int knightCasts = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Fight f = fight(knightPhase2(), 10, RoomLayouts.BOSS_ARENA, seed, 90, 90);
            int last = -1;
            for (int i = 0; i < f.poses.size(); i++) {
                if (f.poses.get(i) == CavernBoss.Pose.CAST) {
                    String key = f.keys.get(i);
                    assertTrue(key.startsWith("boss_knight_cast_"), key);
                    int frame = Integer.parseInt(key.substring(key.lastIndexOf('_') + 1));
                    // a troca de postura segura o quadro 3 (lâmina erguida); uma conjuração nova recomeça do 0
                    assertTrue(frame >= last || frame == 0, "conjuração voltou de " + last + " para " + frame);
                    if (frame < last && last == DesecratedKnight.CAST_FRAMES - 1) {
                        knightCasts++;
                    }
                    last = frame;
                } else {
                    if (last == DesecratedKnight.CAST_FRAMES - 1) {
                        knightCasts++;
                    }
                    last = -1;
                }
            }
            for (int step : f.hazardSteps) {
                // cristal novo: no quadro anterior o Cavaleiro não estava no começo da conjuração
                String before = step > 0 ? f.keys.get(step - 1) : "";
                assertFalse(before.matches("boss_knight_cast_[0-2]"), "cristal brotou com " + before);
            }
        }
        assertTrue(knightCasts >= 1, "nenhuma conjuração completa do Cavaleiro");
        Fight fungal = fight(new FungalKeeper(0, 0), 15, RoomLayouts.BOSS_ARENA, 3, 60, 90);
        int last = -1;
        int full = 0;
        for (int i = 0; i < fungal.keys.size(); i++) {
            String key = fungal.keys.get(i);
            if (key.startsWith("boss_fungal_cast_")) {
                int frame = Integer.parseInt(key.substring(key.lastIndexOf('_') + 1));
                assertTrue(frame >= last, "Mantenedor voltou de " + last + " para " + frame);
                last = frame;
            } else {
                full += last == FungalKeeper.CAST_FRAMES - 1 ? 1 : 0;
                last = -1;
            }
        }
        assertTrue(full >= 1, "nenhuma conjuração completa do Mantenedor");
    }

    @Test
    @DisplayName("BS04 — Quadros novos da investida e das conjurações existem com versão espelhada e clarão de dano")
    void framesExist() {
        AssetManager assets = new AssetManager();
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < DesecratedKnight.CHARGE_WINDUP_FRAMES; i++) {
            keys.add("boss_knight_chw_" + i);
        }
        for (int i = 0; i < DesecratedKnight.CHARGE_FRAMES; i++) {
            keys.add("boss_knight_chg_" + i);
        }
        for (int i = 0; i < DesecratedKnight.CAST_FRAMES; i++) {
            keys.add("boss_knight_cast_" + i);
        }
        for (int i = 0; i < FungalKeeper.CAST_FRAMES; i++) {
            keys.add("boss_fungal_cast_" + i);
        }
        for (String k : keys) {
            assertTrue(assets.has(k) && assets.has(k + "_left") && assets.has(k + "_flash"), k);
        }
    }

    @Test
    @DisplayName("BS05 — Investida vertical do Cavaleiro: para baixo vista de frente, para cima de costas, de lado de perfil — o quadro segue a direção real do avanço (antes o rastro de perfil apontava para o lado)")
    void verticalChargeFacesItsDirection() {
        java.util.Map<String, Integer> seen = new java.util.HashMap<>();
        int[][] setups = {{11, 12, 11, 4}, {11, 4, 11, 12}, {6, 8, 13, 8}}; // jogador embaixo, em cima, ao lado
        for (int[] st : setups) {
            for (long seed = 1; seed <= 4; seed++) {
                Fight f = fight(knightPhase2(), 10, RoomLayouts.BOSS_ARENA, seed, 200, 40, st[0], st[1], st[2], st[3]);
                for (int i = 1; i < f.poses.size(); i++) {
                    if (f.poses.get(i) != CavernBoss.Pose.CHARGING || f.poses.get(i - 1) != CavernBoss.Pose.CHARGING) {
                        continue;
                    }
                    String key = f.keys.get(i);
                    double dx = f.positions.get(i)[0] - f.positions.get(i - 1)[0];
                    double dy = f.positions.get(i)[1] - f.positions.get(i - 1)[1];
                    if (Math.hypot(dx, dy) < 1) {
                        continue; // parado na parede: a direção não aparece no movimento
                    }
                    String kind = key.replaceAll("_[0-3]$", "");
                    if (Math.abs(dy) > Math.abs(dx) * 1.5) {
                        assertEquals(dy > 0 ? "boss_knight_chv_dn" : "boss_knight_chv_up", kind,
                                "avançando " + (dy > 0 ? "para baixo" : "para cima") + " com " + key);
                    } else if (Math.abs(dx) > Math.abs(dy) * 1.5) {
                        assertEquals("boss_knight_chg", kind, "avançando de lado com " + key);
                    }
                    seen.merge(kind, 1, Integer::sum);
                }
            }
        }
        for (String k : new String[]{"boss_knight_chv_dn", "boss_knight_chv_up", "boss_knight_chg"}) {
            assertTrue(seen.getOrDefault(k, 0) > 0, "nenhum avanço com " + k + " (" + seen + ")");
        }
        AssetManager assets = new AssetManager();
        for (int i = 0; i < DesecratedKnight.CHARGE_FRAMES; i++) {
            for (String v : new String[]{"dn", "up"}) {
                String k = "boss_knight_chv_" + v + "_" + i;
                assertTrue(assets.has(k) && assets.has(k + "_left") && assets.has(k + "_flash"), k);
            }
        }
    }
}
