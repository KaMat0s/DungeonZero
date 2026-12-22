package dungeonzero.audio;

import dungeonzero.systems.SoundSystem;

/**
 * Efeitos sonoros: fachada sobre o {@link SoundSystem} (sons originais sintetizados, um {@code Clip} por efeito,
 * sem bloquear o laço) com volume próprio, independente da música.
 */
public final class SoundEffectManager {

    private final SoundSystem sounds;

    public SoundEffectManager(SoundSystem sounds) {
        this.sounds = sounds;
    }

    public boolean play(SoundSystem.Sound sound) {
        return sounds.play(sound);
    }

    public void setVolumes(int music, int effects) {
        sounds.setVolumes(music, effects);
    }

    public SoundSystem getSounds() {
        return sounds;
    }
}
