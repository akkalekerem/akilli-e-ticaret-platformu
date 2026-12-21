package com.eticaret.dto;

import com.eticaret.domain.Customer;

public record CustomerResponse(Long id, String name, String email) {

    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(c.getId(), c.getName(), c.getEmail());
    }
}
