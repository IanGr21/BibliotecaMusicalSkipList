package biblioteca.estructura;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registro del recorrido de una búsqueda en la Skip List, nivel por nivel.
 *
 * <p>Sirve para <b>ver</b> cómo los niveles superiores permiten saltar nodos: por cada
 * nivel se guarda desde qué nodo se empezó, sobre qué nodos se avanzó y ante qué nodo
 * hubo que detenerse y bajar al nivel inferior.</p>
 *
 * @param <K> tipo de la clave
 * @param <V> tipo del valor
 */
public class SearchTrace<K, V> {

    /** Lo que pasó en un nivel durante la búsqueda. */
    public static class LevelStep<K> {
        private final int level;
        private final K startKey;
        private final List<K> advancedOver;
        private final K stoppedBefore;

        /**
         * @param level         nivel recorrido
         * @param startKey      clave del nodo donde se empezó en este nivel ({@code null} = HEAD)
         * @param advancedOver  claves de los nodos sobre los que se avanzó
         * @param stoppedBefore clave del nodo que ya no era menor que el objetivo ({@code null} = fin del nivel)
         */
        public LevelStep(int level, K startKey, List<K> advancedOver, K stoppedBefore) {
            if (advancedOver == null) {
                throw new IllegalArgumentException("La lista de avances no puede ser null.");
            }
            this.level = level;
            this.startKey = startKey;
            this.advancedOver = Collections.unmodifiableList(new ArrayList<>(advancedOver));
            this.stoppedBefore = stoppedBefore;
        }

        public int getLevel() {
            return level;
        }

        public K getStartKey() {
            return startKey;
        }

        public boolean startsAtHead() {
            return startKey == null;
        }

        public List<K> getAdvancedOver() {
            return advancedOver;
        }

        public K getStoppedBefore() {
            return stoppedBefore;
        }

        public boolean reachedEndOfLevel() {
            return stoppedBefore == null;
        }
    }

    private final K target;
    private final List<LevelStep<K>> steps;
    private final K landedKey;
    private final V landedValue;
    private final boolean exactMatch;
    private final long comparisons;

    public SearchTrace(K target, List<LevelStep<K>> steps, K landedKey, V landedValue,
                       boolean exactMatch, long comparisons) {
        if (steps == null) {
            throw new IllegalArgumentException("La lista de pasos no puede ser null.");
        }
        if (comparisons < 0) {
            throw new IllegalArgumentException("Las comparaciones no pueden ser negativas.");
        }
        this.target = target;
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
        this.landedKey = landedKey;
        this.landedValue = landedValue;
        this.exactMatch = exactMatch;
        this.comparisons = comparisons;
    }

    /** Clave buscada. */
    public K getTarget() {
        return target;
    }

    /** Pasos de la búsqueda, del nivel más alto al nivel 0. */
    public List<LevelStep<K>> getSteps() {
        return steps;
    }

    /** Clave del primer nodo mayor o igual al objetivo (donde terminó la búsqueda), o {@code null}. */
    public K getLandedKey() {
        return landedKey;
    }

    /** Valor del primer nodo mayor o igual al objetivo, o {@code null}. */
    public V getLandedValue() {
        return landedValue;
    }

    /** {@code true} si se encontró un nodo con exactamente la clave buscada. */
    public boolean isExactMatch() {
        return exactMatch;
    }

    /** Comparaciones de claves que hizo la búsqueda. */
    public long getComparisons() {
        return comparisons;
    }

    /** Total de nodos sobre los que se avanzó, sumando todos los niveles. */
    public int getNodesVisited() {
        int total = 0;
        for (LevelStep<K> step : steps) {
            total += step.getAdvancedOver().size();
        }
        return total;
    }
}
