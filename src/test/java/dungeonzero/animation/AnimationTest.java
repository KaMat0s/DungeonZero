package dungeonzero.animation;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.caverns.CorruptedGoblin;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CorruptedSkeleton;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.caverns.CorruptedStalker;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.caverns.CrystalSentinel;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.systems.EffectSystem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.PixelArt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationTest {

    private static final double DT = 1.0 / 60;

    /** Quantidade mínima e máxima de quadros por estado (documento: etapa 5). */
    private static final Map<String, int[]> REQUIRED = Map.of(
            "idle", new int[]{4, 6}, "walk", new int[]{6, 8}, "windup", new int[]{3, 8},
            "attack", new int[]{6, 10}, "recovery", new int[]{2, 6}, "hurt", new int[]{2, 4},
            "stagger", new int[]{3, 8}, "death", new int[]{6, 10}, "special", new int[]{3, 10});

    private static Map<String, BiFunction<Double, Double, Enemy>> species() {
        Difficulty d = Difficulty.NORMAL;
        return Map.of("slime", (x, y) -> new CorruptedSlime(x, y, d), "bug", (x, y) -> new CrystalBug(x, y, d),
                "skeleton", (x, y) -> new CorruptedSkeleton(x, y, d), "goblin", (x, y) -> new CorruptedGoblin(x, y, d),
                "golem", (x, y) -> new CorruptedGolem(x, y, d), "crawler", (x, y) -> new CrystalCrawler(x, y, d),
                "knight", (x, y) -> new CorruptedKnight(x, y, d), "caster", (x, y) -> new VoidCaster(x, y, d),
                "stalker", (x, y) -> new CorruptedStalker(x, y, d), "sentinel", (x, y) -> new CrystalSentinel(x, y, d));
    }

    @Test
    @DisplayName("AN01 — As 10 espécies das Cavernas têm folha com todos os estados e quantidades de quadros")
    void everySpeciesHasAllStates() {
        assertEquals(10, AnimationLibrary.CAVERN_SETS.size());
        for (String name : AnimationLibrary.CAVERN_SETS) {
            AnimationSet set = AnimationLibrary.get(name);
            for (Map.Entry<String, int[]> req : REQUIRED.entrySet()) {
                AnimationClip clip = set.clip(req.getKey());
                assertTrue(clip.frames() >= req.getValue()[0] && clip.frames() <= req.getValue()[1],
                        name + "." + req.getKey() + " com " + clip.frames() + " quadros");
            }
            assertTrue(set.clip("idle").loop() && set.clip("walk").loop(), name + ": repouso e caminhada repetem");
            assertFalse(set.clip("attack").loop() || set.clip("death").loop(), name + ": ataque e morte não repetem");
            assertEquals(AnimationEvent.IMPACT, set.clip("attack").eventAt(0), name + ": impacto no quadro 0");
            assertTrue(set.getAnchorY() <= set.getCellHeight() && set.getAnchorX() < set.getCellWidth());
        }
    }

    @Test
    @DisplayName("AN02 — Cada quadro tem arte, e quadros seguidos da caminhada são diferentes (sem sprite deslizando)")
    void framesHaveContentAndWalkMoves() {
        AssetManager assets = new AssetManager();
        for (String name : AnimationLibrary.CAVERN_SETS) {
            AnimationSet set = AnimationLibrary.get(name);
            for (AnimationClip clip : set.getClips().values()) {
                for (int f = 0; f < clip.frames(); f++) {
                    BufferedImage img = assets.animationFrame(set, clip.row(), f, false, false);
                    assertEquals(set.getCellWidth(), img.getWidth());
                    boolean lastDeath = clip.name().equals("death") && f == clip.frames() - 1;
                    assertTrue(lastDeath || opaque(img) > 50, name + "." + clip.name() + "[" + f + "] vazio");
                }
            }
            AnimationClip walk = set.clip("walk");
            int changed = 0;
            for (int f = 0; f < walk.frames(); f++) {
                BufferedImage a = assets.animationFrame(set, walk.row(), f, false, false);
                BufferedImage b = assets.animationFrame(set, walk.row(), (f + 1) % walk.frames(), false, false);
                if (difference(a, b) > 0) {
                    changed++;
                }
            }
            assertTrue(changed >= walk.frames() - 1, name + ": caminhada com quadros repetidos");
            // O primeiro quadro do repouso mantém a arte oficial: o recorte aparece intacto na célula.
            assertTrue(opaque(assets.animationFrame(set, set.clip("idle").row(), 0, false, false))
                    >= opaque(assets.original("cav_" + name + "_0")) * 0.9, name + ": arte oficial preservada");
        }
    }

    @Test
    @DisplayName("AN03 — Espelhado e clarão: mesmo tamanho, espelho exato, cache devolve a mesma imagem")
    void mirroredAndFlash() {
        AssetManager assets = new AssetManager();
        AnimationSet set = AnimationLibrary.get("knight");
        BufferedImage right = assets.animationFrame(set, 4, 0, false, false);
        BufferedImage left = assets.animationFrame(set, 4, 0, true, false);
        assertEquals(0, difference(PixelArt.flipHorizontal(right), left));
        assertSame(left, assets.animationFrame(set, 4, 0, true, false));
        BufferedImage flash = assets.animationFrame(set, 4, 0, false, true);
        assertEquals(opaque(right), opaque(flash));
        assertEquals(set.getCellWidth() - set.getAnchorX(), set.getMirroredAnchorX());
    }

    @Test
    @DisplayName("AN04 — Preparação segue o tempo real do golpe e o quadro do impacto é o quadro do dano")
    void impactFrameIsDamageFrame() {
        for (Map.Entry<String, BiFunction<Double, Double, Enemy>> e : species().entrySet()) {
            Enemy enemy = e.getValue().apply(100.0, 100.0);
            enemy.update(DT);
            assertTrue(enemy.beginWindup(), e.getKey());
            AnimationController anim = enemy.getAnimation();
            assertNotNull(anim, e.getKey());
            int lastWindupFrame = -1;
            boolean struck = false;
            for (int i = 0; i < 600 && !struck; i++) {
                enemy.update(DT);
                struck = enemy.consumeStrike(); // o combate resolve o golpe neste quadro
                if (!struck) {
                    assertEquals(AnimationState.WINDUP, anim.getState(), e.getKey());
                    assertTrue(anim.getFrame() >= lastWindupFrame, e.getKey() + ": preparação não volta");
                    lastWindupFrame = anim.getFrame();
                }
            }
            assertTrue(struck, e.getKey());
            assertEquals(AnimationState.ATTACK, anim.getState(), e.getKey());
            assertEquals(0, anim.getFrame(), e.getKey() + ": dano no quadro 0 do ataque");
            assertTrue(anim.events().contains(AnimationEvent.IMPACT), e.getKey());
            assertEquals(AnimationLibrary.get(e.getKey()).clip("windup").frames() - 1, lastWindupFrame,
                    e.getKey() + ": a preparação chega ao último quadro antes do golpe");
        }
    }

    @Test
    @DisplayName("AN05 — Ataque, recuperação e volta ao repouso; finta vai direto para a recuperação")
    void attackThenRecovery() {
        Enemy knight = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        AnimationController anim = knight.getAnimation();
        knight.update(DT);
        knight.beginWindup();
        List<AnimationState> seen = new ArrayList<>();
        List<AnimationEvent> events = new ArrayList<>();
        for (int i = 0; i < 180; i++) {
            knight.update(DT);
            knight.consumeStrike();
            events.addAll(anim.events());
            if (seen.isEmpty() || seen.get(seen.size() - 1) != anim.getState()) {
                seen.add(anim.getState());
            }
        }
        assertEquals(List.of(AnimationState.WINDUP, AnimationState.ATTACK, AnimationState.RECOVERY,
                AnimationState.IDLE), seen);
        assertEquals(List.of(AnimationEvent.WINDUP_START, AnimationEvent.HITBOX_ON, AnimationEvent.IMPACT,
                AnimationEvent.HITBOX_OFF, AnimationEvent.RECOVERY_START, AnimationEvent.END, AnimationEvent.END),
                events);

        Enemy feinter = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        feinter.update(DT);
        feinter.beginWindup(Enemy.StrikeKind.FEINT, 0.3);
        boolean attacked = false;
        boolean recovered = false;
        for (int i = 0; i < 60; i++) {
            feinter.update(DT);
            attacked |= feinter.getAnimation().getState() == AnimationState.ATTACK;
            recovered |= feinter.getAnimation().getState() == AnimationState.RECOVERY;
        }
        assertFalse(attacked, "finta não mostra golpe");
        assertTrue(recovered);
    }

    @Test
    @DisplayName("AN06 — Dano, desequilíbrio (atordoamento) e guarda têm prioridade certa; dano não apaga o golpe")
    void priorities() {
        Enemy skel = new CorruptedSkeleton(100, 100, Difficulty.NORMAL);
        AnimationController anim = skel.getAnimation();
        skel.update(DT);
        skel.takeDamage(1);
        skel.update(DT);
        assertEquals(AnimationState.HURT, anim.getState());
        for (int i = 0; i < 30; i++) {
            skel.update(DT);
        }
        assertEquals(AnimationState.IDLE, anim.getState(), "dano termina e volta ao repouso");

        skel.setAttackCooldown(0);
        assertTrue(skel.beginWindup());
        skel.update(DT);
        skel.takeDamage(1);
        skel.update(DT);
        assertEquals(AnimationState.WINDUP, anim.getState(), "a preparação continua legível");

        skel.stun(0.5);
        skel.update(DT);
        assertEquals(AnimationState.STAGGER, anim.getState());
        for (int i = 0; i < 40; i++) {
            skel.update(DT);
        }
        assertFalse(anim.getState() == AnimationState.ATTACK, "golpe interrompido não é mostrado");
        assertEquals(AnimationState.IDLE, anim.getState());

        Enemy knight = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        knight.update(DT);
        assertTrue(knight.startGuard(200, 100, 1.0, 2.0));
        for (int i = 0; i < 20; i++) {
            knight.update(DT);
        }
        assertEquals(AnimationState.SPECIAL, knight.getAnimation().getState());
        assertEquals(2, knight.getAnimation().getFrame(), "guarda segura a pose do escudo");
    }

    @Test
    @DisplayName("AN07 — Caminhada e repouso pelo movimento real; animação independe da taxa de quadros")
    void deltaTimeAndMovement() {
        Enemy a = new CrystalCrawler(100, 100, Difficulty.NORMAL);
        Enemy b = new CrystalCrawler(100, 100, Difficulty.NORMAL);
        a.update(DT);
        b.update(DT);
        List<AnimationEvent> stepsA = new ArrayList<>();
        List<AnimationEvent> stepsB = new ArrayList<>();
        for (int i = 0; i < 60; i++) { // 1 s a 60 Hz
            a.setPosition(a.getX() + a.getSpeed() * DT * 0.8, a.getY());
            a.update(DT);
            stepsA.addAll(a.getAnimation().events());
        }
        for (int i = 0; i < 20; i++) { // 1 s a 20 Hz
            b.setPosition(b.getX() + b.getSpeed() * (1.0 / 20) * 0.8, b.getY());
            b.update(1.0 / 20);
            stepsB.addAll(b.getAnimation().events());
        }
        assertEquals(AnimationState.WALK, a.getAnimation().getState());
        assertEquals(AnimationState.WALK, b.getAnimation().getState());
        assertEquals(a.getAnimation().getFrame(), b.getAnimation().getFrame(), "mesmo quadro após 1 s");
        assertEquals(stepsA.size(), stepsB.size(), "nenhum passo se perde com quadros longos");
        assertTrue(stepsA.size() >= 2);
        for (int i = 0; i < 5; i++) {
            a.update(DT); // parado
        }
        assertEquals(AnimationState.IDLE, a.getAnimation().getState());
    }

    @Test
    @DisplayName("AN08 — Ataque usa a variante para cima/baixo quando o alvo está nessa direção")
    void directionalAttack() {
        Enemy knight = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        knight.faceToward(knight.getCenterX(), knight.getCenterY() - 100);
        knight.update(DT);
        knight.beginWindup();
        knight.update(DT);
        assertEquals("windup_up", knight.getAnimation().getClip().name());
        Enemy slime = new CorruptedSlime(100, 100, Difficulty.NORMAL); // sem variante: usa a lateral
        slime.faceToward(slime.getCenterX(), slime.getCenterY() + 100);
        slime.update(DT);
        slime.beginWindup();
        slime.update(DT);
        assertEquals("windup", slime.getAnimation().getClip().name());
    }

    @Test
    @DisplayName("AN09 — Morte: o clipe da espécie toca uma vez como efeito depois que o inimigo sai da sala")
    void deathAsCorpseEffect() {
        EffectSystem fx = new EffectSystem();
        AnimationSet set = AnimationLibrary.get("golem");
        fx.spawnCorpse("golem", true, 50, 80, set.clip("death").duration());
        assertEquals(1, fx.getVisuals().size());
        assertEquals(EffectSystem.VisualKind.CORPSE, fx.getVisuals().get(0).getKind());
        fx.update(set.clip("death").duration() + 0.01);
        assertTrue(fx.getVisuals().isEmpty());
    }

    @Test
    @DisplayName("AN10 — Metadados inválidos são recusados com mensagem clara")
    void invalidMetadata() {
        java.util.Properties p = new java.util.Properties();
        p.setProperty("cell", "10x10");
        p.setProperty("anchor", "5,10");
        p.setProperty("source", "8x8");
        p.setProperty("clips", "idle");
        p.setProperty("clip.idle", "0;4;0.1;loop;7:END");
        assertThrows(IllegalArgumentException.class, () -> AnimationSet.parse("x", p));
        p.setProperty("clip.idle", "0;0;0.1;loop;");
        assertThrows(IllegalArgumentException.class, () -> AnimationSet.parse("x", p));
        p.setProperty("clip.idle", "0;4;0.1;loop;");
        assertEquals(4, AnimationSet.parse("x", p).clip("idle").frames());
        assertThrows(IllegalStateException.class, () -> AnimationLibrary.get("nao_existe"));
    }

    private static int opaque(BufferedImage img) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 0) {
                    n++;
                }
            }
        }
        return n;
    }

    private static int difference(BufferedImage a, BufferedImage b) {
        int n = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    n++;
                }
            }
        }
        return n;
    }
}
