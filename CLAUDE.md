# Calculadora MCP: reglas para agentes

- Lee `ARQUITECTURA.md` y abre solo los archivos que necesites.
- Pruebas: `cd android && ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease` (debe pasar todo).
  Nunca desactives ni saltes una prueba. Lint sin avisos nuevos.
- Prohibido: `eval`, motores de scripts o reflexión para calcular; todo pasa por `engine/Calculator.kt`.
- Cada versión: sube `versionCode` y `versionName`, copia el APK a `android/Calculadora-<versión>.apk` (borra el
  anterior) y anótalo en `CHANGELOG.md`.
- Sin Modo MCP, relay, tokens ni servidor: las herramientas (`mcp/CalcTools.kt`) solo llegan a Arka por IPC nativo
  firmado (módulo `familia` › `hub`, `FAMILIA.md` §3). Cada herramienta nueva lleva su prueba en `McpTest`: lista de
  herramientas, llamada correcta, argumentos malos y «no encontrado».
- Internet solo para «Actualizar tasa de cambio» (`RatesSource`, una dirección fija, sin datos de la persona).
- Firma: la de depuración del entorno, igual que el resto de la familia y Gateway Hub.
- Cada función nueva llega con **su herramienta MCP y su intención en Arka** (o el motivo de no tenerla), y se anota en el mapa: `laucher-mcp/MCP-MAPA.md` (`FAMILIA.md` §13; `python3 tools/mcp_map.py`).
