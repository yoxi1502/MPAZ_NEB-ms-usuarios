package com.mpazneb.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de "Mi perfil": la persona cambia su nombre visible y, si quiere,
 * su contraseña. Para cambiar la contraseña debe confirmar la actual.
 * El perfil y el estado de la cuenta solo los cambia el administrador.
 */
public record PerfilRequest(

        @NotBlank(message = "Escribe tu nombre.")
        @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres.")
        String alias,

        String claveActual,

        @Size(min = 6, max = 60, message = "La contraseña nueva debe tener entre 6 y 60 caracteres.")
        String claveNueva
) {
}
