package com.utp.library.repository;

import com.utp.library.model.Acceso;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccesoRepository extends JpaRepository<Acceso, Long> {

    List<Acceso> findTop50ByOrderByMomentoDesc();
}
