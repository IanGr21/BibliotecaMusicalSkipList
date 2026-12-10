package biblioteca.estructura;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lista enlazada simple ordenada, implementada desde cero.
 *
 * <p>Es la alternativa "sin niveles" contra la que se compara la Skip List: para buscar,
 * insertar o eliminar hay que avanzar nodo por nodo desde el inicio, así que esas
 * operaciones son O(n). Tiene la misma interfaz básica y también cuenta comparaciones.</p>
 *
 * @param <K> tipo de la clave
 * @param <V> tipo del valor
 */
public class SortedLinkedList<K, V> {

    private static class Node<K, V> {
        private final K key;
        private final V value;
        private Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final Comparator<? super K> comparator;
    private final Node<K, V> head = new Node<>(null, null);
    private int size;
    private long comparisons;

    public SortedLinkedList(Comparator<? super K> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("El comparador no puede ser null.");
        }
        this.comparator = comparator;
    }

    /**
     * Inserta en la posición ordenada.
     *
     * @throws IllegalArgumentException si la clave o el valor son null o la clave ya existe
     */
    public void insert(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("El valor no puede ser null.");
        }
        Node<K, V> previous = findPredecessor(key);
        if (previous.next != null && compare(previous.next.key, key) == 0) {
            throw new IllegalArgumentException("Ya existe un elemento con la clave " + key + ".");
        }
        Node<K, V> node = new Node<>(key, value);
        node.next = previous.next;
        previous.next = node;
        size++;
    }

    /** Valor de la clave, o {@code null} si no existe. */
    public V get(K key) {
        requireKey(key);
        Node<K, V> candidate = findPredecessor(key).next;
        return candidate != null && compare(candidate.key, key) == 0 ? candidate.value : null;
    }

    public boolean contains(K key) {
        return get(key) != null;
    }

    /** Elimina la clave; devuelve el valor eliminado o {@code null} si no existía. */
    public V remove(K key) {
        requireKey(key);
        Node<K, V> previous = findPredecessor(key);
        Node<K, V> target = previous.next;
        if (target == null || compare(target.key, key) != 0) {
            return null;
        }
        previous.next = target.next;
        size--;
        return target.value;
    }

    /** Valores con clave en [from, to], ambos incluidos. */
    public List<V> range(K from, K to) {
        requireKey(from);
        requireKey(to);
        if (compare(from, to) > 0) {
            throw new IllegalArgumentException("El límite inferior es mayor que el superior.");
        }
        List<V> result = new ArrayList<>();
        Node<K, V> node = findPredecessor(from).next;
        while (node != null && compare(node.key, to) <= 0) {
            result.add(node.value);
            node = node.next;
        }
        return result;
    }

    /** Todos los valores en orden. */
    public List<V> values() {
        List<V> result = new ArrayList<>(size);
        for (Node<K, V> node = head.next; node != null; node = node.next) {
            result.add(node.value);
        }
        return result;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public long getComparisonCount() {
        return comparisons;
    }

    public void resetComparisonCount() {
        comparisons = 0;
    }

    /** Último nodo con clave menor que {@code key} (o la cabecera). */
    private Node<K, V> findPredecessor(K key) {
        Node<K, V> current = head;
        while (current.next != null && compare(current.next.key, key) < 0) {
            current = current.next;
        }
        return current;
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
}
