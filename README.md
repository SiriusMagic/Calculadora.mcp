# Calculadora MCP

Calculadora Android sencilla y exacta. La meta del proyecto es que una IA (Claude, ChatGPT…) pueda **usar tu
calculadora y consultar su historial**, igual que Stone ofrece su música por MCP.

> **1.0.0 no se ha probado en un teléfono real.** Pasa las pruebas automáticas (unidad y pantallas con Robolectric) y
> lint; el mosaico, la pantalla de bloqueo, el teclado físico, el portapapeles y el diseño de tableta solo se han
> comprobado ahí.

> **Actualizar desde 0.15.1 pide desinstalar una vez:** 1.0.0 está firmada con otra clave (la de depuración del
> entorno de compilación). Al desinstalar se pierden el historial, los ajustes (tema, acento, letra, idioma, icono,
> conexión con el Hub), las tasas y divisas guardadas y los cables y mediciones de «Metros de cable por peso».

## Estado (1.0.0)

- **Calculadora** con diseño propio (teclas «squircle», operadores en el acento, cinta con el último cálculo),
  **cursor** en la expresión, **copiar/pegar** con toque largo, ⌫ mantenido para borrar todo y **miles agrupados según
  el idioma**. Cuentas exactas en decimal (`0,1 + 0,2` = `0,3`); porcentaje de bolsillo (`100 + 10 %` = 110).
- **Científica:** inv, **grados o radianes** (recordado, con indicador), sin cos tan y sus inversas, ln log, eˣ 10ˣ, √,
  x², xʸ, x!, π, e y paréntesis. De lado y en tableta, los dos teclados a la vez.
- **Historial** compartido (tocar el resultado lo inserta en el cursor; borrar todo pide confirmación) y la expresión que
  vuelve al girar o volver a la app.
- **Conversor de unidades** (8 categorías, tres filas, unidades recordadas, negativos en temperatura) y **conversor de
  divisas** (tasas guardadas sin conexión, tabla de fábrica aproximada, usadas hace poco).
- **Navegación** con iconos propios: ventana flotante a la izquierda; historial, divisas, unidades, oficios y ajustes a
  la derecha. **Mosaico** de ajustes rápidos y calculadora sobre la pantalla de bloqueo (sin historial). Teclado físico.
- **Profesiones** (herramientas técnicas): *Caída de tensión*, *Resistencia para LED* y *Metros de cable por peso*.
- **Conexión IPC con Gateway Hub:** tu IA accede a herramientas firmadas por IPC (`calc_*`, `calc_cable_*`) sin relay,
  puerto ni servidor; apagado por defecto en Ajustes. Tres herramientas escriben y Arka pregunta antes de usarlas:
  `calc_type` (escribe en la pantalla; con «=» guarda en el historial), `calc_cable_profile_save` (añade un cable; nunca reemplaza ni borra uno guardado, y con 50 responde `FULL`) y
  `calc_history_clear`, que además **pide confirmación en el teléfono** con una notificación: solo tu toque en
  «Borrar todo» borra (con las notificaciones apagadas responde `CANNOT_ASK` y no borra).
- Internet solo para descargar las tasas de cambio, siempre de la misma dirección fija y sin enviar nada sobre ti: al
  tocar «Actualizar tasa de cambio», solas al abrir el conversor de divisas si las guardadas son las de fábrica o tienen
  más de 12 horas, y cuando Arka pide una conversión con tasas de más de 24 horas. Sin ubicación, anuncios ni copias en
  la nube.

APK: [`android/Calculadora-1.0.0.apk`](android/Calculadora-1.0.0.apk) (`com.zirakusa.calculadora`, versionCode 20,
guardado con Git LFS). Licencia: [Apache 2.0](LICENSE).

## Compilar y probar

```bash
cd android
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

## Seguridad del motor

`engine/Calculator.kt` es un analizador propio con `BigDecimal`: **nunca ejecuta texto como código** (sin `eval`),
limita el largo (3000 caracteres) y la profundidad (50 paréntesis o signos) y devuelve un código de error estable.

## Siguiente

Ver [ROADMAP.md](ROADMAP.md).
