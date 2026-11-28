# Guion — Reserva de libros y generación del comprobante (UTP Library)

**Duración estimada: 2 a 3 minutos**

---

## 1. Introducción (10 s)

"Bienvenidos a **UTP Library**, el sistema de préstamos de la Universidad Tecnológica del Perú.
Todo comienza en el **catálogo**: el usuario busca un libro y hace clic en él para entrar a la
página de solicitud de préstamo."

---

## 2. El flujo de reserva (60 s)

1. **Elegir la sede (Paso 1).**
   "El usuario selecciona la sede de recogida. Al elegirla, el casillero se mantiene visible para
   que pueda cambiar de sede cuando quiera. Cada sede muestra su **horario oficial de atención**,
   tomado del horario real de la Biblioteca UTP."

2. **Elegir fecha y hora (Paso 2).**
   "Inmediatamente aparecen solo las fechas y horas disponibles de **esa** sede elegida. El sistema
   respeta el horario de atención del campus: máximo **7 días de anticipación**, al menos
   **15 minutos de anticipación**, y espacios cada **30 minutos**. Si el usuario cambia de sede,
   fechas y horas se recalculan solas."

3. **Datos de contacto (Paso 3).**
   "El estudiante ingresa su **teléfono de contacto**. Recién cuando hay horario válido y teléfono
   correcto, se habilita el botón **'Confirmar reserva'**."

4. **Confirmación en ventana emergente.**
   "Al pulsar el botón aparece una ventana que pregunta: **¿Deseas confirmar la reserva?** con tres
   opciones: *Cancelar*, *Descargar comprobante* o *Sí, confirmar reserva*. Nada se envía hasta que
   el usuario lo decide."

5. **Se registra la reserva.**
   "Al confirmar, se crea la solicitud con estado **PENDIENTE** y, en la base de datos, el ejemplar
   pasa a estado **RESERVADO**. Luego el sistema lleva a la página de confirmación con el detalle:
   libro, sede, fecha y hora de recogida y fecha de devolución estimada — **14 días para
   estudiantes** y **21 días para docentes**."

6. **Seguimiento y cancelación.**
   "Desde **'Mis solicitudes'** en su perfil, el estudiante puede monitorear el estado y, si lo
   desea, **cancelar** la reserva: el ejemplar se libera y vuelve a **DISPONIBLE**."

---

## 3. El comprobante PDF (45 s)

"En la página de confirmación hay una sección **'Comprobante de reserva'** con el botón
**'Descargar comprobante (PDF)'**. La descarga **no se dispara sola**: el usuario la inicia cuando
quiera.

Al hacer clic, el navegador pide el comprobante al servidor y lo recibe como archivo
`comprobante-S-XXXX.pdf`. El documento incluye, de arriba a abajo:

- el **logotipo de la Universidad Tecnológica del Perú** y el título del comprobante,
- el **código de solicitud** y la fecha de reserva,
- **datos del solicitante** (nombre, código, correo y teléfono de contacto),
- **datos del libro** (título, autor, ISBN y año),
- **la reserva de recogida** (sede, fecha y hora, y devolución estimada),
- y una nota final con los plazos de préstamo.

Además, solo puede descargarlo el **dueño de la solicitud** o un **administrador**."

---

## 4. El código, muy por encimar (20 s)

- **`SolicitudService.crear(...)`** — crea la solicitud en la BD y marca el ejemplar como
  `RESERVADO` (y al cancelar, lo devuelve a `DISPONIBLE`).
- **`SolicitudController`** — recibe el formulario de reserva y expone el endpoint
  `/solicitudes/{codigo}/comprobante`.
- **`ComprobanteService.generar(...)`** — arma el PDF con **Apache PDFBox**: logotipo, títulos y
  las secciones de datos, y lo devuelve en bytes.
- Los plazos (14/21 días, 7 días de anticipación) son configurables en
  **`application.properties`**.

"Cierro diciendo que el flujo completo es: **libro → sede → horario de esa sede → datos de
contacto → confirmación → comprobante PDF** listo para descargar."
