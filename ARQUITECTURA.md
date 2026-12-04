# Arquitectura de la Calculadora

Carpeta = package (`android/app/src/main/java/com/zirakusa/calculadora/`):

| Carpeta | Qué hay |
|---|---|
| `engine/` | `Calculator` (analizador: exacto con `BigDecimal`; funciones científicas con 15 cifras), `Units` (categorías y factores exactos), `Currency` (`Rates`: lee la respuesta del proveedor y convierte), `VoltageDrop` (Profesiones › Electricidad: `Gauge` 14–2 AWG, `Phase`, factor de potencia, `DropLevel` del semáforo y `better`, el cable ideal), `LedResistor` (Electrónica: `LedColor`, E24, `Wattage`), `CableWeight` (Electricidad › Metros de cable por peso: `WeightUnit`, `CableProfile`, `CableMeasurement`, calibración y metros = (peso − tara) ÷ peso por metro). Sin Android. |
| `data/` | `HistoryStore`/`PrefsHistory` (últimos 100), `RatesSource` (tasas guardadas + descarga de una dirección fija), `CableStore`/`PrefsCableStore` (cables y mediciones guardados) y `NotesOut` (copiar, «Enviar a Notas» por su bandeja con firma o compartir), `AppLanguages` (los seis idiomas de la familia; `wrap` en `attachBaseContext` de la actividad y la ventana flotante, y pasa el idioma guardado antes de 0.9.0 a los ajustes compartidos). |
| `ui/` | `CalculatorState` (lo escrito, resultado en vivo, error, modo científico), `CalculatorScreen` (arriba solo ☰, historial y PiP; Σ mantenido = accesos rápidos), `Menu` (`Route` y el menú lateral), `McpScreen`, `SettingsScreen` (buscador; Historial y las filas compartidas de `familia`; la página «Temas y personalización» es `LookPage` con las piezas de la calculadora), `Look` (`CalcLook`: `ThemeSpec`, `Accent`, letra; de Stone), `LookSettings` (temas como mini calculadoras, acentos con la paleta y el mezclador de `familia`, letra), `Keypad`, `HistoryPanel`, `TopBar`, `Theme` (`CalcColors` lee `CalcLook`). |
| `ui/pro/` | Profesiones: `Professions` (`Profession` › `ProTool`, `ProScreen` y `ProfessionsScreen`, las tarjetas por oficio; aquí se añade cada calculadora técnica nueva), `ProParts` (marco, tarjeta, campo, chips, fila deslizable y rejilla de 2 columnas), `VoltageDropScreen`, `LedResistorScreen` y Metros de cable por peso (`CableWeightState`, `CableWeightScreen`, `CableParts`: formulario del cable e historial). |
| `ui/convert/` | `ConverterState` y `ConverterScreen` (filas, teclado 00/AC/⌫), `CurrencyScreen`, `UnitsScreen`. |
| `mcp/` | Modo MCP, como en Stone: `Tokens` (tokens LLM/Hub del usuario y el de Arka, cifrados con `SecretBox`), `CalcTools` (herramientas `calc_*`, siempre por el motor; `calc_voltage_drop`, `calc_cable_*`), `McpHandler` (JSON-RPC, token, pausa, caducidad, límites), `RelayLink` (relay de Stone), `McpMode` (Activar MCP, Permitir MCP local, Redireccionar a Hub, historial, tasas, pantalla) y `HubLink` (lo que Arka pide con firma: `link`, `connect`/`disconnect` = Redireccionar a Hub, `status`, `tool` solo con MCP local o la redirección). |
| `floating/` | `FloatingService` (ventana sobre otras apps, servicio en primer plano) y `FloatingCalculator`. |
| `familia/` (módulo) | Ajustes compartidos de toda la familia, copiados de Stone: Temas y personalización (`LookPage`, paleta y mezclador), Pantalla inmersiva, Idioma, Modo MCP, Opiniones y sugerencias (con «Agitar para reportar» y captura) y «Sobre Calculadora». **No se edita aquí**: el original vive en Inicio (`laucher-mcp/android/familia`) y se copia con `python3 tools/sync_familia.py`. Sus pruebas corren con `:app:testDebugUnitTest`. |
| `MainActivity.kt` | Navegación por `Route` (calculadora con el menú lateral, divisas, unidades, Profesiones, Modo MCP, Ajustes; una herramienta abierta desde Profesiones o el Modo MCP desde Ajustes vuelve a su pantalla). Idioma en `attachBaseContext`; `FamiliaHost` envuelve la app (inmersiva, agitar para reportar, colores para las páginas compartidas). |

Reglas:
- Texto visible en `res/values/strings.xml` (español) y en **todas** las traducciones: `values-en`, `values-pt`, `values-fr`,
  `values-it` y `values-de` (Android exige cada texto en cada idioma). Un ajuste nuevo lleva sus palabras `kw_*` para el buscador.
- Colores siempre por `CalcColors` (nunca fijos): así siguen el tema y el acento. Texto sobre el acento: `CalcColors.OnAccent`.
- El motor nunca usa `eval`, scripts ni reflexión: todo pasa por el analizador.
- Nueva calculadora de Profesiones: matemáticas puras en `engine/` con pruebas, una entrada en `ProTool` (dentro de su
  `Profession`), su pantalla en `ProScreen`, textos en `values` y `values-en` y, si la IA la usa, su `calc_*` en `McpTest`.
