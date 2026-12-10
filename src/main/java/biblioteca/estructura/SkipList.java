package biblioteca.estructura;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.function.Function;

/**
 * Skip List (lista de saltos) genérica, implementada desde cero.
 *
 * <p>Es un diccionario ordenado: guarda pares clave-valor sin claves repetidas y
 * mantenidos en orden según un {@link Comparator}. El nivel 0 es una lista enlazada
 * ordenada con todos los elementos; cada nivel superior contiene, en promedio, una
 * fracción {@code p} de los nodos del nivel anterior y funciona como "vía rápida"
 * para saltar varios nodos a la vez (Pugh, 1990).</p>
 *
 * <p>Complejidad esperada: buscar, insertar y eliminar en O(log n); recorrer en O(n).
 * Peor caso (alturas muy desfavorables): O(n). Espacio esperado: O(n).</p>
 *
 * <p>Además de las operaciones básicas, la clase cuenta las comparaciones de claves y
 * permite registrar el recorrido de una búsqueda ({@link #trace}) y dibujar los niveles
 * ({@link #toLevelDiagram}), para mostrar cómo trabajan los niveles.</p>
 *
 * @param <K> tipo de la clave (define el orden)
 * @param <V> tipo del valor guardado
 */
public class SkipList<K, V> implements Iterable<V> {
    /** Nivel máximo por defecto: suficiente para millones de elementos con p = 0.5. */
    public static final int DEFAULT_MAX_LEVEL = 24;
    /** Probabilidad de que un nodo suba al siguiente nivel. */
    public static final double DEFAULT_PROBABILITY = 0.5;
    private static final int MAX_LABEL_LENGTH = 24;

    private final Comparator<? super K> comparator;
    private final int maxLevel;
    private final double probability;
    private final Random random;
    private final SkipListNode<K, V> head;
    /** Índice del nivel más alto en uso (0 = solo el nivel base). */
    private int topLevel;
    private int size;
    private long comparisons;

    public SkipList(Comparator<? super K> comparator) {
        this(comparator, DEFAULT_MAX_LEVEL, DEFAULT_PROBABILITY, new Random());
    }

    /**
     * @param comparator  orden de las claves
     * @param maxLevel    cantidad máxima de niveles (al menos 1)
     * @param probability probabilidad de subir de nivel, entre 0 y 1 exclusivo
     * @param random      generador de alturas (con semilla fija se obtienen resultados repetibles)
     */
    public SkipList(Comparator<? super K> comparator, int maxLevel, double probability, Random random) {
        if (comparator == null) {
            throw new IllegalArgumentException("El comparador no puede ser null.");
        }
        if (maxLevel < 1) {
            throw new IllegalArgumentException("El nivel máximo debe ser al menos 1.");
        }
        if (!(probability > 0.0 && probability < 1.0)) {
            throw new IllegalArgumentException("La probabilidad debe estar entre 0 y 1 (sin incluirlos).");
        }
        if (random == null) {
            throw new IllegalArgumentException("El generador aleatorio no puede ser null.");
        }
        this.comparator = comparator;
        this.maxLevel = maxLevel;
        this.probability = probability;
        this.random = random;
        this.head = new SkipListNode<>(null, null, maxLevel);
    }

    /** Skip List que ordena por el orden natural de las claves. */
    public static <K extends Comparable<? super K>, V> SkipList<K, V> naturalOrder() {
        return new SkipList<>(Comparator.<K>naturalOrder());
    }

    /** Skip List con orden natural y semilla fija (resultados repetibles). */
    public static <K extends Comparable<? super K>, V> SkipList<K, V> naturalOrder(long seed) {
        return new SkipList<>(Comparator.<K>naturalOrder(), DEFAULT_MAX_LEVEL, DEFAULT_PROBABILITY, new Random(seed));
    }

    // ------------------------------------------------------------------ operaciones básicas

    /**
     * Agrega un elemento manteniendo el orden.
     *
     * @return la altura que se sorteó para el nuevo nodo (en cuántos niveles quedó enlazado)
     * @throws IllegalArgumentException si la clave o el valor son null, o si la clave ya existe
     */
    public int insert(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("El valor no puede ser null.");
        }
        SkipListNode<K, V>[] update = newNodeArray(maxLevel);
        SkipListNode<K, V> candidate = findPredecessors(key, update).getNext(0);
        if (candidate != null && compare(candidate.getKey(), key) == 0) {
            throw new IllegalArgumentException("Ya existe un elemento con la clave " + key + ".");
        }

        int height = randomHeight();
        if (height - 1 > topLevel) {
            for (int level = topLevel + 1; level < height; level++) {
                update[level] = head;
            }
            topLevel = height - 1;
        }
        SkipListNode<K, V> node = new SkipListNode<>(key, value, height);
        for (int level = 0; level < height; level++) {
            node.setNext(level, update[level].getNext(level));
            update[level].setNext(level, node);
        }
        size++;
        return height;
    }

    /** Busca una clave. Devuelve su valor o {@code null} si no existe. */
    public V get(K key) {
        requireKey(key);
        SkipListNode<K, V> node = findPredecessors(key, null).getNext(0);
        return node != null && compare(node.getKey(), key) == 0 ? node.getValue() : null;
    }

    public boolean contains(K key) {
        return get(key) != null;
    }

    /**
     * Elimina una clave y reconecta los enlaces de todos los niveles donde aparecía.
     *
     * @return el valor eliminado, o {@code null} si la clave no existía
     */
    public V remove(K key) {
        requireKey(key);
        SkipListNode<K, V>[] update = newNodeArray(maxLevel);
        SkipListNode<K, V> target = findPredecessors(key, update).getNext(0);
        if (target == null || compare(target.getKey(), key) != 0) {
            return null;
        }
        for (int level = 0; level < target.getHeight(); level++) {
            update[level].setNext(level, target.getNext(level));
        }
        while (topLevel > 0 && head.getNext(topLevel) == null) {
            topLevel--;
        }
        size--;
        return target.getValue();
    }

    /** Altura del nodo con esa clave, o -1 si no existe. */
    public int heightOf(K key) {
        requireKey(key);
        SkipListNode<K, V> node = findPredecessors(key, null).getNext(0);
        return node != null && compare(node.getKey(), key) == 0 ? node.getHeight() : -1;
    }

    /**
     * Elementos con clave dentro de [from, to], ambos incluidos, en orden.
     * Usa los niveles para llegar a {@code from} y luego recorre el nivel 0: O(log n + k).
     */
    public List<V> range(K from, K to) {
        requireKey(from);
        requireKey(to);
        if (compare(from, to) > 0) {
            throw new IllegalArgumentException("El límite inferior es mayor que el superior.");
        }
        List<V> result = new ArrayList<>();
        SkipListNode<K, V> node = findPredecessors(from, null).getNext(0);
        while (node != null && compare(node.getKey(), to) <= 0) {
            result.add(node.getValue());
            node = node.getNext(0);
        }
        return result;
    }

    /** Todos los valores en orden (recorrido del nivel 0). */
    public List<V> values() {
        List<V> result = new ArrayList<>(size);
        for (SkipListNode<K, V> node = head.getNext(0); node != null; node = node.getNext(0)) {
            result.add(node.getValue());
        }
        return result;
    }

    /** Todas las claves en orden. */
    public List<K> keys() {
        List<K> result = new ArrayList<>(size);
        for (SkipListNode<K, V> node = head.getNext(0); node != null; node = node.getNext(0)) {
            result.add(node.getKey());
        }
        return result;
    }

    /** Recorre los valores en orden. El iterador no permite eliminar. */
    @Override
    public Iterator<V> iterator() {
        return new Iterator<V>() {
            private SkipListNode<K, V> current = head.getNext(0);

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public V next() {
                if (current == null) {
                    throw new NoSuchElementException();
                }
                V value = current.getValue();
                current = current.getNext(0);
                return value;
            }
        };
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** Vacía la lista. */
    public void clear() {
        for (int level = 0; level < maxLevel; level++) {
            head.setNext(level, null);
        }
        topLevel = 0;
        size = 0;
    }

    // ------------------------------------------------------------------ niveles y visualización

    /** Cantidad de niveles en uso (1 si la lista está vacía o solo usa el nivel base). */
    public int levelCount() {
        return topLevel + 1;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    public double getProbability() {
        return probability;
    }

    /** Cantidad de nodos enlazados en cada nivel; la posición i corresponde al nivel i. */
    public int[] nodesPerLevel() {
        int[] counts = new int[topLevel + 1];
        for (SkipListNode<K, V> node = head.getNext(0); node != null; node = node.getNext(0)) {
            for (int level = 0; level < node.getHeight(); level++) {
                counts[level]++;
            }
        }
        return counts;
    }

    /**
     * Busca registrando el recorrido nivel por nivel. La búsqueda termina en el primer
     * nodo cuya clave es mayor o igual al objetivo.
     */
    public SearchTrace<K, V> trace(K key) {
        requireKey(key);
        long before = comparisons;
        List<SearchTrace.LevelStep<K>> steps = new ArrayList<>();
        SkipListNode<K, V> current = head;
        SkipListNode<K, V> stopper = null;
        for (int level = topLevel; level >= 0; level--) {
            K start = current.getKey();
            List<K> advanced = new ArrayList<>();
            current = advance(current, level, key, stopper, advanced);
            SkipListNode<K, V> blocker = current.getNext(level);
            stopper = blocker;
            steps.add(new SearchTrace.LevelStep<>(level, start, advanced, blocker == null ? null : blocker.getKey()));
        }
        SkipListNode<K, V> landed = current.getNext(0);
        boolean exact = landed != null && compare(landed.getKey(), key) == 0;
        return new SearchTrace<>(key, steps,
                landed == null ? null : landed.getKey(),
                landed == null ? null : landed.getValue(),
                exact, comparisons - before);
    }

    /**
     * Comparaciones que haría la misma búsqueda usando <b>solo el nivel 0</b>, es decir,
     * como en una lista enlazada ordenada común. Sirve para comparar contra {@link #trace}.
     */
    public long linearSearchComparisons(K key) {
        requireKey(key);
        long before = comparisons;
        SkipListNode<K, V> current = head;
        while (current.getNext(0) != null && compare(current.getNext(0).getKey(), key) < 0) {
            current = current.getNext(0);
        }
        SkipListNode<K, V> landed = current.getNext(0);
        if (landed != null) {
            compare(landed.getKey(), key);
        }
        return comparisons - before;
    }

    /**
     * Dibuja los niveles en texto, en vertical: cada fila es un nodo (en orden) y cada
     * columna es un nivel. {@code [o]} indica que el nodo está enlazado en ese nivel y
     * {@code |} que el enlace de ese nivel pasa de largo hacia un nodo de más abajo.
     *
     * <pre>
     *                Nivel: 0   1   2
     *    HEAD              [o]-[o]-[o]
     *    Bad Guy           [o]  |   |     altura 1
     *    Hey Jude          [o]-[o]-[o]    altura 3
     *    Lose Yourself     [o]  |   |     altura 1
     *    Numb              [o]-[o]  |     altura 2
     *    NULL               v   v   v
     * </pre>
     *
     * @param labeler   convierte una clave en la etiqueta de la fila
     * @param maxRows   máximo de nodos a dibujar; si hay más se muestra una ventana
     * @param highlight clave a resaltar con {@code >>} (la ventana se centra en ella), o {@code null}
     */
    public String toLevelDiagram(Function<? super K, String> labeler, int maxRows, K highlight) {
        if (labeler == null) {
            throw new IllegalArgumentException("La función de etiquetas no puede ser null.");
        }
        if (maxRows < 1) {
            throw new IllegalArgumentException("Debe mostrarse al menos una fila.");
        }
        List<SkipListNode<K, V>> nodes = new ArrayList<>(size);
        int highlightIndex = -1;
        for (SkipListNode<K, V> node = head.getNext(0); node != null; node = node.getNext(0)) {
            if (highlight != null && highlightIndex < 0 && comparator.compare(node.getKey(), highlight) == 0) {
                highlightIndex = nodes.size();
            }
            nodes.add(node);
        }
        int from = 0;
        if (nodes.size() > maxRows && highlightIndex >= 0) {
            from = Math.max(0, Math.min(highlightIndex - maxRows / 2, nodes.size() - maxRows));
        }
        int to = Math.min(nodes.size(), from + maxRows);

        int width = 4;
        String[] labels = new String[to - from];
        for (int i = from; i < to; i++) {
            labels[i - from] = shorten(String.valueOf(labeler.apply(nodes.get(i).getKey())));
            width = Math.max(width, labels[i - from].length());
        }
        int levels = topLevel + 1;
        StringBuilder sb = new StringBuilder();
        sb.append("   ").append(padRight("", width)).append("  Nivel:");
        for (int level = 0; level < levels; level++) {
            sb.append(String.format("%2d  ", level));
        }
        sb.setLength(sb.length() - 2);
        sb.append('\n');
        appendRow(sb, "   ", padRight("HEAD", width), levels, levels, "");
        if (from > 0) {
            appendRow(sb, "   ", padRight("... (" + from + " más)", width), levels, 0, "");
        }
        for (int i = from; i < to; i++) {
            int height = nodes.get(i).getHeight();
            appendRow(sb, i == highlightIndex ? ">> " : "   ", padRight(labels[i - from], width),
                    levels, height, "   altura " + height);
        }
        if (to < nodes.size()) {
            appendRow(sb, "   ", padRight("... (" + (nodes.size() - to) + " más)", width), levels, 0, "");
        }
        sb.append("   ").append(padRight("NULL", width)).append("        ");
        for (int level = 0; level < levels; level++) {
            sb.append(" v  ");
        }
        return sb.toString().replaceAll("\\s+$", "") + "\n";
    }

    /** Diagrama de niveles sin resaltar ningún nodo. */
    public String toLevelDiagram(Function<? super K, String> labeler, int maxRows) {
        return toLevelDiagram(labeler, maxRows, null);
    }

    /** Una fila del diagrama: el nodo ocupa {@code height} niveles; en los demás pasa la línea "|". */
    private static void appendRow(StringBuilder sb, String marker, String label, int levels, int height, String note) {
        sb.append(marker).append(label).append("        ");
        for (int level = 0; level < levels; level++) {
            if (level < height) {
                sb.append("[o]").append(level + 1 < height ? "-" : " ");
            } else {
                sb.append(" |  ");
            }
        }
        sb.append(note);
        int end = sb.length();
        while (end > 0 && sb.charAt(end - 1) == ' ') {
            end--;
        }
        sb.setLength(end);
        sb.append('\n');
    }

    // ------------------------------------------------------------------ contador de comparaciones

    /** Comparaciones de claves acumuladas desde la creación o el último reinicio. */
    public long getComparisonCount() {
        return comparisons;
    }

    public void resetComparisonCount() {
        comparisons = 0;
    }

    // ------------------------------------------------------------------ auxiliares

    /**
     * Avanza en un nivel mientras el siguiente nodo sea menor que la clave. Si el siguiente
     * nodo es {@code stopper} (el mismo que ya detuvo la búsqueda en el nivel de arriba),
     * no se vuelve a comparar: ya se sabe que no es menor (optimización de Pugh).
     */
    private SkipListNode<K, V> advance(SkipListNode<K, V> from, int level, K key,
                                       SkipListNode<K, V> stopper, List<K> visited) {
        SkipListNode<K, V> current = from;
        while (current.getNext(level) != null && current.getNext(level) != stopper
                && compare(current.getNext(level).getKey(), key) < 0) {
            current = current.getNext(level);
            if (visited != null) {
                visited.add(current.getKey());
            }
        }
        return current;
    }

    /**
     * Baja por los niveles desde el más alto. En cada nivel avanza mientras el siguiente
     * nodo sea menor que la clave; al no poder avanzar, guarda el nodo en {@code update}
     * (si no es null) y baja un nivel. Devuelve el último nodo menor que la clave en el nivel 0.
     */
    private SkipListNode<K, V> findPredecessors(K key, SkipListNode<K, V>[] update) {
        SkipListNode<K, V> current = head;
        SkipListNode<K, V> stopper = null;
        for (int level = topLevel; level >= 0; level--) {
            current = advance(current, level, key, stopper, null);
            stopper = current.getNext(level);
            if (update != null) {
                update[level] = current;
            }
        }
        return current;
    }

    /** Altura aleatoria: empieza en 1 y sube con probabilidad p, hasta el máximo ("lanzar monedas"). */
    private int randomHeight() {
        int height = 1;
        while (height < maxLevel && random.nextDouble() < probability) {
            height++;
        }
        return height;
    }

    private int compare(K a, K b) {
        comparisons++;
        return comparator.compare(a, b);
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("La clave no puede ser null.");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <K, V> SkipListNode<K, V>[] newNodeArray(int length) {
        return (SkipListNode<K, V>[]) new SkipListNode[length];
    }

    private static String shorten(String text) {
        return text.length() <= MAX_LABEL_LENGTH ? text : text.substring(0, MAX_LABEL_LENGTH - 1) + "~";
    }

    private static String padRight(String text, int width) {
        return text.length() >= width ? text : text + " ".repeat(width - text.length());
    }
}
