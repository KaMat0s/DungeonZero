package dungeonzero.audio;

import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.entities.foundry.IronPresser;
import dungeonzero.items.WeaponCategory;
import dungeonzero.systems.SoundCues;
import dungeonzero.systems.SoundSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AU01–AU06 — Áudio 1.4.1: efeitos novos e revistos (sintetizados aqui, originais), sons ligados ao mundo,
 * temas próprios do Cavaleiro e do Mantenedor, contracanto e clímax, rufo de entrada em combate e mixagem medida.
 */
class Audio141Test {

    private static double[] pcm(SoundSystem.Sound s) {
        byte[] b = SoundSystem.synthesize(s);
        double[] d = new double[b.length / 2];
        for (int i = 0; i < d.length; i++) {
            d[i] = (short) ((b[i * 2] & 0xFF) | (b[i * 2 + 1] << 8)) / 32768.0;
        }
        return d;
    }

    /** Cruzamentos por zero por segundo (estimativa grosseira do "brilho" do som). */
    private static double zcr(double[] d) {
        int z = 0;
        for (int i = 1; i < d.length; i++) {
            z += (d[i - 1] < 0) != (d[i] < 0) ? 1 : 0;
        }
        return z / (d.length / (double) SoundSystem.SAMPLE_RATE);
    }

    @Test
    @DisplayName("AU01 — Todos os efeitos sintetizam sem estourar, com duração curta; pesado é grave, perfurante é agudo, as três ressonâncias soam diferentes")
    void effects() {
        for (SoundSystem.Sound s : SoundSystem.Sound.values()) {
            double[] d = pcm(s);
            assertTrue(d.length > SoundSystem.SAMPLE_RATE * 0.04, s + " curto demais");
            assertTrue(d.length < SoundSystem.SAMPLE_RATE * 6.5, s + " longo demais");
            double peak = 0;
            for (double v : d) {
                assertFalse(Double.isNaN(v));
                peak = Math.max(peak, Math.abs(v));
            }
            assertTrue(peak > 0.05 && peak <= 0.81, s + " pico " + peak);
        }
        assertTrue(zcr(pcm(SoundSystem.Sound.HIT_HEAVY)) < zcr(pcm(SoundSystem.Sound.HIT_PIERCE)) / 2,
                "pesado mais grave que perfurante");
        double red = zcr(pcm(SoundSystem.Sound.RESONANCE_RED));
        double blue = zcr(pcm(SoundSystem.Sound.RESONANCE_BLUE));
        double gray = zcr(pcm(SoundSystem.Sound.RESONANCE_GRAY));
        assertTrue(Math.abs(red - blue) > 100 && Math.abs(blue - gray) > 100 && Math.abs(red - gray) > 50,
                red + " " + blue + " " + gray);
        assertTrue(SoundSystem.isCue(SoundSystem.Sound.AXIOMA_SWEEP) && !SoundSystem.isCombat(SoundSystem.Sound.AXIOMA_SWEEP));
    }

    @Test
    @DisplayName("AU02 — Impacto pela arma (pesada/perfurante) e voz pela criatura")
    void mappings() {
        assertEquals(SoundSystem.Sound.HIT_HEAVY, SoundSystem.impactFor(WeaponCategory.HAMMER, false));
        assertEquals(SoundSystem.Sound.HIT_HEAVY, SoundSystem.impactFor(WeaponCategory.SCYTHE, true));
        assertEquals(SoundSystem.Sound.HIT_PIERCE, SoundSystem.impactFor(WeaponCategory.RAPIER, false));
        assertEquals(SoundSystem.Sound.HIT_PIERCE, SoundSystem.impactFor(WeaponCategory.CROSSBOW, false));
        assertEquals(SoundSystem.Sound.HIT_METAL, SoundSystem.impactFor(WeaponCategory.SWORD, true));
        assertEquals(SoundSystem.Sound.HIT_FLESH, SoundSystem.impactFor(WeaponCategory.DAGGER, false));
        Difficulty d = Difficulty.NORMAL;
        assertEquals(SoundSystem.Sound.CREATURE_BONE, SoundSystem.creatureFor(new Skeleton(0, 0, d)));
        assertEquals(SoundSystem.Sound.CREATURE_CHITIN, SoundSystem.creatureFor(new CrystalBug(0, 0, d)));
        assertEquals(SoundSystem.Sound.CREATURE_SLIME, SoundSystem.creatureFor(new CorruptedSlime(0, 0, d)));
        assertEquals(SoundSystem.Sound.CREATURE_BEAST, SoundSystem.creatureFor(new CorruptedGolem(0, 0, d)));
        assertEquals(SoundSystem.Sound.CREATURE_MACHINE, SoundSystem.creatureFor(new IronPresser(0, 0, d)));
    }

    @Test
    @DisplayName("AU03 — Sons do mundo: voz ao começar a preparar um golpe, passos pela distância, rolamento, prensa e cristal ao sair do aviso")
    void worldCues() {
        SoundSystem sound = new SoundSystem(false);
        SoundCues cues = new SoundCues();
        Room room = Room.fromLayout(RoomType.COMBAT, RoomLayouts.COMBAT_PILLARS);
        Player p = Player.atTile(15, 15);
        Enemy skel = new Skeleton(15 * 32, 12 * 32, Difficulty.NORMAL);
        room.addEnemy(skel);
        cues.update(sound, room, p, Biome.CAVERNS);
        skel.setAttackCooldown(0);
        assertTrue(skel.beginWindup());
        cues.update(sound, room, p, Biome.CAVERNS);
        assertEquals(1, sound.requestedOf(SoundSystem.Sound.CREATURE_BONE));
        cues.update(sound, room, p, Biome.CAVERNS);
        assertEquals(1, sound.requestedOf(SoundSystem.Sound.CREATURE_BONE), "um som por preparação");
        for (int i = 0; i < 60; i++) {
            p.setPosition(p.getX() + 2, p.getY()); // anda 2 px por quadro (120 px/s)
            cues.update(sound, room, p, Biome.CAVERNS);
        }
        assertTrue(sound.requestedOf(SoundSystem.Sound.FOOTSTEP) >= 2, "passos");
        Hazard press = Hazard.press(200, 200, 30, 0.1, 5);
        Hazard spike = Hazard.spike(260, 200, 16, 0.1, 5);
        room.getHazards().add(press);
        room.getHazards().add(spike);
        for (int i = 0; i < 12; i++) {
            press.update(1 / 60.0);
            spike.update(1 / 60.0);
            cues.update(sound, room, p, Biome.CAVERNS);
        }
        assertEquals(1, sound.requestedOf(SoundSystem.Sound.FOUNDRY_PRESS));
        assertEquals(1, sound.requestedOf(SoundSystem.Sound.CAVE_CRYSTAL));
    }

    @Test
    @DisplayName("AU04 — Identidade dos chefes: Cavaleiro e Mantenedor têm temas próprios, distintos dos outros chefes")
    void bossThemes() {
        assertEquals(BiomeMusicProfile.KNIGHT, MusicManager.profileFor(MusicState.BOSS, MusicManager.Theme.KNIGHT));
        assertEquals(BiomeMusicProfile.FUNGAL, MusicManager.profileFor(MusicState.MINIBOSS, MusicManager.Theme.FUNGAL));
        Set<String> signatures = new HashSet<>();
        for (BiomeMusicProfile p : new BiomeMusicProfile[]{BiomeMusicProfile.CRYPT_BOSS, BiomeMusicProfile.KNIGHT,
                BiomeMusicProfile.FUNGAL, BiomeMusicProfile.CAVERN_BOSS, BiomeMusicProfile.VARKOS,
                BiomeMusicProfile.AXIOMA}) {
            signatures.add(p.bpm() + "/" + p.percussion() + "/" + p.texture() + "/" + p.sections().size());
        }
        assertEquals(6, signatures.size(), "seis assinaturas diferentes: " + signatures);
    }

    @Test
    @DisplayName("AU05 — Desenvolvimento: contracanto nas seções de retorno/clímax, clímax sobe um tom, rufo ao entrar em combate")
    void development() {
        boolean counter = false;
        boolean lift = false;
        for (BiomeMusicProfile.Section s : BiomeMusicProfile.CRYPTS.sections()) {
            counter |= MusicTrack.hasCounter(s);
            lift |= MusicTrack.isLift(s);
        }
        assertTrue(counter && lift);
        MusicManager mm = new MusicManager(false);
        mm.update(0.1, MusicState.EXPLORATION, MusicManager.Theme.CRYPTS);
        mm.update(0.1, MusicState.COMBAT, MusicManager.Theme.CRYPTS);
        assertEquals(1, mm.getStingers());
        assertEquals(1, mm.getChanges(), "a trilha não reinicia: só as camadas e o rufo");
        // A trilha consome o pedido no próximo passo.
        float[] l = new float[4096];
        float[] r = new float[4096];
        mm.getMixer().render(l, r, 4096);
        assertEquals(1, mm.getMixer().getTrack().getStingers());
    }

    @Test
    @DisplayName("AU06 — Mixagem medida: chefes entre +1,5 e +4,5 dB acima do combate da região (antes, até +6,6 dB)")
    void mix() {
        double crypts = MusicLoudness.measure(BiomeMusicProfile.CRYPTS, MusicState.COMBAT, 150)[0];
        double foundry = MusicLoudness.measure(BiomeMusicProfile.FOUNDRY, MusicState.COMBAT, 150)[0];
        for (BiomeMusicProfile boss : new BiomeMusicProfile[]{BiomeMusicProfile.CRYPT_BOSS, BiomeMusicProfile.AXIOMA}) {
            double region = boss == BiomeMusicProfile.AXIOMA ? foundry : crypts;
            double b = MusicLoudness.measure(boss, MusicState.BOSS, 150)[0];
            assertTrue(b - region >= 1.5 && b - region <= 4.5, boss.name() + ": " + (b - region) + " dB");
        }
    }
}
