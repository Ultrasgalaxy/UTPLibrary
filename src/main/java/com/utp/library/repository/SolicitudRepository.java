package com.utp.library.repository;

import com.utp.library.model.Solicitud;
import com.utp.library.model.SolicitudEstado;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    long countByEstado(SolicitudEstado estado);

    Optional<Solicitud> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByEjemplarLibroCodigo(String codigo);

    boolean existsByEjemplarId(Long ejemplarId);

    List<Solicitud> findAllByOrderByFechaSolicitudDesc();

    Optional<Solicitud> findFirstByUsuarioIdAndEjemplarLibroCodigoAndEstadoIn(Long usuarioId, String libroCodigo,
                                                                              Collection<SolicitudEstado> estados);

    List<Solicitud> findByEstadoOrderByFechaSolicitudAsc(SolicitudEstado estado);

    List<Solicitud> findByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);
}
