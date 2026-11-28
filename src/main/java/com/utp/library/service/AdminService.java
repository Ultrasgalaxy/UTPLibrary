package com.utp.library.service;

import com.utp.library.model.Devolucion;
import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.model.Prestamo;
import com.utp.library.model.PrestamoEstado;
import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.DevolucionRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import com.utp.library.repository.PrestamoRepository;
import com.utp.library.repository.SolicitudRepository;
import com.utp.library.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final SolicitudRepository solicitudRepository;
    private final EjemplarRepository ejemplarRepository;
    private final PrestamoRepository prestamoRepository;
    private final DevolucionRepository devolucionRepository;
    private final LibroRepository libroRepository;
    private final UsuarioRepository usuarioRepository;
    private final SolicitudService solicitudService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(SolicitudRepository solicitudRepository, EjemplarRepository ejemplarRepository,
                        PrestamoRepository prestamoRepository, DevolucionRepository devolucionRepository,
                        LibroRepository libroRepository, UsuarioRepository usuarioRepository,
                        SolicitudService solicitudService, PasswordEncoder passwordEncoder) {
        this.solicitudRepository = solicitudRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.prestamoRepository = prestamoRepository;
        this.devolucionRepository = devolucionRepository;
        this.libroRepository = libroRepository;
        this.usuarioRepository = usuarioRepository;
        this.solicitudService = solicitudService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String crearUsuario(String nombre, String usuario, String contrasena, UsuarioTipo tipo) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException("El usuario o correo es obligatorio.");
        }
        String credencial = usuario.trim();
        if (credencial.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("El usuario o correo no puede contener espacios.");
        }
        if (usuarioRepository.findByCorreo(credencial).isPresent()) {
            throw new IllegalArgumentException("Ya existe un perfil con ese usuario o correo.");
        }
        if (contrasena == null || contrasena.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Debes elegir un rol para el nuevo perfil.");
        }
        Usuario nuevo = new Usuario(generarCodigoUsuario(), nombre.trim(), credencial,
                passwordEncoder.encode(contrasena), tipo);
        usuarioRepository.save(nuevo);
        return nuevo.getCodigo();
    }

    private String generarCodigoUsuario() {
        long secuencia = usuarioRepository.count() + 1;
        String codigo;
        do {
            codigo = "U-" + String.format("%03d", secuencia++);
        } while (usuarioRepository.existsByCodigo(codigo));
        return codigo;
    }

    @Transactional
    public void aprobarSolicitud(String codigo) {
        Solicitud solicitud = buscarSolicitud(codigo);
        if (solicitud.getEstado() != SolicitudEstado.PENDIENTE) {
            throw new IllegalArgumentException("Solo se pueden aprobar solicitudes pendientes.");
        }
        Ejemplar ejemplar = solicitud.getEjemplar();
        if (ejemplar != null && ejemplar.getEstado() == EjemplarEstado.DISPONIBLE) {
            ejemplar.setEstado(EjemplarEstado.RESERVADO);
            ejemplarRepository.save(ejemplar);
        }
        solicitud.setEstado(SolicitudEstado.APROBADA);
        solicitudRepository.save(solicitud);
    }

    @Transactional
    public void rechazarSolicitud(String codigo) {
        Solicitud solicitud = buscarSolicitud(codigo);
        if (solicitud.getEstado() != SolicitudEstado.PENDIENTE
                && solicitud.getEstado() != SolicitudEstado.APROBADA) {
            throw new IllegalArgumentException("Solo se pueden rechazar solicitudes pendientes o aprobadas.");
        }
        Ejemplar ejemplar = solicitud.getEjemplar();
        if (ejemplar != null && ejemplar.getEstado() == EjemplarEstado.RESERVADO) {
            ejemplar.setEstado(EjemplarEstado.DISPONIBLE);
            ejemplarRepository.save(ejemplar);
        }
        solicitud.setEstado(SolicitudEstado.CANCELADA);
        solicitudRepository.save(solicitud);
    }

    @Transactional
    public void entregarSolicitud(String codigo) {
        Solicitud solicitud = buscarSolicitud(codigo);
        if (solicitud.getEstado() != SolicitudEstado.APROBADA) {
            throw new IllegalArgumentException("Solo se pueden entregar solicitudes aprobadas.");
        }
        if (prestamoRepository.existsBySolicitudId(solicitud.getId())) {
            throw new IllegalArgumentException("Esta solicitud ya tiene un préstamo asociado.");
        }
        Ejemplar ejemplar = solicitud.getEjemplar();
        LocalDateTime ahora = LocalDateTime.now();
        LocalDate fechaPrevista = solicitud.getFechaDevolucionEstimada() != null
                ? solicitud.getFechaDevolucionEstimada()
                : ahora.toLocalDate().plusDays(
                        solicitudService.diasPrestamo(solicitud.getUsuario().getTipo()));
        Prestamo prestamo = new Prestamo(generarCodigoPrestamo(), solicitud.getUsuario(), ejemplar,
                ahora, fechaPrevista);
        prestamo.setEstado(PrestamoEstado.ACTIVO);
        prestamo.setSolicitud(solicitud);
        prestamoRepository.save(prestamo);
        if (ejemplar != null) {
            ejemplar.setEstado(EjemplarEstado.PRESTADO);
            ejemplarRepository.save(ejemplar);
        }
        solicitud.setEstado(SolicitudEstado.ENTREGADA);
        solicitudRepository.save(solicitud);
    }

    @Transactional
    public void devolverPrestamo(String codigo) {
        Prestamo prestamo = prestamoRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException("El préstamo no existe."));
        if (prestamo.getEstado() == PrestamoEstado.DEVUELTO) {
            throw new IllegalArgumentException("Este préstamo ya fue devuelto.");
        }
        prestamo.setEstado(PrestamoEstado.DEVUELTO);
        prestamo.setFechaDevolucionReal(LocalDate.now());
        prestamoRepository.save(prestamo);
        devolucionRepository.save(new Devolucion(prestamo, LocalDateTime.now()));
        Ejemplar ejemplar = prestamo.getEjemplar();
        if (ejemplar != null) {
            ejemplar.setEstado(EjemplarEstado.DISPONIBLE);
            ejemplarRepository.save(ejemplar);
        }
    }

    @Transactional
    public void agregarEjemplar(String codigoLibro) {
        Libro libro = buscarLibro(codigoLibro);
        int siguiente = ejemplarRepository.findByLibroId(libro.getId()).stream()
                .mapToInt(ejemplar -> sufijo(ejemplar.getCodigo(), codigoLibro))
                .max()
                .orElse(0) + 1;
        ejemplarRepository.save(new Ejemplar(codigoLibro + "-" + siguiente, libro, EjemplarEstado.DISPONIBLE));
    }

    @Transactional
    public void eliminarEjemplarDisponible(String codigoLibro) {
        Libro libro = buscarLibro(codigoLibro);
        List<Ejemplar> ejemplares = ejemplarRepository.findByLibroId(libro.getId());
        if (ejemplares.size() <= 1) {
            throw new IllegalArgumentException("El libro debe conservar al menos un ejemplar.");
        }
        Ejemplar candidato = ejemplares.stream()
                .filter(ejemplar -> ejemplar.getEstado() == EjemplarEstado.DISPONIBLE)
                .filter(ejemplar -> !solicitudRepository.existsByEjemplarId(ejemplar.getId())
                        && !prestamoRepository.existsByEjemplarId(ejemplar.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No hay ejemplares libres para eliminar: todos están prestados, reservados o con historial."));
        ejemplarRepository.delete(candidato);
    }

    private Solicitud buscarSolicitud(String codigo) {
        return solicitudRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La solicitud no existe."));
    }

    private Libro buscarLibro(String codigo) {
        return libroRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException("El libro no existe."));
    }

    private int sufijo(String codigoEjemplar, String codigoLibro) {
        try {
            return Integer.parseInt(codigoEjemplar.substring(codigoLibro.length() + 1));
        } catch (RuntimeException ex) {
            return 0;
        }
    }

    private String generarCodigoPrestamo() {
        long secuencia = prestamoRepository.count() + 1044;
        String codigo;
        do {
            codigo = "P-" + secuencia++;
        } while (prestamoRepository.existsByCodigo(codigo));
        return codigo;
    }
}
