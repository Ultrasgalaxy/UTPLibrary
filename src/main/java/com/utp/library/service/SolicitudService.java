package com.utp.library.service;

import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.model.Sede;
import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import com.utp.library.repository.SolicitudRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SolicitudService {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final int INTERVALO_MINUTOS = 30;
    private static final int MINUTOS_ANTICIPACION = 15;

    private static final List<SolicitudEstado> ESTADOS_ACTIVOS =
            List.of(SolicitudEstado.PENDIENTE, SolicitudEstado.APROBADA);

    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final SolicitudRepository solicitudRepository;
    private final int diasAlumno;
    private final int diasDocente;
    private final int diasMaximosAnticipacion;

    public SolicitudService(LibroRepository libroRepository,
                            EjemplarRepository ejemplarRepository,
                            SolicitudRepository solicitudRepository,
                            @Value("${app.prestamo.dias-alumno:14}") int diasAlumno,
                            @Value("${app.prestamo.dias-docente:21}") int diasDocente,
                            @Value("${app.prestamo.dias-maximos-anticipacion:7}") int diasMaximosAnticipacion) {
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.solicitudRepository = solicitudRepository;
        this.diasAlumno = diasAlumno;
        this.diasDocente = diasDocente;
        this.diasMaximosAnticipacion = diasMaximosAnticipacion;
    }

    /**
     * Registra una solicitud de préstamo pendiente de aprobación.
     * El plazo de devolución se calcula según el rol del solicitante.
     */
    @Transactional
    public Solicitud crear(Usuario usuario, String libroCodigo, String fechaTexto,
                           String horaTexto, String sedeTexto, String telefono) {
        if (usuario.getTipo() == UsuarioTipo.ADMIN) {
            throw new IllegalArgumentException("El administrador no puede solicitar préstamos.");
        }
        if (usuario.getTipo() != UsuarioTipo.ALUMNO && usuario.getTipo() != UsuarioTipo.DOCENTE) {
            throw new IllegalArgumentException("Solo alumnos y docentes pueden solicitar préstamos.");
        }

        if (telefono == null || telefono.isBlank()) {
            throw new IllegalArgumentException("Registra un número de contacto para confirmar la reserva.");
        }

        LocalDate fecha = parsearFecha(fechaTexto);
        LocalTime hora = parsearHora(horaTexto);
        Sede sede = parsearSede(sedeTexto);
        validarFechaHora(fecha, hora, sede);

        Libro libro = libroRepository.findByCodigo(libroCodigo)
                .orElseThrow(() -> new IllegalArgumentException("El libro solicitado no existe."));

        if (buscarPendiente(usuario, libroCodigo).isPresent()) {
            throw new IllegalArgumentException(
                    "Ya tienes una solicitud pendiente o aprobada para este libro.");
        }

        Ejemplar ejemplar = ejemplarRepository
                .findFirstByLibroIdAndEstado(libro.getId(), EjemplarEstado.DISPONIBLE)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No hay ejemplares disponibles de este libro en este momento."));

        LocalDateTime fechaRecogida = LocalDateTime.of(fecha, hora);
        Solicitud solicitud = new Solicitud(generarCodigo(), usuario, ejemplar,
                LocalDateTime.now(), SolicitudEstado.PENDIENTE);
        solicitud.setFechaRecogida(fechaRecogida);
        solicitud.setSede(sede);
        solicitud.setTelefono(telefono);
        solicitud.setFechaDevolucionEstimada(fecha.plusDays(diasPrestamo(usuario.getTipo())));

        // La reserva se confirma al registrar la solicitud: el ejemplar pasa a RESERVADO.
        ejemplar.setEstado(EjemplarEstado.RESERVADO);
        ejemplarRepository.save(ejemplar);

        return solicitudRepository.save(solicitud);
    }

    @Transactional(readOnly = true)
    public Solicitud buscar(String codigo) {
        return solicitudRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La solicitud no existe."));
    }

    @Transactional(readOnly = true)
    public Optional<Solicitud> buscarPendiente(Usuario usuario, String libroCodigo) {
        return solicitudRepository
                .findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(
                        usuario.getId(), libroCodigo, ESTADOS_ACTIVOS);
    }

    public int diasPrestamo(UsuarioTipo tipo) {
        return switch (tipo) {
            case ALUMNO -> diasAlumno;
            case DOCENTE -> diasDocente;
            case ADMIN -> 0;
        };
    }

    public int getDiasMaximosAnticipacion() {
        return diasMaximosAnticipacion;
    }

    /**
     * Horarios de recogida para una sede y fecha. Si es hoy, excluye las horas
     * que ya pasaron o que no alcanzan la anticipación mínima.
     */
    public List<String> horariosDisponibles(Sede sede, LocalDate fecha) {
        if (sede == null || fecha == null || !esDiaDeAtencion(sede, fecha)) {
            return List.of();
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalTime inicio = inicioAtencion(sede, fecha);
        LocalTime ultimoInicio = finAtencion(sede, fecha).minusMinutes(INTERVALO_MINUTOS);
        List<String> horarios = new ArrayList<>();

        for (LocalTime hora = inicio; !hora.isAfter(ultimoInicio); hora = hora.plusMinutes(INTERVALO_MINUTOS)) {
            LocalDateTime recogida = LocalDateTime.of(fecha, hora);
            if (recogida.isAfter(ahora.plusMinutes(MINUTOS_ANTICIPACION))) {
                horarios.add(hora.format(FORMATO_HORA));
            }
        }
        return horarios;
    }

    /**
     * Fechas dentro de la ventana de anticipación en las que la sede tiene
     * al menos un horario de recogida disponible.
     */
    public List<LocalDate> fechasDisponibles(Sede sede) {
        if (sede == null) {
            return List.of();
        }
        LocalDate hoy = LocalDate.now();
        List<LocalDate> fechas = new ArrayList<>();
        for (int i = 0; i <= diasMaximosAnticipacion; i++) {
            LocalDate fecha = hoy.plusDays(i);
            if (!horariosDisponibles(sede, fecha).isEmpty()) {
                fechas.add(fecha);
            }
        }
        return fechas;
    }

    public boolean esDiaDeAtencion(Sede sede, LocalDate fecha) {
        return sede != null && fecha != null && sede.atiende(fecha.getDayOfWeek());
    }

    public LocalTime inicioAtencion(Sede sede, LocalDate fecha) {
        return sede.horario(fecha.getDayOfWeek()).apertura();
    }

    public LocalTime finAtencion(Sede sede, LocalDate fecha) {
        return sede.horario(fecha.getDayOfWeek()).cierre();
    }

    /**
     * Cancela una solicitud pendiente del propio usuario.
     */
    @Transactional
    public Solicitud cancelar(Usuario usuario, String codigo) {
        Solicitud solicitud = buscar(codigo);
        if (!solicitud.getUsuario().getId().equals(usuario.getId())) {
            throw new IllegalArgumentException("No puedes cancelar una solicitud que no te pertenece.");
        }
        if (solicitud.getEstado() != SolicitudEstado.PENDIENTE) {
            throw new IllegalArgumentException("Solo puedes cancelar solicitudes pendientes.");
        }
        solicitud.setEstado(SolicitudEstado.CANCELADA);
        if (solicitud.getEjemplar() != null) {
            solicitud.getEjemplar().setEstado(EjemplarEstado.DISPONIBLE);
            ejemplarRepository.save(solicitud.getEjemplar());
        }
        return solicitudRepository.save(solicitud);
    }

    @Transactional(readOnly = true)
    public List<Solicitud> solicitudesDe(Usuario usuario) {
        return solicitudRepository.findByUsuarioIdOrderByFechaSolicitudDesc(usuario.getId());
    }

    private void validarFechaHora(LocalDate fecha, LocalTime hora, Sede sede) {
        LocalDate hoy = LocalDate.now();

        if (fecha.isBefore(hoy)) {
            throw new IllegalArgumentException("La fecha de recogida no puede ser anterior a hoy.");
        }
        if (fecha.isAfter(hoy.plusDays(diasMaximosAnticipacion))) {
            throw new IllegalArgumentException("Solo puedes solicitar con hasta "
                    + diasMaximosAnticipacion + " días de anticipación.");
        }
        if (!esDiaDeAtencion(sede, fecha)) {
            throw new IllegalArgumentException(
                    "La sede seleccionada no atiende ese día. Elige una fecha disponible.");
        }
        if (hora.isBefore(inicioAtencion(sede, fecha)) || !hora.isBefore(finAtencion(sede, fecha))) {
            throw new IllegalArgumentException("La hora seleccionada está fuera del horario de atención de la sede.");
        }
        if (hora.getMinute() % INTERVALO_MINUTOS != 0 || hora.getSecond() != 0 || hora.getNano() != 0) {
            throw new IllegalArgumentException("Selecciona una hora válida del horario de recogida.");
        }
        LocalDateTime recogida = LocalDateTime.of(fecha, hora);
        if (!recogida.isAfter(LocalDateTime.now().plusMinutes(MINUTOS_ANTICIPACION))) {
            throw new IllegalArgumentException(
                    "La hora de recogida ya pasó. Elige una hora posterior con al menos "
                            + MINUTOS_ANTICIPACION + " minutos de anticipación.");
        }
    }

    private LocalDate parsearFecha(String fechaTexto) {
        if (fechaTexto == null || fechaTexto.isBlank()) {
            throw new IllegalArgumentException("Selecciona una fecha de recogida.");
        }
        try {
            return LocalDate.parse(fechaTexto);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("La fecha de recogida no tiene un formato válido.");
        }
    }

    private LocalTime parsearHora(String horaTexto) {
        if (horaTexto == null || horaTexto.isBlank()) {
            throw new IllegalArgumentException("Selecciona una hora de recogida.");
        }
        try {
            return LocalTime.parse(horaTexto, FORMATO_HORA);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("La hora de recogida no tiene un formato válido.");
        }
    }

    private Sede parsearSede(String sedeTexto) {
        if (sedeTexto == null || sedeTexto.isBlank()) {
            throw new IllegalArgumentException("Selecciona la sede de recogida.");
        }
        try {
            return Sede.valueOf(sedeTexto);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("La sede seleccionada no es válida.");
        }
    }

    private String generarCodigo() {
        long secuencia = solicitudRepository.count() + 1008;
        String codigo;
        do {
            codigo = "S-" + secuencia++;
        } while (solicitudRepository.existsByCodigo(codigo));
        return codigo;
    }
}
