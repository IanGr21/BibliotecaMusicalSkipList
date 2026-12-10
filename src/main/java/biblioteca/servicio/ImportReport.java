package biblioteca.servicio;

import biblioteca.modelo.Song;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Resultado de importar una carpeta: canciones agregadas, archivos repetidos y errores. */
public class ImportReport {
    private final List<Song> added = new ArrayList<>();
    private final List<String> skipped = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    void addSong(Song song) {
        added.add(song);
    }

    void addSkipped(String message) {
        skipped.add(message);
    }

    void addError(String message) {
        errors.add(message);
    }

    public List<Song> getAdded() {
        return Collections.unmodifiableList(added);
    }

    /** Archivos que ya estaban en la biblioteca. */
    public List<String> getSkipped() {
        return Collections.unmodifiableList(skipped);
    }

    /** Archivos que no se pudieron leer. */
    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public int totalFiles() {
        return added.size() + skipped.size() + errors.size();
    }
}
