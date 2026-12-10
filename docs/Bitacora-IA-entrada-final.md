# Bitácora de IA: entrega final

El grupo usó Claude (Anthropic) como apoyo en la entrega final, el 09/12/2026. Esta entrada resume el uso y debe coincidir con la sección 9 del informe.

| Campo | Contenido |
|---|---|
| Herramienta y fecha | Claude (Anthropic), 09/12/2026 |
| Para qué se usó | Como apoyo para atender la retroalimentación del avance: completar el proyecto, leer archivos de audio reales, mostrar los niveles de la Skip List y preparar las pruebas JUnit 5 y la medición de rendimiento. |
| Prompt principal (tal como lo escribió el grupo) | «hola claude, ayudame a seguir trabajando con mi proyecto, fijate que el ingeniero nos dijo que el codigo no iba puesto, tambien que usariamos archivos de audio reales, lo cual es obvio porque no se con que mas podriamos hacerlo la verdad, tambien nos dijo que debiamos tener las opciones de agregar y eliminar canciones, lo cual se entiende, al final lo que hacemos es como un reproductor de musica con la capacidad de ordenamiento y busqueda rapida, y como ultimo punto nos dijo que debiamos demostrar que nuestra skip list era mas rapida que una lista enlazada normal, entonces, ocupo tu ayuda a seguir trabajando con el proyecto para poder entregarlo ya completo porque es la ultima entrega» |
| Qué se le compartió | El enunciado, la propuesta, el avance (código, TDA y bitácora) y la retroalimentación del docente. |
| Qué se obtuvo | Propuestas de: una `SkipList<K, V>` genérica; `SearchTrace` y el diagrama de niveles; `SortedLinkedList` como alternativa de comparación; `SongKey` con claves límite para rangos; `MusicLibrary` con tres índices; un lector de MP3, WAV y FLAC; un reproductor; el menú; el `Benchmark` contra lista enlazada y `TreeMap`; las pruebas JUnit 5; el `pom.xml` y el README. |
| Qué se conservó del trabajo del grupo | El diseño original: clave compuesta título → artista → ID, índice auxiliar por ID, altura aleatoria con p = 0.5, la eliminación y reinserción al actualizar, y el algoritmo de inserción y eliminación con el arreglo `update`. |
| Qué se aceptó, corrigió o descartó, y por qué | *(El grupo debe completar con ejemplos concretos de lo que corrigió o descartó y la razón.)* |
| Verificación | Las pruebas se validan con `mvn test` (JUnit 5.11.4) en la computadora del grupo, y la aplicación se ejecuta con la carpeta `musica-demo` y con música propia. Las cifras del informe se contrastaron con el código, el README y `resultados/benchmark.csv`. |

**Reflexión:** la IA ayudó a entender los niveles y las referencias de una Skip List, a organizar las clases y a avanzar más rápido en partes largas como el lector de archivos, las pruebas y el benchmark. El código y el texto que propone no son del grupo hasta que se entienden y se comprueban, por eso el grupo corrió las pruebas, revisó los datos del informe y estudió sobre todo `SkipList.java` y `MusicLibrary.java`, para poder explicar cualquier parte del proyecto en la presentación.
