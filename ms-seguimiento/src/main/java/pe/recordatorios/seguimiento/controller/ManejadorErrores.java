package pe.recordatorios.seguimiento.controller;

import org.hibernate.query.sqm.PathElementException;
import org.hibernate.query.sqm.UnknownPathException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.core.PropertyReferenceException;   // Spring Data 4: paquete core (antes mapping)
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// ?sort=campoQueNoExiste → 400 (sin esto la respuesta es 500)
@RestControllerAdvice
public class ManejadorErrores {

    // Consultas derivadas (findBy...): Spring Data valida el campo
    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail ordenInvalido(PropertyReferenceException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "No se puede ordenar por '" + e.getPropertyName() + "'");
    }

    // Consultas @Query: Hibernate es quien detecta el campo inexistente
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    ProblemDetail ordenInvalidoJpql(InvalidDataAccessApiUsageException e) {
        for (Throwable t = e; t != null; t = t.getCause()) {   // Hibernate lo envuelve en varias capas
            if (t instanceof UnknownPathException || t instanceof PathElementException) {
                return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "No se puede ordenar por ese campo");
            }
        }
        throw e;   // otro uso indebido = error del programa → sigue siendo 500
    }
}
