# Calculadora 1.0.2: sin cifras falsas en raíces y potencias

> **No probado en un teléfono real.** Pasa las pruebas en el ordenador.

- **√, π, e y las potencias enteras calculan con 34 cifras** (antes, √, π y e con unas 15). Con números muy grandes la app enseñaba
  cifras inventadas al final: √1524157875323883675019051998750190521 daba 1234567890123460000 y es
  **1234567890123456789**.
- **1,0000001^10000000** (interés compuesto con muchos periodos) fallaba desde la décima cifra; ahora todas son correctas.
- √(10^400) y 1,1^10000 ya dan resultado; antes decían «demasiado grande». Una potencia muy pequeña da 0.
- **Dicho claramente:** sen, cos, tan, ln, log y las potencias con decimales (2^0,5) siguen con 15 cifras.
- Sumas, porcentajes, unidades y divisas no cambian. Sin permisos nuevos.

**MCP e intenciones:** ninguna nueva; `calc_evaluate`, `calc_sqrt` y `calc_power` mejoran solas.

# Calculadora 1.0.1: borrar el historial se confirma dentro de la app

> **No probado en un teléfono real.** Pasa las pruebas en el ordenador, con datos inventados y ataques simulados.
>
> **Reduce el riesgo, no lo elimina.** Una app con permiso de **accesibilidad** puede leer la pantalla y tocar por ti: contra
> eso esta app no puede hacer nada. Los códigos en los nombres se reconocen por patrones: puede escaparse alguno.

**Fallos corregidos**
- **Otra app podía borrar tu historial.** La notificación «Arka pide borrar…» llevaba el botón «Borrar todo», y cualquier app
  con acceso a las notificaciones puede pulsar botones ajenos. Ahora no tiene botones: abre Calculadora, donde ves los
  cálculos que se borrarían y decides.

**Lo que pide la IA**
- Espera tu «Confirmar» dentro de Calculadora: borrar el historial. *Arka: «borra el historial de la calculadora».* Se borran los
  cálculos que había al pedirlo; los que hagas después se quedan.
- Lo lees entero antes. Si algo cambió desde que se pidió, no se hace nada. Como mucho 3 peticiones esperando y 5 cada diez
  minutos (`TOO_MANY`); caducan en una hora. La notificación no tiene botones ni dice de qué se trata.
- Siguen inmediatos: calcular, convertir, escribir en la pantalla y guardar un cable (nunca reemplaza otro).
- **Los números no se tapan.** En esta app los números son el trabajo: ocultarlos daría resultados falsos. Si escribes una clave
  como si fuera un cálculo, la IA la verá en el historial. Los códigos en los **nombres de los cables** sí se tapan.
- El historial guarda los últimos 100 cálculos, también los que escribe la IA: si escribe muchos, los más antiguos salen, igual
  que cuando calculas tú.

**Órdenes de otras apps**
- Cualquier app puede abrir Calculadora, pero solo se muestra algo: nada se confirma, se borra ni se enciende desde fuera, y las
  órdenes no se repiten al volver desde las apps recientes.

**Conexión con Arka**
- **Solo tú la enciendes, dentro de Calculadora** (Ajustes › Conexión IPC con Gateway Hub).
- **Dura 1, 7 o 30 días** (7 de fábrica). **Al actualizar queda apagada** y la app lo explica una vez.
- **Toda petición va firmada**, siempre. Las versiones de Arka que no firman dejan de funcionar.

**Lo que pierdes:** el botón «Borrar todo» de la notificación, y encender de nuevo la conexión cada cierto tiempo.

# Calculadora 1.0.0

> **No probado en un teléfono real.** Todo lo de esta versión pasó las pruebas automáticas (unidad y pantallas con
> Robolectric, 97 + 33 pruebas) y lint, pero nadie lo ha usado aún en un teléfono: ni el mosaico, ni la pantalla de
> bloqueo, ni el teclado físico, ni el portapapeles, ni el diseño de tableta.

> **Actualizar desde 0.15.1 pide desinstalar una vez.** Este APK está firmado con otra clave (la de depuración del
> entorno donde se compiló), así que Android no lo instala encima de 0.15.1. Al desinstalar se pierden el **historial**,
> los **ajustes** (tema, acento, letra, idioma, icono, conexión con el Hub), las **tasas guardadas**, las divisas
> elegidas y los **cables y mediciones** de «Metros de cable por peso». Copia o envía a Notas lo que quieras conservar antes.

**Calculadora**
- **Cursor en la expresión:** tocas dentro y el cursor va ahí; las teclas escriben en ese punto y ⌫ borra lo que está
  antes. El cursor nunca parte un «sin(». Sin herramienta MCP: es solo tacto (Arka ya escribe con `calc_type`).
- **Copiar y pegar:** toque largo en la expresión → «Copiar» / «Pegar»; toque largo en el resultado lo copia. Lo pegado
  se limpia (separadores del idioma, `* / -`); si con él la expresión pasaría de 3000 caracteres, no se pega nada y
  aparece el aviso `TOO_LONG`. Sin herramienta MCP para el toque largo ni el chip «Pegar»: son el portapapeles del
  teléfono, y la IA ya escribe con `calc_type` y lee los resultados con `calc_evaluate`/`calc_history`.
- **⌫ mantenido borra todo** (también en los conversores); ⌫ después de «=» limpia el resultado. Sin herramienta MCP.
- **Radianes y grados:** tecla «rad/deg» (ofrece el otro modo), indicador DEG/RAD en pantalla y se recuerda; cambiarlo
  recalcula lo escrito. Grados de fábrica, como hasta ahora. En Arka: «¿cuánto es el seno de pi sexto en radianes?»
  (`calc_evaluate` con `angle: "rad"`).
- **inv:** sin⁻¹, cos⁻¹, tan⁻¹, eˣ y 10ˣ. En Arka: «¿cuál es el arcoseno de 0,5?», «e a la 2» (`calc_evaluate`).
- **Teclas científicas siempre a la vista:** inv, rad, «(», «)», el paréntesis inteligente, sin, cos, tan, ln, log, √, x!,
  π, e, x² y xʸ. Sin herramienta MCP: es la disposición de la pantalla; todas esas funciones ya están en
  `calc_evaluate`.
- **Miles agrupados según el idioma** en la expresión, el resultado, el historial y los conversores (1.234.567,5 en
  español, que agrupa desde cinco cifras; 1,234,567.5 en inglés). La tecla decimal muestra el separador del idioma.
  En Arka: «calcula 1234567 más 0,5 y dímelo como en la pantalla» (`calc_evaluate` con `locale`).
- **Errores nuevos:** 0÷0 dice «No está definido» (`UNDEFINED`); una expresión de más de 3000 caracteres avisa y no
  acepta más teclas (sin herramienta MCP para el aviso: `calc_evaluate` y `calc_type` responden `TOO_LONG` por encima
  de 3000). Un
  resultado en notación E (1,2E+21) se puede seguir usando.
- **De lado y en tableta, los dos teclados a la vez**, sin tecla de cambio: «00» ocupa su lugar. De lado, el historial
  se abre a la izquierda (38 % del ancho). La elección es por la forma de la ventana (más ancha que alta) o por una
  pantalla de 600 dp o más. Sin herramienta MCP: es diseño.
- **La expresión vuelve** al girar el teléfono o al volver a la app (se guarda como borrador solo en el teléfono). Sin
  herramienta MCP: es estado de la pantalla; Arka ya lee los cálculos con `calc_history`.
- **Teclado físico:** números, + − × ÷ (y * /), «.» o «,», %, ( ), ^, !, e, Intro o «=», ⌫, Esc y las flechas para el
  cursor. Sin herramienta MCP: es entrada de teclado.
- **TalkBack** lee el resultado cuando cambia. Sin herramienta MCP.

**Historial**
- **Tocar el resultado** de una entrada lo inserta en el cursor (entre paréntesis si es negativo); tocar la expresión la
  vuelve a escribir, como antes. Insertar es solo tacto, sin herramienta MCP (la IA ya puede escribir con `calc_type`).
  En Arka: «¿qué calculé antes?» (`calc_history`, que ahora dice `angle` en las entradas con trigonometría).
- **«Borrar todo» pide confirmación** (botón rojo), luego vibra y hace un clic. En Arka: «borra el historial de la
  calculadora» (`calc_history_clear`).
- **`calc_history_clear` ya no borra por su cuenta:** hasta 0.15.1 borraba en cuanto Arka lo pedía (Arka pregunta antes
  en su lado, pero el teléfono no). Ahora publica una notificación «¿Borrar el historial?» con el botón «Borrar todo», y
  solo ese toque en el teléfono borra. Con las notificaciones apagadas no puede preguntar: responde `CANNOT_ASK` y no
  borra nada.
- Las entradas con sin, cos o tan llevan **DEG o RAD**.

**Conversor de unidades**
- **Números negativos:** en Temperatura la tecla «00» pasa a «±», así que −40 °C se puede convertir. En Arka:
  «convierte menos 40 grados Celsius a Fahrenheit» (`calc_convert_units`).
- **Tres filas** en cada categoría, y **las unidades de cada fila se recuerdan** por categoría, igual que la categoría
  abierta (sin herramienta MCP: es una preferencia de la pantalla; `calc_convert_units` recibe siempre las unidades). Las pestañas de categorías se tocan o se deslizan de lado.
- **Unidades nuevas:** dm, µm; a, dm², mm², yd²; galón imperial, dm³, cm³, ft³, in³; Rankine (°R) y Réaumur (°Re);
  tonelada corta (ton US) y larga (ton UK). Resultados con 12 cifras significativas y, por encima de 10¹⁵ o por debajo
  de 10⁻⁶, en notación E. Al escribir, el conversor avisa al llegar a 15 cifras. En Arka: «¿cuántos pies cúbicos son 2 metros cúbicos?»
  (`calc_convert_units`; `calc_units` las lista).
- Toque largo en una fila copia su valor; el chip «Pegar» pone un número en la fila activa. Sin herramienta MCP: es el
  portapapeles; la IA convierte directamente con `calc_convert_units`/`calc_convert_currency`.

**Conversor de divisas**
- **Usadas hace poco** (hasta 6) arriba de la hoja de divisas, y una fila de iniciales que lleva la lista a esa letra.
  Sin herramienta MCP: es la hoja de elección (`calc_currencies` ya lista los códigos).
- **Tasas de fábrica:** antes de la primera descarga convierte con una tabla propia y redondeada de 33 monedas (1 de
  junio de 2025) y lo dice: «Tasas de fábrica aproximadas…». «Actualizar tasa de cambio» sigue siendo la única conexión
  a internet, a la misma dirección.
- **Cuándo se descargan las tasas** (igual que antes de 1.0.0, salvo que la tabla de fábrica cuenta como «vieja»):
  al tocar «Actualizar tasa de cambio»; solas al abrir el conversor de divisas si las guardadas son las de fábrica o
  tienen más de 12 horas; y cuando Arka pide una conversión (`calc_convert_currency`) con tasas de más de 24 horas o sin ninguna guardada.
  Siempre de la misma dirección fija, sin enviar nada sobre ti. En Arka: «¿cuántos euros son 100 dólares?» (`calc_convert_currency`, que ahora
  marca `approximate: true` si usó la tabla de fábrica).
- La moneda local sigue saliendo del idioma y la región del teléfono, **sin permiso de ubicación**.

**Navegación (nuevo diseño propio)**
- Sin riel de modos: arriba a la izquierda, la **ventana flotante**; a la derecha, **historial, divisas, unidades,
  oficios y ajustes**, con iconos dibujados para esta app (rollo de papel, monedas, regla, casco, ventana sobre ventana,
  engranaje). Divisas, Unidades, Oficios y Ajustes se abren como pantallas con flecha; Atrás cierra primero el menú de
  copiar o el historial y luego vuelve a la calculadora. Sin herramienta MCP: es navegación.

**Sistema**
- **Mosaico de ajustes rápidos:** abre la calculadora y cierra la cortina. Con el teléfono bloqueado abre una
  **calculadora sobre la pantalla de bloqueo**: solo cuentas, sin historial ni borrador, fuera de las apps recientes, y
  «Desbloquear y abrir» para ir a la app completa. Sin herramienta MCP: lo usa el sistema, no la IA.
- **Privacidad y licencias verdaderas:** el módulo compartido `familia` sigue trayendo líneas del antiguo Modo MCP,
  relay y OkHttp; en esta app quedan **ocultas** (`FamiliaApp(mcp = false)`), y además la app lleva su propia copia de
  «Licencias de código abierto» sin OkHttp/Okio (`app/src/main/assets/familia/licenses_*.md`). El texto de privacidad
  explica cuándo se descargan las tasas, la conexión IPC con Arka y que no se usa la ubicación. Se añade el
  archivo `LICENSE` (Apache 2.0), que los términos ya citaban.
- **Herramientas que escriben:** `calc_type` (escribe en la pantalla y, con «=», guarda en el historial; un cálculo
  sin terminar que estuviera en la pantalla pasa antes al historial, como al reusar uno), `calc_history_clear` (pide en
  el teléfono borrar el historial) y `calc_cable_profile_save` (añade un cable). Se anuncian como de escritura y Arka
  pregunta antes de usarlas (como desde 0.12.0); las demás solo leen o calculan (`calc_convert_currency` puede además renovar la copia local de las tasas; ver abajo).
- **`calc_type` nunca pierde lo que hay en pantalla:** un cálculo sin terminar con resultado pasa antes al historial;
  uno que aún no tiene resultado («7×», «(2+3») no se reemplaza y la herramienta responde `DRAFT_ON_SCREEN` (un número
  solo no cuenta como cálculo). Volver a escribir lo mismo sí se acepta.
- **`calc_evaluate` y `calc_type` ya no recortan:** una expresión de más de 3000 caracteres responde `TOO_LONG` (antes
  se cortaba en silencio). `calc_evaluate` cuenta los caracteres sin los espacios; `calc_type`, con ellos.
- **`calc_cable_profile_save` ya no sobrescribe:** hasta 0.15.1 reemplazaba sin avisar un cable de la misma marca y
  modelo, y al llegar a 50 echaba el más viejo. Ahora siempre lo añade como cable nuevo (el más reciente es el que se
  usa; el anterior se conserva y la respuesta lo dice con `earlier_kept`), y con 50 guardados responde `FULL` sin tocar
  nada.
- **Tasas, estrictamente de la misma dirección:** la descarga ya no sigue redirecciones (una redirección cuenta como
  error y se quedan las tasas guardadas). `calc_convert_currency` es de solo lectura: lo único que puede hacer es
  renovar la copia local de las tasas desde esa dirección fija cuando no hay ninguna guardada o tienen más de 24 horas; nunca cambia nada tuyo.
- Sin permisos nuevos. El APK no pide `DUMP`: esa palabra aparece en el manifiesto como la protección del receptor de
  la biblioteca `profileinstaller` (solo la consola de depuración del sistema puede llamarlo); no se quitó.

# Calculadora 0.15.1: estados y errores

- **Divisas sin conexión:** franja «Sin conexión» arriba mientras el teléfono no tiene internet.
- **Divisas, primera descarga:** mientras llegan las tasas, las filas muestran la silueta de su cantidad en vez de «—».
- **Divisas sin tasas:** si no hay tasas guardadas y la descarga falla, una pantalla dice qué pasó, con «Volver» y «Reintentar».
- **Historial vacío:** ícono, título y qué aparecerá ahí, en vez de una línea gris suelta.
- **Caída de tensión:** un factor de potencia fuera de 0,1–1 marca su campo en rojo con la regla justo debajo.

# Calculadora 0.15.0

- **Diseño propio («taller»), independiente del de Arka:** teclas cuadradas de esquinas suaves en lugar de círculos, que
  se hunden un poco y vibran al tocarlas; los cuatro operadores brillan en el acento (tecla teñida con el signo en el
  acento) y «=» va en acento lleno; cifras tabulares (cada dígito del mismo ancho) y el resultado en vivo sobre una
  pestaña del acento.
- **Cinta:** arriba a la izquierda, el último cálculo en pequeño (como el rollo de una sumadora); un toque lo vuelve a
  escribir.
- **Riel de modos en lugar del menú lateral:** Calcular · Divisas · Unidades · Oficios en una píldora arriba, con ⚙
  Ajustes al lado (un punto en el acento cuando la conexión con el Hub está encendida). Se desliza de lado entre modos o
  se toca uno; la marca del acento sigue el dedo mientras deslizas. Atrás vuelve a Calcular; de una herramienta de
  Oficios, a Oficios; de Ajustes, al modo de donde viniste. De lado (horizontal) el riel se oculta y el deslizamiento
  sigue funcionando.
- **Sin menús desplegables:** el menú de Σ mantenido se quitó (el riel ya lleva a todo); en los conversores, el «⋮» pasó a
  chips («Actualizar tasa de cambio», «Moneda local») y el código de cada fila abre una hoja desde abajo: chips para las
  pocas unidades de una categoría, buscador y lista para las divisas. En «Metros de cable por peso», el desplegable del
  cable es ahora una fila de tarjetas que se desliza de lado (tus cables primero, luego el catálogo).
- Sin herramienta MCP nueva: no cambia ninguna función, solo cómo se ven y se eligen.

# Calculadora 0.14.2

- **Metros de cable por peso, en dos lados:** el peso a la izquierda y los metros a la derecha, separados por una línea.
  Escribes en cualquiera de los dos y el otro se calcula al instante; la tara queda siempre visible debajo. Se quitó el
  botón «Intercambiar».
- Sin herramienta MCP nueva: es la misma calculadora de cables.

# Calculadora 0.14.1

- **Metros de cable por peso sin pantalla de entrada:** ya no aparece el formulario de nuevo cable como primera pantalla.
  La pantalla abre con el catálogo (Incable y Conelsa) y la calculadora; el botón «+» flotante, siempre visible, abre la
  hoja para crear o administrar cables. Guardar o cancelar en la hoja la cierra.

# Calculadora 0.14.0

- **Rediseño de «Metros de cable por peso»:** interfaz completamente renovada con calculadora bidireccional (metros ↔
  peso en tiempo real), selector compacto unificado de cables guardados y catálogo, sección de rollo plegable, y botón
  flotante (FAB) para administrar cables. El formulario de nuevo cable se abre en un bottom sheet adaptado a móvil. Cuando
  no hay cables guardados, el formulario aparece directamente en la pantalla.
- **Nueva dirección de cálculo:** intercambia con un botón `⇄` entre *peso → metros* (default, con historial) y *metros
  → peso* (cálculo del peso de una longitud de cable). Ambas opciones se calcula al instante al cambiar cualquier valor.

# Calculadora 0.13.0

- **Peso de cable por metros:** nueva sección «Peso por metros (catálogo)» en Profesiones › Electricidad › Metros de
  cable por peso. Elige la marca (Incable o Conelsa) y el calibre (N° 8, 10, 12 o 14), escribe los metros que necesitas
  y la app calcula el peso en libras al instante. Los datos son los pesos del fabricante por 100 m; la fórmula es
  `peso = (lb / 100 m) ÷ 100 × metros`.
- Nuevas herramientas MCP: `calc_cable_weight` (peso de x metros de un cable del catálogo) y `calc_cable_catalog`
  (lista el catálogo de Incable y Conelsa con los pesos por 100 m y por metro).

# Calculadora 0.12.0

- **Conexión IPC con Gateway Hub** reemplaza al antiguo Modo MCP: Calculadora ya **no tiene enlace público, relay,
  tokens ni servidor**. Sus herramientas solo llegan a **Arka** por IPC nativo de Android: permiso de firma, comprobación
  de que quien llama es el paquete oficial de Arka y, desde que Arka abre sesión, cada petición y respuesta firmadas
  (HMAC-SHA256 con una clave por sesión que vive solo en memoria). Un único interruptor (apagado de fábrica; Arka puede
  encenderlo con tu toque allí), el indicador de seguridad, «Ir al Hub» y la actividad reciente. Está en el menú y en
  Ajustes › Sistema (página compartida del módulo `familia`).
- Arka decide qué herramienta se usa por voz, chat o su puente externo y pregunta antes de lo que cambia algo
  (`calc_type`, `calc_history_clear`, `calc_cable_profile_save`).
- **Más ligera:** sin OkHttp ni el código del relay y los tokens (−930 líneas); el APK pasa de 2,12 MB a 1,92 MB.
- Los enlaces de Modo MCP que hubieras pegado en Claude o ChatGPT dejan de funcionar: ahora se entra por Arka.

# Calculadora 0.11.0

- **Nueva: Metros de cable por peso** (Profesiones › Electricidad): cuántos metros quedan en un rollo según lo que pesa.
  - **Cables guardados** por marca y modelo/calibre (p. ej. «Incablable · 12 AWG»), con su peso por metro en **lb o kg**;
    se eligen con un toque, se editan o se borran.
  - **Calibración rápida:** escribe cuántos metros tiene una muestra y cuánto pesa (1 m = 1 lb, o X m = Y lb) y la app
    calcula y guarda el peso por metro.
  - **Cálculo al instante:** peso actual del rollo y **tara / peso del carrete** (0 si se deja vacía):
    metros = (peso total − tara) ÷ peso por metro, con el peso neto.
  - **Historial de mediciones** (fecha, cable, peso y metros; últimas 100, solo en el teléfono): cada una se **copia** o se
    **envía a Notas** con un toque (por la bandeja de Notas, misma firma; sin Notas, el menú de compartir de Android).
  - Para la IA: `calc_cable_meters`, `calc_cable_profiles`, `calc_cable_history` (leen) y `calc_cable_profile_save`
    (escribe, también calibra con una muestra). En Arka: «cuántos metros hay en 8 libras de cable Incablable»,
    «qué cables tengo guardados», «historial de mediciones de cable», «guarda el cable Incablable de 1 libra por metro»
    (pregunta antes). Guardar una medición y enviarla a Notas son solo toques en el teléfono.

# Calculadora 0.10.0

- **Científica al girar el teléfono:** en horizontal, las funciones (sin, cos, tan, ln, log, x!, π, e, √, ( ), xʸ, x²) a la
  izquierda y el teclado básico a la derecha, en 4 filas que caben enteras en la pantalla. En vertical sigue igual
  (Σ cambia a científica).
- **Historial de accesos del Modo MCP:** cada petición que llega por el enlace público, o desde otra app del
  teléfono, queda anotada: cuándo, desde qué dirección, la respuesta (401 token equivocado, 429 demasiadas…) y qué
  herramienta se pidió; nunca el token ni los argumentos. Las últimas 200, solo en el teléfono y fuera de copias.
  Solo Arka (misma firma) lo lee y lo muestra en MCP › Puertos, con aviso si alguien insiste. Esta app no abre
  ningún puerto: solo el hub, con su token, llega a ella por el relay.

# Calculadora 0.9.0

- **Ajustes de Stone, compartidos por toda la familia** (módulo `familia`, el mismo código en todas las apps): Ajustes
  ahora tiene, además del Historial, **Personalización** (Temas y personalización, **Pantalla inmersiva**, Idioma),
  **Sistema** (Modo MCP) y **Ayuda y acerca de Calculadora** (**Opiniones y sugerencias**, **Sobre Calculadora**). El
  buscador encuentra todos.
- **Temas y personalización** abre su propia página, como en Stone: vista previa en vivo, los temas como mini
  calculadoras, el color de acento con la paleta y el mezclador «Mío» (ahora del módulo común), tamaño de letra, icono
  de la app y «Restablecer personalización».
- **Nueva: Pantalla inmersiva**: oculta las barras del sistema en toda la app (apagada de fábrica). Android las muestra
  un instante al deslizar desde el borde.
- **Nueva: Opiniones y sugerencias** (de Stone): reportar error (con categoría), sugerir función o enviar opinión, hasta
  4 capturas y, si quieres, versión, Android y pantalla. Nada se envía solo: eliges la app para compartirlo.
- **Nuevo: Agitar para reportar** (encendido de fábrica, se apaga en Opiniones y sugerencias): una sacudida deliberada
  abre «Reportar error» con la captura de lo que estabas viendo ya adjunta (queda en la memoria temporal de la app).
- **Nueva: Sobre Calculadora**: icono, versión, Calificarnos (GitHub), Política de privacidad, Términos de servicio y
  Licencias de código abierto.
- El idioma elegido se conserva (pasa a los ajustes compartidos de la familia).

# Calculadora 0.8.0

- **Caída de tensión: cable ideal con «Aplicar»**. Si el calibre elegido da Medio, Precaución o Riesgo crítico (más de
  3 %), la tarjeta del resultado muestra el calibre de cobre mínimo (14 a 2 AWG) que entra en Valor seguro, con su ΔV, y
  un botón **«Aplicar X AWG»** que lo elige y recalcula al instante. Nunca recomienda un cable más delgado; si ni 2 AWG
  alcanza, lo dice.
- **Caída de tensión: factor de potencia opcional**. Interruptor **«Usar factor de potencia»**, apagado de fábrica (vale
  1,0). Al encenderlo aparece el campo (propone 0,85; acepta de 0,1 a 1) y la leyenda de abajo muestra el factor en uso.
  La corriente pasa a P ÷ (V × fp); no se cuenta la reactancia del cable (lado conservador). `calc_voltage_drop` acepta
  `power_factor`.
- **Formulario más compacto**: potencia y distancia lado a lado, voltajes en una sola fila que se desliza, monofásico y
  trifásico en una fila y los calibres en 2 columnas.
- **Profesiones con tarjetas por oficio** (Menú › Profesiones › Todas las profesiones, o Σ mantenido): Electricidad y
  la nueva **Electrónica**, lado a lado. Una herramienta abierta desde las tarjetas vuelve a ellas.
- **Nueva: Electrónica › Resistencia para LED (Ley de Ohm)**. Fuente de 3,3, 5, 12 o 24 V u «Otro»; LED Rojo 1,8 V,
  Verde/Amarillo 2,1 V, Blanco/Azul 3,2 V u «Otro»; corriente en mA (20 de fábrica). Muestra la resistencia exacta, el
  **valor comercial E24 más cercano**, la corriente y potencia reales con ese valor y si usar **¼ W o ½ W** (con el doble
  de margen; avisa si hace falta más). Nueva herramienta MCP **`calc_led_resistor`** (solo lectura).
- **Ajustes con buscador**: barra «Buscar un ajuste…» con lupa y botón de limpiar; filtra al escribir por nombre y
  palabras relacionadas (color, tema, idioma, historial…), sin importar tildes ni mayúsculas.
- **Temas y personalización, traído de Stone** (sin lo del reproductor): 10 temas (Negro de fábrica, Oscuro, Gris,
  Medianoche, Café, Océano, Bosque, Vino, Violeta, Pizarra) con vista previa de teclado, **color de acento** (Naranja de
  fábrica y 9 más, o «Mío» con la paleta táctil, tono, saturación, brillo y hex de Stone), **tamaño de letra** y
  «Restablecer apariencia». Se aplica también a la ventana flotante.
- **Idioma, traído de Stone**: Español, English, Português, Français, Italiano y Deutsch, con traducciones completas. Hasta
  que eliges uno, usa el del teléfono (o español).
- **Historial en Ajustes**: cuántos cálculos hay guardados y «Borrar historial» (pide confirmar). Y un acceso al Modo MCP.
- 55 pruebas (cable ideal, factor de potencia, resistencia para LED, E24, buscador, idiomas, tema, MCP y capturas, una en
  alemán).
- APK: 1,79 MB → 1,91 MB (cuatro idiomas nuevos y las pantallas nuevas).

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
