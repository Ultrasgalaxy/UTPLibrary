package com.utp.library.controller;

import com.utp.library.model.Book;
import com.utp.library.model.Sede;
import com.utp.library.model.Solicitud;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.CatalogService;
import com.utp.library.service.SolicitudService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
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
    private final UsuarioRepository usuarioRepository;

    public SolicitudController(CatalogService catalogService, SolicitudService solicitudService,
                               UsuarioRepository usuarioRepository) {
        this.catalogService = catalogService;
        this.solicitudService = solicitudService;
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
        model.addAttribute("horarios", puedeSolicitar ? solicitudService.horariosDisponibles(hoy) : List.of());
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
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioActual(authentication);
        try {
            Solicitud solicitud = solicitudService.crear(usuario, libroCodigo,
                    fechaRecogida, horaRecogida, sede);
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

    private Usuario usuarioActual(Authentication authentication) {
        return usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no autenticado"));
    }
}
