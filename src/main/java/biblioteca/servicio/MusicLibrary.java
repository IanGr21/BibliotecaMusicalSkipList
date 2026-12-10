package biblioteca.servicio;

import biblioteca.archivos.AudioFileScanner;
import biblioteca.archivos.AudioMetadataReader;
import biblioteca.estructura.SearchTrace;
import biblioteca.estructura.SkipList;
import biblioteca.modelo.Song;
import biblioteca.modelo.SongKey;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Biblioteca musical digital. Toda la información vive en Skip Lists propias
 * (la misma clase genérica, con distintos tipos de clave):
 *
 * <ul>
 *   <li>{@code byTitle}: {@code SkipList<SongKey, Song>}, el índice principal, ordenado por
 *       título, artista e ID. Da el orden alfabético, la búsqueda por título y los rangos.</li>
 *   <li>{@code byId}: {@code SkipList<Integer, Song>}, para buscar por ID y evitar IDs repetidos.</li>
 *   <li>{@code byFile}: {@code SkipList<String, Song>}, por ruta de archivo, para no importar
 *       dos veces el mismo archivo.</li>
 * </ul>
 */
public class MusicLibrary {

    /** Costo promedio de búsqueda: Skip List contra recorrer solo el nivel 0 (lista ordenada). */
    public static class SearchCostSummary {
        private final double skipListAverage;
        private final double linearAverage;

        public SearchCostSummary(double skipListAverage, double linearAverage) {
            this.skipListAverage = skipListAverage;
            this.linearAverage = linearAverage;
        }

        public double getSkipListAverage() {
            return skipListAverage;
        }

        public double getLinearAverage() {
            return linearAverage;
        }
    }

    private final SkipList<SongKey, Song> byTitle;
    private final SkipList<Integer, Song> byId;
    private final SkipList<String, Song> byFile;
    private int lastId;

    public MusicLibrary() {
        this(new Random());
    }

    /** Biblioteca con alturas repetibles (útil para pruebas y demostraciones). */
    public MusicLibrary(long seed) {
        this(new Random(seed));
    }

    private MusicLibrary(Random random) {
        byTitle = new SkipList<>(Comparator.<SongKey>naturalOrder(), SkipList.DEFAULT_MAX_LEVEL,
                SkipList.DEFAULT_PROBABILITY, random);
        byId = new SkipList<>(Comparator.<Integer>naturalOrder(), SkipList.DEFAULT_MAX_LEVEL,
                SkipList.DEFAULT_PROBABILITY, random);
        byFile = new SkipList<>(Comparator.<String>naturalOrder(), SkipList.DEFAULT_MAX_LEVEL,
                SkipList.DEFAULT_PROBABILITY, random);
    }

    // ------------------------------------------------------------------ agregar / eliminar / actualizar

    /** ID libre para la siguiente canción. */
    public int nextId() {
        return lastId + 1;
    }

    /**
     * Agrega una canción a los tres índices.
     *
     * @return la altura que se sorteó para su nodo en el índice principal
     * @throws IllegalArgumentException si es null, si el ID ya existe o si el archivo ya está en la biblioteca
     */
    public int add(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("La canción no puede ser null.");
        }
        if (byId.contains(song.getId())) {
            throw new IllegalArgumentException("Ya existe una canción con el ID " + song.getId() + ".");
        }
        String fileKey = fileKey(song.getFilePath());
        if (fileKey != null && byFile.contains(fileKey)) {
            throw new IllegalArgumentException("Ese archivo ya está en la biblioteca: " + song.getFilePath());
        }
        int height = byTitle.insert(SongKey.of(song), song);
        byId.insert(song.getId(), song);
        if (fileKey != null) {
            byFile.insert(fileKey, song);
        }
        lastId = Math.max(lastId, song.getId());
        return height;
    }

    /** Elimina la canción con ese ID de todos los índices. Devuelve la canción eliminada o {@code null}. */
    public Song removeById(int id) {
        Song song = findById(id);
        if (song == null) {
            return null;
        }
        byTitle.remove(SongKey.of(song));
        byId.remove(id);
        String fileKey = fileKey(song.getFilePath());
        if (fileKey != null) {
            byFile.remove(fileKey);
        }
        return song;
    }

    /**
     * Cambia los metadatos de una canción. Como el título y el artista forman la clave,
     * se retira el nodo y se vuelve a insertar en su nueva posición.
     *
     * @return la nueva versión, o {@code null} si no existe una canción con ese ID
     * @throws IllegalArgumentException si los datos nuevos no son válidos (la biblioteca no cambia)
     */
    public Song update(int id, String title, String artist, String album, String genre, int year) {
        Song old = findById(id);
        if (old == null) {
            return null;
        }
        Song updated = old.withDetails(title, artist, album, genre, year); // valida antes de tocar nada
        byTitle.remove(SongKey.of(old));
        byTitle.insert(SongKey.of(updated), updated);
        byId.remove(id);
        byId.insert(id, updated);
        String fileKey = fileKey(updated.getFilePath());
        if (fileKey != null) {
            byFile.remove(fileKey);
            byFile.insert(fileKey, updated);
        }
        return updated;
    }

    /** Vacía la biblioteca. */
    public void clear() {
        byTitle.clear();
        byId.clear();
        byFile.clear();
        lastId = 0;
    }

    // ------------------------------------------------------------------ archivos reales

    /**
     * Importa todos los .mp3, .wav y .flac de una carpeta (y subcarpetas), leyendo sus
     * etiquetas. Los archivos que ya estaban se omiten y los que no se pueden leer se reportan.
     *
     * @throws IOException si la carpeta no existe
     */
    public ImportReport importFolder(Path folder) throws IOException {
        ImportReport report = new ImportReport();
        for (Path file : AudioFileScanner.scan(folder)) {
            String fileKey = fileKey(file.toString());
            if (byFile.contains(fileKey)) {
                report.addSkipped(file.getFileName() + " (ya estaba en la biblioteca)");
                continue;
            }
            try {
                Song song = AudioMetadataReader.read(file).toSong(nextId(), file);
                add(song);
                report.addSong(song);
            } catch (IOException | RuntimeException ex) {
                report.addError(file.getFileName() + ": " + ex.getMessage());
            }
        }
        return report;
    }

    // ------------------------------------------------------------------ búsquedas

    public Song findById(int id) {
        return id <= 0 ? null : byId.get(id);
    }

    /** Canciones con exactamente ese título (sin distinguir mayúsculas). O(log n + k). */
    public List<Song> findByTitle(String title) {
        String value = requireText(title, "El título");
        return byTitle.range(SongKey.lowerBound(value), SongKey.upperBound(value));
    }

    /** Canciones cuyo título empieza con el texto dado. O(log n + k). */
    public List<Song> searchByPrefix(String prefix) {
        String value = requireText(prefix, "El texto a buscar");
        return byTitle.range(SongKey.lowerBound(value), SongKey.upperBound(value + Character.MAX_VALUE));
    }

    /** Canciones con título entre {@code minTitle} y {@code maxTitle}, ambos incluidos. O(log n + k). */
    public List<Song> rangeByTitle(String minTitle, String maxTitle) {
        String min = requireText(minTitle, "El título mínimo");
        String max = requireText(maxTitle, "El título máximo");
        if (min.compareToIgnoreCase(max) > 0) {
            throw new IllegalArgumentException("El título mínimo va después del máximo en orden alfabético.");
        }
        return byTitle.range(SongKey.lowerBound(min), SongKey.upperBound(max));
    }

    /**
     * Búsqueda por título registrando el camino por los niveles del índice principal.
     * La búsqueda llega a la primera canción con ese título (si existe).
     */
    public SearchTrace<SongKey, Song> traceTitleSearch(String title) {
        return byTitle.trace(SongKey.lowerBound(requireText(title, "El título")));
    }

    /** Comparaciones que costaría la misma búsqueda recorriendo solo el nivel 0 (lista ordenada). */
    public long linearSearchComparisons(String title) {
        return byTitle.linearSearchComparisons(SongKey.lowerBound(requireText(title, "El título")));
    }

    /** Promedio de comparaciones para encontrar cada canción: con niveles y solo con el nivel 0. */
    public SearchCostSummary averageSearchCost() {
        if (byTitle.isEmpty()) {
            return new SearchCostSummary(0, 0);
        }
        long skip = 0;
        long linear = 0;
        for (SongKey key : byTitle.keys()) {
            skip += byTitle.trace(key).getComparisons();
            linear += byTitle.linearSearchComparisons(key);
        }
        return new SearchCostSummary(skip / (double) byTitle.size(), linear / (double) byTitle.size());
    }

    // ------------------------------------------------------------------ filtros (recorrido completo)

    public List<Song> filterByArtist(String artist) {
        String value = requireText(artist, "El artista");
        return filter(song -> song.getArtist().equalsIgnoreCase(value));
    }

    public List<Song> filterByGenre(String genre) {
        String value = requireText(genre, "El género");
        return filter(song -> song.getGenre().equalsIgnoreCase(value));
    }

    public List<Song> filterByYear(int year) {
        if (year < 0 || year > 9999) {
            throw new IllegalArgumentException("El año debe estar entre 0 y 9999.");
        }
        return filter(song -> song.getYear() == year);
    }

    private List<Song> filter(Predicate<Song> condition) {
        List<Song> result = new ArrayList<>();
        for (Song song : byTitle) {
            if (condition.test(song)) {
                result.add(song);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ consulta general y niveles

    /** Todas las canciones en orden alfabético (recorrido del nivel 0). */
    public List<Song> getAll() {
        return byTitle.values();
    }

    public int size() {
        return byTitle.size();
    }

    public boolean isEmpty() {
        return byTitle.isEmpty();
    }

    /** Altura del nodo de la canción en el índice principal, o -1 si no está. */
    public int heightOf(Song song) {
        return song == null ? -1 : byTitle.heightOf(SongKey.of(song));
    }

    public int levelCount() {
        return byTitle.levelCount();
    }

    public int[] nodesPerLevel() {
        return byTitle.nodesPerLevel();
    }

    /** Diagrama de los niveles del índice principal, con los títulos como etiquetas. */
    public String levelDiagram(int maxRows) {
        return byTitle.toLevelDiagram(SongKey::getTitle, maxRows, null);
    }

    /** Diagrama de niveles centrado en una canción, que se marca con {@code >>}. */
    public String levelDiagram(int maxRows, Song highlight) {
        return byTitle.toLevelDiagram(SongKey::getTitle, maxRows, highlight == null ? null : SongKey.of(highlight));
    }

    // ------------------------------------------------------------------ auxiliares

    private static String fileKey(String path) {
        return path == null ? null : Paths.get(path).toAbsolutePath().normalize().toString();
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return value.trim();
    }
}
