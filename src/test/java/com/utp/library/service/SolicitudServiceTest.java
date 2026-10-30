package com.utp.library.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.utp.library.model.Categoria;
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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    private static final int DIAS_ALUMNO = 14;
    private static final int DIAS_DOCENTE = 21;
    private static final int DIAS_ANTICIPACION = 7;

    @Mock
    private LibroRepository libroRepository;

    @Mock
    private EjemplarRepository ejemplarRepository;

    @Mock
    private SolicitudRepository solicitudRepository;

    private SolicitudService solicitudService;

    @BeforeEach
    void setUp() {
        solicitudService = new SolicitudService(libroRepository, ejemplarRepository, solicitudRepository,
                DIAS_ALUMNO, DIAS_DOCENTE, DIAS_ANTICIPACION);
    }

    @Test
    void studentLoanLastsFourteenDaysAndStoresPickupData() {
        Usuario alumno = usuario(UsuarioTipo.ALUMNO);
        Libro libro = libro();
        Ejemplar ejemplar = new Ejemplar("B-001-1", libro, EjemplarEstado.DISPONIBLE);
        LocalDate fecha = proximoDiaHabil();

        when(libroRepository.findByCodigo("B-001")).thenReturn(Optional.of(libro));
        when(solicitudRepository.findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(any(), eq("B-001"), any()))
                .thenReturn(Optional.empty());
        when(ejemplarRepository.findFirstByLibroIdAndEstado(isNull(), eq(EjemplarEstado.DISPONIBLE)))
                .thenReturn(Optional.of(ejemplar));
        when(solicitudRepository.count()).thenReturn(0L);
        when(solicitudRepository.existsByCodigo(anyString())).thenReturn(false);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Solicitud solicitud = solicitudService.crear(alumno, "B-001", fecha.toString(), "10:00", "LIMA_NORTE");

        assertEquals(SolicitudEstado.PENDIENTE, solicitud.getEstado());
        assertEquals(Sede.LIMA_NORTE, solicitud.getSede());
        assertEquals(fecha.atTime(10, 0), solicitud.getFechaRecogida());
        assertEquals(fecha.plusDays(DIAS_ALUMNO), solicitud.getFechaDevolucionEstimada());
        assertTrue(solicitud.getCodigo().startsWith("S-"));
    }

    @Test
    void teacherLoanLastsTwentyOneDays() {
        Usuario docente = usuario(UsuarioTipo.DOCENTE);
        Libro libro = libro();
        Ejemplar ejemplar = new Ejemplar("B-001-1", libro, EjemplarEstado.DISPONIBLE);
        LocalDate fecha = proximoDiaHabil();

        when(libroRepository.findByCodigo("B-001")).thenReturn(Optional.of(libro));
        when(solicitudRepository.findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(any(), eq("B-001"), any()))
                .thenReturn(Optional.empty());
        when(ejemplarRepository.findFirstByLibroIdAndEstado(isNull(), eq(EjemplarEstado.DISPONIBLE)))
                .thenReturn(Optional.of(ejemplar));
        when(solicitudRepository.count()).thenReturn(4L);
        when(solicitudRepository.existsByCodigo(anyString())).thenReturn(false);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Solicitud solicitud = solicitudService.crear(docente, "B-001", fecha.toString(), "10:00", "AREQUIPA");

        assertEquals(fecha.plusDays(DIAS_DOCENTE), solicitud.getFechaDevolucionEstimada());
        assertEquals(Sede.AREQUIPA, solicitud.getSede());
    }

    @Test
    void adminCannotRequestLoans() {
        Usuario admin = usuario(UsuarioTipo.ADMIN);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear(admin, "B-001", proximoDiaHabil().toString(), "10:00", "LIMA_NORTE"));

        assertTrue(error.getMessage().contains("administrador"));
        verify(solicitudRepository, never()).save(any(Solicitud.class));
    }

    @Test
    void rejectsPickupTimeAlreadyPassed() {
        LocalDate hoy = LocalDate.now();
        assumeTrue(hoy.getDayOfWeek() != DayOfWeek.SUNDAY);
        LocalTime inicio = hoy.getDayOfWeek() == DayOfWeek.SATURDAY ? LocalTime.of(9, 0) : LocalTime.of(8, 0);
        assumeTrue(LocalTime.now().isAfter(inicio.plusMinutes(30)));

        Usuario alumno = usuario(UsuarioTipo.ALUMNO);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear(alumno, "B-001", hoy.toString(), inicio.toString(), "LIMA_NORTE"));

        assertTrue(error.getMessage().contains("ya pasó"));
        verify(solicitudRepository, never()).save(any(Solicitud.class));
    }

    @Test
    void rejectsDuplicateActiveRequest() {
        Usuario alumno = usuario(UsuarioTipo.ALUMNO);
        Libro libro = libro();
        Solicitud existente = new Solicitud("S-1001", alumno, null, LocalDateTime.now(), SolicitudEstado.PENDIENTE);

        when(libroRepository.findByCodigo("B-001")).thenReturn(Optional.of(libro));
        when(solicitudRepository.findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(any(), eq("B-001"), any()))
                .thenReturn(Optional.of(existente));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear(alumno, "B-001", proximoDiaHabil().toString(), "10:00", "LIMA_NORTE"));

        assertTrue(error.getMessage().contains("Ya tienes una solicitud"));
        verify(solicitudRepository, never()).save(any(Solicitud.class));
    }

    @Test
    void rejectsRequestWhenNoCopyIsAvailable() {
        Usuario alumno = usuario(UsuarioTipo.ALUMNO);
        Libro libro = libro();

        when(libroRepository.findByCodigo("B-001")).thenReturn(Optional.of(libro));
        when(solicitudRepository.findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(any(), eq("B-001"), any()))
                .thenReturn(Optional.empty());
        when(ejemplarRepository.findFirstByLibroIdAndEstado(isNull(), eq(EjemplarEstado.DISPONIBLE)))
                .thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> solicitudService.crear(alumno, "B-001", proximoDiaHabil().toString(), "10:00", "LIMA_NORTE"));

        assertTrue(error.getMessage().contains("No hay ejemplares disponibles"));
    }

    @Test
    void scheduleIsClosedOnSundayAndShorterOnSaturday() {
        LocalDate domingo = proximoDia(DayOfWeek.SUNDAY);
        LocalDate sabado = proximoDia(DayOfWeek.SATURDAY);

        assertFalse(solicitudService.esDiaDeAtencion(domingo));
        assertTrue(solicitudService.horariosDisponibles(domingo).isEmpty());
        assertEquals(LocalTime.of(9, 0), solicitudService.inicioAtencion(sabado));
        assertEquals(LocalTime.of(13, 0), solicitudService.finAtencion(sabado));
    }

    @Test
    void studentAndTeacherPeriodsDifferByRole() {
        assertEquals(DIAS_ALUMNO, solicitudService.diasPrestamo(UsuarioTipo.ALUMNO));
        assertEquals(DIAS_DOCENTE, solicitudService.diasPrestamo(UsuarioTipo.DOCENTE));
        assertEquals(0, solicitudService.diasPrestamo(UsuarioTipo.ADMIN));
        assertEquals(DIAS_ANTICIPACION, solicitudService.getDiasMaximosAnticipacion());
    }

    private Usuario usuario(UsuarioTipo tipo) {
        return new Usuario("U-001", "Usuario de prueba", "usuario@utp.edu.pe", "secreto", tipo);
    }

    private Libro libro() {
        return new Libro("B-001", "Ingeniería de Software", "Ian Sommerville",
                "9780135183957", 2021, new Categoria("Ingeniería de Software"));
    }

    private LocalDate proximoDiaHabil() {
        LocalDate fecha = LocalDate.now().plusDays(1);
        while (fecha.getDayOfWeek() == DayOfWeek.SUNDAY) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }

    private LocalDate proximoDia(DayOfWeek dia) {
        LocalDate fecha = LocalDate.now().plusDays(1);
        while (fecha.getDayOfWeek() != dia) {
            fecha = fecha.plusDays(1);
        }
        return fecha;
    }
}
