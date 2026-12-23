# Arquitectura de la Calculadora

Carpeta = package (`android/app/src/main/java/com/zirakusa/calculadora/`):

| Carpeta | Qué hay |
|---|---|
| `engine/` | `Calculator` (analizador: exacto con `BigDecimal`; funciones científicas con 15 cifras; `Angle` DEG/RAD, inversas, 0÷0 = `UNDEFINED`, notación E, 3000 caracteres), `NumberStyle` (separadores y miles por idioma, mapa de posiciones para el cursor, limpieza de lo pegado), `Units` (categorías, factores exactos y `format`: 12 cifras, notación E fuera de 10⁻⁶…10¹⁵), `Currency` (`Rates`: lee la respuesta del proveedor y convierte; `Rates.FACTORY`, tabla propia aproximada antes de la primera descarga), `VoltageDrop` (Profesiones › Electricidad: `Gauge` 14–2 AWG, `Phase`, factor de potencia, `DropLevel` del semáforo y `better`, el cable ideal), `LedResistor` (Electrónica: `LedColor`, E24, `Wattage`), `CableWeight` (Electricidad › Metros de cable por peso: `WeightUnit`, `CableProfile`, `CableMeasurement`, calibración y metros = (peso − tara) ÷ peso por metro). Sin Android. |
| `data/` | `HistoryStore`/`PrefsHistory` (últimos 100, con DEG/RAD en las entradas trigonométricas), `CalcMemory`/`PrefsCalcMemory` (grados o radianes y el borrador de la expresión), `UnitChoices`/`PrefsUnitChoices` (unidades de cada fila por categoría y la categoría abierta), `recentFirst` (divisas usadas hace poco), `RatesSource` (tasas guardadas + descarga de una dirección fija), `CableStore`/`PrefsCableStore` (cables y mediciones guardados) y `NotesOut` (copiar, «Enviar a Notas» por su bandeja con firma o compartir), `AppLanguages` (los seis idiomas de la familia; `wrap` en `attachBaseContext` de la actividad y la ventana flotante, y pasa el idioma guardado antes de 0.9.0 a los ajustes compartidos). |
| `ui/` | `CalculatorState` (lo escrito, el cursor, resultado en vivo, error, inv, DEG/RAD, borrador, pegar), `CalculatorScreen` (barra superior: flotante a la izquierda; historial, divisas, unidades, oficios y ajustes a la derecha, `Place`; cinta; `Display` con cursor, copiar/pegar y DEG/RAD; los dos teclados de lado y en tableta), `Glyphs` (iconos propios de la barra), `Keyboard` (teclado físico), `Route` (las rutas), `SettingsScreen` (buscador; Historial y las filas compartidas de `familia`; la página «Temas y personalización» es `LookPage` con las piezas de la calculadora), `Look` (`CalcLook`: `ThemeSpec`, `Accent`, letra; de Stone), `LookSettings` (temas como mini calculadoras, acentos con la paleta y el mezclador de `familia`, letra), `Keypad` (teclas «squircle», operadores en el acento, se hunden y vibran), `HistoryPanel`, `TopBar`, `Theme` (`CalcColors` lee `CalcLook`). |
| `ui/pro/` | Profesiones: `Professions` (`Profession` › `ProTool`, `ProScreen` y `ProfessionsScreen`, las tarjetas por oficio; aquí se añade cada calculadora técnica nueva), `ProParts` (marco, tarjeta, campo, chips, fila deslizable y rejilla de 2 columnas), `VoltageDropScreen`, `LedResistorScreen` y Metros de cable por peso (`CableWeightState`, `CableWeightScreen`, `CableParts`: formulario del cable e historial). |
| `ui/convert/` | `ConverterState` (filas, signo ± en temperatura, tope de 15 cifras, pegar) y `ConverterScreen` (`ConverterRows`, `ConverterFooter` con «Pegar», `PickerSheet` con usadas hace poco e iniciales, `ConverterKeypad` 00 o ±/AC/⌫ mantenido), `CurrencyScreen`, `UnitsScreen` (pestañas que se deslizan, tres filas por categoría). |
| `mcp/` | `CalcTools` (herramientas `calc_*`, siempre por el motor) y `CalcMcp` (JSON-RPC dentro de la app, sin servidor ni puerto; `HubLinkProvider` hereda de `familia`'s `HubIpcProvider`: solo Arka, interruptor único y sesión HMAC). |
| `floating/` | `FloatingService` (ventana sobre otras apps, servicio en primer plano) y `FloatingCalculator`. |
| `tile/` | `CalcTileService` (mosaico de ajustes rápidos) y `LockedCalculatorActivity` (sobre la pantalla de bloqueo: solo cuentas, sin historial ni borrador). |
| `familia/` (módulo) | Ajustes compartidos de toda la familia, copiados de Stone: Temas y personalización (`LookPage`, paleta y mezclador), Pantalla inmersiva, Idioma, Conexión IPC con Gateway Hub (`familia/hub`: `HubIpc`, `HubSession`, `HubLog`), Opiniones y sugerencias (con «Agitar para reportar» y captura) y «Sobre Calculadora». **No se edita aquí**: el original vive en Inicio (`laucher-mcp/android/familia`) y se copia con `python3 tools/sync_familia.py`. Sus pruebas corren con `:app:testDebugUnitTest`. |
| `MainActivity.kt` | Navegación por `Route`: la calculadora abre Divisas, Unidades, Oficios y Ajustes desde su barra; Atrás vuelve a la calculadora (de una herramienta de Oficios, a Oficios). `FamiliaApp(mcp = false)`: esta app no tiene Modo MCP, relay ni OkHttp. La conexión con el Hub se abre desde Ajustes. Idioma en `attachBaseContext`; `FamiliaHost` envuelve la app (inmersiva, agitar para reportar, colores para las páginas compartidas). |

## Quién hace cada cosa (1.0.1)
- **La IA propone, la persona hace.** La herramienta guarda una petición congelada (`data/Requests.kt`) y `AskNotes` avisa sin
  botones ni datos; `AskDesk` la enseña entera y la hace una vez, solo si esos cálculos siguen ahí. La respuesta lleva
  `needs_confirmation: true, done: false`.
- **`MainActivity.handle`** es la única entrada de órdenes: solo muestra algo e ignora las repetidas desde recientes.
- **Números:** no se tapan, porque son la función de la app; los nombres de los cables pasan por `Secrets` (`CalcTools.cables`).
- **Pantalla de bloqueo:** `LockedCalculatorActivity` sigue sin historial ni peticiones.

Reglas:
- Texto visible en `res/values/strings.xml` (español) y en **todas** las traducciones: `values-en`, `values-pt`, `values-fr`,
  `values-it` y `values-de` (Android exige cada texto en cada idioma). Un ajuste nuevo lleva sus palabras `kw_*` para el buscador.
- Colores siempre por `CalcColors` (nunca fijos): así siguen el tema y el acento. Texto sobre el acento: `CalcColors.OnAccent`.
- Sin menús desplegables (`DropdownMenu`) ni menú lateral: para elegir, chips, una hoja desde abajo o una fila que se desliza.
- El motor nunca usa `eval`, scripts ni reflexión: todo pasa por el analizador.
- Nueva calculadora de Profesiones: matemáticas puras en `engine/` con pruebas, una entrada en `ProTool` (dentro de su
  `Profession`), su pantalla en `ProScreen`, textos en `values` y `values-en` y, si la IA la usa, su `calc_*` en `McpTest`.
- Sin pruebas en un teléfono real desde 1.0.0: lo que solo se comprobó con Robolectric se dice en CHANGELOG y README.
