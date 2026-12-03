package com.trinity.bankingcore.shared.api;

import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.account.domain.AccountNumberAlreadyExistsException;
import com.trinity.bankingcore.account.domain.AccountStateException;
import com.trinity.bankingcore.account.domain.AccountValidationException;
import com.trinity.bankingcore.customer.domain.CustomerAlreadyExistsException;
import com.trinity.bankingcore.customer.domain.CustomerHasAccountsException;
import com.trinity.bankingcore.customer.domain.CustomerNotFoundException;
import com.trinity.bankingcore.customer.domain.CustomerValidationException;
import com.trinity.bankingcore.transaction.domain.TransactionValidationException;
import com.trinity.bankingcore.transaction.domain.IdempotencyConflictException;
import com.trinity.bankingcore.transaction.domain.TransactionNotFoundException;
import com.trinity.bankingcore.transaction.domain.TransactionStateException;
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
import org.springframework.orm.jpa.JpaSystemException;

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

    @ExceptionHandler(CustomerHasAccountsException.class)
    ProblemDetail handleCustomerHasAccounts(CustomerHasAccountsException exception) {
        return problem(HttpStatus.CONFLICT, "customer_has_accounts", exception.getMessage());
    }

    @ExceptionHandler(AccountValidationException.class)
    ProblemDetail handleAccountValidation(AccountValidationException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation_error", "One or more fields are invalid.");
        problem.setProperty("violations", List.of(Map.of(
                "field", exception.getField(),
                "message", exception.getMessage())));
        return problem;
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ProblemDetail handleAccountNotFound(AccountNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "account_not_found", exception.getMessage());
    }

    @ExceptionHandler({AccountNumberAlreadyExistsException.class, AccountStateException.class})
    ProblemDetail handleAccountConflict(RuntimeException exception) {
        String code = exception instanceof AccountNumberAlreadyExistsException
                ? "account_number_conflict"
                : "account_state_conflict";
        return problem(HttpStatus.CONFLICT, code, exception.getMessage());
    }

    @ExceptionHandler(TransactionValidationException.class)
    ProblemDetail handleTransactionValidation(TransactionValidationException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation_error", "The transaction is invalid.");
        problem.setProperty("violations", List.of(Map.of("field", "amount", "message", exception.getMessage())));
        return problem;
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    ProblemDetail handleIdempotencyConflict(IdempotencyConflictException exception) {
        return problem(HttpStatus.CONFLICT, "idempotency_conflict", exception.getMessage());
    }

    @ExceptionHandler(TransactionNotFoundException.class)
    ProblemDetail handleTransactionNotFound(TransactionNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "transaction_not_found", exception.getMessage());
    }

    @ExceptionHandler(TransactionStateException.class)
    ProblemDetail handleTransactionState(TransactionStateException exception) {
        return problem(HttpStatus.CONFLICT, "transaction_state_conflict", exception.getMessage());
    }

    @ExceptionHandler(JpaSystemException.class)
    ProblemDetail handleJpaSystem(JpaSystemException exception) {
        return problem(
                HttpStatus.CONFLICT,
                "database_integrity_conflict",
                "The transaction could not be completed because a database integrity constraint was violated.");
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
