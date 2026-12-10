package com.mpazneb.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario "Crear cuenta" de la app.
 * El perfil no se elige: toda cuenta nueva es de asistente y queda
 * pendiente hasta que el administrador la active.
 */
public record RegistroRequest(

        @NotBlank(message = "Escribe tu nombre.")
        @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres.")
        String alias,

        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "Ingresa un correo válido.")
        @Size(max = 100, message = "El correo admite hasta 100 caracteres.")
        String correo,

        @NotBlank(message = "Escribe una contraseña.")
        @Size(min = 6, max = 60, message = "La contraseña debe tener entre 6 y 60 caracteres.")
        String clave
) {
}
