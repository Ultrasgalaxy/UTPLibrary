package com.utp.library.controller;

import com.utp.library.model.Book;
import com.utp.library.model.Prestamo;
import com.utp.library.model.PrestamoEstado;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.repository.DevolucionRepository;
import com.utp.library.repository.PrestamoRepository;
import com.utp.library.repository.SolicitudRepository;
import com.utp.library.repository.UsuarioRepository;
import com.utp.library.service.CatalogService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final CatalogService catalogService;
    private final UsuarioRepository usuarioRepository;
    private final PrestamoRepository prestamoRepository;
    private final SolicitudRepository solicitudRepository;
    private final DevolucionRepository devolucionRepository;

    public AdminController(CatalogService catalogService, UsuarioRepository usuarioRepository,
                           PrestamoRepository prestamoRepository, SolicitudRepository solicitudRepository,
                           DevolucionRepository devolucionRepository) {
        this.catalogService = catalogService;
        this.usuarioRepository = usuarioRepository;
        this.prestamoRepository = prestamoRepository;
        this.solicitudRepository = solicitudRepository;
        this.devolucionRepository = devolucionRepository;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = monthStart.plusMonths(1).minusNanos(1);
        List<Book> books = catalogService.getBooks();
        model.addAttribute("totalBooks", books.size());
        model.addAttribute("users", usuarioRepository.count());
        model.addAttribute("activeLoans", prestamoRepository.countByEstadoIn(
                List.of(PrestamoEstado.ACTIVO, PrestamoEstado.ATRASADO)));
        model.addAttribute("pendingRequests", solicitudRepository.countByEstado(SolicitudEstado.PENDIENTE));
        model.addAttribute("loansThisMonth", prestamoRepository.countByFechaPrestamoBetween(monthStart, monthEnd));
        model.addAttribute("returnsThisMonth", devolucionRepository.countByFechaDevolucionBetween(monthStart, monthEnd));
        model.addAttribute("recentLoans", buildRecentLoans(prestamoRepository.findTop5ByOrderByFechaPrestamoDesc()));
        model.addAttribute("books", books);
        model.addAttribute("activePage", "admin");
        return "admin";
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

    private String estadoLabel(PrestamoEstado estado) {
        return switch (estado) {
            case ACTIVO, ATRASADO -> "En préstamo";
            case DEVUELTO -> "Devuelto";
        };
    }
}