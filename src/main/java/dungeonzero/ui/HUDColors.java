package dungeonzero.ui;

import dungeonzero.combat.ResonanceType;
import dungeonzero.items.Rarity;
import dungeonzero.utils.Palette;

import java.awt.Color;

/**
 * Cores da interface por frequência e por raridade. As frequências também têm símbolos próprios
 * (chama, chevrons e escudo) e as raridades aparecem escritas, para não depender só da cor.
 */
final class HUDColors {

    private HUDColors() {
    }

    static Color of(ResonanceType type) {
        return switch (type) {
            case RED -> Palette.RES_RED;
            case BLUE -> Palette.RES_BLUE;
            case GRAY -> Palette.RES_GRAY;
        };
    }

    /** Cor de cada raridade de item (nome, moldura e brilho no chão). */
    static Color of(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> Palette.RARITY_COMMON;
            case UNCOMMON -> Palette.RARITY_UNCOMMON;
            case RARE -> Palette.RARITY_RARE;
            case EPIC -> Palette.RARITY_EPIC;
            case LEGENDARY -> Palette.RARITY_LEGENDARY;
        };
    }

    static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
