package com.utp.library.controller;

import com.utp.library.model.Book;
import com.utp.library.model.Sede;
import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.CatalogService;
import com.utp.library.service.ComprobanteService;
import com.utp.library.service.SolicitudService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SolicitudController {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CatalogService catalogService;
    private final SolicitudService solicitudService;
    private final ComprobanteService comprobanteService;
    private final UsuarioRepository usuarioRepository;

    public SolicitudController(CatalogService catalogService, SolicitudService solicitudService,
                               ComprobanteService comprobanteService, UsuarioRepository usuarioRepository) {
        this.catalogService = catalogService;
        this.solicitudService = solicitudService;
        this.comprobanteService = comprobanteService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/catalog/{codigo}")
    public String detalleLibro(@PathVariable String codigo, Authentication authentication, Model model) {
        Usuario usuario = usuarioActual(authentication);
        Book book;
        try {
            book = catalogService.getBook(codigo);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado");
        }

        boolean esAdmin = usuario.getTipo() == UsuarioTipo.ADMIN;
        Optional<Solicitud> existente = solicitudService.buscarPendiente(usuario, codigo);
        int diasPrestamo = solicitudService.diasPrestamo(usuario.getTipo());
        LocalDate hoy = LocalDate.now();
        boolean puedeSolicitar = !esAdmin && book.isAvailable() && existente.isEmpty();

        model.addAttribute("book", book);
        model.addAttribute("esAdmin", esAdmin);
        model.addAttribute("disponible", book.isAvailable());
        model.addAttribute("puedeSolicitar", puedeSolicitar);
        model.addAttribute("solicitudExistente", existente.orElse(null));
        model.addAttribute("diasPrestamo", diasPrestamo);
        model.addAttribute("fechaDevolucionSugerida", diasPrestamo > 0 ? hoy.plusDays(diasPrestamo) : null);
        model.addAttribute("fechaDevolucionTexto",
                diasPrestamo > 0 ? hoy.plusDays(diasPrestamo).format(FORMATO_FECHA) : "—");
        model.addAttribute("hoy", hoy);
        model.addAttribute(
                "fechaMaxima", hoy.plusDays(solicitudService.getDiasMaximosAnticipacion()));
        model.addAttribute("diasMaximosAnticipacion", solicitudService.getDiasMaximosAnticipacion());
        model.addAttribute("sedes", Sede.values());
        model.addAttribute("activePage", "catalog");
        return "solicitud-detalle";
    }

    @PreAuthorize("hasAnyRole('ALUMNO','DOCENTE')")
    @PostMapping("/solicitudes")
    public String crearSolicitud(@RequestParam String libroCodigo,
                                 @RequestParam(required = false) String fechaRecogida,
                                 @RequestParam(required = false) String horaRecogida,
                                 @RequestParam(required = false) String sede,
                                 @RequestParam(required = false) String telefono,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioActual(authentication);
        try {
            Solicitud solicitud = solicitudService.crear(usuario, libroCodigo,
                    fechaRecogida, horaRecogida, sede, telefono);
            return "redirect:/solicitudes/" + solicitud.getCodigo();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/catalog/" + libroCodigo;
        }
    }

    @GetMapping("/solicitudes/{codigo}")
    public String confirmacion(@PathVariable String codigo, Authentication authentication, Model model) {
        Solicitud solicitud;
        try {
            solicitud = solicitudService.buscar(codigo);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada");
        }

        boolean esAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean esPropietario = solicitud.getUsuario().getCorreo().equals(authentication.getName());
        if (!esAdmin && !esPropietario) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver esta solicitud");
        }

        model.addAttribute("solicitud", solicitud);
        model.addAttribute("sedeTexto",
                solicitud.getSede() != null ? solicitud.getSede().getNombre() : "Por confirmar");
        model.addAttribute("fechaRecogidaTexto",
                solicitud.getFechaRecogida() != null
                        ? solicitud.getFechaRecogida().format(FORMATO_FECHA_HORA)
                        : "Por confirmar");
        model.addAttribute("fechaDevolucionTexto",
                solicitud.getFechaDevolucionEstimada() != null
                        ? solicitud.getFechaDevolucionEstimada().format(FORMATO_FECHA)
                        : "Por confirmar");
        model.addAttribute("activePage", "catalog");
        return "solicitud-confirmacion";
    }

    /**
     * Genera y devuelve el comprobante (boleta) en PDF de la reserva,
     * con los datos de contacto, el libro, la sede y el horario de recogida.
     */
    @GetMapping("/solicitudes/{codigo}/comprobante")
    public ResponseEntity<byte[]> comprobante(@PathVariable String codigo, Authentication authentication) {
        Solicitud solicitud;
        try {
            solicitud = solicitudService.buscar(codigo);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada");
        }

        Usuario usuario = usuarioActual(authentication);
        boolean esAdmin = usuario.getTipo() == UsuarioTipo.ADMIN;
        boolean esPropietario = solicitud.getUsuario().getId().equals(usuario.getId());
        if (!esAdmin && !esPropietario) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes ver esta solicitud");
        }

        byte[] pdf = comprobanteService.generar(solicitud);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"comprobante-" + codigo + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/perfil")
    public String perfil(Authentication authentication, Model model) {
        Usuario usuario = usuarioActual(authentication);
        model.addAttribute("usuario", usuario);
        model.addAttribute("solicitudes", buildSolicitudesPerfil(solicitudService.solicitudesDe(usuario)));
        model.addAttribute("activePage", "perfil");
        return "perfil";
    }

    @PreAuthorize("hasAnyRole('ALUMNO','DOCENTE')")
    @PostMapping("/solicitudes/{codigo}/cancelar")
    public String cancelarSolicitud(@PathVariable String codigo, Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioActual(authentication);
        try {
            solicitudService.cancelar(usuario, codigo);
            redirectAttributes.addFlashAttribute("exito",
                    "La solicitud " + codigo + " fue cancelada correctamente.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/perfil#solicitudes";
    }

    private List<SolicitudPerfil> buildSolicitudesPerfil(List<Solicitud> solicitudes) {
        List<SolicitudPerfil> resultado = new ArrayList<>();
        for (Solicitud solicitud : solicitudes) {
            resultado.add(new SolicitudPerfil(
                    solicitud.getCodigo(),
                    solicitud.getEjemplar().getLibro().getTitulo(),
                    solicitud.getEjemplar().getLibro().getAutor(),
                    solicitud.getSede() != null ? solicitud.getSede().getNombre() : "Por confirmar",
                    solicitud.getFechaRecogida() != null
                            ? solicitud.getFechaRecogida().format(FORMATO_FECHA_HORA) : "Por confirmar",
                    solicitud.getFechaDevolucionEstimada() != null
                            ? solicitud.getFechaDevolucionEstimada().format(FORMATO_FECHA) : "Por confirmar",
                    solicitud.getEstado(),
                    estadoTexto(solicitud.getEstado()),
                    estadoClase(solicitud.getEstado()),
                    solicitud.getEstado() == SolicitudEstado.PENDIENTE));
        }
        return resultado;
    }

    private String estadoTexto(SolicitudEstado estado) {
        return switch (estado) {
            case PENDIENTE -> "Pendiente";
            case APROBADA -> "Aprobada";
            case CANCELADA -> "Cancelada";
            case ENTREGADA -> "Entregada";
        };
    }

    private String estadoClase(SolicitudEstado estado) {
        return switch (estado) {
            case PENDIENTE -> "text-bg-warning";
            case APROBADA -> "text-bg-success";
            case CANCELADA -> "text-bg-secondary";
            case ENTREGADA -> "text-bg-info";
        };
    }

    private Usuario usuarioActual(Authentication authentication) {
        return usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado"));
    }

    public static class SolicitudPerfil {
        private final String codigo;
        private final String libro;
        private final String autor;
        private final String sede;
        private final String fechaRecogida;
        private final String fechaDevolucion;
        private final SolicitudEstado estado;
        private final String estadoTexto;
        private final String estadoClase;
        private final boolean cancelable;

        public SolicitudPerfil(String codigo, String libro, String autor, String sede,
                               String fechaRecogida, String fechaDevolucion,
                               SolicitudEstado estado, String estadoTexto, String estadoClase,
                               boolean cancelable) {
            this.codigo = codigo;
            this.libro = libro;
            this.autor = autor;
            this.sede = sede;
            this.fechaRecogida = fechaRecogida;
            this.fechaDevolucion = fechaDevolucion;
            this.estado = estado;
            this.estadoTexto = estadoTexto;
            this.estadoClase = estadoClase;
            this.cancelable = cancelable;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getLibro() {
            return libro;
        }

        public String getAutor() {
            return autor;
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

        public boolean isCancelable() {
            return cancelable;
        }
    }
}
