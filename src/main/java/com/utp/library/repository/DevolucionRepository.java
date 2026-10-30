package com.utp.library.repository;

import com.utp.library.model.Devolucion;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DevolucionRepository extends JpaRepository<Devolucion, Long> {

    long countByFechaDevolucionBetween(LocalDateTime inicio, LocalDateTime fin);
}