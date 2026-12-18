package dungeonzero.ui;

import dungeonzero.systems.Upgrade;

import java.util.List;

/** O que a tela de evolução precisa saber (implementado por core.LevelUpController). */
public interface LevelUpView {

    List<Upgrade> getChoices();

    int getSelected();

    /** Tempo desde a abertura (animação de entrada). */
    double getOpenSeconds();
}
