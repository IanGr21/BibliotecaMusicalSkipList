package biblioteca.estructura;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SkipList<K, V>")
class SkipListTest {

    private SkipList<Integer, String> list;

    @BeforeEach
    void setUp() {
        list = SkipList.naturalOrder(42L);
    }

    private void insertAll(int... keys) {
        for (int key : keys) {
            list.insert(key, "v" + key);
        }
    }

    // ------------------------------------------------------------------ constructor

    @Test
    @DisplayName("El constructor rechaza parámetros inválidos")
    void constructorRejectsInvalidArguments() {
        Comparator<Integer> order = Comparator.naturalOrder();
        assertThrows(IllegalArgumentException.class, () -> new SkipList<Integer, String>(null));
        assertThrows(IllegalArgumentException.class, () -> new SkipList<Integer, String>(order, 0, 0.5, new Random()));
        assertThrows(IllegalArgumentException.class, () -> new SkipList<Integer, String>(order, 16, 0.0, new Random()));
        assertThrows(IllegalArgumentException.class, () -> new SkipList<Integer, String>(order, 16, 1.0, new Random()));
        assertThrows(IllegalArgumentException.class, () -> new SkipList<Integer, String>(order, 16, 0.5, null));
    }

    @Test
    @DisplayName("getMaxLevel y getProbability devuelven la configuración")
    void configurationGetters() {
        SkipList<Integer, String> custom = new SkipList<>(Comparator.naturalOrder(), 8, 0.25, new Random(1));
        assertEquals(8, custom.getMaxLevel());
        assertEquals(0.25, custom.getProbability(), 1e-9);
        assertEquals(SkipList.DEFAULT_MAX_LEVEL, list.getMaxLevel());
    }

    // ------------------------------------------------------------------ estructura vacía

    @Test
    @DisplayName("Una Skip List nueva está vacía")
    void newListIsEmpty() {
        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
        assertEquals(1, list.levelCount());
        assertNull(list.get(5));
        assertNull(list.remove(5));
        assertFalse(list.contains(5));
        assertTrue(list.values().isEmpty());
        assertTrue(list.keys().isEmpty());
        assertTrue(list.range(0, 100).isEmpty());
        assertEquals(-1, list.heightOf(5));
    }

    @Test
    @DisplayName("El iterador de una lista vacía no tiene elementos y next() lanza excepción")
    void emptyIterator() {
        Iterator<String> iterator = list.iterator();
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    // ------------------------------------------------------------------ insertar

    @Test
    @DisplayName("Insertar un elemento: se puede buscar y la altura es válida")
    void insertSingleElement() {
        // Arrange: lista vacía (setUp)
        // Act
        int height = list.insert(10, "diez");
        // Assert
        assertEquals(1, list.size());
        assertFalse(list.isEmpty());
        assertEquals("diez", list.get(10));
        assertTrue(list.contains(10));
        assertTrue(height >= 1 && height <= list.getMaxLevel());
        assertEquals(height, list.heightOf(10));
        assertEquals(height, list.levelCount());
    }

    @Test
    @DisplayName("Los elementos quedan ordenados sin importar el orden de inserción")
    void insertKeepsOrder() {
        insertAll(50, 10, 40, 20, 30, 5);
        assertIterableEquals(Arrays.asList(5, 10, 20, 30, 40, 50), list.keys());
        assertIterableEquals(Arrays.asList("v5", "v10", "v20", "v30", "v40", "v50"), list.values());
    }

    @Test
    @DisplayName("Insertar una clave duplicada lanza excepción y no cambia la lista")
    void insertDuplicateThrows() {
        insertAll(1, 2, 3);
        assertThrows(IllegalArgumentException.class, () -> list.insert(2, "otro"));
        assertEquals(3, list.size());
        assertEquals("v2", list.get(2));
    }

    @Test
    @DisplayName("Insertar clave o valor null lanza excepción")
    void insertNullThrows() {
        assertThrows(IllegalArgumentException.class, () -> list.insert(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> list.insert(1, null));
        assertTrue(list.isEmpty());
    }

    // ------------------------------------------------------------------ buscar

    @Test
    @DisplayName("get devuelve null para claves ausentes, menores, mayores o intermedias")
    void getAbsentKeys() {
        insertAll(10, 20, 30);
        assertNull(list.get(5));
        assertNull(list.get(15));
        assertNull(list.get(35));
        assertEquals("v20", list.get(20));
    }

    @Test
    @DisplayName("Buscar, eliminar o consultar con clave null lanza excepción")
    void nullKeyOperationsThrow() {
        insertAll(1);
        assertThrows(IllegalArgumentException.class, () -> list.get(null));
        assertThrows(IllegalArgumentException.class, () -> list.contains(null));
        assertThrows(IllegalArgumentException.class, () -> list.remove(null));
        assertThrows(IllegalArgumentException.class, () -> list.heightOf(null));
        assertThrows(IllegalArgumentException.class, () -> list.trace(null));
        assertThrows(IllegalArgumentException.class, () -> list.linearSearchComparisons(null));
        assertThrows(IllegalArgumentException.class, () -> list.range(null, 5));
        assertThrows(IllegalArgumentException.class, () -> list.range(1, null));
    }

    // ------------------------------------------------------------------ eliminar

    @Test
    @DisplayName("Eliminar devuelve el valor y reconecta los enlaces")
    void removeExisting() {
        insertAll(1, 2, 3, 4, 5);
        assertEquals("v3", list.remove(3));
        assertEquals(4, list.size());
        assertFalse(list.contains(3));
        assertIterableEquals(Arrays.asList(1, 2, 4, 5), list.keys());
        assertEquals(-1, list.heightOf(3));
    }

    @Test
    @DisplayName("Eliminar una clave inexistente devuelve null y no cambia nada")
    void removeAbsent() {
        insertAll(1, 2, 3);
        assertNull(list.remove(99));
        assertEquals(3, list.size());
    }

    @Test
    @DisplayName("Eliminar el único elemento deja la lista vacía con un solo nivel")
    void removeOnlyElement() {
        insertAll(7);
        assertEquals("v7", list.remove(7));
        assertTrue(list.isEmpty());
        assertEquals(1, list.levelCount());
        assertTrue(list.values().isEmpty());
    }

    @Test
    @DisplayName("Al eliminar el nodo más alto, los niveles vacíos se descartan")
    void removingTallestNodeShrinksLevels() {
        for (int i = 0; i < 200; i++) {
            list.insert(i, "v" + i);
        }
        while (!list.isEmpty()) {
            int tallestKey = -1;
            int tallestHeight = 0;
            for (Integer key : list.keys()) {
                if (list.heightOf(key) > tallestHeight) {
                    tallestHeight = list.heightOf(key);
                    tallestKey = key;
                }
            }
            assertEquals(tallestHeight, list.levelCount());
            list.remove(tallestKey);
        }
        assertEquals(1, list.levelCount());
    }

    @Test
    @DisplayName("Se puede volver a insertar una clave después de eliminarla")
    void reinsertAfterRemove() {
        insertAll(1, 2);
        list.remove(1);
        list.insert(1, "nuevo");
        assertEquals("nuevo", list.get(1));
        assertEquals(2, list.size());
    }

    // ------------------------------------------------------------------ recorrer y rangos

    @Test
    @DisplayName("El iterador recorre en orden y no permite eliminar")
    void iteratorInOrder() {
        insertAll(3, 1, 2);
        List<String> seen = new ArrayList<>();
        for (String value : list) {
            seen.add(value);
        }
        assertIterableEquals(Arrays.asList("v1", "v2", "v3"), seen);
        Iterator<String> iterator = list.iterator();
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
    }

    @Test
    @DisplayName("range incluye ambos límites y respeta el orden")
    void rangeInclusive() {
        insertAll(10, 20, 30, 40, 50);
        assertIterableEquals(Arrays.asList("v20", "v30", "v40"), list.range(20, 40));
        assertIterableEquals(Arrays.asList("v20", "v30"), list.range(15, 35));
        assertIterableEquals(Collections.singletonList("v30"), list.range(30, 30));
        assertTrue(list.range(51, 99).isEmpty());
        assertTrue(list.range(0, 9).isEmpty());
        assertEquals(5, list.range(0, 100).size());
    }

    @Test
    @DisplayName("range con límite inferior mayor que el superior lanza excepción")
    void rangeInvertedThrows() {
        insertAll(1, 2, 3);
        assertThrows(IllegalArgumentException.class, () -> list.range(3, 1));
    }

    @Test
    @DisplayName("clear vacía la lista")
    void clearEmptiesList() {
        insertAll(1, 2, 3, 4);
        list.clear();
        assertTrue(list.isEmpty());
        assertEquals(1, list.levelCount());
        assertNull(list.get(1));
        list.insert(9, "v9");
        assertIterableEquals(Collections.singletonList(9), list.keys());
    }

    // ------------------------------------------------------------------ niveles

    @Test
    @DisplayName("Con nivel máximo 1 la Skip List se comporta como una lista enlazada")
    void maxLevelOneBehavesLikeLinkedList() {
        SkipList<Integer, String> flat = new SkipList<>(Comparator.naturalOrder(), 1, 0.5, new Random(3));
        for (int i = 0; i < 50; i++) {
            assertEquals(1, flat.insert(i, "v" + i));
        }
        assertEquals(1, flat.levelCount());
        assertEquals(50, flat.nodesPerLevel()[0]);
    }

    @Test
    @DisplayName("Con la misma semilla se obtienen las mismas alturas")
    void sameSeedSameHeights() {
        SkipList<Integer, String> a = SkipList.naturalOrder(7L);
        SkipList<Integer, String> b = SkipList.naturalOrder(7L);
        for (int i = 0; i < 100; i++) {
            assertEquals(a.insert(i, "x"), b.insert(i, "x"));
        }
    }

    @Test
    @DisplayName("nodesPerLevel: el nivel 0 tiene todos los nodos y cada nivel tiene menos o igual que el anterior")
    void nodesPerLevelIsConsistent() {
        for (int i = 0; i < 1000; i++) {
            list.insert(i, "v" + i);
        }
        int[] counts = list.nodesPerLevel();
        assertEquals(list.levelCount(), counts.length);
        assertEquals(1000, counts[0]);
        for (int level = 1; level < counts.length; level++) {
            assertTrue(counts[level] <= counts[level - 1]);
            assertTrue(counts[level] > 0);
        }
    }

    @Test
    @DisplayName("Con p = 0.5, cerca de la mitad de los nodos sube al nivel 1")
    void heightDistributionFollowsProbability() {
        for (int i = 0; i < 20_000; i++) {
            list.insert(i, "v");
        }
        int[] counts = list.nodesPerLevel();
        assertTrue(counts[1] > 9_000 && counts[1] < 11_000, "nivel 1 tiene " + counts[1]);
        assertTrue(counts[2] > 4_000 && counts[2] < 6_000, "nivel 2 tiene " + counts[2]);
    }

    // ------------------------------------------------------------------ recorrido y comparaciones

    @Test
    @DisplayName("trace encuentra la clave y registra un paso por nivel, de arriba hacia abajo")
    void traceExistingKey() {
        for (int i = 0; i < 100; i++) {
            list.insert(i * 2, "v" + i * 2);
        }
        SearchTrace<Integer, String> trace = list.trace(60);
        assertTrue(trace.isExactMatch());
        assertEquals(Integer.valueOf(60), trace.getLandedKey());
        assertEquals("v60", trace.getLandedValue());
        assertEquals(Integer.valueOf(60), trace.getTarget());
        assertEquals(list.levelCount(), trace.getSteps().size());
        for (int i = 0; i < trace.getSteps().size(); i++) {
            assertEquals(list.levelCount() - 1 - i, trace.getSteps().get(i).getLevel());
        }
        assertTrue(trace.getSteps().get(0).startsAtHead());
        assertTrue(trace.getComparisons() > 0);
    }

    @Test
    @DisplayName("trace de una clave ausente termina en la siguiente clave mayor")
    void traceAbsentKey() {
        insertAll(10, 20, 30);
        SearchTrace<Integer, String> trace = list.trace(25);
        assertFalse(trace.isExactMatch());
        assertEquals(Integer.valueOf(30), trace.getLandedKey());
        SearchTrace<Integer, String> beyond = list.trace(99);
        assertFalse(beyond.isExactMatch());
        assertNull(beyond.getLandedKey());
        assertNull(beyond.getLandedValue());
    }

    @Test
    @DisplayName("Los niveles reducen mucho las comparaciones frente a recorrer solo el nivel 0")
    void levelsReduceComparisons() {
        int n = 10_000;
        for (int i = 0; i < n; i++) {
            list.insert(i, "v");
        }
        long skip = 0;
        long linear = 0;
        Random random = new Random(5);
        for (int i = 0; i < 500; i++) {
            int key = random.nextInt(n);
            skip += list.trace(key).getComparisons();
            linear += list.linearSearchComparisons(key);
        }
        double skipAverage = skip / 500.0;
        double linearAverage = linear / 500.0;
        assertTrue(skipAverage < 4 * Math.log(n) / Math.log(2), "promedio con niveles: " + skipAverage);
        assertTrue(linearAverage > n / 4.0, "promedio lineal: " + linearAverage);
    }

    @Test
    @DisplayName("linearSearchComparisons cuenta el recorrido del nivel 0 nodo por nodo")
    void linearComparisonsForLastElement() {
        insertAll(1, 2, 3, 4, 5);
        // 4 avances + 1 comparación que detiene + 1 de igualdad
        assertEquals(6, list.linearSearchComparisons(5));
        assertEquals(2, list.linearSearchComparisons(1));
        // recorre los 5 nodos y llega al final: no hay igualdad que revisar
        assertEquals(5, list.linearSearchComparisons(100));
    }

    @Test
    @DisplayName("El contador de comparaciones aumenta con las operaciones y se puede reiniciar")
    void comparisonCounter() {
        insertAll(1, 2, 3);
        assertTrue(list.getComparisonCount() > 0);
        list.resetComparisonCount();
        assertEquals(0, list.getComparisonCount());
        list.get(2);
        assertTrue(list.getComparisonCount() > 0);
    }

    // ------------------------------------------------------------------ diagrama

    @Test
    @DisplayName("El diagrama muestra HEAD, NULL, una fila por nodo y marca el nodo resaltado")
    void levelDiagram() {
        insertAll(1, 2, 3);
        String diagram = list.toLevelDiagram(key -> "Clave " + key, 10, 2);
        assertTrue(diagram.contains("HEAD"));
        assertTrue(diagram.contains("NULL"));
        assertTrue(diagram.contains(">> Clave 2"));
        assertTrue(diagram.contains("Clave 1") && diagram.contains("Clave 3"));
        assertEquals(6, diagram.split("\n").length); // encabezado + HEAD + 3 nodos + NULL
    }

    @Test
    @DisplayName("Con más nodos que filas, el diagrama muestra una ventana alrededor del nodo resaltado")
    void levelDiagramWindow() {
        for (int i = 0; i < 100; i++) {
            list.insert(i, "v");
        }
        String diagram = list.toLevelDiagram(String::valueOf, 10, 50);
        assertTrue(diagram.contains(">> 50"));
        assertTrue(diagram.contains("... (45 más)"), "debe indicar los nodos que no se dibujan");
        // encabezado + HEAD + "..." + 10 nodos + "..." + NULL
        assertEquals(15, diagram.split("\n").length);
    }

    @Test
    @DisplayName("El diagrama rechaza parámetros inválidos")
    void levelDiagramInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> list.toLevelDiagram(null, 10));
        assertThrows(IllegalArgumentException.class, () -> list.toLevelDiagram(String::valueOf, 0));
    }

    // ------------------------------------------------------------------ genéricos y prueba aleatoria

    @Test
    @DisplayName("Funciona con otros tipos y otro comparador (String en orden inverso)")
    void genericWithCustomComparator() {
        SkipList<String, Double> words = new SkipList<>(Comparator.reverseOrder());
        words.insert("b", 2.0);
        words.insert("a", 1.0);
        words.insert("c", 3.0);
        assertIterableEquals(Arrays.asList("c", "b", "a"), words.keys());
        assertEquals(Double.valueOf(2.0), words.get("b"));
    }

    @Test
    @DisplayName("20 000 operaciones aleatorias dan el mismo resultado que TreeMap")
    void randomOperationsMatchTreeMap() {
        Random random = new Random(11);
        TreeMap<Integer, String> reference = new TreeMap<>();
        for (int i = 0; i < 20_000; i++) {
            int key = random.nextInt(2_000);
            if (random.nextBoolean()) {
                if (reference.containsKey(key)) {
                    assertThrows(IllegalArgumentException.class, () -> list.insert(key, "x"));
                } else {
                    list.insert(key, "v" + key);
                    reference.put(key, "v" + key);
                }
            } else {
                assertEquals(reference.remove(key), list.remove(key));
            }
        }
        assertEquals(reference.size(), list.size());
        assertIterableEquals(reference.keySet(), list.keys());
        for (Map.Entry<Integer, String> entry : reference.entrySet()) {
            assertEquals(entry.getValue(), list.get(entry.getKey()));
        }
        assertIterableEquals(new ArrayList<>(reference.subMap(500, true, 900, true).values()), list.range(500, 900));
    }
}
