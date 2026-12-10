package com.mpazneb.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Código recibido y contraseña nueva para restablecer el acceso. */
public record RestablecerClaveRequest(

        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "Ingresa un correo válido.")
        String correo,

        @NotBlank(message = "Escribe el código de 6 dígitos.")
        @Pattern(regexp = "\\d{6}", message = "El código tiene 6 dígitos.")
        String codigo,

        @NotBlank(message = "Escribe la contraseña nueva.")
        @Size(min = 6, max = 60, message = "La contraseña debe tener entre 6 y 60 caracteres.")
        String claveNueva
) {
}
