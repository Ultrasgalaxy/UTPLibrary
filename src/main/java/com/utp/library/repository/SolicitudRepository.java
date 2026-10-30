package com.utp.library.repository;

import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    long countByEstado(SolicitudEstado estado);
}