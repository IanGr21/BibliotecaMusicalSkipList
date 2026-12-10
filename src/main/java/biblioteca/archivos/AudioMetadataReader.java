package biblioteca.archivos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lee los metadatos (título, artista, álbum, género, año y duración) de archivos de audio
 * reales, sin bibliotecas externas:
 *
 * <ul>
 *   <li><b>MP3</b>: etiquetas ID3v2.2, ID3v2.3 e ID3v2.4, con ID3v1 como respaldo. La duración
 *       se calcula con la cabecera Xing/Info o VBRI si existe, o con la tasa de bits (CBR).</li>
 *   <li><b>WAV</b>: cabecera RIFF (duración = bytes de audio / bytes por segundo) y la
 *       sección LIST/INFO.</li>
 *   <li><b>FLAC</b>: bloque STREAMINFO (duración) y comentarios Vorbis.</li>
 * </ul>
 */
public final class AudioMetadataReader {
    private static final int MAX_BLOCK = 16 * 1024 * 1024;
    private static final int FRAME_SEARCH_WINDOW = 256 * 1024;
    private static final Pattern GENRE_NUMBER = Pattern.compile("^\\((\\d+)\\)(.*)$");

    /** Géneros estándar de ID3v1 (0 a 79), usados cuando la etiqueta guarda un número. */
    private static final String[] ID3_GENRES = {
        "Blues", "Classic Rock", "Country", "Dance", "Disco", "Funk", "Grunge", "Hip-Hop", "Jazz", "Metal",
        "New Age", "Oldies", "Other", "Pop", "R&B", "Rap", "Reggae", "Rock", "Techno", "Industrial",
        "Alternative", "Ska", "Death Metal", "Pranks", "Soundtrack", "Euro-Techno", "Ambient", "Trip-Hop",
        "Vocal", "Jazz+Funk", "Fusion", "Trance", "Classical", "Instrumental", "Acid", "House", "Game",
        "Sound Clip", "Gospel", "Noise", "AlternRock", "Bass", "Soul", "Punk", "Space", "Meditative",
        "Instrumental Pop", "Instrumental Rock", "Ethnic", "Gothic", "Darkwave", "Techno-Industrial",
        "Electronic", "Pop-Folk", "Eurodance", "Dream", "Southern Rock", "Comedy", "Cult", "Gangsta", "Top 40",
        "Christian Rap", "Pop/Funk", "Jungle", "Native American", "Cabaret", "New Wave", "Psychadelic", "Rave",
        "Showtunes", "Trailer", "Lo-Fi", "Tribal", "Acid Punk", "Acid Jazz", "Polka", "Retro", "Musical",
        "Rock & Roll", "Hard Rock"
    };

    private AudioMetadataReader() {
    }

    /**
     * Lee un archivo de audio.
     *
     * @throws IllegalArgumentException si el archivo es null o su formato no está soportado
     * @throws IOException              si no se puede leer o no tiene un formato válido
     */
    public static AudioMetadata read(Path file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("El archivo no puede ser null.");
        }
        if (!Files.isRegularFile(file)) {
            throw new IOException("No existe el archivo: " + file);
        }
        String extension = extensionOf(file);
        switch (extension) {
            case "mp3":
                return readMp3(file);
            case "wav":
                return readWav(file);
            case "flac":
                return readFlac(file);
            default:
                throw new IllegalArgumentException("Formato no soportado: ." + extension
                        + " (se aceptan .mp3, .wav y .flac)");
        }
    }

    /** {@code true} si la extensión del archivo es .mp3, .wav o .flac. */
    public static boolean isSupported(Path file) {
        if (file == null || file.getFileName() == null) {
            return false;
        }
        String extension = extensionOf(file);
        return extension.equals("mp3") || extension.equals("wav") || extension.equals("flac");
    }

    static String extensionOf(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    // =================================================================== MP3

    private static AudioMetadata readMp3(Path file) throws IOException {
        AudioMetadata meta = new AudioMetadata();
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            long length = raf.length();
            long audioStart = 0;
            long tlenMillis = 0;
            if (length >= 10) {
                byte[] header = new byte[10];
                raf.readFully(header);
                if (header[0] == 'I' && header[1] == 'D' && header[2] == '3') {
                    int major = header[3] & 0xFF;
                    int flags = header[5] & 0xFF;
                    int tagSize = syncsafe(header, 6);
                    if (tagSize > length - 10) {
                        throw new IOException("La etiqueta ID3v2 está dañada: " + file.getFileName());
                    }
                    byte[] tag = new byte[tagSize];
                    raf.readFully(tag);
                    tlenMillis = parseId3v2(tag, major, flags, meta);
                    audioStart = 10L + tagSize + ((flags & 0x10) != 0 ? 10 : 0);
                }
            }
            boolean hasId3v1 = false;
            if (length - audioStart >= 128) {
                byte[] v1 = new byte[128];
                raf.seek(length - 128);
                raf.readFully(v1);
                if (v1[0] == 'T' && v1[1] == 'A' && v1[2] == 'G') {
                    hasId3v1 = true;
                    parseId3v1(v1, meta);
                }
            }
            long audioEnd = length - (hasId3v1 ? 128 : 0);
            long duration = mp3Duration(raf, audioStart, audioEnd);
            if (duration < 0) {
                throw new IOException("No se encontró audio MP3 válido en " + file.getFileName());
            }
            meta.setDurationIfAbsent(duration);
            if (tlenMillis > 0) {
                meta.setDurationIfAbsent(Math.round(tlenMillis / 1000.0)); // respaldo: trama TLEN
            }
        }
        return meta;
    }

    /** Lee las tramas de una etiqueta ID3v2. Devuelve la duración de la trama TLEN en ms (0 si no hay). */
    private static long parseId3v2(byte[] tag, int major, int flags, AudioMetadata meta) {
        if (major < 2 || major > 4) {
            return 0;
        }
        if ((flags & 0x80) != 0 && major < 4) {
            tag = removeUnsynchronisation(tag);
        }
        int pos = 0;
        if ((flags & 0x40) != 0 && major == 3 && tag.length >= 4) {
            pos = 4 + readIntBE(tag, 0);
        } else if ((flags & 0x40) != 0 && major == 4 && tag.length >= 4) {
            pos = syncsafe(tag, 0);
        }
        int idLength = major == 2 ? 3 : 4;
        int headerLength = major == 2 ? 6 : 10;
        long tlenMillis = 0;
        while (pos >= 0 && pos + headerLength <= tag.length && tag[pos] != 0) {
            String id = new String(tag, pos, idLength, StandardCharsets.ISO_8859_1);
            int size;
            int frameFlags = 0;
            if (major == 2) {
                size = ((tag[pos + 3] & 0xFF) << 16) | ((tag[pos + 4] & 0xFF) << 8) | (tag[pos + 5] & 0xFF);
            } else {
                size = major == 3 ? readIntBE(tag, pos + 4) : syncsafe(tag, pos + 4);
                frameFlags = ((tag[pos + 8] & 0xFF) << 8) | (tag[pos + 9] & 0xFF);
            }
            pos += headerLength;
            if (size <= 0 || size > tag.length - pos) {
                break;
            }
            byte[] data = Arrays.copyOfRange(tag, pos, pos + size);
            pos += size;

            int skip = 0;
            if (major == 3) {
                if ((frameFlags & 0x00C0) != 0) {
                    continue; // comprimido o cifrado
                }
                if ((frameFlags & 0x0020) != 0) {
                    skip = 1; // identificador de grupo
                }
            } else if (major == 4) {
                if ((frameFlags & 0x000C) != 0) {
                    continue; // comprimido o cifrado
                }
                if ((frameFlags & 0x0040) != 0) {
                    skip += 1;
                }
                if ((frameFlags & 0x0001) != 0) {
                    skip += 4;
                }
            }
            if (skip > 0) {
                if (skip >= data.length) {
                    continue;
                }
                data = Arrays.copyOfRange(data, skip, data.length);
            }
            if (major == 4 && (frameFlags & 0x0002) != 0) {
                data = removeUnsynchronisation(data);
            }

            switch (id) {
                case "TIT2": case "TT2":
                    meta.setTitleIfAbsent(decodeId3Text(data));
                    break;
                case "TPE1": case "TP1":
                    meta.setArtistIfAbsent(decodeId3Text(data));
                    break;
                case "TALB": case "TAL":
                    meta.setAlbumIfAbsent(decodeId3Text(data));
                    break;
                case "TCON": case "TCO":
                    meta.setGenreIfAbsent(genreName(decodeId3Text(data)));
                    break;
                case "TYER": case "TYE": case "TDRC": case "TORY": case "TDOR":
                    meta.setYearIfAbsent(decodeId3Text(data));
                    break;
                case "TLEN": case "TLE":
                    tlenMillis = parseLong(decodeId3Text(data));
                    break;
                default:
                    break;
            }
        }
        return tlenMillis;
    }

    private static void parseId3v1(byte[] v1, AudioMetadata meta) {
        meta.setTitleIfAbsent(latin1(v1, 3, 30));
        meta.setArtistIfAbsent(latin1(v1, 33, 30));
        meta.setAlbumIfAbsent(latin1(v1, 63, 30));
        meta.setYearIfAbsent(latin1(v1, 93, 4));
        int genre = v1[127] & 0xFF;
        if (genre < ID3_GENRES.length) {
            meta.setGenreIfAbsent(ID3_GENRES[genre]);
        }
    }

    /** Texto de una trama ID3v2: el primer byte indica la codificación. */
    static String decodeId3Text(byte[] data) {
        if (data == null || data.length < 2) {
            return null;
        }
        Charset charset;
        switch (data[0]) {
            case 1:
                charset = StandardCharsets.UTF_16;
                break;
            case 2:
                charset = StandardCharsets.UTF_16BE;
                break;
            case 3:
                charset = StandardCharsets.UTF_8;
                break;
            default:
                charset = StandardCharsets.ISO_8859_1;
                break;
        }
        String text = new String(data, 1, data.length - 1, charset);
        int nul = text.indexOf('\0');
        if (nul >= 0) {
            text = text.substring(0, nul);
        }
        text = text.trim();
        return text.isEmpty() ? null : text;
    }

    /** Convierte "(17)", "17" o "(17)Rock" en el nombre del género. */
    static String genreName(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        Matcher matcher = GENRE_NUMBER.matcher(value);
        if (matcher.matches()) {
            String rest = matcher.group(2).trim();
            if (!rest.isEmpty()) {
                return rest;
            }
            value = matcher.group(1);
        }
        if (value.matches("\\d{1,3}")) {
            int index = Integer.parseInt(value);
            return index < ID3_GENRES.length ? ID3_GENRES[index] : null;
        }
        return value.isEmpty() ? null : value;
    }

    /**
     * Busca la primera trama MPEG válida y calcula la duración en segundos.
     * Devuelve -1 si no hay audio MPEG.
     */
    private static long mp3Duration(RandomAccessFile raf, long start, long end) throws IOException {
        int window = (int) Math.min(Math.max(0, end - start), FRAME_SEARCH_WINDOW);
        if (window < 4) {
            return -1;
        }
        byte[] buf = new byte[window];
        raf.seek(start);
        raf.readFully(buf);
        for (int i = 0; i + 4 <= buf.length; i++) {
            if ((buf[i] & 0xFF) != 0xFF || (buf[i + 1] & 0xE0) != 0xE0) {
                continue;
            }
            MpegFrame frame = MpegFrame.parse(buf, i);
            if (frame == null) {
                continue;
            }
            int next = i + frame.length;
            if (next + 4 <= buf.length && MpegFrame.parse(buf, next) == null) {
                continue; // falso positivo: la trama siguiente no empieza donde debería
            }
            int xing = i + 4 + frame.sideInfoLength;
            if (xing + 12 <= buf.length) {
                String name = new String(buf, xing, 4, StandardCharsets.ISO_8859_1);
                if ((name.equals("Xing") || name.equals("Info")) && (readIntBE(buf, xing + 4) & 1) != 0) {
                    long frames = readIntBE(buf, xing + 8) & 0xFFFFFFFFL;
                    return Math.round(frames * (double) frame.samplesPerFrame / frame.sampleRate);
                }
            }
            int vbri = i + 4 + 32;
            if (vbri + 18 <= buf.length && new String(buf, vbri, 4, StandardCharsets.ISO_8859_1).equals("VBRI")) {
                long frames = readIntBE(buf, vbri + 14) & 0xFFFFFFFFL;
                return Math.round(frames * (double) frame.samplesPerFrame / frame.sampleRate);
            }
            long audioBytes = end - (start + i);
            return Math.round(audioBytes * 8.0 / (frame.bitrateKbps * 1000.0));
        }
        return -1;
    }

    /** Datos de la cabecera de una trama MPEG de audio. */
    private static final class MpegFrame {
        private static final int[][] BITRATES = {
            {32, 64, 96, 128, 160, 192, 224, 256, 288, 320, 352, 384, 416, 448}, // MPEG1 capa I
            {32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384},    // MPEG1 capa II
            {32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320},     // MPEG1 capa III
            {32, 48, 56, 64, 80, 96, 112, 128, 144, 160, 176, 192, 224, 256},    // MPEG2/2.5 capa I
            {8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160}          // MPEG2/2.5 capas II y III
        };
        private static final int[][] SAMPLE_RATES = {
            {11025, 12000, 8000},  // MPEG2.5
            {0, 0, 0},             // reservado
            {22050, 24000, 16000}, // MPEG2
            {44100, 48000, 32000}  // MPEG1
        };

        private int bitrateKbps;
        private int sampleRate;
        private int samplesPerFrame;
        private int sideInfoLength;
        private int length;

        static MpegFrame parse(byte[] buf, int i) {
            if (i + 4 > buf.length || (buf[i] & 0xFF) != 0xFF || (buf[i + 1] & 0xE0) != 0xE0) {
                return null;
            }
            int b1 = buf[i + 1] & 0xFF;
            int b2 = buf[i + 2] & 0xFF;
            int b3 = buf[i + 3] & 0xFF;
            int versionBits = (b1 >> 3) & 0x3;
            int layerBits = (b1 >> 1) & 0x3;
            int bitrateIndex = (b2 >> 4) & 0xF;
            int sampleRateIndex = (b2 >> 2) & 0x3;
            int padding = (b2 >> 1) & 0x1;
            boolean mono = ((b3 >> 6) & 0x3) == 3;
            if (versionBits == 1 || layerBits == 0 || bitrateIndex == 0 || bitrateIndex == 15 || sampleRateIndex == 3) {
                return null;
            }
            boolean mpeg1 = versionBits == 3;
            int layer = 4 - layerBits;
            int table = mpeg1 ? layer - 1 : (layer == 1 ? 3 : 4);

            MpegFrame frame = new MpegFrame();
            frame.bitrateKbps = BITRATES[table][bitrateIndex - 1];
            frame.sampleRate = SAMPLE_RATES[versionBits][sampleRateIndex];
            frame.samplesPerFrame = layer == 1 ? 384 : (layer == 2 || mpeg1 ? 1152 : 576);
            frame.sideInfoLength = mpeg1 ? (mono ? 17 : 32) : (mono ? 9 : 17);
            if (layer == 1) {
                frame.length = (12 * frame.bitrateKbps * 1000 / frame.sampleRate + padding) * 4;
            } else {
                frame.length = (frame.samplesPerFrame / 8) * frame.bitrateKbps * 1000 / frame.sampleRate + padding;
            }
            return frame.length > 4 ? frame : null;
        }
    }

    // =================================================================== WAV

    private static AudioMetadata readWav(Path file) throws IOException {
        AudioMetadata meta = new AudioMetadata();
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            long length = raf.length();
            byte[] riff = new byte[12];
            if (length < 12) {
                throw new IOException("El archivo WAV está incompleto: " + file.getFileName());
            }
            raf.readFully(riff);
            if (!ascii(riff, 0, 4).equals("RIFF") || !ascii(riff, 8, 4).equals("WAVE")) {
                throw new IOException("No es un archivo WAV válido: " + file.getFileName());
            }
            long byteRate = 0;
            long dataSize = -1;
            long pos = 12;
            byte[] chunkHeader = new byte[8];
            while (pos + 8 <= length) {
                raf.seek(pos);
                raf.readFully(chunkHeader);
                String id = ascii(chunkHeader, 0, 4);
                long size = readIntLE(chunkHeader, 4) & 0xFFFFFFFFL;
                long body = pos + 8;
                if (id.equals("fmt ") && size >= 16) {
                    byte[] fmt = new byte[16];
                    raf.readFully(fmt);
                    byteRate = readIntLE(fmt, 8) & 0xFFFFFFFFL;
                } else if (id.equals("data")) {
                    dataSize = Math.min(size, length - body);
                } else if (id.equals("LIST") && size >= 4 && size <= MAX_BLOCK) {
                    byte[] list = new byte[(int) Math.min(size, length - body)];
                    raf.readFully(list);
                    if (ascii(list, 0, 4).equals("INFO")) {
                        parseRiffInfo(list, meta);
                    }
                } else if ((id.equals("id3 ") || id.equals("ID3 ")) && size >= 10 && size <= MAX_BLOCK) {
                    byte[] tag = new byte[(int) Math.min(size, length - body)];
                    raf.readFully(tag);
                    if (tag.length >= 10 && tag[0] == 'I' && tag[1] == 'D' && tag[2] == '3') {
                        int tagSize = Math.min(syncsafe(tag, 6), tag.length - 10);
                        parseId3v2(Arrays.copyOfRange(tag, 10, 10 + tagSize), tag[3] & 0xFF, tag[5] & 0xFF, meta);
                    }
                }
                pos = body + size + (size & 1);
            }
            if (byteRate > 0 && dataSize >= 0) {
                meta.setDurationIfAbsent(Math.round(dataSize / (double) byteRate));
            }
        }
        return meta;
    }

    private static void parseRiffInfo(byte[] list, AudioMetadata meta) {
        int pos = 4;
        while (pos + 8 <= list.length) {
            String id = ascii(list, pos, 4);
            int size = readIntLE(list, pos + 4);
            pos += 8;
            if (size < 0 || size > list.length - pos) {
                break;
            }
            String value = decodeUtf8OrLatin1(Arrays.copyOfRange(list, pos, pos + size));
            switch (id) {
                case "INAM":
                    meta.setTitleIfAbsent(value);
                    break;
                case "IART":
                    meta.setArtistIfAbsent(value);
                    break;
                case "IPRD":
                    meta.setAlbumIfAbsent(value);
                    break;
                case "IGNR":
                    meta.setGenreIfAbsent(value);
                    break;
                case "ICRD":
                    meta.setYearIfAbsent(value);
                    break;
                default:
                    break;
            }
            pos += size + (size & 1);
        }
    }

    // =================================================================== FLAC

    private static AudioMetadata readFlac(Path file) throws IOException {
        AudioMetadata meta = new AudioMetadata();
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            long length = raf.length();
            long pos = 0;
            byte[] header = new byte[10];
            if (length >= 10) {
                raf.readFully(header);
                if (header[0] == 'I' && header[1] == 'D' && header[2] == '3') {
                    pos = 10L + syncsafe(header, 6); // algunos FLAC traen una etiqueta ID3 delante
                }
            }
            byte[] magic = new byte[4];
            if (pos + 4 > length) {
                throw new IOException("No es un archivo FLAC válido: " + file.getFileName());
            }
            raf.seek(pos);
            raf.readFully(magic);
            if (!ascii(magic, 0, 4).equals("fLaC")) {
                throw new IOException("No es un archivo FLAC válido: " + file.getFileName());
            }
            pos += 4;
            boolean last = false;
            byte[] blockHeader = new byte[4];
            while (!last && pos + 4 <= length) {
                raf.seek(pos);
                raf.readFully(blockHeader);
                last = (blockHeader[0] & 0x80) != 0;
                int type = blockHeader[0] & 0x7F;
                int size = ((blockHeader[1] & 0xFF) << 16) | ((blockHeader[2] & 0xFF) << 8) | (blockHeader[3] & 0xFF);
                if (size > length - pos - 4) {
                    break;
                }
                if (type == 0 && size >= 18) {
                    byte[] info = new byte[18];
                    raf.readFully(info);
                    int sampleRate = ((info[10] & 0xFF) << 12) | ((info[11] & 0xFF) << 4) | ((info[12] & 0xFF) >> 4);
                    long totalSamples = ((long) (info[13] & 0x0F) << 32) | (readIntBE(info, 14) & 0xFFFFFFFFL);
                    if (sampleRate > 0 && totalSamples > 0) {
                        meta.setDurationIfAbsent(Math.round(totalSamples / (double) sampleRate));
                    }
                } else if (type == 4 && size <= MAX_BLOCK) {
                    byte[] comments = new byte[size];
                    raf.readFully(comments);
                    parseVorbisComments(comments, meta);
                }
                pos += 4L + size;
            }
        }
        return meta;
    }

    private static void parseVorbisComments(byte[] data, AudioMetadata meta) {
        if (data.length < 8) {
            return;
        }
        int pos = 4 + readIntLE(data, 0); // se salta el nombre del codificador
        if (pos < 4 || pos + 4 > data.length) {
            return;
        }
        int count = readIntLE(data, pos);
        pos += 4;
        for (int i = 0; i < count && pos + 4 <= data.length; i++) {
            int size = readIntLE(data, pos);
            pos += 4;
            if (size < 0 || size > data.length - pos) {
                return;
            }
            String entry = new String(data, pos, size, StandardCharsets.UTF_8);
            pos += size;
            int equals = entry.indexOf('=');
            if (equals <= 0) {
                continue;
            }
            String key = entry.substring(0, equals).toUpperCase(Locale.ROOT);
            String value = entry.substring(equals + 1);
            switch (key) {
                case "TITLE":
                    meta.setTitleIfAbsent(value);
                    break;
                case "ARTIST":
                    meta.setArtistIfAbsent(value);
                    break;
                case "ALBUM":
                    meta.setAlbumIfAbsent(value);
                    break;
                case "GENRE":
                    meta.setGenreIfAbsent(value);
                    break;
                case "DATE": case "YEAR":
                    meta.setYearIfAbsent(value);
                    break;
                default:
                    break;
            }
        }
    }

    // =================================================================== utilidades de bytes

    static int syncsafe(byte[] b, int offset) {
        return ((b[offset] & 0x7F) << 21) | ((b[offset + 1] & 0x7F) << 14)
                | ((b[offset + 2] & 0x7F) << 7) | (b[offset + 3] & 0x7F);
    }

    private static int readIntBE(byte[] b, int offset) {
        return ((b[offset] & 0xFF) << 24) | ((b[offset + 1] & 0xFF) << 16)
                | ((b[offset + 2] & 0xFF) << 8) | (b[offset + 3] & 0xFF);
    }

    private static int readIntLE(byte[] b, int offset) {
        return (b[offset] & 0xFF) | ((b[offset + 1] & 0xFF) << 8)
                | ((b[offset + 2] & 0xFF) << 16) | ((b[offset + 3] & 0xFF) << 24);
    }

    /** Quita la "desincronización" de ID3: cada 0xFF 0x00 se convierte en 0xFF. */
    private static byte[] removeUnsynchronisation(byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        for (int i = 0; i < data.length; i++) {
            out.write(data[i]);
            if ((data[i] & 0xFF) == 0xFF && i + 1 < data.length && data[i + 1] == 0) {
                i++;
            }
        }
        return out.toByteArray();
    }

    private static String ascii(byte[] b, int offset, int length) {
        if (offset + length > b.length) {
            return "";
        }
        return new String(b, offset, length, StandardCharsets.ISO_8859_1);
    }

    private static String latin1(byte[] b, int offset, int length) {
        String text = new String(b, offset, length, StandardCharsets.ISO_8859_1);
        int nul = text.indexOf('\0');
        return (nul >= 0 ? text.substring(0, nul) : text).trim();
    }

    private static String decodeUtf8OrLatin1(byte[] data) {
        int end = data.length;
        while (end > 0 && data[end - 1] == 0) {
            end--;
        }
        byte[] trimmed = Arrays.copyOf(data, end);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(trimmed)).toString();
        } catch (CharacterCodingException ex) {
            return new String(trimmed, StandardCharsets.ISO_8859_1);
        }
    }

    private static long parseLong(String text) {
        if (text == null) {
            return 0;
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
