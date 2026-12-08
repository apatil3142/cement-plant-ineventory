package com.cementerp.sales.service;

import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.sales.dto.CustomerDtos;
import com.cementerp.sales.entity.Customer;
import com.cementerp.sales.repository.CustomerRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<CustomerDtos.CustomerResponse> search(String search, Boolean active, Pageable pageable) {
        return PagedResponse.from(repository.search(search, active, pageable).map(CustomerDtos.CustomerResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public List<CustomerDtos.CustomerResponse> listAllActive() {
        return repository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(CustomerDtos.CustomerResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Customer getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    @Transactional
    public CustomerDtos.CustomerResponse create(CustomerDtos.SaveCustomerRequest req) {
        Customer customer = new Customer();
        apply(customer, req);
        customer.setActive(req.active() == null || req.active());
        return CustomerDtos.CustomerResponse.fromEntity(repository.save(customer));
    }

    @Transactional
    public CustomerDtos.CustomerResponse update(Long id, CustomerDtos.SaveCustomerRequest req) {
        Customer customer = getOrThrow(id);
        apply(customer, req);
        if (req.active() != null) {
            customer.setActive(req.active());
        }
        return CustomerDtos.CustomerResponse.fromEntity(repository.save(customer));
    }

    private void apply(Customer customer, CustomerDtos.SaveCustomerRequest req) {
        customer.setName(req.name().trim());
        customer.setContactPerson(blankToNull(req.contactPerson()));
        customer.setPhone(blankToNull(req.phone()));
        customer.setEmail(blankToNull(req.email()));
        customer.setAddress(blankToNull(req.address()));
        customer.setTaxId(blankToNull(req.taxId()));
        customer.setCreditLimit(req.creditLimit() != null ? req.creditLimit() : BigDecimal.ZERO);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
