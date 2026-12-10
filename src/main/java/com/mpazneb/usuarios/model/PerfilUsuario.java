package com.mpazneb.usuarios.model;

/**
 * Perfiles con cuenta protegida. El cuarto rol de la app, el estudiante,
 * no tiene cuenta: entra con el código de sesión que genera la asistente.
 */
public enum PerfilUsuario {
    ADMINISTRADOR,
    DOCENTE_UTP,
    ASISTENTE
}
