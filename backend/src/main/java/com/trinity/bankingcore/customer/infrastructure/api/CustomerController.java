package com.trinity.bankingcore.customer.infrastructure.api;

import com.trinity.bankingcore.customer.application.port.in.ManageCustomersUseCase;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/customers")
@Tag(name = "Customers", description = "Customer registration and management")
@SecurityRequirement(name = "operatorSession")
public class CustomerController {

    private final ManageCustomersUseCase customers;

    public CustomerController(ManageCustomersUseCase customers) {
        this.customers = customers;
    }

    @PostMapping
    @Operation(summary = "Register a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Customer created"),
        @ApiResponse(responseCode = "400", description = "Invalid customer data"),
        @ApiResponse(responseCode = "409", description = "Identification already registered")
    })
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse created = CustomerResponse.from(customers.create(request.toCommand()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer found"),
        @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public CustomerResponse get(@PathVariable UUID id) {
        return CustomerResponse.from(customers.get(id));
    }

    @GetMapping
    @Operation(summary = "List customers")
    @ApiResponse(responseCode = "200", description = "Customers listed")
    public List<CustomerResponse> list() {
        return customers.list().stream().map(CustomerResponse::from).toList();
    }

    @GetMapping("/search")
    @Operation(summary = "Search and page customers")
    public CustomerPage search(
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "") String query,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        List<CustomerResponse> matches = customers.list().stream()
                .map(CustomerResponse::from)
                .filter(customer -> customer.firstNames().toLowerCase().contains(query.toLowerCase())
                        || customer.lastName().toLowerCase().contains(query.toLowerCase())
                        || customer.identificationNumber().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int from = safePage * safeSize;
        int to = Math.min(from + safeSize, matches.size());
        List<CustomerResponse> content = from >= matches.size() ? List.of() : matches.subList(from, to);
        return new CustomerPage(content, safePage, safeSize, matches.size());
    }

    public record CustomerPage(List<CustomerResponse> content, int page, int size, int total) {
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Customer updated"),
        @ApiResponse(responseCode = "400", description = "Invalid customer data"),
        @ApiResponse(responseCode = "404", description = "Customer not found"),
        @ApiResponse(responseCode = "409", description = "Identification already registered")
    })
    public CustomerResponse update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest request) {
        return CustomerResponse.from(customers.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a customer")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Customer deleted"),
        @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        customers.delete(id);
        return ResponseEntity.noContent().build();
    }
}
