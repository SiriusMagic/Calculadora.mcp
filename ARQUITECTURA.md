# Arquitectura de la Calculadora

Carpeta = package (`android/app/src/main/java/com/zirakusa/calculadora/`):

| Carpeta | Qué hay |
|---|---|
| `engine/` | `Calculator` (analizador: exacto con `BigDecimal`; funciones científicas con 15 cifras), `Units` (categorías y factores exactos), `Currency` (`Rates`: lee la respuesta del proveedor y convierte), `VoltageDrop` (Profesiones › Electricidad: `Gauge` 14–2 AWG, `Phase`, factor de potencia, `DropLevel` del semáforo y `better`, el cable ideal), `LedResistor` (Electrónica: `LedColor`, E24, `Wattage`), `CableWeight` (Electricidad › Metros de cable por peso: `WeightUnit`, `CableProfile`, `CableMeasurement`, calibración y metros = (peso − tara) ÷ peso por metro). Sin Android. |
| `data/` | `HistoryStore`/`PrefsHistory` (últimos 100), `RatesSource` (tasas guardadas + descarga de una dirección fija), `CableStore`/`PrefsCableStore` (cables y mediciones guardados) y `NotesOut` (copiar, «Enviar a Notas» por su bandeja con firma o compartir), `AppLanguages` (los seis idiomas de la familia; `wrap` en `attachBaseContext` de la actividad y la ventana flotante, y pasa el idioma guardado antes de 0.9.0 a los ajustes compartidos). |
| `ui/` | `CalculatorState` (lo escrito, resultado en vivo, error, modo científico), `Modes` (`Mode` y `ModesScreen`: el riel Calcular · Divisas · Unidades · Oficios con ⚙ y las páginas que se deslizan; reemplaza al menú lateral), `CalculatorScreen` (cinta con el último cálculo, historial y PiP; pantalla con cifras tabulares), `Route` (las rutas), `SettingsScreen` (buscador; Historial y las filas compartidas de `familia`; la página «Temas y personalización» es `LookPage` con las piezas de la calculadora), `Look` (`CalcLook`: `ThemeSpec`, `Accent`, letra; de Stone), `LookSettings` (temas como mini calculadoras, acentos con la paleta y el mezclador de `familia`, letra), `Keypad` (teclas «squircle», operadores en el acento, se hunden y vibran), `HistoryPanel`, `TopBar`, `Theme` (`CalcColors` lee `CalcLook`). |
| `ui/pro/` | Profesiones: `Professions` (`Profession` › `ProTool`, `ProScreen` y `ProfessionsScreen`, las tarjetas por oficio; aquí se añade cada calculadora técnica nueva), `ProParts` (marco, tarjeta, campo, chips, fila deslizable y rejilla de 2 columnas), `VoltageDropScreen`, `LedResistorScreen` y Metros de cable por peso (`CableWeightState`, `CableWeightScreen`, `CableParts`: formulario del cable e historial). |
| `ui/convert/` | `ConverterState` y `ConverterScreen` (filas, chips de acciones, hoja para elegir el código, teclado 00/AC/⌫), `CurrencyScreen`, `UnitsScreen`. |
| `mcp/` | `CalcTools` (herramientas `calc_*`, siempre por el motor) y `CalcMcp` (JSON-RPC dentro de la app, sin servidor ni puerto; `HubLinkProvider` hereda de `familia`'s `HubIpcProvider`: solo Arka, interruptor único y sesión HMAC). |
| `floating/` | `FloatingService` (ventana sobre otras apps, servicio en primer plano) y `FloatingCalculator`. |
| `familia/` (módulo) | Ajustes compartidos de toda la familia, copiados de Stone: Temas y personalización (`LookPage`, paleta y mezclador), Pantalla inmersiva, Idioma, Conexión IPC con Gateway Hub (`familia/hub`: `HubIpc`, `HubSession`, `HubLog`), Opiniones y sugerencias (con «Agitar para reportar» y captura) y «Sobre Calculadora». **No se edita aquí**: el original vive en Inicio (`laucher-mcp/android/familia`) y se copia con `python3 tools/sync_familia.py`. Sus pruebas corren con `:app:testDebugUnitTest`. |
| `MainActivity.kt` | Navegación por `Route`: los cuatro modos van en `ModesScreen` (calculadora, divisas, unidades, Oficios); Ajustes y las herramientas de Oficios van aparte y vuelven a su modo. La conexión con el Hub se abre desde Ajustes. Idioma en `attachBaseContext`; `FamiliaHost` envuelve la app (inmersiva, agitar para reportar, colores para las páginas compartidas). |

Reglas:
- Texto visible en `res/values/strings.xml` (español) y en **todas** las traducciones: `values-en`, `values-pt`, `values-fr`,
  `values-it` y `values-de` (Android exige cada texto en cada idioma). Un ajuste nuevo lleva sus palabras `kw_*` para el buscador.
- Colores siempre por `CalcColors` (nunca fijos): así siguen el tema y el acento. Texto sobre el acento: `CalcColors.OnAccent`.
- Sin menús desplegables (`DropdownMenu`) ni menú lateral: para elegir, chips, una hoja desde abajo o una fila que se desliza.
- El motor nunca usa `eval`, scripts ni reflexión: todo pasa por el analizador.
- Nueva calculadora de Profesiones: matemáticas puras en `engine/` con pruebas, una entrada en `ProTool` (dentro de su
  `Profession`), su pantalla en `ProScreen`, textos en `values` y `values-en` y, si la IA la usa, su `calc_*` en `McpTest`.
