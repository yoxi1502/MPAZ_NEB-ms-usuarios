package com.mpazneb.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Correo de la cuenta que olvidó su contraseña. */
public record RecuperarClaveRequest(

        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "Ingresa un correo válido.")
        String correo
) {
}
