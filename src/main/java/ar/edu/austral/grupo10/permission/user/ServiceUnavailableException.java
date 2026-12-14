package ar.edu.austral.grupo10.permission.user;

// Falló algo de lo que dependemos, no el pedido.
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
