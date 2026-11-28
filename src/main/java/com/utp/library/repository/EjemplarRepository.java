package com.utp.library.repository;

import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EjemplarRepository extends JpaRepository<Ejemplar, Long> {

    long countByLibroId(Long libroId);

    long countByLibroIdAndEstado(Long libroId, EjemplarEstado estado);

    List<Ejemplar> findByLibroId(Long libroId);

    Optional<Ejemplar> findFirstByLibroIdAndEstado(Long libroId, EjemplarEstado estado);
}
