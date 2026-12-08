package com.mpazneb.usuarios.config;

import com.mpazneb.usuarios.model.PerfilUsuario;
import com.mpazneb.usuarios.model.Usuario;
import com.mpazneb.usuarios.repository.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea las 3 cuentas ficticias de la demostración (una por perfil) si todavía no existen.
 * Las claves se guardan cifradas con BCrypt, igual que una cuenta nueva.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mpaz.datos-iniciales.habilitado", havingValue = "true", matchIfMissing = true)
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        List.of(
                crear("Administrador MPAZ", "admin@mpaz.cl", "Admin123", PerfilUsuario.ADMINISTRADOR),
                crear("Docente UTP", "utp@mpaz.cl", "Docente123", PerfilUsuario.DOCENTE_UTP),
                crear("Asistente Aula A", "asistente@mpaz.cl", "Asistente123", PerfilUsuario.ASISTENTE)
        ).stream()
                .filter(cuenta -> !repository.existsByCorreoIgnoreCase(cuenta.getCorreo()))
                .forEach(repository::save);
    }

    private Usuario crear(String alias, String correo, String clave, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setAlias(alias);
        usuario.setCorreo(correo);
        usuario.setClaveHash(passwordEncoder.encode(clave));
        usuario.setPerfil(perfil);
        usuario.setActiva(true);
        return usuario;
    }
}
