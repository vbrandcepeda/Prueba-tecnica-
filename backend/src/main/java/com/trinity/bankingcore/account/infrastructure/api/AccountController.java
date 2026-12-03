package com.trinity.bankingcore.account.infrastructure.api;

import com.trinity.bankingcore.account.application.port.in.ManageAccountsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Accounts", description = "Financial account management; balances are transaction-owned")
@SecurityRequirement(name = "operatorSession")
public class AccountController {

    private final ManageAccountsUseCase accounts;

    public AccountController(ManageAccountsUseCase accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    @Operation(summary = "List all financial accounts")
    public List<AccountResponse> list() {
        return accounts.list().stream().map(AccountResponse::from).toList();
    }

    @PostMapping
    @Operation(summary = "Create an account for an existing customer")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Account created"),
        @ApiResponse(responseCode = "400", description = "Invalid request"),
        @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody AccountRequest request) {
        AccountResponse created = AccountResponse.from(accounts.create(request.toCommand()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an account by ID")
    public AccountResponse get(@PathVariable UUID id) {
        return AccountResponse.from(accounts.get(id));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "List accounts owned by a customer")
    public List<AccountResponse> listByCustomer(@PathVariable UUID customerId) {
        return accounts.listByCustomer(customerId).stream().map(AccountResponse::from).toList();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update administrative attributes without changing balance")
    public AccountResponse update(@PathVariable UUID id, @RequestBody AccountUpdateRequest request) {
        return AccountResponse.from(accounts.updateGmfExempt(id, request.gmfExempt()));
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate an inactive account")
    public AccountResponse activate(@PathVariable UUID id) {
        return AccountResponse.from(accounts.activate(id));
    }

    @PostMapping("/{id}/inactivate")
    @Operation(summary = "Inactivate an active account")
    public AccountResponse inactivate(@PathVariable UUID id) {
        return AccountResponse.from(accounts.inactivate(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an account only when its balance is zero")
    public AccountResponse cancel(@PathVariable UUID id) {
        return AccountResponse.from(accounts.cancel(id));
    }
}
