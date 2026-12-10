package biblioteca.app;

import biblioteca.archivos.AudioMetadataReader;
import biblioteca.archivos.AudioPlayer;
import biblioteca.estructura.SearchTrace;
import biblioteca.modelo.Song;
import biblioteca.modelo.SongKey;
import biblioteca.servicio.ImportReport;
import biblioteca.servicio.MusicLibrary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * Aplicación de consola de la Biblioteca Musical Digital.
 *
 * <p>Uso: {@code java -jar biblioteca-musical.jar [carpeta-de-musica]}. Si se indica una
 * carpeta, se importan sus archivos al iniciar.</p>
 */
public class Main {
    private static final int DIAGRAM_ROWS = 20;
    private static final String DEMO_FOLDER = "musica-demo";

    private final Scanner scanner = new Scanner(System.in);
    private final MusicLibrary library = new MusicLibrary();

    public static void main(String[] args) {
        new Main().run(args);
    }

    private void run(String[] args) {
        System.out.println("Biblioteca Musical Digital con Skip List - ISC-211 Estructuras de Datos");
        if (args.length > 0) {
            importFolder(Paths.get(args[0]));
        } else if (Files.isDirectory(Paths.get(DEMO_FOLDER))
                && askYesNo("¿Importar la carpeta de demostración '" + DEMO_FOLDER + "'? (s/n): ")) {
            importFolder(Paths.get(DEMO_FOLDER));
        }
        while (true) {
            printMenu();
            String option = readLine("Opción: ");
            try {
                switch (option) {
                    case "1": importFolder(Paths.get(readRequired("Ruta de la carpeta con música: "))); break;
                    case "2": addSong(); break;
                    case "3": deleteSong(); break;
                    case "4": searchByTitle(); break;
                    case "5": printResults(library.searchByPrefix(readRequired("El título empieza con: "))); break;
                    case "6": searchById(); break;
                    case "7": updateSong(); break;
                    case "8": showLibrary(); break;
                    case "9": showLevels(); break;
                    case "10": rangeSearch(); break;
                    case "11": filterSongs(); break;
                    case "12": playSong(); break;
                    case "13": showStatistics(); break;
                    case "14": addTestSongs(); break;
                    case "0":
                        System.out.println("¡Hasta luego!");
                        return;
                    default:
                        System.out.println("Opción no válida.");
                }
            } catch (IllegalArgumentException ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("============== BIBLIOTECA MUSICAL (Skip List) ==============");
        System.out.printf("Canciones: %d | Niveles en uso: %d%n", library.size(), library.levelCount());
        System.out.println(" 1. Importar carpeta de música (MP3 / WAV / FLAC)");
        System.out.println(" 2. Agregar canción (desde un archivo o escribiendo los datos)");
        System.out.println(" 3. Eliminar canción");
        System.out.println(" 4. Buscar por título (muestra el recorrido por los niveles)");
        System.out.println(" 5. Buscar por el inicio del título");
        System.out.println(" 6. Buscar por ID");
        System.out.println(" 7. Actualizar datos de una canción");
        System.out.println(" 8. Mostrar biblioteca en orden alfabético");
        System.out.println(" 9. Ver los niveles de la Skip List");
        System.out.println("10. Canciones en un rango de títulos");
        System.out.println("11. Filtrar por artista, género o año");
        System.out.println("12. Reproducir canción");
        System.out.println("13. Estadísticas: nodos por nivel y costo de búsqueda");
        System.out.println("14. Agregar canciones de prueba generadas (para ver la diferencia con muchas canciones)");
        System.out.println(" 0. Salir");
    }

    // ================================================================== agregar / eliminar

    private void importFolder(Path folder) {
        try {
            int levelsBefore = library.levelCount();
            ImportReport report = library.importFolder(folder);
            System.out.printf("Se revisaron %d archivo(s) en %s%n", report.totalFiles(), folder.toAbsolutePath());
            System.out.printf("  Agregadas: %d | Ya estaban: %d | Con error: %d%n",
                    report.getAdded().size(), report.getSkipped().size(), report.getErrors().size());
            for (Song song : report.getAdded()) {
                System.out.printf("  + %-40s altura %d%n", song.getTitle() + " - " + song.getArtist(),
                        library.heightOf(song));
            }
            for (String error : report.getErrors()) {
                System.out.println("  ! " + error);
            }
            System.out.printf("Niveles en uso: %d -> %d%n", levelsBefore, library.levelCount());
        } catch (IOException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void addSong() {
        String mode = readLine("¿Desde un archivo de audio (1) o escribiendo los datos (2)? ");
        Song song;
        if (mode.equals("1")) {
            Path file = Paths.get(readRequired("Ruta del archivo (.mp3, .wav o .flac): "));
            try {
                song = AudioMetadataReader.read(file).toSong(library.nextId(), file);
            } catch (IOException ex) {
                System.out.println("Error: " + ex.getMessage());
                return;
            }
            System.out.println("Datos leídos del archivo: " + song);
        } else if (mode.equals("2")) {
            String title = readRequired("Título: ");
            String artist = readRequired("Artista: ");
            String album = orUnknown(readLine("Álbum (Enter = desconocido): "));
            String genre = orUnknown(readLine("Género (Enter = desconocido): "));
            int year = readIntOrDefault("Año (Enter = desconocido): ", 0);
            int duration = readDuration("Duración m:ss (Enter = desconocida): ");
            song = new Song(library.nextId(), title, artist, album, genre, year, duration);
        } else {
            System.out.println("Opción no válida.");
            return;
        }

        int levelsBefore = library.levelCount();
        int height = library.add(song);
        System.out.println();
        System.out.println("Canción agregada con ID " + song.getId() + ".");
        System.out.println("Se \"lanzó una moneda\" para decidir su altura: salió altura " + height
                + ", así que el nodo quedó enlazado en " + levelList(height) + ".");
        if (library.levelCount() > levelsBefore) {
            System.out.println("Es el nodo más alto hasta ahora: la Skip List pasó de " + levelsBefore
                    + " a " + library.levelCount() + " niveles.");
        }
        System.out.println("En cada uno de esos niveles se reconectaron 2 enlaces (anterior -> nuevo -> siguiente):");
        System.out.println(library.levelDiagram(DIAGRAM_ROWS, song));
    }

    private void deleteSong() {
        Song song = library.findById(readInt("ID de la canción a eliminar (use la opción 8 para ver los IDs): "));
        if (song == null) {
            System.out.println("No existe una canción con ese ID.");
            return;
        }
        System.out.println("Antes de eliminar (el nodo marcado con >> se va a quitar):");
        System.out.println(library.levelDiagram(DIAGRAM_ROWS, song));
        Song neighbor = neighborOf(song);
        int height = library.heightOf(song);
        int levelsBefore = library.levelCount();
        library.removeById(song.getId());
        System.out.println("Se eliminó: " + song.getTitle() + " - " + song.getArtist());
        System.out.println("Su nodo tenía altura " + height + ": en " + levelList(height)
                + " el nodo anterior ahora apunta directamente al siguiente.");
        if (library.levelCount() < levelsBefore) {
            System.out.println("Los niveles superiores quedaron vacíos: la Skip List bajó de "
                    + levelsBefore + " a " + library.levelCount() + " niveles.");
        }
        if (!library.isEmpty()) {
            System.out.println("Después de eliminar:");
            System.out.println(library.levelDiagram(DIAGRAM_ROWS, neighbor));
        }
    }

    // ================================================================== búsquedas

    private void searchByTitle() {
        String title = readRequired("Título exacto (sin importar mayúsculas): ");
        SearchTrace<SongKey, Song> trace = library.traceTitleSearch(title);
        System.out.println();
        System.out.println("Recorrido de la búsqueda de \"" + title + "\" (de arriba hacia abajo):");
        for (SearchTrace.LevelStep<SongKey> step : trace.getSteps()) {
            StringBuilder line = new StringBuilder();
            line.append(String.format("  Nivel %2d: desde %s", step.getLevel(),
                    step.startsAtHead() ? "HEAD" : quote(step.getStartKey())));
            if (step.getAdvancedOver().isEmpty()) {
                line.append(", no avanza");
            } else {
                line.append(", salta a");
                for (SongKey key : step.getAdvancedOver()) {
                    line.append(' ').append(quote(key)).append(',');
                }
                line.setLength(line.length() - 1);
            }
            line.append(step.reachedEndOfLevel()
                    ? "; llega al final del nivel"
                    : "; se detiene antes de " + quote(step.getStoppedBefore()) + " (no es menor)");
            line.append(step.getLevel() > 0 ? " -> baja" : "");
            System.out.println(line);
        }

        List<Song> found = library.findByTitle(title);
        long linear = library.linearSearchComparisons(title);
        System.out.println();
        if (found.isEmpty()) {
            System.out.println("No hay canciones con ese título.");
        } else {
            System.out.println("Encontrada(s):");
            printResults(found);
        }
        System.out.printf("Comparaciones con la Skip List: %d (avanzó sobre %d nodo(s) en total).%n",
                trace.getComparisons(), trace.getNodesVisited());
        System.out.printf("Comparaciones usando solo el nivel 0 (una lista enlazada ordenada común): %d.%n", linear);
    }

    private void searchById() {
        Song song = library.findById(readInt("ID: "));
        System.out.println(song == null ? "No existe una canción con ese ID." : song.toString());
    }

    private void rangeSearch() {
        String min = readRequired("Título inicial: ");
        String max = readRequired("Título final: ");
        printResults(library.rangeByTitle(min, max));
    }

    private void filterSongs() {
        String option = readLine("Filtrar por artista (1), género (2) o año (3): ");
        switch (option) {
            case "1": printResults(library.filterByArtist(readRequired("Artista: "))); break;
            case "2": printResults(library.filterByGenre(readRequired("Género: "))); break;
            case "3": printResults(library.filterByYear(readInt("Año: "))); break;
            default: System.out.println("Opción no válida.");
        }
    }

    // ================================================================== actualizar / mostrar

    private void updateSong() {
        Song song = library.findById(readInt("ID de la canción a actualizar: "));
        if (song == null) {
            System.out.println("No existe una canción con ese ID.");
            return;
        }
        System.out.println("Actual: " + song);
        System.out.println("Presione Enter para dejar un dato igual.");
        String title = orDefault(readLine("Título [" + song.getTitle() + "]: "), song.getTitle());
        String artist = orDefault(readLine("Artista [" + song.getArtist() + "]: "), song.getArtist());
        String album = orDefault(readLine("Álbum [" + song.getAlbum() + "]: "), song.getAlbum());
        String genre = orDefault(readLine("Género [" + song.getGenre() + "]: "), song.getGenre());
        int year = readIntOrDefault("Año [" + song.getYear() + "]: ", song.getYear());
        Song updated = library.update(song.getId(), title, artist, album, genre, year);
        System.out.println("Actualizada: " + updated);
        if (!SongKey.of(song).equals(SongKey.of(updated))) {
            System.out.println("Cambió el título o el artista: el nodo se quitó y se volvió a insertar en su"
                    + " nueva posición (altura nueva: " + library.heightOf(updated) + ").");
        }
    }

    private void showLibrary() {
        if (library.isEmpty()) {
            System.out.println("La biblioteca está vacía.");
            return;
        }
        printResults(library.getAll());
    }

    private void showLevels() {
        if (library.isEmpty()) {
            System.out.println("La biblioteca está vacía.");
            return;
        }
        System.out.println("Cada fila es una canción en orden alfabético; cada columna es un nivel.");
        System.out.println("[o] = el nodo está en ese nivel | = el enlace de ese nivel pasa de largo.");
        String around = library.size() > DIAGRAM_ROWS
                ? readLine("Hay " + library.size() + " canciones. ID para centrar el diagrama (Enter = inicio): ")
                : "";
        Song center = around.isEmpty() ? null : library.findById(parseIntOrZero(around));
        System.out.println(library.levelDiagram(DIAGRAM_ROWS, center));
    }

    private void showStatistics() {
        int n = library.size();
        if (n == 0) {
            System.out.println("La biblioteca está vacía.");
            return;
        }
        System.out.printf("Canciones: %d | Niveles en uso: %d | probabilidad de subir de nivel: 0.5%n",
                n, library.levelCount());
        System.out.println("Nivel   Nodos   Esperado (n / 2^nivel)");
        int[] perLevel = library.nodesPerLevel();
        for (int level = 0; level < perLevel.length; level++) {
            System.out.printf("%5d %7d %12.1f%n", level, perLevel[level], n / Math.pow(2, level));
        }
        MusicLibrary.SearchCostSummary cost = library.averageSearchCost();
        System.out.println();
        System.out.println("Promedio de comparaciones para encontrar una canción de la biblioteca:");
        System.out.printf("  Con la Skip List (usando los niveles): %8.1f%n", cost.getSkipListAverage());
        System.out.printf("  Solo con el nivel 0 (lista ordenada):  %8.1f%n", cost.getLinearAverage());
        System.out.printf("  Referencia: log2(n) = %.1f   n/2 = %.1f%n", Math.log(n) / Math.log(2), n / 2.0);
        if (n < 200) {
            System.out.println("  (Con pocas canciones la diferencia es pequeña; la opción 14 agrega canciones de"
                    + " prueba para verla a gran escala.)");
        }
    }

    private void addTestSongs() {
        int count = readInt("¿Cuántas canciones de prueba agregar? (por ejemplo 5000): ");
        if (count < 1 || count > 200_000) {
            System.out.println("Ingrese un número entre 1 y 200000.");
            return;
        }
        String[] words = {"Amor", "Noche", "Luna", "Fuego", "Camino", "Cielo", "Mar", "Sueño", "Ciudad",
            "Lluvia", "Corazón", "Tiempo", "Viento", "Estrella", "Silencio", "Ritmo"};
        String[] genres = {"Rock", "Pop", "Jazz", "Salsa", "Reggaetón", "Clásica", "Electrónica", "Punta"};
        Random random = new Random();
        for (int i = 0; i < count; i++) {
            String title = words[random.nextInt(words.length)] + " " + words[random.nextInt(words.length)]
                    + " " + (random.nextInt(9000) + 1000);
            library.add(new Song(library.nextId(), title, "Artista de prueba " + (random.nextInt(200) + 1),
                    "Álbum de prueba", genres[random.nextInt(genres.length)], 1970 + random.nextInt(56),
                    120 + random.nextInt(240)));
        }
        System.out.println("Se agregaron " + count + " canciones de prueba (sin archivo de audio).");
        System.out.println("Use la opción 13 para comparar el costo de búsqueda.");
    }

    private void playSong() {
        Song song = library.findById(readInt("ID de la canción a reproducir: "));
        if (song == null) {
            System.out.println("No existe una canción con ese ID.");
            return;
        }
        try {
            if (AudioPlayer.canPlayInternally(song)) {
                System.out.println("Reproduciendo " + song.getTitle() + "... presione Enter para detener.");
            }
            System.out.println(AudioPlayer.play(song, () -> readLine("")));
        } catch (IOException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    // ================================================================== utilidades de consola

    private Song neighborOf(Song song) {
        List<Song> all = library.getAll();
        int index = all.indexOf(song);
        if (index + 1 < all.size()) {
            return all.get(index + 1);
        }
        return index > 0 ? all.get(index - 1) : null;
    }

    private static String levelList(int height) {
        if (height == 1) {
            return "el nivel 0";
        }
        StringBuilder sb = new StringBuilder("los niveles ");
        for (int level = 0; level < height; level++) {
            sb.append(level).append(level == height - 2 ? " y " : (level < height - 1 ? ", " : ""));
        }
        return sb.toString();
    }

    private static String quote(SongKey key) {
        return "\"" + key.getTitle() + "\"";
    }

    private static void printResults(List<Song> results) {
        if (results.isEmpty()) {
            System.out.println("No hay resultados.");
            return;
        }
        for (Song song : results) {
            System.out.println(song);
        }
        System.out.println("(" + results.size() + " resultado(s))");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println();
            System.out.println("Fin de la entrada. ¡Hasta luego!");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    private String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Este dato es obligatorio.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException ex) {
                System.out.println("Ingrese un número entero.");
            }
        }
    }

    private int readIntOrDefault(String prompt, int defaultValue) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return defaultValue;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                System.out.println("Ingrese un número entero.");
            }
        }
    }

    private int readDuration(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return 0;
            }
            try {
                return Song.parseDuration(value);
            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    private boolean askYesNo(String prompt) {
        return readLine(prompt).toLowerCase().startsWith("s");
    }

    private static int parseIntOrZero(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String orUnknown(String value) {
        return value.isEmpty() ? Song.UNKNOWN : value;
    }

    private static String orDefault(String value, String defaultValue) {
        return value.isEmpty() ? defaultValue : value;
    }
}
