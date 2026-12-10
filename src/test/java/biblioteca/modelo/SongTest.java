package biblioteca.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Song")
class SongTest {

    private static Song sample() {
        return new Song(1, "Numb", "Linkin Park", "Meteora", "Rock", 2003, 187);
    }

    @Test
    @DisplayName("Guarda los datos y quita espacios externos")
    void storesTrimmedData() {
        Song song = new Song(7, "  Hello ", " Adele", "25 ", "Pop", 2015, 295, " musica/hello.mp3 ");
        assertEquals(7, song.getId());
        assertEquals("Hello", song.getTitle());
        assertEquals("Adele", song.getArtist());
        assertEquals("25", song.getAlbum());
        assertEquals("Pop", song.getGenre());
        assertEquals(2015, song.getYear());
        assertEquals(295, song.getDurationSeconds());
        assertEquals("musica/hello.mp3", song.getFilePath());
        assertTrue(song.hasFile());
        assertEquals("MP3", song.getFormat());
    }

    @Test
    @DisplayName("Una canción sin archivo no tiene formato")
    void songWithoutFile() {
        Song song = sample();
        assertFalse(song.hasFile());
        assertNull(song.getFilePath());
        assertEquals("", song.getFormat());
        assertFalse(new Song(2, "A", "B", "C", "D", 0, 0, "   ").hasFile());
    }

    @Test
    @DisplayName("Rechaza ID no positivo, textos vacíos o null, año y duración fuera de rango")
    void invalidDataThrows() {
        assertThrows(IllegalArgumentException.class, () -> new Song(0, "T", "A", "Al", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(-3, "T", "A", "Al", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "  ", "A", "Al", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, null, "A", "Al", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", null, "Al", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", "A", "", "G", 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", "A", "Al", null, 2000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", "A", "Al", "G", -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", "A", "Al", "G", 10000, 100));
        assertThrows(IllegalArgumentException.class, () -> new Song(1, "T", "A", "Al", "G", 2000, -5));
        assertThrows(IllegalArgumentException.class,
                () -> new Song(1, "T", "A", "Al", "G", 2000, Song.MAX_DURATION_SECONDS + 1));
    }

    @Test
    @DisplayName("Año 0 y duración 0 significan 'desconocido'")
    void zeroMeansUnknown() {
        Song song = new Song(1, "T", "A", "Al", "G", 0, 0);
        assertEquals(0, song.getYear());
        assertEquals("--:--", song.getFormattedDuration());
        assertTrue(song.toString().contains("----"));
    }

    @Test
    @DisplayName("formatDuration escribe m:ss y h:mm:ss")
    void formatDuration() {
        assertEquals("3:07", Song.formatDuration(187));
        assertEquals("0:05", Song.formatDuration(5));
        assertEquals("1:02:03", Song.formatDuration(3723));
        assertEquals("--:--", Song.formatDuration(0));
        assertEquals("3:07", sample().getFormattedDuration());
    }

    @Test
    @DisplayName("parseDuration acepta m:ss o segundos y rechaza formatos inválidos")
    void parseDuration() {
        assertEquals(229, Song.parseDuration("3:49"));
        assertEquals(229, Song.parseDuration(" 229 "));
        assertEquals(0, Song.parseDuration("0:00"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration("3:7"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration("3:75"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration("tres"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration("1:2:3"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration("-10"));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration(""));
        assertThrows(IllegalArgumentException.class, () -> Song.parseDuration(null));
    }

    @Test
    @DisplayName("withDetails crea otra versión con el mismo ID, duración y archivo")
    void withDetailsKeepsIdentity() {
        Song original = new Song(4, "Old", "Artist", "Album", "Rock", 1999, 200, "a.mp3");
        Song updated = original.withDetails("New", "Other", "Album 2", "Pop", 2001);
        assertEquals(4, updated.getId());
        assertEquals("New", updated.getTitle());
        assertEquals("Other", updated.getArtist());
        assertEquals(200, updated.getDurationSeconds());
        assertEquals("a.mp3", updated.getFilePath());
        assertEquals("Old", original.getTitle()); // el original no cambia (inmutable)
        assertThrows(IllegalArgumentException.class, () -> original.withDetails("", "A", "B", "C", 2000));
    }

    @Test
    @DisplayName("Dos canciones son iguales si tienen el mismo ID")
    void equalityById() {
        Song a = sample();
        Song sameId = new Song(1, "Otra", "Otro", "X", "Y", 1990, 10);
        Song otherId = new Song(2, "Numb", "Linkin Park", "Meteora", "Rock", 2003, 187);
        assertEquals(a, sameId);
        assertEquals(a.hashCode(), sameId.hashCode());
        assertNotEquals(a, otherId);
        assertNotEquals(a, "Numb");
        assertNotEquals(a, null);
    }

    @Test
    @DisplayName("toString muestra los datos principales")
    void toStringShowsData() {
        String text = new Song(3, "Hello", "Adele", "25", "Pop", 2015, 295, "/m/Hello.mp3").toString();
        assertTrue(text.contains("#3"));
        assertTrue(text.contains("Hello - Adele"));
        assertTrue(text.contains("4:55"));
        assertTrue(text.contains("MP3: Hello.mp3"));
    }
}
