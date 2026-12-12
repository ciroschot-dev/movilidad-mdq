package com.example.movilidadmdq.exception;

/**
 * Se lanza cuando el enlace para elegir una contraseña nueva no existe, ya se
 * usó o venció (RF30). El {@code GlobalExceptionHandler} la traduce a un 400
 * con el motivo, para que la pantalla le ofrezca pedir otro.
 */
public class EnlaceInvalidoException extends RuntimeException
{
    public EnlaceInvalidoException(String mensaje)
    {
        super(mensaje);
    }
}
