package com.trinity.bankingcore.shared.api;

import com.trinity.bankingcore.customer.domain.CustomerAlreadyExistsException;
import com.trinity.bankingcore.customer.domain.CustomerNotFoundException;
import com.trinity.bankingcore.customer.domain.CustomerValidationException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * HTTP boundary for malformed requests and bean-validation failures.
 * Domain-specific conflicts and missing resources are added with their first real use case.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        List<Map<String, String>> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toViolation)
                .toList();

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation_error", "One or more fields are invalid.");
        problem.setProperty("violations", violations);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleMalformedRequest(HttpMessageNotReadableException exception) {
        return problem(HttpStatus.BAD_REQUEST, "malformed_request", "The request body cannot be read.");
    }

    @ExceptionHandler(CustomerValidationException.class)
    ProblemDetail handleCustomerValidation(CustomerValidationException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation_error", "One or more fields are invalid.");
        problem.setProperty("violations", List.of(Map.of(
                "field", exception.getField(),
                "message", exception.getMessage())));
        return problem;
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    ProblemDetail handleCustomerNotFound(CustomerNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "customer_not_found", exception.getMessage());
    }

    @ExceptionHandler(CustomerAlreadyExistsException.class)
    ProblemDetail handleCustomerConflict(CustomerAlreadyExistsException exception) {
        return problem(HttpStatus.CONFLICT, "customer_already_exists", exception.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create("urn:trinity:error:" + code));
        problem.setProperty("code", code);
        return problem;
    }

    private Map<String, String> toViolation(FieldError error) {
        return Map.of(
                "field", error.getField(),
                "message", error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage());
    }
}
