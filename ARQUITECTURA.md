# Arquitectura de la Calculadora

Carpeta = package (`android/app/src/main/java/com/zirakusa/calculadora/`):

| Carpeta | Qué hay |
|---|---|
| `engine/` | `Calculator` (analizador: exacto con `BigDecimal`; funciones científicas con 15 cifras), `Units` (categorías y factores exactos), `Currency` (`Rates`: lee la respuesta del proveedor y convierte), `VoltageDrop` (Profesiones › Electricidad: `Gauge` 14–2 AWG, `Phase`, `DropLevel` del semáforo). Sin Android. |
| `data/` | `HistoryStore`/`PrefsHistory` (últimos 100) y `RatesSource` (tasas guardadas + descarga de una dirección fija). |
| `ui/` | `CalculatorState` (lo escrito, resultado en vivo, error, modo científico), `CalculatorScreen` (arriba solo ☰, historial y PiP; Σ mantenido = accesos rápidos), `Menu` (`Route` y el menú lateral), `McpScreen`, `SettingsScreen` (icono), `Keypad`, `HistoryPanel`, `TopBar`, `Theme`. |
| `ui/pro/` | Profesiones: `Professions` (`Profession` › `ProTool` y `ProScreen`; aquí se añade cada calculadora técnica nueva) y `VoltageDropScreen`. |
| `ui/convert/` | `ConverterState` y `ConverterScreen` (filas, teclado 00/AC/⌫), `CurrencyScreen`, `UnitsScreen`. |
| `mcp/` | Modo MCP, como en Stone: `Tokens` (tokens LLM/Hub del usuario y el de Arka, cifrados con `SecretBox`), `CalcTools` (herramientas `calc_*`, siempre por el motor; `calc_voltage_drop`), `McpHandler` (JSON-RPC, token, pausa, caducidad, límites), `RelayLink` (relay de Stone), `McpMode` (Activar MCP, Permitir MCP local, Redireccionar a Hub, historial, tasas, pantalla) y `HubLink` (lo que Arka pide con firma: `link`, `connect`/`disconnect` = Redireccionar a Hub, `status`, `tool` solo con MCP local o la redirección). |
| `floating/` | `FloatingService` (ventana sobre otras apps, servicio en primer plano) y `FloatingCalculator`. |
| `MainActivity.kt` | Navegación por `Route` (calculadora con el menú lateral, divisas, unidades, Profesiones, Modo MCP, Ajustes). |

Reglas:
- Texto visible en `res/values/strings.xml` (español) y `values-en`.
- El motor nunca usa `eval`, scripts ni reflexión: todo pasa por el analizador.
- Nueva calculadora de Profesiones: matemáticas puras en `engine/` con pruebas, una entrada en `ProTool` (dentro de su
  `Profession`), su pantalla en `ProScreen`, textos en `values` y `values-en` y, si la IA la usa, su `calc_*` en `McpTest`.
