package biblioteca.estructura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("SkipListNode<K, V>")
class SkipListNodeTest {

    @Test
    @DisplayName("Guarda la clave, el valor y la altura")
    void storesKeyValueAndHeight() {
        SkipListNode<Integer, String> node = new SkipListNode<>(5, "cinco", 3);
        assertEquals(Integer.valueOf(5), node.getKey());
        assertEquals("cinco", node.getValue());
        assertEquals(3, node.getHeight());
    }

    @Test
    @DisplayName("Un nodo nuevo no tiene enlaces")
    void newNodeHasNoLinks() {
        SkipListNode<Integer, String> node = new SkipListNode<>(1, "a", 4);
        for (int level = 0; level < 4; level++) {
            assertNull(node.getNext(level));
        }
    }

    @Test
    @DisplayName("setNext y getNext trabajan por nivel")
    void setAndGetNextPerLevel() {
        // Arrange
        SkipListNode<Integer, String> first = new SkipListNode<>(1, "a", 2);
        SkipListNode<Integer, String> second = new SkipListNode<>(2, "b", 1);
        SkipListNode<Integer, String> third = new SkipListNode<>(3, "c", 2);
        // Act
        first.setNext(0, second);
        first.setNext(1, third);
        // Assert
        assertSame(second, first.getNext(0));
        assertSame(third, first.getNext(1));
        first.setNext(0, null);
        assertNull(first.getNext(0));
    }

    @Test
    @DisplayName("El nodo cabecera puede tener clave y valor null")
    void headerNodeWithNulls() {
        SkipListNode<Integer, String> head = new SkipListNode<>(null, null, 16);
        assertNull(head.getKey());
        assertNull(head.getValue());
        assertEquals(16, head.getHeight());
    }

    @Test
    @DisplayName("Una altura menor que 1 lanza excepción")
    void invalidHeightThrows() {
        assertThrows(IllegalArgumentException.class, () -> new SkipListNode<Integer, String>(1, "a", 0));
        assertThrows(IllegalArgumentException.class, () -> new SkipListNode<Integer, String>(1, "a", -2));
    }

    @Test
    @DisplayName("Acceder a un nivel fuera de la altura lanza IndexOutOfBoundsException")
    void invalidLevelThrows() {
        SkipListNode<Integer, String> node = new SkipListNode<>(1, "a", 2);
        assertThrows(IndexOutOfBoundsException.class, () -> node.getNext(2));
        assertThrows(IndexOutOfBoundsException.class, () -> node.getNext(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> node.setNext(2, null));
        assertThrows(IndexOutOfBoundsException.class, () -> node.setNext(-1, null));
    }
}
