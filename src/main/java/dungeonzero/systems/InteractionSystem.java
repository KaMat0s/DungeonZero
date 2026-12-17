package dungeonzero.systems;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;

/**
 * Encontra o alvo de interação do Santuário: um mercador (pelo ponto de atendimento à frente do balcão) ou o
 * dragão-de-komodo. Exige proximidade e linha livre (sem paredes nem mobília no caminho); com vários alvos
 * ao alcance, vence o mais próximo.
 */
public final class InteractionSystem {

    /** Distância máxima do centro do jogador até o ponto de atendimento do mercador. */
    public static final double MERCHANT_REACH = 52;
    /** Distância máxima do centro do jogador até o centro do animal. */
    public static final double PET_REACH = 50;

    /** Alvo encontrado: exatamente um entre mercador e animal. */
    public record Target(Merchant merchant, KomodoDragon pet, double distance) {

        public boolean isMerchant() {
            return merchant != null;
        }

        /** Texto da dica mostrada acima do jogador. */
        public String hint() {
            return merchant != null ? "[E] Conversar com " + merchant.getId().getDisplayName()
                    : "[E] Interagir com o dragão-de-komodo";
        }
    }

    /**
     * Alvo mais próximo ao alcance, ou null. Só existe em salas seguras.
     */
    public Target find(Player player, Room room) {
        if (!room.isSafeZone() || !player.isAlive()) {
            return null;
        }
        double px = player.getCenterX();
        double py = player.getCenterY();
        Target best = null;
        for (Merchant merchant : room.getMerchants()) {
            double d = Math.hypot(merchant.getInteractionX() - px, merchant.getInteractionY() - py);
            if (d <= MERCHANT_REACH && (best == null || d < best.distance())
                    && LineOfSight.isClear(room, px, py, merchant.getInteractionX(), merchant.getInteractionY())) {
                best = new Target(merchant, null, d);
            }
        }
        KomodoDragon pet = room.getPet();
        if (pet != null) {
            double d = Math.hypot(pet.getCenterX() - px, pet.getCenterY() - py);
            if (d <= PET_REACH && (best == null || d < best.distance())
                    && LineOfSight.isClear(room, px, py, pet.getCenterX(), pet.getCenterY())) {
                best = new Target(null, pet, d);
            }
        }
        return best;
    }
}
