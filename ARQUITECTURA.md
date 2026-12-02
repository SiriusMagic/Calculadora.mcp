# Arquitectura de la Calculadora

Carpeta = package (`android/app/src/main/java/com/zirakusa/calculadora/`):

| Carpeta | Qué hay |
|---|---|
| `engine/` | `Calculator` (analizador: exacto con `BigDecimal`; funciones científicas con 15 cifras), `Units` (categorías y factores exactos), `Currency` (`Rates`: lee la respuesta del proveedor y convierte), `VoltageDrop` (Profesiones › Electricidad: `Gauge` 14–2 AWG, `Phase`, factor de potencia, `DropLevel` del semáforo y `better`, el cable ideal), `LedResistor` (Electrónica: `LedColor`, E24, `Wattage`). Sin Android. |
| `data/` | `HistoryStore`/`PrefsHistory` (últimos 100), `RatesSource` (tasas guardadas + descarga de una dirección fija), `Languages` (Ajustes › Idioma, como en Stone: es, en, pt, fr, it, de; `wrap` en `attachBaseContext` de la actividad y la ventana flotante) y `SettingsSearch` (buscador de Ajustes, sin tildes). |
| `ui/` | `CalculatorState` (lo escrito, resultado en vivo, error, modo científico), `CalculatorScreen` (arriba solo ☰, historial y PiP; Σ mantenido = accesos rápidos), `Menu` (`Route` y el menú lateral), `McpScreen`, `SettingsScreen` (buscador; Temas y personalización, idioma, icono, historial, Modo MCP), `Look` (`CalcLook`: `ThemeSpec`, `Accent`, letra; de Stone), `LookSettings` (vista de temas, acentos, paleta y mezclador de Stone), `Keypad`, `HistoryPanel`, `TopBar`, `Theme` (`CalcColors` lee `CalcLook`). |
| `ui/pro/` | Profesiones: `Professions` (`Profession` › `ProTool`, `ProScreen` y `ProfessionsScreen`, las tarjetas por oficio; aquí se añade cada calculadora técnica nueva), `ProParts` (marco, tarjeta, campo, chips, fila deslizable y rejilla de 2 columnas), `VoltageDropScreen` y `LedResistorScreen`. |
| `ui/convert/` | `ConverterState` y `ConverterScreen` (filas, teclado 00/AC/⌫), `CurrencyScreen`, `UnitsScreen`. |
| `mcp/` | Modo MCP, como en Stone: `Tokens` (tokens LLM/Hub del usuario y el de Arka, cifrados con `SecretBox`), `CalcTools` (herramientas `calc_*`, siempre por el motor; `calc_voltage_drop`), `McpHandler` (JSON-RPC, token, pausa, caducidad, límites), `RelayLink` (relay de Stone), `McpMode` (Activar MCP, Permitir MCP local, Redireccionar a Hub, historial, tasas, pantalla) y `HubLink` (lo que Arka pide con firma: `link`, `connect`/`disconnect` = Redireccionar a Hub, `status`, `tool` solo con MCP local o la redirección). |
| `floating/` | `FloatingService` (ventana sobre otras apps, servicio en primer plano) y `FloatingCalculator`. |
| `MainActivity.kt` | Navegación por `Route` (calculadora con el menú lateral, divisas, unidades, Profesiones, Modo MCP, Ajustes; una herramienta abierta desde Profesiones o el Modo MCP desde Ajustes vuelve a su pantalla). Idioma en `attachBaseContext`. |

Reglas:
- Texto visible en `res/values/strings.xml` (español) y en **todas** las traducciones: `values-en`, `values-pt`, `values-fr`,
  `values-it` y `values-de` (Android exige cada texto en cada idioma). Un ajuste nuevo lleva sus palabras `kw_*` para el buscador.
- Colores siempre por `CalcColors` (nunca fijos): así siguen el tema y el acento. Texto sobre el acento: `CalcColors.OnAccent`.
- El motor nunca usa `eval`, scripts ni reflexión: todo pasa por el analizador.
- Nueva calculadora de Profesiones: matemáticas puras en `engine/` con pruebas, una entrada en `ProTool` (dentro de su
  `Profession`), su pantalla en `ProScreen`, textos en `values` y `values-en` y, si la IA la usa, su `calc_*` en `McpTest`.
