package pe.recordatorios.clientes.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.stream.Collectors;

// Atrapa errores de TODOS los controllers y los devuelve en formato Problem Details (RFC 9457)
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    // 400: agrega qué campo falló → { "errores": { "dni": "debe tener 8 dígitos" } }
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ex.getBody();
        problema.setDetail("Datos inválidos");
        problema.setProperty("errores", ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField,
                        e -> String.valueOf(e.getDefaultMessage()), (a, b) -> a)));
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    // 409: la BD rechazó un duplicado (dos peticiones al mismo tiempo con el mismo DNI)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail duplicado(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "El DNI o el chat de Telegram ya está registrado");
    }
}