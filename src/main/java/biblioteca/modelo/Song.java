package biblioteca.modelo;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Canción de la biblioteca. Es inmutable: para cambiar sus datos se crea una nueva versión
 * con {@link #withDetails}, así nunca cambia la clave de un nodo que ya está en la Skip List.
 *
 * <p>Una canción puede venir de un archivo de audio real ({@link #getFilePath()}) o
 * registrarse a mano (sin archivo).</p>
 */
public final class Song {
    public static final String UNKNOWN = "Desconocido";
    public static final int MAX_DURATION_SECONDS = 24 * 60 * 60;

    private final int id;
    private final String title;
    private final String artist;
    private final String album;
    private final String genre;
    private final int year;
    private final int durationSeconds;
    private final String filePath;

    /**
     * @param year            año de publicación, 0 si se desconoce
     * @param durationSeconds duración en segundos, 0 si se desconoce
     * @param filePath        ruta del archivo de audio, o {@code null} si no tiene
     */
    public Song(int id, String title, String artist, String album, String genre,
                int year, int durationSeconds, String filePath) {
        if (id <= 0) {
            throw new IllegalArgumentException("El ID debe ser positivo.");
        }
        if (year < 0 || year > 9999) {
            throw new IllegalArgumentException("El año debe estar entre 0 y 9999 (0 = desconocido).");
        }
        if (durationSeconds < 0 || durationSeconds > MAX_DURATION_SECONDS) {
            throw new IllegalArgumentException("La duración debe estar entre 0 y 24 horas (0 = desconocida).");
        }
        this.id = id;
        this.title = requireText(title, "El título");
        this.artist = requireText(artist, "El artista");
        this.album = requireText(album, "El álbum");
        this.genre = requireText(genre, "El género");
        this.year = year;
        this.durationSeconds = durationSeconds;
        this.filePath = filePath == null || filePath.trim().isEmpty() ? null : filePath.trim();
    }

    /** Canción sin archivo de audio. */
    public Song(int id, String title, String artist, String album, String genre, int year, int durationSeconds) {
        this(id, title, artist, album, genre, year, durationSeconds, null);
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getAlbum() {
        return album;
    }

    public String getGenre() {
        return genre;
    }

    public int getYear() {
        return year;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    /** Ruta del archivo de audio, o {@code null}. */
    public String getFilePath() {
        return filePath;
    }

    public boolean hasFile() {
        return filePath != null;
    }

    /** Extensión del archivo en mayúsculas (MP3, WAV, FLAC) o cadena vacía si no tiene archivo. */
    public String getFormat() {
        if (filePath == null) {
            return "";
        }
        String name = Paths.get(filePath).getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toUpperCase(Locale.ROOT);
    }

    /** Duración como m:ss, o "--:--" si se desconoce. */
    public String getFormattedDuration() {
        return formatDuration(durationSeconds);
    }

    /** Nueva versión con otros metadatos; conserva ID, duración y archivo. */
    public Song withDetails(String newTitle, String newArtist, String newAlbum, String newGenre, int newYear) {
        return new Song(id, newTitle, newArtist, newAlbum, newGenre, newYear, durationSeconds, filePath);
    }

    /** Convierte segundos en "m:ss" (o "h:mm:ss"). 0 se muestra como "--:--". */
    public static String formatDuration(int seconds) {
        if (seconds <= 0) {
            return "--:--";
        }
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
    }

    /**
     * Lee una duración escrita como "m:ss" (por ejemplo "3:49") o como segundos ("229").
     *
     * @throws IllegalArgumentException si el texto no tiene un formato válido
     */
    public static int parseDuration(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("La duración no puede estar vacía.");
        }
        String value = text.trim();
        try {
            if (!value.contains(":")) {
                return checkDuration(Integer.parseInt(value));
            }
            String[] parts = value.split(":");
            if (parts.length != 2) {
                throw new IllegalArgumentException("Use el formato m:ss, por ejemplo 3:49.");
            }
            int minutes = Integer.parseInt(parts[0]);
            int seconds = Integer.parseInt(parts[1]);
            if (minutes < 0 || seconds < 0 || seconds > 59 || parts[1].length() != 2) {
                throw new IllegalArgumentException("Use el formato m:ss, por ejemplo 3:49.");
            }
            return checkDuration(minutes * 60 + seconds);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Use el formato m:ss, por ejemplo 3:49.");
        }
    }

    private static int checkDuration(int seconds) {
        if (seconds < 0 || seconds > MAX_DURATION_SECONDS) {
            throw new IllegalArgumentException("La duración debe estar entre 0 y 24 horas.");
        }
        return seconds;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " no puede estar vacío.");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        String text = String.format("#%-4d %s - %s | Álbum: %s | Género: %s | Año: %s | %s",
                id, title, artist, album, genre, year == 0 ? "----" : String.valueOf(year), getFormattedDuration());
        return hasFile() ? text + " | " + getFormat() + ": " + fileName() : text;
    }

    private String fileName() {
        Path name = Paths.get(filePath).getFileName();
        return name == null ? filePath : name.toString();
    }

    /** Dos canciones son iguales si tienen el mismo ID. */
    @Override
    public boolean equals(Object obj) {
        return obj instanceof Song && ((Song) obj).id == id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}
