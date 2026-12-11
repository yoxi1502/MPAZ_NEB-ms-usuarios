package com.mpazneb.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mpazneb.usuarios.dto.ActualizarUsuarioRequest;
import com.mpazneb.usuarios.dto.PerfilRequest;
import com.mpazneb.usuarios.dto.RecuperacionResponse;
import com.mpazneb.usuarios.dto.RecuperarClaveRequest;
import com.mpazneb.usuarios.dto.RegistroRequest;
import com.mpazneb.usuarios.dto.RestablecerClaveRequest;
import com.mpazneb.usuarios.dto.UsuarioResponse;
import com.mpazneb.usuarios.exception.ReglaNegocioException;
import com.mpazneb.usuarios.model.PerfilUsuario;
import com.mpazneb.usuarios.model.Usuario;
import com.mpazneb.usuarios.repository.UsuarioRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Prueba registro, recuperación de contraseña, "Mi perfil" y la regla
 * del último administrador, con el repositorio y BCrypt simulados.
 */
@ExtendWith(MockitoExtension.class)
class CuentaPropiaServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService service;

    // ---- Registro ----

    @Test
    void registrarCreaUnaCuentaDeAsistentePendienteDeActivacion() {
        when(repository.existsByCorreoIgnoreCase("nueva@mpaz.cl")).thenReturn(false);
        when(passwordEncoder.encode("Clave123")).thenReturn("hash-nuevo");
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioResponse creada = service.registrar(new RegistroRequest(" Ana ", "Nueva@MPAZ.cl", "Clave123"));

        assertThat(creada.perfil()).isEqualTo(PerfilUsuario.ASISTENTE);
        assertThat(creada.activa()).isFalse();
        assertThat(creada.correo()).isEqualTo("nueva@mpaz.cl");
        assertThat(creada.alias()).isEqualTo("Ana");
        verify(repository).save(argThat(u -> "hash-nuevo".equals(u.getClaveHash())));
    }

    @Test
    void registrarConUnCorreoQueYaExisteLanzaReglaDeNegocio() {
        when(repository.existsByCorreoIgnoreCase("asistente@mpaz.cl")).thenReturn(true);

        assertThatThrownBy(() -> service.registrar(new RegistroRequest("Ana", "asistente@mpaz.cl", "Clave123")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("Ya existe una cuenta con ese correo.");
        verify(repository, never()).save(any());
    }

    // ---- Recuperación de contraseña ----

    @Test
    void solicitarRecuperacionGeneraUnCodigoDeSeisDigitosYGuardaSoloSuHash() {
        Usuario usuario = cuenta(PerfilUsuario.ASISTENTE, true);
        when(repository.findByCorreoIgnoreCase("asistente@mpaz.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.encode(anyString())).thenReturn("hash-codigo");

        RecuperacionResponse respuesta = service.solicitarRecuperacion(new RecuperarClaveRequest("asistente@mpaz.cl"));

        assertThat(respuesta.codigoDemo()).matches("\\d{6}");
        assertThat(usuario.getCodigoRecuperacionHash()).isEqualTo("hash-codigo");
        assertThat(usuario.getCodigoRecuperacionVence()).isAfter(Instant.now());
        verify(repository).save(usuario);
    }

    @Test
    void solicitarRecuperacionDeUnCorreoInexistenteRespondeIgualSinCodigo() {
        when(repository.findByCorreoIgnoreCase("nadie@mpaz.cl")).thenReturn(Optional.empty());

        RecuperacionResponse respuesta = service.solicitarRecuperacion(new RecuperarClaveRequest("nadie@mpaz.cl"));

        assertThat(respuesta.mensaje()).isEqualTo(UsuarioService.MENSAJE_RECUPERACION);
        assertThat(respuesta.codigoDemo()).isNull();
        verify(repository, never()).save(any());
    }

    @Test
    void restablecerConUnCodigoVigenteCambiaLaClaveYBorraElCodigo() {
        Usuario usuario = conCodigo(Instant.now().plusSeconds(600));
        when(repository.findByCorreoIgnoreCase("asistente@mpaz.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("123456", "hash-codigo")).thenReturn(true);
        when(passwordEncoder.encode("NuevaClave1")).thenReturn("hash-nueva");

        service.restablecerClave(new RestablecerClaveRequest("asistente@mpaz.cl", "123456", "NuevaClave1"));

        assertThat(usuario.getClaveHash()).isEqualTo("hash-nueva");
        assertThat(usuario.getCodigoRecuperacionHash()).isNull();
        assertThat(usuario.getCodigoRecuperacionVence()).isNull();
    }

    @Test
    void restablecerConUnCodigoVencidoLanzaReglaDeNegocio() {
        Usuario usuario = conCodigo(Instant.now().minusSeconds(60));
        when(repository.findByCorreoIgnoreCase("asistente@mpaz.cl")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.restablecerClave(
                new RestablecerClaveRequest("asistente@mpaz.cl", "123456", "NuevaClave1")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El código no es válido o ya venció. Pide uno nuevo.");
        assertThat(usuario.getClaveHash()).isEqualTo("hash");
    }

    @Test
    void restablecerConUnCodigoIncorrectoLanzaReglaDeNegocio() {
        Usuario usuario = conCodigo(Instant.now().plusSeconds(600));
        when(repository.findByCorreoIgnoreCase("asistente@mpaz.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("000000", "hash-codigo")).thenReturn(false);

        assertThatThrownBy(() -> service.restablecerClave(
                new RestablecerClaveRequest("asistente@mpaz.cl", "000000", "NuevaClave1")))
                .isInstanceOf(ReglaNegocioException.class);
        verify(repository, never()).save(any());
    }

    // ---- Mi perfil ----

    @Test
    void actualizarPerfilSoloConNombreNoTocaLaClave() {
        Usuario usuario = cuenta(PerfilUsuario.ASISTENTE, true);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.save(usuario)).thenReturn(usuario);

        UsuarioResponse respuesta = service.actualizarPerfil(1L, new PerfilRequest(" Asistente Aula Z ", null, null));

        assertThat(respuesta.alias()).isEqualTo("Asistente Aula Z");
        assertThat(usuario.getClaveHash()).isEqualTo("hash");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void actualizarPerfilConLaClaveActualCorrectaCambiaLaContrasena() {
        Usuario usuario = cuenta(PerfilUsuario.ASISTENTE, true);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("Asistente123", "hash")).thenReturn(true);
        when(passwordEncoder.encode("OtraClave9")).thenReturn("hash-2");
        when(repository.save(usuario)).thenReturn(usuario);

        service.actualizarPerfil(1L, new PerfilRequest("Asistente Aula A", "Asistente123", "OtraClave9"));

        assertThat(usuario.getClaveHash()).isEqualTo("hash-2");
    }

    @Test
    void actualizarPerfilConLaClaveActualIncorrectaLanzaReglaDeNegocio() {
        Usuario usuario = cuenta(PerfilUsuario.ASISTENTE, true);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala123", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.actualizarPerfil(1L, new PerfilRequest("Asistente", "mala123", "OtraClave9")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("La contraseña actual no es correcta.");
        verify(repository, never()).save(any());
    }

    // ---- Regla: siempre queda un administrador activo ----

    @Test
    void noSePuedeEliminarAlUnicoAdministradorActivo() {
        Usuario admin = cuenta(PerfilUsuario.ADMINISTRADOR, true);
        when(repository.findById(1L)).thenReturn(Optional.of(admin));
        when(repository.countByPerfilAndActivaTrue(PerfilUsuario.ADMINISTRADOR)).thenReturn(1L);

        assertThatThrownBy(() -> service.eliminar(1L))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("Debe quedar al menos un administrador activo.");
        verify(repository, never()).delete(any());
    }

    @Test
    void noSePuedeDesactivarAlUnicoAdministradorActivo() {
        Usuario admin = cuenta(PerfilUsuario.ADMINISTRADOR, true);
        when(repository.findById(1L)).thenReturn(Optional.of(admin));
        when(repository.countByPerfilAndActivaTrue(PerfilUsuario.ADMINISTRADOR)).thenReturn(1L);

        assertThatThrownBy(() -> service.actualizar(1L,
                new ActualizarUsuarioRequest("Admin", PerfilUsuario.ADMINISTRADOR, false, null)))
                .isInstanceOf(ReglaNegocioException.class);
        assertThat(admin.isActiva()).isTrue();
    }

    @Test
    void conOtroAdministradorActivoSiSePuedeEliminar() {
        Usuario admin = cuenta(PerfilUsuario.ADMINISTRADOR, true);
        when(repository.findById(1L)).thenReturn(Optional.of(admin));
        when(repository.countByPerfilAndActivaTrue(PerfilUsuario.ADMINISTRADOR)).thenReturn(2L);

        service.eliminar(1L);

        verify(repository).delete(admin);
    }

    private Usuario conCodigo(Instant vence) {
        Usuario usuario = cuenta(PerfilUsuario.ASISTENTE, true);
        usuario.setCodigoRecuperacionHash("hash-codigo");
        usuario.setCodigoRecuperacionVence(vence);
        return usuario;
    }

    private Usuario cuenta(PerfilUsuario perfil, boolean activa) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setAlias("Asistente Aula A");
        usuario.setCorreo("asistente@mpaz.cl");
        usuario.setClaveHash("hash");
        usuario.setPerfil(perfil);
        usuario.setActiva(activa);
        return usuario;
    }
}
