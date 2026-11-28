package com.utp.library.service;

import com.utp.library.model.Categoria;
import com.utp.library.model.Devolucion;
import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.model.Prestamo;
import com.utp.library.model.PrestamoEstado;
import com.utp.library.model.Sede;
import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import com.utp.library.repository.CategoriaRepository;
import com.utp.library.repository.DevolucionRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import com.utp.library.repository.PrestamoRepository;
import com.utp.library.repository.SolicitudRepository;
import com.utp.library.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final CategoriaRepository categoriaRepository;
    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final UsuarioRepository usuarioRepository;
    private final SolicitudRepository solicitudRepository;
    private final PrestamoRepository prestamoRepository;
    private final DevolucionRepository devolucionRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(CategoriaRepository categoriaRepository, LibroRepository libroRepository,
                      EjemplarRepository ejemplarRepository, UsuarioRepository usuarioRepository,
                      SolicitudRepository solicitudRepository, PrestamoRepository prestamoRepository,
                      DevolucionRepository devolucionRepository, PasswordEncoder passwordEncoder) {
        this.categoriaRepository = categoriaRepository;
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.usuarioRepository = usuarioRepository;
        this.solicitudRepository = solicitudRepository;
        this.prestamoRepository = prestamoRepository;
        this.devolucionRepository = devolucionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (libroRepository.count() > 0 || usuarioRepository.count() > 0) {
            return;
        }
        Map<String, Categoria> categorias = seedCategorias();
        List<Libro> libros = seedLibros(categorias);
        List<Ejemplar> ejemplares = seedEjemplares(libros);
        List<Usuario> usuarios = seedUsuarios();
        List<Solicitud> solicitudes = seedSolicitudes(usuarios, ejemplares);
        seedPrestamos(libros, usuarios, solicitudes);
    }

    private Map<String, Categoria> seedCategorias() {
        Map<String, Categoria> categorias = new LinkedHashMap<>();
        for (String nombre : List.of("Programación", "Bases de Datos", "Redes", "Ingeniería de Software",
                "Arquitectura de Software", "Matemáticas", "Seguridad", "Gestión de Proyectos",
                "Inteligencia Artificial", "Investigación", "Negocios y Finanzas", "Ciencias Básicas")) {
            categorias.put(nombre, categoriaRepository.save(new Categoria(nombre)));
        }
        return categorias;
    }

    private List<Libro> seedLibros(Map<String, Categoria> categorias) {
        List<Libro> libros = List.of(
                new Libro("B-001", "Introducción a la Ingeniería de Software", "Ian Sommerville",
                        "9780135183957", 2021, categorias.get("Ingeniería de Software")),
                new Libro("B-002", "Estructuras de Datos y Algoritmos en Java", "Michael T. Goodrich",
                        "9780134855684", 2020, categorias.get("Programación")),
                new Libro("B-003", "Sistemas de Bases de Datos: Diseño e Implementación", "Carlos Coronel",
                        "9780357030343", 2019, categorias.get("Bases de Datos")),
                new Libro("B-004", "Redes de Computadoras: Un Enfoque Descendente", "James F. Kurose",
                        "9780136681557", 2021, categorias.get("Redes")),
                new Libro("B-005", "Fundamentos de Ingeniería de Requisitos", "Klaus Pohl",
                        "9783642125775", 2018, categorias.get("Ingeniería de Software")),
                new Libro("B-006", "Patrones de Diseño: Elementos de Software Reutilizables", "Erich Gamma",
                        "9780201633610", 1995, categorias.get("Arquitectura de Software")),
                new Libro("B-007", "Cálculo: Trascendentes Tempranas", "James Stewart",
                        "9781305266632", 2016, categorias.get("Matemáticas")),
                new Libro("B-008", "Probabilidad y Estadística para Ingeniería", "Ronald E. Walpole",
                        "9780134115856", 2016, categorias.get("Matemáticas")),
                new Libro("B-009", "Seguridad Informática: Principios y Práctica", "William Stallings",
                        "9780134796390", 2019, categorias.get("Seguridad")),
                new Libro("B-010", "Arquitectura de Software para la Nube", "Michael J. Kavis",
                        "9781492056421", 2019, categorias.get("Arquitectura de Software")),
                new Libro("B-011", "Ingeniería de Requerimientos", "Roberto Canales Mora",
                        "9781456231442", 2018, categorias.get("Ingeniería de Software")),
                new Libro("B-012", "Scrum: El Arte de Hacer el Doble de Trabajo en la Mitad de Tiempo", "Jeff Sutherland",
                        "9788492921231", 2020, categorias.get("Gestión de Proyectos")),
                new Libro("B-013", "Inteligencia Artificial: Un Enfoque Moderno", "Stuart Russell y Peter Norvig",
                        "9780134610993", 2020, categorias.get("Inteligencia Artificial")),
                new Libro("B-014", "Deep Learning", "Ian Goodfellow, Yoshua Bengio y Aaron Courville",
                        "9780262035613", 2016, categorias.get("Inteligencia Artificial")),
                new Libro("B-015", "Metodología de la Investigación Científica", "Hernández Sampieri",
                        "9781456260965", 2018, categorias.get("Investigación")),
                new Libro("B-016", "Administración: Una Perspectiva Global y Empresarial", "Harold Koontz",
                        "9781456264031", 2020, categorias.get("Negocios y Finanzas")),
                new Libro("B-017", "Física Universitaria con Física Moderna", "Hugh D. Young y Roger A. Freedman",
                        "9786073250917", 2020, categorias.get("Ciencias Básicas")),
                new Libro("B-018", "Química la Ciencia Central", "Theodore L. Brown",
                        "9786073248310", 2018, categorias.get("Ciencias Básicas")),
                new Libro("B-019", "Clean Code: Código Limpio", "Robert C. Martin",
                        "9780132350884", 2008, categorias.get("Programación")),
                new Libro("B-020", "Diseño de Sistemas de Software Concurrente y en la Nube", "Mark Richards",
                        "9781492043454", 2020, categorias.get("Arquitectura de Software")));
        List<Libro> guardados = new ArrayList<>();
        for (Libro libro : libros) {
            guardados.add(libroRepository.save(libro));
        }
        return guardados;
    }

    private List<Ejemplar> seedEjemplares(List<Libro> libros) {
        List<Ejemplar> ejemplares = new ArrayList<>();
        List<String> noDisponibles = List.of("B-003", "B-006", "B-010");
        for (Libro libro : libros) {
            boolean disponible = !noDisponibles.contains(libro.getCodigo());
            for (int i = 1; i <= 2; i++) {
                EjemplarEstado estado = disponible ? EjemplarEstado.DISPONIBLE : EjemplarEstado.PRESTADO;
                ejemplares.add(ejemplarRepository.save(
                        new Ejemplar(libro.getCodigo() + "-" + i, libro, estado)));
            }
        }
        return ejemplares;
    }

    private List<Usuario> seedUsuarios() {
        List<Usuario> usuarios = new ArrayList<>();
        addUsuario(usuarios, "U-001", "María Pérez", "alumno12345", "alumno123", UsuarioTipo.ALUMNO);
        addUsuario(usuarios, "U-002", "Dr. Luis Mendoza", "docente12345", "docente123", UsuarioTipo.DOCENTE);
        addUsuario(usuarios, "U-003", "Rosa Huamán", "administrador12345", "admin123", UsuarioTipo.ADMIN);
        return usuarios;
    }

    private void addUsuario(List<Usuario> usuarios, String codigo, String nombre, String correo, String contrasena,
                            UsuarioTipo tipo) {
        usuarios.add(usuarioRepository.save(
                new Usuario(codigo, nombre, correo, passwordEncoder.encode(contrasena), tipo)));
    }

    private List<Solicitud> seedSolicitudes(List<Usuario> usuarios, List<Ejemplar> ejemplares) {
        List<String> codigos = List.of("S-1001", "S-1002", "S-1003", "S-1004", "S-1005", "S-1006", "S-1007");
        List<Solicitud> solicitudes = new ArrayList<>();
        for (int i = 0; i < codigos.size(); i++) {
            Solicitud solicitud = new Solicitud(codigos.get(i), usuarios.get(i % usuarios.size()),
                    ejemplares.get((i * 3) % ejemplares.size()),
                    LocalDateTime.now().minusDays(codigos.size() - i), SolicitudEstado.PENDIENTE);
            Sede sede = Sede.values()[i % Sede.values().length];
            LocalDate fechaRecogida = LocalDate.now().plusDays((i % 5) + 1);
            while (!sede.atiende(fechaRecogida.getDayOfWeek())) {
                fechaRecogida = fechaRecogida.plusDays(1);
            }
            solicitud.setSede(sede);
            solicitud.setTelefono("987654000" + (i + 1));
            solicitud.setFechaRecogida(fechaRecogida.atTime(
                    sede.horario(fechaRecogida.getDayOfWeek()).apertura().plusHours(1)));
            solicitud.setFechaDevolucionEstimada(fechaRecogida.plusDays(14));
            solicitud.getEjemplar().setEstado(EjemplarEstado.RESERVADO);
            solicitudes.add(solicitudRepository.save(solicitud));
        }
        return solicitudes;
    }

    private void seedPrestamos(List<Libro> libros, List<Usuario> usuarios, List<Solicitud> solicitudes) {
        Prestamo p1 = crearPrestamo("P-1042", libros.get(1), 0, usuarios.get(0),
                LocalDateTime.now().minusDays(2), PrestamoEstado.ACTIVO);
        p1.setSolicitud(solicitudes.get(0));
        prestamoRepository.save(p1);

        Prestamo p2 = crearPrestamo("P-1041", libros.get(4), 0, usuarios.get(1),
                LocalDateTime.now().minusDays(3), PrestamoEstado.ACTIVO);
        p2.setSolicitud(solicitudes.get(1));
        prestamoRepository.save(p2);

        Prestamo p3 = crearPrestamo("P-1040", libros.get(0), 0, usuarios.get(2),
                LocalDateTime.now().minusDays(5), PrestamoEstado.DEVUELTO);
        crearPrestamo("P-1039", libros.get(8), 0, usuarios.get(0),
                LocalDateTime.now().minusDays(6), PrestamoEstado.ACTIVO);
        Prestamo p5 = crearPrestamo("P-1038", libros.get(6), 0, usuarios.get(1),
                LocalDateTime.now().minusDays(8), PrestamoEstado.DEVUELTO);
        crearPrestamo("P-1043", libros.get(3), 0, usuarios.get(2),
                LocalDateTime.now().minusDays(15), PrestamoEstado.ATRASADO);
        devolucionRepository.save(new Devolucion(p3, LocalDateTime.now().minusDays(3)));
        devolucionRepository.save(new Devolucion(p5, LocalDateTime.now().minusDays(4)));
    }

    private Prestamo crearPrestamo(String codigo, Libro libro, int ejemplarIndex, Usuario usuario,
                                   LocalDateTime fechaPrestamo, PrestamoEstado estado) {
        Ejemplar ejemplar = ejemplarRepository.findByLibroId(libro.getId()).get(ejemplarIndex);
        if (estado != PrestamoEstado.DEVUELTO) {
            ejemplar.setEstado(EjemplarEstado.PRESTADO);
            ejemplarRepository.save(ejemplar);
        }
        Prestamo prestamo = new Prestamo(codigo, usuario, ejemplar, fechaPrestamo,
                fechaPrestamo.toLocalDate().plusDays(7));
        prestamo.setEstado(estado);
        if (estado == PrestamoEstado.DEVUELTO) {
            prestamo.setFechaDevolucionReal(fechaPrestamo.plusDays(3).toLocalDate());
        }
        return prestamoRepository.save(prestamo);
    }
}