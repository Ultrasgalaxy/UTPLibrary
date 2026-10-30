package com.utp.library.repository;

import com.utp.library.model.Prestamo;
import com.utp.library.model.PrestamoEstado;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    long countByEstadoIn(Collection<PrestamoEstado> estados);

    long countByFechaPrestamoBetween(LocalDateTime inicio, LocalDateTime fin);

    List<Prestamo> findTop5ByOrderByFechaPrestamoDesc();
}