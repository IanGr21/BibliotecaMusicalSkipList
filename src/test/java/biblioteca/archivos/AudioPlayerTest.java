package biblioteca.archivos;

import biblioteca.modelo.Song;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** No se reproduce sonido en las pruebas: solo se revisan las validaciones. */
@DisplayName("AudioPlayer")
class AudioPlayerTest {

    private static Song withFile(String path) {
        return new Song(1, "T", "A", "Al", "G", 2000, 10, path);
    }

    @Test
    @DisplayName("Solo los WAV se reproducen dentro del programa")
    void canPlayInternally() {
        assertTrue(AudioPlayer.canPlayInternally(withFile("/m/a.wav")));
        assertFalse(AudioPlayer.canPlayInternally(withFile("/m/a.mp3")));
        assertFalse(AudioPlayer.canPlayInternally(new Song(1, "T", "A", "Al", "G", 2000, 10)));
        assertFalse(AudioPlayer.canPlayInternally(null));
    }

    @Test
    @DisplayName("Reproducir null o una canción sin archivo lanza IllegalArgumentException")
    void invalidSongThrows() {
        assertThrows(IllegalArgumentException.class, () -> AudioPlayer.play(null, null));
        assertThrows(IllegalArgumentException.class,
                () -> AudioPlayer.play(new Song(1, "T", "A", "Al", "G", 2000, 10), null));
    }

    @Test
    @DisplayName("Reproducir un archivo que ya no existe lanza IOException")
    void missingFileThrows() {
        assertThrows(IOException.class, () -> AudioPlayer.play(withFile("/no/existe/cancion.wav"), null));
    }
}
