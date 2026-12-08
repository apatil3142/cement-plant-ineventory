package com.cementerp.sales.controller;

import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.sales.dto.CustomerDtos;
import com.cementerp.sales.service.CustomerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SALES_READ')")
    public PagedResponse<CustomerDtos.CustomerResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return customerService.search(search, active, pageable);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('SALES_READ')")
    public List<CustomerDtos.CustomerResponse> listAllActive() {
        return customerService.listAllActive();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SALES_WRITE')")
    public CustomerDtos.CustomerResponse create(@Valid @RequestBody CustomerDtos.SaveCustomerRequest request) {
        return customerService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SALES_WRITE')")
    public CustomerDtos.CustomerResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CustomerDtos.SaveCustomerRequest request) {
        return customerService.update(id, request);
    }
}
