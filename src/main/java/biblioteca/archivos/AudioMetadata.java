package biblioteca.archivos;

import biblioteca.modelo.Song;

import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Metadatos leídos de un archivo de audio. Cualquier campo puede faltar ({@code null} o 0)
 * porque muchos archivos reales no traen todas las etiquetas.
 */
public class AudioMetadata {
    private static final Pattern YEAR = Pattern.compile("(\\d{4})");
    private static final Pattern TRACK_PREFIX = Pattern.compile("^\\d{1,3}\\s*[.\\-)]\\s*");

    private String title;
    private String artist;
    private String album;
    private String genre;
    private int year;
    private int durationSeconds;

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

    /** Año, o 0 si no venía en el archivo. */
    public int getYear() {
        return year;
    }

    /** Duración en segundos, o 0 si no se pudo calcular. */
    public int getDurationSeconds() {
        return durationSeconds;
    }

    // Los "set" solo guardan el primer valor no vacío: así la etiqueta más completa gana
    // y las de respaldo (por ejemplo ID3v1) no sobrescriben lo ya leído.

    void setTitleIfAbsent(String value) {
        if (title == null) {
            title = clean(value);
        }
    }

    void setArtistIfAbsent(String value) {
        if (artist == null) {
            artist = clean(value);
        }
    }

    void setAlbumIfAbsent(String value) {
        if (album == null) {
            album = clean(value);
        }
    }

    void setGenreIfAbsent(String value) {
        if (genre == null) {
            genre = clean(value);
        }
    }

    void setYearIfAbsent(String value) {
        if (year == 0 && value != null) {
            Matcher matcher = YEAR.matcher(value);
            if (matcher.find()) {
                int parsed = Integer.parseInt(matcher.group(1));
                if (parsed > 0 && parsed <= 9999) {
                    year = parsed;
                }
            }
        }
    }

    void setDurationIfAbsent(long seconds) {
        if (durationSeconds == 0 && seconds > 0 && seconds <= Song.MAX_DURATION_SECONDS) {
            durationSeconds = (int) seconds;
        }
    }

    /**
     * Crea la canción con estos metadatos. Lo que falte se completa así: el título y el
     * artista salen del nombre del archivo ("Artista - Título.mp3" o "Título.mp3") y el
     * resto queda como "Desconocido".
     */
    public Song toSong(int id, Path file) {
        if (file == null) {
            throw new IllegalArgumentException("El archivo no puede ser null.");
        }
        String songTitle = title;
        String songArtist = artist;
        if (songTitle == null || songArtist == null) {
            String[] fromName = titleAndArtistFromFileName(file);
            if (songTitle == null) {
                songTitle = fromName[0];
            }
            if (songArtist == null) {
                songArtist = fromName[1];
            }
        }
        return new Song(id, songTitle, orUnknown(songArtist), orUnknown(album), orUnknown(genre),
                year, durationSeconds, file.toAbsolutePath().normalize().toString());
    }

    /** Devuelve {título, artista} a partir del nombre; el artista puede ser null. */
    static String[] titleAndArtistFromFileName(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        name = TRACK_PREFIX.matcher(name.replace('_', ' ').trim()).replaceFirst("").trim();
        int separator = name.indexOf(" - ");
        if (separator > 0 && separator + 3 < name.length()) {
            return new String[] {name.substring(separator + 3).trim(), name.substring(0, separator).trim()};
        }
        return new String[] {name.isEmpty() ? "Sin título" : name, null};
    }

    private static String orUnknown(String value) {
        return value == null ? Song.UNKNOWN : value;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.replace('\0', ' ').trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
