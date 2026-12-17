package dungeonzero.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SI01: a IA não acessa informações privadas do jogador. Verifica o bytecode compilado de todas as classes do
 * pacote {@code dungeonzero.ai}: nenhuma referencia lojas, carteira, inventário, efeitos de poções, a Tecelagem
 * nem o Santuário. A IA só conhece o que observa no combate (eventos e entidades da sala).
 */
class AIPrivacyTest {

    private static final List<String> FORBIDDEN = List.of(
            "dungeonzero/shop/", "dungeonzero/items/Wallet", "dungeonzero/items/Inventory",
            "dungeonzero/entities/PlayerBuffs", "dungeonzero/combat/ResonanceLoadout",
            "dungeonzero/combat/ResonanceWeavingSystem", "dungeonzero/combat/ResonanceEnchantment",
            "dungeonzero/entities/npc/", "dungeonzero/entities/pets/", "getGold", "getWallet", "getInventory",
            "getBuffs", "isSafeZone", "getSafeZone");

    @Test
    @DisplayName("SI01 — A IA não acessa ouro, inventário, compras, estoques, modificações nem o Santuário")
    void noPrivateAccess() throws IOException, URISyntaxException {
        Path root = Path.of(AISystem.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path aiDir = root.resolve("dungeonzero/ai");
        assertTrue(Files.isDirectory(aiDir));
        List<Path> classes;
        try (Stream<Path> files = Files.walk(aiDir)) {
            classes = files.filter(p -> p.toString().endsWith(".class")).toList();
        }
        assertTrue(classes.size() > 20, "classes da IA encontradas");
        for (Path file : classes) {
            String bytes = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
            for (String forbidden : FORBIDDEN) {
                assertFalse(bytes.contains(forbidden), file.getFileName() + " referencia " + forbidden);
            }
        }
    }
}
