package com.utp.library.service;

import com.utp.library.model.Book;
import com.utp.library.model.Categoria;
import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.repository.CategoriaRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import com.utp.library.repository.PrestamoRepository;
import com.utp.library.repository.SolicitudRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {

    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final CategoriaRepository categoriaRepository;
    private final SolicitudRepository solicitudRepository;
    private final PrestamoRepository prestamoRepository;

    public CatalogService(LibroRepository libroRepository, EjemplarRepository ejemplarRepository,
                          CategoriaRepository categoriaRepository, SolicitudRepository solicitudRepository,
                          PrestamoRepository prestamoRepository) {
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.categoriaRepository = categoriaRepository;
        this.solicitudRepository = solicitudRepository;
        this.prestamoRepository = prestamoRepository;
    }

    public List<Book> getBooks() {
        return libroRepository.findAll(Sort.by("codigo")).stream()
                .map(this::toBook)
                .toList();
    }

    public Book getBook(String codigo) {
        return toBook(getLibro(codigo));
    }

    public Libro getLibro(String codigo) {
        return libroRepository.findByCodigo(codigo)
                .orElseThrow(() -> new IllegalArgumentException("El libro solicitado no existe."));
    }

    public List<String> getCategories() {
        return categoriaRepository.findAll(Sort.by("nombre")).stream()
                .map(Categoria::getNombre)
                .toList();
    }

    private Book toBook(Libro libro) {
        return new Book(libro.getCodigo(), libro.getTitulo(), libro.getAutor(),
                libro.getCategoria().getNombre(), libro.getAnio(), libro.getIsbn(),
                isAvailable(libro.getId()));
    }

    private boolean isAvailable(Long libroId) {
        return ejemplarRepository.countByLibroIdAndEstado(libroId, EjemplarEstado.DISPONIBLE) > 0;
    }

    @Transactional
    public Libro agregarLibro(String codigo, String titulo, String autor, String isbn, int anio, String nombreCategoria) {
        if (codigo == null || codigo.isBlank() || titulo == null || titulo.isBlank()
                || autor == null || autor.isBlank() || isbn == null || isbn.isBlank()
                || nombreCategoria == null || nombreCategoria.isBlank()) {
            throw new IllegalArgumentException("El código, título, autor, ISBN y categoría son obligatorios.");
        }
        if (anio < 1000 || anio > 2100) {
            throw new IllegalArgumentException("El año del libro debe estar entre 1000 y 2100.");
        }
        String codigoLimpio = codigo.trim();
        if (libroRepository.findByCodigo(codigoLimpio).isPresent()) {
            throw new IllegalArgumentException("Ya existe un libro con el código " + codigoLimpio + ".");
        }
        Categoria categoria = categoriaRepository.findAll().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(nombreCategoria.trim()))
                .findFirst()
                .orElseGet(() -> categoriaRepository.save(new Categoria(nombreCategoria.trim())));
        Libro libro = libroRepository.save(new Libro(codigoLimpio, titulo.trim(), autor.trim(), isbn.trim(), anio, categoria));
        ejemplarRepository.save(new Ejemplar(codigoLimpio + "-1", libro, EjemplarEstado.DISPONIBLE));
        ejemplarRepository.save(new Ejemplar(codigoLimpio + "-2", libro, EjemplarEstado.DISPONIBLE));
        return libro;
    }

    @Transactional
    public void eliminarLibro(String codigo) {
        Libro libro = getLibro(codigo);
        if (solicitudRepository.existsByEjemplarLibroCodigo(libro.getCodigo())
                || prestamoRepository.existsByEjemplarLibroCodigo(libro.getCodigo())) {
            throw new IllegalArgumentException(
                    "No se puede eliminar " + libro.getTitulo() + ": tiene solicitudes o préstamos registrados.");
        }
        ejemplarRepository.deleteAll(ejemplarRepository.findByLibroId(libro.getId()));
        libroRepository.delete(libro);
    }
}