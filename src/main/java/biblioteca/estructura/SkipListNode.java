package biblioteca.estructura;

/**
 * Nodo de una Skip List.
 *
 * <p>Guarda una clave, un valor y un arreglo de enlaces "siguiente", uno por cada nivel
 * en el que aparece el nodo. La longitud del arreglo es la <b>altura</b> del nodo:
 * un nodo de altura 3 está enlazado en los niveles 0, 1 y 2.</p>
 *
 * <p>El nodo cabecera (HEAD) de la lista tiene clave y valor {@code null} y la altura máxima.</p>
 *
 * @param <K> tipo de la clave
 * @param <V> tipo del valor
 */
public class SkipListNode<K, V> {
    private final K key;
    private final V value;
    private final SkipListNode<K, V>[] next;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public SkipListNode(K key, V value, int height) {
        if (height < 1) {
            throw new IllegalArgumentException("La altura del nodo debe ser al menos 1.");
        }
        this.key = key;
        this.value = value;
        this.next = (SkipListNode<K, V>[]) new SkipListNode[height];
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    /** Cantidad de niveles en los que está enlazado el nodo. */
    public int getHeight() {
        return next.length;
    }

    /** Nodo siguiente en el nivel indicado, o {@code null} si es el final de ese nivel. */
    public SkipListNode<K, V> getNext(int level) {
        checkLevel(level);
        return next[level];
    }

    public void setNext(int level, SkipListNode<K, V> node) {
        checkLevel(level);
        next[level] = node;
    }

    private void checkLevel(int level) {
        if (level < 0 || level >= next.length) {
            throw new IndexOutOfBoundsException(
                    "Nivel " + level + " inválido para un nodo de altura " + next.length + ".");
        }
    }
}
