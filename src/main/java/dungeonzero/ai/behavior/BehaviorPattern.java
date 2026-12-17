package dungeonzero.ai.behavior;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Sequência repetitiva de ações identificada na memória imediata.
 *
 * @param tokens      ações em ordem
 * @param occurrences ocorrências ponderadas pela recência
 * @param confidence  confiança de 0 a 1 (frequência relativa × quantidade de observações)
 */
public record BehaviorPattern(List<ActionToken> tokens, double occurrences, double confidence) {

    public BehaviorPattern {
        tokens = List.copyOf(tokens);
    }

    /** Descrição legível, por exemplo "ataque → recuo". */
    public String describe() {
        return tokens.stream().map(ActionToken::getDisplayName).collect(Collectors.joining(" → "));
    }
}
