package biblioteca.archivos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Busca archivos de audio soportados (.mp3, .wav, .flac) dentro de una carpeta y sus subcarpetas. */
public final class AudioFileScanner {

    private AudioFileScanner() {
    }

    /**
     * @return las rutas de los archivos de audio encontrados, ordenadas
     * @throws IllegalArgumentException si la ruta es null
     * @throws IOException              si la carpeta no existe o no se puede leer
     */
    public static List<Path> scan(Path folder) throws IOException {
        if (folder == null) {
            throw new IllegalArgumentException("La carpeta no puede ser null.");
        }
        if (!Files.isDirectory(folder)) {
            throw new IOException("No existe la carpeta: " + folder.toAbsolutePath());
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(AudioMetadataReader::isSupported)
                    .sorted()
                    .collect(Collectors.toList());
        }
    }
}
