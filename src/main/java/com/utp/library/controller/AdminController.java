package com.utp.library.controller;

import com.utp.library.model.Book;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.model.Prestamo;
import com.utp.library.model.PrestamoEstado;
import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.AccesoRepository;
import com.utp.library.repository.DevolucionRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.PrestamoRepository;
import com.utp.library.repository.SolicitudRepository;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.AdminService;
import com.utp.library.service.CatalogService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final CatalogService catalogService;
    private final AdminService adminService;
    private final UsuarioRepository usuarioRepository;
    private final PrestamoRepository prestamoRepository;
    private final SolicitudRepository solicitudRepository;
    private final DevolucionRepository devolucionRepository;
    private final EjemplarRepository ejemplarRepository;
    private final AccesoRepository accesoRepository;

    public AdminController(CatalogService catalogService, AdminService adminService,
                           UsuarioRepository usuarioRepository, PrestamoRepository prestamoRepository,
                           SolicitudRepository solicitudRepository, DevolucionRepository devolucionRepository,
                           EjemplarRepository ejemplarRepository, AccesoRepository accesoRepository) {
        this.catalogService = catalogService;
        this.adminService = adminService;
        this.usuarioRepository = usuarioRepository;
        this.prestamoRepository = prestamoRepository;
        this.solicitudRepository = solicitudRepository;
        this.devolucionRepository = devolucionRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.accesoRepository = accesoRepository;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = monthStart.plusMonths(1).minusNanos(1);
        List<Book> books = catalogService.getBooks();
        model.addAttribute("totalBooks", books.size());
        model.addAttribute("users", usuarioRepository.count());
        model.addAttribute("allUsers", usuarioRepository.findAll());
        model.addAttribute("activeLoans", prestamoRepository.countByEstadoIn(
                List.of(PrestamoEstado.ACTIVO, PrestamoEstado.ATRASADO)));
        model.addAttribute("pendingRequests", solicitudRepository.countByEstado(SolicitudEstado.PENDIENTE));
        model.addAttribute("loansThisMonth", prestamoRepository.countByFechaPrestamoBetween(monthStart, monthEnd));
        model.addAttribute("returnsThisMonth", devolucionRepository.countByFechaDevolucionBetween(monthStart, monthEnd));
        model.addAttribute("recentLoans", buildRecentLoans(prestamoRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaPrestamo"))));
        model.addAttribute("allLoans", prestamoRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaPrestamo")));
        model.addAttribute("allReturns", devolucionRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaDevolucion")));
        model.addAttribute("allRequests", solicitudRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "fechaSolicitud")));
        model.addAttribute("solicitudesPendientes",
                buildSolicitudes(
                        solicitudRepository.findByEstadoOrderByFechaSolicitudAsc(SolicitudEstado.PENDIENTE)));
        model.addAttribute("solicitudesAprobadas",
                buildSolicitudes(
                        solicitudRepository.findByEstadoOrderByFechaSolicitudAsc(SolicitudEstado.APROBADA)));
        model.addAttribute("solicitudesHistorial",
                buildSolicitudes(historialSolicitudes()));
        model.addAttribute("inventario", buildInventario(books));
        model.addAttribute("usuariosAlumnos", usuarioRepository.countByTipo(UsuarioTipo.ALUMNO));
        model.addAttribute("usuariosDocentes", usuarioRepository.countByTipo(UsuarioTipo.DOCENTE));
        model.addAttribute("usuariosAdmins", usuarioRepository.countByTipo(UsuarioTipo.ADMIN));
        model.addAttribute("accesos", accesoRepository.findTop50ByOrderByMomentoDesc());
        model.addAttribute("books", books);
        model.addAttribute("categories", catalogService.getCategories());
        model.addAttribute("activePage", "admin");
        return "admin";
    }

    private List<Solicitud> historialSolicitudes() {
        return solicitudRepository.findAllByOrderByFechaSolicitudDesc().stream()
                .filter(s -> s.getEstado() != SolicitudEstado.PENDIENTE
                        && s.getEstado() != SolicitudEstado.APROBADA)
                .toList();
    }

    private List<InventarioResumen> buildInventario(List<Book> books) {
        List<InventarioResumen> resumenes = new ArrayList<>();
        for (Book book : books) {
            Libro libro = catalogService.getLibro(book.getId());
            resumenes.add(new InventarioResumen(
                    book.getId(),
                    book.getTitle(),
                    ejemplarRepository.countByLibroId(libro.getId()),
                    ejemplarRepository.countByLibroIdAndEstado(libro.getId(), EjemplarEstado.DISPONIBLE)));
        }
        return resumenes;
    }

    private List<SolicitudResumen> buildSolicitudes(List<Solicitud> solicitudes) {
        DateTimeFormatter fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        DateTimeFormatter fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        List<SolicitudResumen> resumenes = new ArrayList<>();
        for (Solicitud solicitud : solicitudes) {
            resumenes.add(new SolicitudResumen(
                    solicitud.getCodigo(),
                    solicitud.getUsuario().getNombre(),
                    solicitud.getEjemplar().getLibro().getTitulo(),
                    solicitud.getSede() != null ? solicitud.getSede().getNombre() : "Por confirmar",
                    solicitud.getFechaRecogida() != null
                            ? solicitud.getFechaRecogida().format(fechaHora) : "Por confirmar",
                    solicitud.getFechaDevolucionEstimada() != null
                            ? solicitud.getFechaDevolucionEstimada().format(fecha) : "Por confirmar",
                    solicitud.getEstado(),
                    estadoSolicitudTexto(solicitud.getEstado()),
                    estadoSolicitudClase(solicitud.getEstado())));
        }
        return resumenes;
    }

    private String estadoSolicitudTexto(SolicitudEstado estado) {
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case APROBADA -> "Aprobada";
            case CANCELADA -> "Cancelada";
            case ENTREGADA -> "Entregada";
        };
    }

    private String estadoSolicitudClase(SolicitudEstado estado) {
        return switch (estado) {
            case PENDIENTE -> "text-bg-warning";
            case APROBADA -> "text-bg-success";
            case CANCELADA -> "text-bg-secondary";
            case ENTREGADA -> "text-bg-info";
        };
    }

    private Map<String, Object[]> buildRecentLoans(List<Prestamo> prestamos) {
        Map<String, Object[]> loans = new LinkedHashMap<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (Prestamo prestamo : prestamos) {
            loans.put(prestamo.getCodigo(), new Object[]{
                    prestamo.getUsuario().getNombre(),
                    prestamo.getEjemplar().getLibro().getCodigo(),
                    prestamo.getEjemplar().getLibro().getTitulo(),
                    estadoLabel(prestamo.getEstado()),
                    prestamo.getFechaPrestamo().format(formatter)
            });
        }
        return loans;
    }

    @PostMapping("/admin/libros/agregar")
    public String agregarLibro(@RequestParam String codigo,
                               @RequestParam String titulo,
                               @RequestParam String autor,
                               @RequestParam String isbn,
                               @RequestParam int anio,
                               @RequestParam String categoria,
                               RedirectAttributes flash) {
        try {
            catalogService.agregarLibro(codigo, titulo, autor, isbn, anio, categoria);
            flash.addFlashAttribute("adminOk", "Libro agregado correctamente al catálogo.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#books";
    }

    @PostMapping("/admin/libros/eliminar/{codigo}")
    public String eliminarLibro(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            catalogService.eliminarLibro(codigo);
            flash.addFlashAttribute("adminOk", "Libro eliminado del catálogo.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#books";
    }

    @PostMapping("/admin/libros/{codigo}/ejemplares")
    public String agregarEjemplar(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.agregarEjemplar(codigo);
            flash.addFlashAttribute("adminOk", "Ejemplar añadido al libro " + codigo + ".");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#inventory";
    }

    @PostMapping("/admin/libros/{codigo}/ejemplares/eliminar")
    public String eliminarEjemplar(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.eliminarEjemplarDisponible(codigo);
            flash.addFlashAttribute("adminOk", "Ejemplar eliminado del libro " + codigo + ".");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#inventory";
    }

    @PostMapping("/admin/solicitudes/{codigo}/aprobar")
    public String aprobarSolicitud(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.aprobarSolicitud(codigo);
            flash.addFlashAttribute("adminOk", "Solicitud " + codigo + " aprobada.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#solicitudes";
    }

    @PostMapping("/admin/solicitudes/{codigo}/rechazar")
    public String rechazarSolicitud(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.rechazarSolicitud(codigo);
            flash.addFlashAttribute("adminOk", "Solicitud " + codigo + " rechazada. El ejemplar quedó disponible.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#solicitudes";
    }

    @PostMapping("/admin/solicitudes/{codigo}/entregar")
    public String entregarSolicitud(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.entregarSolicitud(codigo);
            flash.addFlashAttribute("adminOk", "Solicitud " + codigo + " entregada. Préstamo registrado.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#solicitudes";
    }

    @PostMapping("/admin/prestamos/{codigo}/devolver")
    public String devolverPrestamo(@PathVariable String codigo, RedirectAttributes flash) {
        try {
            adminService.devolverPrestamo(codigo);
            flash.addFlashAttribute("adminOk", "Préstamo " + codigo + " devuelto. Ejemplar disponible.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#loans";
    }

    @PostMapping("/admin/usuarios/crear")
    public String crearUsuario(@RequestParam String nombre,
                               @RequestParam String usuario,
                               @RequestParam String contrasena,
                               @RequestParam String tipo,
                               RedirectAttributes flash) {
        try {
            String codigo = adminService.crearUsuario(nombre, usuario, contrasena, parseTipo(tipo));
            flash.addFlashAttribute("adminOk", "Perfil " + codigo + " creado correctamente. Ya puede iniciar sesión.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("adminError", ex.getMessage());
        }
        return "redirect:/admin#users";
    }

    private UsuarioTipo parseTipo(String tipo) {
        try {
            return UsuarioTipo.valueOf(tipo);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private String estadoLabel(PrestamoEstado estado) {
        return switch (estado) {
            case ACTIVO, ATRASADO -> "En préstamo";
            case DEVUELTO -> "Devuelto";
        };
    }

    public static class SolicitudResumen {
        private final String codigo;
        private final String usuario;
        private final String libro;
        private final String sede;
        private final String fechaRecogida;
        private final String fechaDevolucion;
        private final SolicitudEstado estado;
        private final String estadoTexto;
        private final String estadoClase;

        public SolicitudResumen(String codigo, String usuario, String libro, String sede,
                                String fechaRecogida, String fechaDevolucion,
                                SolicitudEstado estado, String estadoTexto, String estadoClase) {
            this.codigo = codigo;
            this.usuario = usuario;
            this.libro = libro;
            this.sede = sede;
            this.fechaRecogida = fechaRecogida;
            this.fechaDevolucion = fechaDevolucion;
            this.estado = estado;
            this.estadoTexto = estadoTexto;
            this.estadoClase = estadoClase;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getUsuario() {
            return usuario;
        }

        public String getLibro() {
            return libro;
        }

        public String getSede() {
            return sede;
        }

        public String getFechaRecogida() {
            return fechaRecogida;
        }

        public String getFechaDevolucion() {
            return fechaDevolucion;
        }

        public SolicitudEstado getEstado() {
            return estado;
        }

        public String getEstadoTexto() {
            return estadoTexto;
        }

        public String getEstadoClase() {
            return estadoClase;
        }
    }

    public static class InventarioResumen {
        private final String codigo;
        private final String titulo;
        private final long total;
        private final long disponibles;

        public InventarioResumen(String codigo, String titulo, long total, long disponibles) {
            this.codigo = codigo;
            this.titulo = titulo;
            this.total = total;
            this.disponibles = disponibles;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getTitulo() {
            return titulo;
        }

        public long getTotal() {
            return total;
        }

        public long getDisponibles() {
            return disponibles;
        }
    }
}
