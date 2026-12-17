package dungeonzero.core;

import dungeonzero.ai.AISystem;
import dungeonzero.combat.CombatStatistics;
import dungeonzero.entities.Player;
import dungeonzero.items.Item;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.ItemSystem;
import dungeonzero.systems.MessageSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.util.List;
import java.util.function.Supplier;

/**
 * Transforma os resultados das regras de itens em retorno ao jogador (mensagens, textos e partículas),
 * estatísticas da partida e observações da IA. Não contém regras de itens.
 */
final class ItemEventHandler {

    private final EffectSystem effects;
    private final ParticleSystem particles;
    private final MessageSystem messages;
    private final Supplier<CombatStatistics> statistics;
    private final AISystem ai;

    ItemEventHandler(EffectSystem effects, ParticleSystem particles, MessageSystem messages,
                     Supplier<CombatStatistics> statistics, AISystem ai) {
        this.effects = effects;
        this.particles = particles;
        this.messages = messages;
        this.statistics = statistics;
        this.ai = ai;
    }

    void onPickups(List<ItemSystem.Pickup> pickups) {
        for (ItemSystem.Pickup pickup : pickups) {
            Item item = pickup.item();
            if (pickup.collected()) {
                statistics.get().recordItemCollected();
                effects.spawn("+ " + item.getName(), pickup.x(), pickup.y() - 4, EffectSystem.Kind.ITEM);
                particles.burst(pickup.x(), pickup.y() + 6, 8, 20, 70, 0.4, 2, Palette.FX_GOLD, -20);
                messages.show("Guardado: " + item.getName() + " (" + item.getRarity().getDisplayName() + "). [I] inventário");
            } else {
                messages.show("Inventário cheio: abra com [I] e descarte algo para pegar " + item.getName() + ".");
            }
        }
    }

    void onChestOpened(ItemSystem.ChestOpening opening) {
        statistics.get().recordChestOpened();
        double x = opening.chest().getCol() * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE / 2.0;
        double y = opening.chest().getRow() * GameConfig.TILE_SIZE + 6;
        particles.burst(x, y, 24, 40, 140, 0.7, 2, Palette.FX_GOLD, -40);
        effects.spawn("+" + opening.gold(), x, y - 14, EffectSystem.Kind.GOLD);
        StringBuilder text = new StringBuilder("Baú aberto: ");
        List<Item> stored = opening.stored();
        for (int i = 0; i < stored.size(); i++) {
            text.append(i == 0 ? "" : ", ").append(stored.get(i).getName());
            statistics.get().recordItemCollected();
        }
        if (stored.isEmpty()) {
            text.append("nada coube no inventário");
        }
        text.append(" e ").append(opening.gold()).append(" de ouro.");
        if (!opening.dropped().isEmpty()) {
            text.append(" Inventário cheio: ").append(opening.dropped().size()).append(" item(ns) ficou(aram) no chão.");
        }
        messages.show(text.toString(), 3.6);
    }

    void onFountain(int healed, boolean alreadyUsed, Player player) {
        if (alreadyUsed) {
            messages.show("A fonte secou.");
        } else if (healed == 0) {
            messages.show("Sua vida já está cheia. A fonte continua aqui.");
        } else {
            effects.spawn("+" + healed, player.getCenterX(), player.getY() - 20, EffectSystem.Kind.HEAL);
            particles.burst(player.getCenterX(), player.getCenterY(), 22, 30, 110, 0.8, 2, Palette.FX_MIST, -30);
            messages.show("A água fria fecha suas feridas (+" + healed + " de vida). A fonte secou.");
        }
    }

    /** Poção bebida pela tecla R no mundo. */
    void onQuickPotion(ItemSystem.PotionUse use, Player player) {
        switch (use.result()) {
            case HEALED -> onPotionDrunk(use.healed(), player);
            case FULL_HP -> messages.show("A vida já está cheia. Nenhuma poção foi usada.");
            case NO_POTION -> messages.show("Você não tem poções.");
            case COOLDOWN, DEAD -> {
                // Recarga de 0,5 s ou jogador sem vida: nada a mostrar.
            }
        }
    }

    /** Uma poção foi consumida (pelo mundo ou pelo inventário). */
    void onPotionDrunk(int healed, Player player) {
        statistics.get().recordPotionUsed();
        ai.onPotionUsed();
        effects.spawn("+" + healed, player.getCenterX(), player.getY() - 20, EffectSystem.Kind.HEAL);
        particles.burst(player.getCenterX(), player.getCenterY() - 4, 12, 20, 70, 0.5, 2, Palette.FX_HEAL, -40);
    }

    /** Um inimigo deixou um item além do ouro. */
    void onEnemyLoot(double x, double y) {
        particles.burst(x, y, 6, 20, 60, 0.4, 2, Palette.FX_GOLD, -20);
    }

    /** Cura da Poção de Regeneração (número verde discreto). */
    void onRegeneration(Player player, int healed) {
        if (healed > 0) {
            effects.spawn("+" + healed, player.getCenterX(), player.getY() - 18, EffectSystem.Kind.HEAL);
        }
    }

    /** Poção de efeito temporário bebida no inventário. */
    void onBuffDrunk(dungeonzero.items.BuffPotion potion, Player player) {
        statistics.get().recordPotionUsed();
        int tint = 0xFF000000 | potion.getTint();
        particles.burst(player.getCenterX(), player.getCenterY() - 4, 16, 20, 80, 0.6, 2, tint, -40);
        effects.spawn(potion.getBuff().getDisplayName(), player.getCenterX(), player.getY() - 20,
                EffectSystem.Kind.ITEM);
    }
}
