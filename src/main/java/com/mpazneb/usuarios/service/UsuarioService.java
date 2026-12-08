package com.mpazneb.usuarios.service;

import com.mpazneb.usuarios.dto.ActualizarUsuarioRequest;
import com.mpazneb.usuarios.dto.LoginRequest;
import com.mpazneb.usuarios.dto.MensajeResponse;
import com.mpazneb.usuarios.dto.PerfilRequest;
import com.mpazneb.usuarios.dto.RecuperacionResponse;
import com.mpazneb.usuarios.dto.RecuperarClaveRequest;
import com.mpazneb.usuarios.dto.RegistroRequest;
import com.mpazneb.usuarios.dto.RestablecerClaveRequest;
import com.mpazneb.usuarios.dto.UsuarioRequest;
import com.mpazneb.usuarios.dto.UsuarioResponse;
import com.mpazneb.usuarios.exception.CredencialesInvalidasException;
import com.mpazneb.usuarios.exception.CuentaDesactivadaException;
import com.mpazneb.usuarios.exception.RecursoNoEncontradoException;
import com.mpazneb.usuarios.exception.ReglaNegocioException;
import com.mpazneb.usuarios.mapper.UsuarioMapper;
import com.mpazneb.usuarios.model.PerfilUsuario;
import com.mpazneb.usuarios.model.Usuario;
import com.mpazneb.usuarios.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login, registro, recuperación de contraseña, perfil propio y
 * administración de las cuentas del equipo pedagógico.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    /** Tiempo que dura el código para restablecer la contraseña. */
    static final Duration VIGENCIA_CODIGO = Duration.ofMinutes(15);

    static final String MENSAJE_RECUPERACION =
            "Si el correo tiene una cuenta, se generó un código para restablecer la contraseña.";

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom aleatorio = new SecureRandom();

    /**
     * Compara la clave con el hash BCrypt guardado. Si es correcta y la cuenta
     * está activa, registra el último acceso y devuelve la cuenta (sin la clave).
     */
    @Transactional
    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = repository.findByCorreoIgnoreCase(request.correo().trim())
                .filter(u -> passwordEncoder.matches(request.clave(), u.getClaveHash()))
                .orElseThrow(CredencialesInvalidasException::new);

        if (!usuario.isActiva()) {
            throw new CuentaDesactivadaException();
        }
        usuario.setUltimoAcceso(Instant.now());
        return UsuarioMapper.aResponse(repository.save(usuario));
    }

    /**
     * Registro desde la app: crea una cuenta de asistente INACTIVA.
     * El administrador debe activarla antes de que pueda iniciar sesión.
     */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        String correo = normalizarCorreo(request.correo());
        exigirCorreoLibre(correo);
        Usuario usuario = nuevaCuenta(request.alias(), correo, request.clave(), PerfilUsuario.ASISTENTE);
        usuario.setActiva(false);
        return UsuarioMapper.aResponse(repository.save(usuario));
    }

    /**
     * Genera un código de 6 dígitos que vence en 15 minutos y guarda solo su hash.
     * Responde lo mismo exista o no el correo, para no revelar qué cuentas existen.
     */
    @Transactional
    public RecuperacionResponse solicitarRecuperacion(RecuperarClaveRequest request) {
        return repository.findByCorreoIgnoreCase(request.correo().trim())
                .map(usuario -> {
                    String codigo = String.format("%06d", aleatorio.nextInt(1_000_000));
                    usuario.setCodigoRecuperacionHash(passwordEncoder.encode(codigo));
                    usuario.setCodigoRecuperacionVence(Instant.now().plus(VIGENCIA_CODIGO));
                    repository.save(usuario);
                    return new RecuperacionResponse(MENSAJE_RECUPERACION, codigo);
                })
                .orElseGet(() -> new RecuperacionResponse(MENSAJE_RECUPERACION, null));
    }

    /** Cambia la contraseña si el código es correcto y no ha vencido. El código se usa una sola vez. */
    @Transactional
    public MensajeResponse restablecerClave(RestablecerClaveRequest request) {
        Usuario usuario = repository.findByCorreoIgnoreCase(request.correo().trim())
                .filter(u -> codigoVigente(u, request.codigo()))
                .orElseThrow(() -> new ReglaNegocioException("El código no es válido o ya venció. Pide uno nuevo."));

        usuario.setClaveHash(passwordEncoder.encode(request.claveNueva()));
        usuario.setCodigoRecuperacionHash(null);
        usuario.setCodigoRecuperacionVence(null);
        repository.save(usuario);
        return new MensajeResponse("Tu contraseña se cambió. Ya puedes iniciar sesión.");
    }

    /** "Mi perfil": cambia el nombre y, si se pide, la contraseña confirmando la actual. */
    @Transactional
    public UsuarioResponse actualizarPerfil(Long id, PerfilRequest request) {
        Usuario usuario = buscarPorId(id);
        usuario.setAlias(request.alias().trim());

        if (request.claveNueva() != null && !request.claveNueva().isBlank()) {
            boolean actualCorrecta = request.claveActual() != null
                    && passwordEncoder.matches(request.claveActual(), usuario.getClaveHash());
            if (!actualCorrecta) {
                throw new ReglaNegocioException("La contraseña actual no es correcta.");
            }
            usuario.setClaveHash(passwordEncoder.encode(request.claveNueva()));
        }
        return UsuarioMapper.aResponse(repository.save(usuario));
    }

    public List<UsuarioResponse> listar() {
        return repository.findAllByOrderByAliasAsc().stream()
                .map(UsuarioMapper::aResponse)
                .toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioMapper.aResponse(buscarPorId(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        String correo = normalizarCorreo(request.correo());
        exigirCorreoLibre(correo);
        Usuario usuario = nuevaCuenta(request.alias(), correo, request.clave(), request.perfil());
        return UsuarioMapper.aResponse(repository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, ActualizarUsuarioRequest request) {
        Usuario usuario = buscarPorId(id);
        boolean dejaDeSerAdministradorActivo = request.perfil() != PerfilUsuario.ADMINISTRADOR || !request.activa();
        if (dejaDeSerAdministradorActivo) {
            exigirOtroAdministrador(usuario);
        }
        usuario.setAlias(request.alias().trim());
        usuario.setPerfil(request.perfil());
        usuario.setActiva(request.activa());
        if (request.clave() != null && !request.clave().isBlank()) {
            usuario.setClaveHash(passwordEncoder.encode(request.clave()));
        }
        return UsuarioMapper.aResponse(repository.save(usuario));
    }

    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscarPorId(id);
        exigirOtroAdministrador(usuario);
        repository.delete(usuario);
    }

    /** Regla de negocio: siempre debe quedar al menos un administrador activo. */
    private void exigirOtroAdministrador(Usuario usuario) {
        boolean esAdministradorActivo = usuario.getPerfil() == PerfilUsuario.ADMINISTRADOR && usuario.isActiva();
        if (esAdministradorActivo && repository.countByPerfilAndActivaTrue(PerfilUsuario.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("Debe quedar al menos un administrador activo.");
        }
    }

    private boolean codigoVigente(Usuario usuario, String codigo) {
        return usuario.getCodigoRecuperacionHash() != null
                && usuario.getCodigoRecuperacionVence() != null
                && Instant.now().isBefore(usuario.getCodigoRecuperacionVence())
                && passwordEncoder.matches(codigo, usuario.getCodigoRecuperacionHash());
    }

    private String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private void exigirCorreoLibre(String correo) {
        if (repository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo.");
        }
    }

    private Usuario nuevaCuenta(String alias, String correo, String clave, PerfilUsuario perfil) {
        Usuario usuario = new Usuario();
        usuario.setAlias(alias.trim());
        usuario.setCorreo(correo);
        usuario.setClaveHash(passwordEncoder.encode(clave));
        usuario.setPerfil(perfil);
        usuario.setActiva(true);
        return usuario;
    }

    private Usuario buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la cuenta con id " + id + "."));
    }
}
