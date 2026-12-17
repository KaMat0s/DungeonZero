package dungeonzero.systems;

import dungeonzero.shop.MerchantId;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Falas contextuais dos mercadores. Nunca repete a mesma fala duas vezes seguidas para o mesmo mercador e
 * contexto; o primeiro encontro de cada partida usa as falas de apresentação. Sorteios reprodutíveis pela seed.
 */
public final class DialogueSystem {

    /** Situações com falas próprias. */
    public enum Context {
        FIRST_MEETING, OPENING, PURCHASE, NOT_ENOUGH_GOLD, SALE, NOT_ACCEPTED, CONVERSATION, LOW_HP,
        FAREWELL, PET
    }

    private static final Map<MerchantId, Map<Context, List<String>>> LINES = new EnumMap<>(MerchantId.class);

    static {
        Map<Context, List<String>> chloe = new EnumMap<>(Context.class);
        chloe.put(Context.FIRST_MEETING, List.of(
                "Chloe. Eu faço armas. Você tenta não morrer usando elas.",
                "Se chegou até aqui com essa arma, você tem sorte. Ou péssimo gosto."));
        chloe.put(Context.OPENING, List.of(
                "Não vendo milagres. Vendo aço.",
                "Quer velocidade, força ou algo que faça um estrago bonito?",
                "Escolha direito. Uma boa lâmina pode salvar sua vida."));
        chloe.put(Context.PURCHASE, List.of(
                "Boa escolha. Agora faça valer o ouro.",
                "Espero que saiba usar isso.",
                "Finalmente alguém com bom gosto."));
        chloe.put(Context.NOT_ENOUGH_GOLD, List.of(
                "O aço não é de graça.",
                "Carisma não afia espadas."));
        chloe.put(Context.SALE, List.of(
                "Aço usado ainda é aço. Eu fico com ele.",
                "Vou dar um jeito nisso na bigorna."));
        chloe.put(Context.NOT_ACCEPTED, List.of(
                "Eu compro metal, não frascos. Fale com o Luke."));
        chloe.put(Context.CONVERSATION, List.of(
                "Luke fala demais, mas as poções dele funcionam.",
                "Chrys transforma magia em arte. Eu prefiro algo que possa cortar."));
        chloe.put(Context.FAREWELL, List.of(
                "Volte viva ou vivo. Tanto faz, desde que volte.",
                "Se quebrar, não diga que fui eu quem vendeu."));
        LINES.put(MerchantId.CHLOE, chloe);

        Map<Context, List<String>> luke = new EnumMap<>(Context.class);
        luke.put(Context.FIRST_MEETING, List.of(
                "Ora, ora… alguém bonito e ainda respirando. Que raridade!",
                "Bem-vindo ao meu caldeirão, querido. Aqui até a morte precisa esperar na fila."));
        luke.put(Context.OPENING, List.of(
                "Cura, força ou velocidade? Tenho de tudo, meu bem.",
                "Minhas poções são poderosas. Meu charme também."));
        luke.put(Context.PURCHASE, List.of(
                "Excelente escolha, querido!",
                "Arrase lá fora!",
                "Volte inteiro. Não quero perder meu cliente favorito."));
        luke.put(Context.NOT_ENOUGH_GOLD, List.of(
                "Meu coração é generoso. Meu estoque, nem tanto.",
                "Elogios ainda não pagam meus ingredientes."));
        luke.put(Context.SALE, List.of(
                "Frascos de volta? Eu reaproveito tudo, querido.",
                "Hum, ainda está lacrada. Fico com ela."));
        luke.put(Context.NOT_ACCEPTED, List.of(
                "Querido, isso aí é coisa para a Chloe. Eu só compro poções."));
        luke.put(Context.LOW_HP, List.of(
                "Pelos deuses! Você precisa de uma poção ou de um abraço. Talvez dos dois.",
                "Sobreviver também faz parte da estratégia, querido."));
        luke.put(Context.CONVERSATION, List.of(
                "Meu ex dizia que eu passava tempo demais preparando poções.",
                "Chloe reclama do cheiro das minhas poções, mas sempre volta para comprar.",
                "Chrys é maravilhosa, mas aquele lagarto continua tentando roubar meus ingredientes."));
        luke.put(Context.FAREWELL, List.of(
                "Volte vivo, meu bem!",
                "Não deixe aqueles monstros estragarem esse rostinho."));
        LINES.put(MerchantId.LUKE, luke);

        Map<Context, List<String>> chrys = new EnumMap<>(Context.class);
        chrys.put(Context.FIRST_MEETING, List.of(
                "Interessante… sua Ressonância carrega marcas de tudo que você enfrentou.",
                "Meu nome é Chrys. Eu trabalho com forças que a maioria prefere não compreender."));
        chrys.put(Context.OPENING, List.of(
                "Chloe molda o aço. Luke transforma ingredientes. Eu altero aquilo que não pode ser tocado.",
                "Toda frequência possui possibilidades que você ainda não descobriu.",
                "O poder raramente vem sem consequências."));
        chrys.put(Context.PURCHASE, List.of(
                "Uma escolha interessante. Estou curiosa para descobrir como irá utilizá-la.",
                "A Ressonância não muda apenas sua força. Muda suas possibilidades.",
                "O verdadeiro poder está em compreender o que você acabou de aceitar."));
        chrys.put(Context.NOT_ENOUGH_GOLD, List.of(
                "Até o conhecimento possui seu preço.",
                "As frequências são gratuitas. Meu trabalho, infelizmente, não."));
        chrys.put(Context.NOT_ACCEPTED, List.of(
                "Eu não compro objetos. Só trabalho com aquilo que não pode ser tocado."));
        chrys.put(Context.CONVERSATION, List.of(
                "Chloe confia no aço. Luke confia nas próprias poções. Ambos possuem suas razões.",
                "Luke insiste que meu companheiro anda roubando ingredientes. Ele não possui provas.",
                "Chloe acredita que magia demais torna as armas pouco confiáveis.",
                "Você não é a única pessoa aprendendo durante essa jornada.",
                "A masmorra observa. Cada movimento seu deixa uma impressão.",
                "Mudar suas estratégias pode ser tão poderoso quanto aprimorar suas habilidades."));
        chrys.put(Context.FAREWELL, List.of(
                "Que suas frequências encontrem harmonia.",
                "Volte quando descobrir algo novo sobre si.",
                "Não permita que a masmorra compreenda você por completo."));
        chrys.put(Context.PET, List.of(
                "Ele parece gostar de você. Isso é raro.",
                "Não se preocupe, ele está bem alimentado.",
                "Ele julga as pessoas melhor do que eu."));
        LINES.put(MerchantId.CHRYS, chrys);
    }

    private Random random = new Random(0);
    private final Map<String, String> lastLine = new HashMap<>();
    private final Set<MerchantId> met = EnumSet.noneOf(MerchantId.class);

    /** Esquece encontros e falas anteriores (nova partida). */
    public void newGame(long seed) {
        random = new Random(seed ^ 0x5DEECE66DL);
        lastLine.clear();
        met.clear();
    }

    /**
     * Fala de abertura da loja: apresentação no primeiro encontro da partida; depois, uma fala de abertura
     * (ou, para o Luke com pouca vida, uma fala de preocupação).
     */
    public String greet(MerchantId merchant, boolean lowHp) {
        if (met.add(merchant)) {
            return line(merchant, Context.FIRST_MEETING);
        }
        if (lowHp && has(merchant, Context.LOW_HP)) {
            return line(merchant, Context.LOW_HP);
        }
        return line(merchant, Context.OPENING);
    }

    public boolean hasMet(MerchantId merchant) {
        return met.contains(merchant);
    }

    public static boolean has(MerchantId merchant, Context context) {
        List<String> lines = LINES.get(merchant).get(context);
        return lines != null && !lines.isEmpty();
    }

    /** Todas as falas de um contexto (catálogo; usado na documentação e nos testes). */
    public static List<String> linesOf(MerchantId merchant, Context context) {
        List<String> lines = LINES.get(merchant).get(context);
        return lines == null ? List.of() : List.copyOf(lines);
    }

    /**
     * Sorteia uma fala do contexto, diferente da última fala do mesmo mercador nesse contexto.
     *
     * @throws IllegalArgumentException se o mercador não tiver falas nesse contexto
     */
    public String line(MerchantId merchant, Context context) {
        List<String> lines = LINES.get(merchant).get(context);
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Sem falas: " + merchant + " " + context);
        }
        String key = merchant + ":" + context;
        String previous = lastLine.get(key);
        List<String> options = new ArrayList<>(lines);
        if (options.size() > 1 && previous != null) {
            options.remove(previous);
        }
        String chosen = options.get(random.nextInt(options.size()));
        lastLine.put(key, chosen);
        return chosen;
    }
}
