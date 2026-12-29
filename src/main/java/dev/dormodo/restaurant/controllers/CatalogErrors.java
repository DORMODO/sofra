package dev.dormodo.restaurant.controllers;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.elasticsearch.VersionConflictException;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.TreeMap;
import static org.springframework.http.HttpStatus.*;

@RestControllerAdvice(assignableTypes = {RestaurantController.class, RenderCatalog.class})
public class CatalogErrors {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException ex) {
        var problem = ProblemDetail.forStatusAndDetail(BAD_REQUEST, "Check the highlighted fields.");
        var fields = new TreeMap<String,String>();
        ex.getBindingResult().getFieldErrors().forEach(e -> fields.putIfAbsent(e.getField(),e.getDefaultMessage()));
        problem.setProperty("fields", fields);
        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail invalidParameter(MethodArgumentTypeMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(BAD_REQUEST, "Invalid parameter " + ex.getName());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail status(ResponseStatusException ex) {
        var problem = ProblemDetail.forStatus(ex.getStatusCode());
        problem.setDetail(ex.getReason() == null ? problem.getTitle() : ex.getReason());
        return problem;
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, VersionConflictException.class})
    ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(CONFLICT, "Another update was saved. Reload and try again.");
    }
}
