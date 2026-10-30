package com.utp.library.service;

import com.utp.library.model.Book;
import com.utp.library.model.Categoria;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.repository.CategoriaRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {

    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final CategoriaRepository categoriaRepository;

    public CatalogService(LibroRepository libroRepository, EjemplarRepository ejemplarRepository,
                          CategoriaRepository categoriaRepository) {
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.categoriaRepository = categoriaRepository;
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
}