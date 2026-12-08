package com.cementerp.sales.dto;

import com.cementerp.sales.entity.Customer;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class CustomerDtos {
    private CustomerDtos() {}

    public record CustomerResponse(
            Long id,
            String name,
            String contactPerson,
            String phone,
            String email,
            String address,
            String taxId,
            BigDecimal creditLimit,
            BigDecimal outstandingBalance,
            boolean active,
            Instant updatedAt) {

        public static CustomerResponse fromEntity(Customer c) {
            return new CustomerResponse(
                    c.getId(),
                    c.getName(),
                    c.getContactPerson(),
                    c.getPhone(),
                    c.getEmail(),
                    c.getAddress(),
                    c.getTaxId(),
                    c.getCreditLimit(),
                    c.getOutstandingBalance(),
                    c.isActive(),
                    c.getUpdatedAt());
        }
    }

    public record SaveCustomerRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 120) String contactPerson,
            @Size(max = 30) String phone,
            @Email @Size(max = 150) String email,
            @Size(max = 300) String address,
            @Size(max = 50) String taxId,
            @DecimalMin("0.00") BigDecimal creditLimit,
            Boolean active) {}
}
