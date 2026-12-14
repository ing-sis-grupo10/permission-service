package ar.edu.austral.grupo10.permission.controller;

import ar.edu.austral.grupo10.permission.user.ServiceUnavailableException;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Todos los errores tienen el formato de contracts.md: { message }.
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    // La causa va al log y no a la respuesta: son detalles internos.
    @ExceptionHandler(ServiceUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> unavailable(ServiceUnavailableException e) {
        logger.error(e.getMessage(), e);
        return message(e.getMessage());
    }

    // Cualquier otra cosa es un error nuestro.
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> unexpected(Exception e) {
        logger.error("Error inesperado", e);
        return message("Error interno");
    }

    // Un campo que no cumple lo que pide su DTO (@NotBlank, @Size...).
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String fields =
                e.getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .sorted()
                        .collect(Collectors.joining("; "));
        return ResponseEntity.status(status).headers(headers).body(message(fields));
    }

    // El resto de lo que rechaza Spring: JSON roto, un id que no es un UUID, un parámetro que
    // falta, etc.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception e,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String text =
                status.isSameCodeAs(HttpStatus.BAD_REQUEST)
                        ? "El pedido está mal armado"
                        : "No se puede procesar el pedido";
        return ResponseEntity.status(status).headers(headers).body(message(text));
    }

    private static Map<String, String> message(String text) {
        return Map.of("message", text);
    }
}
