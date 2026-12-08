package com.mpazneb.usuarios.repository;

import com.mpazneb.usuarios.model.PerfilUsuario;
import com.mpazneb.usuarios.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la tabla "usuarios". */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    List<Usuario> findAllByOrderByAliasAsc();

    /** Cuántas cuentas activas hay de un perfil (para no dejar el sistema sin administrador). */
    long countByPerfilAndActivaTrue(PerfilUsuario perfil);
}
