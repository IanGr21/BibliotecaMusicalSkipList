package biblioteca.archivos;

import biblioteca.modelo.Song;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AudioMetadata")
class AudioMetadataTest {

    @Test
    @DisplayName("Solo se guarda el primer valor no vacío de cada campo")
    void firstValueWins() {
        AudioMetadata meta = new AudioMetadata();
        meta.setTitleIfAbsent("  ");
        meta.setTitleIfAbsent("Primero");
        meta.setTitleIfAbsent("Segundo");
        meta.setYearIfAbsent("sin año");
        meta.setYearIfAbsent("2004-03-01");
        meta.setYearIfAbsent("1990");
        meta.setDurationIfAbsent(-5);
        meta.setDurationIfAbsent(200);
        meta.setDurationIfAbsent(300);
        assertEquals("Primero", meta.getTitle());
        assertEquals(2004, meta.getYear());
        assertEquals(200, meta.getDurationSeconds());
        assertNull(meta.getArtist());
    }

    @Test
    @DisplayName("toSong completa título y artista con el nombre del archivo")
    void toSongUsesFileName() {
        Song song = new AudioMetadata().toSong(3, Paths.get("musica", "07 - Queen - Bohemian Rhapsody.mp3"));
        assertEquals(3, song.getId());
        assertEquals("Bohemian Rhapsody", song.getTitle());
        assertEquals("Queen", song.getArtist());
        assertEquals(Song.UNKNOWN, song.getAlbum());
        assertEquals(Song.UNKNOWN, song.getGenre());
        assertTrue(song.getFilePath().endsWith("07 - Queen - Bohemian Rhapsody.mp3"));
    }

    @Test
    @DisplayName("Sin separador en el nombre, el artista queda como Desconocido")
    void toSongWithoutArtistInName() {
        Song song = new AudioMetadata().toSong(1, Paths.get("Mi_cancion.wav"));
        assertEquals("Mi cancion", song.getTitle());
        assertEquals(Song.UNKNOWN, song.getArtist());
    }

    @Test
    @DisplayName("Las etiquetas tienen prioridad sobre el nombre del archivo")
    void tagsWinOverFileName() {
        AudioMetadata meta = new AudioMetadata();
        meta.setTitleIfAbsent("Título real");
        meta.setArtistIfAbsent("Artista real");
        Song song = meta.toSong(1, Paths.get("Otro - Nombre.mp3"));
        assertEquals("Título real", song.getTitle());
        assertEquals("Artista real", song.getArtist());
    }

    @Test
    @DisplayName("titleAndArtistFromFileName quita el número de pista")
    void parsesFileName() {
        String[] parts = AudioMetadata.titleAndArtistFromFileName(Paths.get("01. Adele - Hello.flac"));
        assertEquals("Hello", parts[0]);
        assertEquals("Adele", parts[1]);
        assertEquals("99 Luftballons", AudioMetadata.titleAndArtistFromFileName(Paths.get("99 Luftballons.mp3"))[0]);
    }

    @Test
    @DisplayName("toSong con archivo null lanza excepción")
    void toSongNullFileThrows() {
        assertThrows(IllegalArgumentException.class, () -> new AudioMetadata().toSong(1, null));
    }
}
