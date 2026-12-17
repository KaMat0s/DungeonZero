package dungeonzero.combat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regras da Ressonância isoladas do resto do jogo.
 */
class ResonanceSystemTest {

    private ResonanceSystem resonance;
    private final List<String> log = new ArrayList<>();

    @BeforeEach
    void setUp() {
        log.clear();
        resonance = new ResonanceSystem(ResonanceConfig.DEFAULT, new ResonanceListener() {
            @Override
            public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
                log.add((renewed ? "renew:" : "gen:") + type);
            }

            @Override
            public void onFrequencyExpired(ResonanceType type) {
                log.add("expire:" + type);
            }

            @Override
            public void onCombined(ResonanceCombination combination) {
                log.add("combine:" + combination);
            }

            @Override
            public void onAbilityExpired(ResonanceCombination combination) {
                log.add("abilityExpire:" + combination);
            }

            @Override
            public void onAbilityConsumed(ResonanceCombination combination) {
                log.add("consume:" + combination);
            }
        });
    }

    private void red() {
        for (int i = 0; i < 3; i++) {
            resonance.onValidAttack();
            resonance.update(0.5);
        }
    }

    private void gray() {
        resonance.onBlock(1001);
        resonance.update(0.5);
        resonance.onBlock(1002);
    }

    private ResonanceState state() {
        return resonance.getState();
    }

    @Test
    @DisplayName("R01 — Três ataques válidos geram Ressonância Vermelha")
    void threeValidAttacksGenerateRed() {
        resonance.onValidAttack();
        resonance.onValidAttack();
        assertFalse(state().isActive(ResonanceType.RED));
        assertEquals(2, resonance.getTracker().getAttackStreak());
        resonance.onValidAttack();
        assertTrue(state().isActive(ResonanceType.RED));
        assertEquals(0, resonance.getTracker().getAttackStreak());
        assertEquals(List.of("gen:RED"), log);
    }

    @Test
    @DisplayName("R03 — Intervalo maior que 2 s reinicia a sequência")
    void intervalResetsStreak() {
        resonance.onValidAttack();
        resonance.onValidAttack();
        resonance.update(2.05);
        assertEquals(0, resonance.getTracker().getAttackStreak());
        resonance.onValidAttack();
        assertFalse(state().isActive(ResonanceType.RED));
    }

    @Test
    @DisplayName("Intervalo de exatamente 1,9 s mantém a sequência")
    void intervalWithinLimitKeepsStreak() {
        resonance.onValidAttack();
        resonance.update(1.9);
        resonance.onValidAttack();
        resonance.update(1.9);
        resonance.onValidAttack();
        assertTrue(state().isActive(ResonanceType.RED));
    }

    @Test
    @DisplayName("R04 — Dano não bloqueado reinicia a sequência")
    void unblockedDamageResetsStreak() {
        resonance.onValidAttack();
        resonance.onValidAttack();
        resonance.onUnblockedDamage();
        resonance.onValidAttack();
        assertFalse(state().isActive(ResonanceType.RED));
        assertEquals(1, resonance.getTracker().getAttackStreak());
    }

    @Test
    @DisplayName("R05 — Esquiva perfeita gera Ressonância Azul")
    void perfectDodgeGeneratesBlue() {
        resonance.onPerfectDodge();
        assertTrue(state().isActive(ResonanceType.BLUE));
    }

    @Test
    @DisplayName("R07 — Dois bloqueios distintos em 5 s geram Ressonância Cinza")
    void twoBlocksGenerateGray() {
        resonance.onBlock(10);
        assertFalse(state().isActive(ResonanceType.GRAY));
        assertEquals(1, resonance.getTracker().getBlockProgress());
        resonance.update(4.0);
        resonance.onBlock(11);
        assertTrue(state().isActive(ResonanceType.GRAY));
    }

    @Test
    @DisplayName("Bloqueios fora da janela de 5 s não somam")
    void blocksOutsideWindow() {
        resonance.onBlock(20);
        resonance.update(5.2);
        resonance.onBlock(21);
        assertFalse(state().isActive(ResonanceType.GRAY));
        assertEquals(1, resonance.getTracker().getBlockProgress());
    }

    @Test
    @DisplayName("O mesmo ataque bloqueado não conta duas vezes")
    void sameAttackCountsOnce() {
        resonance.onBlock(30);
        resonance.onBlock(30);
        assertFalse(state().isActive(ResonanceType.GRAY));
        assertEquals(1, resonance.getTracker().getBlockProgress());
    }

    @Test
    @DisplayName("R10 — Vermelha + Azul gera Ruptura Carmesim (frequências consumidas)")
    void redBlueRupture() {
        red();
        resonance.onPerfectDodge();
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, state().getPrepared());
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(10.0, state().getPreparedRemaining(), 1e-9);
    }

    @Test
    @DisplayName("R11 — Azul + Cinza gera Véu Glacial")
    void blueGrayVeil() {
        resonance.onPerfectDodge();
        gray();
        assertEquals(ResonanceCombination.GLACIAL_VEIL, state().getPrepared());
        assertEquals(CombatAction.DODGE, state().getPrepared().getTrigger());
    }

    @Test
    @DisplayName("R12 — Vermelha + Cinza gera Colapso Titânico")
    void redGrayCollapse() {
        gray();
        red();
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, state().getPrepared());
        assertEquals(CombatAction.ATTACK, state().getPrepared().getTrigger());
    }

    @Test
    @DisplayName("R13 — A ordem das frequências não altera a combinação")
    void orderDoesNotMatter() {
        for (ResonanceType a : ResonanceType.values()) {
            for (ResonanceType b : ResonanceType.values()) {
                assertEquals(ResonanceCombination.of(a, b), ResonanceCombination.of(b, a));
            }
        }
        resonance.onPerfectDodge();
        red();
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, state().getPrepared());
    }

    @Test
    @DisplayName("R14 — Frequências iguais não combinam; gerar de novo renova a duração")
    void sameFrequencyRenews() {
        assertNull(ResonanceCombination.of(ResonanceType.RED, ResonanceType.RED));
        resonance.onPerfectDodge();
        resonance.update(5.0);
        assertEquals(3.0, state().getRemaining(ResonanceType.BLUE), 1e-9);
        resonance.onPerfectDodge();
        assertNull(state().getPrepared());
        assertEquals(8.0, state().getRemaining(ResonanceType.BLUE), 1e-9);
        assertEquals(List.of("gen:BLUE", "renew:BLUE"), log);
    }

    @Test
    @DisplayName("R15 — Frequências expiram após 8 s")
    void frequenciesExpire() {
        resonance.onPerfectDodge();
        resonance.update(7.9);
        assertTrue(state().isActive(ResonanceType.BLUE));
        resonance.update(0.2);
        assertFalse(state().isActive(ResonanceType.BLUE));
        assertTrue(log.contains("expire:BLUE"));
    }

    @Test
    @DisplayName("R16 — Habilidade preparada expira após 10 s")
    void abilityExpires() {
        red();
        resonance.onPerfectDodge();
        resonance.update(9.9);
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, state().getPrepared());
        resonance.update(0.2);
        assertNull(state().getPrepared());
        assertTrue(log.contains("abilityExpire:CRIMSON_RUPTURE"));
    }

    @Test
    @DisplayName("R17 — Habilidade é consumida uma única vez e só pela ação correta")
    void abilityConsumedOnce() {
        red();
        resonance.onPerfectDodge();
        assertNull(resonance.consume(CombatAction.DODGE), "Esquiva não ativa a Ruptura");
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, resonance.consume(CombatAction.ATTACK));
        assertNull(resonance.consume(CombatAction.ATTACK));
        assertNull(state().getPrepared());
    }

    @Test
    @DisplayName("R28 — Com habilidade preparada não há novas frequências nem progresso (sem combinações infinitas)")
    void noGenerationWhilePrepared() {
        red();
        resonance.onPerfectDodge();
        for (int i = 0; i < 6; i++) {
            resonance.onValidAttack();
        }
        resonance.onPerfectDodge();
        resonance.onBlock(500);
        resonance.onBlock(501);
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(0, resonance.getTracker().getAttackStreak());
        assertEquals(0, resonance.getTracker().getBlockProgress());
        assertEquals(1, log.stream().filter(s -> s.startsWith("combine")).count());
        resonance.consume(CombatAction.ATTACK);
        resonance.onPerfectDodge();
        assertTrue(state().isActive(ResonanceType.BLUE), "Após o uso, novas frequências voltam a ser geradas");
    }

    @Test
    @DisplayName("reset() descarta frequências, habilidade e progresso")
    void resetClearsEverything() {
        resonance.onValidAttack();
        resonance.onBlock(900);
        red();
        resonance.reset();
        assertNull(state().getPrepared());
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(0, resonance.getTracker().getAttackStreak());
        assertEquals(0, resonance.getTracker().getBlockProgress());
    }

    @Test
    @DisplayName("Configuração rejeita valores inválidos e permite ajustar a janela de esquiva perfeita")
    void configValidation() {
        assertEquals(0.08, ResonanceConfig.DEFAULT.withPerfectDodgeWindow(0.08).perfectDodgeWindow(), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> ResonanceConfig.DEFAULT.withPerfectDodgeWindow(0));
    }
}
