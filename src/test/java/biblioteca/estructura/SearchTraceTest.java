package biblioteca.estructura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SearchTrace<K, V>")
class SearchTraceTest {

    private static SearchTrace<Integer, String> sampleTrace() {
        List<SearchTrace.LevelStep<Integer>> steps = new ArrayList<>();
        steps.add(new SearchTrace.LevelStep<>(1, null, Arrays.asList(10, 20), 40));
        steps.add(new SearchTrace.LevelStep<>(0, 20, Collections.singletonList(30), 40));
        return new SearchTrace<>(40, steps, 40, "cuarenta", true, 6);
    }

    @Test
    @DisplayName("Devuelve los datos de la búsqueda")
    void gettersReturnData() {
        SearchTrace<Integer, String> trace = sampleTrace();
        assertEquals(Integer.valueOf(40), trace.getTarget());
        assertEquals(Integer.valueOf(40), trace.getLandedKey());
        assertEquals("cuarenta", trace.getLandedValue());
        assertTrue(trace.isExactMatch());
        assertEquals(6, trace.getComparisons());
        assertEquals(2, trace.getSteps().size());
    }

    @Test
    @DisplayName("getNodesVisited suma los avances de todos los niveles")
    void nodesVisitedIsTheSumOfAdvances() {
        assertEquals(3, sampleTrace().getNodesVisited());
    }

    @Test
    @DisplayName("La lista de pasos no se puede modificar desde afuera")
    void stepsAreUnmodifiable() {
        SearchTrace<Integer, String> trace = sampleTrace();
        assertThrows(UnsupportedOperationException.class, () -> trace.getSteps().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> trace.getSteps().get(0).getAdvancedOver().add(99));
    }

    @Test
    @DisplayName("LevelStep indica si empezó en HEAD y si llegó al final del nivel")
    void levelStepFlags() {
        SearchTrace.LevelStep<Integer> fromHead = new SearchTrace.LevelStep<>(2, null, Collections.emptyList(), null);
        assertTrue(fromHead.startsAtHead());
        assertTrue(fromHead.reachedEndOfLevel());
        assertEquals(2, fromHead.getLevel());
        assertNull(fromHead.getStartKey());
        assertNull(fromHead.getStoppedBefore());

        SearchTrace.LevelStep<Integer> middle = new SearchTrace.LevelStep<>(0, 5, Collections.singletonList(6), 9);
        assertFalse(middle.startsAtHead());
        assertFalse(middle.reachedEndOfLevel());
        assertEquals(Integer.valueOf(9), middle.getStoppedBefore());
    }

    @Test
    @DisplayName("Una búsqueda sin pasos (lista vacía) visita 0 nodos")
    void emptyTrace() {
        SearchTrace<Integer, String> trace = new SearchTrace<>(1, Collections.emptyList(), null, null, false, 0);
        assertEquals(0, trace.getNodesVisited());
        assertFalse(trace.isExactMatch());
    }

    @Test
    @DisplayName("Rechaza listas null y comparaciones negativas")
    void invalidArgumentsThrow() {
        assertThrows(IllegalArgumentException.class, () -> new SearchTrace<Integer, String>(1, null, null, null, false, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SearchTrace<Integer, String>(1, Collections.emptyList(), null, null, false, -1));
        assertThrows(IllegalArgumentException.class, () -> new SearchTrace.LevelStep<Integer>(0, null, null, null));
    }
}
