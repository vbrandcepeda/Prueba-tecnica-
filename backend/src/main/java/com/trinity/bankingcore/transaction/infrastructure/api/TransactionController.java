package com.trinity.bankingcore.transaction.infrastructure.api;

import com.trinity.bankingcore.transaction.application.port.in.ManageTransactionsUseCase;
import com.trinity.bankingcore.transaction.application.port.in.CorrectTransactionCommand;
import com.trinity.bankingcore.transaction.domain.AccountStatement;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import java.util.List;
import java.security.Principal;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
@Tag(name = "Transactions", description = "Deposits, withdrawals, transfers and movement history")
@SecurityRequirement(name = "operatorSession")
public class TransactionController {

    private final ManageTransactionsUseCase transactions;

    public TransactionController(ManageTransactionsUseCase transactions) {
        this.transactions = transactions;
    }

    @PostMapping("/deposits")
    @Operation(summary = "Deposit funds into an active account")
    public ResponseEntity<TransactionResponse> deposit(
            @Valid @RequestBody TransactionRequest request, Principal principal) {
        return ResponseEntity.ok(TransactionResponse.from(transactions.deposit(request.toCommand(principal.getName()))));
    }

    @PostMapping("/withdrawals")
    @Operation(summary = "Withdraw funds from an active account")
    public ResponseEntity<TransactionResponse> withdraw(
            @Valid @RequestBody TransactionRequest request, Principal principal) {
        return ResponseEntity.ok(TransactionResponse.from(transactions.withdraw(request.toCommand(principal.getName()))));
    }

    @PostMapping("/transfers")
    @Operation(summary = "Transfer funds atomically between two accounts")
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransactionRequest request, Principal principal) {
        return ResponseEntity.ok(TransactionResponse.from(transactions.transfer(request.toCommand(principal.getName()))));
    }

    @GetMapping
    @Operation(summary = "List financial operations")
    public List<TransactionResponse> list() {
        return transactions.list().stream().map(TransactionResponse::from).toList();
    }

    @GetMapping("/{operationId}")
    @Operation(summary = "Get a financial operation with its audit movements")
    public TransactionResponse get(@PathVariable UUID operationId) {
        return TransactionResponse.from(transactions.get(operationId));
    }

    @GetMapping("/accounts/{accountId}/movements")
    @Operation(summary = "List movements for an account")
    public List<TransactionResponse.MovementResponse> movements(@PathVariable UUID accountId) {
        return transactions.movementsByAccount(accountId).stream()
                .map(TransactionResponse.MovementResponse::from).toList();
    }

    @GetMapping("/accounts/{accountId}/statement")
    @Operation(summary = "Get account statement with optional period")
    public AccountStatementResponse statement(
            @PathVariable UUID accountId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) java.time.LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) java.time.LocalDateTime to) {
        if (from == null && to == null) {
            return AccountStatementResponse.from(transactions.statement(accountId));
        }
        if (from != null && to != null && to.isBefore(from)) {
            throw new com.trinity.bankingcore.transaction.domain.TransactionValidationException(
                    "Statement end date must not be before start date");
        }
        return AccountStatementResponse.from(transactions.statement(accountId, from, to));
    }

    @PostMapping("/{operationId}/reverse")
    @Operation(summary = "Create an auditable compensation for a confirmed operation")
    public ResponseEntity<TransactionResponse> reverse(
            @PathVariable UUID operationId,
            @Valid @RequestBody ReverseRequest request,
            Principal principal) {
        return ResponseEntity.ok(TransactionResponse.from(
                transactions.reverse(operationId, request.idempotencyKey(), request.reason(), principal.getName())));
    }

    @PostMapping("/{operationId}/corrections")
    @Operation(summary = "Correct a financial operation using linked compensation and replacement")
    public ResponseEntity<TransactionCorrectionResponse> correct(
            @PathVariable UUID operationId,
            @Valid @RequestBody CorrectTransactionRequest request,
            Principal principal) {
        CorrectTransactionCommand command = new CorrectTransactionCommand(
                request.sourceAccountId(),
                request.destinationAccountId(),
                request.amount(),
                request.reason(),
                request.idempotencyKey());
        return ResponseEntity.ok(TransactionCorrectionResponse.from(
                transactions.correct(operationId, command, principal.getName())));
    }

    public record ReverseRequest(
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100)
            String idempotencyKey,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 500)
            String reason) {
    }

    public record CorrectTransactionRequest(
            @jakarta.validation.constraints.NotNull
            UUID sourceAccountId,
            UUID destinationAccountId,
            @jakarta.validation.constraints.NotNull
            @jakarta.validation.constraints.Positive
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            java.math.BigDecimal amount,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 500)
            String reason,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Size(max = 100)
            String idempotencyKey) {
    }

    public record AccountStatementResponse(
            UUID accountId,
            @JsonFormat(shape = JsonFormat.Shape.STRING) java.math.BigDecimal openingBalance,
            @JsonFormat(shape = JsonFormat.Shape.STRING) java.math.BigDecimal closingBalance,
            java.time.LocalDateTime generatedAt,
            List<TransactionResponse.MovementResponse> movements) {
        static AccountStatementResponse from(AccountStatement statement) {
            return new AccountStatementResponse(
                    statement.accountId(),
                    statement.openingBalance(),
                    statement.closingBalance(),
                    statement.generatedAt(),
                    statement.movements().stream()
                            .map(TransactionResponse.MovementResponse::from)
                            .toList());
        }
    }
}
