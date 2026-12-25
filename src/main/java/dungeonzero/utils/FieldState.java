package dungeonzero.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Grava e restaura o <b>estado lógico</b> de um objeto do jogo como texto (chave=valor), sem serializar objetos:
 * só os campos de dados da própria classe e das superclasses do jogo — números, booleanos, textos, enums, records
 * de números (ex.: perfil do jogador), e mapas com chave enum e valor número ou vetor de inteiros (ex.: contagens
 * por estratégia). Referências a outros objetos (sala, jogador, imagens, configuração) ficam de fora, a menos que a
 * classe delas esteja em {@code nested}, quando são gravadas por dentro (ex.: a memória da IA).
 * <p>
 * Campos {@code static} e campos {@code final} de tipo simples (constantes) são ignorados. Ao restaurar, chaves que
 * faltam ou com valor inválido deixam o campo como está (salvos de versões anteriores continuam funcionando).
 */
public final class FieldState {

    private FieldState() {
    }

    public static void export(Object target, String prefix, Properties out) {
        export(target, prefix, out, Set.of());
    }

    public static void export(Object target, String prefix, Properties out, Set<Class<?>> nested) {
        if (target == null) {
            return;
        }
        for (Field f : fields(target.getClass())) {
            try {
                Object value = f.get(target);
                String key = prefix + f.getName();
                if (value != null && nested.contains(f.getType())) {
                    export(value, key + ".", out, nested);
                    continue;
                }
                String text = encode(f.getType(), value);
                if (text != null) {
                    out.setProperty(key, text);
                }
            } catch (IllegalAccessException | RuntimeException ignored) {
                // Campo inacessível: fica fora do salvo.
            }
        }
    }

    public static void restore(Object target, String prefix, Properties in) {
        restore(target, prefix, in, Set.of());
    }

    public static void restore(Object target, String prefix, Properties in, Set<Class<?>> nested) {
        if (target == null || in == null) {
            return;
        }
        for (Field f : fields(target.getClass())) {
            String key = prefix + f.getName();
            try {
                if (nested.contains(f.getType())) {
                    Object value = f.get(target);
                    if (value != null) {
                        restore(value, key + ".", in, nested);
                    }
                    continue;
                }
                String text = in.getProperty(key);
                if (text == null) {
                    continue;
                }
                apply(target, f, text);
            } catch (IllegalAccessException | RuntimeException ignored) {
                // Valor inválido ou de outra versão: o campo fica como está.
            }
        }
    }

    /** Grava só os campos nomeados (ex.: tempos de recarga do jogador, sem o golpe em andamento). */
    public static void exportNamed(Object target, String prefix, Properties out, String... names) {
        Set<String> wanted = Set.of(names);
        for (Field f : fields(target.getClass())) {
            if (wanted.contains(f.getName())) {
                try {
                    String text = encode(f.getType(), f.get(target));
                    if (text != null) {
                        out.setProperty(prefix + f.getName(), text);
                    }
                } catch (IllegalAccessException | RuntimeException ignored) {
                    // Fica fora do salvo.
                }
            }
        }
    }

    // ---------- campos ----------

    private static List<Field> fields(Class<?> type) {
        List<Field> out = new ArrayList<>();
        for (Class<?> c = type; c != null && c.getName().startsWith("dungeonzero."); c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                int mod = f.getModifiers();
                if (Modifier.isStatic(mod) || f.isSynthetic() || Modifier.isTransient(mod)) {
                    continue; // 1.4.4: transient = estado só da sessão (ex.: ids de golpes já contados), não vai ao disco
                }
                if (Modifier.isFinal(mod) && !Map.class.isAssignableFrom(f.getType()) && !f.getType().isArray()
                        && !f.getType().getName().startsWith("dungeonzero.")) {
                    continue; // constantes e referências fixas
                }
                f.setAccessible(true);
                out.add(f);
            }
        }
        return out;
    }

    // ---------- codificação ----------

    private static String encode(Class<?> type, Object value) {
        if (type.isPrimitive() || value instanceof Number || value instanceof Boolean) {
            return value == null ? null : String.valueOf(value);
        }
        if (type == String.class) {
            return value == null ? "" : "s:" + value;
        }
        if (type.isEnum()) {
            return value == null ? "-" : ((Enum<?>) value).name();
        }
        if (type.isRecord() && value != null) {
            StringBuilder sb = new StringBuilder("r:");
            for (RecordComponent rc : type.getRecordComponents()) {
                if (!rc.getType().isPrimitive()) {
                    return null;
                }
                try {
                    sb.append(sb.length() == 2 ? "" : ",").append(rc.getAccessor().invoke(value));
                } catch (ReflectiveOperationException e) {
                    return null;
                }
            }
            return sb.toString();
        }
        if (value instanceof double[] arr) {
            return "d:" + joinDoubles(arr);
        }
        if (value instanceof int[] arr) {
            StringBuilder sb = new StringBuilder("i:");
            for (int i = 0; i < arr.length; i++) {
                sb.append(i == 0 ? "" : ",").append(arr[i]);
            }
            return sb.toString();
        }
        if (value instanceof double[][] grid) {
            StringBuilder sb = new StringBuilder("dd:");
            for (int i = 0; i < grid.length; i++) {
                sb.append(i == 0 ? "" : ";").append(joinDoubles(grid[i]));
            }
            return sb.toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("m:");
            for (Map.Entry<?, ?> e : map.entrySet()) {
                String keyText;
                if (e.getKey() instanceof Enum<?> k) {
                    keyText = k.name();
                } else if (e.getKey() instanceof String k) {
                    keyText = "~" + java.net.URLEncoder.encode(k, java.nio.charset.StandardCharsets.UTF_8);
                } else {
                    return null;
                }
                String v;
                if (e.getValue() instanceof Number || e.getValue() instanceof Boolean) {
                    v = String.valueOf(e.getValue());
                } else if (e.getValue() instanceof int[] arr) {
                    StringBuilder a = new StringBuilder("a");
                    for (int x : arr) {
                        a.append('|').append(x);
                    }
                    v = a.toString();
                } else {
                    return null;
                }
                sb.append(sb.length() == 2 ? "" : ";").append(keyText).append('=').append(v);
            }
            return sb.toString();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void apply(Object target, Field f, String text) throws IllegalAccessException {
        Class<?> t = f.getType();
        if (t == int.class || t == Integer.class) {
            f.set(target, Integer.parseInt(text));
        } else if (t == long.class || t == Long.class) {
            f.set(target, Long.parseLong(text));
        } else if (t == double.class || t == Double.class) {
            f.set(target, Double.parseDouble(text));
        } else if (t == float.class || t == Float.class) {
            f.set(target, Float.parseFloat(text));
        } else if (t == boolean.class || t == Boolean.class) {
            f.set(target, Boolean.parseBoolean(text));
        } else if (t == String.class) {
            // 1.4.4: texto nulo é gravado vazio e o texto vazio de verdade como "s:" — antes o nulo voltava como "" e a
            // gravação seguinte já não era igual à anterior (achado na ida e volta do Persistence144Test)
            f.set(target, text.startsWith("s:") ? text.substring(2) : text.isEmpty() ? null : text);
        } else if (t.isEnum()) {
            f.set(target, "-".equals(text) ? null : Enum.valueOf((Class<Enum>) t, text));
        } else if (t.isRecord() && text.startsWith("r:")) {
            RecordComponent[] rc = t.getRecordComponents();
            String[] parts = text.substring(2).split(",");
            if (parts.length != rc.length) {
                return;
            }
            Object[] args = new Object[rc.length];
            Class<?>[] types = new Class<?>[rc.length];
            for (int i = 0; i < rc.length; i++) {
                types[i] = rc[i].getType();
                args[i] = parsePrimitive(types[i], parts[i]);
            }
            try {
                f.set(target, t.getDeclaredConstructor(types).newInstance(args));
            } catch (ReflectiveOperationException e) {
                // Formato de outra versão: mantém o valor atual.
            }
        } else if (t == double[].class && text.startsWith("d:")) {
            copyDoubles((double[]) f.get(target), text.substring(2));
        } else if (t == int[].class && text.startsWith("i:")) {
            int[] arr = (int[]) f.get(target);
            String[] parts = text.substring(2).split(",");
            for (int i = 0; arr != null && i < arr.length && i < parts.length && !parts[i].isEmpty(); i++) {
                arr[i] = Integer.parseInt(parts[i]);
            }
        } else if (t == double[][].class && text.startsWith("dd:")) {
            double[][] grid = (double[][]) f.get(target);
            String[] rows = text.substring(3).split(";", -1);
            for (int i = 0; grid != null && i < grid.length && i < rows.length; i++) {
                copyDoubles(grid[i], rows[i]);
            }
        } else if (Map.class.isAssignableFrom(t) && text.startsWith("m:")) {
            Map map = (Map) f.get(target);
            if (map == null) {
                return;
            }
            Class<?> keyType = enumKeyType(map, f);
            boolean textKeys = keyType == null && isStringKeyed(f);
            if (keyType == null && !textKeys) {
                return;
            }
            Object sample = map.isEmpty() ? null : map.values().iterator().next();
            map.clear();
            if (text.length() == 2) {
                return;
            }
            for (String entry : text.substring(2).split(";")) {
                String[] kv = entry.split("=", 2);
                Object key = textKeys
                        ? java.net.URLDecoder.decode(kv[0].substring(1), java.nio.charset.StandardCharsets.UTF_8)
                        : Enum.valueOf((Class<Enum>) keyType, kv[0]);
                map.put(key, decodeMapValue(kv[1], sample));
            }
        }
    }

    private static String joinDoubles(double[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            sb.append(i == 0 ? "" : ",").append(arr[i]);
        }
        return sb.toString();
    }

    private static void copyDoubles(double[] arr, String text) {
        if (arr == null || text.isEmpty()) {
            return;
        }
        String[] parts = text.split(",");
        for (int i = 0; i < arr.length && i < parts.length; i++) {
            arr[i] = Double.parseDouble(parts[i]);
        }
    }

    private static Object decodeMapValue(String v, Object sample) {
        if (v.startsWith("a")) {
            String[] parts = v.split("\\|");
            int[] arr = new int[parts.length - 1];
            for (int i = 1; i < parts.length; i++) {
                arr[i - 1] = Integer.parseInt(parts[i]);
            }
            return arr;
        }
        if (sample instanceof Integer || (!v.contains(".") && !v.contains("E") && sample == null && isInt(v))) {
            return Integer.parseInt(v);
        }
        if ("true".equals(v) || "false".equals(v)) {
            return Boolean.parseBoolean(v);
        }
        return Double.parseDouble(v);
    }

    private static boolean isInt(String v) {
        try {
            Integer.parseInt(v);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isStringKeyed(Field f) {
        return f.getGenericType() instanceof java.lang.reflect.ParameterizedType p
                && p.getActualTypeArguments()[0] == String.class;
    }

    /** Tipo enum da chave do mapa (pelo EnumMap ou pelo tipo genérico declarado). */
    private static Class<?> enumKeyType(Map<?, ?> map, Field f) {
        if (!map.isEmpty() && map.keySet().iterator().next() instanceof Enum<?> e) {
            return e.getDeclaringClass();
        }
        if (f.getGenericType() instanceof java.lang.reflect.ParameterizedType p
                && p.getActualTypeArguments()[0] instanceof Class<?> k && k.isEnum()) {
            return k;
        }
        return null;
    }

    private static Object parsePrimitive(Class<?> t, String v) {
        if (t == int.class) {
            return Integer.parseInt(v);
        }
        if (t == long.class) {
            return Long.parseLong(v);
        }
        if (t == boolean.class) {
            return Boolean.parseBoolean(v);
        }
        if (t == float.class) {
            return Float.parseFloat(v);
        }
        return Double.parseDouble(v);
    }

    /** Copia as entradas com o prefixo dado (para gravar/ler um bloco do salvo). */
    public static Properties slice(Properties all, String prefix) {
        Properties out = new Properties();
        for (String k : all.stringPropertyNames()) {
            if (k.startsWith(prefix)) {
                out.setProperty(k, all.getProperty(k));
            }
        }
        return out;
    }

    /** Une coleções de chaves (ajuda nos testes). */
    public static int count(Properties p, Collection<String> prefixes) {
        int n = 0;
        for (String k : p.stringPropertyNames()) {
            for (String pre : prefixes) {
                if (k.startsWith(pre)) {
                    n++;
                    break;
                }
            }
        }
        return n;
    }
}
