package dungeonzero.ui;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.items.Weapon;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopInventory;

import java.util.List;

/** Visão somente leitura da sessão de loja aberta, usada pela interface. */
public interface MerchantSessionView {

    boolean isOpen();

    MerchantId getMerchant();

    ShopScreen getScreen();

    List<String> getMenuOptions();

    int getMenuIndex();

    /** Linha selecionada na lista da tela atual. */
    int getListIndex();

    /** Quantidade escolhida (loja do Luke). */
    int getQuantity();

    /** Fala atual do mercador. */
    String getSpeech();

    String getFeedback();

    boolean isFeedbackPositive();

    int getFloor();

    /** Estoque do andar (Chloe e Luke). */
    ShopInventory getStock();

    /** Espaços da mochila que o mercador aceita comprar. */
    List<Integer> getSellableSlots();

    /** Combinação da aba selecionada no Ateliê. */
    ResonanceCombination getWeaveCombination();

    /** Linhas da aba do Ateliê: null (versão original) seguido das três modificações. */
    List<ResonanceModifier> getWeaveRows();

    List<ResonanceEnchantment> getEnchantmentRows();

    /** Rótulo da ação principal da seleção atual (vazio se não houver). */
    String getPrimaryLabel();

    /** Rótulo da ação secundária (vazio se não houver). */
    String getSecondaryLabel();

    /** Arma equipada que a forja da Chloe aprimoraria (null se nenhuma). */
    Weapon getForgeTarget();
}
