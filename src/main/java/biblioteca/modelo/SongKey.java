package biblioteca.modelo;

import java.util.Objects;

/**
 * Clave compuesta con la que la Skip List principal ordena las canciones:
 * título, luego artista y por último ID (sin distinguir mayúsculas y minúsculas).
 *
 * <p>Además de las claves "exactas" de cada canción existen claves <b>límite</b>
 * ({@link #lowerBound} y {@link #upperBound}) que quedan antes o después de todas las
 * canciones con un título dado. Con ellas se buscan títulos o rangos de títulos usando
 * la Skip List sin conocer el artista ni el ID.</p>
 */
public final class SongKey implements Comparable<SongKey> {
    private static final int LOWER = -1;
    private static final int EXACT = 0;
    private static final int UPPER = 1;

    private final String title;
    private final String artist;
    private final int id;
    private final int bound;

    private SongKey(String title, String artist, int id, int bound) {
        if (title == null) {
            throw new IllegalArgumentException("El título de la clave no puede ser null.");
        }
        this.title = title.trim();
        this.artist = artist;
        this.id = id;
        this.bound = bound;
    }

    /** Clave exacta de una canción. */
    public static SongKey of(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("La canción no puede ser null.");
        }
        return new SongKey(song.getTitle(), song.getArtist(), song.getId(), EXACT);
    }

    /** Clave menor que cualquier canción con ese título (y mayor que los títulos anteriores). */
    public static SongKey lowerBound(String title) {
        return new SongKey(title, "", 0, LOWER);
    }

    /** Clave mayor que cualquier canción con ese título (y menor que los títulos siguientes). */
    public static SongKey upperBound(String title) {
        return new SongKey(title, "", 0, UPPER);
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public int getId() {
        return id;
    }

    public boolean isBound() {
        return bound != EXACT;
    }

    @Override
    public int compareTo(SongKey other) {
        int result = title.compareToIgnoreCase(other.title);
        if (result != 0) {
            return result;
        }
        if (bound != EXACT || other.bound != EXACT) {
            return Integer.compare(bound, other.bound);
        }
        result = artist.compareToIgnoreCase(other.artist);
        if (result != 0) {
            return result;
        }
        return Integer.compare(id, other.id);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof SongKey && compareTo((SongKey) obj) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bound, bound == EXACT ? id : 0);
    }

    @Override
    public String toString() {
        if (bound == LOWER) {
            return "(inicio de \"" + title + "\")";
        }
        if (bound == UPPER) {
            return "(fin de \"" + title + "\")";
        }
        return title + " / " + artist + " / #" + id;
    }
}
