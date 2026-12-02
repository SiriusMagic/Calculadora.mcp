# Calculadora 0.7.0

- **Barra de arriba limpia, solo 3 botones**: **☰ Menú** a la izquierda; **Historial** y **ventana flotante (PiP)** a la
  derecha. Divisas, Unidades y Ajustes pasan al menú lateral.
- **Menú lateral** (☰): Herramientas (Conversor de divisas y de unidades), **Profesiones**, Modo MCP (con su estado) y
  Ajustes.
- **Acceso rápido en Σ**: mantén pulsado el botón Σ del teclado para abrir Divisas, Unidades, Caída de tensión o Ajustes.
- **Profesiones › Electricidad › Caída de tensión** (la primera de una sección que irá creciendo):
  - Entradas: potencia (W); voltaje con chips de 110, 120, 220, 12 y 24 V u «Otro», monofásico de fábrica (también
    trifásico); distancia de ida (m) y calibre de cobre de 14 a 2 AWG con su equivalencia en mm².
  - Resultado al instante: corriente (A), caída (V), voltaje en la carga y ΔV %, con **semáforo de 4 niveles**: Valor seguro
    (≤ 3 %, verde), Medio (3–5 %, amarillo), Precaución (5–8 %, naranja) y Riesgo crítico (> 8 %, rojo).
  - Si no es seguro, sugiere el calibre más delgado que deja la caída en 3 % o menos.
  - Cobre a 75 °C (NEC, tabla 8), factor de potencia 1.
- **Vuelve el Modo MCP** (Menú › Modo MCP), como en Stone 1.7.36: **Activar MCP**, **Permitir MCP local** (Lucía usa las
  herramientas en el teléfono, sin internet), **Redireccionar a Hub** con «Ir al Hub», y **Crear token** (LLM o Hub, uso,
  solo lectura o lectura y escritura, validez) con la lista para copiar, pausar y revocar.
  - **Sigue funcionando con Arka**: su «Activar MCP» enciende o apaga «Redireccionar a Hub»; el enlace del hub no cambia.
  - Lucía ahora necesita **Permitir MCP local** (o la redirección) encendido, igual que en Stone.
- **Nueva herramienta MCP `calc_voltage_drop`** (solo lectura): la IA calcula la caída de tensión con las mismas reglas.
- 39 pruebas (motor de caída de tensión, herramienta MCP, interruptores, tokens, menú y capturas).
- APK: 1,53 MB → 1,79 MB (vuelve la pantalla MCP y llegan el menú y Profesiones).

# Calculadora 0.6.0

- **El Modo MCP lo controla Arka**: se quita la pantalla «Modo MCP» (Activar MCP, Redireccionar a Hub, Crear token y la
  lista de tokens). Activarlo, permitirlo en local y crear tokens se hace desde **Arka › MCP**. Si ya estaba conectada al
  hub, sigue conectada con el mismo enlace; los tokens LLM y Hub creados aquí dejan de funcionar (créalos en Arka).
- El botón de arriba es ahora **Ajustes** (el icono de la app).
- Lucía usa las herramientas en el teléfono aunque el enlace público esté apagado; lo decide «Permitir MCP local» en Arka.
- App más ligera: 1,73 MB → 1,53 MB.

# Calculadora 0.5.0

- **Iconos nuevos**: Cristal (el de fábrica), Píxel, Óleo, Dulce y Plano, en Ajustes › Icono de la app. Se quitan los
  anteriores; si tenías uno elegido, pasa solo al nuevo que ocupa su lugar.

# Calculadora 0.4.1

- **Conectar todas** (Gateway Hub 0.0.21): con un toque en el Hub se activa aquí «Redireccionar a Hub» y la app queda
  vinculada, sin entrar en ella. Solo lo puede pedir una app firmada por el mismo desarrollador.
- **Lucía** (la voz del Hub) usa las herramientas de esta app en el teléfono, **sin internet**, con las mismas reglas que
  por MCP. Solo mientras «Redireccionar a Hub» esté activado.
- **Icono de la app**: 5 iconos para elegir (Original, Claro, Dorado, Azul y Verde) en Modo MCP › Icono de la app. Tras esta
  actualización quizá tengas que volver a poner el icono en tu pantalla de inicio (una sola vez).

# Calculadora 0.4.0

- **Nada se pierde sin «=»:** si una operación tiene resultado (por ejemplo 8×8 = 64) y no pulsaste «=», se guarda
  sola en el historial cuando la borrarías: al pulsar AC, al salir de la app, al cerrar la ventana flotante o al
  reutilizar otra del historial. Aparece con la nota «Guardado sin «=»». Nunca se guarda dos veces seguidas.

# Calculadora 0.3.0

- **Modo MCP** (botón de arriba, junto a la ventana flotante), como en Stone y Luma: Activar MCP, Crear token (LLM o
  Hub, uso, solo lectura o lectura y escritura, validez), pausar, revocar y **Redireccionar a Hub** («Ir al Hub»).
- Tu IA usa la calculadora: `calc_evaluate` (cualquier operación, también científica), `calc_add`, `calc_subtract`,
  `calc_multiply`, `calc_divide`, `calc_percent`, `calc_power`, `calc_sqrt`, `calc_history`, `calc_convert_currency`,
  `calc_currencies`, `calc_convert_units` y `calc_units`. Con un token de escritura también `calc_type` (escribe en tu
  pantalla y puede pulsar «=») y `calc_history_clear`.
- Todo pasa por el mismo motor exacto: los números se validan y nunca se ejecuta texto como código.
- Llega por el mismo relay que Stone (`…/mcp?token=cal_…`); en el hub aparece como `calc_`.
- 22 pruebas.

# Calculadora 0.2.0

- **Aspecto como la calculadora del teléfono:** fondo negro, teclas redondas y «=» naranja.
- **Ventana flotante** (botón de arriba a la izquierda): una calculadora pequeña sobre otras apps, que se arrastra por su
  barra; comparte el historial. Android pide «Mostrar sobre otras apps» la primera vez; mientras está abierta hay una
  notificación (tocarla la cierra).
- **Historial** como en el teléfono: cálculos a la izquierda (tocar = reutilizar), operadores a la derecha, volver y borrar.
- **Modo científico** (botón Σ): ( ), x!, √, xʸ, sin, cos, tan (en grados), x², ln, log, π y e.
- **Conversor de divisas:** tres monedas con banderas, tasas de ExchangeRate-API guardadas para usarlas sin conexión,
  «Actualizar tasa de cambio» y «Usar la moneda local».
- **Conversor de unidades:** longitud, masa (con quintales), temperatura, área, volumen, velocidad, datos y tiempo.
- Permisos nuevos: internet (solo para las tasas), mostrar sobre otras apps y notificación de la ventana flotante.
- 15 pruebas (motor científico, teclado, conversores, tasas y capturas).

# Calculadora 0.1.0

- Primera versión: operaciones básicas, paréntesis, porcentaje de bolsillo, cuentas exactas en decimal, resultado en
  vivo, errores claros e historial de 100 cálculos solo en el teléfono.
- Tema oscuro con el amarillo de Stone, español e inglés, sin permisos.
- 9 pruebas (motor, teclado, historial y captura).
