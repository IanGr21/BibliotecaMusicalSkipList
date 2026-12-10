# Biblioteca Musical Digital con Skip List

Proyecto final de **ISC-211 Estructuras de Datos** (UNAH).

Integrantes:

- Maynor Alexander Mondragón Vargas (20231002893)
- Angel Moises Amador Bonilla (20241002987)
- Ian Isaac Garcia Rubio (20221030543)
- Janior Andres Barahona Aguilar (20221002038)

Es una aplicación de consola en Java que administra una biblioteca de **archivos de música reales** (MP3, WAV y FLAC). Todas las canciones se guardan en una **Skip List genérica implementada desde cero**: no se usa `TreeMap`, `TreeSet` ni ninguna estructura ordenada de Java.

---

## Requisitos

- **JDK 11 o superior.** Se probó con JDK 21.
- **Maven 3.6 o superior.** Los IDE (IntelliJ, NetBeans, Eclipse y VS Code) abren el proyecto directamente con el `pom.xml`.

## Comandos

| Qué | Comando |
|---|---|
| Ejecutar **todas las pruebas** (JUnit 5) | `mvn test` |
| Pruebas + reporte de **cobertura** (JaCoCo) | `mvn test -Pcobertura` (el reporte queda en `target/site/jacoco/index.html`) |
| Ejecutar la **aplicación** | `mvn -q compile exec:java` |
| Ejecutarla importando una carpeta | `mvn -q compile exec:java -Dexec.args="C:\Users\yo\Music"` |
| Generar el **.jar** | `mvn package`, luego `java -jar target/biblioteca-musical.jar [carpeta]` |
| **Medición de rendimiento** | `mvn -q compile exec:java -Dexec.mainClass=biblioteca.benchmark.Benchmark` |
| Medición corta | agregue `-Dexec.args=--rapido` |

> **Windows:** si las tildes y la ñ salen mal en la consola, ejecute primero `chcp 65001`.

### Cómo probar la aplicación con NetBeans (Windows)

1. Abra el proyecto en NetBeans (**File > Open Project** y elija la carpeta `BibliotecaMusicalSkipList`).
2. Haga clic derecho sobre el proyecto y elija **Clean and Build** (en español, *Limpiar y construir*). Esto compila, corre las pruebas y genera `target\biblioteca-musical.jar`.
3. Abra una terminal de PowerShell **en la carpeta del proyecto** (en el Explorador de archivos, entre a la carpeta, escriba `powershell` en la barra de direcciones y presione Enter).
4. Ejecute la aplicación con este comando:

```powershell
& "C:\Program Files\Apache NetBeans\jdk\bin\java.exe" -jar target\biblioteca-musical.jar
```

5. La aplicación pregunta si se quiere importar la carpeta `musica-demo`. Responda `s` y use el menú escribiendo el número de cada opción.

Notas:

- Hay que ejecutarlo **desde la carpeta del proyecto**. Así la aplicación encuentra `musica-demo/`.
- La ruta del comando es la de NetBeans en su instalación por defecto. Si el JDK está en el PATH, también sirve `java -jar target\biblioteca-musical.jar`.
- Si las tildes y la ñ se ven mal en la terminal, ejecute `chcp 65001` una vez, antes del comando anterior. Si se ven bien, no es necesario.

Si se ejecuta desde la carpeta del proyecto, al iniciar la aplicación pregunta si se quiere importar **`musica-demo/`**. Esa carpeta tiene 14 archivos de audio reales (11 MP3, 2 WAV y 1 FLAC) con etiquetas de obras de dominio público. El audio son tonos generados, y uno de los MP3 no trae etiquetas, para mostrar cómo se completan los datos desde el nombre del archivo. Para la demostración también se puede importar cualquier carpeta de música propia con la opción 1.

---

## Qué se corrigió según la retroalimentación del avance

| Observación del instructor | Qué se hizo |
|---|---|
| *Falta el código.* | El repositorio está completo: proyecto Maven, 112 pruebas JUnit 5 y este README. |
| *Si van a probar una biblioteca musical, serán archivos reales.* | La opción 1 importa una carpeta completa (incluidas sus subcarpetas) y la opción 2 agrega un archivo suelto. El lector `AudioMetadataReader` es propio, sin librerías externas. Lee las etiquetas **ID3v2.2/2.3/2.4 e ID3v1** de los MP3, la sección **RIFF LIST/INFO** de los WAV y los **comentarios Vorbis** de los FLAC, y calcula la **duración real** de cada archivo. La opción 12 **reproduce** las canciones. |
| *Las operaciones básicas son agregar y eliminar.* | Agregar (opción 2) y eliminar (opción 3) están en el menú. Cada una explica lo que pasó dentro de la estructura: la altura que se sorteó, los niveles cuyos enlaces se reconectaron y si la Skip List ganó o perdió niveles. También muestra el diagrama de niveles antes y después del cambio. |
| *Ninguna salida muestra los niveles; el programa no se distingue de una lista ordenada.* | La opción 9 **dibuja los niveles** (una fila por canción y una columna por nivel). La opción 4 muestra el **recorrido de la búsqueda nivel por nivel**: qué nodos se saltó y dónde bajó. Además compara las comparaciones de la Skip List con las de recorrer solo el nivel 0, que es una lista enlazada ordenada. La opción 13 muestra los nodos por nivel (esperado contra real) y el costo promedio de búsqueda. |

### Ejemplo de salida: diagrama de niveles (opción 9)

```
                             Nivel: 0   1   2   3   4   5
   HEAD                            [o]-[o]-[o]-[o]-[o]-[o]
   Aire en la cuerda de Sol        [o]-[o]  |   |   |   |     altura 2
   Canon en Re mayor               [o]-[o]-[o]-[o]  |   |     altura 4
   Clair de Lune                   [o]-[o]  |   |   |   |     altura 2
   Danza Húngara No. 5             [o]-[o]-[o]  |   |   |     altura 3
   ...
   Nocturno Op. 9 No. 2            [o]-[o]-[o]-[o]-[o]-[o]    altura 6
   NULL                             v   v   v   v   v   v
```

### Ejemplo de salida: búsqueda por título (opción 4)

```
Recorrido de la búsqueda de "Amor Amor 5000" (de arriba hacia abajo):
  Nivel 13: desde HEAD, no avanza; se detiene antes de "Lluvia Amor 1806" (no es menor) -> baja
  ...
  Nivel  4: desde HEAD, salta a "Amor Amor 2432", "Amor Amor 4779"; se detiene antes de "Amor Amor 8189" -> baja
  Nivel  2: desde "Amor Amor 4779", salta a "Amor Amor 4896"; se detiene antes de "Amor Amor 5049" -> baja
  Nivel  0: desde "Amor Amor 4896", no avanza; se detiene antes de "Amor Amor 5049" (no es menor)
Comparaciones con la Skip List: 11 (avanzó sobre 3 nodo(s) en total).
Comparaciones usando solo el nivel 0 (una lista enlazada ordenada común): 42.
```

Con 20 000 canciones, la opción 13 da en promedio **22.6 comparaciones por búsqueda con la Skip List** contra **10 001 recorriendo solo el nivel 0**.

---

## Estructura del código

```
src/main/java/biblioteca/
├── estructura/                     ← la estructura de datos (genérica, reutilizable)
│   ├── SkipList.java               SkipList<K, V>: insertar, buscar, eliminar, rango, recorrer,
│   │                               trace (recorrido por niveles), diagrama, contador de comparaciones
│   ├── SkipListNode.java           nodo con arreglo de enlaces "siguiente", uno por nivel
│   ├── SearchTrace.java            registro de una búsqueda, nivel por nivel
│   └── SortedLinkedList.java       lista enlazada ordenada propia (alternativa para comparar)
├── modelo/
│   ├── Song.java                   canción inmutable (datos validados y ruta del archivo)
│   └── SongKey.java                clave compuesta título → artista → ID, con claves límite para rangos
├── servicio/
│   ├── MusicLibrary.java           biblioteca: 3 Skip Lists (por título, por ID y por archivo)
│   └── ImportReport.java           resultado de importar una carpeta
├── archivos/
│   ├── AudioMetadataReader.java    lector propio de MP3 (ID3), WAV (RIFF) y FLAC (Vorbis)
│   ├── AudioMetadata.java          metadatos leídos y conversión a Song
│   ├── AudioFileScanner.java       busca audios en una carpeta y sus subcarpetas
│   └── AudioPlayer.java            reproduce WAV con javax.sound; MP3/FLAC con el reproductor del sistema
├── app/Main.java                   menú de consola
└── benchmark/Benchmark.java        medición: Skip List vs. lista enlazada ordenada vs. TreeMap
```

**Reutilización con genéricos.** `MusicLibrary` usa la misma clase `SkipList<K, V>` con tres tipos de clave distintos:

- `SkipList<SongKey, Song>`: orden alfabético, búsqueda por título, por prefijo y por rango.
- `SkipList<Integer, Song>`: búsqueda por ID y control de IDs repetidos.
- `SkipList<String, Song>`: ruta del archivo, para no importar dos veces el mismo archivo.

### Complejidad

| Operación | Esperado | Peor caso |
|---|---|---|
| `insert`, `get`, `remove`, `heightOf`, `trace` | O(log n) | O(n) |
| `range(from, to)`, búsqueda por título o prefijo | O(log n + k) | O(n) |
| `values`, `keys`, iterador, filtros por artista, género o año | O(n) | O(n) |
| `size`, `isEmpty` | O(1) | O(1) |
| Espacio | O(n) (≈ 2n enlaces con p = 0.5) | O(n · nivelMáximo) |

---

## Pruebas (JUnit 5)

Son 112 pruebas, con una clase de prueba por cada clase del proyecto:

| Clase de prueba | Pruebas | Cubre |
|---|---:|---|
| `SkipListTest` | 33 | Todas las operaciones públicas. Casos límite: vacía, un elemento, duplicados, nulls y rango invertido. Excepciones con `assertThrows`. Distribución de alturas. Ahorro de comparaciones. 20 000 operaciones aleatorias comparadas contra `TreeMap`. |
| `SkipListNodeTest` | 6 | Altura, enlaces por nivel y niveles inválidos. |
| `SearchTraceTest` | 6 | Datos del recorrido, inmutabilidad y argumentos inválidos. |
| `SortedLinkedListTest` | 7 | La alternativa de comparación. |
| `SongTest`, `SongKeyTest` | 9 + 6 | Validaciones, duración m:ss, orden de la clave compuesta y claves límite. |
| `MusicLibraryTest` | 20 | Agregar, eliminar, actualizar, búsquedas, filtros e importación de una carpeta real. |
| `AudioMetadataReaderTest` | 12 | Archivos reales en `src/test/resources/audio`: MP3 con ID3v2.2, v2.3 y v2.4, solo con ID3v1 y sin etiquetas; WAV; FLAC; archivo dañado. |
| `AudioMetadataTest`, `AudioFileScannerTest`, `AudioPlayerTest` | 6 + 4 + 3 | Datos tomados del nombre del archivo, búsqueda en carpetas y validaciones del reproductor. |

Las pruebas usan `@Test`, `@BeforeEach`, `@DisplayName` y `@TempDir`. Usan las aserciones `assertEquals`, `assertTrue`, `assertThrows` y `assertIterableEquals`, y siguen el patrón *Arrange-Act-Assert*.

---

## Resultados de rendimiento

Mediana de 3 repeticiones, con 10 000 búsquedas y 10 000 eliminaciones por tamaño. Los tiempos están en microsegundos por operación. Se midió con JDK 21 en un Xeon de 2.3 GHz. El archivo completo está en `resultados/benchmark.csv`, listo para graficar en Excel.

| n | buscar: Skip List | buscar: lista enlazada | buscar: TreeMap | comparaciones por búsqueda: Skip List | comparaciones por búsqueda: lista |
|---:|---:|---:|---:|---:|---:|
| 1 000 | 0.117 | 0.834 | 0.081 | 15.0 | 500.9 |
| 4 000 | 0.176 | 7.331 | 0.097 | 17.9 | 2 003.6 |
| 16 000 | 0.293 | 36.689 | 0.116 | 20.5 | 7 975.0 |
| 32 000 | 0.417 | 92.922 | 0.138 | 21.2 | 15 956.0 |
| 512 000 | 1.421 | (no medido) | 0.629 | 28.1 | (no medido) |

- **Lista enlazada ordenada:** cada vez que n se duplica, el tiempo y las comparaciones se duplican, como corresponde a O(n).
- **Skip List:** cada vez que n se duplica, las comparaciones suben apenas entre 1 y 2, como corresponde a O(log n). Con 32 000 elementos busca unas **220 veces más rápido** que la lista enlazada.
- **TreeMap**, que es un árbol rojo-negro, también es O(log n). Es entre 2 y 3 veces más rápido en tiempo absoluto por su implementación muy optimizada. Aun así, la Skip List logra un orden de crecimiento equivalente con un código mucho más simple y sin rotaciones.
