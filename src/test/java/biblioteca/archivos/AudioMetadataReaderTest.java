package biblioteca.archivos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas con archivos de audio reales guardados en src/test/resources/audio
 * (generados con ffmpeg: MP3 con ID3v2.3, ID3v2.4, solo ID3v1 y sin etiquetas; WAV; FLAC).
 */
@DisplayName("AudioMetadataReader (lectura de archivos reales)")
class AudioMetadataReaderTest {

    @TempDir
    Path tempDir;

    private static Path audio(String name) throws Exception {
        return Paths.get(AudioMetadataReaderTest.class.getResource("/audio/" + name).toURI());
    }

    @Test
    @DisplayName("MP3 con ID3v2.3: lee texto con tildes y ñ, género, año y duración")
    void readsId3v23() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("id3v23.mp3"));
        assertEquals("Canción Ñandú", meta.getTitle());
        assertEquals("Grupo Ñ", meta.getArtist());
        assertEquals("Álbum Uno", meta.getAlbum());
        assertEquals("Rock", meta.getGenre());
        assertEquals(2001, meta.getYear());
        assertEquals(2, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("MP3 con ID3v2.4: lee el año de la fecha completa (TDRC)")
    void readsId3v24() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("id3v24.mp3"));
        assertEquals("Prueba v2.4", meta.getTitle());
        assertEquals("Artista 24", meta.getArtist());
        assertEquals("Disco 24", meta.getAlbum());
        assertEquals("Jazz", meta.getGenre());
        assertEquals(2019, meta.getYear());
        assertEquals(2, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("MP3 solo con ID3v1: usa la etiqueta del final y el género numérico")
    void readsId3v1() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("solo-id3v1.mp3"));
        assertEquals("Solo ID3v1", meta.getTitle());
        assertEquals("Artista V1", meta.getArtist());
        assertEquals("Album V1", meta.getAlbum());
        assertEquals("Pop", meta.getGenre());
        assertEquals(1999, meta.getYear());
        assertEquals(2, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("MP3 sin etiquetas: calcula la duración por la tasa de bits y no inventa datos")
    void readsTaglessMp3() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("Los Prueba - Sin Etiquetas.mp3"));
        assertNull(meta.getTitle());
        assertNull(meta.getArtist());
        assertEquals(0, meta.getYear());
        assertEquals(3, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("WAV: lee la sección LIST/INFO y calcula la duración")
    void readsWav() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("info.wav"));
        assertEquals("Tono WAV", meta.getTitle());
        assertEquals("Artista WAV", meta.getArtist());
        assertEquals("Album WAV", meta.getAlbum());
        assertEquals("Ambient", meta.getGenre());
        assertEquals(2020, meta.getYear());
        assertEquals(3, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("FLAC: lee los comentarios Vorbis y la duración de STREAMINFO")
    void readsFlac() throws Exception {
        AudioMetadata meta = AudioMetadataReader.read(audio("comentarios.flac"));
        assertEquals("Tono FLAC", meta.getTitle());
        assertEquals("Artista FLAC", meta.getArtist());
        assertEquals("Album FLAC", meta.getAlbum());
        assertEquals("Electronica", meta.getGenre());
        assertEquals(2021, meta.getYear());
        assertEquals(2, meta.getDurationSeconds());
    }

    @Test
    @DisplayName("MP3 con etiqueta ID3v2.2 (formato antiguo de 3 letras)")
    void readsId3v22() throws Exception {
        // Arrange: etiqueta ID3v2.2 armada a mano delante del audio de un MP3 sin etiquetas
        ByteArrayOutputStream frames = new ByteArrayOutputStream();
        writeV22Frame(frames, "TT2", "Viejo Formato");
        writeV22Frame(frames, "TP1", "Artista 22");
        writeV22Frame(frames, "TCO", "(8)");
        byte[] body = frames.toByteArray();
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        file.write(new byte[] {'I', 'D', '3', 2, 0, 0, 0, 0, (byte) (body.length >> 7), (byte) (body.length & 0x7F)});
        file.write(body);
        file.write(Files.readAllBytes(audio("Los Prueba - Sin Etiquetas.mp3")));
        Path mp3 = tempDir.resolve("v22.mp3");
        Files.write(mp3, file.toByteArray());
        // Act
        AudioMetadata meta = AudioMetadataReader.read(mp3);
        // Assert
        assertEquals("Viejo Formato", meta.getTitle());
        assertEquals("Artista 22", meta.getArtist());
        assertEquals("Jazz", meta.getGenre());
        assertEquals(3, meta.getDurationSeconds());
    }

    private static void writeV22Frame(ByteArrayOutputStream out, String id, String text) throws IOException {
        byte[] value = text.getBytes(StandardCharsets.ISO_8859_1);
        int size = value.length + 1;
        out.write(id.getBytes(StandardCharsets.ISO_8859_1));
        out.write(new byte[] {(byte) (size >> 16), (byte) (size >> 8), (byte) size, 0});
        out.write(value);
    }

    @Test
    @DisplayName("Un archivo que no es audio válido lanza IOException")
    void corruptFileThrows() throws Exception {
        assertThrows(IOException.class, () -> AudioMetadataReader.read(audio("danado.mp3")));
        Path fakeWav = tempDir.resolve("falso.wav");
        Files.write(fakeWav, "no es un wav".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> AudioMetadataReader.read(fakeWav));
        Path fakeFlac = tempDir.resolve("falso.flac");
        Files.write(fakeFlac, "tampoco es flac".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> AudioMetadataReader.read(fakeFlac));
        Path empty = tempDir.resolve("vacio.mp3");
        Files.write(empty, new byte[0]);
        assertThrows(IOException.class, () -> AudioMetadataReader.read(empty));
    }

    @Test
    @DisplayName("Archivo null, inexistente o de formato no soportado")
    void invalidArguments() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> AudioMetadataReader.read(null));
        assertThrows(IOException.class, () -> AudioMetadataReader.read(tempDir.resolve("no-existe.mp3")));
        assertThrows(IllegalArgumentException.class, () -> AudioMetadataReader.read(audio("notas.txt")));
    }

    @Test
    @DisplayName("isSupported reconoce .mp3, .wav y .flac sin importar mayúsculas")
    void isSupported() {
        assertTrue(AudioMetadataReader.isSupported(Paths.get("a.mp3")));
        assertTrue(AudioMetadataReader.isSupported(Paths.get("b.WAV")));
        assertTrue(AudioMetadataReader.isSupported(Paths.get("c.Flac")));
        assertFalse(AudioMetadataReader.isSupported(Paths.get("d.ogg")));
        assertFalse(AudioMetadataReader.isSupported(Paths.get("sin-extension")));
        assertFalse(AudioMetadataReader.isSupported(null));
    }

    @Test
    @DisplayName("genreName convierte los géneros numéricos de ID3")
    void genreName() {
        assertEquals("Rock", AudioMetadataReader.genreName("17"));
        assertEquals("Rock", AudioMetadataReader.genreName("(17)"));
        assertEquals("Mi Rock", AudioMetadataReader.genreName("(17)Mi Rock"));
        assertEquals("Salsa", AudioMetadataReader.genreName("Salsa"));
        assertNull(AudioMetadataReader.genreName("250"));
        assertNull(AudioMetadataReader.genreName(null));
    }

    @Test
    @DisplayName("decodeId3Text entiende las cuatro codificaciones de ID3v2")
    void decodeId3Text() {
        assertEquals("Año", AudioMetadataReader.decodeId3Text(withEncoding(0, "Año".getBytes(StandardCharsets.ISO_8859_1))));
        assertEquals("Año", AudioMetadataReader.decodeId3Text(withEncoding(1, "Año".getBytes(StandardCharsets.UTF_16))));
        assertEquals("Año", AudioMetadataReader.decodeId3Text(withEncoding(2, "Año".getBytes(StandardCharsets.UTF_16BE))));
        assertEquals("Año", AudioMetadataReader.decodeId3Text(withEncoding(3, "Año".getBytes(StandardCharsets.UTF_8))));
        assertNull(AudioMetadataReader.decodeId3Text(new byte[] {0}));
        assertNull(AudioMetadataReader.decodeId3Text(null));
    }

    private static byte[] withEncoding(int encoding, byte[] text) {
        byte[] data = new byte[text.length + 1];
        data[0] = (byte) encoding;
        System.arraycopy(text, 0, data, 1, text.length);
        return data;
    }
}
