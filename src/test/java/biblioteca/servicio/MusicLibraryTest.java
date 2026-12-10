package biblioteca.servicio;

import biblioteca.estructura.SearchTrace;
import biblioteca.modelo.Song;
import biblioteca.modelo.SongKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MusicLibrary (biblioteca sobre Skip Lists)")
class MusicLibraryTest {

    @TempDir
    Path tempDir;

    private MusicLibrary library;
    private Song numb;
    private Song hello;
    private Song numbUsher;

    @BeforeEach
    void setUp() {
        library = new MusicLibrary(42L);
        numb = new Song(1, "Numb", "Linkin Park", "Meteora", "Rock", 2003, 187);
        hello = new Song(2, "Hello", "Adele", "25", "Pop", 2015, 295);
        numbUsher = new Song(3, "Numb", "Usher", "Looking 4 Myself", "R&B", 2012, 230);
    }

    private void addSamples() {
        library.add(numb);
        library.add(hello);
        library.add(numbUsher);
    }

    private static List<String> titles(List<Song> songs) {
        List<String> titles = new ArrayList<>();
        for (Song song : songs) {
            titles.add(song.getTitle() + "/" + song.getArtist());
        }
        return titles;
    }

    private static Path resourcesFolder() throws Exception {
        return Paths.get(MusicLibraryTest.class.getResource("/audio/id3v23.mp3").toURI()).getParent();
    }

    // ------------------------------------------------------------------ agregar

    @Test
    @DisplayName("Una biblioteca nueva está vacía")
    void newLibraryIsEmpty() {
        assertTrue(library.isEmpty());
        assertEquals(0, library.size());
        assertEquals(1, library.nextId());
        assertTrue(library.getAll().isEmpty());
        assertNull(library.findById(1));
        assertEquals(0.0, library.averageSearchCost().getSkipListAverage(), 0.0);
    }

    @Test
    @DisplayName("Agregar: se puede buscar por ID y la lista sale en orden alfabético")
    void addAndFind() {
        // Arrange + Act
        int height = library.add(numb);
        library.add(hello);
        library.add(numbUsher);
        // Assert
        assertEquals(3, library.size());
        assertSame(numb, library.findById(1));
        assertEquals(height, library.heightOf(numb));
        assertEquals(4, library.nextId());
        assertIterableEquals(Arrays.asList("Hello/Adele", "Numb/Linkin Park", "Numb/Usher"), titles(library.getAll()));
    }

    @Test
    @DisplayName("Agregar null, un ID repetido o un archivo repetido lanza excepción")
    void addInvalidThrows() {
        library.add(numb);
        assertThrows(IllegalArgumentException.class, () -> library.add(null));
        assertThrows(IllegalArgumentException.class,
                () -> library.add(new Song(1, "Otra", "X", "Y", "Z", 2000, 10)));
        library.add(new Song(5, "A", "B", "C", "D", 2000, 10, "/musica/a.mp3"));
        assertThrows(IllegalArgumentException.class,
                () -> library.add(new Song(6, "Otra", "B", "C", "D", 2000, 10, "/musica/../musica/a.mp3")));
        assertEquals(2, library.size());
    }

    // ------------------------------------------------------------------ eliminar

    @Test
    @DisplayName("Eliminar por ID quita la canción de todos los índices")
    void removeById() {
        addSamples();
        assertSame(hello, library.removeById(2));
        assertNull(library.findById(2));
        assertTrue(library.findByTitle("Hello").isEmpty());
        assertEquals(2, library.size());
        assertEquals(-1, library.heightOf(hello));
        library.add(hello); // el ID vuelve a estar libre
        assertEquals(3, library.size());
    }

    @Test
    @DisplayName("Eliminar un ID inexistente devuelve null")
    void removeAbsentId() {
        addSamples();
        assertNull(library.removeById(99));
        assertNull(library.removeById(0));
        assertEquals(3, library.size());
    }

    @Test
    @DisplayName("Eliminar una canción con archivo libera la ruta para importarla otra vez")
    void removeFreesFilePath() {
        Song withFile = new Song(1, "A", "B", "C", "D", 2000, 10, "/musica/a.mp3");
        library.add(withFile);
        library.removeById(1);
        library.add(new Song(2, "A", "B", "C", "D", 2000, 10, "/musica/a.mp3"));
        assertEquals(1, library.size());
    }

    // ------------------------------------------------------------------ actualizar

    @Test
    @DisplayName("Actualizar cambia la posición si cambia el título y conserva el ID")
    void updateMovesSong() {
        addSamples();
        Song updated = library.update(2, "Zombie", "Adele", "25", "Pop", 2015);
        assertEquals(2, updated.getId());
        assertSame(updated, library.findById(2));
        assertTrue(library.findByTitle("Hello").isEmpty());
        assertEquals("Zombie", library.getAll().get(2).getTitle());
        assertEquals(3, library.size());
    }

    @Test
    @DisplayName("Actualizar un ID inexistente devuelve null")
    void updateAbsent() {
        assertNull(library.update(9, "T", "A", "Al", "G", 2000));
    }

    @Test
    @DisplayName("Actualizar con datos inválidos lanza excepción y no cambia la biblioteca")
    void updateInvalidKeepsLibrary() {
        addSamples();
        assertThrows(IllegalArgumentException.class, () -> library.update(1, "", "A", "Al", "G", 2000));
        assertThrows(IllegalArgumentException.class, () -> library.update(1, "T", "A", "Al", "G", -4));
        assertSame(numb, library.findById(1));
        assertEquals(2, library.findByTitle("Numb").size());
    }

    // ------------------------------------------------------------------ búsquedas

    @Test
    @DisplayName("findByTitle devuelve todas las canciones con ese título, sin importar mayúsculas")
    void findByTitle() {
        addSamples();
        assertIterableEquals(Arrays.asList("Numb/Linkin Park", "Numb/Usher"), titles(library.findByTitle("nUmB")));
        assertTrue(library.findByTitle("Numbers").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> library.findByTitle(" "));
        assertThrows(IllegalArgumentException.class, () -> library.findByTitle(null));
    }

    @Test
    @DisplayName("searchByPrefix encuentra los títulos que empiezan con el texto")
    void searchByPrefix() {
        addSamples();
        library.add(new Song(4, "Numbers", "X", "Y", "Z", 2000, 10));
        library.add(new Song(5, "Nothing Else Matters", "Metallica", "Black", "Metal", 1991, 388));
        assertEquals(3, library.searchByPrefix("num").size());
        assertEquals(1, library.searchByPrefix("Not").size());
        assertTrue(library.searchByPrefix("xyz").isEmpty());
    }

    @Test
    @DisplayName("rangeByTitle incluye los títulos de los límites")
    void rangeByTitle() {
        addSamples();
        library.add(new Song(4, "Imagine", "John Lennon", "Imagine", "Rock", 1971, 183));
        assertIterableEquals(Arrays.asList("Hello/Adele", "Imagine/John Lennon"),
                titles(library.rangeByTitle("Hello", "Imagine")));
        assertEquals(4, library.rangeByTitle("A", "Z").size());
        assertThrows(IllegalArgumentException.class, () -> library.rangeByTitle("Z", "A"));
        assertThrows(IllegalArgumentException.class, () -> library.rangeByTitle("", "A"));
    }

    @Test
    @DisplayName("traceTitleSearch llega a la primera canción con ese título")
    void traceTitleSearch() {
        addSamples();
        SearchTrace<SongKey, Song> trace = library.traceTitleSearch("numb");
        assertSame(numb, trace.getLandedValue());
        assertEquals(library.levelCount(), trace.getSteps().size());
        assertTrue(trace.getComparisons() > 0);
        assertTrue(library.linearSearchComparisons("numb") > 0);
    }

    @Test
    @DisplayName("Con muchas canciones, los niveles ahorran comparaciones frente al nivel 0")
    void averageSearchCostShowsBenefit() {
        for (int i = 1; i <= 3000; i++) {
            library.add(new Song(i, String.format("Canción %05d", i), "Artista", "Álbum", "Pop", 2000, 100));
        }
        MusicLibrary.SearchCostSummary cost = library.averageSearchCost();
        assertTrue(cost.getSkipListAverage() < 60, "con niveles: " + cost.getSkipListAverage());
        assertTrue(cost.getLinearAverage() > 1000, "solo nivel 0: " + cost.getLinearAverage());
    }

    // ------------------------------------------------------------------ filtros

    @Test
    @DisplayName("Filtros por artista, género y año")
    void filters() {
        addSamples();
        assertEquals(1, library.filterByArtist("adele").size());
        assertEquals(1, library.filterByGenre("ROCK").size());
        assertEquals(1, library.filterByYear(2012).size());
        assertTrue(library.filterByArtist("Nadie").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> library.filterByArtist(null));
        assertThrows(IllegalArgumentException.class, () -> library.filterByGenre(""));
        assertThrows(IllegalArgumentException.class, () -> library.filterByYear(-1));
    }

    // ------------------------------------------------------------------ niveles

    @Test
    @DisplayName("El diagrama de niveles muestra los títulos y marca la canción indicada")
    void levelDiagram() {
        addSamples();
        String diagram = library.levelDiagram(10, hello);
        assertTrue(diagram.contains(">> Hello"));
        assertTrue(diagram.contains("Numb"));
        assertEquals(library.size(), library.nodesPerLevel()[0]);
        assertTrue(library.levelDiagram(10).contains("HEAD"));
    }

    @Test
    @DisplayName("clear vacía todos los índices")
    void clear() {
        addSamples();
        library.clear();
        assertTrue(library.isEmpty());
        assertNull(library.findById(1));
        assertEquals(1, library.nextId());
    }

    // ------------------------------------------------------------------ archivos reales

    @Test
    @DisplayName("Importar una carpeta agrega los audios válidos e informa los dañados")
    void importFolder() throws Exception {
        ImportReport report = library.importFolder(resourcesFolder());
        assertEquals(6, report.getAdded().size());
        assertEquals(1, report.getErrors().size());
        assertTrue(report.getErrors().get(0).contains("danado.mp3"));
        assertEquals(7, report.totalFiles());
        assertEquals(6, library.size());
        assertEquals(1, library.findByTitle("Canción Ñandú").size());
        Song tagless = library.findByTitle("Sin Etiquetas").get(0);
        assertEquals("Los Prueba", tagless.getArtist());
        assertTrue(tagless.hasFile());
    }

    @Test
    @DisplayName("Importar dos veces la misma carpeta no duplica canciones")
    void importTwiceSkipsDuplicates() throws Exception {
        library.importFolder(resourcesFolder());
        ImportReport second = library.importFolder(resourcesFolder());
        assertTrue(second.getAdded().isEmpty());
        assertEquals(6, second.getSkipped().size());
        assertEquals(6, library.size());
    }

    @Test
    @DisplayName("Importar una carpeta vacía no agrega nada; una inexistente lanza IOException")
    void importEmptyOrMissingFolder() throws Exception {
        assertEquals(0, library.importFolder(tempDir).totalFiles());
        Path missing = tempDir.resolve("no-existe");
        assertFalse(Files.exists(missing));
        assertThrows(IOException.class, () -> library.importFolder(missing));
    }
}
