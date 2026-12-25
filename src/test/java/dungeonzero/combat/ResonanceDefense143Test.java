package dungeonzero.combat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RD01–RD04 (1.4.3, §7) — Prioridade defensiva: só a esquiva perfeita precisa descarta o vermelho pendente e abre o
 * caminho do Véu Glacial; a esquiva perfeita comum e o bloqueio perfeito combinam como antes. Nenhum multiplicador
 * mudou (ResonanceTuning142Test RS01).
 */
class ResonanceDefense143Test {

    private ResonanceSystem resonance;
    private final List<String> log = new ArrayList<>();

    @BeforeEach
    void setUp() {
        log.clear();
        resonance = new ResonanceSystem(ResonanceConfig.DEFAULT, new ResonanceListener() {
            @Override
            public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
                log.add("gen:" + type);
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
            }

            @Override
            public void onAbilityConsumed(ResonanceCombination combination) {
            }
        });
    }

    private void red() {
        for (int i = 0; i < ResonanceConfig.DEFAULT.redHitsRequired(); i++) {
            resonance.onValidAttack();
            resonance.update(0.3);
        }
        assertTrue(resonance.getState().isActive(ResonanceType.RED), "vermelho ativo");
    }

    @Test
    @DisplayName("RD01 — Esquiva perfeita PRECISA com vermelho ativo: descarta o vermelho, guarda o azul e o bloqueio seguinte forma o Véu Glacial")
    void preciseDodgeOpensVeil() {
        red();
        resonance.markNextStable();
        resonance.onPerfectDodge();
        assertFalse(resonance.getState().isActive(ResonanceType.RED));
        assertTrue(resonance.getState().isActive(ResonanceType.BLUE));
        assertNull(resonance.getState().getPrepared(), "não virou Ruptura");
        assertEquals(1, resonance.getDefensivePriorities());
        resonance.onPerfectBlock(77L);
        assertEquals(ResonanceCombination.GLACIAL_VEIL, resonance.getState().getPrepared());
    }

    @Test
    @DisplayName("RD02 — Esquiva perfeita comum com vermelho ativo continua formando a Ruptura Carmesim")
    void commonPerfectDodgeStillRupture() {
        red();
        resonance.onPerfectDodge();
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, resonance.getState().getPrepared());
        assertEquals(0, resonance.getDefensivePriorities());
    }

    @Test
    @DisplayName("RD03 — Bloqueio perfeito com vermelho ativo continua formando o Colapso Titânico (a prioridade é só da esquiva precisa)")
    void perfectBlockStillCollapse() {
        red();
        resonance.onPerfectBlock(5L);
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, resonance.getState().getPrepared());
        assertEquals(0, resonance.getDefensivePriorities());
    }

    @Test
    @DisplayName("RD04 — Sem vermelho ativo a esquiva precisa só gera o azul estável (nada é descartado)")
    void noRedNothingDiscarded() {
        resonance.markNextStable();
        resonance.onPerfectDodge();
        assertTrue(resonance.getState().isActive(ResonanceType.BLUE));
        assertEquals(0, resonance.getDefensivePriorities());
        assertTrue(log.contains("gen:BLUE"));
    }
}
