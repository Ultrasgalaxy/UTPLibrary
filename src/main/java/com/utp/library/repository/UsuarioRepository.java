package com.utp.library.repository;

import com.utp.library.model.Usuario;
import com.utp.library.model.UsuarioTipo;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCodigo(String codigo);

    long countByTipo(UsuarioTipo tipo);
}