package biblioteca.archivos;

import biblioteca.modelo.Song;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;

/**
 * Reproduce el archivo de una canción.
 *
 * <p>Los WAV se reproducen dentro del programa con {@code javax.sound}. Java no trae
 * decodificador de MP3 ni de FLAC, así que esos archivos se abren con el reproductor
 * predeterminado del sistema operativo.</p>
 */
public final class AudioPlayer {

    private AudioPlayer() {
    }

    /** {@code true} si el archivo se puede reproducir dentro del programa (WAV). */
    public static boolean canPlayInternally(Song song) {
        return song != null && song.hasFile() && song.getFormat().equals("WAV");
    }

    /**
     * Reproduce la canción.
     *
     * @param waitForStop se ejecuta mientras suena un WAV; cuando termina, se detiene
     *                    la reproducción (por ejemplo: esperar a que el usuario presione Enter)
     * @return mensaje para mostrar al usuario
     * @throws IllegalArgumentException si la canción es null o no tiene archivo
     * @throws IOException              si el archivo no existe o no se puede reproducir
     */
    public static String play(Song song, Runnable waitForStop) throws IOException {
        if (song == null) {
            throw new IllegalArgumentException("La canción no puede ser null.");
        }
        if (!song.hasFile()) {
            throw new IllegalArgumentException("Esta canción se registró a mano y no tiene archivo de audio.");
        }
        File file = new File(song.getFilePath());
        if (!file.isFile()) {
            throw new IOException("No se encuentra el archivo: " + file.getAbsolutePath());
        }
        if (canPlayInternally(song)) {
            return playWav(file, waitForStop);
        }
        if (!GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(file);
            return "Se abrió el archivo con el reproductor del sistema.";
        }
        throw new IOException("Este equipo no permite abrir el reproductor del sistema. Archivo: "
                + file.getAbsolutePath());
    }

    private static String playWav(File file, Runnable waitForStop) throws IOException {
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(file)) {
            Clip clip = AudioSystem.getClip();
            try {
                clip.open(stream);
                clip.start();
                if (waitForStop != null) {
                    waitForStop.run();
                }
                clip.stop();
            } finally {
                clip.close();
            }
            return "Reproducción terminada.";
        } catch (UnsupportedAudioFileException ex) {
            throw new IOException("Java no puede reproducir este WAV: " + ex.getMessage(), ex);
        } catch (LineUnavailableException | IllegalArgumentException ex) {
            throw new IOException("No hay una salida de audio disponible: " + ex.getMessage(), ex);
        }
    }
}
