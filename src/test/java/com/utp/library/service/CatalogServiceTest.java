package com.utp.library.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import com.utp.library.model.Book;
import com.utp.library.model.Categoria;
import com.utp.library.model.EjemplarEstado;
import com.utp.library.model.Libro;
import com.utp.library.repository.CategoriaRepository;
import com.utp.library.repository.EjemplarRepository;
import com.utp.library.repository.LibroRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private LibroRepository libroRepository;

    @Mock
    private EjemplarRepository ejemplarRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    void getBooksMapsBookFieldsAndAvailability() {
        Libro libro = libro("B-001", "Ingeniería de Software", "Ian Sommerville", "Programación", 2021);
        when(libroRepository.findAll(any(Sort.class))).thenReturn(List.of(libro));
        when(ejemplarRepository.countByLibroIdAndEstado(isNull(), eq(EjemplarEstado.DISPONIBLE)))
                .thenReturn(2L);

        List<Book> books = catalogService.getBooks();

        assertEquals(1, books.size());
        Book book = books.get(0);
        assertEquals("B-001", book.getId());
        assertEquals("Ingeniería de Software", book.getTitle());
        assertEquals("Ian Sommerville", book.getAuthor());
        assertEquals("Programación", book.getCategory());
        assertEquals(2021, book.getYear());
        assertEquals("978-0000000001", book.getIsbn());
        assertTrue(book.isAvailable());
    }

    @Test
    void getBooksMarksBookAsUnavailableWhenNoCopiesAreAvailable() {
        Libro libro = libro("B-002", "Bases de Datos", "Carlos Coronel", "Bases de Datos", 2019);
        when(libroRepository.findAll(any(Sort.class))).thenReturn(List.of(libro));
        when(ejemplarRepository.countByLibroIdAndEstado(isNull(), eq(EjemplarEstado.DISPONIBLE)))
                .thenReturn(0L);

        List<Book> books = catalogService.getBooks();

        assertEquals(1, books.size());
        assertFalse(books.get(0).isAvailable());
    }

    @Test
    void getCategoriesReturnsNamesSortedByRepository() {
        when(categoriaRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(new Categoria("Programación"), new Categoria("Redes")));

        List<String> categories = catalogService.getCategories();

        assertEquals(List.of("Programación", "Redes"), categories);
    }

    private Libro libro(String codigo, String titulo, String autor, String categoria, int anio) {
        return new Libro(codigo, titulo, autor, "978-0000000001", anio, new Categoria(categoria));
    }
}
