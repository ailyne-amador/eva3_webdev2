package com.practicas.api.exception;

public class ConflictoNegocioException extends RuntimeException {

    public ConflictoNegocioException(String message) {
        super(message);
    }

    public ConflictoNegocioException(String message, Throwable cause) {
        super(message, cause);
    }
}
