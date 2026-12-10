package com.mpazneb.usuarios.exception;

/**
 * La clave es correcta, pero la cuenta está desactivada o todavía no la activa
 * el administrador (por ejemplo, una cuenta recién registrada). Se responde con 403.
 */
public class CuentaDesactivadaException extends RuntimeException {

    public CuentaDesactivadaException() {
        super("Tu cuenta está desactivada o pendiente de activación. Habla con el administrador.");
    }
}
