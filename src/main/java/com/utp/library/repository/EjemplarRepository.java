package com.utp.library.repository;

import com.utp.library.model.Ejemplar;
import com.utp.library.model.EjemplarEstado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EjemplarRepository extends JpaRepository<Ejemplar, Long> {

    long countByLibroIdAndEstado(Long libroId, EjemplarEstado estado);

    List<Ejemplar> findByLibroId(Long libroId);
}