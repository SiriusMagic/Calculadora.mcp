# Hoja de ruta de la Calculadora

Lo hecho está en [CHANGELOG.md](CHANGELOG.md). Aquí, lo que falta y lo que no se hará, con el motivo.

## Pendiente
- **Probar 1.0.1 en un teléfono real** (confirmar el borrado del historial, conexión con Arka tras actualizar, mosaico, pantalla de bloqueo, teclado físico, portapapeles, tableta y plegable).
- **Memoria (M+, M−, MR).**
- **Más cifras bajo demanda:** el motor da 34 cifras en + − × ÷ y 15 en funciones; deslizar el resultado para ver más
  cifras sin límite necesitaría aritmética real de precisión arbitraria.
- **Factorial hasta 2²⁰:** hoy el tope es 1000! (2568 cifras), para que ningún cálculo tarde.
- **Avisos de cálculo largo:** no hacen falta mientras el motor tenga topes (factorial, potencias, 3000 caracteres); si se
  sube la precisión, llegarían con ellos.
- **Tirar hacia abajo para actualizar** las tasas (hoy es el chip «Actualizar tasa de cambio»).
- **Conversores bloqueados en vertical en teléfonos:** no se hace por ahora; fijar la orientación añade un aviso de lint
  y los conversores ya funcionan de lado.

## Funciones de fabricante sin alternativa local (clase B)
- **Tema y animaciones de la capa del fabricante:** no procede; Calculadora tiene sus propios temas y acentos.

(Las otras tres de clase B sí tienen alternativa propia: la ventana flotante de esta app, `calc_convert_currency` para
otras apps vía Arka y la calculadora sobre la pantalla de bloqueo que abre el mosaico.)

## No se hará (clase C)
- **Servidor de tasas del fabricante y su configuración remota:** se usa la fuente propia de siempre, una dirección fija.
- **Moneda local por ubicación o IP:** pediría permiso de ubicación o mandar datos a un servidor; se usa el idioma y la
  región del teléfono.
- **Telemetría, identificador de publicidad, cuentas y configuración remota:** contrarios a la privacidad de la app.
