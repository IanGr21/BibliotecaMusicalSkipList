package biblioteca.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SongKey (clave compuesta)")
class SongKeyTest {

    private static SongKey key(int id, String title, String artist) {
        return SongKey.of(new Song(id, title, artist, "Album", "Genre", 2000, 100));
    }

    @Test
    @DisplayName("Ordena primero por título, sin distinguir mayúsculas")
    void ordersByTitleIgnoringCase() {
        assertTrue(key(1, "abc", "Z").compareTo(key(2, "ABD", "A")) < 0);
        assertTrue(key(1, "Zeta", "A").compareTo(key(2, "alfa", "A")) > 0);
    }

    @Test
    @DisplayName("Con el mismo título desempata por artista y luego por ID")
    void tieBreakers() {
        assertTrue(key(9, "Numb", "Linkin Park").compareTo(key(1, "numb", "Usher")) < 0);
        assertTrue(key(1, "Numb", "Linkin Park").compareTo(key(2, "Numb", "linkin park")) < 0);
        assertEquals(0, key(5, "Numb", "Linkin Park").compareTo(key(5, "NUMB", "LINKIN PARK")));
    }

    @Test
    @DisplayName("Los límites quedan antes y después de todas las canciones con ese título")
    void boundsSurroundTitle() {
        SongKey lower = SongKey.lowerBound("numb");
        SongKey upper = SongKey.upperBound("NUMB");
        SongKey song = key(1, "Numb", "Linkin Park");
        assertTrue(lower.compareTo(song) < 0);
        assertTrue(upper.compareTo(song) > 0);
        assertTrue(lower.compareTo(upper) < 0);
        assertTrue(lower.compareTo(key(2, "Hello", "Adele")) > 0);
        assertTrue(upper.compareTo(key(3, "Numbers", "X")) < 0);
        assertTrue(lower.isBound() && upper.isBound());
        assertFalse(song.isBound());
    }

    @Test
    @DisplayName("equals y hashCode son coherentes con compareTo")
    void equalsAndHashCode() {
        SongKey a = key(5, "Numb", "Linkin Park");
        SongKey b = key(5, "numb", "linkin park");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, key(6, "Numb", "Linkin Park"));
        assertEquals(SongKey.lowerBound("x"), SongKey.lowerBound("X"));
        assertNotEquals(SongKey.lowerBound("x"), SongKey.upperBound("x"));
        assertNotEquals(a, "Numb");
    }

    @Test
    @DisplayName("Expone título, artista e ID")
    void getters() {
        SongKey key = key(8, "Hello", "Adele");
        assertEquals("Hello", key.getTitle());
        assertEquals("Adele", key.getArtist());
        assertEquals(8, key.getId());
        assertTrue(key.toString().contains("Hello"));
        assertTrue(SongKey.lowerBound("Hello").toString().contains("inicio"));
        assertTrue(SongKey.upperBound("Hello").toString().contains("fin"));
    }

    @Test
    @DisplayName("Canción o título null lanzan excepción")
    void nullArgumentsThrow() {
        assertThrows(IllegalArgumentException.class, () -> SongKey.of(null));
        assertThrows(IllegalArgumentException.class, () -> SongKey.lowerBound(null));
        assertThrows(IllegalArgumentException.class, () -> SongKey.upperBound(null));
    }
}
