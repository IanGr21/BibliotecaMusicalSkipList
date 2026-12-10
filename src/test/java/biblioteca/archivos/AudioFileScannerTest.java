package biblioteca.archivos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AudioFileScanner")
class AudioFileScannerTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Encuentra los audios de la carpeta, ordenados, e ignora otros archivos")
    void scansResourcesFolder() throws Exception {
        Path folder = Paths.get(AudioFileScannerTest.class.getResource("/audio/info.wav").toURI()).getParent();
        List<Path> files = AudioFileScanner.scan(folder);
        assertEquals(7, files.size()); // notas.txt no cuenta
        List<Path> sorted = new ArrayList<>(files);
        sorted.sort(null);
        assertIterableEquals(sorted, files);
        for (Path file : files) {
            assertTrue(AudioMetadataReader.isSupported(file));
        }
    }

    @Test
    @DisplayName("Busca también en subcarpetas")
    void scansSubfolders() throws Exception {
        Path sub = Files.createDirectories(tempDir.resolve("rock").resolve("90s"));
        Files.write(sub.resolve("a.mp3"), new byte[] {1});
        Files.write(tempDir.resolve("b.FLAC"), new byte[] {1});
        Files.write(tempDir.resolve("c.jpg"), new byte[] {1});
        assertEquals(2, AudioFileScanner.scan(tempDir).size());
    }

    @Test
    @DisplayName("Una carpeta vacía da una lista vacía")
    void emptyFolder() throws Exception {
        assertTrue(AudioFileScanner.scan(tempDir).isEmpty());
    }

    @Test
    @DisplayName("Carpeta null o inexistente lanza excepción")
    void invalidFolder() {
        assertThrows(IllegalArgumentException.class, () -> AudioFileScanner.scan(null));
        assertThrows(IOException.class, () -> AudioFileScanner.scan(tempDir.resolve("no-existe")));
    }
}
