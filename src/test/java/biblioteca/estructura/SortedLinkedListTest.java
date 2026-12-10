package biblioteca.estructura;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SortedLinkedList<K, V> (alternativa de comparación)")
class SortedLinkedListTest {

    private SortedLinkedList<Integer, String> list;

    @BeforeEach
    void setUp() {
        list = new SortedLinkedList<>(Comparator.naturalOrder());
    }

    @Test
    @DisplayName("Una lista nueva está vacía")
    void newListIsEmpty() {
        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
        assertNull(list.get(1));
        assertNull(list.remove(1));
        assertTrue(list.values().isEmpty());
        assertTrue(list.range(0, 10).isEmpty());
    }

    @Test
    @DisplayName("Insertar mantiene el orden")
    void insertKeepsOrder() {
        list.insert(3, "c");
        list.insert(1, "a");
        list.insert(2, "b");
        assertIterableEquals(Arrays.asList("a", "b", "c"), list.values());
        assertEquals(3, list.size());
        assertTrue(list.contains(2));
        assertEquals("b", list.get(2));
    }

    @Test
    @DisplayName("Duplicados y nulls lanzan excepción")
    void invalidInsertsThrow() {
        list.insert(1, "a");
        assertThrows(IllegalArgumentException.class, () -> list.insert(1, "otra"));
        assertThrows(IllegalArgumentException.class, () -> list.insert(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> list.insert(2, null));
        assertThrows(IllegalArgumentException.class, () -> list.get(null));
        assertThrows(IllegalArgumentException.class, () -> list.remove(null));
        assertThrows(IllegalArgumentException.class, () -> new SortedLinkedList<Integer, String>(null));
        assertEquals(1, list.size());
    }

    @Test
    @DisplayName("Eliminar devuelve el valor; si no existe devuelve null")
    void remove() {
        list.insert(1, "a");
        list.insert(2, "b");
        assertEquals("a", list.remove(1));
        assertNull(list.remove(1));
        assertFalse(list.contains(1));
        assertEquals(1, list.size());
    }

    @Test
    @DisplayName("range incluye los límites; un rango invertido lanza excepción")
    void range() {
        for (int i = 1; i <= 5; i++) {
            list.insert(i * 10, "v" + i * 10);
        }
        assertIterableEquals(Arrays.asList("v20", "v30"), list.range(15, 30));
        assertThrows(IllegalArgumentException.class, () -> list.range(30, 10));
    }

    @Test
    @DisplayName("Buscar el último de n elementos cuesta n + 1 comparaciones (O(n))")
    void comparisonsGrowLinearly() {
        for (int i = 0; i < 1000; i++) {
            list.insert(i, "v");
        }
        list.resetComparisonCount();
        assertEquals(0, list.getComparisonCount());
        list.get(999);
        assertEquals(1001, list.getComparisonCount());
    }

    @Test
    @DisplayName("Operaciones aleatorias dan el mismo resultado que TreeMap")
    void randomOperationsMatchTreeMap() {
        Random random = new Random(3);
        TreeMap<Integer, String> reference = new TreeMap<>();
        for (int i = 0; i < 3000; i++) {
            int key = random.nextInt(300);
            if (random.nextBoolean() && !reference.containsKey(key)) {
                list.insert(key, "v" + key);
                reference.put(key, "v" + key);
            } else {
                assertEquals(reference.remove(key), list.remove(key));
            }
        }
        assertIterableEquals(reference.values(), list.values());
    }
}
