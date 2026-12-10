package biblioteca.benchmark;

import biblioteca.estructura.SkipList;
import biblioteca.estructura.SortedLinkedList;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;

/**
 * Medición de rendimiento: Skip List propia contra dos alternativas.
 *
 * <ul>
 *   <li>{@link SortedLinkedList}: lista enlazada ordenada propia (la Skip List sin niveles), O(n).</li>
 *   <li>{@link TreeMap}: árbol rojo-negro de la biblioteca estándar de Java, O(log n) garantizado.</li>
 * </ul>
 *
 * <p>Para cada tamaño n se insertan n claves enteras distintas en orden aleatorio, se hacen
 * búsquedas de claves existentes y se eliminan claves. Se reporta el tiempo promedio por
 * operación (mediana de varias repeticiones) y el promedio de comparaciones por búsqueda.
 * Los resultados también se guardan en {@code resultados/benchmark.csv} para graficarlos.</p>
 *
 * <p>Uso: {@code mvn -q compile exec:java -Dexec.mainClass=biblioteca.benchmark.Benchmark}
 * (agregue {@code -Dexec.args=--rapido} para una corrida corta).</p>
 */
public class Benchmark {
    private static final int[] SIZES = {1_000, 2_000, 4_000, 8_000, 16_000, 32_000, 64_000, 128_000, 256_000, 512_000};
    private static final int[] QUICK_SIZES = {1_000, 2_000, 4_000, 8_000, 16_000};
    /** La lista enlazada es O(n) por operación: con más elementos tardaría demasiado. */
    private static final int LINKED_LIST_LIMIT = 32_000;
    private static final int OPERATIONS = 10_000;
    private static final int REPETITIONS = 3;

    /** Resultado de una estructura en un tamaño: microsegundos por operación y comparaciones por búsqueda. */
    private static final class Result {
        private double insertUs;
        private double searchUs;
        private double deleteUs;
        private double comparisonsPerSearch = Double.NaN;
    }

    public static void main(String[] args) throws IOException {
        boolean quick = args.length > 0 && args[0].equals("--rapido");
        int[] sizes = quick ? QUICK_SIZES : SIZES;

        System.out.println("Calentando la JVM...");
        for (int i = 0; i < 3; i++) {
            runSkipList(20_000, new Random(i));
            runTreeMap(20_000, new Random(i));
            runLinkedList(4_000, new Random(i));
        }

        System.out.println();
        System.out.println("Tiempo promedio por operación en microsegundos (menos es mejor).");
        System.out.println("SL = Skip List propia | LE = lista enlazada ordenada propia | TM = TreeMap de Java");
        System.out.printf("%-8s | %-25s | %-25s | %-25s | %-17s%n",
                "", "insertar", "buscar", "eliminar", "comparac./búsq.");
        System.out.printf("%-8s | %7s %8s %8s | %7s %8s %8s | %7s %8s %8s | %7s %8s%n",
                "n", "SL", "LE", "TM", "SL", "LE", "TM", "SL", "LE", "TM", "SL", "LE");

        Path csv = Paths.get("resultados", "benchmark.csv");
        Files.createDirectories(csv.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(csv, StandardCharsets.UTF_8))) {
            out.println("n,log2n,estructura,insertar_us,buscar_us,eliminar_us,comparaciones_por_busqueda");
            for (int n : sizes) {
                Result skip = median(n, Benchmark::runSkipList);
                Result tree = median(n, Benchmark::runTreeMap);
                Result linked = n <= LINKED_LIST_LIMIT ? median(n, Benchmark::runLinkedList) : null;
                System.out.printf("%-8d | %7.3f %8s %8.3f | %7.3f %8s %8.3f | %7.3f %8s %8.3f | %7.1f %8s%n", n,
                        skip.insertUs, fmt(linked == null ? Double.NaN : linked.insertUs, 3), tree.insertUs,
                        skip.searchUs, fmt(linked == null ? Double.NaN : linked.searchUs, 3), tree.searchUs,
                        skip.deleteUs, fmt(linked == null ? Double.NaN : linked.deleteUs, 3), tree.deleteUs,
                        skip.comparisonsPerSearch, fmt(linked == null ? Double.NaN : linked.comparisonsPerSearch, 1));
                writeCsv(out, n, "SkipList", skip);
                if (linked != null) {
                    writeCsv(out, n, "ListaEnlazadaOrdenada", linked);
                }
                writeCsv(out, n, "TreeMap", tree);
            }
        }
        System.out.println();
        System.out.println("Cómo leerlo: si n se duplica, en una operación O(log n) el tiempo y las comparaciones");
        System.out.println("crecen solo un poco (log2 n sube en 1), y en una O(n) se duplican.");
        System.out.println("Resultados guardados en " + csv.toAbsolutePath());
    }

    private interface Experiment {
        Result run(int n, Random random);
    }

    private static Result median(int n, Experiment experiment) {
        Result[] runs = new Result[REPETITIONS];
        for (int i = 0; i < REPETITIONS; i++) {
            runs[i] = experiment.run(n, new Random(1000L * n + i));
        }
        Result result = new Result();
        result.insertUs = medianOf(runs, 0);
        result.searchUs = medianOf(runs, 1);
        result.deleteUs = medianOf(runs, 2);
        result.comparisonsPerSearch = medianOf(runs, 3);
        return result;
    }

    private static double medianOf(Result[] runs, int field) {
        double[] values = new double[runs.length];
        for (int i = 0; i < runs.length; i++) {
            values[i] = field == 0 ? runs[i].insertUs : field == 1 ? runs[i].searchUs
                    : field == 2 ? runs[i].deleteUs : runs[i].comparisonsPerSearch;
        }
        Arrays.sort(values);
        return values[values.length / 2];
    }

    // ------------------------------------------------------------------ experimentos

    private static Result runSkipList(int n, Random random) {
        List<Integer> keys = shuffledKeys(n, random);
        SkipList<Integer, Integer> list = new SkipList<>(Comparator.<Integer>naturalOrder(),
                SkipList.DEFAULT_MAX_LEVEL, SkipList.DEFAULT_PROBABILITY, random);
        Result result = new Result();

        long start = System.nanoTime();
        for (Integer key : keys) {
            list.insert(key, key);
        }
        result.insertUs = microsPer(start, n);

        int[] queries = queries(keys, random);
        list.resetComparisonCount();
        start = System.nanoTime();
        for (int key : queries) {
            check(list.get(key) != null);
        }
        result.searchUs = microsPer(start, queries.length);
        result.comparisonsPerSearch = list.getComparisonCount() / (double) queries.length;

        int deletions = Math.min(OPERATIONS, n);
        start = System.nanoTime();
        for (int i = 0; i < deletions; i++) {
            check(list.remove(keys.get(i)) != null);
        }
        result.deleteUs = microsPer(start, deletions);
        return result;
    }

    private static Result runLinkedList(int n, Random random) {
        List<Integer> keys = shuffledKeys(n, random);
        SortedLinkedList<Integer, Integer> list = new SortedLinkedList<>(Comparator.<Integer>naturalOrder());
        Result result = new Result();

        long start = System.nanoTime();
        for (Integer key : keys) {
            list.insert(key, key);
        }
        result.insertUs = microsPer(start, n);

        int[] queries = queries(keys, random);
        list.resetComparisonCount();
        start = System.nanoTime();
        for (int key : queries) {
            check(list.get(key) != null);
        }
        result.searchUs = microsPer(start, queries.length);
        result.comparisonsPerSearch = list.getComparisonCount() / (double) queries.length;

        int deletions = Math.min(OPERATIONS, n);
        start = System.nanoTime();
        for (int i = 0; i < deletions; i++) {
            check(list.remove(keys.get(i)) != null);
        }
        result.deleteUs = microsPer(start, deletions);
        return result;
    }

    private static Result runTreeMap(int n, Random random) {
        List<Integer> keys = shuffledKeys(n, random);
        TreeMap<Integer, Integer> map = new TreeMap<>();
        Result result = new Result();

        long start = System.nanoTime();
        for (Integer key : keys) {
            map.put(key, key);
        }
        result.insertUs = microsPer(start, n);

        int[] queries = queries(keys, random);
        start = System.nanoTime();
        for (int key : queries) {
            check(map.get(key) != null);
        }
        result.searchUs = microsPer(start, queries.length);

        int deletions = Math.min(OPERATIONS, n);
        start = System.nanoTime();
        for (int i = 0; i < deletions; i++) {
            check(map.remove(keys.get(i)) != null);
        }
        result.deleteUs = microsPer(start, deletions);
        return result;
    }

    // ------------------------------------------------------------------ auxiliares

    /** n claves distintas (0, 3, 6, ...) en orden aleatorio. */
    private static List<Integer> shuffledKeys(int n, Random random) {
        List<Integer> keys = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            keys.add(i * 3);
        }
        Collections.shuffle(keys, random);
        return keys;
    }

    private static int[] queries(List<Integer> keys, Random random) {
        int[] queries = new int[OPERATIONS];
        for (int i = 0; i < queries.length; i++) {
            queries[i] = keys.get(random.nextInt(keys.size()));
        }
        return queries;
    }

    private static double microsPer(long startNanos, int operations) {
        return (System.nanoTime() - startNanos) / 1000.0 / operations;
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("La estructura devolvió un resultado incorrecto durante la medición.");
        }
    }

    private static String fmt(double value, int decimals) {
        return Double.isNaN(value) ? "-" : String.format("%." + decimals + "f", value);
    }

    private static void writeCsv(PrintWriter out, int n, String name, Result result) {
        out.printf(java.util.Locale.ROOT, "%d,%.2f,%s,%.4f,%.4f,%.4f,%s%n", n, Math.log(n) / Math.log(2), name,
                result.insertUs, result.searchUs, result.deleteUs,
                Double.isNaN(result.comparisonsPerSearch) ? "" : String.format(java.util.Locale.ROOT, "%.2f",
                        result.comparisonsPerSearch));
    }
}
