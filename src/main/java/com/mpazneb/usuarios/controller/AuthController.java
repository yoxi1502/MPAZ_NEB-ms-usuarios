package com.mpazneb.usuarios.controller;

import com.mpazneb.usuarios.dto.LoginRequest;
import com.mpazneb.usuarios.dto.MensajeResponse;
import com.mpazneb.usuarios.dto.RecuperacionResponse;
import com.mpazneb.usuarios.dto.RecuperarClaveRequest;
import com.mpazneb.usuarios.dto.RegistroRequest;
import com.mpazneb.usuarios.dto.RestablecerClaveRequest;
import com.mpazneb.usuarios.dto.UsuarioResponse;
import com.mpazneb.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Acceso a la app (rutas públicas):
 *
 * POST /api/auth/login        → 200 con la cuenta, 401 clave incorrecta, 403 cuenta desactivada
 * POST /api/auth/registro     → 201 cuenta de asistente pendiente de activación, 409 correo repetido
 * POST /api/auth/recuperar    → 200 genera un código de 6 dígitos (vence en 15 minutos)
 * POST /api/auth/restablecer  → 200 cambia la contraseña con el código, 409 código inválido o vencido
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService service;

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        UsuarioResponse creada = service.registrar(request);
        return ResponseEntity.created(URI.create("/api/usuarios/" + creada.id())).body(creada);
    }

    @PostMapping("/recuperar")
    public RecuperacionResponse recuperar(@Valid @RequestBody RecuperarClaveRequest request) {
        return service.solicitarRecuperacion(request);
    }

    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerClaveRequest request) {
        return service.restablecerClave(request);
    }
}
