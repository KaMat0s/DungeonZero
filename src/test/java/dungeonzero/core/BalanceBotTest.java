package dungeonzero.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BB01–BB02 — Regressões de balanceamento com o bot (jogo real, reação de 70% aos ataques anunciados).
 * Não substitui sessões de jogo humanas: garante só que mudanças futuras não quebrem os pisos mínimos.
 */
class BalanceBotTest {

    @Test
    @DisplayName("BB01 — Só com o equipamento inicial (espada forjada na Chloe) o bot passa dos andares 1–5 e vence o Keeper")
    void starterClearsCrypt() {
        for (long seed = 1001; seed <= 1003; seed++) {
            BalanceBot.RunResult run = new BalanceBot(BalanceBot.Profile.STARTER_FORGED, seed).play(5);
            assertEquals(5, run.floors.size(), "seed " + seed);
            for (BalanceBot.FloorStats floor : run.floors) {
                assertFalse(floor.died, "morreu no andar " + floor.floor + " (seed " + seed + ")");
                assertFalse(floor.timeout, "travou no andar " + floor.floor + " (seed " + seed + ")");
            }
            assertTrue(run.floors.get(4).bossSeconds > 0, "Keeper derrotado (seed " + seed + ")");
        }
    }

    @Test
    @DisplayName("BB02 — Build equilibrada chega às Cavernas e vence o Cavaleiro Profanado no andar 10")
    void balancedBeatsKnight() {
        int wins = 0;
        for (long seed = 1002; seed <= 1004; seed++) {
            BalanceBot.RunResult run = new BalanceBot(BalanceBot.Profile.BALANCED, seed).play(10);
            if (run.floors.size() == 10 && !run.floors.get(9).died && run.floors.get(9).bossSeconds > 0) {
                wins++;
            }
        }
        assertTrue(wins >= 2, "vitórias contra o Cavaleiro: " + wins + "/3");
    }
}
