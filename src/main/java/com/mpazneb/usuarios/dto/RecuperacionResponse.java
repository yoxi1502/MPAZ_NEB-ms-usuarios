package com.mpazneb.usuarios.dto;

/**
 * Respuesta de POST /api/auth/recuperar.
 * En un sistema real el código se enviaría por correo; como es una demostración
 * sin servidor de correo, se devuelve en "codigoDemo" para mostrarlo en la app.
 * Si el correo no existe, el mensaje es el mismo y codigoDemo viene vacío,
 * para no revelar qué correos tienen cuenta.
 */
public record RecuperacionResponse(String mensaje, String codigoDemo) {
}
